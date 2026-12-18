package top.niunaijun.blackbox.core.system.notification;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationChannelGroup;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;

import java.util.Set;

import top.niunaijun.blackbox.utils.Slog;

/**
 * [여러개 추가] 공간 앱 알림·채널 정리 (어느 프로세스에서든: 알림은 모두 여러개 이름으로 올라가 있다).
 *
 * 알림은 올릴 때 붙인 extras(SpaceMeta.EXTRA_USER_ID / EXTRA_PACKAGE)로 어느 공간·앱 것인지 안다.
 * 채널·묶음은 이름 끝의 "@black-<사용자>" / "@black-group-<사용자>" 로 어느 공간 것인지 안다
 * (채널 이름에는 앱 이름이 없어서 같은 공간의 앱 하나만 지울 때는 채널을 못 고른다).
 */
public final class SpaceNotifications {
    private static final String TAG = "SpaceNotifications";

    private SpaceNotifications() {
    }

    private static NotificationManager nm(Context c) {
        return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    /**
     * 그 공간 앱이 올린 알림을 지운다.
     * @param onlyOngoing true 면 계속 떠 있는 알림(포그라운드 서비스·재생 중 등)만. 공간 프로세스가 죽었을 때 쓴다
     *                    (보통 알림은 남아야 한다: 시스템이 백그라운드 공간을 정리해도 사용자가 못 본 알림이 사라지면 안 됨)
     * @return 지운 개수
     */
    public static int cancel(Context c, String pkg, int userId, boolean onlyOngoing) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return 0;
        int n = 0;
        try {
            NotificationManager nm = nm(c);
            for (StatusBarNotification sbn : nm.getActiveNotifications()) {
                Notification no = sbn.getNotification();
                Bundle x = no == null ? null : no.extras;
                if (x == null || x.getInt(SpaceMeta.EXTRA_USER_ID, -1) != userId) continue;
                if (pkg != null && !pkg.equals(x.getString(SpaceMeta.EXTRA_PACKAGE))) continue;
                boolean ongoing = (no.flags & (Notification.FLAG_ONGOING_EVENT | Notification.FLAG_FOREGROUND_SERVICE)) != 0;
                if (onlyOngoing && !ongoing) continue;
                nm.cancel(sbn.getTag(), sbn.getId());
                n++;
            }
        } catch (Throwable t) {
            Slog.w(TAG, "cancel failed: " + t);
        }
        return n;
    }

    /** 공간(사용자)의 채널·묶음을 모두 지운다 (공간을 통째로 지울 때) */
    public static void deleteChannels(Context c, int userId) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        try {
            NotificationManager nm = nm(c);
            String ch = BNotificationManagerService.CHANNEL_BLACK + userId;
            String gr = BNotificationManagerService.GROUP_BLACK + userId;
            for (NotificationChannel x : nm.getNotificationChannels()) {
                if (x.getId().endsWith(ch)) nm.deleteNotificationChannel(x.getId());
            }
            for (NotificationChannelGroup g : nm.getNotificationChannelGroups()) {
                if (g.getId().endsWith(gr)) nm.deleteNotificationChannelGroup(g.getId());
            }
        } catch (Throwable t) {
            Slog.w(TAG, "deleteChannels failed: " + t);
        }
    }

    /**
     * 없는 공간의 채널·묶음과 엔진이 예전에 만들던 쓰지 않는 채널(영어 내부 이름으로 설정 화면에 보이던 것)을 지운다.
     * @param liveUsers 엔진에 지금 있는 공간(사용자) 번호
     * @return 지운 채널 수
     */
    public static int deleteOrphans(Context c, Set<Integer> liveUsers) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || liveUsers == null) return 0;
        int n = 0;
        try {
            NotificationManager nm = nm(c);
            String host = c.getPackageName();
            for (NotificationChannel x : nm.getNotificationChannels()) {
                String id = x.getId();
                Integer u = userOf(id, BNotificationManagerService.CHANNEL_BLACK);
                boolean legacy = id.equals("blackbox_daemon_channel") || id.equals(host + ".blackbox_core") || id.equals(host);
                if (legacy || (u != null && !liveUsers.contains(u))) {
                    nm.deleteNotificationChannel(id);
                    n++;
                }
            }
            for (NotificationChannelGroup g : nm.getNotificationChannelGroups()) {
                Integer u = userOf(g.getId(), BNotificationManagerService.GROUP_BLACK);
                if (u != null && !liveUsers.contains(u)) nm.deleteNotificationChannelGroup(g.getId());
            }
        } catch (Throwable t) {
            Slog.w(TAG, "deleteOrphans failed: " + t);
        }
        if (n > 0) Slog.d(TAG, "deleted " + n + " orphan channel(s)");
        return n;
    }

    /** "...@black-3" → 3 (묶음 "@black-group-3" 은 채널 표식과 겹치므로 따로 본다) */
    private static Integer userOf(String id, String marker) {
        if (id == null) return null;
        int i = id.lastIndexOf(marker);
        if (i < 0) return null;
        if (marker.equals(BNotificationManagerService.CHANNEL_BLACK) && id.startsWith("group-", i + marker.length())) return null;
        try {
            return Integer.parseInt(id.substring(i + marker.length()));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
