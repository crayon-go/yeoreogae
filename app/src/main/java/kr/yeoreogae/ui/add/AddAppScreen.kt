package kr.yeoreogae.ui.add

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import kr.yeoreogae.data.InstalledApp
import kr.yeoreogae.data.InstalledApps
import kr.yeoreogae.data.License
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

    fun create(app: InstalledApp, count: Int, name: String?, onDone: (error: String?) -> Unit) = viewModelScope.launch {
        _progress.value = "공간을 만드는 중이에요 (0/$count)"
        val err = AppGraph.repo.create(app.packageName, count, firstName = name) { done ->
            _progress.value = "공간을 만드는 중이에요 ($done/$count)"
        }
        _progress.value = null
        onDone(err)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAppScreen(onBack: () -> Unit, onCreated: () -> Unit, onNeedLicense: () -> Unit, vm: AddAppViewModel = viewModel()) {
    val apps by vm.apps.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val spaces by AppGraph.repo.spaces.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<InstalledApp?>(null) }
    val ctx = LocalContext.current
    val countByPkg = remember(spaces) { spaces.groupingBy { it.packageName }.eachCount() }

    Column(Modifier.fillMaxSize().background(Yc.Bg)) {
        TopBar("새 공간 만들기", onBack)
        Text(
            "따로 쓰고 싶은 앱을 고르세요. 새 공간은 빈 상태로 시작해서 처음부터 로그인해요.",
            style = Yt.BodySub,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        VSpace(14.dp)
        SearchField(query, { query = it })
        VSpace(6.dp)

        val list = apps
        if (list == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Yc.Brand) }
        } else {
            val q = query.trim()
            val filtered = if (q.isEmpty()) list else list.filter {
                it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
            }
            val using = filtered.filter { (countByPkg[it.packageName] ?: 0) > 0 }
            val others = filtered.filter { (countByPkg[it.packageName] ?: 0) == 0 }
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), modifier = Modifier.navigationBarsPadding()) {
                if (using.isNotEmpty()) {
                    item { Header("이미 공간이 있는 앱") }
                    item { Card { using.forEachIndexed { i, a -> AppRow(a, countByPkg[a.packageName] ?: 0, i > 0) { picked = a } } } }
                }
                if (others.isNotEmpty()) {
                    item { Header("설치된 앱 ${others.size}개") }
                    items(others, key = { it.packageName }) { a ->
                        Box(Modifier.padding(horizontal = 20.dp, vertical = 3.dp).clip(Ys.Row).background(Yc.Card)) {
                            AppRow(a, 0, false) {
                                if (!License.canCreate(spaces.size, 1)) onNeedLicense() else picked = a
                            }
                        }
                    }
                }
                if (filtered.isEmpty()) item {
                    Text(
                        "'$q'에 맞는 앱이 없어요",
                        style = Yt.BodySub.copy(textAlign = TextAlign.Center),
                        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                    )
                }
            }
        }
    }

    picked?.let { app ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var count by remember(app.packageName) { mutableIntStateOf(1) }
        var name by remember(app.packageName) { mutableStateOf<String?>(null) }
        val existing = countByPkg[app.packageName] ?: 0
        val maxCount = if (License.hasLifetime.value) MAX_AT_ONCE
        else (License.FREE_SPACES - spaces.size).coerceIn(1, MAX_AT_ONCE)
        ModalBottomSheet(onDismissRequest = { picked = null }, sheetState = sheetState, containerColor = Yc.Bg, shape = Ys.Sheet) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PackageIcon(app.packageName, 52.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("${app.label} 공간 만들기", style = Yt.Title)
                        Text(if (existing > 0) "지금 ${existing}개 있어요" else "처음 만드는 공간이에요", style = Yt.Caption)
                    }
                }
                VSpace(24.dp)
                Row(
                    Modifier.fillMaxWidth().clip(Ys.Card).background(Yc.Card).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("만들 개수", style = Yt.Body.copy(fontWeight = FontWeight.SemiBold))
                        Text("한 번에 ${MAX_AT_ONCE}개까지", style = Yt.Caption)
                    }
                    StepButton(Icons.Rounded.Remove, count > 1) { count-- }
                    Text("$count", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Yc.Ink, textAlign = TextAlign.Center, modifier = Modifier.width(52.dp))
                    StepButton(Icons.Rounded.Add, count < maxCount) { count++ }
                }
                if (count == 1) {
                    VSpace(12.dp)
                    Column(Modifier.fillMaxWidth().clip(Ys.Card).background(Yc.Card).padding(18.dp)) {
                        Text("이름 붙이기 (선택)", style = Yt.Body.copy(fontWeight = FontWeight.SemiBold))
                        VSpace(10.dp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("업무", "개인", "부계정").forEach { preset ->
                                val on = name == preset
                                Box(
                                    Modifier.clip(Ys.Pill).background(if (on) Yc.Brand else Yc.BrandSoft)
                                        .clickable { name = if (on) null else preset }.padding(horizontal = 14.dp, vertical = 8.dp),
                                ) { Text(preset, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (on) Yc.OnBrand else Yc.Brand) }
                            }
                        }
                    }
                }
                VSpace(24.dp)
                PrimaryButton(if (count == 1) "만들기" else "${count}개 만들기") {
                    if (!License.canCreate(spaces.size, count)) { picked = null; onNeedLicense(); return@PrimaryButton }
                    picked = null
                    vm.create(app, count, name) { err ->
                        if (err != null) Toast.makeText(ctx, "공간을 만들지 못했어요: $err", Toast.LENGTH_LONG).show()
                        else {
                            Toast.makeText(ctx, "${app.label} 공간을 만들었어요", Toast.LENGTH_SHORT).show()
                            onCreated()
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
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(52.dp).clip(Ys.Field).background(Yc.Card).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = Yc.Hint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("앱 이름이나 패키지 검색", style = Yt.Body.copy(color = Yc.Hint))
            BasicTextField(value, onChange, singleLine = true, textStyle = Yt.Body, cursorBrush = SolidColor(Yc.Brand), modifier = Modifier.fillMaxWidth())
        }
        if (value.isNotEmpty()) RoundIconButton(Icons.Rounded.Close, "지우기", { onChange("") }, size = 32.dp, tint = Yc.Sub)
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
            EllipsisText(if (existing > 0) "공간 ${existing}개 · ${app.packageName}" else app.packageName, Yt.Caption)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Yc.Hint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Yc.BrandSoft).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = if (enabled) Yc.Brand else Yc.Hint, modifier = Modifier.size(20.dp)) }
}
