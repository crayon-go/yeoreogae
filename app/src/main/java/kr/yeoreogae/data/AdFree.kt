package kr.yeoreogae.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kr.yeoreogae.BuildConfig

/**
 * 광고 없이 쓰는 기기인지.
 * - 개인용 빌드(PERSONAL_BUILD=true): 항상 광고 없음.
 * - Play 빌드: 관리자·심사용 코드를 넣은 기기만 광고 없음.
 *
 * 예전에는 영구 이용권(Play 결제)이 있었다. 그 코드는 git 태그 billing-lifetime-1.3.3 의 data/License.kt.
 * 코드를 넣었다는 기록은 그때와 같은 곳(license / code_unlocked)에 두어, 이미 코드를 넣은 기기는 그대로 광고 없이 쓴다.
 */
object AdFree {
    private const val PREF = "license"
    private const val KEY_CODE = "code_unlocked"
    private const val KEY_PAUSE_UNTIL = "open_ads_paused_until"

    /** 보상형 광고를 그날 처음 보면 이만큼 공간을 열 때 광고가 나오지 않는다 (배너는 그대로) */
    const val REWARD_MINUTES = 60
    private const val REWARD_MS = REWARD_MINUTES * 60_000L
    /** 기기 시계를 되돌려 남은 시간이 비정상으로 길면 버리는 한도 (자정까지 보상의 최대) */
    private const val MAX_PAUSE_MS = 24 * 60 * 60_000L
    private const val KEY_REWARD_DAY = "reward_day"

    /** 앱에는 코드 원문이 아니라 해시만 둔다 (원문은 .secrets/review_code.txt, git 제외) */
    private const val CODE_SALT = "yeoreogae-review-v1"
    private val CODE_HASHES = setOf("0dc3883bbc2a6dfe72b10c51d5ff3b05d2c469074c797f345ff239405c873aa9")

    val isPersonalBuild: Boolean = BuildConfig.PERSONAL_BUILD

    private val _enabled = MutableStateFlow(isPersonalBuild)
    /** true 면 광고를 띄우지 않는다 */
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _pausedUntil = MutableStateFlow(0L)
    /** 이 시각(System.currentTimeMillis)까지 공간을 열 때 광고 없음. 0 이면 해당 없음 */
    val pausedUntil: StateFlow<Long> = _pausedUntil.asStateFlow()

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
        if (!isPersonalBuild) {
            _enabled.value = prefs().getBoolean(KEY_CODE, false)
            _pausedUntil.value = prefs().getLong(KEY_PAUSE_UNTIL, 0L)
        }
    }

    /** 지금 공간을 열 때 광고를 쉬는 중인지 */
    fun openAdsPaused(now: Long = System.currentTimeMillis()): Boolean {
        val until = _pausedUntil.value
        return until > now && until - now <= MAX_PAUSE_MS
    }

    /** 남은 시간(분, 올림). 쉬는 중이 아니면 0 */
    fun pausedMinutesLeft(now: Long = System.currentTimeMillis()): Int =
        if (!openAdsPaused(now)) 0 else ((_pausedUntil.value - now + 59_999) / 60_000).toInt()

    /** 다음 보상이 '자정까지'인지 (그날 이미 한 번 봤고, 자정까지가 [REWARD_MINUTES]보다 길 때) */
    fun nextRewardIsMidnight(now: Long = System.currentTimeMillis()): Boolean =
        prefs().getInt(KEY_REWARD_DAY, 0) == dayOf(now) && midnightAfter(now) - now > REWARD_MS

    /**
     * 보상형 광고 시청 보상: 그날 처음이면 [REWARD_MINUTES]분, 두 번째부터는 오늘 자정까지.
     * @return true 면 자정까지 보상
     */
    fun grantOpenAdPause(now: Long = System.currentTimeMillis()): Boolean {
        val midnight = nextRewardIsMidnight(now)
        val until = if (midnight) midnightAfter(now) else now + REWARD_MS
        prefs().edit().putLong(KEY_PAUSE_UNTIL, until).putInt(KEY_REWARD_DAY, dayOf(now)).apply()
        _pausedUntil.value = until
        return midnight
    }

    private fun dayOf(now: Long): Int = java.util.Calendar.getInstance().run {
        timeInMillis = now
        get(java.util.Calendar.YEAR) * 1000 + get(java.util.Calendar.DAY_OF_YEAR)
    }

    private fun midnightAfter(now: Long): Long = java.util.Calendar.getInstance().run {
        timeInMillis = now
        add(java.util.Calendar.DAY_OF_YEAR, 1)
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        timeInMillis
    }

    private fun prefs() = appContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    /** 관리자·심사용 코드. @return 맞는 코드면 true */
    fun redeem(code: String): Boolean {
        val normalized = code.trim().uppercase()
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest("$CODE_SALT:$normalized".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        if (digest !in CODE_HASHES) return false
        prefs().edit().putBoolean(KEY_CODE, true).apply()
        _enabled.value = true
        return true
    }
}
