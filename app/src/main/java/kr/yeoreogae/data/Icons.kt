package kr.yeoreogae.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import java.io.File
import kotlin.math.min

/** 앱 아이콘·사용자 지정 아이콘 비트맵 캐시 */
object Icons {
    private val cache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun appIcon(context: Context, packageName: String, sizePx: Int = 192): Bitmap? {
        val key = "app:$packageName:$sizePx"
        cache.get(key)?.let { return it }
        return runCatching {
            context.packageManager.getApplicationIcon(packageName).toBitmap(sizePx, sizePx)
        }.getOrNull()?.also { cache.put(key, it) }
    }

    fun spaceIcon(context: Context, space: Space, sizePx: Int = 192): Bitmap? {
        space.customIconPath?.let { path ->
            val key = "file:$path:${File(path).lastModified()}"
            cache.get(key)?.let { return it }
            BitmapFactory.decodeFile(path)?.let { bmp ->
                val scaled = Bitmap.createScaledBitmap(bmp, sizePx, sizePx, true)
                cache.put(key, scaled)
                return scaled
            }
        }
        return appIcon(context, space.packageName, sizePx)
    }

    fun invalidate(path: String?) {
        if (path == null) return
        cache.snapshot().keys.filter { it.startsWith("file:$path") }.forEach { cache.remove(it) }
    }

    /** 갤러리에서 고른 이미지를 정사각형으로 잘라 앱 내부에 저장 */
    fun saveCustomIcon(context: Context, spaceId: Long, uri: Uri): String? = runCatching {
        val src = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: return null
        val side = min(src.width, src.height)
        val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val out = Bitmap.createScaledBitmap(square, 256, 256, true)
        val dir = File(context.filesDir, "icons").apply { mkdirs() }
        // 파일 이름을 매번 바꿔서 화면의 아이콘 캐시가 새로 고쳐지게 한다
        val file = File(dir, "space_${spaceId}_${System.currentTimeMillis()}.png")
        file.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        invalidate(file.absolutePath)
        file.absolutePath
    }.getOrNull()

    /** 백업에서 되돌린 아이콘(PNG 바이트)을 저장 (D8). 너무 크거나 그림이 아니면 null */
    fun saveIconBytes(context: Context, spaceId: Long, bytes: ByteArray): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth !in 1..4096 || bounds.outHeight !in 1..4096) return null
        val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val side = min(src.width, src.height)
        val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val out = Bitmap.createScaledBitmap(square, 256, 256, true)
        val dir = File(context.filesDir, "icons").apply { mkdirs() }
        val file = File(dir, "space_${spaceId}_${System.currentTimeMillis()}.png")
        file.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        invalidate(file.absolutePath)
        file.absolutePath
    }.getOrNull()

    /** 홈 화면 바로가기용: 아이콘 + 왼쪽 아래 번호 배지 */
    fun badgedIcon(context: Context, space: Space, sizePx: Int = 192): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val inset = (sizePx * 0.04f)
        spaceIcon(context, space, sizePx)?.let {
            val iconSize = (sizePx - inset * 2).toInt()
            c.drawBitmap(Bitmap.createScaledBitmap(it, iconSize, iconSize, true), inset, inset, null)
        }
        val r = sizePx * 0.2f
        // 런처가 오른쪽 아래에 '여러개' 배지를 붙이므로 번호는 왼쪽 아래에 둔다
        val cx = r + inset * 0.3f
        val cy = sizePx - r - inset * 0.3f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.WHITE
        c.drawCircle(cx, cy, r, p)
        p.color = kr.yeoreogae.ui.theme.SpaceColors.argb(space.colorTag, space.number)
        c.drawCircle(cx, cy, r * 0.84f, p)
        p.color = Color.WHITE
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.DEFAULT_BOLD
        val label = space.number.toString()
        p.textSize = r * if (label.length > 1) 0.95f else 1.15f
        val fm = p.fontMetrics
        c.drawText(label, cx, cy - (fm.ascent + fm.descent) / 2, p)
        return out
    }
}
