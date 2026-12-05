package kr.test.split;
import android.app.*; import android.content.Intent; import android.content.pm.ServiceInfo; import android.os.IBinder;
public class SyncService extends Service {
  @Override public int onStartCommand(Intent i, int f, int id) {
    NotificationManager nm = getSystemService(NotificationManager.class);
    nm.createNotificationChannel(new NotificationChannel("sync", "Sync", NotificationManager.IMPORTANCE_LOW));
    Notification n = new Notification.Builder(this, "sync").setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle("동기화 중").build();
    try { startForeground(99, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC); android.util.Log.i("YrgDiag", "FGS_OK"); }
    catch (Throwable e) { android.util.Log.i("YrgDiag", "FGS_FAIL " + e); }
    return START_NOT_STICKY;
  }
  @Override public IBinder onBind(Intent i) { return null; }
}
