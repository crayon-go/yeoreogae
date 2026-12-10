package kr.yeoreogae.link

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 공유받은 파일을 공간 안 앱에 넘길 때 쓰는 주소 (cache/share/ 아래만) */
class ShareFileProvider : FileProvider()

/**
 * 공유받은 사진·파일을 공간에 넘긴다 (D7).
 * 보낸 앱이 준 읽기 권한은 공유를 받은 창(LinkOpenActivity)이 닫히면 사라질 수 있어,
 * 먼저 우리 캐시에 복사한 뒤 우리 주소(ShareFileProvider)로 넘긴다. 공간 앱은 같은 uid 라 그대로 읽는다.
 */
object SharedFiles {
    /** 한 번에 넘기는 크기 한도 (영상 몇 개 정도) */
    const val MAX_BYTES = 300L * 1024 * 1024
    private const val KEEP_MS = 24 * 60 * 60 * 1000L

    sealed interface Result {
        data class Ok(val uris: List<Uri>) : Result
        data object TooBig : Result
        data object Failed : Result
    }

    fun authority(c: Context) = c.packageName + ".share"

    private fun root(c: Context) = File(c.cacheDir, "share")

    suspend fun copy(c: Context, uris: List<Uri>): Result = withContext(Dispatchers.IO) {
        cleanup(c)
        // 폴더 이름은 무작위: 다른 공간 앱이 주소를 짐작해 남의 공유 파일을 읽지 못하게
        val dir = File(root(c), java.util.UUID.randomUUID().toString()).apply { mkdirs() }
        var total = 0L
        val out = ArrayList<Uri>()
        try {
            for ((i, u) in uris.withIndex()) {
                // 우리 앱 안의 파일을 가리키는 주소(file:// 이나 우리 프로바이더)는 받지 않는다: 남의 앱이 공간 파일을 빼내는 데 쓰지 못하게
                if (u.scheme != "content" || u.authority?.startsWith(c.packageName) == true) {
                    android.util.Log.w("SharedFiles", "refused ${u.scheme}://${u.authority}")
                    return@withContext Result.Failed
                }
                val name = safeName(displayName(c, u) ?: "file_$i", i)
                val f = File(dir, name)
                val input = c.contentResolver.openInputStream(u) ?: return@withContext Result.Failed
                input.use { ins ->
                    f.outputStream().use { os ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = ins.read(buf)
                            if (n < 0) break
                            total += n
                            if (total > MAX_BYTES) return@withContext Result.TooBig
                            os.write(buf, 0, n)
                        }
                    }
                }
                out += FileProvider.getUriForFile(c, authority(c), f)
            }
            Result.Ok(out)
        } catch (e: Exception) {
            android.util.Log.w("SharedFiles", "copy failed: ${e.javaClass.simpleName}: ${e.message}")
            Result.Failed
        } finally {
            if (out.size != uris.size) dir.deleteRecursively()
        }
    }

    private fun displayName(c: Context, u: Uri): String? = runCatching {
        c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull()

    /** 경로 문자 등을 빼고, 같은 이름이 겹치지 않게 앞에 번호 */
    private fun safeName(name: String, i: Int): String {
        val clean = name.substringAfterLast('/').replace(Regex("[\\\\:*?\"<>|\\u0000-\\u001f]"), "_").trim().take(120)
        return "${i + 1}_" + clean.ifEmpty { "file" }.trimStart('.')
    }

    /** 하루 지난 복사본은 지운다 (공간 앱이 이미 가져갔을 때) */
    private fun cleanup(c: Context) {
        val now = System.currentTimeMillis()
        root(c).listFiles()?.forEach { d ->
            if (now - d.lastModified() > KEEP_MS) d.deleteRecursively()
        }
    }
}
