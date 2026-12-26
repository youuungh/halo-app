package com.ninezero.halo.feature.profile.presentation.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.ninezero.halo.core.ui.components.media.PreloadNextVideos
import com.ninezero.halo.core.ui.components.media.rememberAutoplayTarget
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.profile.domain.model.CommentThread

/** 답글 탭 자동재생 대상 */
internal data class ThreadVideo(val key: String, val url: String)

internal fun postVideoKey(postId: Int) = "post_$postId"
internal fun commentVideoKey(commentId: Int) = "comment_$commentId"

/** 자동재생할 동영상 선택 */
internal fun CommentThread.primaryVideo(): ThreadVideo? {
    val isSingleMyComment = comments.size == 1 && comments.first().isProfileUser
    if (isSingleMyComment && !post.isDeleted) {
        post.mediaAttachments.firstOrNull { it.type == MediaType.VIDEO }?.let {
            return ThreadVideo(postVideoKey(post.id), it.url)
        }
    }
    comments.forEach { comment ->
        comment.mediaAttachments.firstOrNull { it.type == MediaType.VIDEO }?.let {
            return ThreadVideo(commentVideoKey(comment.id), it.url)
        }
    }
    return null
}

@Composable
internal fun rememberActiveVideoKey(  // LazyColumn key와 같은 형식이어야 함
    threads: List<CommentThread>,
    listState: LazyListState
): String? {
    val threadByKey = remember(threads) {
        threads.associateBy { "thread_${it.post.id}_${it.comments.lastOrNull()?.id ?: 0}" }
    }

    val activeVideoKey by rememberAutoplayTarget(listState) { item ->
        threadByKey[item.key as? String]?.primaryVideo()?.key
    }

    val orderedVideoUrls = remember(threads) {
        threads.mapNotNull { thread -> thread.primaryVideo()?.let { it.key to it.url } }
    }
    PreloadNextVideos(activeVideoKey, orderedVideoUrls)

    return activeVideoKey
}
