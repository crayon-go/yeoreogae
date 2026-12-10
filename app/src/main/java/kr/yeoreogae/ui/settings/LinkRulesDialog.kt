package kr.yeoreogae.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R
import kr.yeoreogae.link.LinkRules
import kr.yeoreogae.ui.common.EllipsisText
import kr.yeoreogae.ui.common.RoundIconButton
import kr.yeoreogae.ui.common.SectionDivider
import kr.yeoreogae.ui.common.SpaceIcon
import kr.yeoreogae.ui.home.BaseDialog
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

/** 설정 → 링크 규칙: "이 주소는 항상 이 공간" 목록과 지우기 (D7) */
@Composable
fun LinkRulesDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    LinkRules.all(ctx)
    val rules by LinkRules.rules.collectAsStateWithLifecycle()
    val spaces by AppGraph.repo.spaces.collectAsStateWithLifecycle()
    val byId = spaces.associateBy { it.id }
    // 지운 공간을 가리키는 규칙은 보이지 않는다 (공간을 지울 때 같이 지우지만 예전 것 대비)
    val list = rules.entries.mapNotNull { (host, id) -> byId[id]?.let { host to it } }.sortedBy { it.first }

    BaseDialog(stringResource(R.string.link_rules_title), onDismiss = onDismiss, dismissLabel = stringResource(R.string.home_close)) {
        if (list.isEmpty()) {
            Text(stringResource(R.string.link_rules_empty), style = Yt.BodySub)
        } else {
            Text(stringResource(R.string.link_rules_hint), style = Yt.BodySub)
            Spacer(Modifier.padding(top = 12.dp))
            Column(Modifier.heightIn(max = 360.dp).clip(Ys.Card).background(Yc.Bg).verticalScroll(rememberScrollState())) {
                list.forEachIndexed { i, (host, space) ->
                    if (i > 0) SectionDivider()
                    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        SpaceIcon(space, 32.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            EllipsisText(host, Yt.Body.copy(fontWeight = FontWeight.SemiBold))
                            EllipsisText(space.displayName, Yt.Caption)
                        }
                        RoundIconButton(
                            Icons.Rounded.Close, stringResource(R.string.link_rules_remove, host),
                            { LinkRules.remove(ctx, host) }, size = 36.dp, tint = Yc.Sub,
                        )
                    }
                }
            }
        }
    }
}
