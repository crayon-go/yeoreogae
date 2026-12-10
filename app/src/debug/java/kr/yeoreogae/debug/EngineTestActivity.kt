package kr.yeoreogae.debug

import android.app.Activity
import android.os.Bundle
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kr.yeoreogae.engine.SpaceEngine

/**
 * 디버그 빌드 전용: adb 로 엔진 동작을 바로 시험하기 위한 화면.
 * adb shell am start -n kr.yeoreogae.app/kr.yeoreogae.debug.EngineTestActivity \
 *   --es op install|launch|stop|clear|delete|size --es pkg <패키지> --ei user <번호>
 */
class EngineTestActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val op = intent.getStringExtra("op") ?: "launch"
        val pkg = intent.getStringExtra("pkg") ?: return finish()
        val user = intent.getIntExtra("user", 0)
        scope.launch {
            val t = System.currentTimeMillis()
            val r: Any = when (op) {
                "install" -> SpaceEngine.install(pkg, user)
                "launch" -> SpaceEngine.launch(pkg, user)
                "stop" -> SpaceEngine.forceStop(pkg, user)
                "clear" -> SpaceEngine.clearData(pkg, user)
                "cache" -> SpaceEngine.clearCache(pkg, user)
                "delete" -> SpaceEngine.delete(pkg, user)
                "size" -> SpaceEngine.storageBytes(pkg, user)
                "gms" -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    top.niunaijun.blackbox.BlackBoxCore.get().installGms(user).let { "success=${it.success} msg=${it.msg}" }
                }
                "ungms" -> kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    top.niunaijun.blackbox.BlackBoxCore.get().uninstallGms(user)
                }
                // 여러개(같은 uid)가 링크를 연 것처럼: LinkOpenActivity 가 공간 선택 없이 밖으로 넘기는지 확인
                "selflink" -> runCatching {
                    startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://example.com"))
                        .setClass(this@EngineTestActivity, kr.yeoreogae.link.LinkOpenActivity::class.java))
                    "started"
                }.getOrElse { it.toString() }
                else -> "unknown op"
            }
            Log.i(TAG, "op=$op pkg=$pkg user=$user -> $r (${System.currentTimeMillis() - t}ms)")
        }
        finish()
    }

    companion object {
        private const val TAG = "YrgEngineTest"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    }
}
