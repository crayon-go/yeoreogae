package top.niunaijun.blackbox.fake.delegate;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;

import org.json.JSONObject;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import top.niunaijun.blackbox.core.env.BEnvironment;
import top.niunaijun.blackbox.utils.FileUtils;
import top.niunaijun.blackbox.utils.Slog;

/**
 * [여러개 추가] 공간 앱의 FCM 푸시 등록을 기억해 두었다가 공간을 지울 때 GMS 에 '등록 삭제'를 보낸다.
 *
 * 공간 앱의 토큰은 여러개(호스트) 이름으로 등록된다(GmsBrokerBinder). 공간을 지워도 GMS 와 앱 서버에는 그 토큰이
 * 살아 있어서, 앱 서버(예: 카카오톡)가 지운 공간 계정 앞 푸시를 계속 보내고 여러개가 그때마다 깨어나 버렸다
 * (2026-12-18 폰: 지운 카카오톡 공간 앞 푸시가 2분에 20개씩, 어느 공간에도 안 감). 토큰을 지우면 GMS 가 앱 서버에
 * 'NotRegistered' 를 돌려줘 서버가 보내기를 멈춘다.
 *
 * 등록 요청 모양(공간 앱의 Firebase 가 GMS 메신저로 보내는 what=1 요청의 data): sender·subtype·scope·appid(설치 ID)·
 * gmp_app_id·Goog-Firebase-Installations-Auth 등. 삭제는 Firebase 의 deleteToken 과 같이 같은 요청에 delete=1 을 더한다.
 */
public final class PushRegistrations {
    private static final String TAG = "PushRegistrations";
    private static final String GMS = "com.google.android.gms";
    private static final String REGISTER = "com.google.android.c2dm.intent.REGISTER";
    private static final int WHAT_TWO_WAY = 1;

    private PushRegistrations() {
    }

    private static File dir(int userId, String pkg) {
        return new File(BEnvironment.getVirtualRoot(), "push_regs/" + userId + "/" + pkg);
    }

    private static File file(int userId, String pkg, String sender, String scope) {
        String name = (sender + "_" + scope).replaceAll("[^A-Za-z0-9._-]", "_");
        return new File(dir(userId, pkg), name + ".json");
    }

    /** 공간 프로세스: 등록 요청을 보낼 때 (삭제 요청이면 기록을 지운다) */
    public static void onRequest(int userId, String pkg, Bundle data) {
        try {
            if (data == null || pkg == null || userId < 0) return;
            String sender = data.getString("sender");
            if (sender == null) return;
            String scope = String.valueOf(data.getString("scope"));
            File f = file(userId, pkg, sender, scope);
            if ("1".equals(data.getString("delete"))) {
                f.delete();
                return;
            }
            JSONObject o = new JSONObject();
            for (String k : data.keySet()) {
                Object v = data.get(k);
                if (v instanceof String) o.put(k, v);
            }
            FileUtils.mkdirs(f.getParentFile());
            FileUtils.writeToFile(o.toString().getBytes(StandardCharsets.UTF_8), f);
        } catch (Throwable t) {
            Slog.w(TAG, "record failed: " + t);
        }
    }

    /**
     * 여러개 본체: 그 공간 앱(pkg 가 null 이면 그 공간의 모든 앱)의 등록을 GMS 에서 지우고 기록도 지운다.
     * 메인 스레드에서 부르지 않는다 (GMS 응답을 몇 초 기다림).
     * @return GMS 가 받아들인 삭제 수
     */
    public static int unregister(Context ctx, int userId, String pkg) {
        File root = pkg != null ? dir(userId, pkg) : new File(BEnvironment.getVirtualRoot(), "push_regs/" + userId);
        File[] files = pkg != null ? root.listFiles() : null;
        if (pkg == null) {
            File[] pkgs = root.listFiles();
            int n = 0;
            if (pkgs != null) for (File p : pkgs) n += unregister(ctx, userId, p.getName());
            FileUtils.deleteDir(root);
            return n;
        }
        if (files == null || files.length == 0) return 0;
        int ok = 0;
        for (File f : files) {
            try {
                JSONObject o = new JSONObject(new String(FileUtils.toByteArray(f), StandardCharsets.UTF_8));
                Bundle req = new Bundle();
                for (Iterator<String> it = o.keys(); it.hasNext(); ) {
                    String k = it.next();
                    req.putString(k, o.getString(k));
                }
                req.putString("delete", "1");
                Bundle reply = send(ctx, req);
                String sender = req.getString("sender");
                if (reply != null) {
                    ok++;
                    Slog.d(TAG, "unregistered sender " + sender + " (" + pkg + ", space " + userId + ") reply=" + reply.keySet());
                } else {
                    Slog.w(TAG, "no reply for sender " + sender + " (" + pkg + ", space " + userId + ")");
                }
            } catch (Throwable t) {
                Slog.w(TAG, "unregister failed: " + t);
            }
            f.delete();
        }
        FileUtils.deleteDir(root);
        return ok;
    }

    /** 기록해 둔 등록 요청 (시험용: 디버그 화면에서 삭제가 실제로 먹는지 확인) */
    public static Bundle recorded(int userId, String pkg, String sender) {
        try {
            File f = file(userId, pkg, sender, "*");
            JSONObject o = new JSONObject(new String(FileUtils.toByteArray(f), StandardCharsets.UTF_8));
            Bundle req = new Bundle();
            for (Iterator<String> it = o.keys(); it.hasNext(); ) {
                String k = it.next();
                req.putString(k, o.getString(k));
            }
            return req;
        } catch (Throwable t) {
            return null;
        }
    }

    /** GMS 등록 서비스의 메신저로 요청 하나를 보내고 응답(data)을 기다린다 */
    public static Bundle send(Context ctx, Bundle req) throws InterruptedException {
        ctx = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        HandlerThread ht = new HandlerThread("push-unreg");
        ht.start();
        AtomicReference<Bundle> result = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        final int requestId = (int) (System.nanoTime() & 0x7fffffff);
        Messenger replyTo = new Messenger(new Handler(ht.getLooper(), msg -> {
            if (msg.arg1 == requestId) {
                Bundle d = msg.getData();
                result.set(d == null ? null : (d.getBundle("data") != null ? d.getBundle("data") : d));
                done.countDown();
            }
            return true;
        }));
        CountDownLatch bound = new CountDownLatch(1);
        AtomicReference<Messenger> gms = new AtomicReference<>();
        ServiceConnection conn = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder service) {
                gms.set(new Messenger(service));
                bound.countDown();
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
            }
        };
        try {
            Intent i = new Intent(REGISTER).setPackage(GMS);
            if (!ctx.bindService(i, conn, Context.BIND_AUTO_CREATE)) return null;
            if (!bound.await(5, TimeUnit.SECONDS) || gms.get() == null) return null;
            Message m = Message.obtain();
            m.what = WHAT_TWO_WAY;
            m.arg1 = requestId;
            m.replyTo = replyTo;
            Bundle wrap = new Bundle();
            wrap.putString("pkg", ctx.getPackageName());
            wrap.putBoolean("oneWay", false);
            wrap.putBundle("data", req);
            m.setData(wrap);
            gms.get().send(m);
            done.await(8, TimeUnit.SECONDS);
            return result.get();
        } catch (Throwable t) {
            Slog.w(TAG, "send failed: " + t);
            return null;
        } finally {
            try {
                ctx.unbindService(conn);
            } catch (Throwable ignored) {
            }
            ht.quitSafely();
        }
    }
}
