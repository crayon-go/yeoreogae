package kr.yeoreogae.support

import android.content.ClipData
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kr.yeoreogae.BuildConfig
import kr.yeoreogae.R
import kr.yeoreogae.link.LinkOpenActivity

/**
 * "오류 기록 보내기": 여러개(와 공간들)의 최근 로그를 파일로 만든다.
 * 사용자가 공유하거나 저장할 때만 기기 밖으로 나간다. 이메일·전화번호·토큰은 [Redact]로 가린다.
 */
object ErrorLog {
    /** 기록 파일이 너무 커지지 않게 (메신저로 보내기 쉽게) */
    private const val MAX_LOG_LINES = 15000
    private const val MAX_CRASH_FILES = 10

    suspend fun buildFile(context: Context): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "logs").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "yeoreogae-log-${System.currentTimeMillis()}.txt")
            file.bufferedWriter().use { w ->
                w.appendLine("Yeoreogae ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                w.appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                w.appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                w.appendLine()
                // 공간 안 앱이 비정상 종료된 기록 (엔진이 파일로 남긴 것)
                val crashes = (listOf("space_crashes", "crash_logs")).flatMap { name ->
                    File(context.filesDir, name).listFiles().orEmpty().toList()
                }.sortedByDescending { it.lastModified() }.take(MAX_CRASH_FILES)
                w.appendLine("===== Space crash logs (${crashes.size}) =====")
                crashes.forEach { f ->
                    w.appendLine("----- ${f.parentFile?.name}/${f.name} -----")
                    runCatching { w.appendLine(Redact.text(f.readText().take(20_000))) }
                }
                w.appendLine()
                pushRegistrations(context, w)
                w.appendLine()
                w.appendLine("===== Logcat (last ${MAX_LOG_LINES} lines) =====")
                val p = ProcessBuilder("logcat", "-d", "-v", "threadtime", "-t", MAX_LOG_LINES.toString())
                    .redirectErrorStream(true).start()
                p.inputStream.bufferedReader().useLines { lines -> lines.forEach { w.appendLine(Redact.line(it)) } }
                p.waitFor()
            }
            file
        }.getOrNull()
    }

    /**
     * 공간 앱마다 푸시(FCM)를 어느 보낸 사람 번호로 등록했는지 (엔진 PushRelayReceiver 가 이 표시로 공간을 찾는다).
     * '보냈는데 0개 공간에 전달' 이 나올 때 어느 앱이 다른 곳에 등록을 저장하는지 보려고. 토큰은 적지 않고 번호만.
     */
    private fun pushRegistrations(context: Context, w: java.io.Writer) {
        val users = File(context.dataDir, "blackbox/data/user").listFiles().orEmpty().sortedBy { it.name }
        val sender = Regex("\\|T\\|(\\d+)\\|")
        w.appendLine("===== Push registrations =====")
        users.forEach { u ->
            u.listFiles().orEmpty().sortedBy { it.name }.forEach { pkg ->
                val found = File(pkg, "shared_prefs").listFiles().orEmpty().mapNotNull { f ->
                    if (!f.isFile || f.length() > 512 * 1024) return@mapNotNull null
                    val ids = runCatching { sender.findAll(f.readText()).map { it.groupValues[1] }.toSortedSet() }.getOrNull()
                    if (ids.isNullOrEmpty()) null else "${f.name}: ${ids.joinToString(",")}"
                }
                if (found.isNotEmpty()) w.appendLine("space ${u.name} ${pkg.name} -> ${found.joinToString("; ")}")
            }
        }
    }

    /** 카카오톡·메일 등으로 공유하는 창 */
    fun shareIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.logs", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.errlog_email_subject))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(file.name, uri)
        return Intent.createChooser(send, context.getString(R.string.errlog_title))
            // 공유 목록에 여러개 자신("공간에서 열기")이 끼지 않게
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, LinkOpenActivity::class.java)))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    /** 휴대폰의 '다운로드' 폴더에 저장. @return 저장된 위치 설명, 실패하면 null */
    suspend fun saveToDownloads(context: Context, file: File): String? = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT < 29) return@runCatching null
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri: Uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@runCatching null
            try {
                checkNotNull(resolver.openOutputStream(uri)).use { out ->
                    file.inputStream().use { it.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                check(resolver.update(uri, values, null, null) == 1)
                context.getString(R.string.errlog_saved_path, file.name)
            } catch (e: Exception) {
                // 이번 저장 시도로 만든 미완성 항목만 정리한다.
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        }.getOrNull()
    }

    /** 예전 호출부 호환 */
    suspend fun buildShareIntent(context: Context): Intent? = buildFile(context)?.let { shareIntent(context, it) }
}
