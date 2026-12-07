package top.niunaijun.blackbox.fake.service;

import android.app.job.JobInfo;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.os.IBinder;
import android.os.PersistableBundle;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import black.android.app.job.BRIJobSchedulerStub;
import black.android.app.job.BRJobInfo;
import black.android.os.BRServiceManager;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;
import top.niunaijun.blackbox.proxy.ProxyJobForwarder;
import top.niunaijun.blackbox.utils.JobNs;
import top.niunaijun.blackbox.utils.MethodParameterUtils;
import top.niunaijun.blackbox.utils.Slog;
import top.niunaijun.blackbox.utils.UIDSpoofingHelper;


public class IJobServiceProxy extends BinderInvocationStub {
    public static final String TAG = "JobServiceStub";

    public IJobServiceProxy() {
        super(BRServiceManager.get().getService(Context.JOB_SCHEDULER_SERVICE));
    }

    @Override
    protected Object getWho() {
        IBinder jobScheduler = BRServiceManager.get().getService("jobscheduler");
        return BRIJobSchedulerStub.get().asInterface(jobScheduler);
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        replaceSystemService(Context.JOB_SCHEDULER_SERVICE);
    }

    /**
     * [여러개 수정] Android 14+ 는 IJobScheduler 가 (namespace, JobInfo, ...) 꼴이라 원래 코드가 JobInfo 를 못 찾고
     * 공간 앱 서비스 그대로 올려 시스템이 "uid cannot schedule job" 으로 거절했다 (WorkManager 작업이 하나도 안 돎).
     * 이제 공간마다 시스템 네임스페이스를 나누고({@link JobNs}), 서비스는 :black 의 {@link ProxyJobForwarder} 로 바꿔
     * 실행 때 그 공간 앱 프로세스로 넘긴다.
     */
    static final class Modern {
        static boolean active() {
            return Build.VERSION.SDK_INT >= 34 && BActivityThread.getAppConfig() != null;
        }

        static String ns(Object appNs) {
            return JobNs.encode(BActivityThread.getUserId(), BActivityThread.getAppPackageName(), (String) appNs);
        }

        static boolean nsFirst(Object[] args) {
            return args != null && args.length > 0 && (args[0] == null || args[0] instanceof String);
        }

        static Object schedule(Object who, Method method, Object[] args) throws Throwable {
            int ji = MethodParameterUtils.getIndex(args, JobInfo.class);
            if (ji < 0 || !nsFirst(args)) return method.invoke(who, args);
            JobInfo info = (JobInfo) args[ji];
            ComponentName svc = info.getService();
            String pkg = BActivityThread.getAppPackageName();
            if (svc == null || !pkg.equals(svc.getPackageName())) return method.invoke(who, args);

            Object oldExtras = JobNs.getField(info, "extras");
            PersistableBundle extras = info.getExtras() == null ? new PersistableBundle() : new PersistableBundle(info.getExtras());
            extras.putString(JobNs.KEY_SERVICE, svc.flattenToString());
            JobNs.setField(info, "extras", extras);
            BRJobInfo.get(info)._set_service(new ComponentName(BlackBoxCore.getHostPkg(), ProxyJobForwarder.class.getName()));
            Object oldNs = args[0];
            args[0] = ns(oldNs);
            try {
                return method.invoke(who, args);
            } catch (java.lang.reflect.InvocationTargetException e) {
                Slog.w(TAG, "schedule failed: " + e.getCause());
                throw e.getCause();
            } finally {
                // 앱이 가진 JobInfo 객체는 원래대로
                BRJobInfo.get(info)._set_service(svc);
                JobNs.setField(info, "extras", oldExtras);
                args[0] = oldNs;
            }
        }

        static Object withNs(Object who, Method method, Object[] args) throws Throwable {
            if (nsFirst(args)) args[0] = ns(args[0]);
            return method.invoke(who, args);
        }

        /** 네임스페이스 상관없이 이 공간 앱의 작업을 모두 취소 (그냥 넘기면 다른 공간·호스트 작업까지 지워진다) */
        static Object cancelAll(Object who) throws Throwable {
            Method cancelNs = who.getClass().getMethod("cancelAllInNamespace", String.class);
            for (String key : myNamespaces(who)) {
                cancelNs.invoke(who, key);
            }
            return null;
        }

