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
import com.google.android.gms.ads.appopen.AppOpenAd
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

/**
 * 공간을 열기 전에 보여 주는 광고 (Play 빌드만, 메인 프로세스에서만 쓴다).
 *
 * - 앱 안에서 공간을 열 때: 전면 광고. 앱 화면 → 공간 앱으로 넘어가는 전환 시점이다.
 * - 홈 화면 바로가기로 열 때: 앱 오프닝 광고. 앱을 켜는 순간에 전면 광고를 띄우는 것은
 *   AdMob 정책 위반이라(support.google.com/admob/answer/6201362) 그 자리에 허용되는 형식을 쓴다.
 * - 광고를 닫은 뒤 [REPEAT_SKIP_MS] 안에 다시 열면 건너뛴다(연달아 두 번 보지 않게).
 * - 광고가 준비되지 않았으면 [WAIT_MS]까지만 기다리고, 그래도 없으면 광고 없이 연다.
 *   광고 때문에 공간을 못 여는 일은 없어야 한다.
 * - 사용자가 고르면 보상형 광고를 보고 [AdFree.REWARD_MINUTES]분 동안 공간을 열 때 광고 없이 쓴다(배너는 그대로).
 */
object Ads {
    private const val TAG = "Ads"
    const val REPEAT_SKIP_MS = 60_000L
    private const val WAIT_MS = 3_000L
    /** 앱 오프닝 광고는 받은 지 4시간이 지나면 쓰지 않는다 (AdMob 안내) */
    private const val APP_OPEN_TTL_MS = 4 * 60 * 60 * 1000L

    private val main = Handler(Looper.getMainLooper())
    private var started = false
    private val _ready = MutableStateFlow(false)
    /** 광고 SDK 를 켰고 동의상 광고를 요청할 수 있는지 (배너가 이걸 보고 나타난다) */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var interstitialWaiter: (() -> Unit)? = null

    private var appOpen: AppOpenAd? = null
    private var appOpenLoadedAt = 0L
    private var appOpenLoading = false
    private var appOpenWaiter: (() -> Unit)? = null

    private var rewarded: RewardedAd? = null
    private var rewardedLoading = false
    private var rewardedWaiter: (() -> Unit)? = null
    private const val REWARDED_WAIT_MS = 8_000L

    private var showing = false
    private var lastClosedAt = 0L

