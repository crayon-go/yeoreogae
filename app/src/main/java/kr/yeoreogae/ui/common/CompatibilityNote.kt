package kr.yeoreogae.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kr.yeoreogae.R
import kr.yeoreogae.data.Compat
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

/** 설치된 버전과 과거의 첫 화면 시험 결과를 구분한다. */
@Composable
fun CompatibilityNote(packageName: String) {
    val result = Compat.of(packageName)
    val heading = when (result) {
        Compat.Status.OK -> R.string.add_compat_ok
        Compat.Status.BLOCKED -> R.string.add_compat_blocked
        null -> R.string.add_compat_unknown
    }
    val color = when (result) {
        Compat.Status.OK -> Yc.Brand
        Compat.Status.BLOCKED -> Yc.Danger
        null -> Yc.Sub
    }
    Column(Modifier.fillMaxWidth().background(color.copy(alpha = 0.07f), Ys.Row).padding(14.dp)) {
        Text(stringResource(heading), style = Yt.Label.copy(color = Yc.Ink))
        VSpace(4.dp)
        if (result == Compat.Status.BLOCKED) {
            Text(stringResource(R.string.add_compat_blocked_note), style = Yt.Caption.copy(color = Yc.Ink))
        }
        Text(stringResource(R.string.add_compat_scope), style = Yt.Caption)
    }
}
