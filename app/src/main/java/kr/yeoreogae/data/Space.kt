package kr.yeoreogae.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * 공간 하나 = 엔진의 가상 사용자(userId) 하나 + 그 안에 설치된 앱 하나.
 * userId 가 공간마다 달라서 로그인·데이터가 서로 섞이지 않는다.
 */
data class Space(
    val id: Long,
    val userId: Int,
    val packageName: String,
    /** 같은 앱의 몇 번째 공간인지 (아이콘 배지 숫자) */
    val number: Int,
    val appLabel: String,
    val customName: String? = null,
    val customIconPath: String? = null,
    val notificationsEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    /** 색 라벨 (SpaceColors 인덱스). null 이면 번호에 따라 자동 */
    val colorTag: Int? = null,
    /** 마지막으로 연 시각. null 이면 아직 안 열어 봄 */
    val lastUsedAt: Long? = null,
    /** 잠금: 열 때 지문·화면 잠금으로 확인 (lock/SpaceLockGuard) */
    val locked: Boolean = false,
    /**
     * 알림 받는 시간 (D5, 예: 업무 공간은 평일 9~18시만). 요일 비트(일=1, 월=2, … 토=64), 0 이면 항상 받음.
     * 시작·끝은 0시부터 분. 끝이 시작보다 이르면 다음 날까지(야간). 시간 밖의 알림은 엔진이 띄우지 않는다
     */
    val hoursDays: Int = 0,
    val hoursStart: Int = 9 * 60,
    val hoursEnd: Int = 18 * 60,
) {
    val displayName: String get() = customName ?: "$appLabel $number"

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("packageName", packageName)
        put("number", number)
        put("appLabel", appLabel)
        customName?.let { put("customName", it) }
        customIconPath?.let { put("customIconPath", it) }
        put("notificationsEnabled", notificationsEnabled)
        put("createdAt", createdAt)
        colorTag?.let { put("colorTag", it) }
        lastUsedAt?.let { put("lastUsedAt", it) }
        if (locked) put("locked", true)
        if (hoursDays != 0) { put("hoursDays", hoursDays); put("hoursStart", hoursStart); put("hoursEnd", hoursEnd) }
    }

    companion object {
        fun fromJson(o: JSONObject) = Space(
            id = o.getLong("id"),
            userId = o.getInt("userId"),
            packageName = o.getString("packageName"),
            number = o.getInt("number"),
            appLabel = o.getString("appLabel"),
            customName = o.optString("customName").ifEmpty { null },
            customIconPath = o.optString("customIconPath").ifEmpty { null },
            notificationsEnabled = o.optBoolean("notificationsEnabled", true),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            colorTag = if (o.has("colorTag")) o.getInt("colorTag") else null,
            lastUsedAt = if (o.has("lastUsedAt")) o.getLong("lastUsedAt") else null,
            locked = o.optBoolean("locked", false),
            hoursDays = o.optInt("hoursDays", 0),
            hoursStart = o.optInt("hoursStart", 9 * 60),
            hoursEnd = o.optInt("hoursEnd", 18 * 60),
        )

        fun listToJson(list: List<Space>): String =
            JSONArray().apply { list.forEach { put(it.toJson()) } }.toString()

        fun listFromJson(s: String): List<Space> {
            val arr = JSONArray(s)
            // 일부만 읽고 저장하면 누락된 공간의 데이터가 새 공간에 재할당될 수 있다.
            val ids = mutableSetOf<Long>()
            val slots = mutableSetOf<Pair<Int, String>>()
            return List(arr.length()) { i ->
                val space = try {
                    fromJson(arr.getJSONObject(i))
                } catch (e: org.json.JSONException) {
                    throw IllegalArgumentException("Unreadable space at index $i", e)
                }
                require(space.userId >= 0 && space.number > 0 && space.packageName.isNotBlank())
                require(ids.add(space.id) && slots.add(space.userId to space.packageName)) {
                    "Duplicate space at index $i"
                }
                space
            }
        }
    }
}
