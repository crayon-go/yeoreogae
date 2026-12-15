package kr.yeoreogae.link

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.Add
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R
import kr.yeoreogae.data.Space
import kr.yeoreogae.engine.SpaceEngine
import kr.yeoreogae.ui.common.EllipsisText
import kr.yeoreogae.ui.common.SpaceIcon
import kr.yeoreogae.ui.common.VSpace
import kr.yeoreogae.ui.theme.Yc
import kr.yeoreogae.ui.theme.Ys
import kr.yeoreogae.ui.theme.Yt
import kr.yeoreogae.ui.theme.YeoreogaeTheme

/**
 * 공유받은 링크·텍스트·파일을 원하는 공간에서 연다.
 * - "다음으로 열기"에서 여러개를 고른 경우: ACTION_VIEW (http/https)
 * - 공유 메뉴에서 여러개를 고른 경우: ACTION_SEND (text/plain), 사진·파일은 ACTION_SEND / SEND_MULTIPLE (D7)
 * - 링크 규칙(LinkRules)이 있는 주소는 고르는 창 없이 바로 그 공간에서 연다 (D7)
 */
class LinkOpenActivity : ComponentActivity() {
    private companion object { const val MAX_FILES = 50 }

    private sealed interface Payload {
        data class Link(val uri: Uri) : Payload
        data class Text(val text: String) : Payload
        /** 공유받은 사진·파일. type 은 보낸 앱이 준 MIME (image/jpeg, image/\*, \*\/\* …) */
        data class Files(val uris: List<Uri>, val type: String, val text: String?) : Payload
    }

