package com.ninezero.halo.feature.feed.data.mapper

import com.ninezero.halo.core.database.entity.PendingCommentEntity
import com.ninezero.halo.core.util.toJsonListOrNull
import com.ninezero.halo.feature.feed.domain.model.Author
import com.ninezero.halo.feature.feed.domain.model.Comment
import com.ninezero.halo.feature.feed.domain.model.MediaItem
import com.ninezero.halo.feature.feed.domain.model.MediaType

fun PendingCommentEntity.toComment(): Comment {
    val parsedMediaAttachments = mediaUris.toJsonListOrNull<String>() ?: emptyList()

    val parsedDimensions = mediaDimensions.toJsonListOrNull<String?>()

    val mappedMediaAttachments = parsedMediaAttachments.mapIndexed { index, url ->
        val dimensions = parsedDimensions?.getOrNull(index)?.split("x")
        MediaItem(
            id = -index - 1,
            type = if (isVideoMediaUrl(url)) MediaType.VIDEO else MediaType.IMAGE,
            url = url,
            thumbnailUrl = null,
            width = dimensions?.getOrNull(0)?.toIntOrNull(),
            height = dimensions?.getOrNull(1)?.toIntOrNull()
        )
    }

    return Comment(
        id = -id.toInt(),  // 음수 ID로 서버 댓글과 구분
        postId = postId,
        author = Author(
            id = authorId,
            username = authorUsername,
            displayName = authorDisplayName,
            avatarUrl = authorAvatarUrl
        ),
        content = content,
        mediaAttachments = mappedMediaAttachments,
        parentCommentId = parentCommentId,
        replyCount = 0,
        likeCount = 0,
        isLiked = false,
        isBlocked = false,
        createdAt = createdAt,
        pendingId = id
    )
}
