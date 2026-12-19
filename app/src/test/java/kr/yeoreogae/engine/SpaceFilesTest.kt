package kr.yeoreogae.engine

import java.io.File
import java.io.IOException
import java.util.concurrent.CancellationException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SpaceFilesTest {
    @get:Rule val folder = TemporaryFolder()

    private val data get() = File(folder.root, "internal")
    private val direct get() = File(folder.root, "device")
    private val external get() = File(folder.root, "external")
    private val files get() = SpaceFiles(data, direct, external)

    private fun sample(parent: File, name: String, bytes: Int): File =
        parent.resolve(name).apply {
            checkNotNull(parentFile).mkdirs()
            writeBytes(ByteArray(bytes))
        }

    @Test fun missingRootsAreEmpty() {
        assertEquals(SpaceUsage(0, 0), files.measure())
        files.clearCache()
        assertFalse(data.exists())
    }

    @Test fun totalAndCacheAgreeWithCleanup() {
        sample(data, "cache/images/file", 50)
        sample(data, "code_cache/dex", 100)
        sample(external, "cache/preview", 25)
        val keep = listOf(
            sample(data, "files/private", 10),
            sample(data, "cache_other/file", 20),
            sample(direct, "files/device", 30),
            sample(external, "files/photo", 40),
        )
        assertEquals(SpaceUsage(275, 175), files.measure())
        files.clearCache()
        files.clearCache()
        assertTrue(keep.all { it.isFile })
        assertTrue(data.resolve("cache").isDirectory)
        assertEquals(SpaceUsage(100, 0), files.measure())
    }

    @Test fun invalidCacheIsNotSilentlyCleared() {
        val file = sample(data, "cache", 45)
        assertThrows(IOException::class.java) { files.clearCache() }
        assertEquals(45L, file.length())
    }

    @Test fun cancellationPropagates() {
        sample(data, "files/example", 2)
        assertThrows(CancellationException::class.java) {
            files.measure { throw CancellationException() }
        }
    }

    @Test fun independentSpacesAreMeasuredSeparately() {
        sample(data, "cache/item", 6)
        val other = sample(folder.root, "other/cache/item", 4)
        files.clearCache()
        assertEquals(4L, other.length())
        assertEquals(SpaceUsage(0, 0), files.measure())
    }
}
