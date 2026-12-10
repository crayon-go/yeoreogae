package kr.yeoreogae.data

import java.util.Base64
import org.json.JSONArray
import org.json.JSONObject

/**
 * 공간 설정 백업 (D8): 이름·색·아이콘·알림·알림 시간·잠금 + 링크 규칙을 파일 하나로.
 * 앱 안의 데이터(로그인·대화 등)는 담지 않는다 — 공간 앱이 직접 백업해야 하는 것이라 우리가 건드리지 않는다.
 * 되돌릴 때는 '같은 앱 + 같은 번호'인 공간에 덮어쓰고, 없으면(앱이 설치돼 있으면) 새로 만든다.
 */
object SpaceBackup {
    const val FORMAT = "yeoreogae-spaces"
    const val VERSION = 1
    /** 받아 줄 파일 크기 한도 (아이콘 포함 수백 개도 충분) */
    const val MAX_FILE_BYTES = 8 * 1024 * 1024
    private const val MAX_ICON_BYTES = 512 * 1024
    private const val MAX_NAME = 30

    data class Entry(
        val packageName: String,
        val number: Int,
        val appLabel: String,
        val customName: String?,
        val colorTag: Int?,
        val notificationsEnabled: Boolean,
        val locked: Boolean,
        val hoursDays: Int,
        val hoursStart: Int,
        val hoursEnd: Int,
        /** PNG 바이트 (없으면 기본 아이콘) */
        val icon: ByteArray?,
        /** 같은 공간을 함께 쓰는 앱이면(D9) 그 공간의 첫 앱 (패키지, 번호) */
        val with: Pair<String, Int>? = null,
    ) {
        val key get() = packageName to number
    }

    data class Rule(val host: String, val packageName: String, val number: Int)

    data class Backup(val entries: List<Entry>, val rules: List<Rule>)

    /** 되돌리기 전에 보여 줄 계획 */
    data class Plan(
        /** 이미 있는 공간 → 덮어쓸 값 */
        val update: List<Pair<Space, Entry>>,
        /** 새로 만들 것 (앱은 설치돼 있음) */
        val create: List<Entry>,
        /** 앱이 폰에 없어 건너뛸 것 */
        val skip: List<Entry>,
    )

