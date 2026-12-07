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
import kr.yeoreogae.data.Icons
import kr.yeoreogae.data.Space
import kr.yeoreogae.notify.SpaceNotifications
import kr.yeoreogae.shortcut.Shortcuts
import kr.yeoreogae.ui.common.josa

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AppGraph.repo
    val spaces: StateFlow<List<Space>> = repo.spaces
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

    private fun toast(s: String) { android.util.Log.i("YrgHome", "toast: $s"); _messages.tryEmit(s) }

    /** 아직 확인하지 않은 가장 최근의 비정상 종료 기록 */
    private val _crash = MutableStateFlow<kr.yeoreogae.data.SpaceCrash?>(null)
    val crash = _crash.asStateFlow()

    fun checkCrashes() {
        val app = getApplication<Application>()
        _crash.value = kr.yeoreogae.data.SpaceCrashes.since(app, AppGraph.prefs.crashSeenAt).firstOrNull()
        kr.yeoreogae.data.SpaceCrashes.prune(app)
    }

    fun dismissCrash() {
        _crash.value?.let { AppGraph.prefs.crashSeenAt = it.time }
        _crash.value = null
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
    fun open(space: Space, activity: android.app.Activity? = null) = viewModelScope.launch {
        if (repo.isSourceMissing(space)) {
            toast("원본 앱이 폰에서 삭제돼서 열 수 없어요. 앱을 다시 설치해 주세요.")
            return@launch
        }
        val go: () -> Unit = {
            viewModelScope.launch {
                SpaceNotifications.clear(space.id)
                repo.open(space)?.let { toast(it) }
            }
        }
        if (activity == null) go() else kr.yeoreogae.ads.Ads.beforeOpen(activity, go)
    }

    fun duplicate(space: Space) = viewModelScope.launch {
        _busy.value = "공간을 만드는 중이에요"
        val err = repo.create(space.packageName, 1)
        _busy.value = null
        toast(err ?: "${space.appLabel} 공간을 하나 더 만들었어요")
    }

    fun pinShortcut(space: Space) {
        if (!Shortcuts.pin(getApplication(), space)) toast("이 홈 화면 앱은 바로가기 추가를 지원하지 않아요")
    }

    fun rename(space: Space, name: String) = repo.rename(space, name)

    fun setIcon(space: Space, uri: Uri?) = viewModelScope.launch {
        if (uri == null) { repo.setIcon(space, null); return@launch }
        val path = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            Icons.saveCustomIcon(getApplication(), space.id, uri)
        }
        if (path == null) toast("이미지를 불러오지 못했어요") else repo.setIcon(space, path)
    }

    fun setLocked(space: Space, locked: Boolean) {
        repo.setLocked(space, locked)
        toast(if (locked) "이제 이 공간을 열 때 지문이나 화면 잠금으로 확인해요" else "이 공간의 잠금을 껐어요")
    }

    fun toggleNotifications(space: Space) {
        val next = !space.notificationsEnabled
        repo.setNotifications(space, next)
        toast(if (next) "이 공간의 알림을 받아요" else "이 공간의 알림을 끕니다")
    }

    fun forceStop(space: Space) = viewModelScope.launch {
        repo.forceStop(space)
        toast("${space.displayName.josa("을", "를")} 종료했어요")
    }

    fun clearCache(space: Space) = viewModelScope.launch {
        _busy.value = "캐시를 지우는 중이에요"
        repo.clearCache(space)
        _busy.value = null
        toast("캐시를 지웠어요")
    }

    fun clearData(space: Space) = viewModelScope.launch {
        _busy.value = "저장소를 지우는 중이에요"
        repo.clearData(space)
        _busy.value = null
        toast("저장소를 지웠어요. 처음 상태로 돌아갔어요")
    }

    fun delete(space: Space) = viewModelScope.launch {
        _busy.value = "공간을 삭제하는 중이에요"
        repo.delete(space)
        _busy.value = null
        toast("공간을 삭제했어요")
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
        stopSelecting()
        toast("${list.size}개 공간을 종료했어요")
    }

    fun deleteSelected() = viewModelScope.launch {
        val list = selectedSpaces()
        _busy.value = "공간을 삭제하는 중이에요"
        list.forEach { repo.delete(it) }
        _busy.value = null
        stopSelecting()
        toast("${list.size}개 공간을 삭제했어요")
    }
}
