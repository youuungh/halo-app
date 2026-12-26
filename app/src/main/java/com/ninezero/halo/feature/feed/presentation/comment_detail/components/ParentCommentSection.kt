package com.ninezero.halo.feature.feed.presentation.comment_detail.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import com.ninezero.halo.core.ui.preview.previewComment
import com.ninezero.halo.core.ui.preview.previewMediaItem
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.util.toRelativeTime
import com.ninezero.halo.feature.feed.domain.model.Comment
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun ParentCommentSection(
    comment: Comment,
    onProfileClick: (IntRect) -> Unit,
    onMentionClick: (Int) -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onMoreClick: () -> Unit,
    onMediaClick: (List<ViewerMediaItem>, Int) -> Unit = { _, _ -> },
    isVideoPlaying: Boolean = false,
    connectTop: Boolean = false,
    isPostAuthorReply: Boolean = false
) {
    val isBlocked = comment.isBlocked
    val lineColor = PostLayout.lineColor

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PostLayout.SidePadding)
            // 연결선
            .then(
                if (connectTop) Modifier.drawBehind {
                    val x = (PostLayout.AvatarSize / 2).toPx()
                    drawLine(
                        color = lineColor,
                        start = Offset(x, 0f),
                        end = Offset(x, (PostLayout.AvatarSize / 2).toPx()),
                        strokeWidth = PostLayout.LineWidth.toPx()
                    )
                } else Modifier
            )
    ) {
        if (isBlocked || comment.isDeleted) {
            // 삭제된 댓글은 좋아요·답글 불가
            CoveredParentContent(
                comment = comment,
                onLikeClick = if (comment.isDeleted) ({}) else onLikeClick,
                onCommentClick = if (comment.isDeleted) ({}) else onCommentClick
            )
        } else {
            // 상단: 프로필 + 이름 + 시간 + 더보기
            var profilePosition by remember { mutableStateOf(IntRect.Zero) }
            var isBlindRevealed by rememberSaveable { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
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

                Spacer(modifier = Modifier.width(PostLayout.AvatarSpacing))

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
                    if (isPostAuthorReply) PostAuthorBadge()
                }

                // 펼친 블라인드 본문 다시 가리기
                if (comment.isBlinded && isBlindRevealed) {
                    BlindHideButton(onClick = { isBlindRevealed = false })
                }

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

            Spacer(modifier = Modifier.height(12.dp))

            val hazeState = remember { HazeState() }
            val isBlindCovered = comment.isBlinded && !isBlindRevealed
            Box {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isBlindCovered) Modifier.clip(CoverOverlayShape) else Modifier)
                        // 펼친 뒤에도 블러 소스 유지
                        .then(if (comment.isBlinded) Modifier.hazeSource(state = hazeState) else Modifier)
                ) {
                    if (comment.content.isNotBlank() || comment.mediaAttachments.isEmpty() || isBlindCovered) {
                        MentionText(
                            text = comment.content,
                            mentions = comment.mentions,
                            onMentionClick = onMentionClick
                        )
                    }

                    // 미디어
                    if (comment.mediaAttachments.isNotEmpty() && !isBlindCovered) {
                        CommentMedia(
                            mediaAttachments = comment.mediaAttachments,
                            startPadding = 0.dp,
                            endPadding = 0.dp,
                            onMediaClick = { index -> onMediaClick(comment.toViewerItems(), index) },
                            isVideoPlaying = isVideoPlaying
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ParentSectionActionButtons(
                        comment = comment,
                        onLikeClick = onLikeClick,
                        onCommentClick = onCommentClick
                    )
                }

                if (isBlindCovered) {
                    CoverOverlay(
                        hazeState = hazeState,
                        icon = R.drawable.ic_warning,
                        label = "신고 누적으로 블라인드 처리되었습니다",
                        contentDescription = "가려짐",
                        color = MaterialTheme.colorScheme.error,
                        onClick = { isBlindRevealed = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CoveredParentContent(
    comment: Comment,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit
) {
    val hazeState = remember { HazeState() }

    Row(modifier = Modifier.fillMaxWidth()) {
        Image(
            painter = painterResource(R.drawable.ic_profile_placeholder),
            contentDescription = null,
            modifier = Modifier
                .size(PostLayout.AvatarSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )

        Spacer(modifier = Modifier.width(PostLayout.AvatarSpacing))

        // 본문
        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CoverOverlayShape)
                    .hazeSource(state = hazeState)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = comment.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(12.dp))

                ParentSectionActionButtons(
                    comment = comment,
                    onLikeClick = onLikeClick,
                    onCommentClick = onCommentClick
                )
            }

            // 차단·삭제·블라인드 가림막
            val isBlindedPlaceholder = comment.isBlinded && comment.isDeleted
            CoverOverlay(
                hazeState = hazeState,
                icon = when {
                    isBlindedPlaceholder -> R.drawable.ic_warning
                    comment.isDeleted -> R.drawable.ic_delete
                    else -> R.drawable.ic_block
                },
                label = when {
                    isBlindedPlaceholder -> "신고 누적으로 가려진 댓글입니다"
                    comment.isDeleted -> "삭제된 댓글입니다"
                    else -> "차단된 사용자입니다"
                },
                contentDescription = when {
                    isBlindedPlaceholder -> "가려짐"
                    comment.isDeleted -> "삭제됨"
                    else -> "차단됨"
                },
                color = if (isBlindedPlaceholder) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun ParentSectionActionButtons(
    comment: Comment,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit
) {
    val enabled = !comment.isBlinded

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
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
private fun ParentCommentSectionPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ParentCommentSection(
                comment = previewComment(
                    content = "부모 댓글입니다. 이 아래로 답글 스레드가 이어집니다.",
                    replyCount = 5,
                    likeCount = 12,
                    isLiked = true,
                    createdAtOffset = 3_600_000
                ),
                onProfileClick = {},
                onMentionClick = {},
                onLikeClick = {},
                onCommentClick = {},
                onMoreClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun ParentCommentSectionConnectedPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ParentCommentSection(
                comment = previewComment(
                    content = "조상 댓글이 있는 경우입니다. 위쪽으로 연결선이 그려집니다.",
                    parentCommentId = 1,
                    replyCount = 2,
                    likeCount = 3,
                    createdAtOffset = 1_800_000
                ),
                onProfileClick = {},
                onMentionClick = {},
                onLikeClick = {},
                onCommentClick = {},
                onMoreClick = {},
                connectTop = true
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun ParentCommentSectionWithMediaPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ParentCommentSection(
                comment = previewComment(
                    content = "이미지가 첨부된 부모 댓글입니다.",
                    mediaAttachments = listOf(
                        previewMediaItem(1, url = "https://picsum.photos/400/300"),
                        previewMediaItem(2, url = "https://picsum.photos/400/301")
                    ),
                    replyCount = 1,
                    likeCount = 8,
                    createdAtOffset = 7_200_000
                ),
                onProfileClick = {},
                onMentionClick = {},
                onLikeClick = {},
                onCommentClick = {},
                onMoreClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun ParentCommentSectionBlockedPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ParentCommentSection(
                comment = previewComment(
                    content = "차단된 사용자의 댓글 내용입니다.",
                    isBlocked = true,
                    replyCount = 2,
                    likeCount = 5,
                    createdAtOffset = 3_600_000
                ),
                onProfileClick = {},
                onMentionClick = {},
                onLikeClick = {},
                onCommentClick = {},
                onMoreClick = {}
            )
        }
    }
}