        @SuppressWarnings("unchecked")
        static List<String> myNamespaces(Object who) throws Throwable {
            Method all = who.getClass().getMethod("getAllPendingJobs");
            Map<String, ?> map = (Map<String, ?>) all.invoke(who);
            List<String> out = new java.util.ArrayList<>();
            if (map == null) return out;
            for (String key : map.keySet()) {
                if (JobNs.owns(key, BActivityThread.getUserId(), BActivityThread.getAppPackageName())) out.add(key);
            }
            return out;
        }

        static void restoreSlice(Object slice) {
            if (slice == null) return;
            List<?> list = black.android.content.pm.BRParceledListSlice.get(slice).getList();
            if (list == null) return;
            for (Object o : list) {
                if (o instanceof JobInfo) JobNs.restore((JobInfo) o);
            }
        }

        @SuppressWarnings("unchecked")
        static Object getAllPendingJobs(Object who, Method method, Object[] args) throws Throwable {
            Map<String, Object> map = (Map<String, Object>) method.invoke(who, args);
            Map<String, Object> out = new HashMap<>();
            if (map == null) return out;
            for (Map.Entry<String, Object> e : map.entrySet()) {
                JobNs.Decoded d = JobNs.decode(e.getKey());
                if (d == null || d.userId != BActivityThread.getUserId()
                        || !d.pkg.equals(BActivityThread.getAppPackageName())) continue;
                restoreSlice(e.getValue());
                out.put(d.ns, e.getValue());
            }
            return out;
        }
    }

