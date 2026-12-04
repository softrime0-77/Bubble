package com.bubble.game.billing

import android.content.Context
import kotlinx.coroutines.CoroutineScope

/** 구글 플레이 빌드: Google Play 결제 (원스토어 빌드는 src/onestore 의 같은 이름 함수가 원스토어 결제를 만듦) */
fun createStoreBilling(
    context: Context,
    scope: CoroutineScope,
    onPurchased: suspend (productId: String, token: String) -> Boolean,
): StoreBilling = BillingManager(context, scope, onPurchased)
