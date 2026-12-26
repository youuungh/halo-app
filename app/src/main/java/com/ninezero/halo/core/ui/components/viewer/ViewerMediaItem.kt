package com.ninezero.halo.core.ui.components.viewer

import com.ninezero.halo.feature.feed.domain.model.Comment
import com.ninezero.halo.feature.feed.domain.model.MediaItem
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.feed.domain.model.Post

data class ViewerMediaItem(
    val url: String,
    val thumbnailUrl: String? = null,
    val type: ViewerMediaType = ViewerMediaType.IMAGE,
    val postId: Int? = null,
    val commentId: Int? = null,
    val canSave: Boolean = true,  // 프로필·상품·리뷰 사진은 저장 불가
    val authorName: String? = null,
    val createdAt: Long? = null
)

enum class ViewerMediaType {
    IMAGE,
    VIDEO
}

private fun MediaItem.toViewerItem(): ViewerMediaItem = ViewerMediaItem(
    url = url,
    thumbnailUrl = thumbnailUrl,
    type = if (type == MediaType.VIDEO) ViewerMediaType.VIDEO else ViewerMediaType.IMAGE
)

fun List<MediaItem>.toViewerItems(): List<ViewerMediaItem> = map { it.toViewerItem() }

fun Post.toViewerItems(): List<ViewerMediaItem> = mediaAttachments.map {
    it.toViewerItem().copy(postId = id, authorName = author.name, createdAt = createdAt)
}

/** 업로드 중인 댓글은 commentId 없음 */
fun Comment.toViewerItems(): List<ViewerMediaItem> = mediaAttachments.map {
    it.toViewerItem().copy(
        commentId = id.takeUnless { isUploading },
        authorName = author.name,
        createdAt = createdAt
    )
}

/** 미디어 뷰어 열림·항목·시작 위치 */
data class MediaViewerState(
    val isVisible: Boolean = false,
    val items: List<ViewerMediaItem> = emptyList(),
    val initialIndex: Int = 0,
    val ownerKey: String? = null
)
