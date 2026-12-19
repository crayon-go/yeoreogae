package kr.yeoreogae.ui.home

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.outlined.Lock
import kr.yeoreogae.ads.findActivity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kr.yeoreogae.R
import kr.yeoreogae.data.Space
import kr.yeoreogae.notify.SpaceNotifications
import kr.yeoreogae.support.ErrorLog
import kr.yeoreogae.ui.common.CountBadge
import kr.yeoreogae.ui.common.EllipsisText
import kr.yeoreogae.ui.common.Logo
import kr.yeoreogae.ui.common.PackageIcon
import kr.yeoreogae.ui.common.PillButton
import kr.yeoreogae.ui.common.PrimaryButton
import kr.yeoreogae.ui.common.RoundIconButton
import kr.yeoreogae.ui.common.SpaceAvatar
import kr.yeoreogae.ui.common.VSpace
import kr.yeoreogae.ui.common.josaKo
import kr.yeoreogae.ui.common.relativeTime
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt

/** 같은 앱의 공간 묶음 */
private data class AppGroup(val packageName: String, val label: String, val spaces: List<Space>) {
    val lastUsed: Long = spaces.maxOf { it.lastUsedAt ?: it.createdAt }
}

@Composable
fun HomeScreen(
    onAddApp: () -> Unit,
    onSettings: () -> Unit,
    onNotify: () -> Unit,
    vm: HomeViewModel = viewModel(),
) {
    val spaces by vm.spaces.collectAsStateWithLifecycle()
    val selecting by vm.selecting.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val counts by vm.notificationCounts.collectAsStateWithLifecycle()
    val crash by vm.crash.collectAsStateWithLifecycle()
    val opening by vm.opening.collectAsStateWithLifecycle()
    val running by vm.running.collectAsStateWithLifecycle()
    val failure by vm.failure.collectAsStateWithLifecycle()
    val readFailed by vm.readFailed.collectAsStateWithLifecycle()
    val pendingSave by vm.pendingSave.collectAsStateWithLifecycle()
    var confirmStopAll by remember { mutableStateOf(false) }
    var sheetSpaceId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmBulkDelete by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    if (showLog) kr.yeoreogae.ui.common.ErrorLogDialog(onDismiss = { showLog = false })
    var searching by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { vm.messages.collect { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() } }

    val prefs = kr.yeoreogae.AppGraph.prefs
    // 홈에서 직접 여는 경우만 전면 광고 후보가 된다.
    val activity = ctx.findActivity()
    fun open(s: Space) = vm.open(s, activity)

    failure?.let { error ->
        val target = spaces.firstOrNull { it.id == error.id }
        if (target != null) BaseDialog(
            title = target.displayName,
            confirm = stringResource(R.string.common_retry),
            dismissLabel = stringResource(R.string.common_close),
            onConfirm = { vm.dismissFailure(); vm.open(target, activity, retry = true) },
            onDismiss = vm::dismissFailure,
        ) {
            Text(error.message, style = Yt.BodySub)
            VSpace(12.dp)
            PillButton(stringResource(R.string.errlog_title), onClick = { vm.dismissFailure(); showLog = true })
            VSpace(4.dp)
            PillButton(stringResource(R.string.notify_check_title), onClick = { vm.dismissFailure(); onNotify() })
        }
    }

    // 알림 (C4): 처음부터 묻지 않고, 첫 공간을 만든 뒤 이유와 함께 묻는다. 꺼져 있으면 홈에 배너
    var notifOn by remember { mutableStateOf(notificationsOn(ctx)) }
    var askNotifThenOpen by remember { mutableStateOf<Space?>(null) }
    val notifPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifOn = granted || notificationsOn(ctx)
        askNotifThenOpen?.let { open(it) }
        askNotifThenOpen = null
    }
    fun requestNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && (!prefs.askedNotifications ||
                activity?.shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS) == true)
        ) {
            prefs.askedNotifications = true
            notifPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // 두 번 거절했거나 Android 12 이하: 시스템이 더 묻지 않으므로 알림 설정 화면으로
            runCatching {
                ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName))
            }
        }
    }

    // 방금 만든 공간 (C1): 첫 공간이면 바로 연다(알림 권한이 필요하면 먼저 묻고), 아니면 위에 '지금 열기' 카드
    val justCreated by vm.justCreated.collectAsStateWithLifecycle()
    val createdSpace = justCreated?.let { jc -> spaces.firstOrNull { it.id == jc.spaceId } }
    LaunchedEffect(justCreated, createdSpace) {
        val jc = justCreated ?: return@LaunchedEffect
        val s = createdSpace ?: return@LaunchedEffect
        if (!jc.firstEver) return@LaunchedEffect
        vm.consumeJustCreated()
        if (android.os.Build.VERSION.SDK_INT >= 33 && !notifOn && !prefs.askedNotifications) askNotifThenOpen = s
        else open(s)
    }
    askNotifThenOpen?.let { s ->
        if (!prefs.askedNotifications) ConfirmDialog(
            title = stringResource(R.string.notif_ask_title),
            message = stringResource(R.string.notif_ask_message),
            confirm = stringResource(R.string.notif_ask_allow),
            dismissLabel = stringResource(R.string.notif_ask_later),
            onConfirm = { requestNotifications() },
            onDismiss = { prefs.askedNotifications = true; askNotifThenOpen = null; open(s) },
        )
    }
    BackHandler(enabled = selecting) { vm.stopSelecting() }
    BackHandler(enabled = searching && !selecting) { searching = false; query = "" }

    // 화면이 보이는 동안 알림 개수·비정상 종료 기록을 갱신
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val appLocked by kr.yeoreogae.lock.AppLock.locked.collectAsStateWithLifecycle()
    LaunchedEffect(spaces, lifecycle, appLocked) {
        if (appLocked) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (spaces.isEmpty()) {
                SpaceNotifications.refresh(ctx, spaces)
                vm.refreshRunning()
                return@repeatOnLifecycle
            }
            val schedule = HomeRefresh()
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { vm.checkCrashes() }
            while (true) {
                val previousCounts = vm.notificationCounts.value
                val previousRunning = vm.running.value
                notifOn = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    SpaceNotifications.refresh(ctx, spaces)
                    notificationsOn(ctx)
                }
                vm.refreshRunning()
                val changed = previousRunning != vm.running.value || previousCounts != vm.notificationCounts.value
                delay(schedule.nextDelay(changed))
            }
        }
    }

    val groups = remember(spaces, query) {
        val q = query.trim()
        spaces.filter { q.isEmpty() || it.displayName.contains(q, true) || it.appLabel.contains(q, true) }
            .groupBy { it.packageName }
            .map { (pkg, list) -> AppGroup(pkg, list.first().appLabel, list.sortedBy { it.number }) }
            .sortedByDescending { it.lastUsed }
    }
    // 원본 앱을 재설치하고 돌아온 경우 공간 목록은 동일해도 상태를 다시 확인한다.
    val packages = remember(spaces) { spaces.map { it.packageName }.distinct() }
    val missing by androidx.compose.runtime.produceState(emptySet<String>(), packages, lifecycle, appLocked) {
        if (!appLocked) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                packages.filter { kr.yeoreogae.data.InstalledApps.missing(ctx, it) }.toSet()
            }
        }
    }
    val pins by vm.homePins.collectAsStateWithLifecycle()
    val quick = remember(spaces, pins) { HomeShortcuts.items(spaces, pins) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val compactSearch = searching && !selecting && kr.yeoreogae.ui.common.isCompactHeight()

    fun addOne(pkg: String) = vm.duplicate(spaces.first { it.packageName == pkg })
    var notifBannerHidden by remember { mutableStateOf(prefs.notifBannerHidden) }

    // 홈 맨 아래에 배너(Play 빌드), 그 위가 공간 목록
    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(Yc.Bg).navigationBarsPadding()) {
    Box(Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = if (selecting) 120.dp else 32.dp),
        ) {
            // 세로 공간이 좁으면 키보드 위에 검색창과 결과가 함께 보이도록 제목을 접는다.
            if (compactSearch) item {
                Row(Modifier.padding(top = 4.dp, start = 8.dp)) {
                    RoundIconButton(Icons.Rounded.Close, stringResource(R.string.common_close), {
                        searching = false
                        query = ""
                    })
                    Box(Modifier.weight(1f)) { SearchBar(query) { query = it } }
                }
            } else item {
                Header(
                    onAddApp = onAddApp,
                    selecting = selecting,
                    selectedCount = selected.size,
                    hasSpaces = spaces.isNotEmpty(),
                    summary = packages.size.let { apps ->
                        pluralStringResource(R.plurals.home_summary_apps, apps, apps) + " · " +
                            pluralStringResource(R.plurals.home_space_count, spaces.size, spaces.size)
                    },
                    onSearch = { searching = !searching; if (!searching) query = "" },
                    onSelect = {
                        // 숨겨진 검색 결과까지 선택·삭제하지 않도록 전체 목록을 먼저 보여 준다.
                        searching = false
                        query = ""
                        vm.startSelecting()
                    },
                    onSettings = onSettings,
                    runningCount = running.size,
                    onStopAll = { confirmStopAll = true },
                    onSelectAll = vm::selectAll,
                    onCancelSelect = vm::stopSelecting,
                )
            }
            if ((readFailed || pendingSave) && !selecting) item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp).clip(Ys.Card)
                    .background(Yc.Card).fillMaxWidth().padding(16.dp)) {
                    Text(stringResource(if (readFailed) R.string.space_read_failed else R.string.space_save_failed), style = Yt.BodySub)
                    VSpace(8.dp)
                    PillButton(stringResource(R.string.common_retry), filled = true, onClick = { vm.retryStorage() })
                }
            }
            if (searching && !selecting && !compactSearch) item { SearchBar(query) { query = it } }
            val crashed = crash?.let { c -> spaces.firstOrNull { it.userId == c.userId && it.packageName == c.packageName } }
            crashed?.let { s ->
                if (!selecting) item {
                    CrashBanner(
                        name = s.displayName,
                        // C6: 바로 다시 열거나 캐시를 지워 볼 수 있게 (로그인·데이터는 그대로)
                        onReopen = { vm.dismissCrash(); vm.open(s, activity, retry = true) },
                        onClearCache = { vm.dismissCrash(); vm.clearCache(s) },
                        onSendLog = { showLog = true },
                        onDismiss = vm::dismissCrash,
                    )
                }
            }
            if (!searching && !selecting && createdSpace != null && justCreated?.firstEver == false) item {
                NoticeCard(
                    icon = Icons.Rounded.CheckCircle,
                    tint = Yc.Brand,
                    title = stringResource(R.string.home_created_title, createdSpace.displayName),
                    body = null,
                    action = stringResource(R.string.home_created_open),
                    onAction = { vm.consumeJustCreated(); open(createdSpace) },
                    onDismiss = vm::consumeJustCreated,
                )
            }
            if (!selecting && !searching && spaces.isNotEmpty() && !notifOn && !notifBannerHidden && askNotifThenOpen == null) item {
                NoticeCard(
                    icon = Icons.Rounded.NotificationsOff,
                    tint = Yc.Sub,
                    title = stringResource(R.string.home_notif_off_title),
                    body = stringResource(R.string.home_notif_off_body),
                    action = stringResource(R.string.home_notif_off_action),
                    onAction = { requestNotifications() },
                    onDismiss = { prefs.notifBannerHidden = true; notifBannerHidden = true },
                )
            }
            if (spaces.isEmpty()) {
                if (!readFailed) item { EmptyState(onAddApp, onQuick = vm::createQuick) }
            } else {
                if (quick.isNotEmpty() && !selecting && !searching) {
                    item(key = "quick") {
                        QuickStrip(quick, pins, counts, opening, onOpen = { open(it) }, onMenu = { sheetSpaceId = it.id })
                    }
                }
                items(groups, key = { it.packageName }) { g ->
                    AppGroupCard(
                        group = g,
                        pins = pins,
                        sourceMissing = g.packageName in missing,
                        counts = counts,
                        selecting = selecting,
                        selected = selected,
                        opening = opening,
                        running = running,
                        onOpen = { open(it) },
                        onMenu = { sheetSpaceId = it.id },
                        onToggle = { vm.toggle(it.id) },
                        onAddOne = { addOne(g.packageName) },
                    )
                }
                // 광고 보고 한동안 광고 없이 (Play 빌드, 광고를 띄울 수 있을 때만). 공간 목록이 먼저 보이게 맨 아래,
                // 공간이 2개 이상일 때부터 (처음 쓰는 사람에게 광고 권유가 먼저 보이지 않게)
                if (!selecting && !searching && !pendingSave && failure == null && spaces.size >= 2) item {
                    kr.yeoreogae.ads.RewardOffer(modifier = Modifier.padding(top = 6.dp))
                }
                if (groups.isEmpty()) item {
                    Text(
                        stringResource(R.string.home_no_search_results, query),
                        style = Yt.BodySub.copy(textAlign = TextAlign.Center),
                        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                    )
                }
            }
        }

        if (selecting) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(20.dp)) {
                BulkBar(
                    enabled = selected.isNotEmpty(),
                    onPin = vm::pinSelected,
                    onStop = { vm.stopSelected() },
                    onDelete = { confirmBulkDelete = true },
                )
            }
        }

        busy?.let { BusyDialog(it) }
    }
    // 첫 공간 만들기·검색·여러 개 선택 중에는 배너를 숨긴다.
    if (!searching && !selecting && !pendingSave && !readFailed && failure == null) {
        kr.yeoreogae.ads.AdBanner(kr.yeoreogae.BuildConfig.AD_BANNER_HOME)
    }
    }

    sheetSpaceId?.let { id ->
        val space = spaces.firstOrNull { it.id == id }
        // 지워진 공간이면 닫는다 (그리는 중에 상태를 바꾸지 않게 효과로)
        if (space == null) androidx.compose.runtime.LaunchedEffect(id) { sheetSpaceId = null }
        else SpaceActionSheet(space = space, vm = vm, onDismiss = { sheetSpaceId = null }, onTogglePin = {
            val adding = space.id !in pins
            vm.toggleHomePin(space)
            if (adding && space.id in vm.homePins.value && !searching) {
                scope.launch { listState.animateScrollToItem(0) }
            }
        })
    }

    if (confirmStopAll) {
        ConfirmDialog(
            title = stringResource(R.string.home_stop_all_title),
            message = stringResource(R.string.home_stop_all_message),
            confirm = stringResource(R.string.home_stop_all),
            onConfirm = { confirmStopAll = false; vm.stopRunning() },
            onDismiss = { confirmStopAll = false },
        )
    }

    if (confirmBulkDelete) {
        ConfirmDialog(
            title = pluralStringResource(R.plurals.home_bulk_delete_title, selected.size, selected.size),
            message = stringResource(R.string.home_bulk_delete_message),
            confirm = stringResource(R.string.home_delete),
            danger = true,
            onConfirm = {
                confirmBulkDelete = false
                // 고른 것 중 잠근 공간이 있으면 본인 확인 뒤 삭제
                val chosen = spaces.filter { it.id in selected }
                if (activity == null) vm.deleteSelected()
                else kr.yeoreogae.lock.LockGate.confirmManage(activity, chosen) { vm.deleteSelected() }
            },
            onDismiss = { confirmBulkDelete = false },
        )
    }
}

