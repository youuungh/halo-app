package com.ninezero.halo.feature.profile.domain.model

data class FollowedCreator(
    val id: Int,
    val username: String,
    val displayName: String,
    val avatarUrl: String?,
    val avatarThumbUrl: String?,
    val isNotifyEnabled: Boolean
) {
    /** 목록용 작은 프로필 사진 */
    val smallAvatarUrl: String? get() = avatarThumbUrl ?: avatarUrl
}

data class FollowedCreatorsResult(
    val items: List<FollowedCreator>,
    val hasNext: Boolean
)
