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

    private fun build(context: Context, space: Space): ShortcutInfoCompat {
        val intent = Intent(context, ShortcutLaunchActivity::class.java)
            .setAction(ShortcutLaunchActivity.ACTION)
            .putExtra(ShortcutLaunchActivity.EXTRA_SPACE_ID, space.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return ShortcutInfoCompat.Builder(context, id(space))
            .setShortLabel(space.displayName)
            .setLongLabel(space.displayName)
            .setIcon(IconCompat.createWithBitmap(Icons.badgedIcon(context, space)))
            .setIntent(intent)
            .build()
    }

    fun isSupported(context: Context) = ShortcutManagerCompat.isRequestPinShortcutSupported(context)

    /** @return 런처에 요청을 보냈으면 true */
    fun pin(context: Context, space: Space): Boolean {
        if (!isSupported(context)) return false
        return ShortcutManagerCompat.requestPinShortcut(context, build(context, space), null)
    }

    fun update(context: Context, space: Space) {
        runCatching {
            val pinned = ShortcutManagerCompat.getShortcuts(context, ShortcutManagerCompat.FLAG_MATCH_PINNED)
            if (pinned.any { it.id == id(space) }) {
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
