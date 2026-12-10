package kr.yeoreogae.lock

import android.app.Activity
import kr.yeoreogae.R
import kr.yeoreogae.data.Space

/**
 * 여러개 화면(메인 프로세스)에서 잠근 공간을 다루기 전에 본인 확인.
 * - 열기: 광고보다 먼저 확인하고(광고만 보고 확인에 실패하는 일이 없게), 확인 기록을 남겨 공간 쪽에서 다시 묻지 않게 한다.
 * - 삭제·처음 상태로 되돌리기: 폰을 잠깐 빌린 사람이 잠근 공간을 지우지 못하게.
 * 잠근 공간이 없거나, 화면 잠금이 없는 폰이면 바로 [ok].
 */
object LockGate {
    fun confirmOpen(activity: Activity, space: Space, cancel: () -> Unit = {}, ok: () -> Unit) =
        confirm(activity, listOf(space), activity.getString(R.string.lock_prompt_subtitle, space.displayName), cancel, ok)

    fun confirmManage(activity: Activity, spaces: List<Space>, ok: () -> Unit) {
        val name = spaces.firstOrNull { it.locked }?.displayName ?: return ok()
        confirm(activity, spaces, activity.getString(R.string.lock_prompt_manage, name), {}, ok)
    }

    private fun confirm(activity: Activity, spaces: List<Space>, subtitle: String, cancel: () -> Unit, ok: () -> Unit) {
        val locked = spaces.filter { it.locked }
        if (locked.isEmpty() || !LockAuth.supported || !LockAuth.deviceSecure(activity)) { ok(); return }
        LockAuth.prompt(activity, activity.mainExecutor, activity.getString(R.string.lock_prompt_title), subtitle) { granted ->
            if (granted) { SpaceLocks.grant(activity, locked); ok() } else cancel()
        }
    }
}
