package kr.yeoreogae.engine

import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.IBinder
import android.util.Log

/**
 * 엔진 서버 프로세스(:black)가 얼지 않게 붙잡아 두는 연결.
 *
 * Android 14+ 는 백그라운드 프로세스를 얼려(freeze) 버리는데, 엔진 서버가 얼면 공간을 열 수 없다
 * (바인더 응답이 BR_FROZEN_REPLY 로 실패). 상시 알림(포그라운드 서비스) 대신,
 * 화면이 떠 있는 '여러개'와 공간 프로세스가 이 서비스에 bind 해 두면 엔진 서버는
 * 연결한 쪽과 같은 우선순위를 받아 얼지 않는다. 모두 닫히면 엔진 서버도 함께 쉰다.
 */
class EngineKeepAliveService : Service() {
    private val binder = Binder()
    override fun onBind(intent: Intent?): IBinder = binder
}

object EngineKeepAlive {
    private var bound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {}
        override fun onServiceDisconnected(name: ComponentName?) {
            // 엔진 서버가 죽었다가 다시 뜨면 시스템이 자동으로 다시 연결해 준다 (BIND_AUTO_CREATE)
        }
    }

    fun bind(context: Context) {
        if (bound) return
        bound = runCatching {
            context.applicationContext.bindService(
                Intent(context, EngineKeepAliveService::class.java),
                connection,
                Context.BIND_AUTO_CREATE,
            )
        }.onFailure { Log.w("EngineKeepAlive", "bind failed", it) }.getOrDefault(false)
    }
}
