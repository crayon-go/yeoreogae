package top.niunaijun.blackbox.core.system.notification;

import org.json.JSONObject;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.utils.FileUtils;

/**
 * [여러개 추가] 메인 프로세스가 쓰는 files/space_meta.json 을 읽어
 * 엔진(:black 프로세스)이 공간 이름·알림 끄기 설정을 알 수 있게 한다.
 * 형식: { "<userId>": { "name": "피클 1", "muted": false, "locked": true, "lockedText": "새 알림이 있어요 (잠긴 공간)" } }
 */
public final class SpaceMeta {
    public static final String EXTRA_USER_ID = "kr.yeoreogae.extra.USER_ID";
    public static final String EXTRA_PACKAGE = "kr.yeoreogae.extra.PACKAGE";

    public static final class Entry {
        public final String name;
        public final boolean muted;
        /** 잠근 공간: 잠금 화면에 알림 내용을 보이지 않는다 */
        public final boolean locked;
        public final String lockedText;

        Entry(String name, boolean muted, boolean locked, String lockedText) {
            this.name = name;
            this.muted = muted;
            this.locked = locked;
            this.lockedText = lockedText;
        }
    }

    private static long sLoadedAt = -1;
    private static Map<Integer, Entry> sCache = new HashMap<>();

    private SpaceMeta() {
    }

    private static File file() {
        return new File(BlackBoxCore.getContext().getFilesDir(), "space_meta.json");
    }

    public static synchronized Entry get(int userId) {
        try {
            File f = file();
            long modified = f.exists() ? f.lastModified() : 0;
            if (modified != sLoadedAt) {
                Map<Integer, Entry> map = new HashMap<>();
                if (f.exists()) {
                    JSONObject root = new JSONObject(new String(FileUtils.toByteArray(f), StandardCharsets.UTF_8));
                    java.util.Iterator<String> keys = root.keys();
                    while (keys.hasNext()) {
                        String k = keys.next();
                        JSONObject o = root.getJSONObject(k);
                        map.put(Integer.parseInt(k), new Entry(o.optString("name", null), o.optBoolean("muted", false),
                                o.optBoolean("locked", false), o.optString("lockedText", null)));
                    }
                }
                sCache = map;
                sLoadedAt = modified;
            }
        } catch (Throwable ignored) {
        }
        return sCache.get(userId);
    }
}
