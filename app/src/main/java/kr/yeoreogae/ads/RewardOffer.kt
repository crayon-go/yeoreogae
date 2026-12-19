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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kr.yeoreogae.R
import kr.yeoreogae.data.AdFree
import kr.yeoreogae.ui.common.Section
import kr.yeoreogae.ui.common.SectionItem

/**
 * "광고 한 번 보고 30분 동안 공간을 광고 없이 열기" (보상형 광고, [AdFree.REWARD_MINUTES]). 쉬는 중이면 남은 시간을 보여 준다.
 * 광고를 띄울 수 없는 빌드·기기(개인용, 코드 입력, 동의 전)에서는 보이지 않는다.
 */
@Composable
fun RewardOffer(modifier: Modifier = Modifier, title: String? = null) {
    val ready by Ads.ready.collectAsStateWithLifecycle()
    val adFree by AdFree.enabled.collectAsStateWithLifecycle()
    if (!ready || adFree || AdFree.isPersonalBuild) return

    val ctx = LocalContext.current
    val until by AdFree.pausedUntil.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) {
        now = System.currentTimeMillis()
        while (AdFree.openAdsPaused(now)) {
            delay(minOf(15_000L, until - now))
            now = System.currentTimeMillis()
        }
    }
    var loading by remember { mutableStateOf(false) }
    val left = AdFree.pausedMinutesLeft(now)
    val available by Ads.rewardAvailable.collectAsStateWithLifecycle()
    if (left == 0 && !available) return
    val minutes = AdFree.REWARD_MINUTES

    Section(title, modifier) {
        if (left > 0) {
            SectionItem(
                stringResource(R.string.ad_free_active_title),
                stringResource(R.string.ad_free_active_desc),
                icon = Icons.Outlined.Timer,
                trailing = if (left >= 60) stringResource(R.string.ad_free_hours_left, left / 60, left % 60)
                else stringResource(R.string.ad_free_minutes_left, left),
                showChevron = false,
                onClick = null,
            )
        } else {
            SectionItem(
                stringResource(R.string.ad_reward_title, minutes),
                stringResource(R.string.ad_reward_desc),
                icon = Icons.Outlined.PlayCircle,
                trailing = if (loading) stringResource(R.string.common_loading) else stringResource(R.string.ad_watch),
                showChevron = !loading,
                onClick = if (loading) null else ({
                    val activity = ctx.findActivity()
                    if (activity != null) {
                        loading = true
                        Ads.watchRewarded(activity) { granted ->
                            loading = false
                            now = System.currentTimeMillis()
                            val msg = when {
                                !granted -> ctx.getString(R.string.ad_reward_failed)
                                else -> ctx.getString(R.string.ad_reward_granted, minutes)
                            }
                            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                }),
            )
        }
    }
}
