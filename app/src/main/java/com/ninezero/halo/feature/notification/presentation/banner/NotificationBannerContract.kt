package com.ninezero.halo.feature.notification.presentation.banner

data class NotificationBanner(
    val id: Long,
    val type: String,
    val title: String,
    val message: String,
    val isFromUser: Boolean,
    val senderAvatarUrl: String? = null,
    val imageUrl: String? = null,
    val notificationId: Int? = null,
    val targetType: String? = null,
    val targetId: Int? = null,
    val deepLink: String? = null
)

data class NotificationBannerState(
    val banner: NotificationBanner? = null
)

sealed interface NotificationBannerIntent {
    data class Open(val banner: NotificationBanner) : NotificationBannerIntent
    data class Dismiss(val banner: NotificationBanner) : NotificationBannerIntent
}

sealed interface NotificationBannerSideEffect {
    data class Open(val banner: NotificationBanner) : NotificationBannerSideEffect
}
