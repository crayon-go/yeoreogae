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

    /** 앱에는 코드 원문이 아니라 해시만 둔다 (원문은 .secrets/review_code.txt, git 제외) */
    private const val CODE_SALT = "yeoreogae-review-v1"
    private val CODE_HASHES = setOf("0dc3883bbc2a6dfe72b10c51d5ff3b05d2c469074c797f345ff239405c873aa9")

    val isPersonalBuild: Boolean = BuildConfig.PERSONAL_BUILD

    private val _enabled = MutableStateFlow(isPersonalBuild)
    /** true 면 광고를 띄우지 않는다 */
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
        if (!isPersonalBuild) _enabled.value = prefs().getBoolean(KEY_CODE, false)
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
