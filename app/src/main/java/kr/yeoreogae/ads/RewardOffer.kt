package kr.yeoreogae.ads

import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kr.yeoreogae.data.AdFree
import kr.yeoreogae.ui.common.Section
import kr.yeoreogae.ui.common.SectionItem

/**
 * "광고 한 번 보고 30분 동안 공간을 광고 없이 열기" (보상형 광고). 쉬는 중이면 남은 시간을 보여 준다.
 * 광고를 띄울 수 없는 빌드·기기(개인용, 코드 입력, 동의 전)에서는 보이지 않는다.
 */
@Composable
fun RewardOffer(title: String? = null, modifier: Modifier = Modifier) {
    val ready by Ads.ready.collectAsStateWithLifecycle()
    val adFree by AdFree.enabled.collectAsStateWithLifecycle()
    if (!ready || adFree || AdFree.isPersonalBuild) return

    val ctx = LocalContext.current
    val until by AdFree.pausedUntil.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) {
        while (true) { now = System.currentTimeMillis(); delay(15_000) }
    }
    var loading by remember { mutableStateOf(false) }
    val left = AdFree.pausedMinutesLeft(now)
    val minutes = AdFree.REWARD_MINUTES

    Section(title, modifier) {
        if (left > 0) {
            SectionItem(
                "광고 없이 여는 중",
                "공간을 열 때 광고가 나오지 않아요",
                icon = Icons.Outlined.Timer,
                trailing = "${left}분 남음",
                showChevron = false,
                onClick = null,
            )
        } else {
            SectionItem(
                "광고 보고 ${minutes}분 동안 광고 없이",
                "그동안 공간을 열 때 광고가 안 나와요",
                icon = Icons.Outlined.PlayCircle,
                trailing = if (loading) "불러오는 중…" else "보기",
                showChevron = !loading,
                onClick = if (loading) null else ({
                    val activity = ctx.findActivity()
                    if (activity != null) {
                        loading = true
                        Ads.watchRewarded(activity) { granted ->
                            loading = false
                            now = System.currentTimeMillis()
                            val msg = if (granted) "${minutes}분 동안 공간을 광고 없이 열 수 있어요"
                            else "광고를 끝까지 보지 않았거나 불러오지 못했어요. 잠시 후 다시 해 주세요."
                            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                }),
            )
        }
    }
}