@Composable
private fun Header(
    onAddApp: () -> Unit,
    selecting: Boolean,
    selectedCount: Int,
    hasSpaces: Boolean,
    summary: String,
    onSearch: () -> Unit,
    onSelect: () -> Unit,
    onSettings: () -> Unit,
    runningCount: Int,
    onStopAll: () -> Unit,
    onSelectAll: () -> Unit,
    onCancelSelect: () -> Unit,
) {
    Column(Modifier.statusBarsPadding().padding(start = 24.dp, end = 12.dp, top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(size = 26.dp)
            Spacer(Modifier.weight(1f))
            if (hasSpaces && !selecting) {
                RoundIconButton(Icons.Rounded.Search, stringResource(R.string.home_search), onSearch)
                RoundIconButton(Icons.Rounded.Checklist, stringResource(R.string.home_select_multiple), onSelect)
            }
            if (!selecting) RoundIconButton(Icons.Outlined.Settings, stringResource(R.string.home_settings), onSettings)
        }
        VSpace(10.dp)
        if (selecting) {
            Text(pluralStringResource(R.plurals.home_selected_count, selectedCount, selectedCount), style = Yt.Display)
            VSpace(10.dp)
            Row {
                PillButton(stringResource(R.string.home_select_all), onClick = onSelectAll)
                Spacer(Modifier.width(8.dp))
                PillButton(stringResource(R.string.home_done), filled = true, onClick = onCancelSelect)
            }
        } else {
            // 새 공간 버튼이 목록의 메뉴나 하단 광고를 가리지 않도록 제목과 함께 배치한다.
            Row(Modifier.fillMaxWidth().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_my_spaces), style = Yt.Display)
                    if (hasSpaces) {
                        VSpace(4.dp)
                        Text(summary, style = Yt.BodySub)
                    }
                }
                if (hasSpaces) {
                    Spacer(Modifier.width(8.dp))
                    PillButton(stringResource(R.string.home_new_space), Modifier.widthIn(max = 156.dp),
                        filled = true, icon = Icons.Rounded.Add, onClick = onAddApp)
                }
            }
            // 실행 중인 공간 (F4): 몇 개가 떠 있는지, 한 번에 끄기
            if (hasSpaces && runningCount > 0) {
                VSpace(4.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(RunningGreen))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.home_running_count, runningCount), style = Yt.BodySub.copy(color = Yc.Ink, fontWeight = FontWeight.SemiBold))
                    Spacer(Modifier.width(10.dp))
                    PillButton(stringResource(R.string.home_stop_all), icon = Icons.Rounded.Stop, onClick = onStopAll)
                }
            }
        }
        VSpace(12.dp)
    }
}

