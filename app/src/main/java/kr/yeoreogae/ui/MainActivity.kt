package kr.yeoreogae.ui

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.LaunchedEffect
import kr.yeoreogae.ads.Ads
import kr.yeoreogae.data.AdFree
import kotlinx.coroutines.delay
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kr.yeoreogae.AppGraph
import kr.yeoreogae.ui.add.AddAppScreen
import kr.yeoreogae.ui.home.HomeScreen
import kr.yeoreogae.ui.onboarding.WelcomeScreen
import kr.yeoreogae.ui.settings.Doc
import kr.yeoreogae.ui.settings.DocScreen
import kr.yeoreogae.ui.settings.GuideScreen
import kr.yeoreogae.ui.settings.SettingsScreen
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.YeoreogaeTheme

object Routes {
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val ADD = "add"
    const val SETTINGS = "settings"
    const val GUIDE = "guide"
    const val STORAGE = "storage"
    const val NOTIFY = "notify"
    const val DOC = "doc/{doc}"
    fun doc(d: Doc) = "doc/${d.name}"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // target 36에서는 Android 15부터 시스템이 화면 가장자리까지 그리도록 한다.
        if (Build.VERSION.SDK_INT < 35) WindowCompat.setDecorFitsSystemWindows(window, false)
        val start = if (AppGraph.prefs.agreed) Routes.HOME else Routes.WELCOME
        setContent {
            val themeMode by AppGraph.prefs.theme.collectAsStateWithLifecycle()
            val dark = when (themeMode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            YeoreogaeTheme(dark = dark) {
                val appLocked by kr.yeoreogae.lock.AppLock.locked.collectAsStateWithLifecycle()
                val adsReady by Ads.ready.collectAsStateWithLifecycle()
                val adFree by AdFree.enabled.collectAsStateWithLifecycle()
                val spaces by AppGraph.repo.spaces.collectAsStateWithLifecycle()
                if (adsReady && !appLocked && !adFree && spaces.any { it.lastUsedAt != null }) {
                    LaunchedEffect(Unit) {
                        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                            while (true) {
                                Ads.prepare(applicationContext)
                                delay(30_000)
                            }
                        }
                    }
                }
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                    AppNavHost(rememberNavController(), start)
                    // 여러개 잠금(D4): 공간 목록 위를 덮고 확인을 묻는다.
                    // 열려 있던 메뉴 시트·대화상자는 따로 된 창이라 화면 안의 덮개로는 못 가리므로, 그 위에 뜨는 전체 화면 창으로도 덮는다
                    if (appLocked) {
                        androidx.compose.foundation.layout.Box(
                            Modifier.fillMaxSize().background(Yc.Bg)
                                .clickable(interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
                        )
                        androidx.compose.ui.window.Dialog(
                            onDismissRequest = { moveTaskToBack(true) },
                            properties = androidx.compose.ui.window.DialogProperties(
                                dismissOnBackPress = true, dismissOnClickOutside = false,
                                usePlatformDefaultWidth = false, decorFitsSystemWindows = false,
                            ),
                        ) { AppLockOverlay { kr.yeoreogae.lock.AppLock.ask(this@MainActivity) } }
                    }
                }
            }
        }
        // 동의 SDK가 창을 참조하기 전에 Compose 콘텐츠를 먼저 설치한다.
        // 첫 방문에서는 환영 화면을 마친 뒤 요청한다.
        if (start == Routes.HOME) Ads.gatherConsent(this)
    }

    override fun onStart() {
        super.onStart()
        kr.yeoreogae.lock.AppLock.onStart(this)
    }

    override fun onStop() {
        super.onStop()
        kr.yeoreogae.lock.AppLock.onStop(this)
    }

    private var resumedOnce = false

    // 공간을 쓰다가 여러개로 돌아왔을 때 (처음 켤 때는 아님): 조건이 맞으면 Play 평가 창 한 번 (D2)
    override fun onResume() {
        super.onResume()
        if (resumedOnce) window.decorView.postDelayed({ if (!isFinishing) kr.yeoreogae.review.ReviewAsk.maybeAsk(this) }, 1_000)
        resumedOnce = true
    }
}

@Composable
private fun AppNavHost(nav: NavHostController, start: String) {
    NavHost(
        navController = nav,
        startDestination = start,
        // 배경은 전체 창에 칠하고 시스템 바, 카메라 영역과 키보드 여백은 하위 화면과 공유한다.
        modifier = Modifier.fillMaxSize().background(Yc.Bg).safeDrawingPadding(),
        enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
    ) {
        composable(Routes.WELCOME) {
            val activity = androidx.activity.compose.LocalActivity.current
            WelcomeScreen(onStart = {
                AppGraph.prefs.agreed = true
                AppGraph.prefs.onboarded = true
                nav.navigate(Routes.HOME) { popUpTo(0) { inclusive = true } }
                activity?.let { kr.yeoreogae.ads.Ads.gatherConsent(it) }
            })
        }
        composable(Routes.HOME) {
            HomeScreen(
                onAddApp = { nav.navigate(Routes.ADD) },
                onNotify = { nav.navigate(Routes.NOTIFY) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.ADD) {
            AddAppScreen(
                onBack = { nav.popBackStack() },
                onCreated = { nav.popBackStack(Routes.HOME, inclusive = false) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onGuide = { nav.navigate(Routes.GUIDE) },
                onStorage = { nav.navigate(Routes.STORAGE) },
                onNotify = { nav.navigate(Routes.NOTIFY) },
                onDoc = { nav.navigate(Routes.doc(it)) },
            )
        }
        composable(Routes.GUIDE) { GuideScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.NOTIFY) { kr.yeoreogae.ui.settings.NotifyCheckScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.STORAGE) { kr.yeoreogae.ui.settings.StorageScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.DOC) { entry ->
            val doc = runCatching { Doc.valueOf(entry.arguments?.getString("doc") ?: "") }.getOrNull() ?: Doc.Terms
            DocScreen(doc, onBack = { nav.popBackStack() })
        }
    }
}

/** 여러개 잠금 화면: 내용을 가리고, 처음 한 번은 저절로 묻고, 취소했으면 버튼으로 다시 */
@Composable
private fun AppLockOverlay(onUnlock: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(Unit) { onUnlock() }
    // 잠긴 동안 뒤로 가기는 아래 화면을 움직이지 않고 앱을 뒤로 보낸다 (Dialog 의 onDismissRequest)
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxSize().background(Yc.Bg)
            .clickable(interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        ) {
            androidx.compose.material3.Icon(
                androidx.compose.material.icons.Icons.Rounded.Lock, null, tint = Yc.Brand,
                modifier = Modifier.size(48.dp),
            )
            kr.yeoreogae.ui.common.VSpace(16.dp)
            androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(kr.yeoreogae.R.string.applock_overlay_title), style = kr.yeoreogae.ui.theme.Yt.Title)
            kr.yeoreogae.ui.common.VSpace(24.dp)
            kr.yeoreogae.ui.common.PillButton(androidx.compose.ui.res.stringResource(kr.yeoreogae.R.string.lock_unlock), filled = true, onClick = onUnlock)
        }
    }
}
