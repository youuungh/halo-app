package com.ninezero.halo.core.ui.components.media

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.feature.feed.domain.model.MediaItem
import com.ninezero.halo.feature.feed.domain.model.MediaType

/** 피드·댓글 미디어의 비율·높이 한계 */
object MediaDisplayPolicy {
    const val FEED_SINGLE_MIN_RATIO = 4f / 5f
    const val FEED_SINGLE_MAX_RATIO = 16f / 9f
    const val FEED_SINGLE_VIDEO_MIN_RATIO = 9f / 16f
    const val FEED_SINGLE_VIDEO_MAX_HEIGHT_RATIO = 1.4f
    const val COMMENT_SINGLE_MIN_RATIO = 4f / 5f
    const val COMMENT_SINGLE_MAX_RATIO = 16f / 9f
    const val COMMENT_SINGLE_VIDEO_MIN_RATIO = 9f / 16f
    const val COMMENT_SINGLE_VIDEO_MAX_HEIGHT_RATIO = 1.4f

    // 여러 장은 높이 고정, 비율 제한
    const val MULTI_PEEK_FRACTION = 0.9f
    const val FEED_MULTI_MIN_RATIO = 4f / 5f
    const val FEED_MULTI_MAX_RATIO = 16f / 9f
    const val COMMENT_MULTI_MIN_RATIO = 4f / 5f
    const val COMMENT_MULTI_MAX_RATIO = 4f / 3f
    val FEED_MULTI_ITEM_HEIGHT = 230.dp
    val COMMENT_MULTI_ITEM_HEIGHT = 180.dp
}

fun MediaItem.preferredAspectRatio(): Float {
    val metadataRatio = if (width != null && height != null && width > 0 && height > 0) {
        width.toFloat() / height.toFloat()
    } else {
        null
    }

    return metadataRatio ?: when (type) {
        MediaType.VIDEO -> 16f / 9f
        else -> 1f
    }
}

fun clampedAspectRatio(aspectRatio: Float, minRatio: Float, maxRatio: Float): Float {
    return aspectRatio.coerceIn(minRatio, maxRatio)
}

fun singleMediaHeightForWidth(
    availableWidth: Dp,
    media: MediaItem,
    minRatio: Float,
    maxRatio: Float
): Dp {
    val ratio = clampedAspectRatio(
        aspectRatio = media.preferredAspectRatio(),
        minRatio = minRatio,
        maxRatio = maxRatio
    )
    return availableWidth / ratio
}
