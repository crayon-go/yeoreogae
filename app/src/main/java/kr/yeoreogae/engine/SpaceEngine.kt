package kr.yeoreogae.engine

import android.content.Intent
import android.util.Log
import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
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
import top.niunaijun.blackbox.fake.delegate.IntegrityUse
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
        // 대기열에서 보낸 시간도 제한에 포함한다. 기기 시각을 바꿔도 대기가 길어지지 않는다.
        val start = SystemClock.elapsedRealtime()
        val connected = withTimeoutOrNull(timeoutMs) {
            readyLock.withLock {
                while (!ping()) delay(300)
                ready = true
                true
            }
        } ?: false
        if (!connected) Log.w(TAG, "engine not ready after ${SystemClock.elapsedRealtime() - start}ms")
        connected
    }

    private fun ping(): Boolean = runCatching {
        core.getService(ServiceManager.PACKAGE_MANAGER)?.pingBinder() == true
    }.getOrDefault(false)

    /** 사용자에게 보여 줄 오류 문구 (엔진 호출은 메인 프로세스에서만 하므로 AppGraph.app 을 쓴다) */
    private fun msg(id: Int): String = AppGraph.app.getString(id)

    sealed interface Result {
        data object Ok : Result
        data class Fail(val message: String, val installStarted: Boolean = false) : Result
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
            else Result.Fail(r?.msg ?: msg(R.string.engine_unknown_error), installStarted = true)
        }.getOrElse {
            if (it is CancellationException) throw it
            Log.e(TAG, "install failed", it)
            Result.Fail(msg(R.string.space_action_failed), installStarted = true)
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
            if (it is CancellationException) throw it
            Log.e(TAG, "launch failed", it)
            Result.Fail(msg(R.string.engine_cannot_open_app))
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

    /** 연결 실패나 작업 예외를 UI까지 전달한다. 취소된 작업은 재시도나 성공으로 처리하지 않는다. */
    private suspend fun maintenance(action: () -> Unit): Result = withContext(Dispatchers.IO) {
        if (!awaitReady()) return@withContext Result.Fail(msg(R.string.engine_not_ready))
        try {
            action()
            Result.Ok
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "space maintenance failed", e)
            Result.Fail(msg(R.string.space_action_failed))
        }
    }

    // 원격 예외를 내부에서 삼키는 편의 메서드 대신 서비스의 완료 응답을 확인한다.
    private fun packages() = checkNotNull(BlackBoxCore.getBPackageManager().service)

    private fun stop(packageName: String, userId: Int) {
        packages().stopPackage(packageName, userId)
        SpaceNotifications.cancel(AppGraph.app, packageName, userId, false)
    }

    suspend fun forceStop(packageName: String, userId: Int) = maintenance { stop(packageName, userId) }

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

    private fun files(packageName: String, userId: Int): SpaceFiles {
        checkNotNull(BEnvironment.getExternalVirtualRoot())
        return SpaceFiles(
            BEnvironment.getDataDir(packageName, userId),
            BEnvironment.getDeDataDir(packageName, userId),
            BEnvironment.getExternalDataDir(packageName, userId),
        )
    }

    suspend fun clearCache(packageName: String, userId: Int) = maintenance {
        val target = files(packageName, userId)
        stop(packageName, userId)
        target.clearCache()
    }

    suspend fun clearData(packageName: String, userId: Int) = maintenance {
        val pm = packages()
        check(pm.isInstalled(packageName, userId))
        pm.clearPackage(packageName, userId)
    }

    /** 이 공간 앱이 Google Play 무결성 확인을 시도한 적이 있는지 (있으면 공간에서 로그인이 막힐 수 있다) */
    fun usesPlayIntegrity(packageName: String, userId: Int): Boolean =
        runCatching { IntegrityUse.used(userId, packageName) }.getOrDefault(false)

    /** 마지막 앱이 아니면 같은 공간의 다른 앱과 채널을 유지한다. 실패하면 목록을 남겨 다시 시도할 수 있게 한다. */
    suspend fun delete(packageName: String, userId: Int, keepUser: Boolean = false) = maintenance {
        checkNotNull(BEnvironment.getExternalVirtualRoot())
        val pm = packages()
        pm.stopPackage(packageName, userId)
        runCatching { PushRegistrations.unregister(AppGraph.app, userId, packageName) }
            .onFailure { Log.e(TAG, "push unregister", it) }
        pm.uninstallPackageAsUser(packageName, userId)
        check(!pm.isInstalled(packageName, userId))
        SpaceNotifications.cancel(AppGraph.app, packageName, userId, false)
        runCatching { IntegrityUse.clear(userId, packageName) }
        val dirs = if (keepUser) {
            listOf(
                BEnvironment.getDataDir(packageName, userId),
                BEnvironment.getDeDataDir(packageName, userId),
                BEnvironment.getExternalDataDir(packageName, userId),
            )
        } else {
            SpaceNotifications.deleteChannels(AppGraph.app, userId)
            core.deleteUser(userId)
            listOf(BEnvironment.getUserDir(userId), BEnvironment.getExternalUserDir(userId))
        }
        dirs.forEach { check(it.deleteRecursively()) }
    }

    /** null 은 측정 실패, 0은 실제 빈 공간이다. */
    suspend fun usage(packageName: String, userId: Int): SpaceUsage? = withContext(Dispatchers.IO) {
        try {
            files(packageName, userId).measure { ensureActive() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "storage measurement failed", e)
            null
        }
    }
}
