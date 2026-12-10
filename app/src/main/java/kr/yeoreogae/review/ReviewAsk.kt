package kr.yeoreogae.review

import android.app.Activity
import android.util.Log
import com.google.android.play.core.review.ReviewManagerFactory
import kr.yeoreogae.AppGraph
import kr.yeoreogae.data.AdFree
import kr.yeoreogae.data.SpaceCrashes

/**
 * Play 앱 평가 창 (D2). 공간을 [AFTER_OPENS]번 문제없이 연 뒤, 공간에서 여러개로 돌아왔을 때 한 번만.
 * - 지난 하루 안에 공간 앱이 비정상 종료됐으면 묻지 않는다 (불편을 겪은 직후에는 안 묻는다)
 * - Play 가 실제로 창을 띄울지는 Play 가 정한다(횟수 제한). 우리는 한 번 요청하고 끝
 * - 개인용 빌드는 Play 에 없으므로 묻지 않는다
 */
object ReviewAsk {
    private const val TAG = "ReviewAsk"
    private const val AFTER_OPENS = 5
    private const val CRASH_QUIET_MS = 24 * 60 * 60 * 1000L
    private var asking = false

    fun due(activity: Activity): Boolean {
        if (AdFree.isPersonalBuild) return false
        val p = AppGraph.prefs
        if (p.reviewAsked || p.goodOpens < AFTER_OPENS) return false
        if (kr.yeoreogae.ads.Ads.busy || kr.yeoreogae.lock.AppLock.locked.value) return false
        return SpaceCrashes.since(activity, System.currentTimeMillis() - CRASH_QUIET_MS).isEmpty()
    }

    fun maybeAsk(activity: Activity) {
        if (asking || !due(activity)) return
        asking = true
        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { task ->
            asking = false
            // Play 에 연결하지 못했으면(Play 스토어 없음 등) 다음에 다시 시도
            if (!task.isSuccessful) { Log.w(TAG, "review flow: ${task.exception}"); return@addOnCompleteListener }
            if (activity.isFinishing || activity.isDestroyed) return@addOnCompleteListener
            AppGraph.prefs.reviewAsked = true
            manager.launchReviewFlow(activity, task.result)
        }
    }
}
