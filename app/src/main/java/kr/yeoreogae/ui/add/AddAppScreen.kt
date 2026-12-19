package kr.yeoreogae.ui.add

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kr.yeoreogae.data.Compat
import kr.yeoreogae.ui.common.CompatibilityNote
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R
import kr.yeoreogae.data.InstalledApp
import kr.yeoreogae.data.InstalledApps
import kr.yeoreogae.ui.common.EllipsisText
import kr.yeoreogae.ui.common.PackageIcon
import kr.yeoreogae.ui.common.PrimaryButton
import kr.yeoreogae.ui.common.RoundIconButton
import kr.yeoreogae.ui.common.TopBar
import kr.yeoreogae.ui.common.VSpace
import kr.yeoreogae.ui.home.BusyDialog
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

const val MAX_AT_ONCE = 20

class AddAppViewModel(app: Application) : AndroidViewModel(app) {
    private val _apps = MutableStateFlow<List<InstalledApp>?>(null)
    val apps = _apps.asStateFlow()
    private val _progress = MutableStateFlow<String?>(null)
    val progress = _progress.asStateFlow()

    init {
        viewModelScope.launch { _apps.value = InstalledApps.load(getApplication()) }
    }

    fun create(app: InstalledApp, count: Int, name: String?, onDone: (kr.yeoreogae.data.SpaceRepository.CreateResult) -> Unit) = viewModelScope.launch {
        if (_progress.value != null || _finished.value) return@launch
        _progress.value = getApplication<Application>().getString(R.string.add_progress, 0, count)
        val r = AppGraph.repo.create(app.packageName, count, firstName = name) { done ->
            _progress.value = getApplication<Application>().getString(R.string.add_progress, done, count)
        }
        _progress.value = null
        onDone(r)
        if (r.created.isNotEmpty()) _finished.value = true
    }

