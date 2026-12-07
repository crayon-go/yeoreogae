package top.niunaijun.blackbox.core.system.pm;

import android.content.pm.ComponentInfo;
import android.content.pm.PackageManager;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import top.niunaijun.blackbox.core.env.BEnvironment;
import top.niunaijun.blackbox.utils.Slog;

/**
 * [여러개 수정] 공간 앱 컴포넌트의 켜짐/꺼짐 상태 (PackageManager.setComponentEnabledSetting).
 *
 * 원래 엔진은 이 호출을 무시하고 매니페스트의 enabled="false" 도 보지 않아서, 런처 아이콘을
 * activity-alias 로 바꿔 끼우는 앱(쿠팡 등)이 꺼진 alias 로 열렸다가 스스로 다시 여는 걸 무한 반복했다.
 *
 * 공간 프로세스(설정)와 엔진 서버 프로세스(조회)가 함께 보도록 파일에 둔다. 둘 다 호스트 uid 라 접근할 수 있다.
 */
public final class ComponentStates {
    private static final String TAG = "ComponentStates";
    private static final Map<String, Entry> sCache = new HashMap<>();

    private static final class Entry {
        long modified;
        Properties props;
    }

    private ComponentStates() {
    }

    private static File file(int userId, String pkg) {
        return new File(BEnvironment.getSystemDir(), "component-state/" + userId + "_" + pkg + ".conf");
    }

    private static synchronized Properties load(int userId, String pkg) {
        File f = file(userId, pkg);
        String key = f.getPath();
        long modified = f.exists() ? f.lastModified() : 0L;
        Entry e = sCache.get(key);
        if (e != null && e.modified == modified) return e.props;
        Properties p = new Properties();
        if (modified != 0L) {
            try (FileInputStream in = new FileInputStream(f)) {
                p.load(in);
            } catch (Exception ex) {
                Slog.w(TAG, "load failed: " + ex);
            }
        }
        e = new Entry();
        e.modified = modified;
        e.props = p;
        sCache.put(key, e);
        return p;
    }

    public static int get(int userId, String pkg, String cls) {
        String v = load(userId, pkg).getProperty(cls);
        if (v == null) return PackageManager.COMPONENT_ENABLED_STATE_DEFAULT;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException ex) {
            return PackageManager.COMPONENT_ENABLED_STATE_DEFAULT;
        }
    }

    public static synchronized void set(int userId, String pkg, String cls, int state) {
        Properties p = new Properties();
        p.putAll(load(userId, pkg));
        if (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) p.remove(cls);
        else p.setProperty(cls, String.valueOf(state));
        File f = file(userId, pkg);
        File dir = f.getParentFile();
        if (dir != null && !dir.exists()) dir.mkdirs();
        File tmp = new File(f.getPath() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            p.store(out, null);
        } catch (Exception ex) {
            Slog.w(TAG, "save failed: " + ex);
            return;
        }
        if (!tmp.renameTo(f)) Slog.w(TAG, "rename failed: " + f);
        sCache.remove(f.getPath());
    }

    /** 실제로 켜져 있는지: 바꾼 상태가 있으면 그걸, 없으면 매니페스트 값을 따른다 */
    public static boolean isEnabled(ComponentInfo ci, int userId) {
        if (ci == null) return false;
        switch (get(userId, ci.packageName, ci.name)) {
            case PackageManager.COMPONENT_ENABLED_STATE_ENABLED:
                return true;
            case PackageManager.COMPONENT_ENABLED_STATE_DISABLED:
            case PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER:
            case PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED:
                return false;
            default:
                return ci.enabled;
        }
    }

    public static void clear(int userId, String pkg) {
        File f = file(userId, pkg);
        if (f.exists() && !f.delete()) Slog.w(TAG, "delete failed: " + f);
    }
}
