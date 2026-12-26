package com.ninezero.halo.feature.store.presentation.order_complete

import com.ninezero.halo.feature.store.domain.model.Order

data class OrderCompleteState(
    val order: Order? = null  // null이면 요약 카드 숨김
)
