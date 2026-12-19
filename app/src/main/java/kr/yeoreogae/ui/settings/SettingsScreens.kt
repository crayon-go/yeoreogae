package kr.yeoreogae.ui.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kr.yeoreogae.AppGraph
import kr.yeoreogae.BuildConfig
import kr.yeoreogae.R
import kr.yeoreogae.ads.Ads
import kr.yeoreogae.ads.findActivity
import kr.yeoreogae.data.AdFree
import kr.yeoreogae.support.ErrorLog
import kr.yeoreogae.ui.common.PrimaryButton
import kr.yeoreogae.ui.common.RoundIconButton
import kr.yeoreogae.ui.common.SecondaryButton
import kr.yeoreogae.ui.common.Section
import kr.yeoreogae.ui.common.SectionDivider
import kr.yeoreogae.ui.common.SectionItem
import kr.yeoreogae.ui.common.TopBar
import kr.yeoreogae.ui.common.VSpace
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

@Composable
private fun Page(title: String, onBack: () -> Unit, bannerUnit: String? = null, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(Yc.Bg).navigationBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            TopBar(title, onBack)
            content()
            VSpace(32.dp)
        }
        // 목록 맨 아래가 아니라 화면 아래에 고정 (스크롤하다 항목 대신 광고를 누르지 않게)
        bannerUnit?.let { kr.yeoreogae.ads.AdBanner(it) }
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit, onGuide: () -> Unit, onDoc: (Doc) -> Unit, onStorage: () -> Unit = {}, onNotify: () -> Unit = {}) {
    val ctx = LocalContext.current
    val adFree by AdFree.enabled.collectAsStateWithLifecycle()
    var showCode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    if (showCode) CodeDialog(onDismiss = { showCode = false })
    val theme by AppGraph.prefs.theme.collectAsStateWithLifecycle()
    var pickTheme by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showLog by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showRules by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showBackup by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    if (showLog) kr.yeoreogae.ui.common.ErrorLogDialog(onDismiss = { showLog = false })
    val themeLabels = listOf(
        stringResource(R.string.settings_theme_system),
        stringResource(R.string.settings_theme_light),
        stringResource(R.string.settings_theme_dark),
    )
    val appName = stringResource(R.string.app_name)

    Page(stringResource(R.string.settings_title), onBack, bannerUnit = BuildConfig.AD_BANNER_SETTINGS) {
        Section(stringResource(R.string.settings_section_display)) {
            SectionItem(stringResource(R.string.settings_theme), trailing = themeLabels[theme], icon = Icons.Outlined.Palette, onClick = { pickTheme = !pickTheme })
            AnimatedVisibility(pickTheme) {
                Column {
                    themeLabels.forEachIndexed { i, label ->
                        SectionDivider()
                        Row(
                            Modifier.fillMaxWidth().clickable { AppGraph.prefs.setTheme(i); pickTheme = false }
                                .padding(start = 68.dp, end = 18.dp, top = 14.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, style = Yt.Body, modifier = Modifier.weight(1f))
                            if (theme == i) Icon(Icons.Rounded.Check, null, tint = Yc.Brand, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            // 앱별 언어 (F7): Android 13+ 의 시스템 '앱 언어' 화면 (locales_config.xml 의 언어 목록)
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                SectionDivider()
                SectionItem(stringResource(R.string.settings_app_language), stringResource(R.string.settings_app_language_desc), icon = Icons.Outlined.Language) {
                    val i = Intent(android.provider.Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
                    runCatching { ctx.startActivity(i) }.onFailure {
                        runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))) }
                    }
                }
            }
        }
        // 알림 잘 받기 (F3): 문제가 있으면 '확인 필요'
        Section(stringResource(R.string.notify_section)) {
            var tick by remember { mutableIntStateOf(0) }
            androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
            val health = remember(tick) { NotifyHealth.read(ctx) }
            SectionItem(
                stringResource(R.string.notify_check_title), stringResource(R.string.notify_check_desc),
                icon = Icons.Outlined.NotificationsActive,
                trailing = if (health.ok) null else stringResource(R.string.notify_check_needs),
                onClick = onNotify,
            )
        }
        Section(stringResource(R.string.storage_section)) {
            SectionItem(stringResource(R.string.storage_title), stringResource(R.string.storage_desc), icon = Icons.Outlined.Storage, onClick = onStorage)
            SectionDivider()
            // 링크 규칙 (D7)
            kr.yeoreogae.link.LinkRules.all(ctx)
            val rules by kr.yeoreogae.link.LinkRules.rules.collectAsStateWithLifecycle()
            SectionItem(
                stringResource(R.string.link_rules_title), stringResource(R.string.link_rules_desc),
                icon = Icons.Outlined.Link,
                trailing = rules.size.takeIf { it > 0 }?.toString(),
                onClick = { showRules = true },
            )
            SectionDivider()
            // 공간 설정 백업 (D8)
            SectionItem(stringResource(R.string.backup_title), stringResource(R.string.backup_desc), icon = Icons.Outlined.SettingsBackupRestore, onClick = { showBackup = true })
        }
        if (showRules) LinkRulesDialog(onDismiss = { showRules = false })
        if (showBackup) BackupDialog(onDismiss = { showBackup = false })
        if (kr.yeoreogae.lock.LockAuth.supported) LockSection()
        val spaces by AppGraph.repo.spaces.collectAsStateWithLifecycle()
        if (spaces.any { it.lastUsedAt != null }) kr.yeoreogae.ads.RewardOffer(title = stringResource(R.string.settings_section_ads))
        Section(stringResource(R.string.settings_section_help)) {
            SectionItem(stringResource(R.string.settings_guide_faq), icon = Icons.Outlined.HelpOutline, onClick = onGuide)
            SectionDivider()
            SectionItem(stringResource(R.string.settings_send_error_log), stringResource(R.string.settings_send_error_log_desc), icon = Icons.Outlined.BugReport) {
                showLog = true
            }
            if (BuildConfig.SUPPORT_EMAIL.isNotEmpty()) {
                SectionDivider()
                SectionItem(stringResource(R.string.settings_email_us), icon = Icons.Outlined.Email) {
                    val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${BuildConfig.SUPPORT_EMAIL}"))
                        .putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.settings_email_subject, ctx.getString(R.string.app_name)))
                    runCatching { ctx.startActivity(i) }.onFailure { Toast.makeText(ctx, ctx.getString(R.string.settings_no_mail_app), Toast.LENGTH_SHORT).show() }
                }
            }
        }
        Section(stringResource(R.string.settings_section_about)) {
            // 친구에게 알려 주기 (F7): Play 판만 (개인판은 스토어에 없음)
            if (!BuildConfig.PERSONAL_BUILD) {
                SectionItem(stringResource(R.string.settings_share_app), icon = Icons.Outlined.Share) {
                    val url = "https://play.google.com/store/apps/details?id=${ctx.packageName}"
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, ctx.getString(R.string.settings_share_text, appName, url))
                    runCatching { ctx.startActivity(Intent.createChooser(send, null)) }
                }
                SectionDivider()
            }
            SectionItem(stringResource(R.string.settings_terms), icon = Icons.Outlined.Description) { onDoc(Doc.Terms) }
            SectionDivider()
            SectionItem(stringResource(R.string.settings_privacy), icon = Icons.Outlined.PrivacyTip) { onDoc(Doc.Privacy) }
            SectionDivider()
            SectionItem(stringResource(R.string.settings_open_source), icon = Icons.Rounded.Code) { onDoc(Doc.OpenSource) }
            // 유럽 등 맞춤 광고 동의가 필요한 지역에서만 보인다
            val privacyRequired by Ads.privacyRequired.collectAsStateWithLifecycle()
            if (privacyRequired && !adFree) {
                SectionDivider()
                SectionItem(stringResource(R.string.settings_ad_privacy), icon = Icons.Outlined.PrivacyTip) {
                    ctx.findActivity()?.let { Ads.showPrivacyOptions(it) }
                }
            }
        }
        VSpace(20.dp)
        // 관리자 코드 입력은 숨겨 둔다: 버전 줄을 7번 누르면 나타남 (C10, 일반 사용자가 '이게 뭐지' 하지 않게)
        var versionTaps by remember { mutableIntStateOf(0) }
        Text(
            stringResource(R.string.settings_version_disclaimer, appName, BuildConfig.VERSION_NAME),
            style = Yt.Caption.copy(textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
            ) { versionTaps++ }.padding(horizontal = 32.dp),
        )
        if (!AdFree.isPersonalBuild && (adFree || versionTaps >= 7)) {
            Text(
                if (adFree) stringResource(R.string.settings_ad_free_active) else stringResource(R.string.settings_enter_code),
                style = Yt.Caption.copy(textAlign = TextAlign.Center, color = Yc.Hint),
                modifier = Modifier.fillMaxWidth().clickable(enabled = !adFree) { showCode = true }.padding(12.dp),
            )
        }
    }
}

