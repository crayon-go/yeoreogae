package top.niunaijun.blackbox.proxy;

import android.app.job.JobParameters;
import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.ServiceInfo;
import android.os.Binder;
import android.os.ConditionVariable;
import android.os.IBinder;
import android.os.Parcel;
import android.os.PersistableBundle;
import android.os.Process;
import android.os.RemoteException;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import top.niunaijun.blackbox.core.system.BProcessManagerService;
import top.niunaijun.blackbox.core.system.ProcessRecord;
import top.niunaijun.blackbox.core.system.pm.BPackageManagerService;
import top.niunaijun.blackbox.utils.JobNs;
import top.niunaijun.blackbox.utils.Slog;

/**
 * [여러개 수정] Android 14+ 공간 앱 JobScheduler 작업의 실제 서비스 (:black).
 *
 * 시스템이 이 서비스에 작업을 주면, 네임스페이스({@link JobNs})로 어느 공간인지, extras 로 원래 서비스를 찾아
 * 그 공간 앱 프로세스를 (없으면 띄워서) 그 앱 JobService 의 엔진 바인더로 호출을 그대로 넘긴다.
 * 작업 완료·진행 보고는 JobParameters 안의 시스템 콜백으로 공간 앱이 직접 한다.
 * 넘길 곳이 없으면(공간 삭제 등) 시스템 콜백에 '시작 안 함'으로 답해 바로 끝낸다.
 * (원래는 공간 프로세스 번호에 묶인 ProxyJobService$Pn 으로 보냈는데, 번호는 실행 때마다 바뀌어 엉뚱한 프로세스로 갔다)
 */
public class ProxyJobForwarder extends Service {
    private static final String TAG = "ProxyJobForwarder";
    private static final String DESCRIPTOR = "android.app.job.IJobService";
    private static final String CALLBACK = "android.app.job.IJobCallback";
    private static final int TX_START_JOB = txCode(DESCRIPTOR, "TRANSACTION_startJob", IBinder.FIRST_CALL_TRANSACTION);
    private static final int TX_STOP_JOB = txCode(DESCRIPTOR, "TRANSACTION_stopJob", IBinder.FIRST_CALL_TRANSACTION + 1);
    private static final int TX_ACK_START = txCode(CALLBACK, "TRANSACTION_acknowledgeStartMessage", -1);
    private static final int TX_ACK_STOP = txCode(CALLBACK, "TRANSACTION_acknowledgeStopMessage", -1);

    private static final class Target {
        final IBinder binder;
        final int bpid;

        Target(IBinder binder, int bpid) {
            this.binder = binder;
            this.bpid = bpid;
        }
    }

