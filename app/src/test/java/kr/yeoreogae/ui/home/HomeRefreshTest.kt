package kr.yeoreogae.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeRefreshTest {
    @Test fun stableStateIncreasesDelayAndCapsIt() {
        val schedule = HomeRefresh()
        assertEquals(listOf(3000L, 6000L, 12000L, 12000L), List(4) { schedule.nextDelay(false) })
    }

    @Test fun aChangeRestartsQuickChecks() {
        val schedule = HomeRefresh()
        repeat(5) { schedule.nextDelay(false) }
        assertEquals(3000L, schedule.nextDelay(true))
        assertEquals(3000L, schedule.nextDelay(true))
        assertEquals(6000L, schedule.nextDelay(false))
    }

    @Test fun fiveMinutesOfIdleHome() {
        val schedule = HomeRefresh()
        var elapsed = 0L
        var checks = 0
        while (elapsed < 300_000) {
            checks++
            elapsed += schedule.nextDelay(false)
        }
        assertEquals(27, checks)
    }
}
