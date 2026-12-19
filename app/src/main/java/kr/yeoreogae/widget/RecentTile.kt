package kr.yeoreogae.widget

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kr.yeoreogae.AppGraph
import kr.yeoreogae.R
import kr.yeoreogae.shortcut.ShortcutLaunchActivity
import kr.yeoreogae.ui.MainActivity

/**
 * 빠른 설정 타일 (D6): 마지막으로 연 공간을 바로 연다. 공간이 없으면 여러개를 연다.
 * 타일에 공간 이름을 보여 주되, 잠근 공간은 이름 대신 '여러개'.
 */
class RecentTile : TileService() {
    private fun last() = runCatching { AppGraph.repo.spaces.value }.getOrDefault(emptyList())
        .filter { (it.lastUsedAt ?: 0) > 0 }.maxByOrNull { it.lastUsedAt ?: 0 }

    override fun onStartListening() {
        val tile = qsTile ?: return
        val s = last()
        tile.label = getString(R.string.tile_label)
        tile.icon = android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_tile)
        if (Build.VERSION.SDK_INT >= 29) tile.subtitle = s?.takeIf { !it.locked }?.displayName
        tile.state = if (s != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onClick() {
        val s = last()
        val intent = if (s == null) Intent(this, MainActivity::class.java)
        else Intent(this, ShortcutLaunchActivity::class.java)
            .setAction(ShortcutLaunchActivity.ACTION)
            .setData(Uri.parse("yeoreogae://space/${s.id}"))
            .putExtra(ShortcutLaunchActivity.EXTRA_SPACE_ID, s.id)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 1, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            // PendingIntent 오버로드는 API 34부터 지원한다. 이전 버전만 이 분기를 쓴다.
            @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(intent)
        }
    }
}
