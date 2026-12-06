package kr.yeoreogae.demo;
import android.app.Notification; import android.app.NotificationChannel; import android.app.NotificationManager; import android.app.Service;
import android.content.Intent; import android.content.pm.ServiceInfo; import android.os.IBinder; import android.util.Log;
/** mode: media(종류 지정) / data(종류 지정) / manifest(종류 안 줌) */
public class FgsService extends Service {
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public int onStartCommand(Intent intent, int flags, int id) {
    String mode = intent == null ? "media" : intent.getStringExtra("mode");
    getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("fgs", "FGS 시험", NotificationManager.IMPORTANCE_LOW));
    Notification n = new Notification.Builder(this, "fgs").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("FGS 시험: " + mode).build();
    try {
      if ("manifest".equals(mode)) startForeground(7, n);
      else startForeground(7, n, "data".equals(mode) ? ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC : ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
      Log.i("FgsTest", "OK mode=" + mode + " type=" + getForegroundServiceType());
    } catch (Throwable t) { Log.e("FgsTest", "FAIL mode=" + mode, t); }
    return START_NOT_STICKY;
  }
}
