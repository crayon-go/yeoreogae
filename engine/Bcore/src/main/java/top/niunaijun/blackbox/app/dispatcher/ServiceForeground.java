package top.niunaijun.blackbox.app.dispatcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.ComponentName;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import java.util.LinkedHashMap;
import java.util.Map;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.core.system.notification.BNotificationManagerService;
import top.niunaijun.blackbox.core.system.notification.SpaceMeta;
import top.niunaijun.blackbox.fake.frameworks.BNotificationManager;
import top.niunaijun.blackbox.proxy.ProxyService;
import top.niunaijun.blackbox.utils.Slog;

/**
 * [여러개 수정] 공간 앱 서비스의 startForeground / stopForeground 를 실제 포그라운드 서비스로 잇는다 (공간 프로세스).
 *
 * 공간 앱 서비스는 엔진 안의 가상 토큰으로 붙어 있어 시스템이 모르는 서비스다. 그래서 원래는
 * {@code setServiceForeground} 가 무시돼 음악 재생·업로드가 화면을 끄면 곧 멈췄다.
 * 이제 그 공간 앱 서비스를 품고 있는 실제 스텁 서비스({@link ProxyService}$Pn)가 대신 포그라운드가 된다.
 * 알림은 일반 알림과 같은 규칙(채널 id·알림 id)으로 호스트 것으로 바꿔, 공간 앱이 같은 id 로 알림을 고치면
 * 포그라운드 알림이 그대로 바뀐다.
 *
 * 지원 종류는 데이터 동기화·미디어 재생만 (호스트가 선언·신고한 종류). 다른 종류(위치·카메라 등)는
 * 포그라운드로 만들지 않고 알림만 일반 알림으로 보여 준다 (예전과 같은 동작 + 알림).
 */
public final class ServiceForeground {
    private static final String TAG = "ServiceForeground";
    /** ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC(1) | MEDIA_PLAYBACK(2) */
    public static final int SUPPORTED = 0x1 | 0x2;
    private static final int TYPE_MANIFEST = -1;
    private static final int STOP_FOREGROUND_REMOVE = 1;
    private static final String FALLBACK_CHANNEL = "yrg_running";

    private static final class Entry {
        final int id;
        final Notification notification;
        final int type;

        Entry(int id, Notification notification, int type) {
            this.id = id;
            this.notification = notification;
            this.type = type;
        }

        boolean foreground() {
            return type != 0;
        }
    }

    /** 공간 앱 서비스 토큰 → 포그라운드 상태 (가장 최근 것이 스텁 알림) */
    private static final Map<IBinder, Entry> sEntries = new LinkedHashMap<>();
    private static final ThreadLocal<Boolean> sInside = new ThreadLocal<>();

    private ServiceForeground() {
    }

    /** 스텁 자신의 호출이면 그대로 시스템으로 보낸다 */
    public static boolean isInside() {
        return Boolean.TRUE.equals(sInside.get());
    }

    /**
     * IActivityManager.setServiceForeground(className, token, id, notification, flags[, type]) 를 처리한다.
     * @return 처리했으면 true (시스템으로 보내지 않음)
     */
    public static boolean handle(Object[] args) {
        if (args == null || args.length < 5 || !(args[1] instanceof IBinder)) return false;
        if (BActivityThread.getAppConfig() == null) return false;
        ComponentName cn = (ComponentName) args[0];
        IBinder token = (IBinder) args[1];
        int id = (Integer) args[2];
        Notification n = (Notification) args[3];
        int flags = (Integer) args[4];
        int type = args.length >= 6 && args[5] instanceof Integer ? (Integer) args[5] : TYPE_MANIFEST;
        try {
            synchronized (sEntries) {
                if (n != null && id != 0) start(cn, token, id, n, type);
                else stop(token, flags);
            }
        } catch (RuntimeException e) {
            // ForegroundServiceStartNotAllowedException 등은 실제 앱처럼 공간 앱에 그대로 던진다
            Slog.w(TAG, "foreground failed: " + e);
            throw e;
        }
        return true;
    }

    /** 공간 앱 서비스가 끝나면 그 포그라운드도 끝낸다 (안드로이드도 서비스가 끝나면 알림을 지운다) */
    public static void onServiceGone(Service service) {
        IBinder token = tokenOf(service);
        if (token == null) return;
        synchronized (sEntries) {
            if (sEntries.containsKey(token)) stop(token, STOP_FOREGROUND_REMOVE);
        }
    }

    /** 스텁이 시스템에 의해 포그라운드에서 내려가거나 끝나면 기록을 비운다 */
    public static void onStubStopped() {
        synchronized (sEntries) {
            for (Entry e : sEntries.values()) {
                if (!e.foreground()) cancelPlain(e.id);
            }
            sEntries.clear();
        }
    }

