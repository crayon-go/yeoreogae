package kr.yeoreogae.lock

import android.app.Activity
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R

/**
 * '여러개' 자체 잠금 (D4). 켜 두면 여러개 화면(공간 목록)을 볼 때 지문·화면 잠금으로 확인한다.
 * - 처음 켤 때, 화면을 껐다 켰을 때, 설정의 '다시 잠그기' 시간보다 오래 벗어났다가 돌아올 때 잠긴다
 * - 공간은 공간대로 잠금(SpaceLockGuard)이 따로다. 여기서 풀면 공간 잠금은 그대로
 * - 화면 잠금이 없는 폰이면 확인할 방법이 없어 잠그지 않는다
 */
object AppLock {
    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()
    private var leftAt = 0L
    private var prompting = false

    fun enabled(activity: Activity): Boolean =
        AppGraph.prefs.appLock.value && LockAuth.supported && LockAuth.deviceSecure(activity)

    fun onStart(activity: Activity) {
        if (!enabled(activity)) { _locked.value = false; setRecents(activity, true); return }
        setRecents(activity, false)
        if (leftAt != 0L && SystemClock.elapsedRealtime() - leftAt >= AppGraph.prefs.relockMs.value) _locked.value = true
        leftAt = 0L
    }

    fun onStop(activity: Activity) {
        if (activity.isChangingConfigurations) return
        leftAt = SystemClock.elapsedRealtime()
        val screenOn = activity.getSystemService(PowerManager::class.java)?.isInteractive ?: true
        if (!screenOn) _locked.value = true
    }

    /** @param done 확인 결과 (이미 풀려 있으면 바로 true, 다른 확인 창이 떠 있으면 부르지 않음) */
    fun ask(activity: Activity, done: (Boolean) -> Unit = {}) {
        if (!_locked.value) { done(true); return }
        if (prompting) return
        prompting = true
        LockAuth.prompt(activity, androidx.core.content.ContextCompat.getMainExecutor(activity), activity.getString(R.string.applock_prompt_title), null) { ok ->
            prompting = false
            if (ok) _locked.value = false
            done(ok)
        }
    }

    /** 여러개 화면이 아닌 곳(링크·공유로 뜨는 공간 고르기 창)에서 공간 목록을 보이기 전에: 잠겨 있으면 확인 */
    fun confirm(activity: Activity, done: (Boolean) -> Unit) {
        onStart(activity)
        if (!enabled(activity) || !_locked.value) done(true) else ask(activity, done)
    }

    /** 설정에서 켜고 끌 때: 켜는 지금은 이미 확인한 상태로, 끄면 바로 풀림 */
    fun set(activity: Activity, on: Boolean) {
        AppGraph.prefs.setAppLock(on)
        _locked.value = false
        setRecents(activity, !on)
    }

    private fun setRecents(a: Activity, enabled: Boolean) {
        if (Build.VERSION.SDK_INT >= 33) runCatching { a.setRecentsScreenshotEnabled(enabled) }
    }
}
