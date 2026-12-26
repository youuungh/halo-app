package com.ninezero.halo.feature.store.domain.model

data class OrderLine(
    val product: Product,
    val quantity: Int
) {
    val subtotal: Long
        get() = product.price * quantity
}

fun CartItem.toOrderLine() = OrderLine(product = product, quantity = quantity)
