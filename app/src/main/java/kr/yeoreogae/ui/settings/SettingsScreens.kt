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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
fun SettingsScreen(onBack: () -> Unit, onGuide: () -> Unit, onDoc: (Doc) -> Unit) {
    val ctx = LocalContext.current
    val adFree by AdFree.enabled.collectAsStateWithLifecycle()
    var showCode by remember { mutableStateOf(false) }
    if (showCode) CodeDialog(onDismiss = { showCode = false })
    val theme by AppGraph.prefs.theme.collectAsStateWithLifecycle()
    var pickTheme by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    if (showLog) kr.yeoreogae.ui.common.ErrorLogDialog(onDismiss = { showLog = false })
    val themeLabels = listOf("기기 설정 따르기", "밝게", "어둡게")

    Page("설정", onBack, bannerUnit = BuildConfig.AD_BANNER_SETTINGS) {
        Section("화면") {
            SectionItem("테마", trailing = themeLabels[theme], icon = Icons.Outlined.Palette, onClick = { pickTheme = !pickTheme })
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
        }
        kr.yeoreogae.ads.RewardOffer(title = "광고")
        Section("도움말") {
            SectionItem("사용 가이드 · 자주 묻는 질문", icon = Icons.Outlined.HelpOutline, onClick = onGuide)
            SectionDivider()
            SectionItem("오류 기록 보내기", "앱이 멈추거나 꺼질 때 원인을 찾는 데 써요", icon = Icons.Outlined.BugReport) {
                showLog = true
            }
            if (BuildConfig.SUPPORT_EMAIL.isNotEmpty()) {
                SectionDivider()
                SectionItem("이메일 문의", icon = Icons.Outlined.Email) {
                    val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${BuildConfig.SUPPORT_EMAIL}"))
                        .putExtra(Intent.EXTRA_SUBJECT, "[여러개] 문의")
                    runCatching { ctx.startActivity(i) }.onFailure { Toast.makeText(ctx, "메일 앱이 없어요", Toast.LENGTH_SHORT).show() }
                }
            }
        }
        Section("정보") {
            SectionItem("이용약관", icon = Icons.Outlined.Description) { onDoc(Doc.Terms) }
            SectionDivider()
            SectionItem("개인정보처리방침", icon = Icons.Outlined.PrivacyTip) { onDoc(Doc.Privacy) }
            SectionDivider()
            SectionItem("오픈소스 라이선스", icon = Icons.Rounded.Code) { onDoc(Doc.OpenSource) }
            // 유럽 등 맞춤 광고 동의가 필요한 지역에서만 보인다
            if (Ads.privacyOptionsRequired(ctx)) {
                SectionDivider()
                SectionItem("광고 개인정보 설정", icon = Icons.Outlined.PrivacyTip) {
                    ctx.findActivity()?.let { Ads.showPrivacyOptions(it) }
                }
            }
        }
        VSpace(20.dp)
        Text(
            "여러개 ${BuildConfig.VERSION_NAME}\n공간에서 쓰는 앱과 그 상표는 각 운영자의 것이며, 여러개는 해당 운영자와 제휴 관계가 없어요.",
            style = Yt.Caption.copy(textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
        )
        // 관리자·심사용 코드 (Play 빌드만). 눈에 띄지 않게 작게 둔다.
        if (!AdFree.isPersonalBuild) {
            Text(
                if (adFree) "광고 없이 쓰는 중" else "코드 입력",
                style = Yt.Caption.copy(textAlign = TextAlign.Center, color = Yc.Hint),
                modifier = Modifier.fillMaxWidth().clickable(enabled = !adFree) { showCode = true }.padding(12.dp),
            )
        }
    }
}

private val faqs = listOf(
    "공간이 뭐예요?" to "폰에 설치된 앱을 '여러개' 안에서 하나 더 실행하는 칸이에요. 공간마다 로그인과 데이터가 따로 보관돼서, 같은 앱을 서로 다른 계정으로 쓸 수 있어요.",
    "공간은 어떻게 만들어요?" to "홈의 '새 공간'을 누르고 앱을 고른 다음 개수를 정하면 돼요. 이미 공간이 있는 앱은 그 앱 카드의 '추가'로 바로 하나 더 만들 수 있어요.",
    "공간을 구분하기 어려워요" to "공간 옆 ⋯ 를 눌러 '이름·색 바꾸기'에서 '업무', '개인'처럼 이름과 색을 정해 보세요. 아이콘도 사진으로 바꿀 수 있어요.",
    "다른 사람이 못 열게 잠글 수 있어요?" to "공간 옆 ⋯ → '잠금 켜기'를 누르면, 그 공간을 열 때마다 지문이나 휴대폰 화면 잠금으로 확인해요. 공간을 쓰다가 화면을 끄거나 30초 넘게 다른 곳에 있다 돌아오면 다시 잠겨요. 휴대폰에 화면 잠금이 설정돼 있어야 하고 Android 10 이상에서 쓸 수 있어요.",
    "홈 화면에서 바로 열고 싶어요" to "공간 옆 ⋯ → '홈 화면에'를 누르면 바로가기가 생겨요. 아이콘 왼쪽 아래의 숫자로 공간을 구분할 수 있어요.",
    "로그인이 안 돼요" to "카카오·구글 로그인처럼 다른 앱을 거치는 로그인은 공간에서 실패할 수 있어요. 전화번호나 이메일로 로그인해 보세요.",
    "공간에서 안 되는 앱도 있어요?" to "은행·증권·간편결제 앱이나 배달·중고거래 앱 중에는 보안을 위해 복제 환경에서 실행을 스스로 막는 앱이 있어요. '보안 위협이 감지됐어요' 같은 안내가 뜨고 꺼진다면 그 앱은 공간에서 쓸 수 없어요. 유튜브처럼 구글 계정이 꼭 필요한 구글 앱도 공간에서는 열리지 않을 수 있어요.",
    "알림이 안 와요" to "공간 옆 ⋯ 에서 알림이 켜져 있는지 확인해 주세요. 일부 앱은 공간에서 푸시 알림이 오지 않을 수 있어요.",
    "앱이 멈추거나 꺼져요" to "공간 옆 ⋯ → '강제 종료' 후 다시 열거나 '캐시 지우기'를 해 보세요. 계속되면 설정 → '오류 기록 보내기'로 알려 주세요.",
    "원본 앱을 업데이트하면요?" to "공간도 새 버전으로 실행돼요. 공간의 로그인과 데이터는 그대로예요.",
    "원본 앱을 지우면요?" to "원본 앱이 없으면 공간을 열 수 없어요. 다시 설치하면 공간도 다시 열 수 있지만, 공간 데이터를 지키려면 원본 앱은 지우지 않는 게 안전해요.",
    "광고는 언제 나와요?" to "공간을 열 때마다 전면 광고가 한 번 나오고, 광고를 닫으면 공간이 열려요. 광고가 준비되지 않았거나 인터넷이 없으면 광고 없이 열려요. 몇몇 화면 아래에는 작은 배너 광고가 있어요.",
    "광고 없이 쓸 수는 없어요?" to "홈이나 설정의 '광고 보고 10분 동안 광고 없이'를 눌러 광고를 한 번 끝까지 보면, 10분 동안 공간을 열 때 광고가 나오지 않아요. 화면 아래 배너는 그대로 보여요.",
    "데이터는 어디에 저장돼요?" to "모두 이 기기의 '여러개' 전용 보호 저장소에 있어요. 공간을 삭제하거나 여러개를 지우면 함께 지워지고, 백업되지 않아요.",
)

@Composable
fun GuideScreen(onBack: () -> Unit) {
    var open by remember { mutableStateOf(0) }
    Page("사용 가이드", onBack, bannerUnit = BuildConfig.AD_BANNER_HELP) {
        Text(
            "궁금한 질문을 눌러 보세요.",
            style = Yt.BodySub,
            modifier = Modifier.padding(horizontal = 26.dp, vertical = 4.dp),
        )
        Section(null, Modifier.padding(top = 10.dp)) {
            faqs.forEachIndexed { i, (q, a) ->
                if (i > 0) SectionDivider()
                Column(Modifier.fillMaxWidth().clickable { open = if (open == i) -1 else i }.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(q, style = Yt.Body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                        Icon(if (open == i) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = Yc.Sub)
                    }
                    AnimatedVisibility(open == i) {
                        Text(a, style = Yt.BodySub, modifier = Modifier.padding(top = 8.dp))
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
    kr.yeoreogae.ui.home.BaseDialog("코드 입력", onDismiss, "확인", onConfirm = {
        if (AdFree.redeem(code)) {
            Toast.makeText(ctx, "이제 이 기기에서는 광고가 나오지 않아요", Toast.LENGTH_SHORT).show()
            onDismiss()
        } else wrong = true
    }) {
        Text("관리자·심사용 코드를 입력하세요.", style = Yt.BodySub)
        VSpace(12.dp)
        Box(Modifier.fillMaxWidth().clip(Ys.Field).background(Yc.Bg).padding(horizontal = 16.dp, vertical = 15.dp)) {
            if (code.isEmpty()) Text("YRG-XXXXXX-XXXXXX", style = Yt.Body.copy(color = Yc.Hint))
            androidx.compose.foundation.text.BasicTextField(
                code, { code = it; wrong = false }, singleLine = true, textStyle = Yt.Body,
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Yc.Brand), modifier = Modifier.fillMaxWidth(),
            )
        }
        if (wrong) { VSpace(8.dp); Text("코드가 맞지 않아요", style = Yt.Caption.copy(color = Yc.Danger)) }
    }
}

@Composable
fun DocScreen(doc: Doc, onBack: () -> Unit) {
    Page(doc.title, onBack, bannerUnit = BuildConfig.AD_BANNER_HELP) {
        Box(Modifier.padding(horizontal = 20.dp).clip(Ys.Card).background(Yc.Card).padding(22.dp)) {
            Text(Docs.text(doc), style = Yt.Body.copy(fontSize = 15.sp, lineHeight = 23.sp))
        }
    }
}
