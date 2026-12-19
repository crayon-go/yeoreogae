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
                "size" -> SpaceEngine.usage(pkg, user)?.total ?: "unavailable"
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
                // 푸시 등록 삭제가 실제로 먹는지: 지금 토큰 T → 삭제 → 같은 요청으로 다시 등록 → 새 토큰이 T 와 다르면 삭제된 것
                // (토큰 값은 남기지 않고 같은지만 남긴다)
                "pushcheck" -> kotlinx.coroutines.withContext(Dispatchers.IO) {
                    val sender = intent.getStringExtra("sender") ?: "552367303137"
                    val P = top.niunaijun.blackbox.fake.delegate.PushRegistrations::class.java
                    val req = top.niunaijun.blackbox.fake.delegate.PushRegistrations.recorded(user, pkg, sender)
                        ?: return@withContext "no record"
                    val r1 = top.niunaijun.blackbox.fake.delegate.PushRegistrations.send(this@EngineTestActivity, Bundle(req))
                    val t1 = r1?.getString("registration_id")
                    val del = Bundle(req).apply { putString("delete", "1") }
                    val rd = top.niunaijun.blackbox.fake.delegate.PushRegistrations.send(this@EngineTestActivity, del)
                    val r2 = top.niunaijun.blackbox.fake.delegate.PushRegistrations.send(this@EngineTestActivity, Bundle(req))
                    val t2 = r2?.getString("registration_id")
                    "r1=${r1?.keySet()} e1=${r1?.getString("error")} rdErr=${rd?.getString("error")} r2=${r2?.keySet()} e2=${r2?.getString("error")} before=${t1?.length} deleteReply=${rd?.keySet()} same=${rd?.getString("registration_id") == t1} after=${t2?.length} changed=${t1 != null && t2 != null && t1 != t2} again=${P.simpleName}"
                }
                // 에뮬레이터 전용 정리: 여러개 이름의 GCM 등록 전부 해제 (옛 방식 UNREGISTER). 폰에서 쓰지 않는다
                "unregall" -> runCatching {
                    val pi = android.app.PendingIntent.getBroadcast(this@EngineTestActivity, 0, android.content.Intent(), android.app.PendingIntent.FLAG_IMMUTABLE)
                    startService(android.content.Intent("com.google.android.c2dm.intent.UNREGISTER").setPackage("com.google.android.gms").putExtra("app", pi))
                    "sent"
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
