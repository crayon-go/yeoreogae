package kr.yeoreogae.engine

import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

data class SpaceUsage(val total: Long, val cache: Long)

/** 파일 한 번 순회로 사용량과 실제 정리 대상 용량을 함께 계산한다. 링크는 따라가지 않는다. */
internal class SpaceFiles(data: File, deviceData: File, external: File) {
    private val roots = listOf(data, deviceData, external).map { it.toPath() }
    private val caches = listOf(data.resolve("cache"), data.resolve("code_cache"), external.resolve("cache"))
        .map { it.toPath() }

    fun measure(checkActive: () -> Unit = {}): SpaceUsage {
        var total = 0L
        var cache = 0L
        val visitor = object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                checkActive()
                return FileVisitResult.CONTINUE
            }

            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                checkActive()
                if (attrs.isRegularFile) {
                    total += attrs.size()
                    if (caches.any { file.startsWith(it) }) cache += attrs.size()
                }
                return FileVisitResult.CONTINUE
            }

            override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult {
                // 캐시 등은 측정 중에도 사라질 수 있다. 읽기 오류는 호출자에게 전파한다.
                if (exc !is NoSuchFileException) throw exc
                return FileVisitResult.CONTINUE
            }
        }
        roots.forEach { Files.walkFileTree(it, visitor) }
        return SpaceUsage(total, cache)
    }

    /** 캐시 폴더 자체는 남긴다. 일부만 지워졌을 때도 성공으로 보고하지 않는다. */
    fun clearCache() {
        for (root in caches) {
            if (Files.notExists(root, LinkOption.NOFOLLOW_LINKS)) continue
            if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) throw IOException("Invalid cache directory")
            Files.walkFileTree(root, object : SimpleFileVisitor<Path>() {
                override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                    Files.deleteIfExists(file)
                    return FileVisitResult.CONTINUE
                }

                override fun postVisitDirectory(dir: Path, exc: IOException?): FileVisitResult {
                    if (exc != null) throw exc
                    if (dir != root) Files.deleteIfExists(dir)
                    return FileVisitResult.CONTINUE
                }
            })
        }
    }
}