@Composable
private fun SearchBar(value: String, onChange: (String) -> Unit) {
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(
        Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp).fillMaxWidth().height(52.dp)
            .clip(Ys.Field).background(Yc.Card).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = Yc.Hint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(stringResource(R.string.home_search_hint), style = Yt.Body.copy(color = Yc.Hint))
            BasicTextField(
                value, onChange, singleLine = true, textStyle = Yt.Body,
                cursorBrush = SolidColor(Yc.Brand),
                modifier = Modifier.fillMaxWidth().then(Modifier.focusRequester(focus)),
            )
        }
        if (value.isNotEmpty()) RoundIconButton(Icons.Rounded.Close, stringResource(R.string.home_clear), { onChange("") }, size = 32.dp, tint = Yc.Sub)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickStrip(
    quick: List<Space>,
    pins: List<Long>,
    counts: Map<Long, Int>,
    opening: Long?,
    onOpen: (Space) -> Unit,
    onMenu: (Space) -> Unit,
) {
    val hasPins = quick.any { it.id in pins }
    Column(Modifier.padding(bottom = 12.dp)) {
        Text(
            stringResource(if (hasPins) R.string.home_quick else R.string.home_recent_spaces),
            style = Yt.Label, modifier = Modifier.padding(start = 24.dp, bottom = 8.dp),
        )
        @Composable
        fun Tile(s: Space, modifier: Modifier) {
            val pinned = s.id in pins
            val color = if (pinned) Yc.BrandSoft else Yc.Card
            val menu = stringResource(R.string.home_space_menu, s.displayName)
            val title = if (opening == s.id) stringResource(R.string.home_opening) else s.displayName
            Box(
                modifier.clip(Ys.Row).background(color)
                    .then(if (pinned) Modifier.border(1.dp, Yc.Brand.copy(alpha = 0.24f), Ys.Row) else Modifier)
                    .combinedClickable(onLongClickLabel = menu, onLongClick = { onMenu(s) }, onClick = { onOpen(s) })
                    .padding(horizontal = 8.dp, vertical = 12.dp),
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box {
                        PackageIcon(s.packageName, 40.dp)
                        SpaceAvatar(s, 22.dp, Modifier.align(Alignment.BottomEnd).padding(start = 26.dp, top = 26.dp)
                            .border(2.dp, color, CircleShape))
                        counts[s.id]?.takeIf { it > 0 }?.let { CountBadge(it, Modifier.align(Alignment.TopEnd)) }
                    }
                    VSpace(6.dp)
                    EllipsisText(
                        title, Yt.Caption.copy(color = Yc.Ink,
                            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                        maxLines = 2,
                    )
                }
                if (pinned) Icon(Icons.Rounded.PushPin, stringResource(R.string.home_pinned),
                    tint = Yc.Brand, modifier = Modifier.align(Alignment.TopStart).size(16.dp))
                if (s.locked) Icon(Icons.Outlined.Lock, stringResource(R.string.home_locked),
                    tint = Yc.Sub, modifier = Modifier.align(Alignment.TopEnd).size(16.dp))
            }
        }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (quick.size <= 3 && maxWidth >= (40 + quick.size * 104).dp) {
                Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    quick.forEach { Tile(it, Modifier.weight(1f)) }
                }
            } else {
                // 순서가 바뀐 뒤에는 첫 고정 공간부터 보이게 한다.
                androidx.compose.runtime.key(quick.map { it.id }, pins) {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(quick, key = { it.id }) { Tile(it, Modifier.width(108.dp)) }
                    }
                }
            }
        }
    }
}

