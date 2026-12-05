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
import kr.yeoreogae.ui.settings.PaywallScreen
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
    const val PAYWALL = "paywall"
    const val GUIDE = "guide"
    const val DOC = "doc/{doc}"
    fun doc(d: Doc) = "doc/${d.name}"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val start = if (AppGraph.prefs.agreed) Routes.HOME else Routes.WELCOME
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
}

@Composable
private fun AppNavHost(nav: NavHostController, start: String) {
    NavHost(
        navController = nav,
        startDestination = start,
        modifier = Modifier.fillMaxSize().background(Yc.Bg),
        enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() },
    ) {
        composable(Routes.WELCOME) {
            WelcomeScreen(onStart = {
                AppGraph.prefs.agreed = true
                AppGraph.prefs.onboarded = true
                nav.navigate(Routes.HOME) { popUpTo(0) { inclusive = true } }
            })
        }
        composable(Routes.HOME) {
            HomeScreen(
                onAddApp = { nav.navigate(Routes.ADD) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onNeedLicense = { nav.navigate(Routes.PAYWALL) },
            )
        }
        composable(Routes.ADD) {
            AddAppScreen(
                onBack = { nav.popBackStack() },
                onCreated = { nav.popBackStack(Routes.HOME, inclusive = false) },
                onNeedLicense = { nav.navigate(Routes.PAYWALL) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onPaywall = { nav.navigate(Routes.PAYWALL) },
                onGuide = { nav.navigate(Routes.GUIDE) },
                onDoc = { nav.navigate(Routes.doc(it)) },
            )
        }
        composable(Routes.PAYWALL) { PaywallScreen(onClose = { nav.popBackStack() }) }
        composable(Routes.GUIDE) { GuideScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.DOC) { entry ->
            val doc = runCatching { Doc.valueOf(entry.arguments?.getString("doc") ?: "") }.getOrNull() ?: Doc.Terms
            DocScreen(doc, onBack = { nav.popBackStack() })
        }
    }
}
