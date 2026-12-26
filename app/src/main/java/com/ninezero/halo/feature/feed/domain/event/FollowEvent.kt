package com.ninezero.halo.feature.feed.domain.event

sealed interface FollowEvent {
    val userId: Int

    data class Followed(override val userId: Int) : FollowEvent
    data class Unfollowed(override val userId: Int) : FollowEvent
}