    private static void start(ComponentName cn, IBinder token, int id, Notification n, int requested) {
        int type = resolveType(cn, requested);
        int hostId = BNotificationManagerService.getNotificationId(BActivityThread.getUserId(), id, BActivityThread.getAppPackageName());
        ProxyService stub = ProxyService.current();
        if (type == 0 || stub == null) {
            if (stub == null) Slog.w(TAG, "no stub service for " + cn);
            else Slog.d(TAG, "type " + requested + " not supported, plain notification for " + cn);
            Entry old = sEntries.put(token, new Entry(id, n, 0));
            if (old != null && old.foreground()) promoteTopOrStop(stub, 0);
            BNotificationManager.get().enqueueNotificationWithTag(id, null, n);
            return;
        }
        Notification hostN = toHost(n);
        sEntries.remove(token);
        sEntries.put(token, new Entry(hostId, hostN, type));
        callStub(stub, hostId, hostN, type, -1);
        Slog.d(TAG, "foreground " + cn.getClassName() + " type=" + type + " id=" + hostId);
    }

    private static void stop(IBinder token, int flags) {
        Entry e = sEntries.remove(token);
        Slog.d(TAG, "stop flags=" + flags + " known=" + (e != null) + " left=" + sEntries.size());
        if (e == null) return;
        if (!e.foreground()) {
            if ((flags & STOP_FOREGROUND_REMOVE) != 0) cancelPlain(e.id);
            return;
        }
        promoteTopOrStop(ProxyService.current(), flags);
    }

    /** 남은 포그라운드 서비스가 있으면 그 알림으로, 없으면 스텁을 포그라운드에서 내린다 */
    private static void promoteTopOrStop(ProxyService stub, int flags) {
        if (stub == null) return;
        Entry top = null;
        for (Entry e : sEntries.values()) if (e.foreground()) top = e;
        if (top != null) callStub(stub, top.id, top.notification, top.type, -1);
        else callStub(stub, 0, null, 0, flags);
    }

    private static void callStub(ProxyService stub, int id, Notification n, int type, int stopFlags) {
        sInside.set(true);
        try {
            if (n == null) {
                stub.stopForeground(stopFlags);
            } else if (Build.VERSION.SDK_INT >= 29) {
                stub.startForeground(id, n, type);
            } else {
                stub.startForeground(id, n);
            }
        } finally {
            sInside.set(false);
        }
    }

    private static int resolveType(ComponentName cn, int requested) {
        if (Build.VERSION.SDK_INT < 29) return SUPPORTED;
        int t = requested;
        if (t == TYPE_MANIFEST) {
            t = 0;
            try {
                ServiceInfo si = BlackBoxCore.getBPackageManager().getServiceInfo(cn, 0, BActivityThread.getUserId());
                if (si != null) t = si.getForegroundServiceType();
            } catch (Throwable ignored) {
            }
            // 종류를 적지 않은 옛 앱: 쓸 수 있는 종류 모두로
            if (t == 0) return SUPPORTED;
        }
        return t & SUPPORTED;
    }

    /** 일반 알림과 같은 규칙으로 채널을 호스트 채널로 바꾼다. 채널이 없으면 '실행 중' 채널을 만든다 */
    private static Notification toHost(Notification n) {
        int userId = BActivityThread.getUserId();
        String pkg = BActivityThread.getAppPackageName();
        try {
            if (n.extras == null) n.extras = new android.os.Bundle();
            n.extras.putInt(SpaceMeta.EXTRA_USER_ID, userId);
            n.extras.putString(SpaceMeta.EXTRA_PACKAGE, pkg);
            SpaceMeta.Entry meta = SpaceMeta.get(userId, pkg);
            if (meta != null && meta.name != null) {
                CharSequence sub = n.extras.getCharSequence(Notification.EXTRA_SUB_TEXT);
                n.extras.putCharSequence(Notification.EXTRA_SUB_TEXT,
                        (sub == null || sub.length() == 0) ? meta.name : meta.name + " · " + sub);
            }
        } catch (Throwable ignored) {
        }
        if (Build.VERSION.SDK_INT >= 26) {
            String ch = n.getChannelId();
            NotificationChannel exists = ch == null ? null : BNotificationManager.get().getNotificationChannel(ch);
            if (exists == null) {
                ch = FALLBACK_CHANNEL;
                if (BNotificationManager.get().getNotificationChannel(ch) == null) {
                    NotificationChannel c = new NotificationChannel(ch,
                            BlackBoxCore.getContext().getString(top.niunaijun.blackbox.R.string.yrg_fgs_channel),
                            NotificationManager.IMPORTANCE_LOW);
                    BNotificationManager.get().createNotificationChannel(c);
                }
            }
            setChannel(n, ch + BNotificationManagerService.CHANNEL_BLACK + userId);
        }
        return n;
    }

    private static void setChannel(Notification n, String channelId) {
        try {
            java.lang.reflect.Field f = Notification.class.getDeclaredField("mChannelId");
            f.setAccessible(true);
            f.set(n, channelId);
        } catch (Throwable t) {
            Slog.w(TAG, "set channel failed: " + t);
        }
    }

    private static void cancelPlain(int id) {
        try {
            BNotificationManager.get().cancelNotificationWithTag(id, null);
        } catch (Throwable ignored) {
        }
    }

    private static IBinder tokenOf(Service service) {
        if (service == null) return null;
        try {
            java.lang.reflect.Field f = Service.class.getDeclaredField("mToken");
            f.setAccessible(true);
            return (IBinder) f.get(service);
        } catch (Throwable t) {
            return null;
        }
    }
}
