package top.niunaijun.blackbox.utils.compat;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.core.system.notification.SpaceMeta;

/**
 * [여러개 F5] 최근 앱 화면의 아이콘에 공간 번호 배지(공간 색 동그라미 + 흰 숫자)를 붙인다.
 * 픽셀 등 기본 런처의 최근 앱 화면은 이름 없이 아이콘만 보여 줘, 같은 앱 공간 여러 개가 똑같이 보였다.
 * 공간에 직접 고른 아이콘이 있으면 그 그림을 쓴다. 홈 화면 공간 아이콘의 배지와 같은 모양.
 * 같은 그림을 여러 번 그리지 않게 마지막 결과를 기억한다 (setTaskDescription 은 자주 불린다).
 */
public final class TaskIconBadge {
    private static String sKey;
    private static Bitmap sResult;

    private TaskIconBadge() {
    }

    /** 이 공간 프로세스의 최근 앱 아이콘. 바탕 [base]가 null 이면 공간 앱 아이콘. 공간 정보를 모르면 null (시스템 기본) */
    public static synchronized Bitmap forTask(Bitmap base) {
        try {
            String pkg = BlackBoxCore.getAppPackageName();
            int userId = BlackBoxCore.getUserId();
            SpaceMeta.Entry meta = SpaceMeta.get(userId, pkg);
            if (meta == null || meta.number <= 0) return base;
            String key = userId + "|" + pkg + "|" + meta.number + "|" + meta.color + "|" + meta.icon + "|"
                    + (base == null ? 0 : System.identityHashCode(base));
            if (key.equals(sKey) && sResult != null && !sResult.isRecycled()) return sResult;
            int size = iconSize();
            Bitmap src = custom(meta.icon, size);
            boolean round = src != null;
            if (src == null) src = base;
            if (src == null) src = appIcon(pkg, size);
            if (src == null) return base;
            Bitmap out = draw(src, round, meta.number, meta.color != 0 ? meta.color : 0xFF6B4EFF, size);
            sKey = key;
            sResult = out;
            return out;
        } catch (Throwable e) {
            return base;
        }
    }

    private static int iconSize() {
        try {
            ActivityManager am = (ActivityManager) BlackBoxCore.getContext().getSystemService(Context.ACTIVITY_SERVICE);
            int s = am.getLauncherLargeIconSize();
            if (s > 0) return s;
        } catch (Throwable ignored) {
        }
        return 192;
    }

    private static Bitmap custom(String path, int size) {
        if (path == null || path.isEmpty()) return null;
        try {
            Bitmap b = BitmapFactory.decodeFile(path);
            return b == null ? null : Bitmap.createScaledBitmap(b, size, size, true);
        } catch (Throwable e) {
            return null;
        }
    }

    private static Bitmap appIcon(String pkg, int size) {
        try {
            PackageManager pm = BlackBoxCore.getPackageManager();
            Drawable d = pm.getApplicationIcon(pm.getApplicationInfo(pkg, 0));
            if (d == null) return null;
            Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            d.setBounds(0, 0, size, size);
            d.draw(c);
            return b;
        } catch (Throwable e) {
            return null;
        }
    }

    /** 바탕 그림 + 오른쪽 아래 번호 배지 (배지 테두리는 흰색이라 어떤 바탕에서도 보임) */
    private static Bitmap draw(Bitmap src, boolean round, int number, int color, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        if (round) {
            // 직접 고른 사진은 네모라 홈 화면처럼 동그랗게
            Bitmap s = Bitmap.createScaledBitmap(src, size, size, true);
            p.setShader(new BitmapShader(s, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            c.drawCircle(size / 2f, size / 2f, size / 2f, p);
            p.setShader(null);
        } else {
            c.drawBitmap(src, null, new Rect(0, 0, size, size), p);
        }
        float r = size * 0.21f;
        float cx = size - r - size * 0.02f;
        float cy = size - r - size * 0.02f;
        p.setColor(Color.WHITE);
        c.drawCircle(cx, cy, r, p);
        p.setColor(color);
        c.drawCircle(cx, cy, r * 0.84f, p);
        String text = number > 99 ? "99" : String.valueOf(number);
        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(r * (text.length() > 1 ? 0.95f : 1.15f));
        Paint.FontMetrics fm = p.getFontMetrics();
        float baseline = cy - (fm.ascent + fm.descent) / 2f;
        c.drawText(text, cx, baseline, p);
        return out;
    }
}
