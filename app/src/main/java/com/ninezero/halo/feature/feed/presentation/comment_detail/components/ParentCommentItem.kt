package com.ninezero.halo.feature.feed.presentation.comment_detail.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.badge.PostAuthorBadge
import com.ninezero.halo.core.ui.components.badge.VerifiedBadge
import com.ninezero.halo.core.ui.components.button.LikeButton
import com.ninezero.halo.core.ui.components.button.ReactionButton
import com.ninezero.halo.core.ui.components.comment.BlindHideButton
import com.ninezero.halo.core.ui.components.comment.CommentMedia
import com.ninezero.halo.core.ui.components.overlay.CoverOverlay
import com.ninezero.halo.core.ui.components.overlay.CoverOverlayShape
import com.ninezero.halo.core.ui.components.popup.windowRect
import com.ninezero.halo.core.ui.components.post.PostLayout
import com.ninezero.halo.core.ui.components.text.MentionText
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.ui.components.viewer.toViewerItems
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.util.toRelativeTime
import com.ninezero.halo.feature.feed.domain.model.Author
import com.ninezero.halo.feature.feed.domain.model.Comment
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun ParentCommentItem(
    comment: Comment,
    onProfileClick: (IntRect) -> Unit,
    onMentionClick: (Int) -> Unit,
    onCommentClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLikeClick: () -> Unit = {},
    onMoreClick: (() -> Unit)? = null,
    onMediaClick: (List<ViewerMediaItem>, Int) -> Unit = { _, _ -> },
    isVideoPlaying: Boolean = false,
    isPostAuthorReply: Boolean = false
) {
    val hazeState = remember { HazeState() }
    var isBlindRevealed by rememberSaveable { mutableStateOf(false) }
    // 차단·삭제된 댓글은 사진과 본문 가림
    val coveredByPolicy = comment.isBlocked || comment.isDeleted
    val isCovered = coveredByPolicy || (comment.isBlinded && !isBlindRevealed)
    val hasMedia = comment.mediaAttachments.isNotEmpty() && !isCovered
    val likeAction = if (comment.isDeleted) ({}) else onLikeClick

    var profilePosition by remember { mutableStateOf(IntRect.Zero) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onCommentClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PostLayout.SidePadding)
                .height(IntrinsicSize.Min)
        ) {
            // 프로필 + 연결선
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(PostLayout.AvatarSize)
            ) {
                if (coveredByPolicy) {
                    Image(
                        painter = painterResource(R.drawable.ic_profile_placeholder),
                        contentDescription = null,
                        modifier = Modifier
                            .size(PostLayout.AvatarSize)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                } else {
                    AsyncImage(
                        model = comment.author.smallAvatarUrl,
                        contentDescription = "프로필",
                        modifier = Modifier
                            .size(PostLayout.AvatarSize)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .onGloballyPositioned { coordinates ->
                                profilePosition = coordinates.windowRect()
                            }
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                enabled = !comment.author.isDeleted,
                                onClick = { onProfileClick(profilePosition) }
                            ),
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(R.drawable.ic_profile_placeholder),
                        error = painterResource(R.drawable.ic_profile_placeholder),
                        fallback = painterResource(R.drawable.ic_profile_placeholder)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 연결선
                Box(
                    modifier = Modifier
                        .width(PostLayout.LineWidth)
                        .weight(1f)
                        .background(PostLayout.lineColor)
                )
            }

            Spacer(modifier = Modifier.width(PostLayout.AvatarSpacing))

            // 내용
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isCovered) Modifier.clip(CoverOverlayShape) else Modifier)
                        // 펼친 뒤에도 블러 소스 유지
                        .then(
                            if (isCovered || comment.isBlinded) Modifier.hazeSource(state = hazeState) else Modifier
                        )
                ) {
                    // 이름 + 시간 + 더보기
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = comment.author.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            VerifiedBadge(role = comment.author.role, size = 14.dp)
                            Text(
                                text = " · ${comment.createdAt.toRelativeTime()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isPostAuthorReply && !coveredByPolicy) PostAuthorBadge()
                        }
                        // 펼친 블라인드 본문 다시 가리기
                        if (comment.isBlinded && !comment.isDeleted && isBlindRevealed) {
                            BlindHideButton(
                                onClick = { isBlindRevealed = false },
                                showDivider = onMoreClick != null && !coveredByPolicy
                            )
                        }
                        if (onMoreClick != null && !coveredByPolicy) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ellipsis_horizontal),
                                contentDescription = "더보기",
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable(
                                        interactionSource = null,
                                        indication = null,
                                        onClick = onMoreClick
                                    ),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 댓글 내용
                    if (comment.content.isNotBlank()) {
                        MentionText(
                            text = comment.content,
                            mentions = comment.mentions,
                            onMentionClick = onMentionClick,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    // 좋아요·답글 버튼
                    if (!hasMedia) {
                        ParentReplyButtons(
                            comment = comment,
                            onLikeClick = likeAction,
                            onCommentClick = onCommentClick,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }

                // 차단·삭제·블라인드 가림막
                if (isCovered) {
                    val isBlindedPlaceholder = comment.isBlinded && comment.isDeleted
                    CoverOverlay(
                        hazeState = hazeState,
                        icon = when {
                            comment.isBlinded -> R.drawable.ic_warning
                            comment.isDeleted -> R.drawable.ic_delete
                            else -> R.drawable.ic_block
                        },
                        label = when {
                            isBlindedPlaceholder -> "신고 누적으로 가려진 댓글입니다"
                            comment.isBlinded -> "신고 누적으로 블라인드 처리되었습니다"
                            comment.isDeleted -> "삭제된 댓글입니다"
                            else -> "차단된 사용자입니다"
                        },
                        contentDescription = when {
                            comment.isBlinded -> "가려짐"
                            comment.isDeleted -> "삭제됨"
                            else -> "차단됨"
                        },
                        color = if (comment.isBlinded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        // 작성자 본인만 눌러서 펼침
                        onClick = if (comment.isBlinded && !comment.isDeleted) ({ isBlindRevealed = true }) else null
                    )
                }
            }
        }

        // 미디어
        if (hasMedia) {
            CommentMedia(
                mediaAttachments = comment.mediaAttachments,
                startPadding = PostLayout.ContentStart,
                endPadding = PostLayout.SidePadding,
                showLine = true,
                linePadStart = PostLayout.LineStart,
                onMediaClick = { index -> onMediaClick(comment.toViewerItems(), index) },
                isVideoPlaying = isVideoPlaying
            )
            // 좋아요·답글 버튼
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                // 선
                Box(
                    modifier = Modifier
                        .padding(start = PostLayout.LineStart)
                        .width(PostLayout.LineWidth)
                        .fillMaxHeight()
                        .background(PostLayout.lineColor)
                )

                ParentReplyButtons(
                    comment = comment,
                    onLikeClick = onLikeClick,
                    onCommentClick = onCommentClick,
                    modifier = Modifier.padding(
                        start = PostLayout.ContentStart,
                        top = 8.dp,
                        bottom = 8.dp,
                        end = PostLayout.SidePadding
                    )
                )
            }
        }

        // 프로필 아래 여백
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ParentReplyButtons(
    comment: Comment,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enabled = !comment.isBlinded

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LikeButton(
            isLiked = comment.isLiked,
            count = comment.likeCount,
            onClick = onLikeClick,
            enabled = enabled
        )

        ReactionButton(
            icon = R.drawable.ic_post_comment,
            contentDescription = "답글",
            count = comment.replyCount,
            onClick = onCommentClick,
            enabled = enabled
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun ParentCommentItemPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                ParentCommentItem(
                    comment = Comment(
                        id = 1,
                        postId = 1,
                        author = Author(
                            id = 1,
                            username = "user1",
                            displayName = "사용자1",
                            avatarUrl = null
                        ),
                        content = "첫 번째 댓글입니다. 좋은 글이네요!",
                        parentCommentId = null,
                        replyCount = 3,
                        likeCount = 12,
                        isLiked = true,
                        isBlocked = false,
                        createdAt = System.currentTimeMillis() - 3600000,
                    ),
                    onProfileClick = {},
                    onMentionClick = {},
                    onCommentClick = {}
                )

                ParentCommentItem(
                    comment = Comment(
                        id = 2,
                        postId = 1,
                        author = Author(
                            id = 2,
                            username = "user2",
                            displayName = "사용자2",
                            avatarUrl = null
                        ),
                        content = "답글 달아봅니다!",
                        parentCommentId = 1,
                        replyCount = 1,
                        likeCount = 5,
                        isLiked = false,
                        isBlocked = false,
                        createdAt = System.currentTimeMillis() - 1800000,
                    ),
                    onProfileClick = {},
                    onMentionClick = {},
                    onCommentClick = {},
                    onMoreClick = {}
                )
            }
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun ParentCommentItemBlockedPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                ParentCommentItem(
                    comment = Comment(
                        id = 1,
                        postId = 1,
                        author = Author(
                            id = 1,
                            username = "blocked_user",
                            displayName = "차단된 사용자",
                            avatarUrl = null
                        ),
                        content = "차단된 댓글 내용입니다.",
                        parentCommentId = null,
                        replyCount = 2,
                        likeCount = 5,
                        isLiked = false,
                        isBlocked = true,
                        createdAt = System.currentTimeMillis() - 3600000,
                    ),
                    onProfileClick = {},
                    onMentionClick = {},
                    onCommentClick = {},
                    onMoreClick = {}
                )

                ParentCommentItem(
                    comment = Comment(
                        id = 2,
                        postId = 1,
                        author = Author(
                            id = 2,
                            username = "user2",
                            displayName = "일반 사용자",
                            avatarUrl = null
                        ),
                        content = "일반 댓글입니다.",
                        parentCommentId = 1,
                        replyCount = 0,
                        likeCount = 3,
                        isLiked = true,
                        isBlocked = false,
                        createdAt = System.currentTimeMillis() - 1800000,
                    ),
                    onProfileClick = {},
                    onMentionClick = {},
                    onCommentClick = {},
                    onMoreClick = {}
                )
            }
        }
    }
}
