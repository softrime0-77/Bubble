package com.bubble.game.billing

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

/**
 * 스토어 결제 공통 모양 (구글 플레이 [BillingManager] / 원스토어 OneStoreBilling).
 * 어느 쪽을 쓸지는 빌드 종류마다 있는 createStoreBilling()이 정함
 * (src/debug·src/release → 구글 플레이, src/onestore → 원스토어).
 * 상품 ID와 지급 포인트는 두 스토어가 같음 ([BillingManager.PRODUCTS], [BillingManager.REMOVE_ADS]).
 */
interface StoreBilling {
    /** 상품 ID → 스토어에 표시된 가격 (예: ₩1,000). 비어 있으면 아직 구매할 수 없음 */
    val prices: StateFlow<Map<String, String>>

    /** 결제 서비스에 연결하고 상품·미처리 결제를 불러옴 (로그인 뒤 호출) */
    fun start()

    /** 화면(Activity)이 만들어질 때. 원스토어는 Activity가 있어야 결제 모듈을 만들 수 있음 */
    fun attach(activity: Activity) {}

    /** 화면이 없어질 때 */
    fun detach(activity: Activity) {}

    /** 결제 창 띄우기. 지금 살 수 없으면 false */
    fun buy(activity: Activity, productId: String): Boolean

    /** 결제는 됐는데 아직 지급/소모되지 않은 것들을 다시 처리 */
    suspend fun refreshPending()
}
