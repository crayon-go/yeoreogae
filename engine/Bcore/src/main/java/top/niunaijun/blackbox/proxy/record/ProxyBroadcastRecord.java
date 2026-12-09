package top.niunaijun.blackbox.proxy.record;

import android.content.Intent;


public class ProxyBroadcastRecord {
    public Intent mIntent;
    public int mUserId;

    public ProxyBroadcastRecord(Intent intent, int userId) {
        mIntent = intent;
        mUserId = userId;
    }

    public static void saveStub(Intent shadow, Intent target, int userId) {
        shadow.putExtra("_B_|_target_", target);
        shadow.putExtra("_B_|_user_id_", userId);
    }

    /** [여러개 수정] PendingIntent 로 온 것: 0 브로드캐스트, 1 서비스, 2 포그라운드 서비스 (-1 = 보통 브로드캐스트) */
    public static void markPending(Intent shadow, int kind) {
        shadow.putExtra("_B_|_pending_", kind);
    }

    public static int pendingKind(Intent shadow) {
        return shadow.getIntExtra("_B_|_pending_", -1);
    }

    /** 보낼 때 채워 넣은 추가 정보(알림 답장 입력 등)를 원래 인텐트로 옮긴다 */
    public static void copyFillIn(Intent shadow, Intent target) {
        android.os.Bundle ex = shadow.getExtras();
        if (ex != null) {
            for (String k : new java.util.ArrayList<>(ex.keySet())) if (k.startsWith("_B_|")) ex.remove(k);
            if (!ex.isEmpty()) target.putExtras(ex);
        }
        if (shadow.getClipData() != null && target.getClipData() == null) target.setClipData(shadow.getClipData());
    }

    public static ProxyBroadcastRecord create(Intent intent) {
        Intent target = intent.getParcelableExtra("_B_|_target_");
        int userId = intent.getIntExtra("_B_|_user_id_", 0);
        return new ProxyBroadcastRecord(target, userId);
    }

    @Override
    public String toString() {
        return "ProxyBroadcastRecord{" +
                "mIntent=" + mIntent +
                ", mUserId=" + mUserId +
                '}';
    }
}
