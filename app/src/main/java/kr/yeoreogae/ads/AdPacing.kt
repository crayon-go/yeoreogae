package kr.yeoreogae.ads

import android.content.Context
import android.content.SharedPreferences
import java.util.Calendar

/** 홈에서 사용자가 직접 여는 공간에만 전면 광고를 적용한다. 시간과 횟수는 각각 하한이다. */
internal data class AdWindow(
    val installedAt: Long,
    val opens: Int,
    val shownToday: Int,
    val lastAd: Long,
    val opensAtLastAd: Int?,
) {
    companion object {
        const val GRACE_MS = 12 * 60 * 60 * 1000L
        const val GRACE_OPENS = 5
        const val SAME_SPACE_MS = 5 * 60 * 1000L
        const val COOLDOWN_MS = 3 * 60 * 1000L
        const val DAILY_MAX = 15
    }

    // 이미 면제된 신규 사용자와 오늘 한도를 채운 사용자에게는 보상형도 권하지 않는다.
    fun eligible(now: Long) = installedAt > 0 && now - installedAt >= GRACE_MS &&
        opens >= GRACE_OPENS && shownToday < DAILY_MAX

    fun allowInterstitial(now: Long, lastUsedAt: Long?, hasUnread: Boolean): Boolean {
        if (!eligible(now) || hasUnread || lastUsedAt == null) return false
        if (now - lastUsedAt < SAME_SPACE_MS) return false
        if (lastAd > 0 && now - lastAd < COOLDOWN_MS) return false
        // 광고 직후의 열기와 그다음 광고 없는 열기가 모두 성공해야 다음 광고 가능.
        return opensAtLastAd == null || opens - opensAtLastAd >= 2
    }
}

object AdPacing {
    private lateinit var sp: SharedPreferences
    private var installedAt = 0L

    fun init(ctx: Context) {
        sp = ctx.getSharedPreferences("ad_pacing", Context.MODE_PRIVATE)
        installedAt = runCatching {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).firstInstallTime
        }.getOrDefault(0L)
    }

    internal fun window(now: Long): AdWindow = AdWindow(
        installedAt, sp.getInt("opens", 0), countToday(now), sp.getLong("last_ad", 0L),
        sp.getInt("opens_at_ad", -1).takeIf { it >= 0 },
    )

    /** 엔진이 실행 성공을 반환했을 때만 집계한다. 최근 시각은 Space.lastUsedAt을 사용한다. */
    fun onOpened() {
        sp.edit().putInt("opens", sp.getInt("opens", 0) + 1).apply()
    }

    /** SDK의 표시 성공 콜백에서 한 번만 호출한다. */
    fun onAdShown(now: Long = System.currentTimeMillis()) {
        sp.edit().putLong("last_ad", now).putInt("day", today(now))
            .putInt("day_count", countToday(now) + 1)
            .putInt("opens_at_ad", sp.getInt("opens", 0)).apply()
    }

    private fun countToday(now: Long) =
        if (sp.getInt("day", 0) == today(now)) sp.getInt("day_count", 0) else 0

    private fun today(now: Long): Int = Calendar.getInstance().run {
        timeInMillis = now
        get(Calendar.YEAR) * 1000 + get(Calendar.DAY_OF_YEAR)
    }
}
