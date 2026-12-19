package kr.yeoreogae.ads

import org.junit.Assert.*
import org.junit.Test

class AdSlotTest {
    private var now = 0L
    private val slot = AdSlot<String> { now }
    private fun request() = checkNotNull(slot.begin())

    @Test fun singleRequestAndSingleDisplay() {
        val first = request()
        assertNull(slot.begin())
        assertTrue(slot.loaded(first, "ad"))
        assertNull(slot.begin())
        assertEquals("ad", slot.take())
        assertNull(slot.take())
        assertFalse(slot.loaded(first, "duplicate"))
        assertNull(slot.take())
    }

    @Test fun expiredAdsAreNotDisplayed() {
        slot.loaded(request(), "old")
        now += AdSlot.TTL_MS - 1
        assertTrue(slot.ready())
        now++
        assertNull(slot.take())
        assertTrue(slot.loaded(request(), "new"))
    }

    @Test fun consentChangeInvalidatesCallbacksAndCache() {
        val old = request()
        slot.reset()
        val current = request()
        assertFalse(slot.loaded(old, "stale"))
        assertFalse(slot.failed(old))
        assertTrue(slot.loaded(current, "ok"))
        slot.reset()
        assertNull(slot.take())
    }

    @Test fun retriesAreCappedAndSuccessRestartsTheSchedule() {
        for (seconds in listOf(30, 60, 120, 240, 240)) {
            assertTrue(slot.failed(request()))
            now += seconds * 1000L - 1
            assertNull(slot.begin())
            now++
        }
        slot.loaded(request(), "ready")
        slot.take()
        slot.failed(request())
        now += 30_000L
        assertNotNull(slot.begin())
    }

    @Test fun lateFailureCannotInvalidateNextRequest() {
        val old = request()
        slot.loaded(old, "first")
        slot.take()
        val second = request()
        assertFalse(slot.failed(old))
        assertTrue(slot.loaded(second, "second"))
        assertEquals("second", slot.take())
    }
}
