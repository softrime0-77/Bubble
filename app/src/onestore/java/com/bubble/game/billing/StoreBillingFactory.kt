package com.bubble.game.billing

import android.content.Context
import kotlinx.coroutines.CoroutineScope

/** 원스토어 빌드: 원스토어 인앱 결제 (구글 플레이 빌드는 src/debug·src/release 의 같은 이름 함수) */
fun createStoreBilling(
    @Suppress("UNUSED_PARAMETER") context: Context,
    scope: CoroutineScope,
    onPurchased: suspend (productId: String, token: String) -> Boolean,
): StoreBilling = OneStoreBilling(scope, onPurchased)
