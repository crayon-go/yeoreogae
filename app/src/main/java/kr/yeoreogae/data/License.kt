package kr.yeoreogae.data

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kr.yeoreogae.BuildConfig

/**
 * 영구 이용권 (Google Play 일회성 상품).
 * - 개인용 빌드(PERSONAL_BUILD=true): 항상 이용권 있음, 결제 없음.
 * - Play 빌드: 공간 [FREE_SPACES]개 무료, 그 이상은 이용권 필요. 구매 정보는 Play 에서 다시 확인하고
 *   마지막 결과를 기기에 저장해 인터넷이 없어도 유지한다. 환불되면 다음 확인 때 꺼진다.
 *
 * Play Console 에 상품 ID [PRODUCT_ID] (일회성 상품)를 만들어야 한다.
 */
object License {
    const val FREE_SPACES = 1
    const val PRODUCT_ID = "lifetime"
    private const val TAG = "License"
    private const val PREF = "license"
    private const val KEY_LIFETIME = "lifetime"
    private const val KEY_CODE = "code_unlocked"

    /**
     * 심사·프로모션 코드. 앱에는 원문이 아니라 해시만 둔다 (원문은 .secrets/review_code.txt, git 제외).
     * Play 심사자는 결제할 수 없어서, Play Console '로그인 세부정보'에 이 코드를 적어 준다.
     */
    private const val CODE_SALT = "yeoreogae-review-v1"
    private val CODE_HASHES = setOf("0dc3883bbc2a6dfe72b10c51d5ff3b05d2c469074c797f345ff239405c873aa9")

    val isPersonalBuild: Boolean = BuildConfig.PERSONAL_BUILD

    private val _hasLifetime = MutableStateFlow(isPersonalBuild)
    val hasLifetime: StateFlow<Boolean> = _hasLifetime.asStateFlow()

    /** Play 에서 받아 온 현지 가격 (예: "₩6,900"). 못 받으면 null */
    private val _price = MutableStateFlow<String?>(null)
    val price: StateFlow<String?> = _price.asStateFlow()

