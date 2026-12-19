package kr.yeoreogae.data

import org.junit.Assert.*
import org.junit.Test

class SpaceListTest {
    @Test fun emptyListIsAValidFirstLaunch() {
        assertTrue(Space.listFromJson("[]").isEmpty())
    }

    @Test fun unreadableRecordsAreNotAnEmptyInstall() {
        assertThrows(IllegalArgumentException::class.java) { Space.listFromJson("[{}, null]") }
    }

    @Test fun partialListMustNotBeSavedAsComplete() {
        val good = Space(4L, 2, "sample.app", 1, "Sample")
        for (mixed in listOf("[null, ${good.toJson()}]", "[${good.toJson()}, {}]")) {
            assertThrows(IllegalArgumentException::class.java) { Space.listFromJson(mixed) }
        }
    }

    @Test fun differentAppsCanShareAnEngineUser() {
        val first = Space(4L, 2, "sample.app", 1, "Sample")
        val list = listOf(first, first.copy(id = 5L, packageName = "sample.other"))
        assertEquals(list, Space.listFromJson(Space.listToJson(list)))
    }

    @Test fun ambiguousIdentifiersAreRejected() {
        val first = Space(4L, 2, "sample.app", 1, "Sample")
        for (second in listOf(first.copy(userId = 3), first.copy(id = 5L))) {
            assertThrows(IllegalArgumentException::class.java) {
                Space.listFromJson(Space.listToJson(listOf(first, second)))
            }
        }
    }
}
