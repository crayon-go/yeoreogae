package kr.yeoreogae.ui.common

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.io.File
import kotlinx.coroutines.launch
import kr.yeoreogae.R
import kr.yeoreogae.support.ErrorLog
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

/** 오류 기록을 모으는 동안 진행 표시 → 공유하기 / 휴대폰에 저장 */
@Composable
fun ErrorLogDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var file by remember { mutableStateOf<File?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        file = ErrorLog.buildFile(ctx)
        failed = file == null
    }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().clip(Ys.Card).background(Yc.Card).padding(24.dp)) {
            Text(stringResource(R.string.errlog_title), style = Yt.Title)
            VSpace(12.dp)
            val f = file
            when {
                failed -> Text(stringResource(R.string.errlog_build_failed), style = Yt.BodySub)
                f == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Yc.Brand, strokeWidth = 3.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(stringResource(R.string.errlog_collecting), style = Yt.Body)
                }
                else -> {
                    Text(
                        stringResource(R.string.errlog_ready, Formatter.formatShortFileSize(ctx, f.length())),
                        style = Yt.BodySub,
                    )
                    VSpace(6.dp)
                    Text(stringResource(R.string.errlog_redacted), style = Yt.BodySub)
                    VSpace(18.dp)
                    PrimaryButton(stringResource(R.string.errlog_share), icon = Icons.Outlined.Share) {
                        runCatching { ctx.startActivity(ErrorLog.shareIntent(ctx, f)) }
                            .onFailure { Toast.makeText(ctx, ctx.getString(R.string.errlog_share_failed), Toast.LENGTH_LONG).show() }
                        onDismiss()
                    }
                    VSpace(10.dp)
                    SecondaryButton(stringResource(R.string.errlog_save)) {
                        scope.launch {
                            val where = ErrorLog.saveToDownloads(ctx, f)
                            Toast.makeText(ctx, where?.let { ctx.getString(R.string.errlog_saved, it) } ?: ctx.getString(R.string.errlog_save_failed), Toast.LENGTH_LONG).show()
                            onDismiss()
                        }
                    }
                }
            }
            VSpace(12.dp)
            Text(
                stringResource(R.string.common_close),
                style = Yt.Body.copy(color = Yc.Sub),
                modifier = Modifier.align(Alignment.CenterHorizontally).minimumInteractiveComponentSize().clip(Ys.Pill)
                    .clickable(onClick = onDismiss).padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}
