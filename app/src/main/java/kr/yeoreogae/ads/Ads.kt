package kr.yeoreogae.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kr.yeoreogae.BuildConfig
import kr.yeoreogae.data.AdFree

/** 메인 프로세스 전용. 광고를 받는 동안 사용자 작업을 보류하지 않는다. */
object Ads {
    private const val TAG = "Ads"
    private const val START_DELAY_MS = 1_500L
    private val main = Handler(Looper.getMainLooper())
    private var started = false
    private var initialized = false
    private var privacyFormOpen = false
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()
    private val _rewardAvailable = MutableStateFlow(false)
    val rewardAvailable = _rewardAvailable.asStateFlow()
    private val _privacyRequired = MutableStateFlow(false)
    val privacyRequired = _privacyRequired.asStateFlow()
    private var showing = false
    val busy get() = showing
    private val active get() = !AdFree.isPersonalBuild && !AdFree.enabled.value

    private val interstitial = AdSlot<InterstitialAd>(SystemClock::elapsedRealtime)
    private val rewarded = AdSlot<RewardedAd>(SystemClock::elapsedRealtime)

    private fun consent(ctx: Context): ConsentInformation = UserMessagingPlatform.getConsentInformation(ctx)

    /**
     * 메인 화면에서 한 번 부른다. 필요한 지역(유럽 등)이면 맞춤 광고 동의를 묻고, 광고 SDK를 켠 뒤 광고를 미리 받아 둔다.
     */
    fun gatherConsent(activity: Activity) {
        if (!active) return
        val info = consent(activity)
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { err ->
                    if (err != null) Log.w(TAG, "consent form: ${err.errorCode} ${err.message}")
                    updateConsent(activity)
                }
            },
            { err ->
                Log.w(TAG, "consent update: ${err.errorCode} ${err.message}")
                updateConsent(activity)
            },
        )
    }

    private fun updateConsent(ctx: Context) {
        val app = ctx.applicationContext
        val info = consent(app)
        _privacyRequired.value = info.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (!active || !info.canRequestAds()) {
            clearCache()
            return
        }
        if (privacyFormOpen) return
        if (started) {
            _ready.value = initialized
            return
        }
        started = true
        Thread {
            MobileAds.initialize(app) {
                main.postDelayed({
                    initialized = true
                    _ready.value = !privacyFormOpen && active && consent(app).canRequestAds()
                }, START_DELAY_MS)
            }
        }.start()
    }

    private fun clearCache() {
        interstitial.reset()
        rewarded.reset()
        _rewardAvailable.value = false
        _ready.value = false
    }

    fun showPrivacyOptions(activity: Activity) {
        if (privacyFormOpen) return
        privacyFormOpen = true
        clearCache()
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { err ->
            privacyFormOpen = false
            if (err != null) Log.w(TAG, "privacy options: ${err.errorCode}")
            updateConsent(activity)
        }
    }

    private fun canRequest(ctx: Context, now: Long) = active && _ready.value &&
        consent(ctx).canRequestAds() && !AdFree.openAdsPaused(now)

    private fun eligible(ctx: Context, now: Long) = canRequest(ctx, now) && AdPacing.window(now).eligible(now)

    /** MainActivity가 보이는 동안에만 호출. 앱을 다시 열면 만료된 광고도 새로 준비한다. */
    fun prepare(ctx: Context) {
        val app = ctx.applicationContext
        if (showing || !eligible(app, System.currentTimeMillis())) {
            _rewardAvailable.value = false
            return
        }
        interstitial.begin()?.let { request ->
            try {
                InterstitialAd.load(app, BuildConfig.AD_INTERSTITIAL, AdRequest.Builder().build(),
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            interstitial.loaded(request, ad)
                        }
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            if (interstitial.failed(request)) Log.w(TAG, "interstitial load failed: ${error.code}")
                        }
                    })
            } catch (e: RuntimeException) {
                if (interstitial.failed(request)) Log.w(TAG, "interstitial load exception", e)
            }
        }
        _rewardAvailable.value = rewarded.ready()
        rewarded.begin()?.let { request ->
            try {
                RewardedAd.load(app, BuildConfig.AD_REWARDED, AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            if (rewarded.loaded(request, ad)) {
                                _rewardAvailable.value = !showing && eligible(app, System.currentTimeMillis())
                            }
                        }
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            if (rewarded.failed(request)) Log.w(TAG, "rewarded load failed: ${error.code}")
                        }
                    })
            } catch (e: RuntimeException) {
                if (rewarded.failed(request)) Log.w(TAG, "rewarded load exception", e)
            }
        }
    }

    private fun canShow(activity: Activity) =
        !activity.isFinishing && !activity.isDestroyed && activity.hasWindowFocus()

    /** 광고 후보가 없을 때는 실행 경로에서 추가 알림 조회를 하지 않는다. */
    fun hasInterstitial(): Boolean = active && !AdFree.openAdsPaused() && interstitial.ready()

    /** 홈에서 직접 열 때만 호출. 캐시가 비었으면 지연이나 뒤늦은 표시 없이 즉시 연다. */
    fun beforeOpen(activity: Activity, lastUsedAt: Long?, hasUnread: Boolean, open: () -> Unit): Boolean {
        if (showing) return false
        val now = System.currentTimeMillis()
        val ad = if (canShow(activity) && canRequest(activity, now) &&
            AdPacing.window(now).allowInterstitial(now, lastUsedAt, hasUnread)) interstitial.take() else null
        if (ad == null) open()
        else {
            val session = AdSession(onShown = { AdPacing.onAdShown() }) {
                showing = false
                open()
            }
            show(session) { callback ->
                ad.fullScreenContentCallback = callback
                ad.show(activity)
            }
        }
        return true
    }

    /** 보상은 SDK가 획득을 알릴 때만 지급한다. 닫기나 표시 실패는 보상이 아니다. */
    fun watchRewarded(activity: Activity, done: (Boolean) -> Unit) {
        val ad = if (!showing && canShow(activity) && eligible(activity, System.currentTimeMillis()))
            rewarded.take() else null
        if (ad == null) { done(false); return }
        _rewardAvailable.value = false
        var earned = false
        val session = AdSession {
            showing = false
            done(earned)
        }
        show(session) { callback ->
            ad.fullScreenContentCallback = callback
            ad.show(activity) {
                if (!earned) {
                    earned = true
                    AdFree.grantOpenAdPause()
                }
            }
        }
    }

    private fun show(session: AdSession, present: (FullScreenContentCallback) -> Unit) {
        showing = true
        val callback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() = session.shown()
            override fun onAdDismissedFullScreenContent() = session.finish()
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "show failed: ${error.code}")
                session.finish()
            }
        }
        try {
            present(callback)
        } catch (e: RuntimeException) {
            Log.w(TAG, "show failed", e)
            session.finish()
        }
    }
}

/** Compose 의 LocalContext 등에서 Activity 꺼내기 */
fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
