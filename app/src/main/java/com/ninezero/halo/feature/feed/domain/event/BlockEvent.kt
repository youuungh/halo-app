package com.ninezero.halo.feature.feed.domain.event

sealed interface BlockEvent {
    val userId: Int

    data class Blocked(override val userId: Int) : BlockEvent
    data class Unblocked(override val userId: Int) : BlockEvent
}
