package kr.yeoreogae.data

import android.content.Context
import java.io.File

/** 공간 안 앱이 비정상 종료된 기록 (엔진 CrashMonitor 가 files/space_crashes 에 남김) */
data class SpaceCrash(val time: Long, val userId: Int, val packageName: String, val detail: String)

object SpaceCrashes {
    private fun dir(context: Context) = File(context.filesDir, "space_crashes")

    /** [since] 이후에 생긴 기록, 최신순 */
    fun since(context: Context, since: Long): List<SpaceCrash> =
        dir(context).listFiles().orEmpty().mapNotNull { f ->
            val parts = f.nameWithoutExtension.split("_", limit = 3)
            val time = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
            val user = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            val pkg = parts.getOrNull(2)?.takeIf { it.isNotEmpty() && it != "null" } ?: return@mapNotNull null
            if (time <= since) null else SpaceCrash(time, user, pkg, runCatching { f.readText() }.getOrDefault(""))
        }.sortedByDescending { it.time }

    /** 오래된 기록 정리 (최근 20개만 남김) */
    fun prune(context: Context) {
        dir(context).listFiles()?.sortedByDescending { it.lastModified() }?.drop(20)?.forEach { it.delete() }
    }
}
