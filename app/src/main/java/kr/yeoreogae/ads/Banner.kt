package kr.yeoreogae.ads

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.key
import kr.yeoreogae.lock.AppLock
import kr.yeoreogae.AppGraph
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import kr.yeoreogae.data.AdFree
import kr.yeoreogae.ui.theme.Yc

/**
 * 화면 맨 아래에 붙는 배너 (적응형 앵커 배너). Play 빌드에서 광고를 띄울 수 있을 때만 보인다.
 * 광고를 못 받으면 자리를 접는다. 버튼과 붙어 있으면 실수로 누르기 쉬워서(AdMob 정책) 위쪽에 여백을 둔다.
 * 시스템 내비게이션 바 여백은 부르는 쪽 화면이 준다.
 *
 * @param unitId 자리마다 다른 광고 단위 (보고서에서 자리별 수익을 보려고)
 */
@Composable
fun AdBanner(unitId: String, modifier: Modifier = Modifier) {
    val ready by Ads.ready.collectAsStateWithLifecycle()
    val adFree by AdFree.enabled.collectAsStateWithLifecycle()
    val locked by AppLock.locked.collectAsStateWithLifecycle()
    if (!ready || adFree || locked || AdFree.isPersonalBuild) return

    // 첫 공간을 생성한 직후에는 알림 권한 안내가 떠 있다. 첫 실행 성공까지 배너를 요청하지 않는다.
    val spaces by AppGraph.repo.spaces.collectAsStateWithLifecycle()
    if (spaces.none { it.lastUsedAt != null }) return

    val ctx = LocalContext.current
    var failed by remember(unitId) { mutableStateOf(false) }
    if (failed) return

    BoxWithConstraints(modifier.fillMaxWidth().background(Yc.Bg).padding(top = 8.dp)) {
        val width = maxWidth.value.toInt()
        if (width < 320) return@BoxWithConstraints
        val size = remember(width) { AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, width) }
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        val view = remember(unitId, width, lifecycle) {
            AdView(ctx).apply {
                setAdSize(size)
                adUnitId = unitId
                adListener = object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w("Ads", "banner load failed: ${error.code} ${error.message}")
                        failed = true
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }
        DisposableEffect(view, lifecycle) {
            val obs = LifecycleEventObserver { _, e ->
                when (e) {
                    Lifecycle.Event.ON_RESUME -> view.resume()
                    Lifecycle.Event.ON_PAUSE -> view.pause()
                    else -> Unit
                }
            }
            lifecycle.addObserver(obs)
            onDispose { lifecycle.removeObserver(obs); view.destroy() }
        }
        // 광고가 오기 전에도 높이를 잡아 두어 화면이 밀리지 않게
        Box(Modifier.fillMaxWidth().height(size.height.dp), contentAlignment = Alignment.Center) {
            key(view) { AndroidView(factory = { view }) }
        }
    }
}
