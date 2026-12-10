package kr.yeoreogae.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R
import kr.yeoreogae.data.Compat
import kr.yeoreogae.data.InstalledApp
import kr.yeoreogae.data.InstalledApps
import kr.yeoreogae.data.Space
import kr.yeoreogae.ui.common.EllipsisText
import kr.yeoreogae.ui.common.PackageIcon
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

/**
 * 공간에 넣을 앱 고르기 (D9). 같은 공간의 앱끼리는 계정·로그인을 함께 쓴다.
 * 이미 이 공간에 있는 앱과 공간에서 안 되는 앱은 뺀다.
 */
@Composable
fun AddToSpaceDialog(space: Space, onPick: (InstalledApp) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val apps by produceState<List<InstalledApp>?>(null) { value = InstalledApps.load(ctx) }
    val inSpace = remember(space.userId) { AppGraph.repo.spaces.value.filter { it.userId == space.userId }.map { it.packageName }.toSet() }
    var query by remember { mutableStateOf("") }

    BaseDialog(stringResource(R.string.together_title), onDismiss = onDismiss) {
        Text(stringResource(R.string.together_intro, space.displayName), style = Yt.BodySub)
        Spacer(Modifier.padding(top = 10.dp))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(Ys.Field).background(Yc.Bg).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = Yc.Hint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text(stringResource(R.string.add_search_hint), style = Yt.Body.copy(color = Yc.Hint))
                BasicTextField(query, { query = it }, singleLine = true, textStyle = Yt.Body, cursorBrush = SolidColor(Yc.Brand), modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.padding(top = 8.dp))
        val list = apps
        if (list == null) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Yc.Brand) }
        } else {
            val q = query.trim()
            val shown = list
                .filter { it.packageName !in inSpace && Compat.of(it.packageName) != Compat.Status.BLOCKED }
                .filter { q.isEmpty() || it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
                .sortedBy { if (Compat.of(it.packageName) == Compat.Status.OK) 0 else 1 }
            if (shown.isEmpty()) Text(stringResource(R.string.add_no_results, q), style = Yt.BodySub, modifier = Modifier.padding(vertical = 16.dp))
            LazyColumn(Modifier.heightIn(max = 340.dp)) {
                items(shown, key = { it.packageName }) { a ->
                    Row(
                        Modifier.fillMaxWidth().clip(Ys.Row).clickable { onPick(a) }.padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PackageIcon(a.packageName, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            EllipsisText(a.label, Yt.Body.copy(fontWeight = FontWeight.SemiBold))
                            if (Compat.of(a.packageName) == Compat.Status.OK) EllipsisText(stringResource(R.string.add_compat_ok), Yt.Caption.copy(color = Yc.Brand))
                        }
                    }
                }
            }
        }
    }
}
