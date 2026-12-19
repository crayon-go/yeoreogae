package kr.yeoreogae.shortcut

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R

/** 바로가기·위젯·타일은 인증 후 광고나 대기 화면 없이 연다. */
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
        kr.yeoreogae.lock.LockGate.confirmOpen(this, space, cancel = {
            finish(); overridePendingTransition(0, 0)
        }) { go() }
    }

    companion object {
        const val ACTION = "kr.yeoreogae.action.OPEN_SPACE"
        const val EXTRA_SPACE_ID = "space_id"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    }
}
