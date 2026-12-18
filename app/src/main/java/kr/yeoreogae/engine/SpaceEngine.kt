package kr.yeoreogae.engine

import android.content.Intent
import android.util.Log
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.core.env.BEnvironment
import top.niunaijun.blackbox.core.system.ServiceManager
import top.niunaijun.blackbox.core.system.notification.SpaceNotifications
import top.niunaijun.blackbox.fake.delegate.PushRegistrations

/**
 * 공간 엔진(BlackBox) 호출을 한곳에 모은 얇은 래퍼.
 * 엔진 호출은 :black 서버 프로세스로 가는 바인더 호출이라 메인 스레드에서 부르지 않는다.
 */
object SpaceEngine {
    private const val TAG = "SpaceEngine"
    private val core get() = BlackBoxCore.get()

    private val readyLock = Mutex()
    @Volatile private var ready = false

    /** 엔진 서버 프로세스(:black)가 떠서 서비스에 연결될 때까지 기다린다. */
    suspend fun awaitReady(timeoutMs: Long = 20_000): Boolean = withContext(Dispatchers.IO) {
        if (ready && ping()) return@withContext true
        readyLock.withLock {
            val end = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < end) {
                if (ping()) { ready = true; return@withLock true }
                delay(300)
            }
            Log.e(TAG, "engine not ready after ${timeoutMs}ms")
            false
        }
    }

    private fun ping(): Boolean = runCatching {
        core.getService(ServiceManager.PACKAGE_MANAGER)?.pingBinder() == true
    }.getOrDefault(false)

    /** 사용자에게 보여 줄 오류 문구 (엔진 호출은 메인 프로세스에서만 하므로 AppGraph.app 을 쓴다) */
    private fun msg(id: Int): String = AppGraph.app.getString(id)

    sealed interface Result {
        data object Ok : Result
        data class Fail(val message: String) : Result
    }

    /**
     * @param fresh true 면 이 userId 에 남아 있던 이전 데이터를 먼저 모두 지운다 (새 공간 만들 때).
     */
    suspend fun install(packageName: String, userId: Int, fresh: Boolean = false): Result = withContext(Dispatchers.IO) {
        if (!awaitReady()) return@withContext Result.Fail(msg(R.string.engine_not_ready))
        runCatching {
            if (fresh) {
                runCatching { core.deleteUser(userId) }
                BEnvironment.getUserDir(userId).deleteRecursively()
                BEnvironment.getExternalUserDir(userId).deleteRecursively()
            } else if (core.isInstalled(packageName, userId)) {
                return@runCatching Result.Ok
            }
            val r = core.installPackageAsUser(packageName, userId)
            if (r != null && r.success) Result.Ok
            else Result.Fail(r?.msg ?: msg(R.string.engine_unknown_error))
        }.getOrElse {
            Log.e(TAG, "install $packageName@$userId", it)
            Result.Fail(it.message ?: it.javaClass.simpleName)
        }
    }

    suspend fun launch(packageName: String, userId: Int): Result = withContext(Dispatchers.IO) {
        if (!awaitReady()) return@withContext Result.Fail(msg(R.string.engine_not_ready))
        runCatching {
            if (!core.isInstalled(packageName, userId)) {
                val r = install(packageName, userId)
                if (r is Result.Fail) return@runCatching r
            }
            if (core.launchApk(packageName, userId)) Result.Ok
            else Result.Fail(msg(R.string.engine_cannot_open_app))
        }.getOrElse {
            Log.e(TAG, "launch $packageName@$userId", it)
            Result.Fail(it.message ?: it.javaClass.simpleName)
        }
    }

    /** 공간 안에서 특정 인텐트(링크 열기 등)를 실행 */
    suspend fun startActivity(intent: Intent, userId: Int): Result = withContext(Dispatchers.IO) {
        if (!awaitReady()) return@withContext Result.Fail(msg(R.string.engine_not_ready))
        runCatching { core.startActivity(intent, userId); Result.Ok }
            .getOrElse { Result.Fail(it.message ?: it.javaClass.simpleName) }
    }

    /**
     * 지금 앱 프로세스가 떠 있는 공간 (F4, (userId, 패키지)). 공간 프로세스(:p0…)가 하나도 없으면 엔진에 묻지 않는다
     * (홈 화면이 몇 초마다 부르므로, 아무것도 안 돌 때 엔진 서버를 깨우지 않게).
     */
    suspend fun running(keys: Collection<Pair<Int, String>>): Set<Pair<Int, String>> = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext emptySet()
        val ctx = AppGraph.app
        val am = ctx.getSystemService(android.app.ActivityManager::class.java)
        val prefix = ctx.packageName + ":p"
        val anySpace = runCatching { am.runningAppProcesses.orEmpty().any { it.processName.startsWith(prefix) } }.getOrDefault(false)
        if (!anySpace || !ping()) return@withContext emptySet()
        keys.filter { (userId, pkg) ->
            runCatching {
                BlackBoxCore.getBActivityManager().getRunningAppProcesses(pkg, userId)?.mAppProcessInfoList?.isNotEmpty() == true
            }.getOrDefault(false)
        }.toSet()
    }

    suspend fun forceStop(packageName: String, userId: Int) = withContext(Dispatchers.IO) {
        awaitReady()
        runCatching { core.stopPackage(packageName, userId) }
            .onFailure { Log.e(TAG, "stop", it) }
        // Android 의 강제 종료처럼 그 앱의 알림도 지운다 (공간 프로세스가 저절로 죽을 때는 남긴다)
        SpaceNotifications.cancel(AppGraph.app, packageName, userId, false)
        Unit
    }

    /**
     * 없는 공간의 알림 채널과 엔진이 예전에 만들던 쓰지 않는 채널을 지운다 (앱 시작 때 한 번).
     * 기준은 엔진의 공간(사용자) 목록 — 엔진에 못 붙으면 아무것도 안 지운다.
     */
    suspend fun cleanupNotifications() = withContext(Dispatchers.IO) {
        if (!awaitReady()) return@withContext
        // 엔진의 사용자 목록에 빠지는 공간이 있어(에뮬레이터에서 확인) 셋 중 하나라도 있으면 살아 있는 공간으로 본다:
        // 여러개의 공간 목록, 엔진 사용자 목록, 공간 데이터 폴더
        val engineUsers = runCatching { core.users.map { it.id } }.getOrNull() ?: return@withContext
        val listed = AppGraph.repo.spaces.value.map { it.userId }
        val dirs = BEnvironment.getUserDir(0).parentFile?.list()?.mapNotNull { it.toIntOrNull() }.orEmpty()
        SpaceNotifications.deleteOrphans(AppGraph.app, (engineUsers + listed + dirs).toSet())
    }

    /** 캐시만 지움 — 로그인과 데이터는 유지 */
    suspend fun clearCache(packageName: String, userId: Int) = withContext(Dispatchers.IO) {
        forceStop(packageName, userId)
        listOf(
            BEnvironment.getDataCacheDir(packageName, userId),
            File(BEnvironment.getDataDir(packageName, userId), "code_cache"),
            BEnvironment.getExternalDataCacheDir(packageName, userId),
        ).forEach { dir -> dir.listFiles()?.forEach { it.deleteRecursively() } }
    }

    /** 저장소 전체 삭제 — 로그아웃되고 처음 상태로 */
    suspend fun clearData(packageName: String, userId: Int) = withContext(Dispatchers.IO) {
        awaitReady()
        runCatching { core.clearPackage(packageName, userId) }
            .onFailure { Log.e(TAG, "clear", it) }
        Unit
    }

    /** 공간 삭제 — 앱과 데이터, 가상 사용자까지 모두 제거 */
    /** keepUser: 같은 공간(userId)에 다른 앱이 남아 있으면(D9) 이 앱만 지우고 공간(사용자)은 둔다 */
    suspend fun delete(packageName: String, userId: Int, keepUser: Boolean = false) = withContext(Dispatchers.IO) {
        awaitReady()
        runCatching { core.stopPackage(packageName, userId) }
        // 이 공간 앱의 푸시 등록을 GMS 에서 지운다. 안 지우면 앱 서버가 지운 공간 앞 푸시를 계속 보내 여러개가 깨어난다
        runCatching { PushRegistrations.unregister(AppGraph.app, userId, packageName) }
            .onFailure { Log.e(TAG, "push unregister", it) }
        runCatching { core.uninstallPackageAsUser(packageName, userId) }
            .onFailure { Log.e(TAG, "uninstall", it) }
        SpaceNotifications.cancel(AppGraph.app, packageName, userId, false)
        // 공간을 통째로 지울 때만 채널도 지운다 (채널 이름에 앱 이름이 없어 같은 공간의 다른 앱 것과 못 가른다)
        if (!keepUser) SpaceNotifications.deleteChannels(AppGraph.app, userId)
        if (keepUser) {
            listOf(
                BEnvironment.getDataDir(packageName, userId),
                BEnvironment.getDeDataDir(packageName, userId),
                BEnvironment.getExternalDataDir(packageName, userId),
            ).forEach { it.deleteRecursively() }
            return@withContext Unit
        }
        runCatching { core.deleteUser(userId) }
            .onFailure { Log.e(TAG, "deleteUser", it) }
        listOf(
            BEnvironment.getUserDir(userId),
            BEnvironment.getExternalUserDir(userId),
        ).forEach { it.deleteRecursively() }
        Unit
    }

    /** 공간이 차지하는 저장공간(바이트) */
    suspend fun storageBytes(packageName: String, userId: Int): Long = withContext(Dispatchers.IO) {
        listOf(
            BEnvironment.getDataDir(packageName, userId),
            BEnvironment.getDeDataDir(packageName, userId),
            BEnvironment.getExternalDataDir(packageName, userId),
        ).sumOf { dir -> dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() } }
    }
}