/** 앱 묶음 머리의 '+ 추가': 카드마다 있어 눈에 덜 띄게 배경 없는 글자 버튼 (E3) */
@Composable
private fun QuietAddButton(text: String, onClick: () -> Unit) {
    Row(
        Modifier.minimumInteractiveComponentSize().clip(Ys.Pill).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Add, null, tint = Yc.Brand, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Yc.Brand)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppGroupCard(
    group: AppGroup,
    pins: List<Long>,
    sourceMissing: Boolean,
    counts: Map<Long, Int>,
    selecting: Boolean,
    selected: Set<Long>,
    opening: Long?,
    running: Set<Long>,
    onOpen: (Space) -> Unit,
    onMenu: (Space) -> Unit,
    onToggle: (Space) -> Unit,
    onAddOne: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Column(
        Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth().clip(Ys.Card).background(Yc.Card)
            .padding(bottom = 6.dp),
    ) {
        Row(Modifier.padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PackageIcon(group.packageName, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                EllipsisText(group.label, Yt.CardTitle)
                if (sourceMissing) Text(stringResource(R.string.home_source_missing), style = Yt.Caption.copy(color = Yc.Danger))
                else Text(pluralStringResource(R.plurals.home_space_count, group.spaces.size, group.spaces.size), style = Yt.Caption)
            }
            if (!selecting && !sourceMissing) QuietAddButton(stringResource(R.string.home_add), onAddOne)
        }
        group.spaces.forEach { s ->
            val checked = s.id in selected
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp).clip(Ys.Row)
                    .background(if (checked) Yc.BrandSoft else Color.Transparent)
                    .combinedClickable(
                        onClick = { if (selecting) onToggle(s) else onOpen(s) },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (selecting) onToggle(s) else onMenu(s)
                        },
                    )
                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpaceAvatar(s, 40.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (s.id in pins) {
                            Icon(Icons.Rounded.PushPin, stringResource(R.string.home_pinned), tint = Yc.Brand, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        EllipsisText(s.displayName, Yt.Body.copy(fontWeight = FontWeight.SemiBold))
                    }
                    if (opening == s.id) Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(12.dp), color = Yc.Brand, strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.home_opening), style = Yt.Caption.copy(color = Yc.Brand))
                    } else {
                        // 같은 공간을 함께 쓰는 앱이 있으면 이름을 덧붙인다 (D9)
                        val together = kr.yeoreogae.AppGraph.repo.companions(s)
                        val rest = relativeTime(s.lastUsedAt) + if (together.isEmpty()) "" else " · " + stringResource(R.string.together_with, together.joinToString(", ") { it.displayName })
                        if (s.id in running) {
                            // 실행 중 (F4): 초록 글자로 앞에
                            val label = stringResource(R.string.home_running)
                            Text(
                                androidx.compose.ui.text.buildAnnotatedString {
                                    pushStyle(androidx.compose.ui.text.SpanStyle(color = RunningGreen, fontWeight = FontWeight.SemiBold))
                                    append("● "); append(label)
                                    pop()
                                    append(" · "); append(rest)
                                },
                                style = Yt.Caption, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        } else EllipsisText(rest, Yt.Caption)
                    }
                }
                if (s.locked) {
                    Icon(androidx.compose.material.icons.Icons.Outlined.Lock, stringResource(R.string.home_locked), tint = Yc.Hint, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                if (!s.notificationsEnabled) {
                    Icon(Icons.Rounded.NotificationsOff, stringResource(R.string.home_notifications_off), tint = Yc.Hint, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                (counts[s.id] ?: 0).takeIf { it > 0 }?.let { CountBadge(it); Spacer(Modifier.width(4.dp)) }
                if (selecting) {
                    Box(
                        Modifier.padding(10.dp).size(24.dp).clip(RoundedCornerShape(7.dp))
                            .background(if (checked) Yc.Brand else Color.Transparent)
                            .border(2.dp, if (checked) Yc.Brand else Yc.Hint, RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center,
                    ) { if (checked) Icon(Icons.Rounded.Check, null, tint = Yc.OnBrand, modifier = Modifier.size(16.dp)) }
                } else {
                    RoundIconButton(Icons.Rounded.MoreHoriz, stringResource(R.string.home_space_menu, s.displayName), { onMenu(s) }, size = 40.dp, tint = Yc.Sub)
                }
            }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
private fun CrashBanner(
    name: String,
    onReopen: (() -> Unit)?,
    onClearCache: (() -> Unit)?,
    onSendLog: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        Modifier.padding(horizontal = 20.dp).padding(bottom = 14.dp).fillMaxWidth().clip(Ys.Card)
            .background(Yc.Danger.copy(alpha = 0.10f)).padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 4.dp),
    ) {
        Icon(Icons.Rounded.WarningAmber, null, tint = Yc.Danger, modifier = Modifier.padding(top = 2.dp).size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.home_crash_title, name.josaKo("이", "가")), style = Yt.Body.copy(fontWeight = FontWeight.SemiBold))
            VSpace(2.dp)
            Text(stringResource(R.string.home_crash_message), style = Yt.Caption)
            VSpace(10.dp)
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                onReopen?.let { PillButton(stringResource(R.string.home_open), filled = true, onClick = it) }
                onClearCache?.let { PillButton(stringResource(R.string.home_clear_cache), onClick = it) }
                PillButton(stringResource(R.string.home_send_error_log), onClick = onSendLog)
            }
        }
        RoundIconButton(Icons.Rounded.Close, stringResource(R.string.home_close), onDismiss, size = 44.dp, tint = Yc.Sub)
    }
}

