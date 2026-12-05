package kr.yeoreogae.shortcut

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kr.yeoreogae.AppGraph

/** 홈 화면 바로가기·알림에서 공간을 바로 여는 투명 화면 */
class ShortcutLaunchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getLongExtra(EXTRA_SPACE_ID, -1)
        val space = AppGraph.repo.get(id)
        if (space == null) {
            Toast.makeText(this, "삭제된 공간이에요", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val app = applicationContext
        scope.launch {
            val err = AppGraph.repo.open(space)
            if (err != null) Toast.makeText(app, err, Toast.LENGTH_LONG).show()
        }
        finish()
        overridePendingTransition(0, 0)
    }

    companion object {
        const val ACTION = "kr.yeoreogae.action.OPEN_SPACE"
        const val EXTRA_SPACE_ID = "space_id"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    }
}
