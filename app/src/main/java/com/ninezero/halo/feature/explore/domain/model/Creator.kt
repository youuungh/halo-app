package com.ninezero.halo.feature.explore.domain.model

data class Creator(
    val id: Int,
    val username: String,
    val displayName: String?,
    val avatarUrl: String?,
    val avatarThumbUrl: String? = null,
    val role: String,
    val isFollowing: Boolean
) {
    /** 표시 이름, 없으면 아이디 */
    val name: String get() = displayName ?: username

    /** 목록용 작은 프로필 사진 */
    val smallAvatarUrl: String? get() = avatarThumbUrl ?: avatarUrl
}
