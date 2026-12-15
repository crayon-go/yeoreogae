package kr.yeoreogae.demo;
import android.app.Notification; import android.app.NotificationChannel; import android.app.NotificationManager; import android.app.PendingIntent; import android.app.Service;
import android.content.Intent; import android.content.pm.ServiceInfo; import android.media.AudioAttributes; import android.media.AudioFormat; import android.media.AudioTrack;
import android.os.Handler; import android.os.IBinder; import android.os.Looper; import android.os.SystemClock;
/** 실제로 소리를 내는 미디어 재생 포그라운드 서비스 (짧은 멜로디를 만들어 반복 재생) */
public class PlayerService extends Service {
  static final String PLAY = "play", STOP = "stop", TRACK = "Calm Waves", ARTIST = "Mint Music · Demo track";
  static volatile boolean playing; static long startedAt;
  private Thread audio; private final Handler h = new Handler(Looper.getMainLooper());
  static String elapsed() { long s = (SystemClock.elapsedRealtime() - startedAt) / 1000; return String.format("%d:%02d", s / 60, s % 60); }
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public int onStartCommand(Intent intent, int flags, int id) {
    if (intent != null && STOP.equals(intent.getAction())) { stop(); return START_NOT_STICKY; }
    if (playing) return START_NOT_STICKY;
    getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("play", "Playback", NotificationManager.IMPORTANCE_LOW));
    playing = true; startedAt = SystemClock.elapsedRealtime();
    startForeground(1, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
    audio = new Thread(this::loop, "audio"); audio.start();
    h.post(new Runnable() { public void run() { if (!playing) return; getSystemService(NotificationManager.class).notify(1, note()); h.postDelayed(this, 1000); } });
    return START_NOT_STICKY;
  }
  private Notification note() {
    PendingIntent open = PendingIntent.getActivity(this, 0, getPackageManager().getLaunchIntentForPackage(getPackageName()), PendingIntent.FLAG_IMMUTABLE);
    PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this, PlayerService.class).setAction(STOP), PendingIntent.FLAG_IMMUTABLE);
    return new Notification.Builder(this, "play").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(TRACK)
      .setContentText(ARTIST + "  ·  " + elapsed()).setOngoing(true).setContentIntent(open)
      .addAction(new Notification.Action.Builder(null, "Pause", stop).build()).build();
  }
  private void loop() {
    int rate = 44100;
    AudioTrack t = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
      .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
      .setBufferSizeInBytes(rate).setTransferMode(AudioTrack.MODE_STREAM).build();
    t.play();
    double[] notes = {523.25, 659.25, 783.99, 659.25, 587.33, 698.46, 880.0, 698.46}; // 부드러운 아르페지오
    int n = rate / 3; short[] buf = new short[n];
    for (int k = 0; playing; k++) {
      double f = notes[k % notes.length];
      for (int i = 0; i < n; i++) { double env = Math.min(1, i / 800.0) * Math.exp(-3.0 * i / n); buf[i] = (short) (Math.sin(2 * Math.PI * f * i / rate) * env * 9000); }
      t.write(buf, 0, n);
    }
    t.stop(); t.release();
  }
  private void stop() { playing = false; h.removeCallbacksAndMessages(null); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); }
  @Override public void onDestroy() { playing = false; h.removeCallbacksAndMessages(null); super.onDestroy(); }
}
