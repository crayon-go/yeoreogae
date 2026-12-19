package kr.yeoreogae.ui.home

/** 홈에 머무는 동안만 사용한다. 변화가 없으면 3초 → 6초 → 12초, 변화가 생기면 바로 복귀. */
internal class HomeRefresh {
    private var interval = 3_000L

    fun nextDelay(changed: Boolean): Long {
        if (changed) interval = 3_000L
        val next = interval
        interval = (interval * 2).coerceAtMost(12_000L)
        return next
    }
}
