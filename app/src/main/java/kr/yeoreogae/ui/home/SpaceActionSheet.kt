package kr.yeoreogae.ui.home

import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import kr.yeoreogae.ads.findActivity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import kr.yeoreogae.data.InstalledApps
import kr.yeoreogae.data.Space
import kr.yeoreogae.ui.common.EllipsisText
import kr.yeoreogae.ui.common.PackageIcon
import kr.yeoreogae.ui.common.SectionDivider
import kr.yeoreogae.ui.common.SectionItem
import kr.yeoreogae.ui.common.SpaceAvatar
import kr.yeoreogae.ui.common.VSpace
import kr.yeoreogae.ui.common.relativeTime
import kr.yeoreogae.ui.theme.SpaceColors
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

private enum class SubDialog { Edit, Icon, Info, ClearData, Delete }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpaceActionSheet(space: Space, vm: HomeViewModel, onDismiss: () -> Unit) {
    val activity = LocalContext.current.findActivity()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf<SubDialog?>(null) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.setIcon(space, uri)
    }

    fun close(then: () -> Unit = {}) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss(); then() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Yc.Bg,
        shape = Ys.Sheet,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
        ) {
            // ── 머리 ──
            Row(Modifier.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    PackageIcon(space.packageName, 52.dp)
                    SpaceAvatar(
                        space, 24.dp,
                        Modifier.align(Alignment.BottomEnd).padding(start = 34.dp, top = 34.dp).border(2.dp, Yc.Bg, CircleShape),
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    EllipsisText(space.displayName, Yt.Title)
                    Text("${space.appLabel} · ${relativeTime(space.lastUsedAt)}", style = Yt.Caption)
                }
            }
            VSpace(18.dp)

            // ── 빠른 동작 3개 ──
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction(Icons.Rounded.OpenInNew, "열기", primary = true, Modifier.weight(1f)) { close { vm.open(space, activity) } }
                QuickAction(Icons.Rounded.AddToHomeScreen, "홈 화면에", false, Modifier.weight(1f)) { close { vm.pinShortcut(space) } }
                QuickAction(
                    if (space.notificationsEnabled) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff,
                    if (space.notificationsEnabled) "알림 켜짐" else "알림 꺼짐",
                    false, Modifier.weight(1f),
                ) { vm.toggleNotifications(space) }
            }
            VSpace(16.dp)

            // ── 꾸미기 ──
            Group {
                SectionItem("이름·색 바꾸기", icon = Icons.Rounded.Edit, onClick = { dialog = SubDialog.Edit })
                SectionDivider()
                SectionItem("아이콘 바꾸기", icon = Icons.Rounded.Image, onClick = { dialog = SubDialog.Icon })
                SectionDivider()
                SectionItem("같은 앱으로 공간 하나 더", icon = Icons.Outlined.ContentCopy, onClick = { close { vm.duplicate(space) } })
                SectionDivider()
                SectionItem("공간 정보", icon = Icons.Outlined.Info, onClick = { dialog = SubDialog.Info })
                if (kr.yeoreogae.lock.LockAuth.supported) {
                    SectionDivider()
                    val ctx = LocalContext.current
                    SectionItem(
                        if (space.locked) "잠금 끄기" else "잠금 켜기",
                        if (space.locked) "지금은 열 때 확인해요" else "열 때 지문이나 화면 잠금으로 확인해요",
                        icon = if (space.locked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                        showChevron = false,
                        onClick = {
                            when {
                                space.locked -> {
                                    // 끌 때도 본인 확인 (폰을 잠깐 빌린 사람이 끄지 못하게)
                                    kr.yeoreogae.lock.LockAuth.prompt(ctx, ctx.mainExecutor, "잠금 끄기", space.displayName) { ok ->
                                        if (ok) vm.setLocked(space, false)
                                    }
                                }
                                !kr.yeoreogae.lock.LockAuth.deviceSecure(ctx) -> android.widget.Toast.makeText(
                                    ctx, "휴대폰 설정에서 화면 잠금(PIN·패턴·지문)을 먼저 켜 주세요", android.widget.Toast.LENGTH_LONG,
                                ).show()
                                else -> vm.setLocked(space, true)
                            }
                        },
                    )
                }
            }
            VSpace(12.dp)
            // ── 문제 해결 ──
            Group {
                SectionItem("강제 종료", "앱이 멈췄을 때 다시 시작해요", icon = Icons.Rounded.StopCircle, showChevron = false,
                    onClick = { close { vm.forceStop(space) } })
                SectionDivider()
                SectionItem("캐시 지우기", "로그인과 데이터는 그대로예요", icon = Icons.Rounded.CleaningServices, showChevron = false,
                    onClick = { close { vm.clearCache(space) } })
                SectionDivider()
                SectionItem("처음 상태로 되돌리기", "로그아웃되고 데이터가 지워져요", icon = Icons.Rounded.RestartAlt, showChevron = false,
                    onClick = { dialog = SubDialog.ClearData })
            }
            VSpace(12.dp)
            Group {
                SectionItem("공간 삭제", "이 공간과 데이터가 모두 지워져요", icon = Icons.Outlined.Delete, danger = true, showChevron = false,
                    onClick = { dialog = SubDialog.Delete })
            }
        }
    }

    when (dialog) {
        SubDialog.Edit -> EditSpaceDialog(
            space = space,
            onSave = { name, tag -> vm.rename(space, name); vm.setColor(space, tag); dialog = null },
            onDismiss = { dialog = null },
        )
        SubDialog.Icon -> BaseDialog("아이콘 바꾸기", onDismiss = { dialog = null }, dismissLabel = "닫기") {
            Column(Modifier.clip(Ys.Card).background(Yc.Bg)) {
                SectionItem("갤러리에서 고르기", "사진을 이 공간의 아이콘으로 써요", icon = Icons.Rounded.Image) {
                    dialog = null
                    pickImage.launch("image/*")
                }
                if (space.customIconPath != null) {
                    SectionDivider()
                    SectionItem("기본으로 되돌리기", "색 라벨과 번호로 표시해요", icon = Icons.Rounded.RestartAlt) {
                        dialog = null
                        vm.setIcon(space, null)
                    }
                }
            }
        }
        SubDialog.Info -> SpaceInfoDialog(space, vm) { dialog = null }
        SubDialog.ClearData -> ConfirmDialog(
            title = "처음 상태로 되돌릴까요?",
            message = "${space.displayName}에서 로그아웃되고, 앱을 처음 설치한 상태로 돌아가요. 되돌릴 수 없어요.",
            confirm = "되돌리기",
            danger = true,
            onConfirm = { dialog = null; close { vm.clearData(space) } },
            onDismiss = { dialog = null },
        )
        SubDialog.Delete -> ConfirmDialog(
            title = "공간을 삭제할까요?",
            message = "${space.displayName} 공간과 그 안의 로그인 정보·데이터가 모두 지워져요. 원본 앱과 다른 공간은 그대로예요.",
            confirm = "삭제",
            danger = true,
            onConfirm = { dialog = null; close { vm.delete(space) } },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(Ys.Card).background(Yc.Card)) { content() }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(76.dp).clip(Ys.Card).background(if (primary) Yc.Brand else Yc.Card).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (primary) Yc.OnBrand else Yc.Brand, modifier = Modifier.size(24.dp))
        VSpace(6.dp)
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (primary) Yc.OnBrand else Yc.Ink)
    }
}

