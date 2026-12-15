package top.niunaijun.blackbox.utils.compat;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;


import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.core.system.notification.SpaceMeta;
import top.niunaijun.blackbox.utils.DrawableUtils;

public class TaskDescriptionCompat {
    public static ActivityManager.TaskDescription fix(ActivityManager.TaskDescription td) {
        // 여러개 자신의 화면(공간 프로세스가 아님)은 그대로 둔다 (예전엔 "[B0]여러개" 가 됐다)
        if (td == null || !BlackBoxCore.get().isBlackProcess()) return td;
        // [여러개 수정] 최근 앱 화면의 이름은 앱이 정한 것과 상관없이 늘 '앱 이름 · 공간 이름' (같은 앱 공간 여러 개를 구분)
        CharSequence appLabel = getApplicationLabel();
        String label = getTaskDescriptionLabel(BlackBoxCore.getUserId(), appLabel != null ? appLabel : td.getLabel());
        Bitmap icon = td.getIcon();
        if (icon != null) {
            return new ActivityManager.TaskDescription(label, icon, td.getPrimaryColor());
        }
        return new ActivityManager.TaskDescription(label, null, td.getPrimaryColor());
    }

    /**
     * [여러개 수정] 예전엔 "[B0]카카오톡" 처럼 엔진 내부 번호가 그대로 보였다 (삼성 최근 앱 화면은 이 이름을 보여 줌).
     * 여러개가 적어 둔 공간 이름(SpaceMeta, 알림의 공간 이름과 같은 것)을 쓴다: 이름이 앱 이름을 담고 있으면 그대로("카카오톡 2"),
     * 아니면 "카카오톡 · 업무". 공간 이름을 모르면 앱 이름만.
     */
    public static String getTaskDescriptionLabel(int userId, CharSequence label) {
        // 넘어온 이름이 여러개 자신의 이름일 때가 있어(활동이 붙기 전 컨텍스트) 공간 앱 이름을 먼저 찾는다
        CharSequence guest = getApplicationLabel();
        String app = guest != null ? guest.toString() : label == null ? "" : label.toString();
        String name = null;
        try {
            SpaceMeta.Entry meta = SpaceMeta.get(userId, BlackBoxCore.getAppPackageName());
            if (meta != null) name = meta.name;
        } catch (Throwable ignored) {
        }
        if (name == null || name.isEmpty()) return app;
        if (app.isEmpty() || name.contains(app)) return name;
        return app + " · " + name;
    }

    private static CharSequence getApplicationLabel() {
        try {
            PackageManager pm = BlackBoxCore.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(BlackBoxCore.getAppPackageName(), 0));
        } catch (Throwable e) {
            return null;
        }
    }

    private static Drawable getApplicationIcon() {
        try {
            
            return null;
        } catch (Exception ignore) {
            return null;
        }
    }
}
