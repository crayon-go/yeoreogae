package kr.yeoreogae.demo;
import android.app.Activity; import android.content.Intent; import android.net.Uri; import android.os.Bundle; import android.util.Log;
import android.widget.TextView; import java.io.InputStream; import java.util.ArrayList;
/** 공유받은 파일을 읽어 바이트 수를 보여 준다 (여러개 D7 시험용) */
public class ShareActivity extends Activity {
  @Override protected void onCreate(Bundle b) { super.onCreate(b);
    Intent i = getIntent(); ArrayList<Uri> uris = new ArrayList<>();
    if (Intent.ACTION_SEND_MULTIPLE.equals(i.getAction())) { ArrayList<Uri> l = i.getParcelableArrayListExtra(Intent.EXTRA_STREAM); if (l != null) uris.addAll(l); }
    else { Uri u = i.getParcelableExtra(Intent.EXTRA_STREAM); if (u != null) uris.add(u); }
    StringBuilder sb = new StringBuilder("받음 " + i.getAction() + " " + i.getType() + "\ntext=" + i.getStringExtra(Intent.EXTRA_TEXT) + "\n");
    for (Uri u : uris) { long n = 0; String err = null;
      try (InputStream in = getContentResolver().openInputStream(u)) { byte[] buf = new byte[8192]; int r; while ((r = in.read(buf)) > 0) n += r; }
      catch (Exception e) { err = e.toString(); }
      sb.append(u).append(" → ").append(err != null ? "ERR " + err : n + " bytes").append('\n'); }
    Log.i("ShareTest", sb.toString());
    TextView t = new TextView(this); t.setText(sb); t.setTextSize(16); t.setPadding(40, 160, 40, 40); setContentView(t); }
}
