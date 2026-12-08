package kr.yeoreogae.demo;
import android.app.Notification; import android.app.NotificationChannel; import android.app.NotificationManager; import android.app.Service;
import android.content.Intent; import android.content.pm.ServiceInfo; import android.os.Handler; import android.os.IBinder; import android.os.Looper; import android.util.Log;
/**
 * 엔진 포그라운드 서비스 시험. 시작하면 스스로 차례로 바꾼다:
 * media(종류 지정) 10초 → data(종류 지정) 10초 → manifest(종류 안 줌) 10초 → media 로 90초 유지 → stop.
 * 5초마다 'alive' 를 남겨 백그라운드에서도 계속 도는지 본다 (logcat FgsTest).
 */
public class FgsService extends Service {
  private final Handler h = new Handler(Looper.getMainLooper());
  private boolean started;
  private int beat;
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public int onStartCommand(Intent intent, int flags, int id) {
    getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("fgs", "FGS 시험", NotificationManager.IMPORTANCE_LOW));
    if (started) return START_NOT_STICKY;
    started = true;
    fg("media");
    h.postDelayed(() -> fg("data"), 10_000);
    h.postDelayed(() -> fg("manifest"), 20_000);
    h.postDelayed(() -> fg("media"), 30_000);
    h.postDelayed(() -> { stopForeground(STOP_FOREGROUND_REMOVE); Log.i("FgsTest", "STOP"); stopSelf(); }, 120_000);
    h.post(new Runnable() { public void run() { Log.i("FgsTest", "alive " + (beat++ * 5) + "s"); if (started) h.postDelayed(this, 5_000); } });
    return START_NOT_STICKY;
  }
  private void fg(String mode) {
    Notification n = new Notification.Builder(this, "fgs").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("FGS 시험: " + mode).build();
    try {
      if ("manifest".equals(mode)) startForeground(7, n);
      else startForeground(7, n, "data".equals(mode) ? ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC : ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
      Log.i("FgsTest", "OK mode=" + mode);
    } catch (Throwable t) { Log.e("FgsTest", "FAIL mode=" + mode, t); }
  }
  @Override public void onDestroy() { started = false; h.removeCallbacksAndMessages(null); Log.i("FgsTest", "destroyed"); super.onDestroy(); }
}
