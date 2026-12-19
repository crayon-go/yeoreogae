package kr.yeoreogae.ads

/** 메인 스레드 전용. 동의 변경 전 요청과 중복 콜백이 새 광고를 덮어쓰지 않게 한다. */
internal class AdSlot<T : Any>(private val clock: () -> Long) {
    private var cached: T? = null
    private var loadedAt = 0L
    private var pending: Any? = null
    private var retryAt = 0L
    private var failures = 0

    fun ready() = cached != null && clock() - loadedAt in 0 until TTL_MS
    fun take(): T? = cached.takeIf { ready() }.also { cached = null }

    fun begin(): Any? {
        if (pending != null || ready() || clock() < retryAt) return null
        cached = null
        return Any().also { pending = it }
    }

    fun loaded(request: Any, ad: T): Boolean {
        if (pending !== request) return false
        pending = null
        cached = ad
        loadedAt = clock()
        failures = 0
        return true
    }

    fun failed(request: Any): Boolean {
        if (pending !== request) return false
        pending = null
        retryAt = clock() + (30_000L shl failures.coerceAtMost(3))
        failures++
        return true
    }

    fun reset() {
        cached = null
        pending = null
        failures = 0
        retryAt = 0L
    }

    companion object {
        const val TTL_MS = 55 * 60 * 1000L
    }
}
