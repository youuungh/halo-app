package com.ninezero.halo.feature.feed.domain.model

data class Author(
    val id: Int,
    val username: String,
    val displayName: String?,
    val avatarUrl: String?,
    val avatarThumbUrl: String? = null,
    val role: String = "USER",
    val isFollowing: Boolean = false,
    val isDeleted: Boolean = false  // 탈퇴한 사용자
) {
    /** 표시 이름, 없으면 아이디 */
    val name: String get() = displayName ?: username

    /** 목록용 작은 프로필 사진 */
    val smallAvatarUrl: String? get() = avatarThumbUrl ?: avatarUrl
}
