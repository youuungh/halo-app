package com.ninezero.halo.feature.feed.presentation.comment_detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.modifiers.likePop
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.ui.components.viewer.ViewerCountPill
import com.ninezero.halo.core.ui.theme.Like
import com.ninezero.halo.feature.feed.presentation.viewer.FeedViewerNavigation
import com.ninezero.halo.feature.feed.presentation.viewer.viewerViewModel
import dev.chrisbanes.haze.HazeState
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

/** 댓글 좋아요·답글 알약, 답글은 댓글 상세 화면으로 이동 */
@Composable
internal fun CommentViewerActions(commentId: Int, hazeState: HazeState, navigation: FeedViewerNavigation) {
    val viewModel = viewerViewModel<CommentDetailViewModel>("viewer_comment_$commentId", "commentId", commentId)
    val state by viewModel.collectAsState()
    val comment = state.parentComment ?: return
    val actionsEnabled = !comment.isBlinded && !comment.isDeleted

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ViewerCountPill(
            hazeState = hazeState,
            icon = painterResource(if (comment.isLiked) R.drawable.ic_post_heart_filled else R.drawable.ic_post_heart),
            contentDescription = "좋아요",
            count = comment.likeCount,
            onClick = if (actionsEnabled) {
                {
                    viewModel.onIntent(
                        if (comment.isLiked) CommentDetailIntent.UnlikeParentComment else CommentDetailIntent.LikeParentComment
                    )
                }
            } else {
                null
            },
            tint = if (comment.isLiked && actionsEnabled) Like else Color.White,
            modifier = Modifier.likePop(comment.isLiked)
        )
        ViewerCountPill(
            hazeState = hazeState,
            icon = painterResource(R.drawable.ic_post_comment),
            contentDescription = "답글",
            count = comment.replyCount,
            onClick = { navigation.onNavigateToCommentDetail(commentId) }
        )
    }
}

/** 댓글 좋아요 결과 스낵바·볼 수 없는 댓글이면 뷰어 닫기 */
@Composable
internal fun CommentViewerEffects(commentId: Int, snackbarBottomPadding: Dp, onDismissViewer: () -> Unit) {
    val viewModel = viewerViewModel<CommentDetailViewModel>("viewer_comment_$commentId", "commentId", commentId)
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    viewModel.collectSideEffect { sideEffect ->
        if (sideEffect is CommentDetailSideEffect.NavigateBack) onDismissViewer()
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(CommentDetailIntent.SnackbarDismissed) }
    )
    Box(modifier = Modifier.fillMaxSize()) {
        DefaultSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = snackbarBottomPadding)
        )
    }
}
