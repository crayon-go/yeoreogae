package kr.yeoreogae.ui.home

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R
import kr.yeoreogae.data.Icons
import kr.yeoreogae.data.Space
import kr.yeoreogae.notify.SpaceNotifications
import kr.yeoreogae.shortcut.Shortcuts
import kr.yeoreogae.ui.common.josaKo

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AppGraph.repo
    val spaces: StateFlow<List<Space>> = repo.spaces
    val justCreated = repo.justCreated
    fun consumeJustCreated() = repo.consumeJustCreated()
    val compact: StateFlow<Boolean> = AppGraph.prefs.compact
    val notificationCounts = SpaceNotifications.counts

    private val _selecting = MutableStateFlow(false)
    val selecting = _selecting.asStateFlow()
    private val _selected = MutableStateFlow<Set<Long>>(emptySet())
    val selected = _selected.asStateFlow()

    /** 진행 중인 작업 안내 문구 (null 이면 없음) */
    private val _busy = MutableStateFlow<String?>(null)
    val busy = _busy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private fun str(id: Int, vararg args: Any): String = getApplication<Application>().getString(id, *args)
    private fun plural(id: Int, count: Int): String =
        getApplication<Application>().resources.getQuantityString(id, count, count)

    private fun toast(s: String) { android.util.Log.i("YrgHome", "toast: $s"); _messages.tryEmit(s) }

    /** 아직 확인하지 않은 가장 최근의 비정상 종료 기록 */
    private val _crash = MutableStateFlow<kr.yeoreogae.data.SpaceCrash?>(null)
    val crash = _crash.asStateFlow()

    fun checkCrashes() {
        val app = getApplication<Application>()
        // 지금 있는 공간의 기록만 (지운 공간의 옛 기록이 빈 홈에 패키지 이름으로 뜨던 것)
        val live = repo.spaces.value.map { it.userId to it.packageName }.toSet()
        _crash.value = kr.yeoreogae.data.SpaceCrashes.since(app, AppGraph.prefs.crashSeenAt)
            .firstOrNull { (it.userId to it.packageName) in live }
        kr.yeoreogae.data.SpaceCrashes.prune(app)
    }

    fun dismissCrash() {
        _crash.value?.let { AppGraph.prefs.crashSeenAt = it.time }
        _crash.value = null
    }

    /** 지금 실행 중인 공간 id (F4): 홈이 보이는 동안 몇 초마다 갱신 */
    private val _running = MutableStateFlow<Set<Long>>(emptySet())
    val running = _running.asStateFlow()

    suspend fun refreshRunning() {
        val list = repo.spaces.value
        val on = kr.yeoreogae.engine.SpaceEngine.running(list.map { it.userId to it.packageName }.distinct())
        _running.value = list.filter { (it.userId to it.packageName) in on }.map { it.id }.toSet()
    }

    /** 실행 중인 공간 모두 종료 (F4) */
    fun stopRunning() = viewModelScope.launch {
        val list = spaces.value.filter { it.id in _running.value }
        list.forEach { repo.forceStop(it) }
        refreshRunning()
        toast(plural(R.plurals.home_toast_stopped_count, list.size))
    }

    fun setColor(space: Space, tag: Int?) = repo.setColor(space, tag)

    fun toggleCompact() = AppGraph.prefs.setCompact(!compact.value)

    fun startSelecting() { _selecting.value = true; _selected.value = emptySet() }
    fun stopSelecting() { _selecting.value = false; _selected.value = emptySet() }
    fun toggle(id: Long) { _selected.value = _selected.value.let { if (id in it) it - id else it + id } }
    fun selectAll() { _selected.value = spaces.value.map { it.id }.toSet() }

    private fun selectedSpaces() = spaces.value.filter { it.id in _selected.value }

    /**
     * 공간 열기. [activity]가 있으면 Play 빌드는 광고를 보여 준 뒤에 연다(ads/Ads.kt).
     * 원본 앱이 지워졌으면 광고 없이 안내만 한다.
     */
    /** 지금 여는 중인 공간 (C2): 목록에 '여는 중' 표시, 그동안 다른 공간을 눌러도 무시 */
    private val _opening = MutableStateFlow<Long?>(null)
    val opening = _opening.asStateFlow()
    private var openingTimeout: kotlinx.coroutines.Job? = null
    private fun doneOpening() { openingTimeout?.cancel(); _opening.value = null }

    fun open(space: Space, activity: android.app.Activity? = null) = viewModelScope.launch {
        if (_opening.value != null) return@launch
        if (repo.isSourceMissing(space)) {
            toast(str(R.string.home_toast_source_missing))
            return@launch
        }
        _opening.value = space.id
        // 혹시 어디선가 끝을 못 받아도 표시가 남지 않게
        openingTimeout = viewModelScope.launch { kotlinx.coroutines.delay(60_000); _opening.value = null }
        val go: () -> Unit = {
            viewModelScope.launch {
                SpaceNotifications.clear(space.id)
                repo.open(space)?.let { toast(it) }
                // 공간 화면이 뜰 시간을 조금 두고 표시를 지운다
                kotlinx.coroutines.delay(1500)
                doneOpening()
            }
        }
        val unread = (notificationCounts.value[space.id] ?: 0) > 0
        if (activity == null) { go(); return@launch }
        // 잠근 공간은 본인 확인을 먼저 하고, 그다음 광고 → 열기
        kr.yeoreogae.lock.LockGate.confirmOpen(activity, space, cancel = { doneOpening() }) {
            // 광고가 이미 떠 있어 무시된 경우(false)에는 열기가 오지 않으므로 표시를 바로 지운다
            if (!kr.yeoreogae.ads.Ads.beforeOpen(activity, space.id, unread, go)) doneOpening()
        }
    }

    /** 빈 홈의 '바로 만들기' (C5): 앱을 골라 공간 하나를 바로 만든다 (첫 공간이면 곧바로 열림) */
    fun createQuick(packageName: String) = viewModelScope.launch {
        if (_busy.value != null) return@launch
        _busy.value = str(R.string.home_busy_creating)
        val r = repo.create(packageName, 1)
        _busy.value = null
        r.error?.let { toast(str(R.string.add_create_failed, it)) }
    }

    fun duplicate(space: Space) = viewModelScope.launch {
        _busy.value = str(R.string.home_busy_creating)
        val r = repo.create(space.packageName, 1)
        _busy.value = null
        // 성공하면 홈 위쪽의 '지금 열기' 카드가 알려 준다
        r.error?.let { toast(it) }
    }

    /** 이 공간에 앱 하나 더 (D9): 같은 계정·로그인을 함께 쓴다 */
    fun addToSpace(space: Space, app: kr.yeoreogae.data.InstalledApp) = viewModelScope.launch {
        if (_busy.value != null) return@launch
        _busy.value = str(R.string.home_busy_creating)
        val r = repo.addToSpace(space, app.packageName)
        _busy.value = null
        when {
            r.error != null -> toast(str(R.string.add_create_failed, r.error))
            r.created.isNotEmpty() -> toast(str(R.string.together_added, app.label, space.displayName))
        }
    }

    fun pinShortcut(space: Space) {
        if (!Shortcuts.pin(getApplication(), space)) toast(str(R.string.home_toast_shortcut_unsupported))
    }

    fun rename(space: Space, name: String) = repo.rename(space, name)

    fun setIcon(space: Space, uri: Uri?) = viewModelScope.launch {
        if (uri == null) { repo.setIcon(space, null); return@launch }
        val path = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            Icons.saveCustomIcon(getApplication(), space.id, uri)
        }
        if (path == null) toast(str(R.string.home_toast_image_failed)) else repo.setIcon(space, path)
    }

    fun setLocked(space: Space, locked: Boolean) {
        repo.setLocked(space, locked)
        toast(str(if (locked) R.string.home_toast_lock_on else R.string.home_toast_lock_off))
    }

    fun setHours(space: Space, days: Int, start: Int, end: Int) {
        repo.setHours(space, days, start, end)
        toast(if (days == 0) str(R.string.hours_toast_always) else str(R.string.hours_toast_set, Hours.summary(getApplication(), space.copy(hoursDays = days, hoursStart = start, hoursEnd = end))))
    }

    fun toggleNotifications(space: Space) {
        val next = !space.notificationsEnabled
        repo.setNotifications(space, next)
        toast(str(if (next) R.string.home_toast_notifications_on else R.string.home_toast_notifications_off))
    }

    fun forceStop(space: Space) = viewModelScope.launch {
        repo.forceStop(space)
        refreshRunning()
        toast(str(R.string.home_toast_stopped, space.displayName.josaKo("을", "를")))
    }

    fun clearCache(space: Space) = viewModelScope.launch {
        _busy.value = str(R.string.home_busy_clearing_cache)
        repo.clearCache(space)
        _busy.value = null
        toast(str(R.string.home_toast_cache_cleared))
    }

    fun clearData(space: Space) = viewModelScope.launch {
        _busy.value = str(R.string.home_busy_clearing_storage)
        repo.clearData(space)
        _busy.value = null
        toast(str(R.string.home_toast_storage_cleared))
    }

    fun delete(space: Space) = viewModelScope.launch {
        _busy.value = str(R.string.home_busy_deleting)
        repo.delete(space)
        _busy.value = null
        toast(str(R.string.home_toast_deleted))
    }

    suspend fun storageBytes(space: Space) = repo.storageBytes(space)

    // ── 여러 개 한꺼번에 ──
    fun pinSelected() {
        selectedSpaces().forEach { pinShortcut(it) }
        stopSelecting()
    }

    fun stopSelected() = viewModelScope.launch {
        val list = selectedSpaces()
        list.forEach { repo.forceStop(it) }
        refreshRunning()
        stopSelecting()
        toast(plural(R.plurals.home_toast_stopped_count, list.size))
    }

    fun deleteSelected() = viewModelScope.launch {
        val list = selectedSpaces()
        _busy.value = str(R.string.home_busy_deleting_multiple)
        list.forEach { repo.delete(it) }
        _busy.value = null
        stopSelecting()
        toast(plural(R.plurals.home_toast_deleted_count, list.size))
    }
}
