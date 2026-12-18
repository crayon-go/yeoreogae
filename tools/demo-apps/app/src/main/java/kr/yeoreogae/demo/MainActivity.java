package kr.yeoreogae.demo;
import android.app.Activity; import android.graphics.Color; import android.os.Bundle; import android.view.Gravity;
import android.widget.LinearLayout; import android.widget.TextView; import android.widget.ScrollView;
public class MainActivity extends Activity {
  @Override protected void onCreate(Bundle b) { super.onCreate(b);
    String kind = BuildConfig.KIND;
    if (kind.equals("music") || kind.equals("drive")) { // 그 판의 Demo 화면 (다른 판에는 이 클래스가 없어 리플렉션으로 부른다)
      try { Class.forName("kr.yeoreogae.demo.Demo").getMethod("show", Activity.class).invoke(null, this); return; }
      catch (Exception e) { throw new RuntimeException(e); } }
    if (kind.equals("fgs")) { // 포그라운드 서비스 시험: 종류별로 차례로 시작해 보고 결과를 logcat(FgsTest)에 남긴다
      if (checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
      String mode = getIntent().getStringExtra("mode");
      android.content.Intent i = new android.content.Intent().setClassName(this, "kr.yeoreogae.demo.FgsService").putExtra("mode", mode == null ? "media" : mode);
      startForegroundService(i); }
    LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.parseColor("#F5F6F8"));
    TextView bar = new TextView(this); bar.setText(getString(R.string.app_name)); bar.setTextSize(22); bar.setTextColor(Color.WHITE);
    bar.setBackgroundColor(getColor(R.color.ic)); bar.setPadding(48, 150, 48, 48); root.addView(bar);
    String[] items = kind.equals("chat") ? new String[]{"오늘 회의 자료 공유 부탁드려요", "네, 정리해서 바로 올릴게요", "감사합니다! 3시에 봬요"}
      : kind.equals("todo") ? new String[]{"☐ 보고서 초안 보내기", "☐ 장보기", "☑ 운동 30분"} : new String[]{"회의 메모", "읽을 책 목록", "여행 준비물"};
    for (String s : items) { TextView t = new TextView(this); t.setText(s); t.setTextSize(17); t.setTextColor(Color.parseColor("#222222"));
      t.setBackgroundColor(Color.WHITE); t.setPadding(40, 36, 40, 36); LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(32, 24, 32, 0); root.addView(t, lp); }
    setContentView(root);
    // 엔진 시험: 채팅 판은 열 때 알림 하나를 올린다 (공간 프로세스가 죽은 뒤에도 알림이 남는지 보는 용도)
    if (kind.equals("chat")) {
      android.app.NotificationManager nm = getSystemService(android.app.NotificationManager.class);
      nm.createNotificationChannel(new android.app.NotificationChannel("messages", "메시지", android.app.NotificationManager.IMPORTANCE_DEFAULT));
      nm.notify(7, new android.app.Notification.Builder(this, "messages").setSmallIcon(android.R.drawable.stat_notify_chat)
        .setContentTitle("민트 채팅").setContentText("감사합니다! 3시에 봬요").build()); }
    // 엔진 시험: files/crash_loop 가 있으면 코루틴처럼 '잡지 못한 오류'를 메인 스레드에서 처리기에 되풀이해 보고한다
    // (스레드는 안 죽음). 엔진이 되풀이를 알아채고 앱을 끝내는지 본다 (CrashMonitor.isReportLoop)
    if (new java.io.File(getFilesDir(), "crash_loop").exists()) {
      final RuntimeException e = new RuntimeException("demo crash loop");
      final android.os.Handler h = new android.os.Handler();
      h.postDelayed(new Runnable() { public void run() {
        Thread t = Thread.currentThread(); android.util.Log.w("CrashLoopTest", "report");
        t.getUncaughtExceptionHandler().uncaughtException(t, e); h.postDelayed(this, 50); } }, 1500); } }
}