private val faqs = listOf(
    R.string.settings_faq_q1 to R.string.settings_faq_a1,
    R.string.settings_faq_q2 to R.string.settings_faq_a2,
    R.string.settings_faq_q3 to R.string.settings_faq_a3,
    R.string.settings_faq_q4 to R.string.settings_faq_a4,
    R.string.settings_faq_q5 to R.string.settings_faq_a5,
    R.string.settings_faq_q6 to R.string.settings_faq_a6,
    R.string.settings_faq_q7 to R.string.settings_faq_a7,
    R.string.settings_faq_q8 to R.string.settings_faq_a8,
    R.string.settings_faq_q9 to R.string.settings_faq_a9,
    R.string.settings_faq_q10 to R.string.settings_faq_a10,
    R.string.settings_faq_q11 to R.string.settings_faq_a11,
    R.string.settings_faq_q12 to R.string.settings_faq_a12,
    R.string.settings_faq_q13 to R.string.settings_faq_a13,
    R.string.settings_faq_q14 to R.string.settings_faq_a14,
    R.string.settings_faq_q15 to R.string.settings_faq_a15,
    R.string.settings_faq_q16 to R.string.settings_faq_a16,
)
private val adFaqs = setOf(R.string.settings_faq_q12, R.string.settings_faq_q13)

