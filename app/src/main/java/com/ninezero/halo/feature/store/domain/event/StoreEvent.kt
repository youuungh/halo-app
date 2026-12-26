package com.ninezero.halo.feature.store.domain.event

import com.ninezero.halo.feature.store.domain.model.Order
import com.ninezero.halo.feature.store.domain.model.Product
import com.ninezero.halo.feature.store.domain.model.Review

/** 상품·주문 변경을 다른 화면 목록에 반영 */
sealed interface StoreEvent {
    data class OrderUpdated(val order: Order) : StoreEvent
    data class ReviewCreated(val review: Review) : StoreEvent
    data class ReviewUpdated(val review: Review) : StoreEvent
    data class ReviewDeleted(val reviewId: Int) : StoreEvent
    data class ProductUpdated(val product: Product) : StoreEvent
    data class WishlistRemoved(val productId: Int) : StoreEvent
}
