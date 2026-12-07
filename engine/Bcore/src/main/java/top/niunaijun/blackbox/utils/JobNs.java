package top.niunaijun.blackbox.utils;

import android.app.job.JobInfo;
import android.content.ComponentName;
import android.os.PersistableBundle;

import black.android.app.job.BRJobInfo;

/**
 * [여러개 수정] Android 14+ 공간 앱의 JobScheduler 작업 표식.
 *
 * 공간 앱들은 모두 호스트 uid 로 작업을 올리므로, 작업 번호가 서로(그리고 호스트와) 겹치지 않게
 * 시스템 네임스페이스를 공간마다 나눈다: {@code yrg|<userId>|<package>[|<원래 네임스페이스>]}.
 * 서비스는 :black 의 {@code ProxyJobForwarder} 로 바꾸고, 원래 서비스 클래스는 extras 에 적어 둔다
 * (시스템이 작업과 함께 저장하므로 재부팅·:black 재시작 뒤에도 어느 공간의 어느 서비스인지 안다).
 */
public final class JobNs {
    public static final String PREFIX = "yrg|";
    public static final String KEY_SERVICE = "_yrg_job_service";

    private JobNs() {
    }

    public static String encode(int userId, String pkg, String ns) {
        String base = PREFIX + userId + "|" + pkg;
        return ns == null ? base : base + "|" + ns;
    }

    /** 이 공간 앱의 네임스페이스인지 */
    public static boolean owns(String systemNs, int userId, String pkg) {
        if (systemNs == null) return false;
        String base = PREFIX + userId + "|" + pkg;
        return systemNs.equals(base) || systemNs.startsWith(base + "|");
    }

    public static final class Decoded {
        public final int userId;
        public final String pkg;
        public final String ns;

        Decoded(int userId, String pkg, String ns) {
            this.userId = userId;
            this.pkg = pkg;
            this.ns = ns;
        }
    }

    public static Decoded decode(String systemNs) {
        if (systemNs == null || !systemNs.startsWith(PREFIX)) return null;
        String[] p = systemNs.substring(PREFIX.length()).split("\\|", 3);
        if (p.length < 2) return null;
        try {
            return new Decoded(Integer.parseInt(p[0]), p[1], p.length == 3 ? p[2] : null);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 시스템이 돌려준 작업을 공간 앱이 올린 모습으로 되돌린다 (서비스·extras) */
    public static JobInfo restore(JobInfo info) {
        if (info == null) return null;
        PersistableBundle extras = info.getExtras();
        String svc = extras == null ? null : extras.getString(KEY_SERVICE);
        if (svc == null) return info;
        PersistableBundle copy = new PersistableBundle(extras);
        copy.remove(KEY_SERVICE);
        setField(info, "extras", copy);
        String pkg = svc.substring(0, Math.max(0, svc.indexOf('/')));
        String cls = svc.substring(svc.indexOf('/') + 1);
        BRJobInfo.get(info)._set_service(new ComponentName(pkg, cls));
        return info;
    }

    public static void setField(Object obj, String name, Object value) {
        try {
            java.lang.reflect.Field f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(obj, value);
        } catch (Throwable t) {
            Slog.w("JobNs", "set " + name + " failed: " + t);
        }
    }

    public static Object getField(Object obj, String name) {
        try {
            java.lang.reflect.Field f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(obj);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String serviceOf(PersistableBundle extras) {
        return extras == null ? null : extras.getString(KEY_SERVICE);
    }
}
