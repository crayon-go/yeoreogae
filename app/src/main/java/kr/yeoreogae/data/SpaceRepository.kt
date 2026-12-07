package kr.yeoreogae.data

import android.content.Context
import kr.yeoreogae.engine.SpaceEngine
import kr.yeoreogae.shortcut.Shortcuts

/** 공간 목록(SpaceStore)과 공간 엔진(SpaceEngine)을 함께 다루는 곳 */
class SpaceRepository(
    private val context: Context,
    private val store: SpaceStore,
) {
    val spaces = store.spaces

    fun get(id: Long) = store.get(id)

    /**
     * [packageName] 앱의 공간을 [count]개 만든다. 하나라도 실패하면 거기서 멈추고 오류를 돌려준다.
     * @return 실패 메시지, 모두 성공하면 null
     */
    suspend fun create(
        packageName: String,
        count: Int,
        firstName: String? = null,
        onProgress: (done: Int) -> Unit = {},
    ): String? {
        val label = InstalledApps.label(context, packageName) ?: packageName
        repeat(count) { i ->
            val userId = store.nextUserId()
            val number = store.nextNumber(packageName)
            when (val r = SpaceEngine.install(packageName, userId, fresh = true)) {
                is SpaceEngine.Result.Fail -> {
                    SpaceEngine.delete(packageName, userId)
                    return r.message
                }
                SpaceEngine.Result.Ok -> store.add(
                    Space(
                        id = store.nextId(),
                        userId = userId,
                        packageName = packageName,
                        number = number,
                        appLabel = label,
                        customName = if (i == 0) firstName else null,
                    )
                )
            }
            onProgress(i + 1)
        }
        return null
    }

    suspend fun open(space: Space): String? {
        store.update(space.id) { it.copy(lastUsedAt = System.currentTimeMillis()) }
        return (SpaceEngine.launch(space.packageName, space.userId) as? SpaceEngine.Result.Fail)?.message
    }

    suspend fun forceStop(space: Space) = SpaceEngine.forceStop(space.packageName, space.userId)

    suspend fun clearCache(space: Space) = SpaceEngine.clearCache(space.packageName, space.userId)

    suspend fun clearData(space: Space) = SpaceEngine.clearData(space.packageName, space.userId)

    suspend fun delete(space: Space) {
        SpaceEngine.delete(space.packageName, space.userId)
        Shortcuts.remove(context, space)
        space.customIconPath?.let { java.io.File(it).delete() }
        store.remove(space.id)
        if (space.locked) syncLocks()
    }

    suspend fun storageBytes(space: Space) = SpaceEngine.storageBytes(space.packageName, space.userId)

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

    fun setNotifications(space: Space, enabled: Boolean) =
        store.update(space.id) { it.copy(notificationsEnabled = enabled) }

    fun setLocked(space: Space, locked: Boolean) {
        store.update(space.id) { it.copy(locked = locked) }
        syncLocks()
    }

    /** 공간 프로세스가 읽는 잠금 목록 파일을 공간 목록과 맞춘다 */
    fun syncLocks() = kr.yeoreogae.lock.SpaceLocks.write(context, store.spaces.value)

    /** 원본 앱이 폰에서 지워졌는지 */
    fun isSourceMissing(space: Space): Boolean = InstalledApps.label(context, space.packageName) == null
}
