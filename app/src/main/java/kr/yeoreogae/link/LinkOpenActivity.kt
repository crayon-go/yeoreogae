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
 * 공유받은 링크·텍스트를 원하는 공간에서 연다.
 * - "다음으로 열기"에서 여러개를 고른 경우: ACTION_VIEW (http/https)
 * - 공유 메뉴에서 여러개를 고른 경우: ACTION_SEND (text/plain)
 */
class LinkOpenActivity : ComponentActivity() {

    private sealed interface Payload {
        data class Link(val uri: Uri) : Payload
        data class Text(val text: String) : Payload
    }

    private fun parse(intent: Intent): Payload? = when (intent.action) {
        Intent.ACTION_VIEW -> intent.data?.let { Payload.Link(it) }
        Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.let { text ->
            val m = Patterns.WEB_URL.matcher(text)
            if (m.find() && text.trim() == m.group()) Payload.Link(Uri.parse(normalize(m.group())))
            else Payload.Text(text)
        }
        else -> null
    }

    private fun normalize(url: String) = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"

    private fun targetIntent(p: Payload, pkg: String): Intent = when (p) {
        is Payload.Link -> Intent(Intent.ACTION_VIEW, p.uri).addCategory(Intent.CATEGORY_BROWSABLE)
        is Payload.Text -> Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, p.text)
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
        val subtitle = when (payload) {
            is Payload.Link -> payload.uri.toString()
            is Payload.Text -> payload.text
        }
        // 열 수 있는 공간이 없으면: 이 링크를 받을 수 있는 설치된 앱으로 공간을 만들어 바로 연다 (C7)
        val candidates = if (spaces.isEmpty()) candidates(payload) else emptyList()
        setContent {
            YeoreogaeTheme {
                var creating by remember { mutableStateOf(false) }
                Picker(
                    subtitle = subtitle,
                    spaces = spaces,
                    candidates = candidates,
                    creating = creating,
                    // 잠근 공간은 본인 확인 먼저, 그다음 Play 빌드는 전면 광고를 보고 나서 연다
                    onPick = { space ->
                        kr.yeoreogae.lock.LockGate.confirmOpen(this, space) {
                            kr.yeoreogae.ads.Ads.beforeOpen(this, space.id) { open(payload, space) }
                        }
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
        // 엔진은 암시적 인텐트를 잘 못 찾으므로, 원본 앱 기준으로 받을 화면을 직접 골라 지정한다
        val intent = targetIntent(p, space.packageName)
        runCatching { packageManager.queryIntentActivities(intent, 0).firstOrNull() }.getOrNull()?.activityInfo?.let {
            intent.setClassName(it.packageName, it.name)
        }
        lifecycleScope.launch {
            val r = SpaceEngine.startActivity(intent, space.userId)
            if (r is SpaceEngine.Result.Fail) Toast.makeText(app, r.message, Toast.LENGTH_LONG).show()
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
            } else {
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
