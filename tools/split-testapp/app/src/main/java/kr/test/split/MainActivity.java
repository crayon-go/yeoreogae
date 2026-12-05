package kr.test.split;
import android.app.*; import android.os.Bundle; import android.widget.TextView; import android.content.*;
public class MainActivity extends Activity {
  static { System.loadLibrary("splittest"); }
  native String hello();
  @Override protected void onCreate(Bundle b) { super.onCreate(b);
    SharedPreferences p = getSharedPreferences("t", 0); int n = p.getInt("n", 0) + 1; p.edit().putInt("n", n).commit();
    // 코루틴처럼 "보고만" 하는 오류 (스레드는 계속 살아 있어야 정상)
    Thread.getDefaultUncaughtExceptionHandler().uncaughtException(Thread.currentThread(), new RuntimeException("reported-only #" + n));
    if (n % 2 == 0) throw new IllegalStateException("test crash #" + n);
    TextView t = new TextView(this); t.setTextSize(28);
    t.setText(hello() + "\n" + getString(R.string.greet) + "\nopen#" + n + "\n" + getApplicationInfo().dataDir);
    String diag;
    try { getWindow().setHideOverlayWindows(true); diag = "hideOverlay=OK"; } catch (Throwable e) { diag = "hideOverlay=FAIL " + e.getMessage(); }
    diag += "\nmyUid=" + android.os.Process.myUid() + " self=" + checkSelfPermission("android.permission.HIDE_OVERLAY_WINDOWS")
      + " ctxPerm=" + checkPermission("android.permission.HIDE_OVERLAY_WINDOWS", android.os.Process.myPid(), android.os.Process.myUid());
    android.util.Log.i("YrgDiag", diag);
    t.append("\n" + diag);
    setContentView(t);
    startForegroundService(new Intent(this, SyncService.class));
    NotificationManager nm = getSystemService(NotificationManager.class);
    nm.createNotificationChannel(new NotificationChannel("msg", "Messages", NotificationManager.IMPORTANCE_DEFAULT));
    PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    nm.notify(n, new Notification.Builder(this, "msg").setSmallIcon(android.R.drawable.ic_dialog_email)
      .setContentTitle("새 메시지 " + n).setContentText("open#" + n).setContentIntent(pi).setAutoCancel(true).build());
  }
}
