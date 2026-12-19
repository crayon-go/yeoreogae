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
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.ui.res.stringResource
import kr.yeoreogae.ads.findActivity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kr.yeoreogae.R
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

private enum class SubDialog { Edit, Icon, Info, ClearData, Delete, Hours, Together }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpaceActionSheet(space: Space, vm: HomeViewModel, onDismiss: () -> Unit, onTogglePin: () -> Unit) {
    val activity = LocalContext.current.findActivity()
    val pins by vm.homePins.collectAsStateWithLifecycle()
    val spaces by vm.spaces.collectAsStateWithLifecycle()
    val pinned = space.id in pins
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var dialog by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<SubDialog?>(null) }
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
                    // 같은 공간을 함께 쓰는 앱 (D9)
                    val together = remember(space.id, space.userId) { kr.yeoreogae.AppGraph.repo.companions(space) }
                    if (together.isNotEmpty()) EllipsisText(
                        stringResource(R.string.together_with, together.joinToString(", ") { it.displayName }),
                        Yt.Caption.copy(color = Yc.Brand),
                    )
                }
            }
            VSpace(18.dp)

            // ── 이 앱이 Google Play 무결성 확인을 쓰면 이유를 미리 알린다 (공간에서는 통과할 수 없고, 우회하지 않는다) ──
            val integrity by androidx.compose.runtime.produceState(false, space.userId, space.packageName) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    kr.yeoreogae.engine.SpaceEngine.usesPlayIntegrity(space.packageName, space.userId)
                }
            }
            if (integrity) {
                Column(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                        .background(Yc.Danger.copy(alpha = 0.07f), Ys.Row).padding(14.dp),
                ) {
                    Text(stringResource(R.string.space_integrity_title), style = Yt.Label.copy(color = Yc.Ink))
                    VSpace(4.dp)
                    Text(stringResource(R.string.space_integrity_note), style = Yt.Caption.copy(color = Yc.Ink))
                }
                VSpace(16.dp)
            }

            // ── 빠른 동작 3개 ──
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction(Icons.Rounded.OpenInNew, stringResource(R.string.home_open), primary = true, Modifier.weight(1f)) { close { vm.open(space, activity) } }
                QuickAction(Icons.Rounded.AddToHomeScreen, stringResource(R.string.home_to_home_screen), false, Modifier.weight(1f)) { close { vm.pinShortcut(space) } }
                QuickAction(
                    if (space.notificationsEnabled) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff,
                    stringResource(if (space.notificationsEnabled) R.string.home_notifications_on else R.string.home_notifications_off),
                    false, Modifier.weight(1f),
                ) { vm.toggleNotifications(space) }
            }
            VSpace(16.dp)

            // ── 꾸미기 ──
            Group {
                SectionItem(
                    stringResource(if (pinned) R.string.home_unpin else R.string.home_pin),
                    icon = if (pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                    trailing = "${HomeShortcuts.active(spaces, pins).size} / ${HomeShortcuts.MAX_PINS}",
                    showChevron = false,
                    onClick = { close(onTogglePin) },
                )
                SectionDivider()
                SectionItem(stringResource(R.string.home_edit_name_color), icon = Icons.Rounded.Edit, onClick = { dialog = SubDialog.Edit })
                SectionDivider()
                SectionItem(stringResource(R.string.home_change_icon), icon = Icons.Rounded.Image, onClick = { dialog = SubDialog.Icon })
                SectionDivider()
                SectionItem(stringResource(R.string.home_duplicate), icon = Icons.Outlined.ContentCopy, onClick = { close { vm.duplicate(space) } })
                SectionDivider()
                // 이 공간에 앱 더하기 (D9): 같은 계정으로 로그인 (카카오톡 + 카카오맵 등)
                SectionItem(stringResource(R.string.together_title), stringResource(R.string.together_desc), icon = Icons.Outlined.AddBox, onClick = { dialog = SubDialog.Together })
                SectionDivider()
                SectionItem(stringResource(R.string.home_space_info), icon = Icons.Outlined.Info, onClick = { dialog = SubDialog.Info })
                SectionDivider()
                // 알림 받는 시간 (D5: 업무 공간은 근무 시간에만 등)
                SectionItem(
                    stringResource(R.string.hours_title), Hours.summary(LocalContext.current, space),
                    icon = Icons.Outlined.Schedule, onClick = { dialog = SubDialog.Hours },
                )
                if (kr.yeoreogae.lock.LockAuth.supported) {
                    SectionDivider()
                    val ctx = LocalContext.current
                    SectionItem(
                        stringResource(if (space.locked) R.string.home_lock_off else R.string.home_lock_on),
                        stringResource(if (space.locked) R.string.home_lock_off_desc else R.string.home_lock_on_desc),
                        icon = if (space.locked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                        showChevron = false,
                        onClick = {
                            when {
                                // 폰의 화면 잠금을 없앴으면 확인할 방법이 없고 잠금도 걸리지 않으니 그냥 끈다 (못 끄고 갇히지 않게)
                                space.locked && !kr.yeoreogae.lock.LockAuth.deviceSecure(ctx) -> vm.setLocked(space, false)
                                space.locked -> {
                                    // 끌 때도 본인 확인 (폰을 잠깐 빌린 사람이 끄지 못하게)
                                    kr.yeoreogae.lock.LockAuth.prompt(ctx, ctx.mainExecutor, ctx.getString(R.string.home_lock_off), space.displayName) { ok ->
                                        if (ok) vm.setLocked(space, false)
                                    }
                                }
                                !kr.yeoreogae.lock.LockAuth.deviceSecure(ctx) -> android.widget.Toast.makeText(
                                    ctx, ctx.getString(R.string.home_set_screen_lock_first), android.widget.Toast.LENGTH_LONG,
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
                SectionItem(stringResource(R.string.home_force_stop), stringResource(R.string.home_force_stop_desc), icon = Icons.Rounded.StopCircle, showChevron = false,
                    onClick = { close { vm.forceStop(space) } })
                SectionDivider()
                SectionItem(stringResource(R.string.home_clear_cache), stringResource(R.string.home_clear_cache_desc), icon = Icons.Rounded.CleaningServices, showChevron = false,
                    onClick = { close { vm.clearCache(space) } })
                SectionDivider()
                SectionItem(stringResource(R.string.home_reset), stringResource(R.string.home_reset_desc), icon = Icons.Rounded.RestartAlt, showChevron = false,
                    onClick = { dialog = SubDialog.ClearData })
            }
            VSpace(12.dp)
            Group {
                SectionItem(stringResource(R.string.home_delete_space), stringResource(R.string.home_delete_space_desc), icon = Icons.Outlined.Delete, danger = true, showChevron = false,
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
        SubDialog.Icon -> BaseDialog(stringResource(R.string.home_change_icon), onDismiss = { dialog = null }, dismissLabel = stringResource(R.string.home_close)) {
            Column(Modifier.clip(Ys.Card).background(Yc.Bg)) {
                SectionItem(stringResource(R.string.home_pick_from_gallery), stringResource(R.string.home_pick_from_gallery_desc), icon = Icons.Rounded.Image) {
                    dialog = null
                    pickImage.launch("image/*")
                }
                if (space.customIconPath != null) {
                    SectionDivider()
                    SectionItem(stringResource(R.string.home_reset_icon), stringResource(R.string.home_reset_icon_desc), icon = Icons.Rounded.RestartAlt) {
                        dialog = null
                        vm.setIcon(space, null)
                    }
                }
            }
        }
        SubDialog.Info -> SpaceInfoDialog(space, vm) { dialog = null }
        SubDialog.Together -> AddToSpaceDialog(space, onPick = { app -> dialog = null; close { vm.addToSpace(space, app) } }, onDismiss = { dialog = null })
        SubDialog.Hours -> HoursDialog(space, onSave = { d, st, en -> vm.setHours(space, d, st, en); dialog = null }, onDismiss = { dialog = null })
        SubDialog.ClearData -> ConfirmDialog(
            title = stringResource(R.string.home_reset_confirm_title),
            message = stringResource(R.string.home_reset_confirm_message, space.displayName),
            confirm = stringResource(R.string.home_reset_confirm),
            danger = true,
            onConfirm = { dialog = null; guardManage(activity, space) { close { vm.clearData(space) } } },
            onDismiss = { dialog = null },
        )
        SubDialog.Delete -> ConfirmDialog(
            title = stringResource(R.string.home_delete_confirm_title),
            message = deleteMessage(space),
            confirm = stringResource(R.string.home_delete),
            danger = true,
            onConfirm = { dialog = null; guardManage(activity, space) { close { vm.delete(space) } } },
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
    // 글자를 크게 쓰는 폰에서는 칸도 그만큼 키운다 (세 칸 높이는 같게)
    val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 2f)
    Column(
        modifier.height(84.dp * scale).clip(Ys.Card).background(if (primary) Yc.Brand else Yc.Card).clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = if (primary) Yc.OnBrand else Yc.Brand, modifier = Modifier.size(24.dp))
        VSpace(6.dp)
        // 독일어·스페인어 등은 두 줄이 되며 칸 밖으로 잘렸다 ("Benachrichtigunge/n an") → 가운데 정렬, 두 줄까지, 넘치면 글자를 줄임
        androidx.compose.foundation.text.BasicText(
            label,
            style = androidx.compose.ui.text.TextStyle(
                fontSize = 13.sp, lineHeight = 1.2.em, fontWeight = FontWeight.SemiBold,
                color = if (primary) Yc.OnBrand else Yc.Ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                hyphens = androidx.compose.ui.text.style.Hyphens.Auto,
            ),
            maxLines = 2,
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 13.sp, stepSize = 0.5.sp),
        )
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
    BaseDialog(stringResource(R.string.home_edit_name_color), onDismiss, stringResource(R.string.home_save), onConfirm = { onSave(value.text, tag) }) {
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
            listOf(R.string.home_preset_work, R.string.home_preset_personal, R.string.home_preset_alt).map { stringResource(it) }.forEach { preset ->
                Box(
                    Modifier.minimumInteractiveComponentSize().clip(Ys.Pill).background(Yc.BrandSoft).clickable { value = TextFieldValue(preset, TextRange(preset.length)) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) { Text(preset, fontSize = 13.sp, color = Yc.Brand, fontWeight = FontWeight.SemiBold) }
            }
        }
        VSpace(18.dp)
        Text(stringResource(R.string.home_color_label), style = Yt.Label)
        VSpace(10.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SpaceColors.all.forEachIndexed { i, c ->
                // 색 8개가 한 줄에 들어가도록 보이는 크기는 36dp. 화면 읽기는 색 이름 + 선택됨 (C9)
                val colorName = stringResource(SpaceColors.nameRes[i])
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(c)
                        .selectable(selected = tag == i, role = androidx.compose.ui.semantics.Role.RadioButton) { tag = i }
                        .semantics { contentDescription = colorName },
                    contentAlignment = Alignment.Center,
                ) { if (tag == i) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
            }
        }
        VSpace(10.dp)
        Text(stringResource(R.string.home_edit_empty_hint, placeholder), style = Yt.Caption)
    }
}

@Composable
private fun SpaceInfoDialog(space: Space, vm: HomeViewModel, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val calculating = stringResource(R.string.home_info_calculating)
    val usage by produceState(calculating, space.id) {
        value = vm.usage(space)?.let { Formatter.formatShortFileSize(ctx, it.total) }
            ?: ctx.getString(R.string.storage_unavailable)
    }
    val version = remember(space.packageName) { InstalledApps.versionName(ctx, space.packageName) }
    BaseDialog(stringResource(R.string.home_space_info), onDismiss = onDismiss, dismissLabel = stringResource(R.string.home_close)) {
        Column {
            InfoRow(stringResource(R.string.home_info_name), space.displayName)
            InfoRow(stringResource(R.string.home_info_app), space.appLabel + (version?.let { " ($it)" } ?: ""))
            kr.yeoreogae.ui.common.CompatibilityNote(space.packageName)
            InfoRow(stringResource(R.string.home_info_package), space.packageName)
            InfoRow(stringResource(R.string.home_color_label), stringResource(SpaceColors.nameRes[(space.colorTag ?: (space.number - 1)).mod(SpaceColors.all.size)]))
            InfoRow(stringResource(R.string.home_info_created), SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "yMdHm"), Locale.getDefault()).format(Date(space.createdAt)))
            InfoRow(stringResource(R.string.home_info_last_used), relativeTime(space.lastUsedAt))
            InfoRow(stringResource(R.string.home_info_storage), usage)
            kr.yeoreogae.AppGraph.repo.companions(space).takeIf { it.isNotEmpty() }?.let { t ->
                InfoRow(stringResource(R.string.together_info), t.joinToString(", ") { it.displayName })
            }
            InfoRow(stringResource(R.string.home_info_notifications), stringResource(if (space.notificationsEnabled) R.string.home_info_notifications_on else R.string.home_info_notifications_off))
        }
    }
}

/** 잠근 공간은 지우거나 되돌리기 전에 본인 확인 (lock/LockGate.kt) */
private fun guardManage(activity: android.app.Activity?, space: Space, action: () -> Unit) {
    if (activity == null) action() else kr.yeoreogae.lock.LockGate.confirmManage(activity, listOf(space), action)
}

/** 공간 삭제 확인 문구. 같은 공간을 함께 쓰는 앱이 있으면(D9) 그 앱과 계정 로그인은 남는다고 알려 준다 */
@Composable
internal fun deleteMessage(space: Space): String {
    val others = kr.yeoreogae.AppGraph.repo.companions(space)
    return if (others.isEmpty()) stringResource(R.string.home_delete_confirm_message, space.displayName)
    else stringResource(R.string.together_delete_message, space.displayName, others.joinToString(", ") { it.displayName })
}