/** 이름과 색 라벨을 한 번에 바꾸는 창 */
@Composable
fun EditSpaceDialog(space: Space, onSave: (name: String, tag: Int?) -> Unit, onDismiss: () -> Unit) {
    val current = space.customName ?: space.displayName
    var value by remember { mutableStateOf(TextFieldValue(current, TextRange(0, current.length))) }
    var tag by remember { mutableStateOf(space.colorTag ?: (space.number - 1).mod(SpaceColors.all.size)) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val placeholder = "${space.appLabel} ${space.number}"
    BaseDialog("이름·색 바꾸기", onDismiss, "저장", onConfirm = { onSave(value.text, tag) }) {
        Box(Modifier.fillMaxWidth().clip(Ys.Field).background(Yc.Bg).padding(horizontal = 16.dp, vertical = 15.dp)) {
            if (value.text.isEmpty()) Text(placeholder, style = Yt.Body.copy(color = Yc.Hint))
            BasicTextField(
                value = value,
                onValueChange = { if (it.text.length <= 30) value = it },
                singleLine = true,
                textStyle = Yt.Body,
                cursorBrush = SolidColor(Yc.Brand),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSave(value.text, tag) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        VSpace(8.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("업무", "개인", "부계정").forEach { preset ->
                Box(
                    Modifier.clip(Ys.Pill).background(Yc.BrandSoft).clickable { value = TextFieldValue(preset, TextRange(preset.length)) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) { Text(preset, fontSize = 13.sp, color = Yc.Brand, fontWeight = FontWeight.SemiBold) }
            }
        }
        VSpace(18.dp)
        Text("색 라벨", style = Yt.Label)
        VSpace(10.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SpaceColors.all.forEachIndexed { i, c ->
                Box(
                    Modifier.size(30.dp).clip(CircleShape).background(c).clickable { tag = i },
                    contentAlignment = Alignment.Center,
                ) { if (tag == i) Icon(Icons.Rounded.Check, SpaceColors.names[i], tint = Color.White, modifier = Modifier.size(18.dp)) }
            }
        }
        VSpace(10.dp)
        Text("이름을 비워 두면 '$placeholder'(으)로 돌아가요.", style = Yt.Caption)
    }
}

@Composable
private fun SpaceInfoDialog(space: Space, vm: HomeViewModel, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val bytes by produceState<Long?>(null, space.id) { value = vm.storageBytes(space) }
    val version = remember(space.packageName) { InstalledApps.versionName(ctx, space.packageName) }
    BaseDialog("공간 정보", onDismiss = onDismiss, dismissLabel = "닫기") {
        Column {
            InfoRow("공간 이름", space.displayName)
            InfoRow("원본 앱", space.appLabel + (version?.let { " ($it)" } ?: ""))
            InfoRow("패키지", space.packageName)
            InfoRow("색 라벨", SpaceColors.names[(space.colorTag ?: (space.number - 1)).mod(SpaceColors.all.size)])
            InfoRow("만든 날짜", SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA).format(Date(space.createdAt)))
            InfoRow("마지막 사용", relativeTime(space.lastUsedAt))
            InfoRow("사용 용량", bytes?.let { Formatter.formatShortFileSize(ctx, it) } ?: "계산 중…")
            InfoRow("알림", if (space.notificationsEnabled) "받음" else "받지 않음")
        }
    }
}
