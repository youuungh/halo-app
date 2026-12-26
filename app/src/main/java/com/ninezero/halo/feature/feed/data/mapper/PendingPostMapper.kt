package com.ninezero.halo.feature.feed.data.mapper

import com.ninezero.halo.core.database.entity.PendingPostEntity
import com.ninezero.halo.core.util.toJsonListOrNull
import com.ninezero.halo.feature.feed.domain.model.Author
import com.ninezero.halo.feature.feed.domain.model.MediaItem
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.feed.domain.model.Post
import com.ninezero.halo.feature.feed.domain.model.PostContextType

fun PendingPostEntity.toPost(): Post {
    val mediaUriList: List<String> = mediaUris.toJsonListOrNull() ?: emptyList()

    val dimensionList: List<List<Int?>> = mediaDimensions.toJsonListOrNull() ?: emptyList()

    val mediaAttachments = mediaUriList.mapIndexed { index, uri ->
        MediaItem(
            id = -index - 1,
            type = if (isVideoMediaUrl(uri)) MediaType.VIDEO else MediaType.IMAGE,
            url = uri,
            thumbnailUrl = null,
            width = dimensionList.getOrNull(index)?.getOrNull(0),
            height = dimensionList.getOrNull(index)?.getOrNull(1)
        )
    }

    return Post(
        id = -id.toInt(),  // 음수 ID로 서버 포스트와 구분
        content = content,
        author = Author(
            id = authorId,
            username = authorUsername,
            displayName = authorDisplayName,
            avatarUrl = authorAvatarUrl
        ),
        mediaAttachments = mediaAttachments,
        likeCount = 0,
        commentCount = 0,
        viewCount = 0,
        isLiked = false,
        isBookmarked = false,
        isSecret = isSecret,
        createdAt = createdAt,
        contextType = if (creatorId != null) PostContextType.COMMUNITY else PostContextType.GENERAL,
        pendingId = id
    )
}

internal fun isVideoMediaUrl(url: String): Boolean {
    val lower = url.lowercase()
    return lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".avi") ||
            lower.endsWith(".webm") || lower.contains("video")
}
