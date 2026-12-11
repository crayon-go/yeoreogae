package kr.yeoreogae.ads

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import java.util.Calendar

/**
 * 공간을 열 때 전면·앱 오프닝 광고를 보여 줄지 정하는 간격 규칙 (2026-12-10).
 *
 * 메신저처럼 하루에 수십 번 들어가는 앱을 공간에 넣어 쓰므로, 열 때마다 광고를 보이면 금방 지운다.
 * 그래서 아래 경우에는 광고 없이 연다.
 * - 새 사용자: 설치 후 [GRACE_MS] 동안 또는 처음 [GRACE_OPENS]번 열 때
 * - 새 알림이 있는 공간 (답장하러 들어오는 순간)
 * - 같은 공간을 [SAME_SPACE_MS] 안에 다시 열 때
 * - 마지막 광고 뒤 [COOLDOWN_MS]가 안 지났을 때 (전면·앱 오프닝 공통)
 * - 오늘 이미 [DAILY_MAX]번 보였을 때
 */
object AdPacing {
    private const val TAG = "AdPacing"
    const val GRACE_MS = 12 * 60 * 60 * 1000L  // 2026-12-11 24시간 → 12시간 (사용자 결정)
    const val GRACE_OPENS = 5
    const val SAME_SPACE_MS = 5 * 60 * 1000L
    const val COOLDOWN_MS = 3 * 60 * 1000L
    const val DAILY_MAX = 15

    private const val PREF = "ad_pacing"
    private lateinit var sp: SharedPreferences
    private var installedAt = 0L

    fun init(ctx: Context) {
        sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        installedAt = runCatching {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).firstInstallTime
        }.getOrDefault(0L)
    }

    /** 광고를 건너뛸 이유. null 이면 광고를 보여도 된다 */
    fun skipReason(spaceId: Long?, hasUnread: Boolean, now: Long = System.currentTimeMillis()): String? {
        if (!::sp.isInitialized) return null
        if (installedAt > 0 && now - installedAt in 0 until GRACE_MS) return "new-user-time"
        if (sp.getInt("opens", 0) < GRACE_OPENS) return "new-user-opens"
        if (hasUnread) return "unread"
        if (spaceId != null) {
            val last = sp.getLong("space_$spaceId", 0L)
            if (last > 0 && now - last in 0 until SAME_SPACE_MS) return "same-space"
        }
        val lastAd = sp.getLong("last_ad", 0L)
        if (lastAd > 0 && now - lastAd in 0 until COOLDOWN_MS) return "cooldown"
        if (sp.getInt("day", 0) == today(now) && sp.getInt("day_count", 0) >= DAILY_MAX) return "daily-cap"
        return null
    }

    /** 공간을 열 때마다 (광고 여부와 상관없이) */
    fun onOpened(spaceId: Long?, now: Long = System.currentTimeMillis()) {
        if (!::sp.isInitialized) return
        sp.edit().apply {
            putInt("opens", sp.getInt("opens", 0) + 1)
            if (spaceId != null) putLong("space_$spaceId", now)
        }.apply()
    }

    /** 전면·앱 오프닝 광고를 실제로 보였을 때 */
    fun onAdShown(now: Long = System.currentTimeMillis()) {
        if (!::sp.isInitialized) return
        val d = today(now)
        val count = if (sp.getInt("day", 0) == d) sp.getInt("day_count", 0) + 1 else 1
        sp.edit().putLong("last_ad", now).putInt("day", d).putInt("day_count", count).apply()
        Log.i(TAG, "ad shown, today=$count")
    }

    private fun today(now: Long): Int = Calendar.getInstance().run {
        timeInMillis = now
        get(Calendar.YEAR) * 1000 + get(Calendar.DAY_OF_YEAR)
    }
}
