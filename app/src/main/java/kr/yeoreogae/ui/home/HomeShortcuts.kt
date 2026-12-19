package kr.yeoreogae.ui.home

import kr.yeoreogae.data.Space

/** 앱 안의 빠른 실행 순서. 런처 바로가기와 별도이며, 삭제된 ID는 자리를 차지하지 않는다. */
internal object HomeShortcuts {
    const val MAX_PINS = 3
    private const val MAX_ITEMS = 6

    fun active(spaces: List<Space>, pins: List<Long>): List<Long> =
        pins.distinct().filter { id -> spaces.any { it.id == id } }.take(MAX_PINS)

    fun toggle(spaces: List<Space>, pins: List<Long>, id: Long): List<Long> {
        val current = active(spaces, pins)
        return when {
            id in current -> current - id
            current.size >= MAX_PINS || spaces.none { it.id == id } -> current
            else -> current + id
        }
    }

    fun items(spaces: List<Space>, pins: List<Long>): List<Space> {
        val pinned = active(spaces, pins)
        val recent = spaces.filter { it.id !in pinned && it.lastUsedAt != null }
            .sortedByDescending { it.lastUsedAt }
        if (pinned.isEmpty() && recent.size < 2) return emptyList()
        return pinned.map { id -> spaces.first { it.id == id } } + recent.take(MAX_ITEMS - pinned.size)
    }
}
