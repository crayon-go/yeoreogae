package kr.yeoreogae.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("yeoreogae", Context.MODE_PRIVATE)

    var agreed: Boolean
        get() = sp.getBoolean("agreed", false)
        set(v) = sp.edit().putBoolean("agreed", v).apply()

    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(v) = sp.edit().putBoolean("onboarded", v).apply()

    /** 알림 권한을 한 번 물어봤는지 */
    var askedNotifications: Boolean
        get() = sp.getBoolean("askedNotifications", false)
        set(v) = sp.edit().putBoolean("askedNotifications", v).apply()

    /** 홈의 '알림이 꺼져 있어요' 배너를 닫았는지 */
    var notifBannerHidden: Boolean
        get() = sp.getBoolean("notifBannerHidden", false)
        set(v) = sp.edit().putBoolean("notifBannerHidden", v).apply()

    /** 공간을 문제없이 연 횟수 (평가 요청 시점용, D2) */
    var goodOpens: Int
        get() = sp.getInt("goodOpens", 0)
        set(v) = sp.edit().putInt("goodOpens", v).apply()

    /** Play 평가 창을 띄운 적이 있는지 (한 번만) */
    var reviewAsked: Boolean
        get() = sp.getBoolean("reviewAsked", false)
        set(v) = sp.edit().putBoolean("reviewAsked", v).apply()

    /** 홈 화면에서 마지막으로 확인한 비정상 종료 기록 시각 */
    var crashSeenAt: Long
        get() = sp.getLong("crashSeenAt", 0L)
        set(v) = sp.edit().putLong("crashSeenAt", v).apply()

    private val _theme = MutableStateFlow(sp.getInt("theme", 0))
    /** 0 = 기기 설정 따름, 1 = 밝게, 2 = 어둡게 */
    val theme: StateFlow<Int> = _theme.asStateFlow()
    fun setTheme(v: Int) {
        sp.edit().putInt("theme", v).apply()
        _theme.value = v
    }

    private val _compact = MutableStateFlow(sp.getBoolean("compact", false))
    /** true = 작게 보기 */
    val compact: StateFlow<Boolean> = _compact.asStateFlow()
    fun setCompact(v: Boolean) {
        sp.edit().putBoolean("compact", v).apply()
        _compact.value = v
    }
}
