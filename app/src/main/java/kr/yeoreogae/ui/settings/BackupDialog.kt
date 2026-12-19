package kr.yeoreogae.ui.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R
import kr.yeoreogae.data.InstalledApps
import kr.yeoreogae.data.SpaceBackup
import kr.yeoreogae.ui.common.SectionDivider
import kr.yeoreogae.ui.common.SectionItem
import kr.yeoreogae.ui.home.BaseDialog
import kr.yeoreogae.ui.home.BusyDialog
import kr.yeoreogae.ui.home.ConfirmDialog
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

/** 설정 → 공간 설정 백업: 파일로 저장 / 파일에서 되돌리기 (D8) */
@Composable
fun BackupDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Pair<SpaceBackup.Backup, SpaceBackup.Plan>?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    fun progress(done: Int, total: Int) = app.getString(R.string.backup_restoring, done, total)
    fun toast(id: Int, vararg args: Any) = Toast.makeText(app, app.getString(id, *args), Toast.LENGTH_LONG).show()

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val text = AppGraph.repo.exportBackup()
                    app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
                }.isSuccess
            }
            toast(if (ok) R.string.backup_saved else R.string.backup_save_failed)
            if (ok) onDismiss()
        }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val backup = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(uri)!!.use { ins ->
                        val bytes = ins.readNBytesCompat(SpaceBackup.MAX_FILE_BYTES + 1)
                        if (bytes.size > SpaceBackup.MAX_FILE_BYTES) null else SpaceBackup.parse(String(bytes))
                    }
                }.getOrNull()
            }
            if (backup == null) { toast(R.string.backup_invalid); return@launch }
            val plan = SpaceBackup.plan(backup, AppGraph.repo.spaces.value) { InstalledApps.label(app, it) != null }
            pending = backup to plan
        }
    }

    BaseDialog(stringResource(R.string.backup_title), onDismiss = onDismiss, dismissLabel = stringResource(R.string.home_close)) {
        Text(stringResource(R.string.backup_note), style = Yt.BodySub)
        Spacer(Modifier.padding(top = 12.dp))
        Column(Modifier.clip(Ys.Card).background(Yc.Bg)) {
            SectionItem(stringResource(R.string.backup_export), stringResource(R.string.backup_export_desc), icon = Icons.Outlined.FileDownload) {
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
                save.launch("MultiApps-spaces-$date.json")
            }
            SectionDivider()
            SectionItem(stringResource(R.string.backup_import), stringResource(R.string.backup_import_desc), icon = Icons.Outlined.FileUpload) {
                load.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
            }
        }
    }

    pending?.let { (backup, plan) ->
        val res = ctx.resources
        val lines = buildList {
            if (plan.update.isNotEmpty()) add(res.getQuantityString(R.plurals.backup_plan_update, plan.update.size, plan.update.size))
            if (plan.create.isNotEmpty()) add(res.getQuantityString(R.plurals.backup_plan_create, plan.create.size, plan.create.size))
            if (plan.skip.isNotEmpty()) add(res.getQuantityString(R.plurals.backup_plan_skip, plan.skip.size, plan.skip.size))
        }
        val nothing = plan.update.isEmpty() && plan.create.isEmpty()
        if (nothing) {
            BaseDialog(stringResource(R.string.backup_restore_title), onDismiss = { pending = null }, dismissLabel = stringResource(R.string.home_close)) {
                Text((lines + stringResource(R.string.backup_plan_nothing)).joinToString("\n"), style = Yt.BodySub)
            }
        } else ConfirmDialog(
            title = stringResource(R.string.backup_restore_title),
            message = lines.joinToString("\n"),
            confirm = stringResource(R.string.backup_restore),
            onConfirm = {
                pending = null
                val total: Int = plan.update.size + plan.create.size
                busy = progress(0, total)
                // 되돌리는 중에 화면을 돌려도 끊기지 않게 앱 범위에서 (끊기면 일부만 만들어지고 링크 규칙·잠금이 빠진다)
                AppGraph.appScope.launch {
                    val r = AppGraph.repo.restore(plan, backup.rules) { d, t -> busy = progress(d, t) }
                    busy = null
                    if (r.error != null) toast(R.string.backup_restore_partial, r.error) else toast(R.string.backup_restored)
                    onDismiss()
                }
            },
            onDismiss = { pending = null },
        )
    }
    busy?.let { BusyDialog(it) }
}

/** InputStream.readNBytes 는 API 33+ 라 직접 */
private fun java.io.InputStream.readNBytesCompat(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(64 * 1024)
    while (out.size() < max) {
        val n = read(buf, 0, minOf(buf.size, max - out.size()))
        if (n < 0) break
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}
