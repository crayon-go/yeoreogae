package kr.yeoreogae.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import kr.yeoreogae.ui.theme.DarkPalette
import kr.yeoreogae.ui.theme.LightPalette
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.YeoreogaeTheme

object Routes {
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val ADD = "add"
    const val SETTINGS = "settings"
    const val GUIDE = "guide"
    const val STORAGE = "storage"
    const val DOC = "doc/{doc}"
    fun doc(d: Doc) = "doc/${d.name}"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val start = if (AppGraph.prefs.agreed) Routes.HOME else Routes.WELCOME
        // Play 빌드: 광고 동의(필요한 지역만) 확인 후 광고를 미리 받아 둔다.
        // 처음 환영 화면에서는 하지 않는다 (광고 준비가 첫 화면을 멈추게 하고, 동의 창이 앱 소개보다 먼저 뜨지 않게)
        if (AppGraph.prefs.agreed) kr.yeoreogae.ads.Ads.gatherConsent(this)
        setContent {
            val themeMode by AppGraph.prefs.theme.collectAsStateWithLifecycle()
            val dark = when (themeMode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
            val bg = (if (dark) DarkPalette else LightPalette).bg.toArgb()
            SideEffect {
                window.statusBarColor = bg
                window.navigationBarColor = bg
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            YeoreogaeTheme(dark = dark) {
                AppNavHost(rememberNavController(), start)
            }
        }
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
        // 상태 표시줄 자리는 모든 화면에서 비워 둔다 (화면 안 TopBar 가 스크롤되며 내용이 시계·배터리 아래로 비치지 않게)
        modifier = Modifier.fillMaxSize().background(Yc.Bg).statusBarsPadding(),
        enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
    ) {
        composable(Routes.WELCOME) {
            val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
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
                onDoc = { nav.navigate(Routes.doc(it)) },
            )
        }
        composable(Routes.GUIDE) { GuideScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.STORAGE) { kr.yeoreogae.ui.settings.StorageScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.DOC) { entry ->
            val doc = runCatching { Doc.valueOf(entry.arguments?.getString("doc") ?: "") }.getOrNull() ?: Doc.Terms
            DocScreen(doc, onBack = { nav.popBackStack() })
        }
    }
}
