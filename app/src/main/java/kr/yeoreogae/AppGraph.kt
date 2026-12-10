package kr.yeoreogae

import android.app.Application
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

    fun init(app: Application) {
        this.app = app
        prefs = Prefs(app)
        repo = SpaceRepository(app, SpaceStore(app))
        kr.yeoreogae.data.AdFree.init(app)
        kr.yeoreogae.ads.AdPacing.init(app)
        repo.syncLocks()
    }
}
