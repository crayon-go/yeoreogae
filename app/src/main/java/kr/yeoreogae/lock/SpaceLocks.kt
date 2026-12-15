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

    private const val GRANTS = "space_unlock_grants"
    /** 여러개 화면에서 방금 본인 확인을 했으면 이 시간 안에 열린 공간은 다시 묻지 않는다 */
    const val GRANT_MS = 60_000L

    /** 메인 프로세스: [spaces]를 방금 확인했다고 적어 둔다 (공간 프로세스가 [grantedAt]로 읽음) */
    fun grant(context: Context, spaces: List<Space>) = runCatching {
        val f = File(context.filesDir, GRANTS)
        val now = android.os.SystemClock.elapsedRealtime()
        val keep = readGrants(f).filterValues { now - it in 0 until GRANT_MS }.toMutableMap()
        spaces.forEach { keep[key(it.userId, it.packageName)] = now }
        val tmp = File(f.parentFile, "$GRANTS.tmp")
        tmp.writeText(keep.entries.joinToString("\n") { "${it.key}=${it.value}" })
        tmp.renameTo(f)
    }

    /** 공간 프로세스: [lockFile] 옆의 확인 기록에서 [key]를 [GRANT_MS] 안에 확인한 시각 (없으면 null) (elapsedRealtime 은 기기 공통) */
    fun grantedAt(lockFile: File, key: String): Long? {
        val at = readGrants(File(lockFile.parentFile, GRANTS))[key] ?: return null
        return at.takeIf { android.os.SystemClock.elapsedRealtime() - it in 0 until GRANT_MS }
    }

    private fun readGrants(f: File): Map<String, Long> = runCatching {
        if (!f.exists()) emptyMap() else f.readLines().mapNotNull { line ->
            val i = line.lastIndexOf('='); if (i <= 0) null else line.substring(0, i) to (line.substring(i + 1).toLongOrNull() ?: return@mapNotNull null)
        }.toMap()
    }.getOrDefault(emptyMap())

    private const val GRACE = "space_lock_grace"
    /** 기본: 공간을 벗어났다가 30초 안에 돌아오면 다시 묻지 않음 (공유 창·카메라에 잠깐 다녀온 경우) */
    const val DEFAULT_GRACE_MS = 30_000L

    /** 메인 프로세스: '다시 잠그기' 시간 (D4). 공간 프로세스가 [readGrace]로 읽는다 */
    fun writeGrace(context: Context, ms: Long) = runCatching { File(context.filesDir, GRACE).writeText(ms.toString()) }

    fun readGrace(lockFile: File): Long =
        runCatching { File(lockFile.parentFile, GRACE).readText().trim().toLong() }.getOrDefault(DEFAULT_GRACE_MS)

    fun read(f: File): Set<String> =
        runCatching { if (f.exists()) f.readLines().map { it.trim() }.filter { it.isNotEmpty() }.toSet() else emptySet() }
            .getOrDefault(emptySet())
}