    @Suppress("DEPRECATION")
    private fun streams(intent: Intent): List<Uri> = when (intent.action) {
        Intent.ACTION_SEND -> listOfNotNull(intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        Intent.ACTION_SEND_MULTIPLE -> intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty().filterNotNull()
        else -> emptyList()
    }.take(MAX_FILES)

    private fun parse(intent: Intent): Payload? = when (intent.action) {
        // 웹 주소만 (Android 12 이하에서는 다른 앱이 직접 지정해 다른 형식의 주소를 보낼 수 있어서)
        Intent.ACTION_VIEW -> intent.data?.takeIf { it.scheme.equals("http", true) || it.scheme.equals("https", true) }?.let { Payload.Link(it) }
        Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> streams(intent).takeIf { it.isNotEmpty() }?.let {
            Payload.Files(it, intent.type ?: "*/*", intent.getStringExtra(Intent.EXTRA_TEXT))
        } ?: if (intent.action != Intent.ACTION_SEND) null else intent.getStringExtra(Intent.EXTRA_TEXT)?.let { text ->
            val m = Patterns.WEB_URL.matcher(text)
            if (m.find() && text.trim() == m.group()) Payload.Link(Uri.parse(normalize(m.group())))
            else Payload.Text(text)
        }
        else -> null
    }

    private fun normalize(url: String) = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"

    /** files: 공간에 넘길 우리 쪽 복사본 주소. 없으면(받을 수 있는지 볼 때) 파일 없이 종류만 */
    private fun targetIntent(p: Payload, pkg: String, files: List<Uri> = emptyList()): Intent = when (p) {
        is Payload.Link -> Intent(Intent.ACTION_VIEW, p.uri).addCategory(Intent.CATEGORY_BROWSABLE)
        is Payload.Text -> Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, p.text)
        is Payload.Files -> {
            val many = p.uris.size > 1
            Intent(if (many) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND).setType(p.type).apply {
                p.text?.let { putExtra(Intent.EXTRA_TEXT, it) }
                if (files.isNotEmpty()) {
                    if (many) putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(files)) else putExtra(Intent.EXTRA_STREAM, files[0])
                    clipData = android.content.ClipData.newRawUri(null, files[0]).also { c -> files.drop(1).forEach { c.addItem(android.content.ClipData.Item(it)) } }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }
    }.setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** 원본 앱이 이 링크/텍스트를 받을 수 있는지 (공간 안의 앱도 같은 구성요소를 가짐) */
    private fun canHandle(p: Payload, pkg: String): Boolean =
        runCatching { packageManager.queryIntentActivities(targetIntent(p, pkg), 0).isNotEmpty() }.getOrDefault(false)

    /**
     * 공간 안의 앱이 연 링크(예: 로그인 페이지)는 '여러개'가 보낸 것으로 보인다.
     * 이 경우 공간 선택 창을 띄우지 말고, 원래대로 기기의 브라우저 등 다른 앱에 넘긴다.
     */
    private fun forwardIfFromSpace(): Boolean {
        // 실제로 연 쪽이 여러개(같은 uid)인지. Android 14+ 는 위조할 수 없는 실제 호출 uid 로,
        // 그 아래는 referrer 로 (referrer 는 다른 앱이 꾸밀 수 있으므로 아래에서 링크만 골라 새로 만든다)
        val fromSelf = if (android.os.Build.VERSION.SDK_INT >= 34) launchedFromUid == android.os.Process.myUid()
        else referrer?.host == packageName
        if (!fromSelf) return false
        // 받은 인텐트를 그대로 넘기지 않는다 (selector·EXTRA_STREAM·권한 플래그로 공간 파일이 새어 나갈 수 있음)
        val src = intent
        val out = Intent(src.action).apply {
            if (src.data != null) setDataAndType(src.data, src.type) else src.type?.let { type = it }
            src.categories?.filter { it == Intent.CATEGORY_BROWSABLE }?.forEach { addCategory(it) }
            src.getStringExtra(Intent.EXTRA_TEXT)?.let { putExtra(Intent.EXTRA_TEXT, it) }
            src.getStringExtra(Intent.EXTRA_SUBJECT)?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val others = packageManager.queryIntentActivities(out, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            .filter { it.activityInfo.packageName != packageName }
        runCatching {
            if (others.size == 1) {
                startActivity(out.setClassName(others[0].activityInfo.packageName, others[0].activityInfo.name))
            } else {
                val chooser = Intent.createChooser(out, null).putExtra(
                    Intent.EXTRA_EXCLUDE_COMPONENTS,
                    arrayOf(android.content.ComponentName(this, LinkOpenActivity::class.java)),
                )
                startActivity(chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }.onFailure { Toast.makeText(this, getString(R.string.link_no_app), Toast.LENGTH_SHORT).show() }
        finish()
        return true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (forwardIfFromSpace()) return
        val payload = parse(intent)
        if (payload == null) { finish(); return }
        val all = AppGraph.repo.spaces.value
        val spaces = all.filter { canHandle(payload, it.packageName) }
        // 링크 규칙: 이 주소는 항상 정해 둔 공간에서 (그 공간이 없어졌거나 못 열면 평소처럼 고르기)
        val host = (payload as? Payload.Link)?.uri?.let { LinkRules.hostOf(it) }
        if (payload is Payload.Link) {
            val ruled = LinkRules.find(this, payload.uri)?.let { id -> spaces.firstOrNull { it.id == id } }
            if (ruled != null) {
                // 잠근 공간의 이름은 확인 전에 보이지 않게
                if (!ruled.locked) Toast.makeText(this, getString(R.string.link_rule_opened, ruled.displayName), Toast.LENGTH_SHORT).show()
                pick(payload, ruled, quiet = true)
                return
            }
        }
        // 여러개 잠금을 켰으면 공간 목록을 보이기 전에 확인 (취소하면 닫기)
        kr.yeoreogae.lock.AppLock.confirm(this) { ok -> if (ok) showPicker(payload, spaces, host) else finish() }
    }

    // 고르기 창을 떠난 시각도 여러개 화면과 같이 '다시 잠그기' 시간에 센다
    override fun onStop() {
        super.onStop()
        kr.yeoreogae.lock.AppLock.onStop(this)
    }

    private fun showPicker(payload: Payload, spaces: List<Space>, host: String?) {
        val subtitle = when (payload) {
            is Payload.Link -> payload.uri.toString()
            is Payload.Text -> payload.text
            is Payload.Files -> {
                val n = payload.uris.size
                if (payload.type.startsWith("image/")) resources.getQuantityString(R.plurals.share_photos, n, n)
                else resources.getQuantityString(R.plurals.share_files, n, n)
            }
        }
        // 열 수 있는 공간이 없으면: 이 링크를 받을 수 있는 설치된 앱으로 공간을 만들어 바로 연다 (C7)
        val candidates = if (spaces.isEmpty()) candidates(payload) else emptyList()
        setContent {
            YeoreogaeTheme {
                var creating by remember { mutableStateOf(false) }
                var always by remember { mutableStateOf(false) }
                Picker(
                    subtitle = subtitle,
                    spaces = spaces,
                    candidates = candidates,
                    creating = creating || preparing.value,
                    ruleHost = host?.takeIf { spaces.isNotEmpty() },
                    always = always,
                    onAlways = { always = it },
                    onPick = { space ->
                        if (always && host != null) LinkRules.set(this, host, space.id)
                        pick(payload, space)
                    },
                    onCreate = { pkg ->
                        if (!creating) {
                            creating = true
                            lifecycleScope.launch {
                                val r = AppGraph.repo.create(pkg, 1)
                                val made = r.created.firstOrNull()
                                if (made == null) {
                                    creating = false
                                    Toast.makeText(applicationContext, getString(R.string.add_create_failed, r.error ?: ""), Toast.LENGTH_LONG).show()
                                } else {
                                    // 여기서 바로 여니 홈의 '지금 열기' 카드는 띄우지 않는다
                                    AppGraph.repo.consumeJustCreated()
                                    open(payload, made)
                                }
                            }
                        }
                    },
                    onDismiss = { finish() },
                )
            }
        }
    }

    /** 파일을 복사하는 동안 고르기 창에 '준비 중' 표시 */
    private val preparing = mutableStateOf(false)

    /** 잠근 공간은 본인 확인 먼저, 그다음 Play 빌드는 전면 광고를 보고 나서 연다 */
    /** quiet: 고르기 창 없이 바로 여는 경우(링크 규칙). 본인 확인을 취소하면 보이지 않는 창이 남지 않게 닫는다 */
    private fun pick(p: Payload, space: Space, quiet: Boolean = false) {
        kr.yeoreogae.lock.LockGate.confirmOpen(this, space, cancel = { if (quiet) finish() }) {
            // 링크 규칙으로 바로 여는 경우는 다른 앱에서 넘어오는 순간이라, 앱을 켤 때 허용되는 앱 오프닝 광고로 (전면 광고는 정책상 안 됨)
            val started = if (quiet) kr.yeoreogae.ads.Ads.beforeShortcutOpen(this, space.id) { open(p, space) }
            else kr.yeoreogae.ads.Ads.beforeOpen(this, space.id) { open(p, space) }
            if (!started && quiet) finish()
        }
    }

    /** 이 링크/텍스트를 받을 수 있는 설치된 앱 (공간에서 잘 되는 앱 먼저, 최대 4개) */
    private fun candidates(p: Payload): List<Pair<String, String>> = runCatching {
        val probe = targetIntent(p, packageName).setPackage(null)
        packageManager.queryIntentActivities(probe, 0).map { it.activityInfo.packageName }.distinct()
            .filter { it != packageName }
            .mapNotNull { pkg -> kr.yeoreogae.data.InstalledApps.label(this, pkg)?.let { pkg to it } }
            .sortedBy { if (kr.yeoreogae.data.Compat.of(it.first) == kr.yeoreogae.data.Compat.Status.OK) 0 else 1 }
            .filter { kr.yeoreogae.data.Compat.of(it.first) != kr.yeoreogae.data.Compat.Status.BLOCKED }
            .take(4)
    }.getOrDefault(emptyList())

    private fun open(p: Payload, space: Space) {
        val app = applicationContext
        lifecycleScope.launch {
            // 사진·파일은 먼저 우리 캐시로 복사 (보낸 앱의 읽기 권한은 이 창이 닫히면 없어질 수 있다)
            val files = if (p is Payload.Files) {
                preparing.value = true
                val r = SharedFiles.copy(app, p.uris)
                preparing.value = false
                when (r) {
                    is SharedFiles.Result.Ok -> r.uris
                    SharedFiles.Result.TooBig -> {
                        Toast.makeText(app, getString(R.string.share_too_big, android.text.format.Formatter.formatShortFileSize(app, SharedFiles.MAX_BYTES)), Toast.LENGTH_LONG).show()
                        finish(); return@launch
                    }
                    SharedFiles.Result.Failed -> {
                        Toast.makeText(app, getString(R.string.share_failed), Toast.LENGTH_LONG).show()
                        finish(); return@launch
                    }
                }
            } else emptyList()
            // 엔진은 암시적 인텐트를 잘 못 찾으므로, 원본 앱 기준으로 받을 화면을 직접 골라 지정한다
            val intent = targetIntent(p, space.packageName, files)
            runCatching { packageManager.queryIntentActivities(intent, 0).firstOrNull() }.getOrNull()?.activityInfo?.let {
                intent.setClassName(it.packageName, it.name)
            }
            val r = SpaceEngine.startActivity(intent, space.userId)
            if (r is SpaceEngine.Result.Fail) Toast.makeText(app, r.message, Toast.LENGTH_LONG).show()
            else AppGraph.repo.markUsed(space)
            finish()
        }
    }
}

@Composable
private fun Picker(
    subtitle: String,
    spaces: List<Space>,
    candidates: List<Pair<String, String>>,
    creating: Boolean,
    ruleHost: String?,
    always: Boolean,
    onAlways: (Boolean) -> Unit,
    onPick: (Space) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        Modifier.fillMaxSize().background(Yc.Scrim).clickable(
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
            onClick = onDismiss,
        ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().clip(Ys.Sheet).background(Yc.Card)
                .clickable(enabled = false) {}
                .navigationBarsPadding().padding(horizontal = 24.dp, vertical = 24.dp),
        ) {
            Text(stringResource(R.string.link_pick_title), style = Yt.Title)
            VSpace(6.dp)
            EllipsisText(subtitle, Yt.Caption.copy(fontSize = 14.sp))
            VSpace(18.dp)
            if (spaces.isEmpty()) {
                Text(stringResource(R.string.link_no_space), style = Yt.BodySub)
                VSpace(12.dp)
                if (creating) Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), color = Yc.Brand, strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.home_busy_creating), style = Yt.Body)
                } else if (candidates.isNotEmpty()) {
                    Text(stringResource(R.string.link_create_title), style = Yt.Caption)
                    VSpace(4.dp)
                    candidates.forEach { (pkg, label) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onCreate(pkg) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            kr.yeoreogae.ui.common.PackageIcon(pkg, 40.dp)
                            Spacer(Modifier.width(14.dp))
                            EllipsisText(label, Yt.Body.copy(fontWeight = FontWeight.SemiBold), Modifier.weight(1f))
                            Icon(androidx.compose.material.icons.Icons.Rounded.Add, null, tint = Yc.Brand, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            } else if (creating) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), color = Yc.Brand, strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.share_preparing), style = Yt.Body)
                }
            } else {
                // 링크 규칙 켜기: 고른 공간을 이 주소의 기본으로 (D7)
                if (ruleHost != null) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .toggleable(always, role = androidx.compose.ui.semantics.Role.Checkbox, onValueChange = onAlways)
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Checkbox(
                            always, null,
                            colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = Yc.Brand, uncheckedColor = Yc.Sub),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.link_rule_always, ruleHost), style = Yt.Body, modifier = Modifier.weight(1f))
                    }
                    VSpace(6.dp)
                }
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(spaces, key = { it.id }) { s ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onPick(s) }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpaceIcon(s, 44.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                EllipsisText(s.displayName, Yt.Body.copy(fontWeight = FontWeight.SemiBold, fontSize = 17.sp))
                                EllipsisText(s.appLabel, Yt.Caption)
                            }
                        }
                    }
                }
            }
        }
    }
}