    private static final Map<String, Target> sTargets = new HashMap<>();
    /**
     * [여러개 수정] 넘길 곳 찾기(공간 프로세스 띄우기 포함)에 쓰는 시간 한도. 시스템은 onStartJob 답을 8초 안에 받지
     * 못하면 이 서비스가 있는 :black 을 ANR 로 본다(모든 공간이 멈춤). 시작하자마자 죽는 앱(Firefox)은 프로세스
     * 띄우기가 오래 걸려 그렇게 됐다. 한도를 넘으면 이번 작업은 '진행 안 함'으로 답하고, 띄우기는 뒤에서 계속한다
     * (다 뜨면 sTargets 에 남아 다음 작업부터 바로 넘긴다).
     */
    private static final long ROUTE_TIMEOUT_MS = 5000;
    private static final ExecutorService sRouter = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "JobRouter");
        t.setDaemon(true);
        return t;
    });
    /** 작업이 도는 동안 공간 프로세스를 붙잡아 두는 연결 (bpid → 연결). 캐시된 프로세스는 얼려져 호출이 실패한다 */
    private final Map<Integer, ServiceConnection> mKeepAlive = new HashMap<>();

    private static int txCode(String iface, String name, int def) {
        try {
            java.lang.reflect.Field f = Class.forName(iface + "$Stub").getDeclaredField(name);
            f.setAccessible(true);
            return f.getInt(null);
        } catch (Throwable t) {
            return def;
        }
    }

    private final Forwarder mBinder = new Forwarder();

    /** 공간 앱이 지워지면 시스템에 남은 그 앱 작업을 모두 취소한다 (userId < 0 이면 모든 공간) */
    public static void cancelJobs(int userId, String pkg) {
        if (android.os.Build.VERSION.SDK_INT < 34) return;
        try {
            android.app.job.JobScheduler js = top.niunaijun.blackbox.BlackBoxCore.getContext()
                    .getSystemService(android.app.job.JobScheduler.class);
            for (String ns : js.getPendingJobsInAllNamespaces().keySet()) {
                JobNs.Decoded d = JobNs.decode(ns);
                if (d == null || !d.pkg.equals(pkg) || (userId >= 0 && d.userId != userId)) continue;
                js.forNamespace(ns).cancelAll();
                Slog.d(TAG, "cancelled jobs in " + ns);
            }
        } catch (Throwable t) {
            Slog.w(TAG, "cancelJobs failed: " + t);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return mBinder;
    }

    /** 시스템이 마지막 작업까지 끝내고 연결을 끊으면 공간 프로세스도 놓아 준다 */
    @Override
    public boolean onUnbind(Intent intent) {
        releaseAll();
        return false;
    }

    @Override
    public void onDestroy() {
        releaseAll();
        super.onDestroy();
    }

    private void releaseAll() {
        synchronized (mKeepAlive) {
            for (ServiceConnection c : mKeepAlive.values()) {
                try {
                    unbindService(c);
                } catch (Throwable ignored) {
                }
            }
            mKeepAlive.clear();
        }
    }

    /** 공간 프로세스의 스텁 서비스에 붙어 우선순위를 올린다 (얼림 해제). 연결될 때까지 잠깐 기다린다 */
    private void keepAlive(int bpid) {
        final ConditionVariable connected = new ConditionVariable();
        ServiceConnection conn = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder service) {
                connected.open();
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
            }
        };
        synchronized (mKeepAlive) {
            if (mKeepAlive.containsKey(bpid)) return;
            Intent i = new Intent().setComponent(new ComponentName(getPackageName(), ProxyManifest.getProxyJobService(bpid)));
            try {
                if (!bindService(i, conn, BIND_AUTO_CREATE)) return;
            } catch (Throwable t) {
                Slog.w(TAG, "keepAlive bind failed: " + t);
                return;
            }
            mKeepAlive.put(bpid, conn);
        }
        connected.block(5000);
    }

    private final class Forwarder extends Binder {
        Forwarder() {
            attachInterface(null, DESCRIPTOR);
        }

        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            if (code < FIRST_CALL_TRANSACTION || code > LAST_CALL_TRANSACTION) {
                return super.onTransact(code, data, reply, flags);
            }
            JobParameters params = null;
            try {
                data.enforceInterface(DESCRIPTOR);
                params = data.readInt() != 0 ? JobParameters.CREATOR.createFromParcel(data) : null;
                int rest = data.dataPosition();
                IBinder target = params == null ? null : routeWithTimeout(params, code == TX_START_JOB);
                if (target != null) {
                    Parcel p = Parcel.obtain();
                    try {
                        p.writeInterfaceToken(DESCRIPTOR);
                        p.writeInt(1);
                        params.writeToParcel(p, 0);
                        p.appendFrom(data, rest, data.dataSize() - rest);
                        if (target.transact(code, p, reply, flags)) return true;
                    } finally {
                        p.recycle();
                    }
                }
            } catch (Throwable t) {
                Slog.w(TAG, "forward failed: " + t);
            }
            if (params != null) giveUp(code, params);
            return true;
        }
    }

    private IBinder routeWithTimeout(JobParameters params, boolean start) throws Exception {
        Future<IBinder> f = sRouter.submit(() -> route(params, start));
        try {
            return f.get(ROUTE_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            Slog.w(TAG, "route timeout for job " + params.getJobId() + " in " + params.getJobNamespace());
            return null;
        }
    }

    /** 넘길 곳이 없는 작업: 시작이면 '진행 안 함', 중지면 '다시 안 함'으로 답해 시스템이 작업을 끝내게 한다 */
    private static void giveUp(int code, JobParameters params) {
        int tx = code == TX_START_JOB ? TX_ACK_START : code == TX_STOP_JOB ? TX_ACK_STOP : -1;
        IBinder cb = (IBinder) JobNs.getField(params, "callback");
        if (tx < 0 || cb == null) return;
        Slog.w(TAG, "no target for job " + params.getJobId() + " in " + params.getJobNamespace());
        Parcel d = Parcel.obtain();
        Parcel r = Parcel.obtain();
        try {
            d.writeInterfaceToken(CALLBACK);
            d.writeInt(params.getJobId());
            d.writeInt(0);
            cb.transact(tx, d, r, 0);
            r.readException();
        } catch (Throwable t) {
            Slog.w(TAG, "give up failed: " + t);
        } finally {
            d.recycle();
            r.recycle();
        }
    }

    /** 공간 앱 JobService 엔진 바인더. params 는 공간 앱이 올린 모습(네임스페이스·extras)으로 되돌린다 */
    private IBinder route(JobParameters params, boolean start) {
        JobNs.Decoded d = JobNs.decode(params.getJobNamespace());
        PersistableBundle extras = params.getExtras();
        String svc = JobNs.serviceOf(extras);
        ComponentName cn = svc == null ? null : ComponentName.unflattenFromString(svc);
        if (d == null || cn == null || !cn.getPackageName().equals(d.pkg)) return null;

        PersistableBundle copy = new PersistableBundle(extras);
        copy.remove(JobNs.KEY_SERVICE);
        JobNs.setField(params, "extras", copy);
        JobNs.setField(params, "mJobNamespace", d.ns);

        String key = d.userId + "/" + svc;
        synchronized (sTargets) {
            Target cached = sTargets.get(key);
            if (cached != null && cached.binder.isBinderAlive()) {
                keepAlive(cached.bpid);
                return cached.binder;
            }
            sTargets.remove(key);
            if (!start) return null;

            ServiceInfo si = BPackageManagerService.get().getServiceInfo(cn, 0, d.userId);
            if (si == null) {
                Slog.w(TAG, "service gone: " + svc + " u" + d.userId);
                return null;
            }
            ProcessRecord pr = BProcessManagerService.get()
                    .startProcessLocked(si.packageName, si.processName, d.userId, -1, Process.myPid());
            if (pr == null || pr.bActivityThread == null) return null;
            keepAlive(pr.bpid);
            try {
                IBinder b = pr.bActivityThread.acquireJobService(si);
                if (b != null) sTargets.put(key, new Target(b, pr.bpid));
                return b;
            } catch (RemoteException e) {
                return null;
            }
        }
    }
}
