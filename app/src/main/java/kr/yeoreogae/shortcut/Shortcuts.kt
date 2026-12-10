package kr.yeoreogae.shortcut

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import kr.yeoreogae.R
import kr.yeoreogae.data.Icons
import kr.yeoreogae.data.Space

/** 홈 화면 바로가기: 누르면 해당 공간이 바로 열린다 */
object Shortcuts {
    private fun id(space: Space) = "space_${space.id}"

    private fun build(context: Context, space: Space, rank: Int = 0): ShortcutInfoCompat {
        val intent = Intent(context, ShortcutLaunchActivity::class.java)
            .setAction(ShortcutLaunchActivity.ACTION)
            .putExtra(ShortcutLaunchActivity.EXTRA_SPACE_ID, space.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return ShortcutInfoCompat.Builder(context, id(space))
            .setShortLabel(space.displayName)
            .setLongLabel(space.displayName)
            .setIcon(IconCompat.createWithBitmap(Icons.badgedIcon(context, space)))
            .setIntent(intent)
            .setRank(rank)
            .build()
    }

    fun isSupported(context: Context) = ShortcutManagerCompat.isRequestPinShortcutSupported(context)

    /** @return 런처에 요청을 보냈으면 true */
    fun pin(context: Context, space: Space): Boolean {
        if (!isSupported(context)) return false
        return ShortcutManagerCompat.requestPinShortcut(context, build(context, space), null)
    }

    /** 런처 아이콘을 길게 누르면 나오는 최근 공간 수 (D1) */
    private const val RECENT_MAX = 4

    /**
     * 런처 아이콘 길게 누르기 메뉴: 최근에 연 공간 [RECENT_MAX]개 (D1).
     * 잠근 공간은 이름이 런처에 보이지 않게 뺀다. 고정 바로가기와 같은 id 라 이름·아이콘이 같이 바뀐다.
     */
    fun setRecent(context: Context, spaces: List<Space>) {
        runCatching {
            val max = minOf(RECENT_MAX, ShortcutManagerCompat.getMaxShortcutCountPerActivity(context))
            val recent = spaces.filter { (it.lastUsedAt ?: 0) > 0 && !it.locked }
                .sortedByDescending { it.lastUsedAt ?: 0 }.take(max)
            val list = recent.mapIndexed { i, sp -> build(context, sp, i) }
            ShortcutManagerCompat.setDynamicShortcuts(context, list)
        }
    }

    fun update(context: Context, space: Space) {
        runCatching {
            val existing = ShortcutManagerCompat.getShortcuts(
                context, ShortcutManagerCompat.FLAG_MATCH_PINNED or ShortcutManagerCompat.FLAG_MATCH_DYNAMIC,
            )
            if (existing.any { it.id == id(space) }) {
                ShortcutManagerCompat.updateShortcuts(context, listOf(build(context, space)))
            }
        }
    }

    fun remove(context: Context, space: Space) {
        runCatching {
            ShortcutManagerCompat.disableShortcuts(context, listOf(id(space)), context.getString(R.string.shortcut_space_deleted))
            ShortcutManagerCompat.removeLongLivedShortcuts(context, listOf(id(space)))
        }
    }
}
