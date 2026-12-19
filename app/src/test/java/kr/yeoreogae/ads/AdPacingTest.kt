package kr.yeoreogae.ads

import org.junit.Assert.*
import org.junit.Test

class AdPacingTest {
    private val now = 100_000_000L
    private val base = AdWindow(now - AdWindow.GRACE_MS, 5, 0, 0L, null)
    private val previous = now - AdWindow.SAME_SPACE_MS

    @Test fun bothGraceConditionsMustEnd() {
        assertFalse(base.copy(opens = 4).eligible(now))
        assertFalse(base.copy(installedAt = base.installedAt + 1).eligible(now))
        assertFalse(base.copy(installedAt = 0).eligible(now))
        assertTrue(base.eligible(now))
    }

    @Test fun dailyLimitAlsoSuppressesRewardOffer() {
        assertTrue(base.copy(shownToday = 14).eligible(now))
        assertFalse(base.copy(shownToday = 15).eligible(now))
    }

    @Test fun firstUseAndNotificationNeverInterrupt() {
        assertFalse(base.allowInterstitial(now, null, false))
        assertFalse(base.allowInterstitial(now, previous, true))
    }

    @Test fun sameSpaceBoundary() {
        assertFalse(base.allowInterstitial(now, previous + 1, false))
        assertTrue(base.allowInterstitial(now, previous, false))
    }

    @Test fun timeAndActionSpacingAreIndependent() {
        val shown = base.copy(lastAd = now - AdWindow.COOLDOWN_MS, opensAtLastAd = 5)
        assertFalse(shown.allowInterstitial(now, previous, false))
        assertFalse(shown.copy(opens = 6).allowInterstitial(now, previous, false))
        assertTrue(shown.copy(opens = 7).allowInterstitial(now, previous, false))
        assertFalse(shown.copy(opens = 7, lastAd = shown.lastAd + 1).allowInterstitial(now, previous, false))
    }

    @Test fun clockRollbackDoesNotTriggerAd() {
        assertFalse(base.copy(lastAd = now + 1).allowInterstitial(now, previous, false))
        assertFalse(base.allowInterstitial(now, now + 1, false))
    }

    @Test fun failedShowResumesOnceWithoutChargingQuota() {
        var count = 0
        var opened = 0
        val session = AdSession({ count++ }) { opened++ }
        session.finish()
        session.finish()
        session.shown()
        assertEquals(0, count)
        assertEquals(1, opened)
    }

    @Test fun duplicateCallbacksAreHarmless() {
        var count = 0
        var opened = 0
        val session = AdSession({ count++ }) { opened++ }
        repeat(2) { session.shown() }
        assertEquals(0, opened)
        repeat(2) { session.finish() }
        assertEquals(1, count)
        assertEquals(1, opened)
    }
}
