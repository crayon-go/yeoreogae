package kr.yeoreogae

import android.app.Application
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kr.yeoreogae.shortcut.Shortcuts
import kr.yeoreogae.data.Prefs
import kr.yeoreogae.data.SpaceRepository
import kr.yeoreogae.data.SpaceStore

/** 메인 프로세스에서 쓰는 싱글턴 모음 (간단한 수동 DI) */
object AppGraph {
    lateinit var app: Application
        private set
    lateinit var prefs: Prefs
        private set
    lateinit var repo: SpaceRepository
        private set

    /** 화면이 회전·재생성돼도 끊기면 안 되는 작업(공간 만들기, 백업 되돌리기)용. 앱 프로세스가 사는 동안 유지 */
    val appScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main)

    fun init(app: Application) {
        this.app = app
        prefs = Prefs(app)
        repo = SpaceRepository(app, SpaceStore(app))
        kr.yeoreogae.data.AdFree.init(app)
        kr.yeoreogae.ads.AdPacing.init(app)
        repo.syncLocks()
        // 지운 공간의 알림 채널·엔진의 쓰지 않는 채널 정리 (첫 화면을 늦추지 않게 조금 뒤에, 한 번)
        appScope.launch {
            kotlinx.coroutines.delay(5_000)
            if (!repo.readFailed.value) kr.yeoreogae.engine.SpaceEngine.cleanupNotifications()
        }
        // 공간 목록(최근 연 순서·이름·잠금)이 바뀌면 런처 길게 누르기 메뉴(D1)·홈 화면 위젯(D6)을 맞춘다
        @OptIn(kotlinx.coroutines.FlowPreview::class)
        kotlinx.coroutines.MainScope().launch {
            repo.spaces
                .map { list -> list.map { listOf(it.id, it.lastUsedAt, it.displayName, it.locked, it.colorTag, it.customIconPath) } to list }
                .distinctUntilChangedBy { it.first }
                .debounce(1_000)
                .collect { (_, list) ->
                    if (!repo.readFailed.value) withContext(Dispatchers.Default) {
                        Shortcuts.setRecent(app, list)
                        kr.yeoreogae.widget.RecentWidget.refresh(app, list)
                    }
                }
        }
    }
}
