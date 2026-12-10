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
import androidx.compose.ui.res.stringResource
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
            Image(painterResource(R.drawable.ic_logo), null, Modifier.padding(vertical = 12.dp).size(64.dp))
            VSpace(12.dp)
            Text(stringResource(R.string.welcome_headline), style = Yt.Display.copy(lineHeight = Yt.Display.fontSize * 1.25))
            VSpace(12.dp)
            Text(stringResource(R.string.welcome_subtitle), style = Yt.BodySub)
            VSpace(32.dp)
            Feature(Icons.Rounded.PersonAddAlt, stringResource(R.string.welcome_feature_login_title), stringResource(R.string.welcome_feature_login_body))
            Feature(Icons.Rounded.Lock, stringResource(R.string.welcome_feature_data_title), stringResource(R.string.welcome_feature_data_body))
            Feature(
                Icons.Rounded.PhoneAndroid, stringResource(R.string.welcome_feature_local_title),
                if (AdFree.isPersonalBuild) stringResource(R.string.welcome_feature_local_body_personal)
                else stringResource(R.string.welcome_feature_local_body),
            )
            VSpace(8.dp)
            Column(Modifier.fillMaxWidth().clip(Ys.Card).background(Yc.Card)) {
                Row(
                    Modifier.fillMaxWidth().clickable { showNotes = !showNotes }.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.welcome_notes_title), style = Yt.Body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                    Icon(if (showNotes) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = Yc.Sub)
                }
                AnimatedVisibility(showNotes) {
                    Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp)) {
                        listOfNotNull(
                            stringResource(R.string.welcome_note_installed_only),
                            stringResource(R.string.welcome_note_terms),
                            stringResource(R.string.welcome_note_limits),
                            stringResource(R.string.welcome_note_permissions, stringResource(R.string.app_name)),
                            if (!AdFree.isPersonalBuild) stringResource(R.string.welcome_note_ads) else null,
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
            PrimaryButton(stringResource(R.string.welcome_agree_start), onClick = onStart)
            VSpace(8.dp)
            Text(
                stringResource(R.string.welcome_consent),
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
