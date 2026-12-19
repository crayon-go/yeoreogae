package top.niunaijun.blackbox.fake.delegate;

import java.io.File;

import top.niunaijun.blackbox.core.env.BEnvironment;
import top.niunaijun.blackbox.utils.FileUtils;
import top.niunaijun.blackbox.utils.Slog;

/**
 * [여러개 추가] 공간 앱이 Google Play 무결성 확인(Play Integrity)을 시도했다는 표시.
 *
 * 공간 안에서는 요청이 여러개 이름으로 가서 Google 이 APP_UID_MISMATCH(-7)로 거절하고, Play 스토어도 공간에서 안 보인다.
 * 그런 앱(예: 피클, 2026-12-19)은 로그인 때 '이 기기에서는 로그인할 수 없어요'를 띄운다. 통과시키려면 다른 앱 신원을
 * 속여야 하므로 하지 않고, 사용자에게 이유를 알려 주는 데만 쓴다 (요청은 그대로 보낸다).
 */
public final class IntegrityUse {
    private static final String TAG = "IntegrityUse";

    private IntegrityUse() {
    }

    private static File file(int userId, String pkg) {
        return new File(BEnvironment.getVirtualRoot(), "integrity/" + userId + "/" + pkg);
    }

    /** 공간 프로세스: 무결성 확인 서비스에 붙으려 할 때 */
    public static void mark(int userId, String pkg) {
        if (pkg == null || userId < 0) return;
        try {
            File f = file(userId, pkg);
            if (f.exists()) return;
            FileUtils.mkdirs(f.getParentFile());
            FileUtils.writeToFile(String.valueOf(System.currentTimeMillis()).getBytes(), f);
            Slog.d(TAG, "Play Integrity used by " + pkg + " (space " + userId + ")");
        } catch (Throwable t) {
            Slog.w(TAG, "mark failed: " + t);
        }
    }

    /** 여러개 본체: 이 공간 앱이 무결성 확인을 쓴 적이 있는지 */
    public static boolean used(int userId, String pkg) {
        return pkg != null && file(userId, pkg).exists();
    }

    /** 공간(pkg 가 null 이면 그 공간 전체)을 지울 때 */
    public static void clear(int userId, String pkg) {
        if (pkg == null) FileUtils.deleteDir(new File(BEnvironment.getVirtualRoot(), "integrity/" + userId));
        else file(userId, pkg).delete();
    }

    /** 공간 프로세스: 지금 호출이 무결성 확인 라이브러리(com.google.android.play.core.integrity 등)에서 왔으면 표시 */
    public static void markIfCalledFromIntegrity() {
        try {
            for (StackTraceElement e : new Throwable().getStackTrace()) {
                String c = e.getClassName();
                // 엔진·여러개 자신의 코드는 빼고 공간 앱 쪽 호출만 본다
                if (c.startsWith("top.niunaijun.") || c.startsWith("kr.yeoreogae.")) continue;
                if (c.toLowerCase(java.util.Locale.ROOT).contains("integrity")) {
                    mark(top.niunaijun.blackbox.app.BActivityThread.getUserId(),
                            top.niunaijun.blackbox.app.BActivityThread.getAppPackageName());
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** 무결성 확인 서비스로 가는 연결인지 (Play 스토어의 클래식·표준·Express 무결성 서비스) */
    public static boolean isIntegrityIntent(android.content.Intent intent) {
        if (intent == null) return false;
        android.content.ComponentName c = intent.getComponent();
        String action = intent.getAction();
        String cls = c == null ? "" : c.getClassName().toLowerCase(java.util.Locale.ROOT);
        String act = action == null ? "" : action.toLowerCase(java.util.Locale.ROOT);
        return cls.contains("integrity") || act.contains("integrity");
    }
}