    @ProxyMethod("cancelAllInNamespace")
    public static class CancelAllInNamespace extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return Modern.active() ? Modern.withNs(who, method, args) : method.invoke(who, args);
        }
    }

    @ProxyMethod("getAllPendingJobs")
    public static class GetAllPendingJobs extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (!Modern.active() || method.getReturnType() != Map.class) return method.invoke(who, args);
            return Modern.getAllPendingJobs(who, method, args);
        }
    }

    @ProxyMethod("getAllPendingJobsInNamespace")
    public static class GetAllPendingJobsInNamespace extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (!Modern.active()) return method.invoke(who, args);
            Object slice = Modern.withNs(who, method, args);
            Modern.restoreSlice(slice);
            return slice;
        }
    }

    @ProxyMethod("getPendingJob")
    public static class GetPendingJob extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (!Modern.active()) return method.invoke(who, args);
            Object r = Modern.withNs(who, method, args);
            return r instanceof JobInfo ? JobNs.restore((JobInfo) r) : r;
        }
    }

    @ProxyMethod("getPendingJobReason")
    public static class GetPendingJobReason extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return Modern.active() ? Modern.withNs(who, method, args) : method.invoke(who, args);
        }
    }

    @ProxyMethod("getPendingJobReasons")
    public static class GetPendingJobReasons extends GetPendingJobReason {
    }

    @ProxyMethod("getPendingJobReasonsHistory")
    public static class GetPendingJobReasonsHistory extends GetPendingJobReason {
    }

    @ProxyMethod("canRunUserInitiatedJobs")
    public static class CanRunUserInitiatedJobs extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            MethodParameterUtils.replaceFirstAppPkg(args);
            return method.invoke(who, args);
        }
    }

    @ProxyMethod("hasRunUserInitiatedJobsPermission")
    public static class HasRunUserInitiatedJobsPermission extends CanRunUserInitiatedJobs {
    }

    @ProxyMethod("schedule")
    public static class Schedule extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (Modern.active()) return Modern.schedule(who, method, args);
            try {
                
                if (args == null || args.length == 0) {
                    Slog.w(TAG, "Schedule: No arguments provided, returning RESULT_FAILURE");
                    return 0; 
                }
                
                if (args[0] == null) {
                    Slog.w(TAG, "Schedule: args[0] is null, returning RESULT_FAILURE");
                    return 0; 
                }
                
                if (!(args[0] instanceof JobInfo)) {
                    Slog.w(TAG, "Schedule: args[0] is not JobInfo: " + args[0].getClass().getSimpleName());
                    
                    return handleNonJobInfoSchedule(who, method, args);
                }
                
                JobInfo jobInfo = (JobInfo) args[0];
                Slog.d(TAG, "Schedule: Processing JobInfo for package: " + jobInfo.getService().getPackageName());
                
                
                try {
                    JobInfo proxyJobInfo = BlackBoxCore.getBJobManager().schedule(jobInfo);
                    if (proxyJobInfo != null) {
                        args[0] = proxyJobInfo;
                        Slog.d(TAG, "Schedule: Successfully created proxy JobInfo");
                        return method.invoke(who, args);
                    }
                } catch (Exception e) {
                    Slog.w(TAG, "Schedule: BlackBox job manager failed, trying system fallback", e);
                }
                
                
                return scheduleWithUIDSpoofing(who, method, args, jobInfo);
                
            } catch (Exception e) {
                Slog.e(TAG, "Schedule: Error processing job", e);
                
                
                if (isUIDValidationError(e)) {
                    Slog.w(TAG, "UID validation failed for job scheduling, returning RESULT_FAILURE: " + e.getCause().getMessage());
                    return 0; 
                }
                
                
                try {
                    return method.invoke(who, args);
                } catch (Exception fallbackException) {
                    Slog.e(TAG, "Schedule: Fallback also failed", fallbackException);
                    return 0; 
                }
            }
        }
        
        
        private Object handleNonJobInfoSchedule(Object who, Method method, Object[] args) throws Throwable {
            try {
                
                if (args[0] instanceof String) {
                    String workId = (String) args[0];
                    Slog.d(TAG, "Schedule: Handling WorkManager string ID: " + workId);
                    
                    
                    JobInfo minimalJobInfo = createMinimalJobInfo(workId);
                    if (minimalJobInfo != null) {
                        args[0] = minimalJobInfo;
                        return method.invoke(who, args);
                    }
                }
                
                
                return method.invoke(who, args);
            } catch (Exception e) {
                Slog.w(TAG, "Schedule: Failed to handle non-JobInfo schedule", e);
                return 0; 
            }
        }
        
        
        private Object scheduleWithUIDSpoofing(Object who, Method method, Object[] args, JobInfo jobInfo) throws Throwable {
            try {
                
                String targetPackage = jobInfo.getService().getPackageName();
                Slog.d(TAG, "Schedule: Attempting UID spoofing for package: " + targetPackage);
                
                
                UIDSpoofingHelper.logUIDInfo("job_schedule", targetPackage);
                
                
                if (UIDSpoofingHelper.needsUIDSpoofing("job_schedule", targetPackage)) {
                    Slog.d(TAG, "Schedule: UID spoofing needed, attempting to bypass validation");
                    
                    
                    
                    Slog.w(TAG, "Schedule: UID spoofing not fully implemented, returning RESULT_FAILURE");
                    return 0; 
                } else {
                    Slog.d(TAG, "Schedule: No UID spoofing needed, proceeding normally");
                    return method.invoke(who, args);
                }
                
            } catch (Exception e) {
                Slog.w(TAG, "Schedule: UID spoofing failed", e);
                return 0; 
            }
        }
        
        
        private JobInfo createMinimalJobInfo(String workId) {
            try {
                
                
                Slog.d(TAG, "Schedule: Creating minimal JobInfo for work ID: " + workId);
                return null; 
            } catch (Exception e) {
                Slog.w(TAG, "Schedule: Failed to create minimal JobInfo", e);
                return null;
            }
        }
        
        
        private boolean isUIDValidationError(Exception e) {
            if (e.getCause() instanceof IllegalArgumentException) {
                String message = e.getCause().getMessage();
                return message != null && message.contains("cannot schedule job");
            }
            
            if (e.getCause() instanceof android.os.RemoteException) {
                String message = e.getCause().getMessage();
                return message != null && message.contains("cannot schedule job");
            }
            
            return false;
        }
    }

    @ProxyMethod("cancel")
    public static class Cancel extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (Modern.active()) return Modern.withNs(who, method, args);
            try {
                Integer jobId = (Integer) args[0];
                if (jobId == null) {
                    Slog.w(TAG, "Cancel: JobId is null");
                    return method.invoke(who, args);
                }
                
                args[0] = BlackBoxCore.getBJobManager()
                        .cancel(BActivityThread.getAppConfig().processName, jobId);
                return method.invoke(who, args);
            } catch (Exception e) {
                Slog.e(TAG, "Cancel: Error canceling job", e);
                return method.invoke(who, args);
            }
        }
    }

    @ProxyMethod("cancelAll")
    public static class CancelAll extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (Modern.active()) return Modern.cancelAll(who);
            try {
                BlackBoxCore.getBJobManager().cancelAll(BActivityThread.getAppConfig().processName);
                return method.invoke(who, args);
            } catch (Exception e) {
                Slog.e(TAG, "CancelAll: Error canceling all jobs", e);
                return method.invoke(who, args);
            }
        }
    }

    @ProxyMethod("enqueue")
    public static class Enqueue extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            if (Modern.active()) return Modern.schedule(who, method, args);
            try {
                
                if (args == null || args.length == 0) {
                    Slog.w(TAG, "Enqueue: No arguments provided, returning RESULT_FAILURE");
                    return 0; 
                }
                
                if (args[0] == null) {
                    Slog.w(TAG, "Enqueue: args[0] is null, returning RESULT_FAILURE");
                    return 0; 
                }
                
                if (!(args[0] instanceof JobInfo)) {
                    Slog.w(TAG, "Enqueue: args[0] is not JobInfo: " + args[0].getClass().getSimpleName());
                    
                    return handleNonJobInfoEnqueue(who, method, args);
                }
                
                JobInfo jobInfo = (JobInfo) args[0];
                Slog.d(TAG, "Enqueue: Processing JobInfo for package: " + jobInfo.getService().getPackageName());
                
                
                try {
                    JobInfo proxyJobInfo = BlackBoxCore.getBJobManager().schedule(jobInfo);
                    if (proxyJobInfo != null) {
                        args[0] = proxyJobInfo;
                        Slog.d(TAG, "Enqueue: Successfully created proxy JobInfo");
                        return method.invoke(who, args);
                    }
                } catch (Exception e) {
                    Slog.w(TAG, "Enqueue: BlackBox job manager failed, trying system fallback", e);
                }
                
                
                return enqueueWithUIDSpoofing(who, method, args, jobInfo);
                
            } catch (Exception e) {
                Slog.e(TAG, "Enqueue: Error processing job", e);
                
                
                if (isUIDValidationError(e)) {
                    Slog.w(TAG, "UID validation failed for job enqueuing, returning RESULT_FAILURE: " + e.getCause().getMessage());
                    return 0; 
                }
                
                
                try {
                    return method.invoke(who, args);
                } catch (Exception fallbackException) {
                    Slog.e(TAG, "Enqueue: Fallback also failed", fallbackException);
                    return 0; 
                }
            }
        }
        
        
        private Object handleNonJobInfoEnqueue(Object who, Method method, Object[] args) throws Throwable {
            try {
                
                if (args[0] instanceof String) {
                    String workId = (String) args[0];
                    Slog.d(TAG, "Enqueue: Handling WorkManager string ID: " + workId);
                    
                    
                    JobInfo minimalJobInfo = createMinimalJobInfo(workId);
                    if (minimalJobInfo != null) {
                        args[0] = minimalJobInfo;
                        return method.invoke(who, args);
                    }
                }
                
                
                return method.invoke(who, args);
            } catch (Exception e) {
                Slog.w(TAG, "Enqueue: Failed to handle non-JobInfo enqueue", e);
                return 0; 
            }
        }
        
        
        private Object enqueueWithUIDSpoofing(Object who, Method method, Object[] args, JobInfo jobInfo) throws Throwable {
            try {
                
                String targetPackage = jobInfo.getService().getPackageName();
                Slog.d(TAG, "Enqueue: Attempting UID spoofing for package: " + targetPackage);
                
                
                UIDSpoofingHelper.logUIDInfo("job_enqueue", targetPackage);
                
                
                if (UIDSpoofingHelper.needsUIDSpoofing("job_enqueue", targetPackage)) {
                    Slog.d(TAG, "Enqueue: UID spoofing needed, attempting to bypass validation");
                    
                    
                    
                    Slog.w(TAG, "Enqueue: UID spoofing not fully implemented, returning RESULT_FAILURE");
                    return 0; 
                } else {
                    Slog.d(TAG, "Enqueue: No UID spoofing needed, proceeding normally");
                    return method.invoke(who, args);
                }
                
            } catch (Exception e) {
                Slog.w(TAG, "Enqueue: UID spoofing failed", e);
                return 0; 
            }
        }
        
        
        private JobInfo createMinimalJobInfo(String workId) {
            try {
                
                
                Slog.d(TAG, "Enqueue: Creating minimal JobInfo for work ID: " + workId);
                return null; 
            } catch (Exception e) {
                Slog.w(TAG, "Enqueue: Failed to create minimal JobInfo", e);
                return null;
            }
        }
        
        
        private boolean isUIDValidationError(Exception e) {
            if (e.getCause() instanceof IllegalArgumentException) {
                String message = e.getCause().getMessage();
                return message != null && message.contains("cannot schedule job");
            }
            
            if (e.getCause() instanceof android.os.RemoteException) {
                String message = e.getCause().getMessage();
                return message != null && message.contains("cannot schedule job");
            }
            
            return false;
        }
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }
}
