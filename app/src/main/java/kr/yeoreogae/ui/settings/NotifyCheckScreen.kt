package kr.yeoreogae.ui.settings

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R
import kr.yeoreogae.ui.common.PillButton
import kr.yeoreogae.ui.common.TopBar
import kr.yeoreogae.ui.common.VSpace
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

/**
 * 알림 잘 받기 점검 (F3): 공간 앱의 알림은 여러개(호스트)가 대신 받아 보여 주므로, 여러개의 알림 허용·배터리 최적화·
 * 백그라운드 제한이 알림이 늦거나 안 오는 가장 흔한 원인이다. 삼성의 '잠자는 앱'은 앱이 알아낼 수 없어 안내만 한다.
 * 배터리 최적화 해제 요청 권한(REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)은 Play 정책상 쓰지 않고 앱 정보 화면을 연다.
 */
object NotifyHealth {
    data class State(val notifications: Boolean, val battery: Boolean, val background: Boolean) {
        val ok get() = notifications && battery && background
    }

    fun read(ctx: Context): State {
        val pm = ctx.getSystemService(PowerManager::class.java)
        val am = ctx.getSystemService(ActivityManager::class.java)
        return State(
            notifications = androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled(),
            battery = runCatching { pm.isIgnoringBatteryOptimizations(ctx.packageName) }.getOrDefault(true),
            background = runCatching { !am.isBackgroundRestricted }.getOrDefault(true),
        )
    }

    val isSamsung get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

    fun openAppInfo(ctx: Context) = start(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null)))

    fun openNotificationSettings(ctx: Context) {
        if (!start(ctx, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))) openAppInfo(ctx)
    }

    /** 삼성 '배터리' 화면 (기기 관리). 없으면 앱 정보 */
    fun openSamsungBattery(ctx: Context) {
        val samsung = Intent().setComponent(ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"))
        if (!start(ctx, samsung)) openAppInfo(ctx)
    }

    private fun start(ctx: Context, i: Intent): Boolean =
        runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
}

@Composable
fun NotifyCheckScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    // 설정 화면에서 돌아오면 다시 읽는다
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    val state = remember(tick) { NotifyHealth.read(ctx) }
    val spaces by AppGraph.repo.spaces.collectAsStateWithLifecycle()
    val muted = spaces.filter { !it.notificationsEnabled }
    val appName = stringResource(R.string.app_name)

    Column(Modifier.fillMaxSize().background(Yc.Bg).navigationBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            TopBar(stringResource(R.string.notify_check_title), onBack)
            Text(stringResource(R.string.notify_check_intro, appName), style = Yt.BodySub, modifier = Modifier.padding(horizontal = 26.dp, vertical = 4.dp))
            VSpace(10.dp)
            CheckCard(
                ok = state.notifications, title = stringResource(R.string.notify_item_permission),
                body = stringResource(if (state.notifications) R.string.notify_item_permission_ok else R.string.notify_item_permission_bad),
            ) { NotifyHealth.openNotificationSettings(ctx) }
            CheckCard(
                ok = state.battery, title = stringResource(R.string.notify_item_battery),
                body = stringResource(if (state.battery) R.string.notify_item_battery_ok else R.string.notify_item_battery_bad),
            ) { NotifyHealth.openAppInfo(ctx) }
            CheckCard(
                ok = state.background, title = stringResource(R.string.notify_item_background),
                body = stringResource(if (state.background) R.string.notify_item_background_ok else R.string.notify_item_background_bad),
            ) { NotifyHealth.openAppInfo(ctx) }
            if (NotifyHealth.isSamsung) {
                CheckCard(ok = null, title = stringResource(R.string.notify_item_samsung), body = stringResource(R.string.notify_item_samsung_desc)) {
                    NotifyHealth.openSamsungBattery(ctx)
                }
            }
            if (spaces.isNotEmpty()) {
                CheckCard(
                    ok = muted.isEmpty(), title = stringResource(R.string.notify_item_spaces),
                    body = if (muted.isEmpty()) stringResource(R.string.notify_item_spaces_ok)
                    else stringResource(R.string.notify_item_spaces_off, muted.joinToString(", ") { it.displayName }),
                    action = null,
                )
            }
            Text(stringResource(R.string.notify_check_tip), style = Yt.Caption, modifier = Modifier.padding(horizontal = 26.dp, vertical = 10.dp))
            VSpace(32.dp)
        }
    }
}

private val OkGreen = Color(0xFF1FA463)
private val WarnOrange = Color(0xFFE8912D)

/** ok: true 좋음 / false 고칠 것 / null 직접 확인할 것 */
@Composable
private fun CheckCard(ok: Boolean?, title: String, body: String, action: (() -> Unit)?) {
    Row(
        Modifier.padding(horizontal = 20.dp, vertical = 5.dp).fillMaxWidth().clip(Ys.Card).background(Yc.Card).padding(18.dp),
        verticalAlignment = Alignment.Top,
    ) {
        val (tint, icon) = when (ok) {
            true -> OkGreen to Icons.Rounded.Check
            false -> WarnOrange to Icons.Rounded.PriorityHigh
            null -> Yc.Brand to Icons.Rounded.TouchApp
        }
        Box(Modifier.size(32.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Yt.Body.copy(fontWeight = FontWeight.SemiBold))
            VSpace(2.dp)
            Text(body, style = Yt.Caption.copy(color = if (ok == false) Yc.Ink else Yc.Sub))
            if (ok != true && action != null) {
                VSpace(10.dp)
                PillButton(stringResource(R.string.notify_open_settings), filled = ok == false, onClick = action)
            }
        }
    }
}
