package kr.yeoreogae.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kr.yeoreogae.BuildConfig

/**
 * 영구 이용권 상태.
 * 지금은 개인용 빌드(PERSONAL_BUILD=true)라 항상 이용권이 있는 것으로 본다.
 * 나중에 유료 배포할 때 이 클래스 안에서 Google Play 결제(BillingClient)를 연결하면 된다.
 */
object License {
    const val FREE_SPACES = 1
    const val PRICE_LABEL = "₩6,900"

    val isPersonalBuild: Boolean = BuildConfig.PERSONAL_BUILD

    private val _hasLifetime = MutableStateFlow(isPersonalBuild)
    val hasLifetime: StateFlow<Boolean> = _hasLifetime.asStateFlow()

    /** 지금 공간 수에서 [adding]개를 더 만들 수 있는지 */
    fun canCreate(current: Int, adding: Int): Boolean =
        _hasLifetime.value || current + adding <= FREE_SPACES

    sealed interface PurchaseResult {
        data object Done : PurchaseResult
        data class Unavailable(val reason: String) : PurchaseResult
    }

    fun purchase(): PurchaseResult =
        if (isPersonalBuild) PurchaseResult.Done
        else PurchaseResult.Unavailable("결제 기능은 아직 준비 중이에요.")

    fun restore(): PurchaseResult = purchase()
}
