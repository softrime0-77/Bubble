package com.bubble.game.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Google Play 인앱 결제 (소모성 상품: 포인트).
 *
 * 흐름: 결제 → [onPurchased]로 서버에 영수증 확인 요청 → 서버가 점수 지급 → 그다음 소모(consume).
 * 서버 확인 전에 앱이 꺼져도, 다음 실행 때 [refreshPending]이 남은 결제를 다시 확인합니다.
 */
class BillingManager(
    context: Context,
    private val scope: CoroutineScope,
    /** 서버에 영수증 확인을 요청하고, 지급에 성공하면 true */
    private val onPurchased: suspend (productId: String, token: String) -> Boolean,
) : StoreBilling {
    companion object {
        /** Play Console에 만들 소모성 상품 ID → 지급 점수 (functions/src/index.ts의 PRODUCTS와 같게) */
        val PRODUCTS: Map<String, Int> = linkedMapOf(
            "points_1000" to 1000,
            "points_2000" to 2000,
            "points_3000" to 3000,
            "points_5000" to 5000,
        )

        /** 광고 제거 (비소모성: 한 번 사면 계속). Play Console에 관리형 상품으로 만듦 */
        const val REMOVE_ADS = "remove_ads"

        private val ALL_IDS: List<String> get() = PRODUCTS.keys.toList() + REMOVE_ADS
    }

    private val _prices = MutableStateFlow<Map<String, String>>(emptyMap())
    /** 상품 ID → 스토어에 표시된 가격 (예: ₩500). 비어 있으면 아직 구매할 수 없음 */
    override val prices: StateFlow<Map<String, String>> = _prices.asStateFlow()

    private var details: Map<String, ProductDetails> = emptyMap()

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener { result, purchases -> onUpdated(result, purchases) }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    override fun start() {
        if (client.isReady) return
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch {
                        loadProduct()
                        refreshPending()
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                _prices.value = emptyMap()
            }
        })
    }

    private suspend fun loadProduct() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                ALL_IDS.map { id ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                },
            ).build()
        val result = client.queryProductDetails(params)
        details = result.productDetailsList.orEmpty().associateBy { it.productId }
        _prices.value = details.mapNotNull { (id, d) -> d.oneTimePurchaseOfferDetails?.formattedPrice?.let { id to it } }.toMap()
    }

    /** 결제 창 띄우기. 상품을 못 불러왔으면 false. */
    override fun buy(activity: Activity, productId: String): Boolean {
        val d = details[productId] ?: return false
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).build()))
            .build()
        return client.launchBillingFlow(activity, params).responseCode == BillingClient.BillingResponseCode.OK
    }

    private fun onUpdated(result: BillingResult, purchases: List<Purchase>?) {
        if (result.responseCode != BillingClient.BillingResponseCode.OK || purchases == null) return
        scope.launch { purchases.forEach { handle(it) } }
    }

    /** 결제는 됐는데 아직 지급/소모되지 않은 것들을 다시 처리 */
    override suspend fun refreshPending() {
        if (!client.isReady) return
        val result = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
        )
        result.purchasesList.forEach { handle(it) }
    }

    private suspend fun handle(p: Purchase) {
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val productId = p.products.firstOrNull() ?: return
        val ok = runCatching { onPurchased(productId, p.purchaseToken) }.getOrDefault(false)
        if (!ok) return
        if (productId == REMOVE_ADS) {
            // 광고 제거는 소모하지 않고 확인(acknowledge)만 → 계속 가진 상태로 남음
            if (!p.isAcknowledged) {
                client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build())
            }
        } else {
            // 서버가 지급을 기록한 뒤에만 소모 → 같은 상품을 다시 살 수 있게 됨
            client.consumePurchase(ConsumeParams.newBuilder().setPurchaseToken(p.purchaseToken).build())
        }
    }
}
