package kr.yeoreogae.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import kr.yeoreogae.R
import kr.yeoreogae.data.Icons
import kr.yeoreogae.data.Space
import kr.yeoreogae.shortcut.ShortcutLaunchActivity
import kr.yeoreogae.ui.MainActivity

/**
 * 홈 화면 위젯: 최근에 연 공간 4개를 한 번에 (D6). 누르면 바로가기와 같은 길로 연다(잠금 확인 → 광고 → 열기).
 * 잠근 공간은 이름이 홈 화면에 보이지 않게 뺀다. 공간 목록이 바뀌면 AppGraph 가 [refresh]를 부른다.
 */
class RecentWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val spaces = runCatching { kr.yeoreogae.AppGraph.repo.spaces.value }.getOrDefault(emptyList())
        render(context, manager, ids, spaces)
    }

    companion object {
        private const val MAX = 4
        private val cells = intArrayOf(R.id.cell0, R.id.cell1, R.id.cell2, R.id.cell3)
        private val icons = intArrayOf(R.id.icon0, R.id.icon1, R.id.icon2, R.id.icon3)
        private val labels = intArrayOf(R.id.label0, R.id.label1, R.id.label2, R.id.label3)

        fun recent(spaces: List<Space>) = spaces.filter { (it.lastUsedAt ?: 0) > 0 && !it.locked }
            .sortedByDescending { it.lastUsedAt ?: 0 }.take(MAX)

        fun refresh(context: Context, spaces: List<Space>) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = runCatching { manager.getAppWidgetIds(ComponentName(context, RecentWidget::class.java)) }.getOrNull()
            if (ids == null || ids.isEmpty()) return
            render(context, manager, ids, spaces)
        }

        private fun render(context: Context, manager: AppWidgetManager, ids: IntArray, spaces: List<Space>) {
            val list = recent(spaces)
            val views = RemoteViews(context.packageName, R.layout.widget_recent)
            views.setViewVisibility(R.id.empty, if (list.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE)
            // 비어 있으면 누르면 여러개가 열린다
            views.setOnClickPendingIntent(
                R.id.empty,
                PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE),
            )
            for (i in 0 until MAX) {
                val s = list.getOrNull(i)
                if (s == null) { views.setViewVisibility(cells[i], android.view.View.GONE); continue }
                views.setViewVisibility(cells[i], android.view.View.VISIBLE)
                runCatching { views.setImageViewBitmap(icons[i], Icons.badgedIcon(context, s, 132)) }
                views.setTextViewText(labels[i], s.displayName)
                views.setContentDescription(cells[i], s.displayName)
                val open = Intent(context, ShortcutLaunchActivity::class.java)
                    .setAction(ShortcutLaunchActivity.ACTION)
                    // 공간마다 다른 PendingIntent 가 되게
                    .setData(Uri.parse("yeoreogae://space/${s.id}"))
                    .putExtra(ShortcutLaunchActivity.EXTRA_SPACE_ID, s.id)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                views.setOnClickPendingIntent(
                    cells[i],
                    PendingIntent.getActivity(context, s.id.toInt(), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
                )
            }
            runCatching { manager.updateAppWidget(ids, views) }
        }
    }
}
