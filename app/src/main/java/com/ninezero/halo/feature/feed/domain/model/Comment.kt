package com.ninezero.halo.feature.feed.domain.model

data class Comment(
    val id: Int,
    val postId: Int,
    val author: Author,
    val content: String,
    val mentions: List<Mention> = emptyList(),
    val mediaAttachments: List<MediaItem> = emptyList(),
    val parentCommentId: Int?,
    val replyCount: Int,
    val likeCount: Int,
    val isLiked: Boolean,
    val isBookmarked: Boolean = false,
    val isBlocked: Boolean = false,
    val isBlinded: Boolean = false,   // 신고 누적으로 가려짐, 본인에게만
    val isDeleted: Boolean = false,   // 삭제됐지만 답글이 있어 표시만 남음
    val firstReply: Comment? = null,
    val replyPreviewUsers: List<UserPreview> = emptyList(),
    val createdAt: Long,
    val pendingId: Long? = null  // 업로드 중인 댓글이면 값이 있음
) {
    val isUploading: Boolean get() = pendingId != null
}

data class Mention(
    val userId: Int,
    val username: String
)

data class UserPreview(
    val id: Int,
    val avatarUrl: String?,
    val avatarThumbUrl: String? = null
) {
    /** 목록용 작은 프로필 사진 */
    val smallAvatarUrl: String? get() = avatarThumbUrl ?: avatarUrl
}
