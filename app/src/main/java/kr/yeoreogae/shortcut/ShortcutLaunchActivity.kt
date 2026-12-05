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
        if (!kr.yeoreogae.data.License.canOpen(space, AppGraph.repo.spaces.value)) {
            Toast.makeText(this, "이 공간은 영구 이용권이 있어야 열 수 있어요", Toast.LENGTH_LONG).show()
            startActivity(android.content.Intent(this, kr.yeoreogae.ui.MainActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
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
