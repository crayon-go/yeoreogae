package top.niunaijun.blackbox.proxy;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.RemoteException;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.entity.am.PendingResultData;
import top.niunaijun.blackbox.proxy.record.ProxyBroadcastRecord;


public class ProxyBroadcastReceiver extends BroadcastReceiver {
    public static final String TAG = "ProxyBroadcastReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        intent.setExtrasClassLoader(context.getClassLoader());
        ProxyBroadcastRecord record = ProxyBroadcastRecord.create(intent);
        if (record.mIntent == null) {
            return;
        }
        int pending = ProxyBroadcastRecord.pendingKind(intent);
        if (pending >= 0) ProxyBroadcastRecord.copyFillIn(intent, record.mIntent);
        if (pending == 1 || pending == 2) {
            // [여러개 수정] 공간 앱의 서비스 PendingIntent: 이 프로세스(엔진 서버)에서 바로 공간 서비스를 시작
            try {
                top.niunaijun.blackbox.core.system.am.BActivityManagerService.get()
                        .startService(record.mIntent, null, pending == 2, record.mUserId);
            } catch (Throwable e) {
                android.util.Log.w(TAG, "pending service failed", e);
            }
            return;
        }
        PendingResult pendingResult = goAsync();
        try {
            PendingResultData prd = new PendingResultData(pendingResult);
            BlackBoxCore.getBActivityManager().scheduleBroadcastReceiver(record.mIntent, prd, record.mUserId);
        } catch (Throwable e) {
            android.util.Log.w(TAG, "schedule failed", e);
            pendingResult.finish();
        }
    }
}