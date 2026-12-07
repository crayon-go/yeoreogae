package top.niunaijun.blackbox.fake.delegate;

import android.content.IIntentReceiver;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Process;
import android.os.RemoteException;

import java.lang.reflect.Method;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

import black.android.content.BRIIntentReceiver;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.proxy.record.ProxyBroadcastRecord;
import top.niunaijun.blackbox.utils.Slog;


public class InnerReceiverDelegate extends IIntentReceiver.Stub {
    public static final String TAG = "InnerReceiverDelegate";

    private static final Map<IBinder, InnerReceiverDelegate> sInnerReceiverDelegate = new HashMap<>();
    private final WeakReference<IIntentReceiver> mIntentReceiver;

    private InnerReceiverDelegate(IIntentReceiver iIntentReceiver) {
        this.mIntentReceiver = new WeakReference<>(iIntentReceiver);
    }

    public static InnerReceiverDelegate getDelegate(IBinder iBinder) {
        return sInnerReceiverDelegate.get(iBinder);
    }

    public static IIntentReceiver createProxy(IIntentReceiver base) {
        if (base instanceof InnerReceiverDelegate) {
            return base;
        }
        final IBinder iBinder = base.asBinder();
        InnerReceiverDelegate delegate = sInnerReceiverDelegate.get(iBinder);
        if (delegate == null) {
            try {
                iBinder.linkToDeath(new DeathRecipient() {
                    @Override
                    public void binderDied() {
                        sInnerReceiverDelegate.remove(iBinder);
                        iBinder.unlinkToDeath(this, 0);
                    }
                }, 0);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
            delegate = new InnerReceiverDelegate(base);
            sInnerReceiverDelegate.put(iBinder, delegate);
        }
        return delegate;
    }

    @Override
    public void performReceive(Intent intent, int resultCode, String data, Bundle extras, boolean ordered, boolean sticky, int sendingUser) throws RemoteException {
        intent.setExtrasClassLoader(BlackBoxCore.getApplication().getClassLoader());
        ProxyBroadcastRecord proxyBroadcastRecord = ProxyBroadcastRecord.create(intent);
        Intent perIntent;
        if (proxyBroadcastRecord.mIntent != null) {
            proxyBroadcastRecord.mIntent.setExtrasClassLoader(BlackBoxCore.getApplication().getClassLoader());
            perIntent = proxyBroadcastRecord.mIntent;
        } else {
            perIntent = intent;
        }
        IIntentReceiver iIntentReceiver = mIntentReceiver.get();
        if (iIntentReceiver != null) {
            if (performReceiveModern(iIntentReceiver, perIntent, resultCode, data, extras, ordered, sticky, sendingUser)) return;
            BRIIntentReceiver.get(iIntentReceiver).performReceive(perIntent, resultCode, data, extras, ordered, sticky, sendingUser);
        }
    }

    /**
     * [여러개 수정] Android 14+ 에서 LoadedApk 의 InnerReceiver 는 옛 7인자 performReceive 를 받으면
     * '이미 전달됨'(assumeDelivered)으로 처리해 순서 있는 방송(SCREEN_OFF 등)의 완료를 시스템에 알리지 않는다.
     * 그러면 시스템이 ANR('응답 없음')을 낸다. 새 버전을 불러 완료를 알려야 하는 방송이면 알리게 한다.
     *
     * 시스템이 완료를 기다리는지(assumeDelivered=false)는 옛 호출로는 넘어오지 않는다. 순서 있는 방송은 당연히 기다리고,
     * 화면 꺼짐/켜짐은 순서 없이(ordered=false) 보내면서도 완료 콜백을 걸어 두어 기다린다(Android 14+ PowerManager Notifier).
     * 카카오톡 등 SCREEN_OFF 를 받는 공간 앱이 화면을 끌 때마다 '응답 없음'이 떴다.
     */
    private static final java.util.Set<String> WAITS_FOR_FINISH = new java.util.HashSet<>(java.util.Arrays.asList(
            Intent.ACTION_SCREEN_OFF, Intent.ACTION_SCREEN_ON));

    private static boolean assumeDelivered(Intent intent, boolean ordered) {
        if (ordered) return false;
        return intent == null || !WAITS_FOR_FINISH.contains(intent.getAction());
    }

    private static volatile Method sModern;
    private static volatile boolean sModernLooked;

    private static boolean performReceiveModern(IIntentReceiver r, Intent intent, int resultCode, String data,
                                                Bundle extras, boolean ordered, boolean sticky, int sendingUser) {
        if (Build.VERSION.SDK_INT < 34) return false;
        Method m = sModern;
        if (m == null && !sModernLooked) {
            sModernLooked = true;
            Class<?> c = r.getClass();
            try {
                // Android 15+: (…, ordered, sticky, assumeDelivered, sendingUser, sendingUid, sendingPackage)
                m = c.getDeclaredMethod("performReceive", Intent.class, int.class, String.class, Bundle.class,
                        boolean.class, boolean.class, boolean.class, int.class, int.class, String.class);
            } catch (Throwable ignored) {
                try {
                    // Android 14: processState 가 하나 더 있다
                    m = c.getDeclaredMethod("performReceive", Intent.class, int.class, String.class, Bundle.class,
                            boolean.class, boolean.class, boolean.class, int.class, int.class, int.class, String.class);
                } catch (Throwable t) {
                    Slog.w(TAG, "modern performReceive not found: " + t);
                }
            }
            if (m != null) {
                m.setAccessible(true);
                sModern = m;
            }
        }
        if (m == null || !m.getDeclaringClass().isInstance(r)) return false;
        try {
            if (m.getParameterTypes().length == 10) {
                m.invoke(r, intent, resultCode, data, extras, ordered, sticky, assumeDelivered(intent, ordered), sendingUser,
                        Process.INVALID_UID, null);
            } else {
                m.invoke(r, intent, resultCode, data, extras, ordered, sticky, assumeDelivered(intent, ordered), sendingUser,
                        -1 /* PROCESS_STATE_UNKNOWN */, Process.INVALID_UID, null);
            }
            return true;
        } catch (Throwable t) {
            Slog.w(TAG, "modern performReceive failed: " + t);
            return false;
        }
    }
}
