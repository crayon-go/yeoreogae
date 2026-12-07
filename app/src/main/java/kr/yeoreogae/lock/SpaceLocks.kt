package kr.yeoreogae.lock

import android.content.Context
import java.io.File
import kr.yeoreogae.data.Space

/**
 * 잠근 공간 목록. 메인 프로세스가 쓰고, 공간 프로세스(SpaceLockGuard)가 읽는다.
 * 프로세스가 달라 SharedPreferences 대신 작은 파일 하나를 쓴다. 한 줄에 "userId:패키지".
 */
object SpaceLocks {
    private const val FILE = "space_locks"

    fun file(dataDir: String) = File(dataDir, "files/$FILE")

    fun key(userId: Int, packageName: String) = "$userId:$packageName"

    fun write(context: Context, spaces: List<Space>) = runCatching {
        val f = File(context.filesDir, FILE)
        val body = spaces.filter { it.locked }.joinToString("\n") { key(it.userId, it.packageName) }
        val tmp = File(f.parentFile, "$FILE.tmp")
        tmp.writeText(body)
        tmp.renameTo(f)
    }

    fun read(f: File): Set<String> =
        runCatching { if (f.exists()) f.readLines().map { it.trim() }.filter { it.isNotEmpty() }.toSet() else emptySet() }
            .getOrDefault(emptySet())
}
