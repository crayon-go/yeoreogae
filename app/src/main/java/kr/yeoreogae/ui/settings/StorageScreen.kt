package kr.yeoreogae.ui.settings

import android.app.Application
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Job
import kr.yeoreogae.engine.SpaceUsage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R
import kr.yeoreogae.ads.findActivity
import kr.yeoreogae.data.Space
import kr.yeoreogae.ui.common.EllipsisText
import kr.yeoreogae.ui.common.PillButton
import kr.yeoreogae.ui.common.SpaceIcon
import kr.yeoreogae.ui.common.TopBar
import kr.yeoreogae.ui.common.VSpace
import kr.yeoreogae.ui.common.relativeTime
import kr.yeoreogae.ui.home.BusyDialog
import kr.yeoreogae.ui.home.ConfirmDialog
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

/** 이만큼 안 연 공간은 '오래 안 씀'으로 표시 (D3) */
private const val UNUSED_DAYS = 30
private const val DAY_MS = 24 * 60 * 60 * 1000L

class StorageViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AppGraph.repo
    /** 미측정 항목은 키가 없고, 실패 항목은 값이 null이다. */
    private val _sizes = MutableStateFlow<Map<Long, SpaceUsage?>>(emptyMap())
    val sizes = _sizes.asStateFlow()
    private val _busy = MutableStateFlow<String?>(null)
    val busy = _busy.asStateFlow()
    private var scan: Job? = null

    fun measure(spaces: List<Space>, retry: Boolean = false) {
        scan?.cancel()
        val ids = spaces.mapTo(mutableSetOf()) { it.id }
        _sizes.value = _sizes.value.filter { (id, usage) -> id in ids && (!retry || usage != null) }
        scan = viewModelScope.launch {
            for (s in spaces) {
                if (s.id in _sizes.value) continue
                val usage = repo.usage(s)
                _sizes.value = _sizes.value + (s.id to usage)
            }
        }
    }

    fun clearCache(space: Space) = perform(space, R.string.home_busy_clearing_cache,
        R.string.home_toast_cache_cleared) { repo.clearCache(space) }

    fun delete(space: Space) = perform(space, R.string.home_busy_deleting,
        R.string.home_toast_deleted) { repo.delete(space) }

    private fun perform(space: Space, label: Int, success: Int, action: suspend () -> String?) = viewModelScope.launch {
        if (_busy.value != null) return@launch
        val app = getApplication<Application>()
        _busy.value = app.getString(label)
        scan?.cancel()
        try {
            val error = action()
            Toast.makeText(app, error ?: app.getString(success), Toast.LENGTH_SHORT).show()
        } finally {
            _busy.value = null
            // 일부만 지워졌을 때도 현재 크기를 다시 잰다.
            _sizes.value = _sizes.value - space.id
            measure(repo.spaces.value)
        }
    }
}

/** 설정 → 저장공간 정리: 공간별 용량(큰 순서), 오래 안 쓴 공간 표시, 캐시 지우기·삭제 (D3) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorageScreen(onBack: () -> Unit, vm: StorageViewModel = viewModel()) {
    val ctx = LocalContext.current
    val spaces by AppGraph.repo.spaces.collectAsStateWithLifecycle()
    val sizes by vm.sizes.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf<Space?>(null) }
    LaunchedEffect(spaces.map { it.id }) { vm.measure(spaces) }

    val now = System.currentTimeMillis()
    // 다 잰 뒤에 큰 것부터 (재는 동안 줄이 계속 바뀌어 누르려던 것을 놓치지 않게). 그 전에는 오래 안 쓴 것부터
    val measured = spaces.all { sizes.containsKey(it.id) }
    val sorted = remember(spaces, if (measured) sizes else null) {
        if (measured) spaces.sortedByDescending { sizes[it.id]?.total ?: -1L }
        else spaces.sortedBy { it.lastUsedAt ?: 0L }
    }
    val failed = measured && spaces.any { sizes[it.id] == null }
    val total = spaces.sumOf { sizes[it.id]?.total ?: 0L }
    // 다 잰 뒤 큰 순서로 다시 줄 세우면 목록이 '맨 위에 있던 줄'을 따라가 가장 큰 공간이 화면 위로 숨었다 (폰에서 확인) → 맨 위로
    val listState = rememberLazyListState()
    LaunchedEffect(measured) { if (measured) listState.scrollToItem(0) }

    Column(Modifier.fillMaxSize().background(Yc.Bg).navigationBarsPadding()) {
        TopBar(stringResource(R.string.storage_title), onBack)
        Text(
            if (!measured) stringResource(R.string.home_info_calculating)
            else if (failed) stringResource(R.string.storage_unavailable)
            else pluralStringResource(R.plurals.storage_total, spaces.size, spaces.size, Formatter.formatShortFileSize(ctx, total)),
            style = Yt.Title,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        if (failed) {
            PillButton(stringResource(R.string.common_retry), modifier = Modifier.padding(horizontal = 24.dp)) {
                vm.measure(spaces, retry = true)
            }
        }
        VSpace(4.dp)
        Text(stringResource(R.string.storage_hint), style = Yt.BodySub, modifier = Modifier.padding(horizontal = 24.dp))
        VSpace(8.dp)
        LazyColumn(state = listState, contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (spaces.isEmpty()) item {
                Text(stringResource(R.string.storage_empty), style = Yt.BodySub, modifier = Modifier.padding(top = 24.dp, start = 4.dp))
            }
            items(sorted, key = { it.id }) { s ->
                val usage = sizes[s.id]
                val last = s.lastUsedAt ?: s.createdAt
                val unused = now - last > UNUSED_DAYS * DAY_MS
                Column(Modifier.fillMaxWidth().clip(Ys.Card).background(Yc.Card).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SpaceIcon(s, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            EllipsisText(s.displayName, Yt.Body.copy(fontWeight = FontWeight.SemiBold))
                            EllipsisText(
                                relativeTime(s.lastUsedAt) + if (unused) " · " + stringResource(R.string.storage_unused) else "",
                                Yt.Caption.copy(color = if (unused) Yc.Danger else Yc.Sub),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                usage != null -> Formatter.formatShortFileSize(ctx, usage.total)
                                s.id in sizes -> "—"
                                else -> "…"
                            },
                            style = Yt.Body.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    VSpace(10.dp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 56.dp)) {
                        val clear = stringResource(R.string.home_clear_cache)
                        if (usage == null || usage.cache > 0L) {
                            val size = usage?.let { Formatter.formatShortFileSize(ctx, it.cache) }
                            PillButton(if (size == null) clear else "$clear · $size") { vm.clearCache(s) }
                        } else {
                            Text(stringResource(R.string.storage_no_cache), style = Yt.Caption,
                                modifier = Modifier.padding(vertical = 14.dp))
                        }
                        PillButton(stringResource(R.string.home_delete)) {
                            // 잠근 공간은 본인 확인부터
                            val a = ctx.findActivity()
                            if (a == null) confirmDelete = s else kr.yeoreogae.lock.LockGate.confirmManage(a, listOf(s)) { confirmDelete = s }
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { s ->
        ConfirmDialog(
            title = stringResource(R.string.home_delete_confirm_title),
            message = kr.yeoreogae.ui.home.deleteMessage(s),
            confirm = stringResource(R.string.home_delete),
            danger = true,
            onConfirm = {
                confirmDelete = null
                vm.delete(s)
            },
            onDismiss = { confirmDelete = null },
        )
    }
    busy?.let { BusyDialog(it) }
}