    /** 결제가 끝났거나 대기 중일 때 사용자에게 보여 줄 안내 */
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private lateinit var appContext: Context
    private var client: BillingClient? = null
    private var product: ProductDetails? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        if (isPersonalBuild) return
        _hasLifetime.value = prefs().getBoolean(KEY_LIFETIME, false) || codeUnlocked()
        client = BillingClient.newBuilder(appContext)
            .setListener { result, purchases -> onPurchasesUpdated(result, purchases) }
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build()
        connect { refresh() }
    }

    private fun prefs() = appContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun codeUnlocked() = prefs().getBoolean(KEY_CODE, false)

    /** Play 구매 여부 저장. 코드로 연 경우는 구매 내역과 상관없이 유지 */
    private fun setLifetime(purchased: Boolean) {
        prefs().edit().putBoolean(KEY_LIFETIME, purchased).apply()
        _hasLifetime.value = purchased || codeUnlocked()
    }

    /** 심사·프로모션 코드 사용. @return 맞는 코드면 true */
    fun redeem(code: String): Boolean {
        val normalized = code.trim().uppercase()
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest("$CODE_SALT:$normalized".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        if (digest !in CODE_HASHES) return false
        prefs().edit().putBoolean(KEY_CODE, true).apply()
        _hasLifetime.value = true
        return true
    }

    private fun connect(then: () -> Unit) {
        val c = client ?: return
        if (c.isReady) { then(); return }
        c.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                Log.i(TAG, "billing setup: ${result.responseCode}")
                if (result.responseCode == BillingClient.BillingResponseCode.OK) then()
                else Log.w(TAG, "billing setup: ${result.responseCode} ${result.debugMessage}")
            }
            override fun onBillingServiceDisconnected() {}
        })
    }

    /** 가격과 구매 내역을 Play 에서 다시 확인 (앱 시작·화면 복귀·구매 복원 때) */
    fun refresh(onDone: ((restored: Boolean) -> Unit)? = null) {
        if (isPersonalBuild) { onDone?.invoke(true); return }
        connect {
            val c = client ?: return@connect
            c.queryProductDetailsAsync(
                QueryProductDetailsParams.newBuilder().setProductList(
                    listOf(
                        QueryProductDetailsParams.Product.newBuilder()
                            .setProductId(PRODUCT_ID).setProductType(BillingClient.ProductType.INAPP).build()
                    )
                ).build()
            ) { result, details ->
                Log.i(TAG, "product details: ${result.responseCode} found=${details.productDetailsList.size} unfetched=${details.unfetchedProductList.size}")
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    product = details.productDetailsList.firstOrNull()
                    _price.value = product?.oneTimePurchaseOfferDetails?.formattedPrice
                }
            }
            c.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
            ) { result, purchases ->
                Log.i(TAG, "purchases: ${result.responseCode} count=${purchases.size}")
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    onDone?.invoke(_hasLifetime.value)
                    return@queryPurchasesAsync
                }
                val owned = purchases.filter { PRODUCT_ID in it.products }
                val purchased = owned.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                purchased?.let { acknowledge(it) }
                setLifetime(purchased != null)
                onDone?.invoke(_hasLifetime.value)
            }
        }
    }

    /** 결제 창 띄우기. 결과는 [events] 와 [hasLifetime] 으로 알려 준다. */
    fun purchase(activity: Activity) {
        if (isPersonalBuild) { _events.tryEmit("개인용 빌드에서는 이미 모든 기능이 열려 있어요"); return }
        val c = client
        val p = product
        if (c == null || !c.isReady || p == null) {
            _events.tryEmit("결제 정보를 불러오는 중이에요. 잠시 후 다시 시도해 주세요.")
            refresh()
            return
        }
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(
            listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(p).build())
        ).build()
        val r = c.launchBillingFlow(activity, params)
        if (r.responseCode != BillingClient.BillingResponseCode.OK) {
            _events.tryEmit("결제 창을 열지 못했어요 (${r.responseCode})")
        }
    }

    private fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases.orEmpty().filter { PRODUCT_ID in it.products }.forEach { p ->
                when (p.purchaseState) {
                    Purchase.PurchaseState.PURCHASED -> {
                        acknowledge(p)
                        setLifetime(true)
                        _events.tryEmit("영구 이용권이 적용됐어요. 고마워요!")
                    }
                    Purchase.PurchaseState.PENDING ->
                        _events.tryEmit("결제가 대기 중이에요. 결제가 끝나면 이용권이 자동으로 적용돼요.")
                    else -> Unit
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _events.tryEmit("이미 이용권이 있어요. 구매 내역을 불러올게요.")
                refresh()
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> _events.tryEmit("결제하지 못했어요 (${result.responseCode})")
        }
    }

    /** 3일 안에 확인(acknowledge)하지 않으면 Play 가 자동 환불하므로 반드시 확인한다 */
    private fun acknowledge(p: Purchase) {
        if (p.isAcknowledged) return
        client?.acknowledgePurchase(
            AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()
        ) { r -> if (r.responseCode != BillingClient.BillingResponseCode.OK) Log.w(TAG, "ack failed ${r.responseCode}") }
    }

    // ── 사용 제한 ──

    /** 지금 공간 수에서 [adding]개를 더 만들 수 있는지 */
    fun canCreate(current: Int, adding: Int): Boolean =
        _hasLifetime.value || current + adding <= FREE_SPACES

    /** 이 공간을 열 수 있는지: 이용권이 없으면 가장 먼저 만든 [FREE_SPACES]개만 */
    fun canOpen(space: Space, all: List<Space>): Boolean =
        _hasLifetime.value || all.sortedBy { it.createdAt }.take(FREE_SPACES).any { it.id == space.id }
}
