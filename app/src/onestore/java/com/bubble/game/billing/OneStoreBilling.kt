package com.bubble.game.billing

import android.app.Activity
import android.util.Log
import com.bubble.game.BuildConfig
import com.gaa.sdk.auth.GaaSignInClient
import com.gaa.sdk.iap.AcknowledgeParams
import com.gaa.sdk.iap.ConsumeParams
import com.gaa.sdk.iap.IapResult
import com.gaa.sdk.iap.ProductDetail
import com.gaa.sdk.iap.ProductDetailsParams
import com.gaa.sdk.iap.PurchaseClient
import com.gaa.sdk.iap.PurchaseClient.ProductType
import com.gaa.sdk.iap.PurchaseClient.ResponseCode
import com.gaa.sdk.iap.PurchaseClientStateListener
import com.gaa.sdk.iap.PurchaseData
import com.gaa.sdk.iap.PurchaseFlowParams
import com.gaa.sdk.iap.PurchasesUpdatedListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * 원스토어 인앱 결제 (IAP SDK v21, API v7). 원스토어 빌드(./gradlew assembleOnestore)에만 들어감.
 *
 * 흐름은 구글 플레이와 같음: 결제 → [onPurchased]로 서버에 영수증 확인 요청(verifyOneStorePurchase)
 * → 서버가 포인트 지급 → 그다음 소모(consume). 광고 제거는 소모하지 않고 확인(acknowledge)만.
 * 원스토어는 결제 후 3일 안에 소모/확인하지 않으면 자동 환불되므로, 앱을 켤 때마다 남은 결제를 다시 처리함.
 *
 * 원스토어 결제 모듈은 Activity로 만들어야 해서, MainActivity가 [attach]/[detach]를 불러 줌.
 * 원스토어 개발자센터에 같은 ID의 "관리형 상품"을 만들어 둬야 함 ([BillingManager.PRODUCTS], [BillingManager.REMOVE_ADS]).
 */
