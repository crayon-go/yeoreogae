package kr.yeoreogae.demo;
import android.app.Activity; import android.content.Intent; import android.graphics.Color; import android.os.Handler; import android.os.Looper;
import android.widget.Button; import android.widget.LinearLayout; import android.widget.ProgressBar; import android.widget.TextView;
/** Mint Drive: 포그라운드 서비스(데이터 동기화) 신고 동영상용. 백업을 누르면 BackupService 가 파일을 쓰며 진행 알림을 띄운다. */
public class Demo {
  public static void show(Activity a) {
    if (a.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    LinearLayout root = new LinearLayout(a); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.parseColor("#F5F6F8"));
    TextView bar = new TextView(a); bar.setText(a.getString(R.string.app_name)); bar.setTextSize(22); bar.setTextColor(Color.WHITE);
    bar.setBackgroundColor(a.getColor(R.color.ic)); bar.setPadding(48, 150, 48, 48); root.addView(bar);
    LinearLayout card = new LinearLayout(a); card.setOrientation(LinearLayout.VERTICAL); card.setBackgroundColor(Color.WHITE); card.setPadding(48, 48, 48, 48);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(32, 32, 32, 0); root.addView(card, lp);
    TextView t = new TextView(a); t.setText("Photo backup  ·  " + BackupService.TOTAL_MB + " MB"); t.setTextSize(18); t.setTextColor(Color.parseColor("#222222")); card.addView(t);
    TextView st = new TextView(a); st.setTextSize(15); st.setTextColor(Color.parseColor("#666666")); st.setPadding(0, 16, 0, 24); card.addView(st);
    ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal); pb.setMax(100); card.addView(pb, new LinearLayout.LayoutParams(-1, -2));
    Button go = new Button(a); go.setText("Back up now"); go.setTextSize(17);
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2); bp.setMargins(0, 32, 0, 0); card.addView(go, bp);
    go.setOnClickListener(v -> { if (!BackupService.running) a.startForegroundService(new Intent(a, BackupService.class)); });
    Handler h = new Handler(Looper.getMainLooper());
    new Runnable() { public void run() {
      int p = BackupService.percent; pb.setProgress(p); go.setEnabled(!BackupService.running);
      st.setText(BackupService.running ? "Uploading… " + p + "%" : p >= 100 ? "Backup complete" : "Not backed up yet");
      h.postDelayed(this, 300); } }.run();
    a.setContentView(root);
  }
}