private fun notificationsOn(ctx: android.content.Context) =
    androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled()

/** 홈 위쪽의 알림 카드: 방금 만든 공간 '지금 열기', 알림 꺼짐 등 */
@Composable
private fun NoticeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    body: String?,
    action: String,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        Modifier.padding(horizontal = 20.dp).padding(bottom = 14.dp).fillMaxWidth().clip(Ys.Card)
            .background(Yc.Card).padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        // 글자를 크게 쓰면 버튼이 폭을 다 가져가 제목이 한 글자씩 세로로 깨지므로 버튼을 제목 아래로
        val big = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
        Column(Modifier.weight(1f)) {
            Text(title, style = Yt.Body.copy(fontWeight = FontWeight.SemiBold))
            if (body != null) { VSpace(2.dp); Text(body, style = Yt.Caption) }
            if (big) { VSpace(8.dp); PillButton(action, filled = true, onClick = onAction) }
        }
        if (!big) {
            Spacer(Modifier.width(8.dp))
            PillButton(action, filled = true, onClick = onAction)
        }
        RoundIconButton(Icons.Rounded.Close, stringResource(R.string.common_close), onDismiss, size = 44.dp, tint = Yc.Sub)
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit, onQuick: (String) -> Unit) {
    val ctx = LocalContext.current
    // 이 폰에 깔린, 공간에서 잘 되는 앱 (C5)
    val quick = remember { kr.yeoreogae.data.Compat.installedPopular(ctx, 4) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp).padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(R.drawable.ic_logo), null, Modifier.padding(vertical = 36.dp).size(76.dp))
        Text(stringResource(R.string.home_empty_title), style = Yt.Headline)
        VSpace(10.dp)
        Text(
            stringResource(R.string.home_empty_message),
            style = Yt.BodySub.copy(textAlign = TextAlign.Center),
        )
        VSpace(28.dp)
        if (quick.isNotEmpty()) {
            Text(stringResource(R.string.home_empty_quick), style = Yt.Caption, modifier = Modifier.padding(bottom = 10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                quick.forEach { (pkg, label) ->
                    Column(
                        Modifier.width(72.dp).clip(Ys.Row).clickable { onQuick(pkg) }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PackageIcon(pkg, 48.dp)
                        VSpace(6.dp)
                        Text(label, style = Yt.Caption, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
            VSpace(18.dp)
        }
        PrimaryButton(stringResource(R.string.home_create_space), Modifier.widthIn(max = 280.dp), icon = Icons.Rounded.Add, onClick = onAdd)
    }
}

@Composable
private fun BulkBar(enabled: Boolean, onPin: () -> Unit, onStop: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(64.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.8f)).clip(Ys.Pill).background(Yc.Ink),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        @Composable
        fun Action(label: String, color: Color, onClick: () -> Unit) {
            // 독일어·러시아어의 '홈 화면에 추가'는 세 줄이 되어 잘렸다 → 두 줄까지, 넘치면 글자를 줄임
            Box(Modifier.weight(1f).fillMaxSize().clickable(enabled = enabled, onClick = onClick).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.text.BasicText(
                    label,
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = 15.sp, lineHeight = 1.15.em, fontWeight = FontWeight.Bold,
                        color = if (enabled) color else color.copy(alpha = 0.4f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    ),
                    maxLines = 2,
                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 15.sp, stepSize = 0.5.sp),
                )
            }
        }
        Action(stringResource(R.string.home_add_to_home_screen), Yc.Bg, onPin)
        Action(stringResource(R.string.home_stop), Yc.Bg, onStop)
        Action(stringResource(R.string.home_delete), Color(0xFFFF7A7F), onDelete)
    }
}

@Composable
fun BusyDialog(message: String) {
    Dialog(onDismissRequest = {}) {
        Row(
            Modifier.clip(Ys.Card).background(Yc.Card).padding(horizontal = 28.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.size(26.dp), color = Yc.Brand, strokeWidth = 3.dp)
            Spacer(Modifier.width(18.dp))
            Text(message, style = Yt.Body)
        }
    }
}

/** 실행 중 표시 색 (F4) */
private val RunningGreen = Color(0xFF1FA463)