@Composable
fun GuideScreen(onBack: () -> Unit) {
    var open by remember { mutableStateOf(0) }
    val appName = stringResource(R.string.app_name)
    Page(stringResource(R.string.settings_guide_title), onBack, bannerUnit = BuildConfig.AD_BANNER_HELP) {
        Text(
            stringResource(R.string.settings_guide_hint),
            style = Yt.BodySub,
            modifier = Modifier.padding(horizontal = 26.dp, vertical = 4.dp),
        )
        Section(null, Modifier.padding(top = 10.dp)) {
            // 개인용 판에는 광고가 없어 광고 질문은 뺀다
            faqs.filter { !BuildConfig.PERSONAL_BUILD || it.first !in adFaqs }.forEachIndexed { i, (q, a) ->
                if (i > 0) SectionDivider()
                Column(Modifier.fillMaxWidth().clickable { open = if (open == i) -1 else i }.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(q), style = Yt.Body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                        Icon(if (open == i) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = Yc.Sub)
                    }
                    AnimatedVisibility(open == i) {
                        Text(stringResource(a, appName), style = Yt.BodySub, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
    }
}

/** 관리자·심사용 코드 입력: 맞으면 이 기기에서 광고를 끈다 */
@Composable
private fun CodeDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var code by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    kr.yeoreogae.ui.home.BaseDialog(stringResource(R.string.settings_enter_code), onDismiss, stringResource(R.string.settings_ok), onConfirm = {
        if (AdFree.redeem(code)) {
            Toast.makeText(ctx, ctx.getString(R.string.settings_code_redeemed), Toast.LENGTH_SHORT).show()
            onDismiss()
        } else wrong = true
    }) {
        Text(stringResource(R.string.settings_code_prompt), style = Yt.BodySub)
        VSpace(12.dp)
        Box(Modifier.fillMaxWidth().clip(Ys.Field).background(Yc.Bg).padding(horizontal = 16.dp, vertical = 15.dp)) {
            if (code.isEmpty()) Text("YRG-XXXXXX-XXXXXX", style = Yt.Body.copy(color = Yc.Hint))
            androidx.compose.foundation.text.BasicTextField(
                code, { code = it; wrong = false }, singleLine = true, textStyle = Yt.Body,
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Yc.Brand), modifier = Modifier.fillMaxWidth(),
            )
        }
        if (wrong) { VSpace(8.dp); Text(stringResource(R.string.settings_code_wrong), style = Yt.Caption.copy(color = Yc.Danger)) }
    }
}

@Composable
fun DocScreen(doc: Doc, onBack: () -> Unit) {
    Page(stringResource(doc.titleRes), onBack) {
        Box(Modifier.padding(horizontal = 20.dp).clip(Ys.Card).background(Yc.Card).padding(22.dp)) {
            Text(Docs.text(doc), style = Yt.Body.copy(fontSize = 15.sp, lineHeight = 23.sp))
        }
    }
}

/** 설정 → 잠금: 여러개 잠금, 다시 잠그기 시간 (D4) */
@Composable
private fun LockSection() {
    val ctx = LocalContext.current
    val appLock by AppGraph.prefs.appLock.collectAsStateWithLifecycle()
    val relock by AppGraph.prefs.relockMs.collectAsStateWithLifecycle()
    var pickRelock by remember { mutableStateOf(false) }
    val options = listOf(
        0L to stringResource(R.string.relock_now),
        30_000L to stringResource(R.string.relock_30s),
        5 * 60_000L to stringResource(R.string.relock_5m),
        15 * 60_000L to stringResource(R.string.relock_15m),
    )
    Section(stringResource(R.string.lock_section)) {
        SectionItem(
            stringResource(R.string.applock_title), stringResource(R.string.applock_desc), icon = Icons.Outlined.Lock,
            trailing = stringResource(if (appLock) R.string.common_on else R.string.common_off),
        ) {
            val a = ctx.findActivity() ?: return@SectionItem
            if (!kr.yeoreogae.lock.LockAuth.deviceSecure(a)) {
                // 켜져 있는데 폰 화면 잠금이 없어졌으면 끄기만은 바로 (확인할 방법이 없어 갇히지 않게)
                if (appLock) kr.yeoreogae.lock.AppLock.set(a, false)
                else Toast.makeText(ctx, ctx.getString(R.string.home_set_screen_lock_first), Toast.LENGTH_LONG).show()
                return@SectionItem
            }
            // 켜고 끌 때 모두 본인 확인 (폰을 빌린 사람이 끄지 못하게)
            kr.yeoreogae.lock.LockAuth.prompt(a, androidx.core.content.ContextCompat.getMainExecutor(a), ctx.getString(R.string.applock_title), null) { ok ->
                if (ok) kr.yeoreogae.lock.AppLock.set(a, !appLock)
            }
        }
        SectionDivider()
        SectionItem(
            stringResource(R.string.relock_title), stringResource(R.string.relock_desc), icon = Icons.Outlined.Timer,
            trailing = options.firstOrNull { it.first == relock }?.second ?: options[1].second,
            onClick = { pickRelock = !pickRelock },
        )
        AnimatedVisibility(pickRelock) {
            Column {
                options.forEach { (ms, label) ->
                    SectionDivider()
                    Row(
                        Modifier.fillMaxWidth().clickable { AppGraph.prefs.setRelockMs(ctx, ms); pickRelock = false }
                            .padding(start = 68.dp, end = 18.dp, top = 14.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, style = Yt.Body, modifier = Modifier.weight(1f))
                        if (relock == ms) Icon(Icons.Rounded.Check, null, tint = Yc.Brand, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
