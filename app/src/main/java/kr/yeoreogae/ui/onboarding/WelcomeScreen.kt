package kr.yeoreogae.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAddAlt
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kr.yeoreogae.R
import kr.yeoreogae.data.AdFree
import kr.yeoreogae.ui.common.PrimaryButton
import kr.yeoreogae.ui.common.VSpace
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

/** 처음 실행 화면: 핵심 소개 + 알아 둘 점 + 동의 (한 화면) */
@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    var showNotes by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Yc.Bg).statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 28.dp)) {
            VSpace(36.dp)
            Image(painterResource(R.drawable.ic_logo_foreground), null, Modifier.size(120.dp).padding(end = 8.dp))
            Text("앱 하나를\n여러 개처럼 쓰세요", style = Yt.Display.copy(lineHeight = Yt.Display.fontSize * 1.25))
            VSpace(12.dp)
            Text("업무용·개인용 계정을 오갈 때마다 로그아웃할 필요가 없어요.", style = Yt.BodySub)
            VSpace(32.dp)
            Feature(Icons.Rounded.PersonAddAlt, "공간마다 따로 로그인", "같은 앱을 여러 개 만들고, 공간마다 다른 계정으로 써요.")
            Feature(Icons.Rounded.Lock, "데이터는 서로 섞이지 않아요", "원본 앱과 다른 공간의 로그인·데이터는 그대로예요.")
            Feature(
                Icons.Rounded.PhoneAndroid, "이 기기 안에만 저장",
                if (AdFree.isPersonalBuild) "회원가입·광고·통계 없이, 정보를 밖으로 보내지 않아요."
                else "회원가입·통계 없이, 공간의 데이터는 밖으로 보내지 않아요.",
            )
            VSpace(8.dp)
            Column(Modifier.fillMaxWidth().clip(Ys.Card).background(Yc.Card)) {
                Row(
                    Modifier.fillMaxWidth().clickable { showNotes = !showNotes }.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("시작하기 전에 알아 둘 점", style = Yt.Body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                    Icon(if (showNotes) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = Yc.Sub)
                }
                AnimatedVisibility(showNotes) {
                    Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp)) {
                        listOfNotNull(
                            "폰에 이미 설치된 앱만 공간에 넣을 수 있어요. 앱을 새로 내려받지 않아요.",
                            "공간에서 쓰는 앱의 이용약관은 그대로 적용돼요.",
                            "일부 앱이나 기능(다른 앱을 거치는 로그인, 알림 등)은 공간에서 동작하지 않을 수 있어요.",
                            "공간 안의 앱이 카메라·위치 등을 쓰려 하면 '여러개' 이름으로 허용 창이 떠요. 믿을 수 있는 앱만 넣어 주세요.",
                            if (!AdFree.isPersonalBuild) "공간은 무료로 만들 수 있고, 공간을 열 때 광고가 한 번 나와요." else null,
                        ).forEach {
                            Row(Modifier.padding(vertical = 4.dp)) {
                                Text("·", style = Yt.BodySub, modifier = Modifier.width(14.dp))
                                Text(it, style = Yt.BodySub.copy(fontSize = Yt.Caption.fontSize * 1.08))
                            }
                        }
                    }
                }
            }
            VSpace(24.dp)
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            PrimaryButton("동의하고 시작하기", onClick = onStart)
            VSpace(8.dp)
            Text(
                "시작하면 이용약관과 개인정보처리방침에 동의하게 돼요. (설정 > 정보에서 볼 수 있어요)",
                style = Yt.Caption,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            )
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, body: String) {
    Row(Modifier.padding(bottom = 20.dp)) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Yc.BrandSoft),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Yc.Brand, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = Yt.CardTitle)
            Text(body, style = Yt.BodySub)
        }
    }
}
