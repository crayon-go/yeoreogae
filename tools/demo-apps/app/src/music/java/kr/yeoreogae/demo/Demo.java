package kr.yeoreogae.demo;
import android.app.Activity; import android.content.Intent; import android.graphics.Color; import android.os.Handler; import android.os.Looper;
import android.view.Gravity; import android.widget.Button; import android.widget.LinearLayout; import android.widget.TextView;
/** Mint Music: 포그라운드 서비스(미디어 재생) 신고 동영상용. 재생을 누르면 PlayerService 가 소리를 내고 알림을 띄운다. */
public class Demo {
  public static void show(Activity a) {
    if (a.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    LinearLayout root = new LinearLayout(a); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Color.parseColor("#14121C"));
    root.setGravity(Gravity.CENTER_HORIZONTAL); root.setPadding(64, 220, 64, 64);
    TextView art = new TextView(a); art.setText("♪"); art.setTextSize(120); art.setGravity(Gravity.CENTER); art.setTextColor(Color.WHITE);
    art.setBackgroundColor(a.getColor(R.color.ic)); root.addView(art, new LinearLayout.LayoutParams(720, 720));
    TextView title = new TextView(a); title.setText(PlayerService.TRACK); title.setTextSize(24); title.setTextColor(Color.WHITE); title.setPadding(0, 64, 0, 8);
    root.addView(title);
    TextView artist = new TextView(a); artist.setText(PlayerService.ARTIST); artist.setTextSize(16); artist.setTextColor(Color.parseColor("#A9A4BD"));
    root.addView(artist);
    TextView time = new TextView(a); time.setTextSize(18); time.setTextColor(Color.parseColor("#D8D4E8")); time.setPadding(0, 48, 0, 32); root.addView(time);
    Button play = new Button(a); play.setTextSize(20); root.addView(play, new LinearLayout.LayoutParams(560, -2));
    Handler h = new Handler(Looper.getMainLooper());
    Runnable tick = new Runnable() { public void run() {
      time.setText(PlayerService.playing ? "Playing  " + PlayerService.elapsed() : "Paused");
      play.setText(PlayerService.playing ? "Pause" : "Play");
      h.postDelayed(this, 500); } };
    tick.run();
    play.setOnClickListener(v -> {
      Intent i = new Intent(a, PlayerService.class).setAction(PlayerService.playing ? PlayerService.STOP : PlayerService.PLAY);
      if (PlayerService.playing) a.startService(i); else a.startForegroundService(i);
    });
    a.setContentView(root);
  }
}
