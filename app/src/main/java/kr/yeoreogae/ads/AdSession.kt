package kr.yeoreogae.ads

/** 광고 SDK 콜백은 메인 스레드에서 처리한다. 중복 콜백과 show 예외가 겹쳐도 한 번만 끝낸다. */
internal class AdSession(
    private val onShown: () -> Unit = {},
    private val onFinish: () -> Unit,
) {
    private var shown = false
    private var finished = false

    fun shown() {
        if (shown || finished) return
        shown = true
        onShown()
    }

    fun finish() {
        if (finished) return
        finished = true
        onFinish()
    }
}
