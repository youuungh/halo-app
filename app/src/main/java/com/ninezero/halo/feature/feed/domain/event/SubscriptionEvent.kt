package com.ninezero.halo.feature.feed.domain.event

sealed interface SubscriptionEvent {
    val creatorId: Int

    data class Subscribed(override val creatorId: Int) : SubscriptionEvent
}
