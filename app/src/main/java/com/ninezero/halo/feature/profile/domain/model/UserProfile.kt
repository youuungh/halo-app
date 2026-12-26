package com.ninezero.halo.feature.profile.domain.model

data class UserProfile(
    val userId: Int,
    val role: String,
    val displayName: String,
    val bio: String?,
    val avatarUrl: String?,
    val avatarThumbUrl: String? = null,
    val location: String?,
    val website: String?,
    val followerCount: Int,
    val followingCount: Int,
    val postCount: Int,
    val subscriberCount: Int?,
    val hasSubscriptionPlans: Boolean,
    val isCreator: Boolean,
    val isBlocked: Boolean,  // 어느 한쪽이라도 차단
    val isBlockedByMe: Boolean = false,
    val isBlockedByOther: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    // 앱 전용 필드
    val username: String = "",
    val isFollowing: Boolean = false,
    val isSubscribed: Boolean = false,
    val isNotifyEnabled: Boolean = false,
    val isOwnProfile: Boolean = false
) {
    /** 목록용 작은 프로필 사진 */
    val smallAvatarUrl: String? get() = avatarThumbUrl ?: avatarUrl
}

data class UpdateProfileRequest(
    val displayName: String?,
    val bio: String?,
    val location: String?,
    val website: String?
)
