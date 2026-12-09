package kr.yeoreogae.demo;
import android.app.Notification; import android.app.NotificationChannel; import android.app.NotificationManager; import android.app.PendingIntent; import android.app.Service;
import android.content.Intent; import android.content.pm.ServiceInfo; import android.os.IBinder;
import java.io.File; import java.io.FileOutputStream;
/** 데이터 동기화 포그라운드 서비스: 백업 파일을 1MB 씩 써 가며(약 60초) 진행 알림을 갱신하고, 끝나면 포그라운드를 내린다. */
public class BackupService extends Service {
  static final int TOTAL_MB = 120;
  static volatile boolean running; static volatile int percent;
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public int onStartCommand(Intent intent, int flags, int id) {
    if (running) return START_NOT_STICKY;
    getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("sync", "Backup", NotificationManager.IMPORTANCE_LOW));
    running = true; percent = 0;
    startForeground(2, note(0, false), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
    new Thread(this::work, "backup").start();
    return START_NOT_STICKY;
  }
  private Notification note(int p, boolean done) {
    PendingIntent open = PendingIntent.getActivity(this, 0, getPackageManager().getLaunchIntentForPackage(getPackageName()), PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b = new Notification.Builder(this, "sync").setContentIntent(open)
      .setSmallIcon(done ? android.R.drawable.stat_sys_upload_done : android.R.drawable.stat_sys_upload);
    if (done) return b.setContentTitle("Backup complete").setContentText(TOTAL_MB + " MB backed up").build();
    return b.setContentTitle("Backing up photos").setContentText(p + "%  ·  " + (TOTAL_MB * p / 100) + " / " + TOTAL_MB + " MB").setProgress(100, p, false).setOngoing(true).build();
  }
  private void work() {
    File f = new File(getFilesDir(), "backup.bin"); byte[] chunk = new byte[1 << 20];
    NotificationManager nm = getSystemService(NotificationManager.class);
    try (FileOutputStream out = new FileOutputStream(f)) {
      for (int i = 1; i <= TOTAL_MB; i++) {
        out.write(chunk); out.flush(); Thread.sleep(500);
        int p = i * 100 / TOTAL_MB; if (p != percent) { percent = p; nm.notify(2, note(p, false)); }
      }
    } catch (Exception ignored) { }
    f.delete();
    running = false; percent = 100;
    stopForeground(STOP_FOREGROUND_REMOVE);
    nm.notify(3, note(100, true));
    stopSelf();
  }
}