    /** 만들기가 끝나 홈으로 돌아갈 때 (화면이 도중에 회전·재생성돼도 지금 화면이 받아서 이동하게) */
    private val _finished = MutableStateFlow(false)
    val finished = _finished.asStateFlow()
    fun consumeFinished() { _finished.value = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAppScreen(onBack: () -> Unit, onCreated: () -> Unit, vm: AddAppViewModel = viewModel()) {
    val apps by vm.apps.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val finished by vm.finished.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(finished) { if (finished) { vm.consumeFinished(); onCreated() } }
    val spaces by AppGraph.repo.spaces.collectAsStateWithLifecycle()
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var picked by remember { mutableStateOf<InstalledApp?>(null) }
    val ctx = LocalContext.current
    val countByPkg = remember(spaces) { spaces.groupingBy { it.packageName }.eachCount() }

    Column(Modifier.fillMaxSize().background(Yc.Bg).navigationBarsPadding()) {
        val compact = kr.yeoreogae.ui.common.isCompactHeight()
        val keyboard = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
        if (!compact) {
            TopBar(stringResource(R.string.add_title), onBack)
            if (!keyboard) {
                Text(
                    stringResource(R.string.add_intro),
                    style = Yt.BodySub,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                VSpace(14.dp)
            }
        }
        Row(Modifier.padding(top = if (compact) 4.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
            if (compact) RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back), onBack)
            Box(Modifier.weight(1f)) { SearchField(query, { query = it }) }
        }
        VSpace(6.dp)

        val list = apps
        if (list == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Yc.Brand) }
        } else {
            val q = query.trim()
            // 시트에서 이름이나 개수를 바꿀 때마다 설치 앱 전체를 다시 정렬하지 않는다.
            val (using, others) = remember(list, q, countByPkg) {
                val filtered = if (q.isEmpty()) list else list.filter {
                    it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
                }
                val (used, unused) = filtered.partition { it.packageName in countByPkg }
                used to unused.sortedBy {
                    when (Compat.of(it.packageName)) {
                        Compat.Status.OK -> 0
                        null -> 1
                        Compat.Status.BLOCKED -> 2
                    }
                }
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), modifier = Modifier.weight(1f)) {
                if (using.isNotEmpty()) {
                    item { Header(stringResource(R.string.add_header_using)) }
                    item { Card { using.forEachIndexed { i, a -> AppRow(a, countByPkg[a.packageName] ?: 0, i > 0) { picked = a } } } }
                }
                if (others.isNotEmpty()) {
                    item { Header(pluralStringResource(R.plurals.add_header_installed, others.size, others.size)) }
                    items(others, key = { it.packageName }) { a ->
                        Box(Modifier.padding(horizontal = 20.dp, vertical = 3.dp).clip(Ys.Row).background(Yc.Card)) {
                            AppRow(a, 0, false) {
                                picked = a
                            }
                        }
                    }
                }
                if (using.isEmpty() && others.isEmpty()) item {
                    Text(
                        stringResource(R.string.add_no_results, q),
                        style = Yt.BodySub.copy(textAlign = TextAlign.Center),
                        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                    )
                }
            }
        }
        // 화면 아래 고정 배너 (만들기 버튼은 위에 뜨는 시트 안에 있어 겹치지 않는다)
        if (!keyboard) kr.yeoreogae.ads.AdBanner(kr.yeoreogae.BuildConfig.AD_BANNER_ADD)
    }

    picked?.let { app ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var count by remember(app.packageName) { mutableIntStateOf(1) }
        var name by remember(app.packageName) { mutableStateOf<String?>(null) }
        val existing = countByPkg[app.packageName] ?: 0
        val maxCount = MAX_AT_ONCE
        ModalBottomSheet(onDismissRequest = { picked = null }, sheetState = sheetState, containerColor = Yc.Bg, shape = Ys.Sheet) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(bottom = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PackageIcon(app.packageName, 52.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(stringResource(R.string.add_sheet_title, app.label), style = Yt.Title)
                        Text(if (existing > 0) pluralStringResource(R.plurals.add_existing_count, existing, existing) else stringResource(R.string.add_first_space), style = Yt.Caption)
                    }
                }
                VSpace(14.dp)
                CompatibilityNote(app.packageName)
                VSpace(14.dp)
                Row(
                    Modifier.fillMaxWidth().clip(Ys.Card).background(Yc.Card).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.add_count_label), style = Yt.Body.copy(fontWeight = FontWeight.SemiBold))
                        Text(pluralStringResource(R.plurals.add_count_max, MAX_AT_ONCE, MAX_AT_ONCE), style = Yt.Caption)
                    }
                    StepButton(Icons.Rounded.Remove, stringResource(R.string.add_count_less), count > 1) { count-- }
                    Text("$count", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Yc.Ink, textAlign = TextAlign.Center, modifier = Modifier.width(52.dp))
                    StepButton(Icons.Rounded.Add, stringResource(R.string.add_count_more), count < maxCount) { count++ }
                }
                if (count == 1) {
                    VSpace(12.dp)
                    Column(Modifier.fillMaxWidth().clip(Ys.Card).background(Yc.Card).padding(18.dp)) {
                        Text(stringResource(R.string.add_name_label), style = Yt.Body.copy(fontWeight = FontWeight.SemiBold))
                        VSpace(10.dp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                stringResource(R.string.add_preset_work),
                                stringResource(R.string.add_preset_personal),
                                stringResource(R.string.add_preset_alt),
                            ).forEach { preset ->
                                val on = name == preset
                                Box(
                                    Modifier.minimumInteractiveComponentSize().clip(Ys.Pill).background(if (on) Yc.Brand else Yc.BrandSoft)
                                        .clickable { name = if (on) null else preset }.padding(horizontal = 14.dp, vertical = 8.dp),
                                ) { Text(preset, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (on) Yc.OnBrand else Yc.Brand) }
                            }
                        }
                    }
                }
                VSpace(24.dp)
                PrimaryButton(if (count == 1) stringResource(R.string.add_create) else pluralStringResource(R.plurals.add_create_count, count, count)) {
                    picked = null
                    val appCtx = ctx.applicationContext
                    vm.create(app, count, name) { r ->
                        val ctx = appCtx
                        val made = r.created.size
                        when {
                            made == 0 -> Toast.makeText(ctx, ctx.getString(R.string.add_create_failed, r.error ?: ""), Toast.LENGTH_LONG).show()
                            // 여러 개 중 일부만 만들어졌으면 몇 개인지 알려 준다 (C11)
                            r.error != null -> Toast.makeText(ctx, ctx.getString(R.string.add_created_partial, count, made, r.error), Toast.LENGTH_LONG).show()
                            // 다 만들었으면 홈의 '지금 열기' 카드(첫 공간이면 바로 열림)가 알려 준다
                            count > 1 -> Toast.makeText(ctx, ctx.resources.getQuantityString(R.plurals.add_created, count, app.label), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    progress?.let { BusyDialog(it) }
}

@Composable
private fun Header(text: String) =
    Text(text, style = Yt.Label, modifier = Modifier.padding(start = 26.dp, top = 18.dp, bottom = 8.dp))

@Composable
private fun Card(content: @Composable () -> Unit) =
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(Ys.Card).background(Yc.Card)) { content() }

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    Row(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().heightIn(min = 52.dp).clip(Ys.Field).background(Yc.Card).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = Yc.Hint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(stringResource(R.string.add_search_hint), style = Yt.Body.copy(color = Yc.Hint))
            BasicTextField(value, onChange, singleLine = true, textStyle = Yt.Body, cursorBrush = SolidColor(Yc.Brand), modifier = Modifier.fillMaxWidth())
        }
        if (value.isNotEmpty()) RoundIconButton(Icons.Rounded.Close, stringResource(R.string.add_clear), { onChange("") }, size = 32.dp, tint = Yc.Sub)
    }
}

@Composable
private fun AppRow(app: InstalledApp, existing: Int, divider: Boolean, onClick: () -> Unit) {
    if (divider) Box(Modifier.fillMaxWidth().padding(start = 74.dp).height(1.dp).background(Yc.Line))
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PackageIcon(app.packageName, 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            EllipsisText(app.label, Yt.Body.copy(fontWeight = FontWeight.SemiBold))
            // 기존 공간이 있어도 과거 실행 실패 기록은 계속 표시한다.
            if (existing > 0) EllipsisText(pluralStringResource(R.plurals.home_space_count, existing, existing), Yt.Caption)
            val compat = Compat.of(app.packageName)
            when {
                compat == Compat.Status.OK ->
                    EllipsisText(stringResource(R.string.add_compat_ok), Yt.Caption.copy(color = Yc.Brand))
                compat == Compat.Status.BLOCKED ->
                    EllipsisText(stringResource(R.string.add_compat_blocked), Yt.Caption.copy(color = Yc.Danger))
                existing == 0 -> EllipsisText(stringResource(R.string.add_compat_unknown), Yt.Caption)
            }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Yc.Hint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape).background(Yc.BrandSoft).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = if (enabled) Yc.Brand else Yc.Hint, modifier = Modifier.size(20.dp)) }
}
