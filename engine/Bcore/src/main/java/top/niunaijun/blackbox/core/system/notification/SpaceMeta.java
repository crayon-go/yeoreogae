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
        /** 알림 받는 시간: 요일 비트(일=1 … 토=64, 0 = 항상), 시작·끝(0시부터 분, 끝 < 시작이면 다음 날까지) */
        public final int hoursDays;
        public final int hoursStart;
        public final int hoursEnd;
        /** [여러개 F5] 같은 앱의 몇 번째 공간인지(0 = 모름), 공간 색(ARGB, 0 = 모름), 직접 고른 아이콘 파일(없으면 null) */
        public int number;
        public int color;
        public String icon;

        Entry(String name, boolean muted, boolean locked, String lockedText, int hoursDays, int hoursStart, int hoursEnd) {
            this.name = name;
            this.muted = muted;
            this.locked = locked;
            this.lockedText = lockedText;
            this.hoursDays = hoursDays;
            this.hoursStart = hoursStart;
            this.hoursEnd = hoursEnd;
        }

        /** 지금 알림을 띄우면 안 되는지 (꺼 뒀거나, 알림 받는 시간 밖) */
        public boolean mutedNow() {
            return muted || (hoursDays != 0 && !inHours(hoursDays, hoursStart, hoursEnd, java.util.Calendar.getInstance()));
        }
    }

    /** [now]가 알림 받는 시간 안인지. 야간(끝 < 시작)은 시작한 날의 요일로 본다 */
    public static boolean inHours(int days, int start, int end, java.util.Calendar now) {
        int dow = now.get(java.util.Calendar.DAY_OF_WEEK) - 1; // 일=0 … 토=6
        int prev = (dow + 6) % 7;
        int t = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE);
        boolean today = (days & (1 << dow)) != 0;
        if (start == end) return today;
        if (start < end) return today && t >= start && t < end;
        return (today && t >= start) || ((days & (1 << prev)) != 0 && t < end);
    }

    private static long sLoadedAt = -1;
    private static Map<String, Entry> sCache = new HashMap<>();

    private SpaceMeta() {
    }

    private static File file() {
        return new File(BlackBoxCore.getContext().getFilesDir(), "space_meta.json");
    }

    /**
     * [여러개 D9] 한 공간(userId)에 앱이 여럿일 수 있어 "userId:패키지" 항목을 먼저 보고, 없으면 "userId".
     */
    public static synchronized Entry get(int userId, String packageName) {
        load();
        Entry e = packageName == null ? null : sCache.get(userId + ":" + packageName);
        return e != null ? e : sCache.get(String.valueOf(userId));
    }

    public static synchronized Entry get(int userId) {
        load();
        return sCache.get(String.valueOf(userId));
    }

    private static void load() {
        try {
            File f = file();
            long modified = f.exists() ? f.lastModified() : 0;
            if (modified != sLoadedAt) {
                Map<String, Entry> map = new HashMap<>();
                if (f.exists()) {
                    JSONObject root = new JSONObject(new String(FileUtils.toByteArray(f), StandardCharsets.UTF_8));
                    java.util.Iterator<String> keys = root.keys();
                    while (keys.hasNext()) {
                        String k = keys.next();
                        JSONObject o = root.getJSONObject(k);
                        Entry e = new Entry(o.optString("name", null), o.optBoolean("muted", false),
                                o.optBoolean("locked", false), o.optString("lockedText", null),
                                o.optInt("hoursDays", 0), o.optInt("hoursStart", 0), o.optInt("hoursEnd", 0));
                        e.number = o.optInt("number", 0);
                        e.color = o.optInt("color", 0);
                        e.icon = o.has("icon") ? o.optString("icon", null) : null;
                        map.put(k, e);
                    }
                }
                sCache = map;
                sLoadedAt = modified;
            }
        } catch (Throwable ignored) {
        }
    }
}
