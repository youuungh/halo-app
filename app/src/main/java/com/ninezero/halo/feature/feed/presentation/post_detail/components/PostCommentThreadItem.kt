package com.ninezero.halo.feature.feed.presentation.post_detail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.comment.CommentItem
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.ui.components.viewer.toViewerItems
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.feature.feed.domain.model.Author
import com.ninezero.halo.feature.feed.domain.model.Comment
import com.ninezero.halo.feature.feed.domain.model.MediaItem
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.feed.domain.model.UserPreview
import com.ninezero.halo.feature.feed.presentation.components.ReplyCurveContainer

@Composable
fun PostCommentThreadItem(
    comment: Comment,
    expandedReplies: List<Comment>?,
    isLoadingReplies: Boolean,
    hasMoreReplies: Boolean,
    onExpandReplies: () -> Unit,
    onLoadMoreReplies: () -> Unit,
    onLikeClick: (Int) -> Unit,
    onReplyClick: (Int) -> Unit,
    onMoreClick: (Int) -> Unit,
    onProfileClick: (Int, IntRect) -> Unit,
    onMentionClick: (Int) -> Unit,
    onCommentClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isUploading: Boolean = false,
    postAuthorId: Int? = null,
    pendingReplies: List<Comment> = emptyList(),
    onMediaClick: (List<ViewerMediaItem>, Int) -> Unit = { _, _ -> },
    isVideoPlaying: Boolean = false
) {
    val horizontalPadding = 8.dp
    val avatarSize = 32.dp
    val replyAvatarSize = 24.dp
    val avatarSpacing = 12.dp
    val lineWidth = 1.5.dp
    val lineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    val parentLineX = horizontalPadding + avatarSize / 2
    // 답글 프로필 사진 위치 = 부모 댓글 본문 시작점
    val replyStartX = horizontalPadding + avatarSize + avatarSpacing
    val replyCurveEndX = parentLineX + 18.dp
    val replyIndent = replyStartX - horizontalPadding
    val curveTopLead = 12.dp

    val hasReplies = comment.replyCount > 0
    val isExpanded = expandedReplies != null

    // 첫 답글이 작성자 답글이면 바로 표시
    val firstReply = comment.firstReply
    val showAuthorReplyInline = !isExpanded && !comment.isBlocked &&
        firstReply != null && postAuthorId != null && firstReply.author.id == postAuthorId
    val showViewReplies = !isExpanded && !comment.isBlocked && hasReplies &&
        !(showAuthorReplyInline && comment.replyCount <= 1)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        // 메인 댓글
        CommentItem(
            authorName = comment.author.name,
            authorRole = comment.author.role,
            authorAvatarUrl = comment.author.smallAvatarUrl,
            content = comment.content,
            mentions = comment.mentions,
            createdAt = comment.createdAt,
            likeCount = comment.likeCount,
            isLiked = comment.isLiked,
            isBlocked = comment.isBlocked,
            isBlinded = comment.isBlinded,
            isDeleted = comment.isDeleted,
            showLine = hasReplies && !comment.isBlocked,
            mediaAttachments = comment.mediaAttachments,
            replyCount = comment.replyCount,
            horizontalPadding = horizontalPadding,
            avatarSize = avatarSize,
            avatarSpacing = avatarSpacing,
            lineWidth = lineWidth,
            lineColor = lineColor,
            // 곡선이 바로 이어지게 여백 없음
            lineBottomSpacing = 0.dp,
            isUploading = isUploading,
            onLikeClick = { onLikeClick(comment.id) },
            onReplyClick = { onReplyClick(comment.id) },
            onMoreClick = { onMoreClick(comment.id) },
            onProfileClick = { offset -> if (!comment.author.isDeleted) onProfileClick(comment.author.id, offset) },
            onMentionClick = onMentionClick,
            onCommentClick = if (isUploading) null else {
                { onCommentClick(comment.id) }
            },
            onMediaClick = { index ->
                onMediaClick(comment.toViewerItems(), index)
            },
            isVideoPlaying = isVideoPlaying
        )

        // 작성자의 첫 답글
        if (showAuthorReplyInline) {
            ReplyCurveContainer(
                parentLineX = parentLineX,
                curveEndX = replyCurveEndX,
                avatarCenterY = curveTopLead + replyAvatarSize / 2,
                topLead = curveTopLead,
                lineColor = lineColor,
                lineWidth = lineWidth
            ) {
                CommentItem(
                    postAuthorId = postAuthorId,
                    comment = firstReply,
                    onProfileClick = onProfileClick,
                    onMentionClick = onMentionClick,
                    onLikeClick = onLikeClick,
                    onReplyClick = onReplyClick,
                    onMoreClick = onMoreClick,
                    onCommentClick = onCommentClick,
                    showLine = comment.replyCount > 1,
                    indentStart = replyIndent,
                    avatarSize = replyAvatarSize,
                    onMediaClick = onMediaClick,
                    isVideoPlaying = isVideoPlaying
                )
            }
        }

        // 답글 보기 버튼
        if (showViewReplies) {
            val previewAvatarSize = 20.dp
            val borderWidth = 2.dp
            val overlapOffset = 10.dp
            val backgroundColor = MaterialTheme.colorScheme.background
            // 미리보기 목록에 첫 답글 작성자가 없어 직접 추가
            val previewUsers = if (showAuthorReplyInline) {
                comment.replyPreviewUsers.take(2)
            } else {
                val firstAuthorPreview = firstReply?.author?.let {
                    UserPreview(id = it.id, avatarUrl = it.avatarUrl, avatarThumbUrl = it.avatarThumbUrl)
                }
                (listOfNotNull(firstAuthorPreview) + comment.replyPreviewUsers).take(2)
            }
            val stackWidth = overlapOffset * previewUsers.size + previewAvatarSize

            // 답글 보기 행
            val viewRepliesContent: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = onExpandReplies
                        )
                        .padding(start = replyStartX, end = horizontalPadding)
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 왼쪽: 겹친 프로필 사진
                    Box(
                        modifier = Modifier
                            .width(stackWidth)
                            .height(previewAvatarSize)
                    ) {
                        previewUsers.forEachIndexed { index, user ->
                            AsyncImage(
                                model = user.smallAvatarUrl,
                                contentDescription = "답글 작성자",
                                modifier = Modifier
                                    .offset(x = overlapOffset * index)
                                    .size(previewAvatarSize)
                                    .border(borderWidth, backgroundColor, CircleShape)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentScale = ContentScale.Crop,
                                placeholder = painterResource(R.drawable.ic_profile_placeholder),
                                error = painterResource(R.drawable.ic_profile_placeholder),
                                fallback = painterResource(R.drawable.ic_profile_placeholder)
                            )
                        }

                        val iconOffsetX = overlapOffset * previewUsers.size
                        if (isLoadingReplies) {
                            Box(
                                modifier = Modifier
                                    .offset(x = iconOffsetX)
                                    .size(previewAvatarSize)
                                    .border(borderWidth, backgroundColor, CircleShape)
                                    .background(backgroundColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 1.dp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow_down_circle),
                                contentDescription = "답글 보기",
                                modifier = Modifier
                                    .offset(x = iconOffsetX)
                                    .size(previewAvatarSize)
                                    .border(borderWidth, backgroundColor, CircleShape)
                                    .clip(CircleShape),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // 답글 보기
                    Text(
                        text = "답글 보기",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 곡선은 한 번만 사용
            if (showAuthorReplyInline) {
                viewRepliesContent()
            } else {
                ReplyCurveContainer(
                    parentLineX = parentLineX,
                    curveEndX = replyCurveEndX,
                    avatarCenterY = curveTopLead + previewAvatarSize / 2,
                    topLead = curveTopLead,
                    lineColor = lineColor,
                    lineWidth = lineWidth,
                    content = viewRepliesContent
                )
            }
        }

        // 펼친 답글 + 업로드 중인 답글
        if ((isExpanded && expandedReplies.isNotEmpty()) || pendingReplies.isNotEmpty()) {
            // 위에 답글이 있으면 곡선은 이미 사용됨
            val firstReplyConsumed = !expandedReplies.isNullOrEmpty() ||
                showAuthorReplyInline || showViewReplies

            Column {
                expandedReplies?.forEachIndexed { index, reply ->
                    val isLast = index == expandedReplies.lastIndex &&
                        !hasMoreReplies && pendingReplies.isEmpty()
                    val replyContent: @Composable () -> Unit = {
                        CommentItem(
                            isPostAuthorReply = reply.parentCommentId != null && reply.author.id == postAuthorId,
                            authorName = reply.author.name,
                            authorRole = reply.author.role,
                            authorAvatarUrl = reply.author.smallAvatarUrl,
                            content = reply.content,
                            mentions = reply.mentions,
                            createdAt = reply.createdAt,
                            likeCount = reply.likeCount,
                            isLiked = reply.isLiked,
                            isBlocked = reply.isBlocked,
                            isBlinded = reply.isBlinded,
                            isDeleted = reply.isDeleted,
                            showLine = !isLast,
                            replyCount = reply.replyCount,
                            mediaAttachments = reply.mediaAttachments,
                            horizontalPadding = horizontalPadding,
                            indentStart = replyIndent,
                            avatarSize = replyAvatarSize,
                            avatarSpacing = avatarSpacing,
                            lineWidth = lineWidth,
                            lineColor = lineColor,
                            onLikeClick = { onLikeClick(reply.id) },
                            onReplyClick = { onReplyClick(reply.id) },
                            onMoreClick = { onMoreClick(reply.id) },
                            onProfileClick = { offset -> if (!reply.author.isDeleted) onProfileClick(reply.author.id, offset) },
                            onMentionClick = onMentionClick,
                            onCommentClick = { onCommentClick(reply.id) },
                            onMediaClick = { mediaIndex ->
                                onMediaClick(reply.toViewerItems(), mediaIndex)
                            },
                            isVideoPlaying = isVideoPlaying
                        )
                    }
                    // 첫 답글에만 곡선
                    if (index == 0) {
                        ReplyCurveContainer(
                            parentLineX = parentLineX,
                            curveEndX = replyCurveEndX,
                            avatarCenterY = curveTopLead + replyAvatarSize / 2,
                            topLead = curveTopLead,
                            lineColor = lineColor,
                            lineWidth = lineWidth,
                            content = replyContent
                        )
                    } else {
                        replyContent()
                    }
                }

                // 더 보기 버튼
                if (isExpanded && hasMoreReplies) {
                    val previewAvatarSize = 20.dp
                    val borderWidth = 2.dp
                    val backgroundColor = MaterialTheme.colorScheme.background

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                onClick = onLoadMoreReplies
                            )
                            .padding(start = replyStartX, end = horizontalPadding)
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 왼쪽: 아이콘
                        Box(
                            modifier = Modifier
                                .width(replyAvatarSize)
                                .height(previewAvatarSize),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLoadingReplies) {
                                Box(
                                    modifier = Modifier
                                        .size(previewAvatarSize)
                                        .border(borderWidth, backgroundColor, CircleShape)
                                        .background(backgroundColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 1.dp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_arrow_down_circle),
                                    contentDescription = "더 보기",
                                    modifier = Modifier
                                        .size(previewAvatarSize)
                                        .border(borderWidth, backgroundColor, CircleShape)
                                        .clip(CircleShape),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(avatarSpacing))

                        Text(
                            text = "답글 더 보기",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 업로드 중인 답글
                pendingReplies.forEachIndexed { index, reply ->
                    val pendingContent: @Composable () -> Unit = {
                        CommentItem(
                            postAuthorId = postAuthorId,
                            comment = reply,
                            onProfileClick = { _, _ -> },
                            onMentionClick = {},
                            onLikeClick = {},
                            onReplyClick = {},
                            onMoreClick = {},
                            showLine = index < pendingReplies.lastIndex,
                            indentStart = replyIndent,
                            avatarSize = replyAvatarSize,
                            isUploading = true,
                            onMediaClick = onMediaClick,
                            isVideoPlaying = isVideoPlaying
                        )
                    }
                    if (index == 0 && !firstReplyConsumed) {
                        ReplyCurveContainer(
                            parentLineX = parentLineX,
                            curveEndX = replyCurveEndX,
                            avatarCenterY = curveTopLead + replyAvatarSize / 2,
                            topLead = curveTopLead,
                            lineColor = lineColor,
                            lineWidth = lineWidth,
                            content = pendingContent
                        )
                    } else {
                        pendingContent()
                    }
                }
            }
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostCommentThreadItemPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PostCommentThreadItem(
                comment = Comment(
                    id = 1,
                    postId = 1,
                    author = Author(
                        id = 1,
                        username = "user1",
                        displayName = "사용자1",
                        avatarUrl = null
                    ),
                    content = "좋은 글이네요! 많이 배워갑니다.",
                    parentCommentId = null,
                    replyCount = 3,
                    likeCount = 5,
                    isLiked = false,
                    isBlocked = false,
                    firstReply = null,
                    replyPreviewUsers = listOf(
                        UserPreview(id = 2, avatarUrl = null),
                        UserPreview(id = 3, avatarUrl = null)
                    ),
                    createdAt = System.currentTimeMillis(),
                ),
                expandedReplies = null,
                isLoadingReplies = false,
                hasMoreReplies = false,
                onExpandReplies = {},
                onLoadMoreReplies = {},
                onLikeClick = {},
                onReplyClick = {},
                onMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {},
                onCommentClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostCommentThreadItemExpandedPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PostCommentThreadItem(
                comment = Comment(
                    id = 1,
                    postId = 1,
                    author = Author(
                        id = 1,
                        username = "user1",
                        displayName = "사용자1",
                        avatarUrl = null
                    ),
                    content = "좋은 글이네요! 많이 배워갑니다.",
                    parentCommentId = null,
                    replyCount = 2,
                    likeCount = 5,
                    isLiked = true,
                    isBlocked = false,
                    createdAt = System.currentTimeMillis(),
                ),
                expandedReplies = listOf(
                    Comment(
                        id = 2,
                        postId = 1,
                        author = Author(
                            id = 2,
                            username = "user2",
                            displayName = "사용자2",
                            avatarUrl = null
                        ),
                        content = "감사합니다! 더 좋은 글로 보답하겠습니다.",
                        parentCommentId = 1,
                        replyCount = 0,
                        likeCount = 2,
                        isLiked = false,
                        isBlocked = false,
                        createdAt = System.currentTimeMillis(),
                    ),
                    Comment(
                        id = 3,
                        postId = 1,
                        author = Author(
                            id = 3,
                            username = "user3",
                            displayName = "사용자3",
                            avatarUrl = null
                        ),
                        content = "저도 많이 배워가요!",
                        parentCommentId = 1,
                        replyCount = 0,
                        likeCount = 1,
                        isLiked = true,
                        isBlocked = false,
                        createdAt = System.currentTimeMillis(),
                    )
                ),
                isLoadingReplies = false,
                hasMoreReplies = true,
                onExpandReplies = {},
                onLoadMoreReplies = {},
                onLikeClick = {},
                onReplyClick = {},
                onMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {},
                onCommentClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostCommentThreadItemLoadingPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PostCommentThreadItem(
                comment = Comment(
                    id = 1,
                    postId = 1,
                    author = Author(
                        id = 1,
                        username = "user1",
                        displayName = "사용자1",
                        avatarUrl = null
                    ),
                    content = "좋은 글이네요!",
                    parentCommentId = null,
                    replyCount = 3,
                    likeCount = 5,
                    isLiked = false,
                    isBlocked = false,
                    replyPreviewUsers = listOf(
                        UserPreview(id = 2, avatarUrl = null)
                    ),
                    createdAt = System.currentTimeMillis(),
                ),
                expandedReplies = null,
                isLoadingReplies = true,
                hasMoreReplies = false,
                onExpandReplies = {},
                onLoadMoreReplies = {},
                onLikeClick = {},
                onReplyClick = {},
                onMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {},
                onCommentClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostCommentThreadItemWithImagesPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PostCommentThreadItem(
                comment = Comment(
                    id = 1,
                    postId = 1,
                    author = Author(
                        id = 1,
                        username = "user1",
                        displayName = "사용자1",
                        avatarUrl = null
                    ),
                    content = "이미지가 포함된 댓글입니다.",
                    mediaAttachments = listOf(
                        MediaItem(id = 1, type = MediaType.IMAGE, url = "https://picsum.photos/400/300", thumbnailUrl = null),
                        MediaItem(id = 2, type = MediaType.IMAGE, url = "https://picsum.photos/400/301", thumbnailUrl = null),
                        MediaItem(id = 3, type = MediaType.IMAGE, url = "https://picsum.photos/400/302", thumbnailUrl = null)
                    ),
                    parentCommentId = null,
                    replyCount = 2,
                    likeCount = 10,
                    isLiked = true,
                    isBlocked = false,
                    replyPreviewUsers = listOf(
                        UserPreview(id = 2, avatarUrl = null),
                        UserPreview(id = 3, avatarUrl = null)
                    ),
                    createdAt = System.currentTimeMillis(),
                ),
                expandedReplies = null,
                isLoadingReplies = false,
                hasMoreReplies = false,
                onExpandReplies = {},
                onLoadMoreReplies = {},
                onLikeClick = {},
                onReplyClick = {},
                onMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {},
                onCommentClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostCommentThreadItemWithVideoPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PostCommentThreadItem(
                comment = Comment(
                    id = 1,
                    postId = 1,
                    author = Author(
                        id = 1,
                        username = "user1",
                        displayName = "사용자1",
                        avatarUrl = null
                    ),
                    content = "동영상이 포함된 댓글입니다.",
                    mediaAttachments = listOf(
                        MediaItem(id = 1, type = MediaType.VIDEO, url = "https://example.com/video.mp4", thumbnailUrl = null)
                    ),
                    parentCommentId = null,
                    replyCount = 1,
                    likeCount = 5,
                    isLiked = false,
                    isBlocked = false,
                    createdAt = System.currentTimeMillis(),
                ),
                expandedReplies = null,
                isLoadingReplies = false,
                hasMoreReplies = false,
                onExpandReplies = {},
                onLoadMoreReplies = {},
                onLikeClick = {},
                onReplyClick = {},
                onMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {},
                onCommentClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostCommentThreadItemBlockedPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PostCommentThreadItem(
                comment = Comment(
                    id = 1,
                    postId = 1,
                    author = Author(
                        id = 1,
                        username = "blocked_user",
                        displayName = "차단된 사용자",
                        avatarUrl = null
                    ),
                    content = "이 댓글은 차단된 사용자의 댓글입니다.",
                    parentCommentId = null,
                    replyCount = 0,
                    likeCount = 0,
                    isLiked = false,
                    isBlocked = true,
                    createdAt = System.currentTimeMillis(),
                ),
                expandedReplies = null,
                isLoadingReplies = false,
                hasMoreReplies = false,
                onExpandReplies = {},
                onLoadMoreReplies = {},
                onLikeClick = {},
                onReplyClick = {},
                onMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {},
                onCommentClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostCommentThreadItemNoRepliesPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PostCommentThreadItem(
                comment = Comment(
                    id = 1,
                    postId = 1,
                    author = Author(
                        id = 1,
                        username = "user1",
                        displayName = "사용자1",
                        avatarUrl = null
                    ),
                    content = "아직 답글이 없는 댓글입니다.",
                    parentCommentId = null,
                    replyCount = 0,
                    likeCount = 2,
                    isLiked = true,
                    isBlocked = false,
                    createdAt = System.currentTimeMillis(),
                ),
                expandedReplies = null,
                isLoadingReplies = false,
                hasMoreReplies = false,
                onExpandReplies = {},
                onLoadMoreReplies = {},
                onLikeClick = {},
                onReplyClick = {},
                onMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {},
                onCommentClick = {}
            )
        }
    }
}
