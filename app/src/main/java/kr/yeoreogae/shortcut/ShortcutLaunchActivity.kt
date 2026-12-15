package kr.yeoreogae.shortcut

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R
import kr.yeoreogae.ads.Ads

/**
 * 홈 화면 바로가기에서 공간을 바로 여는 투명 화면.
 * Play 빌드는 앱 오프닝 광고를 보여 준 뒤 연다(앱을 켜는 순간이라 전면 광고 대신 앱 오프닝 광고, ads/Ads.kt).
 */
class ShortcutLaunchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getLongExtra(EXTRA_SPACE_ID, -1)
        val space = AppGraph.repo.get(id)
        if (space == null) {
            Toast.makeText(this, getString(R.string.shortcut_space_deleted), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val app = applicationContext
        val go = {
            scope.launch {
                val err = AppGraph.repo.open(space)
                if (err != null) Toast.makeText(app, err, Toast.LENGTH_LONG).show()
            }
            finish()
            overridePendingTransition(0, 0)
        }
        // 잠근 공간은 본인 확인 먼저 (취소하면 아무것도 열지 않음), 그다음 광고
        kr.yeoreogae.lock.LockGate.confirmOpen(this, space, cancel = {
            finish(); overridePendingTransition(0, 0)
        }) { afterLock(space.id, go) }
    }

    private fun afterLock(spaceId: Long, go: () -> Unit) {
        if (!Ads.active) { go(); return }

        // 광고를 받는 동안(최대 몇 초) 보이는 화면
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(0x66000000)
            addView(ProgressBar(context), FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER,
            ))
        })
        // 이미 다른 곳에서 광고를 기다리는 중이면 이번 누름은 무시되므로, 돌기만 하는 화면이 남지 않게 닫는다
        if (!Ads.beforeShortcutOpen(this, spaceId) { go() }) { finish(); overridePendingTransition(0, 0) }
    }

    companion object {
        const val ACTION = "kr.yeoreogae.action.OPEN_SPACE"
        const val EXTRA_SPACE_ID = "space_id"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    }
}