    fun export(spaces: List<Space>, rules: Map<String, Long>, iconBytes: (Space) -> ByteArray?): String {
        val byId = spaces.associateBy { it.id }
        // 공간(userId)마다 먼저 만든 것이 '주인', 나머지는 그 공간을 함께 쓰는 앱 (D9)
        val owner = spaces.sortedBy { it.id }.distinctBy { it.userId }.associateBy { it.userId }
        return JSONObject().apply {
            put("format", FORMAT)
            put("version", VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("spaces", JSONArray().apply {
                spaces.sortedWith(compareBy({ it.packageName }, { it.number })).forEach { s ->
                    put(JSONObject().apply {
                        put("packageName", s.packageName)
                        put("number", s.number)
                        put("appLabel", s.appLabel)
                        s.customName?.let { put("name", it) }
                        s.colorTag?.let { put("color", it) }
                        put("notifications", s.notificationsEnabled)
                        if (s.locked) put("locked", true)
                        if (s.hoursDays != 0) { put("hoursDays", s.hoursDays); put("hoursStart", s.hoursStart); put("hoursEnd", s.hoursEnd) }
                        if (s.customIconPath != null) iconBytes(s)?.let { put("icon", Base64.getEncoder().encodeToString(it)) }
                        owner[s.userId]?.takeIf { it.id != s.id }?.let { put("with", JSONObject().put("packageName", it.packageName).put("number", it.number)) }
                    })
                }
            })
            put("linkRules", JSONArray().apply {
                rules.entries.sortedBy { it.key }.forEach { (host, id) ->
                    val s = byId[id] ?: return@forEach
                    put(JSONObject().put("host", host).put("packageName", s.packageName).put("number", s.number))
                }
            })
        }.toString(2)
    }

    /** 파일 내용을 읽는다. 우리 형식이 아니거나 깨졌으면 null. 값은 범위 안으로 자른다 (남이 만든 파일일 수 있음) */
    fun parse(text: String): Backup? = runCatching {
        val o = JSONObject(text)
        if (o.optString("format") != FORMAT || o.optInt("version", 0) !in 1..VERSION) return null
        val arr = o.optJSONArray("spaces") ?: JSONArray()
        val entries = (0 until arr.length()).mapNotNull { i ->
            val e = arr.optJSONObject(i) ?: return@mapNotNull null
            val pkg = e.optString("packageName").takeIf { PKG.matches(it) } ?: return@mapNotNull null
            val number = e.optInt("number", 0).takeIf { it in 1..999 } ?: return@mapNotNull null
            Entry(
                packageName = pkg,
                number = number,
                appLabel = e.optString("appLabel").take(60).ifEmpty { pkg },
                customName = e.optString("name").trim().take(MAX_NAME).ifEmpty { null },
                colorTag = if (e.has("color")) e.optInt("color").takeIf { it in 0..63 } else null,
                notificationsEnabled = e.optBoolean("notifications", true),
                locked = e.optBoolean("locked", false),
                hoursDays = e.optInt("hoursDays", 0).coerceIn(0, 127),
                hoursStart = e.optInt("hoursStart", 9 * 60).coerceIn(0, 24 * 60 - 1),
                hoursEnd = e.optInt("hoursEnd", 18 * 60).coerceIn(0, 24 * 60 - 1),
                icon = e.optString("icon").takeIf { it.isNotEmpty() && it.length < MAX_ICON_BYTES * 4 / 3 + 8 }
                    ?.let { runCatching { Base64.getMimeDecoder().decode(it) }.getOrNull() },
                with = e.optJSONObject("with")?.let { w ->
                    val wp = w.optString("packageName").takeIf { PKG.matches(it) } ?: return@let null
                    val wn = w.optInt("number", 0).takeIf { it in 1..999 } ?: return@let null
                    (wp to wn).takeIf { it != (pkg to number) }
                },
            )
        }.distinctBy { it.key }
        val ra = o.optJSONArray("linkRules") ?: JSONArray()
        val rules = (0 until ra.length()).mapNotNull { i ->
            val r = ra.optJSONObject(i) ?: return@mapNotNull null
            val host = r.optString("host").lowercase().takeIf { HOST.matches(it) } ?: return@mapNotNull null
            val pkg = r.optString("packageName").takeIf { PKG.matches(it) } ?: return@mapNotNull null
            Rule(host, pkg, r.optInt("number", 0))
        }
        Backup(entries, rules)
    }.getOrNull()

    fun plan(backup: Backup, current: List<Space>, installed: (String) -> Boolean): Plan {
        val byKey = current.associateBy { it.packageName to it.number }
        val update = ArrayList<Pair<Space, Entry>>()
        val create = ArrayList<Entry>()
        val skip = ArrayList<Entry>()
        // 함께 쓰는 앱(with)은 주인 공간 뒤에 만든다
        for (e in backup.entries.sortedWith(compareBy({ it.with != null }, { it.packageName }, { it.number }))) {
            val s = byKey[e.key]
            when {
                s != null -> update += s to e
                installed(e.packageName) -> create += e
                else -> skip += e
            }
        }
        return Plan(update, create, skip)
    }

    /** 공간에 백업 값을 입힌다 (아이콘 경로는 따로). 잠금은 [canLock]일 때만 켠다 (화면 잠금이 없으면 열 수 없게 되므로) */
    fun applyTo(s: Space, e: Entry, canLock: Boolean): Space = s.copy(
        customName = e.customName,
        colorTag = e.colorTag,
        notificationsEnabled = e.notificationsEnabled,
        locked = e.locked && canLock,
        hoursDays = e.hoursDays,
        hoursStart = e.hoursStart,
        hoursEnd = e.hoursEnd,
    )

    private val PKG = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")
    private val HOST = Regex("^[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)+$")
}
