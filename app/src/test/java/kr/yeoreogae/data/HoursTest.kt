package kr.yeoreogae.data

import java.util.Calendar
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.niunaijun.blackbox.core.system.notification.SpaceMeta

/** 알림 받는 시간 판단 (D5, 엔진 SpaceMeta.inHours) */
class HoursTest {
    private val weekdays = 0b0111110

    /** 2026-12-07 은 월요일 */
    private fun at(day: Int, h: Int, m: Int = 0) = Calendar.getInstance().apply { clear(); set(2026, Calendar.DECEMBER, day, h, m) }

    @Test fun daytimeWindow() {
        assertTrue(SpaceMeta.inHours(weekdays, 9 * 60, 18 * 60, at(7, 9)))
        assertTrue(SpaceMeta.inHours(weekdays, 9 * 60, 18 * 60, at(7, 17, 59)))
        assertFalse(SpaceMeta.inHours(weekdays, 9 * 60, 18 * 60, at(7, 18)))
        assertFalse(SpaceMeta.inHours(weekdays, 9 * 60, 18 * 60, at(7, 8, 59)))
        // 토요일(12-12)은 평일이 아님
        assertFalse(SpaceMeta.inHours(weekdays, 9 * 60, 18 * 60, at(12, 10)))
    }

    @Test fun overnightWindowUsesStartDay() {
        // 금 22시 ~ 토 6시 (금요일만 고름)
        val fri = 1 shl 5
        assertTrue(SpaceMeta.inHours(fri, 22 * 60, 6 * 60, at(11, 23)))
        assertTrue(SpaceMeta.inHours(fri, 22 * 60, 6 * 60, at(12, 5)))
        assertFalse(SpaceMeta.inHours(fri, 22 * 60, 6 * 60, at(12, 7)))
        assertFalse(SpaceMeta.inHours(fri, 22 * 60, 6 * 60, at(11, 5)))
    }

    @Test fun sameStartEndMeansWholeDay() {
        assertTrue(SpaceMeta.inHours(weekdays, 0, 0, at(8, 3)))
        assertFalse(SpaceMeta.inHours(weekdays, 0, 0, at(13, 3)))
    }
}