    /** 광고를 띄우는 빌드·기기인지 */
    val active: Boolean get() = !AdFree.isPersonalBuild && !AdFree.enabled.value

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
                    start(activity)
                }
            },
            { err ->
                Log.w(TAG, "consent update: ${err.errorCode} ${err.message}")
                start(activity)
            },
        )
        // 예전에 받은 동의로 이미 광고를 요청할 수 있으면 기다리지 않고 시작
        start(activity)
    }

    /** 광고 SDK 시작 + 미리 받기. 동의 상태상 광고를 요청할 수 없으면 아무것도 하지 않는다. */
    private fun start(ctx: Context) {
        if (started || !active) return
        if (!consent(ctx).canRequestAds()) return
        started = true
        _ready.value = true
        val app = ctx.applicationContext
        Thread { MobileAds.initialize(app) {} }.start()
        loadInterstitial(app)
        loadRewarded(app)
    }

    /** 설정 화면의 '광고 개인정보 설정'을 보여야 하는지 (유럽 등 동의가 필요한 지역만) */
    fun privacyOptionsRequired(ctx: Context): Boolean =
        active && consent(ctx).privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { err ->
            if (err != null) Log.w(TAG, "privacy options: ${err.errorCode} ${err.message}")
        }
    }

    // ── 공간 열기 ──

    /** 앱 안에서 공간을 열기 전: 전면 광고를 보여 주고 닫히면 [open] */
    fun beforeOpen(activity: Activity, open: () -> Unit) = gate(activity, appOpenAd = false, open)

    /** 홈 화면 바로가기로 공간을 열기 전: 앱 오프닝 광고를 보여 주고 닫히면 [open] */
    fun beforeShortcutOpen(activity: Activity, open: () -> Unit) = gate(activity, appOpenAd = true, open)

    private fun gate(activity: Activity, appOpenAd: Boolean, open: () -> Unit) {
        val once = Once(open)
        if (!active || showing || AdFree.openAdsPaused()) { once(); return }
        if (lastClosedAt != 0L && SystemClock.elapsedRealtime() - lastClosedAt < REPEAT_SKIP_MS) { once(); return }
        start(activity)
        if (!started) { once(); return }

        val present = { if (appOpenAd) presentAppOpen(activity, once) else presentInterstitial(activity, once) }
        val ready = if (appOpenAd) freshAppOpen() != null else interstitial != null
        if (ready) { present(); return }

        // 아직 없으면 잠깐만 기다린다
        val timeout = Runnable {
            if (appOpenAd) appOpenWaiter = null else interstitialWaiter = null
            Log.i(TAG, "ad not ready in ${WAIT_MS}ms, opening without ad")
            once()
        }
        val waiter = {
            main.removeCallbacks(timeout)
            if (activity.isFinishing || activity.isDestroyed) once() else present()
        }
        if (appOpenAd) { appOpenWaiter = waiter; loadAppOpen(activity.applicationContext) }
        else { interstitialWaiter = waiter; loadInterstitial(activity.applicationContext) }
        main.postDelayed(timeout, WAIT_MS)
    }

    private fun presentInterstitial(activity: Activity, done: Once) {
        val ad = interstitial ?: run { done(); return }
        interstitial = null
        ad.fullScreenContentCallback = closer(done) { loadInterstitial(activity.applicationContext) }
        showing = true
        ad.show(activity)
    }

    private fun presentAppOpen(activity: Activity, done: Once) {
        val ad = freshAppOpen() ?: run { done(); return }
        appOpen = null
        ad.fullScreenContentCallback = closer(done) { loadAppOpen(activity.applicationContext) }
        showing = true
        ad.show(activity)
    }

    private fun closer(done: Once, reload: () -> Unit) = object : FullScreenContentCallback() {
        override fun onAdDismissedFullScreenContent() {
            showing = false
            lastClosedAt = SystemClock.elapsedRealtime()
            done()
            reload()
        }

        override fun onAdFailedToShowFullScreenContent(error: AdError) {
            Log.w(TAG, "show failed: ${error.code} ${error.message}")
            showing = false
            done()
            reload()
        }
    }

    // ── 미리 받기 ──

    private fun loadInterstitial(ctx: Context) {
        if (!started || interstitial != null || interstitialLoading) return
        interstitialLoading = true
        InterstitialAd.load(ctx, BuildConfig.AD_INTERSTITIAL, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                interstitialLoading = false
                interstitial = ad
                interstitialWaiter?.also { interstitialWaiter = null }?.invoke()
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                interstitialLoading = false
                Log.w(TAG, "interstitial load failed: ${error.code} ${error.message}")
                interstitialWaiter?.also { interstitialWaiter = null }?.invoke()
            }
        })
    }

    private fun freshAppOpen(): AppOpenAd? =
        appOpen?.takeIf { SystemClock.elapsedRealtime() - appOpenLoadedAt < APP_OPEN_TTL_MS }

    private fun loadAppOpen(ctx: Context) {
        if (!started || freshAppOpen() != null || appOpenLoading) return
        appOpenLoading = true
        AppOpenAd.load(ctx, BuildConfig.AD_APP_OPEN, AdRequest.Builder().build(), object : AppOpenAd.AppOpenAdLoadCallback() {
            override fun onAdLoaded(ad: AppOpenAd) {
                appOpenLoading = false
                appOpen = ad
                appOpenLoadedAt = SystemClock.elapsedRealtime()
                appOpenWaiter?.also { appOpenWaiter = null }?.invoke()
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                appOpenLoading = false
                Log.w(TAG, "app open load failed: ${error.code} ${error.message}")
                appOpenWaiter?.also { appOpenWaiter = null }?.invoke()
            }
        })
    }

    // ── 보상형: 광고 보고 30분 동안 공간 열 때 광고 없이 ──

    /**
     * 사용자가 버튼을 눌렀을 때만 부른다(보상형은 사용자가 골라야 한다).
     * @param done 보상을 받았으면 true. 광고를 못 받았거나 끝까지 보지 않았으면 false
     */
    fun watchRewarded(activity: Activity, done: (granted: Boolean) -> Unit) {
        val finish = OnceResult(done)
        if (!active || showing) { finish(false); return }
        start(activity)
        if (!started) { finish(false); return }
        val present = {
            val ad = rewarded
            if (ad == null || activity.isFinishing || activity.isDestroyed) finish(false)
            else {
                rewarded = null
                var earned = false
                ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() {
                        showing = false
                        lastClosedAt = SystemClock.elapsedRealtime()
                        finish(earned)
                        loadRewarded(activity.applicationContext)
                    }
                    override fun onAdFailedToShowFullScreenContent(error: AdError) {
                        Log.w(TAG, "rewarded show failed: ${error.code} ${error.message}")
                        showing = false
                        finish(false)
                        loadRewarded(activity.applicationContext)
                    }
                }
                showing = true
                ad.show(activity) { earned = true; AdFree.grantOpenAdPause() }
            }
        }
        if (rewarded != null) { present(); return }
        val timeout = Runnable { rewardedWaiter = null; finish(false) }
        rewardedWaiter = { main.removeCallbacks(timeout); present() }
        loadRewarded(activity.applicationContext)
        main.postDelayed(timeout, REWARDED_WAIT_MS)
    }

    private fun loadRewarded(ctx: Context) {
        if (!started || rewarded != null || rewardedLoading) return
        rewardedLoading = true
        RewardedAd.load(ctx, BuildConfig.AD_REWARDED, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewardedLoading = false
                rewarded = ad
                rewardedWaiter?.also { rewardedWaiter = null }?.invoke()
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                rewardedLoading = false
                Log.w(TAG, "rewarded load failed: ${error.code} ${error.message}")
                rewardedWaiter?.also { rewardedWaiter = null }?.invoke()
            }
        })
    }

    private class OnceResult(private val block: (Boolean) -> Unit) : (Boolean) -> Unit {
        private var done = false
        override fun invoke(v: Boolean) { if (!done) { done = true; block(v) } }
    }

    /** 공간 열기를 딱 한 번만 실행 */
    private class Once(private val block: () -> Unit) : () -> Unit {
        private var done = false
        override fun invoke() { if (!done) { done = true; block() } }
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
