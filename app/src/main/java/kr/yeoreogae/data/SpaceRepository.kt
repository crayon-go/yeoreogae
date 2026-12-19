package kr.yeoreogae.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kr.yeoreogae.R
import kr.yeoreogae.engine.SpaceEngine
import kr.yeoreogae.shortcut.Shortcuts

/** 공간 목록(SpaceStore)과 공간 엔진(SpaceEngine)을 함께 다루는 곳 */
class SpaceRepository(
    private val context: Context,
    private val store: SpaceStore,
) {
    val spaces = store.spaces
    val readFailed = store.readFailed
    suspend fun retryLoad(): Boolean = writeLock.withLock {
        withContext(Dispatchers.IO) {
            store.retryLoad().also { if (it) syncLocks() }
        }
    }
    val pendingSave = store.pendingSave
    suspend fun retrySave() = withContext(Dispatchers.IO) { store.retrySave() }

    fun get(id: Long) = store.get(id)

    /** 만든 공간 수와, 중간에 멈췄으면 그 오류 */
    data class CreateResult(val created: List<Space>, val error: String?)

    /** 방금 만든 공간 (홈이 '지금 열기'를 보여 주거나, 첫 공간이면 바로 연다) */
    data class JustCreated(val spaceId: Long, val firstEver: Boolean)
    private val _justCreated = MutableStateFlow<JustCreated?>(null)
    val justCreated = _justCreated.asStateFlow()
    fun consumeJustCreated() { _justCreated.value = null }

    /**
     * [packageName] 앱의 공간을 [count]개 만든다. 하나라도 실패하면 거기서 멈춘다 (그 전까지 만든 것은 남는다).
     */
    suspend fun create(
        packageName: String,
        count: Int,
        firstName: String? = null,
        onProgress: (done: Int) -> Unit = {},
    ): CreateResult = writeLock.withLock { createLocked(packageName, count, firstName, onProgress) }

    /**
     * 공간 만들기·앱 넣기·지우기·되돌리기는 한 번에 하나씩. 빈 엔진 userId 를 고른 뒤 설치까지 몇 초 걸리는데,
     * 그 사이 다른 곳(링크 공유 창, 두 번 누르기)에서 또 만들면 같은 userId 를 골라 서로의 데이터를 지운다.
     */
    private val writeLock = Mutex()

    private suspend fun createLocked(
        packageName: String,
        count: Int,
        firstName: String?,
        onProgress: (done: Int) -> Unit,
    ): CreateResult {
        val label = InstalledApps.label(context, packageName) ?: packageName
        if (readFailed.value) return CreateResult(emptyList(), context.getString(R.string.space_read_failed))
        val firstEver = store.spaces.value.isEmpty()
        val made = mutableListOf<Space>()
        fun finish(error: String?): CreateResult {
            made.firstOrNull()?.let { _justCreated.value = JustCreated(it.id, firstEver) }
            return CreateResult(made, error)
        }
        repeat(count) { i ->
            val userId = store.nextUserId()
            val number = store.nextNumber(packageName)
            when (val r = SpaceEngine.install(packageName, userId, fresh = true)) {
                is SpaceEngine.Result.Fail -> {
                    if (r.installStarted) SpaceEngine.delete(packageName, userId)
                    return finish(r.message)
                }
                SpaceEngine.Result.Ok -> {
                    val s = Space(
                        id = store.nextId(),
                        userId = userId,
                        packageName = packageName,
                        number = number,
                        appLabel = label,
                        customName = if (i == 0) firstName else null,
                    )
                    store.add(s)
                    made += s
                }
            }
            onProgress(i + 1)
        }
        return finish(null)
    }

    /** 홈·바로가기·공유에서 엔진이 실행에 성공한 경우에만 최근 기록과 광고 유예 횟수를 갱신한다. */
    suspend fun markUsed(space: Space) {
        val now = System.currentTimeMillis()
        if (!AdFree.isPersonalBuild) kr.yeoreogae.ads.AdPacing.onOpened()
        withContext(Dispatchers.IO) {
            store.markUsed(space.id, now)
        }
    }

    suspend fun open(space: Space): String? = writeLock.withLock {
        if (store.get(space.id) == null) return@withLock context.getString(R.string.shortcut_space_deleted)
        val result = SpaceEngine.launch(space.packageName, space.userId)
        if (result is SpaceEngine.Result.Fail) return@withLock result.message
        markUsed(space)
        kr.yeoreogae.AppGraph.prefs.let { it.goodOpens = it.goodOpens + 1 }
        null
    }

    // 삭제·재생성 중 오래된 행에서 들어온 조작이 다른 공간에 반영되지 않게 한다.
    private suspend fun maintain(space: Space, action: suspend () -> SpaceEngine.Result): String? = writeLock.withLock {
        if (store.get(space.id) == null) return@withLock context.getString(R.string.shortcut_space_deleted)
        (action() as? SpaceEngine.Result.Fail)?.message
    }

    suspend fun forceStop(space: Space) = maintain(space) { SpaceEngine.forceStop(space.packageName, space.userId) }
    suspend fun clearCache(space: Space) = maintain(space) { SpaceEngine.clearCache(space.packageName, space.userId) }
    suspend fun clearData(space: Space) = maintain(space) { SpaceEngine.clearData(space.packageName, space.userId) }

    /** 같은 공간(userId)을 함께 쓰는 다른 앱 (D9) */
    fun companions(space: Space): List<Space> = store.spaces.value.filter { it.userId == space.userId && it.id != space.id }

    /**
     * 이 공간에 앱을 하나 더 넣는다 (D9). 같은 가상 사용자라 계정·로그인을 함께 쓴다
     * (예: 카카오톡 공간에 카카오맵 → 카카오 계정으로 로그인).
     */
    suspend fun addToSpace(space: Space, packageName: String): CreateResult = writeLock.withLock { addToSpaceLocked(space, packageName) }

    private suspend fun addToSpaceLocked(space: Space, packageName: String): CreateResult {
        if (store.get(space.id) == null) return CreateResult(emptyList(), context.getString(R.string.shortcut_space_deleted))
        if (store.spaces.value.any { it.userId == space.userId && it.packageName == packageName }) return CreateResult(emptyList(), null)
        val label = InstalledApps.label(context, packageName) ?: packageName
        return when (val r = SpaceEngine.install(packageName, space.userId, fresh = false)) {
            is SpaceEngine.Result.Fail -> CreateResult(emptyList(), r.message)
            SpaceEngine.Result.Ok -> {
                val s = Space(
                    id = store.nextId(),
                    userId = space.userId,
                    packageName = packageName,
                    number = store.nextNumber(packageName),
                    appLabel = label,
                    colorTag = space.colorTag ?: (space.number - 1).mod(kr.yeoreogae.ui.theme.SpaceColors.all.size),
                    notificationsEnabled = space.notificationsEnabled,
                    hoursDays = space.hoursDays, hoursStart = space.hoursStart, hoursEnd = space.hoursEnd,
                )
                store.add(s)
                CreateResult(listOf(s), null)
            }
        }
    }

    suspend fun delete(space: Space) = maintain(space) {
        // 확인한 삭제가 시작된 뒤 화면이 닫혀도 엔진과 목록의 정리를 함께 마친다.
        withContext(NonCancellable) {
            val current = store.get(space.id) ?: return@withContext SpaceEngine.Result.Fail(context.getString(R.string.shortcut_space_deleted))
            val result = SpaceEngine.delete(current.packageName, current.userId, keepUser = companions(current).isNotEmpty())
            if (result is SpaceEngine.Result.Fail) return@withContext result
            store.remove(current.id)
            if (current.locked) syncLocks()
            Shortcuts.remove(context, current)
            current.customIconPath?.let { java.io.File(it).delete() }
            kr.yeoreogae.link.LinkRules.removeSpace(context, current.id)
            if (pendingSave.value) SpaceEngine.Result.Fail(context.getString(R.string.space_save_failed))
            else SpaceEngine.Result.Ok
        }
    }

    suspend fun usage(space: Space) = SpaceEngine.usage(space.packageName, space.userId)

    fun rename(space: Space, name: String?) {
        store.update(space.id) { it.copy(customName = name?.trim()?.ifEmpty { null }) }
        store.get(space.id)?.let { Shortcuts.update(context, it) }
    }

    fun setIcon(space: Space, path: String?) {
        space.customIconPath?.takeIf { it != path }?.let { java.io.File(it).delete(); Icons.invalidate(it) }
        store.update(space.id) { it.copy(customIconPath = path) }
        store.get(space.id)?.let { Shortcuts.update(context, it) }
    }

    fun setColor(space: Space, tag: Int?) {
        store.update(space.id) { it.copy(colorTag = tag) }
        store.get(space.id)?.let { Shortcuts.update(context, it) }
    }

    fun setHours(space: Space, days: Int, start: Int, end: Int) =
        store.update(space.id) { it.copy(hoursDays = days, hoursStart = start, hoursEnd = end) }

    fun setNotifications(space: Space, enabled: Boolean) =
        store.update(space.id) { it.copy(notificationsEnabled = enabled) }

    fun setLocked(space: Space, locked: Boolean) {
        store.update(space.id) { it.copy(locked = locked) }
        syncLocks()
    }

    // ───────── 공간 설정 백업 (D8, data/SpaceBackup.kt) ─────────

    fun exportBackup(): String {
        check(!readFailed.value)
        return SpaceBackup.export(store.spaces.value, kr.yeoreogae.link.LinkRules.all(context)) { s ->
            s.customIconPath?.let { java.io.File(it) }?.takeIf { it.isFile && it.length() < 512 * 1024 }?.readBytes()
        }
    }

    data class RestoreResult(val updated: Int, val created: Int, val error: String?)

    /** 백업을 되돌린다: 있는 공간은 덮어쓰고, 없는 것은 만든다. 하나 만들기에 실패하면 거기서 멈춘다 */
    suspend fun restore(plan: SpaceBackup.Plan, rules: List<SpaceBackup.Rule>, onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }): RestoreResult = writeLock.withLock {
        if (readFailed.value) return@withLock RestoreResult(0, 0, context.getString(R.string.space_read_failed))
        val canLock = kr.yeoreogae.lock.LockAuth.supported && kr.yeoreogae.lock.LockAuth.deviceSecure(context)
        val total = plan.update.size + plan.create.size
        val idByKey = HashMap<Pair<String, Int>, Long>()
        var done = 0
        fun put(id: Long, e: SpaceBackup.Entry) {
            val icon = e.icon?.let { Icons.saveIconBytes(context, id, it) }
            store.get(id)?.customIconPath?.takeIf { it != icon }?.let { java.io.File(it).delete(); Icons.invalidate(it) }
            store.update(id) { SpaceBackup.applyTo(it, e, canLock).copy(customIconPath = icon) }
            store.get(id)?.let { Shortcuts.update(context, it) }
            idByKey[e.key] = id
            onProgress(++done, total)
        }
        for ((s, e) in plan.update) put(s.id, e)
        var error: String? = null
        for (e in plan.create) {
            // 함께 쓰던 앱이면 주인 공간에 넣는다 (D9). 주인이 없으면 따로 만든다
            val owner = e.with?.let { idByKey[it] }?.let { store.get(it) }
            val r = if (owner != null) addToSpaceLocked(owner, e.packageName) else createLocked(e.packageName, 1, null) {}
            val made = r.created.firstOrNull()
            if (made == null) { error = r.error ?: e.packageName; break }
            put(made.id, e)
        }
        consumeJustCreated()
        for (r in rules) idByKey[r.packageName to r.number]?.let { kr.yeoreogae.link.LinkRules.set(context, r.host, it) }
        syncLocks()
        RestoreResult(plan.update.size, idByKey.size - plan.update.size, error)
    }

    /** 공간 프로세스가 읽는 잠금 목록 파일을 공간 목록과 맞춘다 */
    fun syncLocks() {
        if (!readFailed.value) kr.yeoreogae.lock.SpaceLocks.write(context, store.spaces.value)
    }

    /** 원본 앱이 폰에서 지워졌는지 */
    fun isSourceMissing(space: Space): Boolean = InstalledApps.missing(context, space.packageName)
}
