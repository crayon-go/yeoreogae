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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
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
    val readFailed = repo.readFailed
    val pendingSave = repo.pendingSave
    fun retryStorage() = viewModelScope.launch {
        if (readFailed.value) {
            if (!repo.retryLoad()) toast(str(R.string.space_read_failed))
        } else if (!repo.retrySave()) toast(str(R.string.space_save_failed))
    }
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

    private fun toast(s: String) { _messages.tryEmit(s) }

    private fun settingFeedback(message: String) =
        toast(if (pendingSave.value) str(R.string.space_save_failed) else message)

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
    fun stopRunning() = stopMany(spaces.value.filter { it.id in _running.value })

    fun setColor(space: Space, tag: Int?) = repo.setColor(space, tag)

    fun toggleCompact() = AppGraph.prefs.setCompact(!compact.value)

    fun startSelecting() { _selecting.value = true; _selected.value = emptySet() }
    fun stopSelecting() { _selecting.value = false; _selected.value = emptySet() }
    fun toggle(id: Long) { _selected.value = _selected.value.let { if (id in it) it - id else it + id } }
    fun selectAll() { _selected.value = spaces.value.map { it.id }.toSet() }

    private fun selectedSpaces() = spaces.value.filter { it.id in _selected.value }

    /** 실패한 공간은 사용자가 직접 재시도한다. 이미 전달된 실행을 자동 반복하지 않는다. */
    data class OpenFailure(val id: Long, val message: String)
    private val _failure = MutableStateFlow<OpenFailure?>(null)
    val failure = _failure.asStateFlow()
    fun dismissFailure() { _failure.value = null }

    private val _opening = MutableStateFlow<Long?>(null)
    val opening = _opening.asStateFlow()
    private var openingTimeout: kotlinx.coroutines.Job? = null
    private var request = 0L

    fun open(space: Space, activity: android.app.Activity? = null, retry: Boolean = false) = viewModelScope.launch {
        if (_opening.value != null || _busy.value != null) return@launch
        val token = ++request
        _opening.value = space.id
        dismissFailure()
        fun pending() = request == token && _opening.value == space.id
        fun finish() {
            if (!pending()) return
            openingTimeout?.cancel()
            _opening.value = null
        }
        val missing = withContext(Dispatchers.IO) { repo.isSourceMissing(space) }
        if (missing) {
            _failure.value = OpenFailure(space.id, str(R.string.home_toast_source_missing))
            finish()
            return@launch
        }
        if (activity != null && (activity.isFinishing || activity.isDestroyed)) {
            finish()
            return@launch
        }
        // 타임아웃은 인증·광고 응답에만 적용한다. 이전 요청의 늦은 콜백은 새 실행에 관여하지 않는다.
        openingTimeout = viewModelScope.launch { delay(120_000); finish() }
        var dispatched = false
        val go: () -> Unit = {
            if (pending() && !dispatched) {
                dispatched = true
                openingTimeout?.cancel()
                viewModelScope.launch {
                    try {
                        val error = repo.open(space)
                        if (error != null) _failure.value = OpenFailure(space.id, error)
                        else {
                            SpaceNotifications.clear(space.id)
                            delay(1500)
                        }
                    } finally {
                        finish()
                    }
                }
            }
        }
        if (activity == null) { go(); return@launch }
        kr.yeoreogae.lock.LockGate.confirmOpen(activity, space, cancel = { finish() }) {
            if (!pending()) return@confirmOpen
            if (retry || !kr.yeoreogae.ads.Ads.hasInterstitial()) {
                go()
                return@confirmOpen
            }
            viewModelScope.launch checkAd@{
                // 홈이 유휴 상태였더라도 막 도착한 알림에는 광고를 끼우지 않는다.
                val alreadyUnread = (notificationCounts.value[space.id] ?: 0) > 0
                val refreshed = withContext(Dispatchers.IO) {
                    SpaceNotifications.refresh(getApplication(), spaces.value)
                }
                if (!pending()) return@checkAd
                if (activity.isFinishing || activity.isDestroyed) { finish(); return@checkAd }
                val unread = alreadyUnread || !refreshed || (notificationCounts.value[space.id] ?: 0) > 0
                if (!kr.yeoreogae.ads.Ads.beforeOpen(activity, space.lastUsedAt, unread, go)) finish()
            }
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
        if (_busy.value != null) return@launch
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

    val homePins = AppGraph.prefs.homePins

    fun toggleHomePin(space: Space) {
        val list = spaces.value
        if (list.none { it.id == space.id }) return
        val current = HomeShortcuts.active(list, homePins.value)
        val next = HomeShortcuts.toggle(list, current, space.id)
        if (next == current) {
            toast(str(R.string.home_pin_limit, HomeShortcuts.MAX_PINS))
            return
        }
        AppGraph.prefs.setHomePins(next)
        toast(str(if (space.id in next) R.string.home_pinned else R.string.home_unpinned))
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
        settingFeedback(str(if (locked) R.string.home_toast_lock_on else R.string.home_toast_lock_off))
    }

    fun setHours(space: Space, days: Int, start: Int, end: Int) {
        repo.setHours(space, days, start, end)
        settingFeedback(if (days == 0) str(R.string.hours_toast_always) else str(R.string.hours_toast_set, Hours.summary(getApplication(), space.copy(hoursDays = days, hoursStart = start, hoursEnd = end))))
    }

    fun toggleNotifications(space: Space) {
        val next = !space.notificationsEnabled
        repo.setNotifications(space, next)
        settingFeedback(str(if (next) R.string.home_toast_notifications_on else R.string.home_toast_notifications_off))
    }

    fun forceStop(space: Space) = viewModelScope.launch {
        val error = repo.forceStop(space)
        refreshRunning()
        toast(error ?: str(R.string.home_toast_stopped, space.displayName.josaKo("을", "를")))
    }

    private fun perform(label: Int, success: Int, action: suspend () -> String?) = viewModelScope.launch {
        if (_busy.value != null) return@launch
        _busy.value = str(label)
        try {
            toast(action() ?: str(success))
        } finally {
            _busy.value = null
        }
        refreshRunning()
    }

    fun clearCache(space: Space) = perform(R.string.home_busy_clearing_cache, R.string.home_toast_cache_cleared) {
        repo.clearCache(space)
    }

    fun clearData(space: Space) = perform(R.string.home_busy_clearing_storage, R.string.home_toast_storage_cleared) {
        repo.clearData(space)
    }

    fun delete(space: Space) = perform(R.string.home_busy_deleting, R.string.home_toast_deleted) {
        repo.delete(space)
    }

    suspend fun usage(space: Space) = repo.usage(space)

    // ── 여러 개 한꺼번에 ──
    fun pinSelected() {
        selectedSpaces().forEach { pinShortcut(it) }
        stopSelecting()
    }

    fun stopSelected() = stopMany(selectedSpaces())

    private fun stopMany(list: List<Space>) = viewModelScope.launch {
        val error = list.firstNotNullOfOrNull { repo.forceStop(it) }
        refreshRunning()
        if (error == null) stopSelecting()
        toast(error ?: plural(R.plurals.home_toast_stopped_count, list.size))
    }

    fun deleteSelected() = viewModelScope.launch {
        if (_busy.value != null) return@launch
        val list = selectedSpaces()
        _busy.value = str(R.string.home_busy_deleting_multiple)
        try {
            for (space in list) {
                val error = repo.delete(space)
                if (repo.get(space.id) == null) _selected.value = _selected.value - space.id
                if (error != null) {
                    toast(error)
                    return@launch
                }
            }
            stopSelecting()
            toast(plural(R.plurals.home_toast_deleted_count, list.size))
        } finally {
            _busy.value = null
        }
    }
}