class OneStoreBilling(
    private val scope: CoroutineScope,
    /** 서버에 영수증 확인을 요청하고, 지급에 성공하면 true */
    private val onPurchased: suspend (productId: String, token: String) -> Boolean,
) : StoreBilling, PurchasesUpdatedListener {

    private val ids: List<String> get() = BillingManager.PRODUCTS.keys.toList() + BillingManager.REMOVE_ADS

    private val _prices = MutableStateFlow<Map<String, String>>(emptyMap())
    override val prices: StateFlow<Map<String, String>> = _prices.asStateFlow()

    private var client: PurchaseClient? = null
    private var activityRef: WeakReference<Activity>? = null
    /** 로그인해서 start()가 불렸는지 (화면이 다시 만들어지면 자동으로 다시 연결) */
    private var started = false
    /** 로그인 창·업데이트 창은 한 번만 */
    private var askedLogin = false
    private var askedUpdate = false
    /** 같은 결제를 동시에 두 번 처리하지 않게 */
    private val handling = mutableSetOf<String>()

    private val connected: Boolean
        get() = client?.connectionState == PurchaseClient.ConnectionState.CONNECTED

    override fun attach(activity: Activity) {
        activityRef = WeakReference(activity)
        client?.endConnection()
        client = PurchaseClient.newBuilder(activity)
            .setListener(this)
            .apply { if (BuildConfig.ONESTORE_PUBLIC_KEY.isNotBlank()) setBase64PublicKey(BuildConfig.ONESTORE_PUBLIC_KEY) }
            .build()
        if (started) connect { loadAll() }
    }

    override fun detach(activity: Activity) {
        if (activityRef?.get() !== activity) return
        client?.endConnection()
        client = null
        activityRef = null
    }

    override fun start() {
        started = true
        connect { loadAll() }
    }

    /** 원스토어 서비스와 연결된 뒤 [block] 실행 (연결이 끊겼으면 다시 연결) */
    private fun connect(block: () -> Unit) {
        val c = client ?: return
        if (connected) { block(); return }
        c.startConnection(object : PurchaseClientStateListener {
            override fun onSetupFinished(result: IapResult) {
                if (result.isSuccess) block() else onError("connect", result)
            }

            override fun onServiceDisconnected() {}
        })
    }

    private fun loadAll() {
        loadProducts()
        queryPending()
    }

    private fun loadProducts() {
        val params = ProductDetailsParams.newBuilder()
            .setProductIdList(ids)
            .setProductType(ProductType.INAPP)
            .build()
        client?.queryProductDetailsAsync(params) { result, list ->
            if (result.isSuccess) {
                _prices.value = list.orEmpty().associate { it.productId to formatPrice(it) }
            } else {
                onError("products", result)
            }
        }
    }

    private fun queryPending() {
        client?.queryPurchasesAsync(ProductType.INAPP) { result, list ->
            if (result.isSuccess) list.orEmpty().forEach(::handle) else onError("purchases", result)
        }
    }

    override suspend fun refreshPending() {
        if (started) connect { queryPending() }
    }

    override fun buy(activity: Activity, productId: String): Boolean {
        if (productId !in ids) return false
        if (client == null || activityRef?.get() !== activity) attach(activity)
        if (!started) start()
        connect {
            val params = PurchaseFlowParams.newBuilder()
                .setProductId(productId)
                .setProductType(ProductType.INAPP)
                .build()
            client?.launchPurchaseFlow(activity, params)
        }
        return true
    }

    override fun onPurchasesUpdated(result: IapResult, purchases: MutableList<PurchaseData>?) {
        if (result.isSuccess) purchases.orEmpty().forEach(::handle) else onError("purchase", result)
    }

    private fun handle(p: PurchaseData) {
        val token = p.purchaseToken ?: return
        val productId = p.productId ?: return
        if (productId !in ids) return
        synchronized(handling) { if (!handling.add(token)) return }
        scope.launch {
            try {
                val ok = runCatching { onPurchased(productId, token) }
                    .onFailure { Log.w(TAG, "verify failed $productId", it) }
                    .getOrDefault(false)
                if (!ok) return@launch
                if (productId == BillingManager.REMOVE_ADS) {
                    // 광고 제거: 소모하지 않고 확인만 → 계속 가진 상태
                    if (!p.isAcknowledged) {
                        connect {
                            client?.acknowledgeAsync(AcknowledgeParams.newBuilder().setPurchaseData(p).build()) { r, _ ->
                                if (!r.isSuccess) onError("acknowledge", r)
                            }
                        }
                    }
                } else {
                    // 서버가 지급을 기록한 뒤에만 소모 → 같은 상품을 다시 살 수 있게 됨
                    connect {
                        client?.consumeAsync(ConsumeParams.newBuilder().setPurchaseData(p).build()) { r, _ ->
                            if (!r.isSuccess) onError("consume", r)
                        }
                    }
                }
            } finally {
                synchronized(handling) { handling.remove(token) }
            }
        }
    }

    /** 원스토어 로그인/업데이트가 필요하면 그 창을 띄우고, 나머지는 기록만 (사용자 취소 포함) */
    private fun onError(where: String, result: IapResult) {
        Log.w(TAG, "$where: ${result.responseCode} ${result.message}")
        val activity = activityRef?.get() ?: return
        when (result.responseCode) {
            ResponseCode.RESULT_NEED_LOGIN -> if (!askedLogin) {
                askedLogin = true
                GaaSignInClient.getClient(activity).launchSignInFlow(activity) { signIn ->
                    if (signIn.isSuccessful) { askedLogin = false; connect { loadAll() } }
                }
            }
            ResponseCode.RESULT_NEED_UPDATE -> if (!askedUpdate) {
                askedUpdate = true
                client?.launchUpdateOrInstallFlow(activity) { r ->
                    if (r.isSuccess) { askedUpdate = false; connect { loadAll() } }
                }
            }
        }
    }

    private fun formatPrice(d: ProductDetail): String {
        val amount = d.price?.toBigDecimalOrNull() ?: return d.price.orEmpty()
        return runCatching {
            NumberFormat.getCurrencyInstance(Locale.KOREA).apply {
                currency = Currency.getInstance(d.priceCurrencyCode ?: "KRW")
                maximumFractionDigits = currency.defaultFractionDigits
            }.format(amount)
        }.getOrDefault(d.price.orEmpty())
    }

    private companion object {
        const val TAG = "OneStoreBilling"
    }
}
