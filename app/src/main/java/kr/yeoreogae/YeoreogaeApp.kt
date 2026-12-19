package kr.yeoreogae

import android.app.Application
import android.content.Context
import android.util.Log
import java.io.File
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.app.configuration.ClientConfiguration

/**
 * 공간 엔진은 앱의 모든 프로세스(메인, 엔진 서버 :black, 공간 프로세스 :p0~)에서
 * 가장 먼저 초기화되어야 한다. 우리 앱 자체의 초기화는 메인 프로세스에서만 한다.
 */
class YeoreogaeApp : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // 엔진이 클래스를 읽기 전에 숨겨진 시스템 API 접근을 연다 (targetSdk 를 올렸을 때 필요)
        // API 26·27에서는 지원하지 않는 초기화 경로를 호출하지 않는다.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            runCatching { org.lsposed.hiddenapibypass.HiddenApiBypass.addHiddenApiExemptions("") }
                .onFailure { Log.e(TAG, "HiddenApiBypass failed", it) }
        }
        val core = BlackBoxCore.get()
        runCatching { core.closeCodeInit() }
        runCatching { core.onBeforeMainApplicationAttach(this, base) }
        // 잠근 공간: 공간 프로세스에서 공간 앱 화면이 앞에 나올 때 확인한다 (lock/SpaceLockGuard)
        runCatching {
            core.addAppLifecycleCallback(
                kr.yeoreogae.lock.SpaceLockGuard(base, kr.yeoreogae.lock.SpaceLocks.file(base.applicationInfo.dataDir)),
            )
        }
        runCatching {
            core.doAttachBaseContext(base, object : ClientConfiguration() {
                override fun getHostPackageName(): String = base.packageName
                override fun isEnableDaemonService(): Boolean = false
                override fun isUseVpnNetwork(): Boolean = false
                override fun isHideRoot(): Boolean = false
                override fun isDisableFlagSecure(): Boolean = false
                override fun requestInstallPackage(file: File?, userId: Int): Boolean = false
                override fun getLogSenderChatId(): String? = null
            })
        }.onFailure { Log.e(TAG, "engine attach failed", it) }
        runCatching { core.onAfterMainApplicationAttach(this, base) }
    }

    override fun onCreate() {
        super.onCreate()
        runCatching { BlackBoxCore.get().doCreate() }
            .onFailure { Log.e(TAG, "engine create failed", it) }
        val core = BlackBoxCore.get()
        // 화면을 가진 프로세스(여러개 본체, 공간 앱)는 엔진 서버에 연결해 두어 서버가 얼지 않게 한다
        if (core.isMainProcess || core.isBlackProcess) {
            kr.yeoreogae.engine.EngineKeepAlive.bind(this)
        }
        if (core.isMainProcess) {
            AppGraph.init(this)
        }
    }

    companion object {
        const val TAG = "Yeoreogae"
    }
}
