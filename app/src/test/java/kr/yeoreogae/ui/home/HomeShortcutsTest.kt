package kr.yeoreogae.ui.home

import kr.yeoreogae.data.Space
import org.junit.Assert.*
import org.junit.Test

class HomeShortcutsTest {
    private val spaces = (1L..8L).map { Space(it, it.toInt(), "demo", it.toInt(), "Demo", lastUsedAt = it) }

    @Test fun pinsLeadInChosenOrderWithoutRepeatingRecentSpaces() {
        val result = HomeShortcuts.items(spaces, listOf(7L, 1L, 4L))
        assertEquals(listOf(7L, 1L, 4L, 8L, 6L, 5L), result.map { it.id })
    }

    @Test fun limitNeverEvictsAPinAndUnpinRestoresRecentOrder() {
        val ids = listOf(1L, 2L, 8L)
        assertEquals(ids, HomeShortcuts.toggle(spaces, ids, 3L))
        val left = HomeShortcuts.toggle(spaces, ids, 8L)
        assertEquals(listOf(1L, 2L), left)
        assertEquals(8L, HomeShortcuts.items(spaces, left)[2].id)
    }

    @Test fun deletedAndDuplicateIdsDoNotOccupySlots() {
        val left = spaces.drop(1)
        val ids = HomeShortcuts.toggle(left, listOf(1L, 2L, 2L), 3L)
        assertEquals(listOf(2L, 3L), ids)
        assertEquals(ids, HomeShortcuts.toggle(left, ids, 1L))
    }

    @Test fun lonePinUsesCurrentNameAndLockEvenBeforeFirstLaunch() {
        val current = spaces.first().copy(customName = "Work", locked = true, lastUsedAt = null)
        assertEquals(listOf(current), HomeShortcuts.items(listOf(current), listOf(1L)))
        assertTrue(HomeShortcuts.items(spaces.take(1), emptyList()).isEmpty())
    }
}
