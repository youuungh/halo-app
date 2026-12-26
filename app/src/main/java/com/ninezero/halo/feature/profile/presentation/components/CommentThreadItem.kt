package com.ninezero.halo.feature.profile.presentation.components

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
import androidx.compose.foundation.layout.heightIn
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
import com.ninezero.halo.core.ui.components.badge.SecretPostBadge
import com.ninezero.halo.core.ui.components.badge.VerifiedBadge
import com.ninezero.halo.core.ui.components.button.LikeButton
import com.ninezero.halo.core.ui.components.button.ReactionButton
import com.ninezero.halo.core.ui.components.comment.CommentItem
import com.ninezero.halo.core.ui.components.comment.CommentMedia
import com.ninezero.halo.core.ui.components.overlay.CoverOverlay
import com.ninezero.halo.core.ui.components.overlay.CoverOverlayShape
import com.ninezero.halo.core.ui.components.overlay.LockedOverlay
import com.ninezero.halo.core.ui.components.popup.windowRect
import com.ninezero.halo.core.ui.components.post.PostLayout
import com.ninezero.halo.core.ui.components.text.buildHashtagAnnotatedString
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.ui.components.viewer.toViewerItems
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.util.toRelativeTime
import com.ninezero.halo.feature.feed.domain.model.MediaItem
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.profile.domain.model.CommentThread
import com.ninezero.halo.feature.profile.domain.model.ThreadComment
import com.ninezero.halo.feature.profile.domain.model.ThreadPost
import com.ninezero.halo.feature.profile.domain.model.ThreadUser
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/** 답글 탭 스레드 아이템 */
@Composable
fun CommentThreadItem(
    thread: CommentThread,
    onThreadClick: (Int) -> Unit,
    onDeletedPostClick: () -> Unit,
    onPostLikeClick: (Int) -> Unit,
    onPostCommentClick: (Int) -> Unit,
    onPostMoreClick: (Int) -> Unit,
    onCommentLikeClick: (Int) -> Unit,
    onCommentClick: (Int) -> Unit,
    onCommentMoreClick: (Int) -> Unit,
    onProfileClick: (Int, IntRect) -> Unit,
    onMentionClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onHiddenPostClick: () -> Unit = {},
    onMediaClick: (List<ViewerMediaItem>, Int, String) -> Unit = { _, _, _ -> },
    activeVideoKey: String? = null
) {

    val isSingleMyComment = thread.comments.size == 1 && thread.comments.first().isProfileUser
    val postMediaItems = thread.post.mediaAttachments
    val hasPostImages = postMediaItems.isNotEmpty()
    val isPostDeleted = thread.post.isDeleted
    val isPostHidden = thread.post.isHidden
    val isPostUnavailable = isPostDeleted || isPostHidden
    val isPostRestricted = !thread.post.canAccess && !isPostUnavailable
    val postHazeState = remember { HazeState() }

    // 같은 글이 여러 번 나와도 겹치지 않는 key
    val threadKey = thread.comments.lastOrNull()?.id ?: 0
    val postMediaOwnerKey = "thread$threadKey:post"

    var postAuthorProfilePosition by remember { mutableStateOf(IntRect.Zero) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = null,
                indication = null
            ) {
                when {
                    isPostDeleted -> onDeletedPostClick()
                    isPostHidden -> onHiddenPostClick()
                    else -> onThreadClick(thread.post.id)
                }
            }
            .padding(top = 12.dp)
    ) {
        // 내 댓글만 있으면 원글을 먼저 표시
        if (isSingleMyComment) {
            // 원글
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PostLayout.SidePadding)
                    .height(IntrinsicSize.Min)
            ) {
                // 왼쪽: 프로필 + 연결선
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(PostLayout.AvatarSize)
                ) {
                    if (isPostUnavailable) {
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
                            model = thread.post.author.smallAvatarUrl,
                            contentDescription = "포스트 작성자 프로필",
                            modifier = Modifier
                                .size(PostLayout.AvatarSize)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .onGloballyPositioned { coordinates ->
                                    postAuthorProfilePosition = coordinates.windowRect()
                                }
                                .clickable(enabled = !thread.post.author.isDeleted) {
                                    onProfileClick(thread.post.author.id, postAuthorProfilePosition)
                                },
                            contentScale = ContentScale.Crop,
                            placeholder = painterResource(R.drawable.ic_profile_placeholder),
                            error = painterResource(R.drawable.ic_profile_placeholder),
                            fallback = painterResource(R.drawable.ic_profile_placeholder)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .width(PostLayout.LineWidth)
                            .weight(1f)
                            .background(PostLayout.lineColor)
                    )
                }

                Spacer(modifier = Modifier.width(PostLayout.AvatarSpacing))

                // 오른쪽: 원글 내용
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isPostUnavailable || isPostRestricted) Modifier.heightIn(min = 80.dp) else Modifier)
                            .then(
                                if (isPostUnavailable || isPostRestricted) {
                                    Modifier.clip(CoverOverlayShape).hazeSource(state = postHazeState)
                                } else Modifier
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
                                    text = thread.post.author.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                VerifiedBadge(role = thread.post.author.role, size = 14.dp)
                                Text(
                                    text = " · ${thread.post.createdAt.toRelativeTime()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (thread.post.isSecret && !isPostUnavailable && !isPostRestricted) SecretPostBadge()
                            }
                            // 더보기 버튼
                            if (!isPostUnavailable && !isPostRestricted) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_ellipsis_horizontal),
                                    contentDescription = "더보기",
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable(
                                            interactionSource = null,
                                            indication = null,
                                            onClick = { onPostMoreClick(thread.post.id) }
                                        ),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 본문
                        if (thread.post.excerpt.isNotBlank()) {
                            val tagColor = MaterialTheme.colorScheme.onSurfaceVariant
                            val annotatedExcerpt = remember(thread.post.excerpt, tagColor) {
                                buildHashtagAnnotatedString(thread.post.excerpt, tagColor)
                            }
                            Text(
                                text = annotatedExcerpt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }

                    // 삭제된 포스트 오버레이
                    if (isPostDeleted) {
                        CoverOverlay(
                            hazeState = postHazeState,
                            icon = R.drawable.ic_delete,
                            label = "삭제된 포스트입니다",
                            contentDescription = "삭제됨"
                        )
                    }

                    // 숨겨진 포스트 오버레이
                    if (isPostHidden) {
                        CoverOverlay(
                            hazeState = postHazeState,
                            icon = R.drawable.ic_eye_off,
                            label = "유효하지 않은 포스트입니다",
                            contentDescription = "유효하지 않음"
                        )
                    }

                    // 잠금 포스트 오버레이
                    if (isPostRestricted) {
                        LockedOverlay(
                            hazeState = postHazeState,
                            icon = R.drawable.ic_lock,
                            label = if (thread.post.isSecret) "비밀글" else "${thread.post.requiredTier.label} 이상 멤버십 전용",
                            contentDescription = "잠금"
                        )
                    }
                }
            }

            // 미디어
            if (hasPostImages && !isPostUnavailable) {
                CommentMedia(
                    mediaAttachments = postMediaItems,
                    startPadding = PostLayout.ContentStart,
                    endPadding = PostLayout.SidePadding,
                    showLine = true,
                    linePadStart = PostLayout.LineStart,
                    onMediaClick = { index -> onMediaClick(thread.post.toViewerItems(), index, postMediaOwnerKey) },
                    isVideoPlaying = activeVideoKey == postVideoKey(thread.post.id),
                    mediaOwnerKey = postMediaOwnerKey
                )
            }

            if (!isPostUnavailable && !isPostRestricted) Box(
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

                // 좋아요·댓글 버튼
                Row(
                    modifier = Modifier
                        .padding(start = PostLayout.ContentStart, end = PostLayout.SidePadding)
                        .padding(top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LikeButton(
                        isLiked = thread.post.isLiked,
                        count = thread.post.likeCount,
                        onClick = { onPostLikeClick(thread.post.id) }
                    )

                    ReactionButton(
                        icon = R.drawable.ic_post_comment,
                        contentDescription = "댓글",
                        count = thread.post.commentCount,
                        onClick = { onPostCommentClick(thread.post.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        // 댓글 스레드
        thread.comments.forEachIndexed { index, comment ->
            val isLast = index == thread.comments.lastIndex
            val showLine = !isLast
            val commentMediaOwnerKey = "thread$threadKey:c${comment.id}"

            // 누구에게 단 답글인지 표시
            val replyToText = if (!comment.isProfileUser && !isSingleMyComment) {
                val replyTarget = comment.replyTo ?: thread.post.author
                "${replyTarget.name}님에게 남긴 답글"
            } else null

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
                showLine = showLine,
                mediaAttachments = comment.mediaAttachments,
                replyCount = comment.replyCount,
                replyToText = replyToText,
                authorFontWeight = if (comment.isProfileUser) FontWeight.Bold else FontWeight.SemiBold,
                avatarSize = PostLayout.AvatarSize,
                onLikeClick = { onCommentLikeClick(comment.id) },
                // 답글 버튼도 댓글 상세로 이동
                onReplyClick = { onCommentClick(comment.id) },
                onCommentClick = { onCommentClick(comment.id) },
                onMoreClick = { onCommentMoreClick(comment.id) },
                onProfileClick = { offset -> if (!comment.author.isDeleted) onProfileClick(comment.author.id, offset) },
                onMentionClick = onMentionClick,
                onMediaClick = { index ->
                    onMediaClick(comment.toViewerItems(), index, commentMediaOwnerKey)
                },
                isVideoPlaying = activeVideoKey == commentVideoKey(comment.id),
                mediaOwnerKey = commentMediaOwnerKey
            )
        }
    }
}

private fun ThreadPost.toViewerItems(): List<ViewerMediaItem> = mediaAttachments.toViewerItems().map {
    it.copy(postId = id, authorName = author.name, createdAt = createdAt)
}

private fun ThreadComment.toViewerItems(): List<ViewerMediaItem> = mediaAttachments.toViewerItems().map {
    it.copy(commentId = id, authorName = author.name, createdAt = createdAt)
}

@HaloLightDarkPreview
@Composable
private fun CommentThreadItemPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CommentThreadItem(
                thread = CommentThread(
                    comments = listOf(
                        ThreadComment(
                            id = 1,
                            content = "원글입니다. 좋은 하루 되세요!",
                            author = ThreadUser(
                                id = 2,
                                username = "user1",
                                displayName = "사용자1",
                                avatarUrl = null
                            ),
                            replyTo = null,
                            createdAt = System.currentTimeMillis() - 7200000,
                            likeCount = 5,
                            replyCount = 2,
                            isLiked = false,
                            isProfileUser = false
                        ),
                        ThreadComment(
                            id = 2,
                            content = "정말 좋은 포스트네요! 많은 도움이 되었습니다.",
                            author = ThreadUser(
                                id = 1,
                                username = "me",
                                displayName = "나",
                                avatarUrl = null
                            ),
                            replyTo = ThreadUser(
                                id = 2,
                                username = "user1",
                                displayName = "사용자1",
                                avatarUrl = null
                            ),
                            createdAt = System.currentTimeMillis() - 3600000,
                            likeCount = 3,
                            replyCount = 1,
                            isLiked = true,
                            isProfileUser = true
                        )
                    ),
                    post = ThreadPost(
                        id = 1,
                        excerpt = "오늘 새로운 프로젝트를 시작했습니다. 많은 관심 부탁드려요!",
                        mediaAttachments = emptyList(),
                        author = ThreadUser(
                            id = 3,
                            username = "creator",
                            displayName = "크리에이터",
                            avatarUrl = null
                        )
                    )
                ),
                onThreadClick = {},
                onDeletedPostClick = {},
                onPostLikeClick = {},
                onPostCommentClick = {},
                onPostMoreClick = {},
                onCommentLikeClick = {},
                onCommentClick = {},
                onCommentMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun CommentThreadItemSingleCommentPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CommentThreadItem(
                thread = CommentThread(
                    comments = listOf(
                        ThreadComment(
                            id = 1,
                            content = "정말 멋진 사진이네요! 제주도 언제 가보고 싶었는데 이 사진 보니까 더 가고 싶어졌어요 😊",
                            author = ThreadUser(
                                id = 1,
                                username = "me",
                                displayName = "나",
                                avatarUrl = null
                            ),
                            replyTo = null,
                            createdAt = System.currentTimeMillis() - 3600000,
                            likeCount = 2,
                            replyCount = 0,
                            isLiked = false,
                            isProfileUser = true
                        )
                    ),
                    post = ThreadPost(
                        id = 1,
                        excerpt = "제주도 성산일출봉에서 찍은 일출 사진입니다. 새벽 5시에 일어나서 찍었어요!",
                        mediaAttachments = listOf(
                            MediaItem(id = 1, type = MediaType.IMAGE, url = "https://picsum.photos/400/300", thumbnailUrl = null),
                            MediaItem(id = 2, type = MediaType.IMAGE, url = "https://picsum.photos/401/300", thumbnailUrl = null)
                        ),
                        author = ThreadUser(
                            id = 2,
                            username = "traveler",
                            displayName = "여행자",
                            avatarUrl = null
                        ),
                        createdAt = System.currentTimeMillis() - 86400000,
                        likeCount = 24,
                        commentCount = 5,
                        isLiked = true
                    )
                ),
                onThreadClick = {},
                onDeletedPostClick = {},
                onPostLikeClick = {},
                onPostCommentClick = {},
                onPostMoreClick = {},
                onCommentLikeClick = {},
                onCommentClick = {},
                onCommentMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun CommentThreadItemSingleCommentNoImagePreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CommentThreadItem(
                thread = CommentThread(
                    comments = listOf(
                        ThreadComment(
                            id = 1,
                            content = "좋은 글 감사합니다! 많은 도움이 됐어요.",
                            author = ThreadUser(
                                id = 1,
                                username = "me",
                                displayName = "나",
                                avatarUrl = null
                            ),
                            replyTo = null,
                            createdAt = System.currentTimeMillis() - 7200000,
                            likeCount = 5,
                            replyCount = 1,
                            isLiked = true,
                            isProfileUser = true
                        )
                    ),
                    post = ThreadPost(
                        id = 1,
                        excerpt = "오늘 배운 Kotlin 코루틴 정리입니다. suspend 함수와 Flow에 대해 알아보았어요.",
                        mediaAttachments = emptyList(),
                        author = ThreadUser(
                            id = 3,
                            username = "developer",
                            displayName = "개발자",
                            avatarUrl = null
                        ),
                        createdAt = System.currentTimeMillis() - 3600000,
                        likeCount = 15,
                        commentCount = 3,
                        isLiked = false
                    )
                ),
                onThreadClick = {},
                onDeletedPostClick = {},
                onPostLikeClick = {},
                onPostCommentClick = {},
                onPostMoreClick = {},
                onCommentLikeClick = {},
                onCommentClick = {},
                onCommentMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun CommentThreadItemBlockedPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CommentThreadItem(
                thread = CommentThread(
                    comments = listOf(
                        ThreadComment(
                            id = 1,
                            content = "",
                            author = ThreadUser(
                                id = 2,
                                username = "blocked_user",
                                displayName = "차단된 사용자",
                                avatarUrl = null
                            ),
                            replyTo = null,
                            createdAt = System.currentTimeMillis() - 7200000,
                            likeCount = 0,
                            replyCount = 1,
                            isLiked = false,
                            isProfileUser = false,
                            isBlocked = true
                        ),
                        ThreadComment(
                            id = 2,
                            content = "내 답글입니다.",
                            author = ThreadUser(
                                id = 1,
                                username = "me",
                                displayName = "나",
                                avatarUrl = null
                            ),
                            replyTo = ThreadUser(
                                id = 2,
                                username = "blocked_user",
                                displayName = "차단된 사용자",
                                avatarUrl = null
                            ),
                            createdAt = System.currentTimeMillis() - 3600000,
                            likeCount = 1,
                            replyCount = 0,
                            isLiked = false,
                            isProfileUser = true
                        )
                    ),
                    post = ThreadPost(
                        id = 1,
                        excerpt = "포스트 내용입니다.",
                        mediaAttachments = listOf(
                            MediaItem(id = 1, type = MediaType.IMAGE, url = "https://example.com/image.jpg", thumbnailUrl = null)
                        ),
                        author = ThreadUser(
                            id = 3,
                            username = "author",
                            displayName = "작성자",
                            avatarUrl = null
                        )
                    )
                ),
                onThreadClick = {},
                onDeletedPostClick = {},
                onPostLikeClick = {},
                onPostCommentClick = {},
                onPostMoreClick = {},
                onCommentLikeClick = {},
                onCommentClick = {},
                onCommentMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun CommentThreadItemDeletedPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CommentThreadItem(
                thread = CommentThread(
                    comments = listOf(
                        ThreadComment(
                            id = 1,
                            content = "",
                            author = ThreadUser(
                                id = 2,
                                username = "deleted_user",
                                displayName = "삭제된 댓글 작성자",
                                avatarUrl = null
                            ),
                            replyTo = null,
                            createdAt = System.currentTimeMillis() - 7200000,
                            likeCount = 0,
                            replyCount = 1,
                            isLiked = false,
                            isProfileUser = false,
                            isDeleted = true
                        ),
                        ThreadComment(
                            id = 2,
                            content = "삭제된 댓글에 대한 내 답글입니다.",
                            author = ThreadUser(
                                id = 1,
                                username = "me",
                                displayName = "나",
                                avatarUrl = null
                            ),
                            replyTo = ThreadUser(
                                id = 2,
                                username = "deleted_user",
                                displayName = "삭제된 댓글 작성자",
                                avatarUrl = null
                            ),
                            createdAt = System.currentTimeMillis() - 3600000,
                            likeCount = 1,
                            replyCount = 0,
                            isLiked = false,
                            isProfileUser = true
                        )
                    ),
                    post = ThreadPost(
                        id = 1,
                        excerpt = "포스트 내용입니다.",
                        mediaAttachments = emptyList(),
                        author = ThreadUser(
                            id = 3,
                            username = "author",
                            displayName = "작성자",
                            avatarUrl = null
                        )
                    )
                ),
                onThreadClick = {},
                onDeletedPostClick = {},
                onPostLikeClick = {},
                onPostCommentClick = {},
                onPostMoreClick = {},
                onCommentLikeClick = {},
                onCommentClick = {},
                onCommentMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun CommentThreadItemDeletedPostPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CommentThreadItem(
                thread = CommentThread(
                    comments = listOf(
                        ThreadComment(
                            id = 1,
                            content = "삭제된 포스트에 남긴 내 댓글입니다.",
                            author = ThreadUser(
                                id = 1,
                                username = "me",
                                displayName = "나",
                                avatarUrl = null
                            ),
                            replyTo = null,
                            createdAt = System.currentTimeMillis() - 3600000,
                            likeCount = 2,
                            replyCount = 0,
                            isLiked = false,
                            isProfileUser = true
                        )
                    ),
                    post = ThreadPost(
                        id = 1,
                        excerpt = "",
                        mediaAttachments = emptyList(),
                        author = ThreadUser(
                            id = 2,
                            username = "deleted_author",
                            displayName = "삭제된 포스트 작성자",
                            avatarUrl = null
                        ),
                        createdAt = System.currentTimeMillis() - 86400000,
                        likeCount = 0,
                        commentCount = 0,
                        isLiked = false,
                        isDeleted = true
                    )
                ),
                onThreadClick = {},
                onDeletedPostClick = {},
                onPostLikeClick = {},
                onPostCommentClick = {},
                onPostMoreClick = {},
                onCommentLikeClick = {},
                onCommentClick = {},
                onCommentMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun CommentThreadItemCommentWithImagesPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CommentThreadItem(
                thread = CommentThread(
                    comments = listOf(
                        ThreadComment(
                            id = 1,
                            content = "이미지가 포함된 댓글입니다!",
                            mediaAttachments = listOf(
                                MediaItem(id = 1, type = MediaType.IMAGE, url = "https://picsum.photos/400/300", thumbnailUrl = null),
                                MediaItem(id = 2, type = MediaType.IMAGE, url = "https://picsum.photos/400/301", thumbnailUrl = null)
                            ),
                            author = ThreadUser(
                                id = 1,
                                username = "me",
                                displayName = "나",
                                avatarUrl = null
                            ),
                            replyTo = null,
                            createdAt = System.currentTimeMillis() - 3600000,
                            likeCount = 5,
                            replyCount = 0,
                            isLiked = true,
                            isProfileUser = true
                        )
                    ),
                    post = ThreadPost(
                        id = 1,
                        excerpt = "오늘 새로운 프로젝트를 시작했습니다!",
                        mediaAttachments = emptyList(),
                        author = ThreadUser(
                            id = 2,
                            username = "developer",
                            displayName = "개발자",
                            avatarUrl = null
                        ),
                        createdAt = System.currentTimeMillis() - 86400000,
                        likeCount = 10,
                        commentCount = 3,
                        isLiked = false
                    )
                ),
                onThreadClick = {},
                onDeletedPostClick = {},
                onPostLikeClick = {},
                onPostCommentClick = {},
                onPostMoreClick = {},
                onCommentLikeClick = {},
                onCommentClick = {},
                onCommentMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun CommentThreadItemCommentWithVideoPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            CommentThreadItem(
                thread = CommentThread(
                    comments = listOf(
                        ThreadComment(
                            id = 1,
                            content = "동영상이 포함된 댓글입니다!",
                            mediaAttachments = listOf(
                                MediaItem(id = 1, type = MediaType.VIDEO, url = "https://example.com/video.mp4", thumbnailUrl = null)
                            ),
                            author = ThreadUser(
                                id = 1,
                                username = "me",
                                displayName = "나",
                                avatarUrl = null
                            ),
                            replyTo = null,
                            createdAt = System.currentTimeMillis() - 3600000,
                            likeCount = 5,
                            replyCount = 0,
                            isLiked = true,
                            isProfileUser = true
                        )
                    ),
                    post = ThreadPost(
                        id = 1,
                        excerpt = "오늘 새로운 프로젝트를 시작했습니다!",
                        mediaAttachments = emptyList(),
                        author = ThreadUser(
                            id = 2,
                            username = "developer",
                            displayName = "개발자",
                            avatarUrl = null
                        ),
                        createdAt = System.currentTimeMillis() - 86400000,
                        likeCount = 10,
                        commentCount = 3,
                        isLiked = false
                    )
                ),
                onThreadClick = {},
                onDeletedPostClick = {},
                onPostLikeClick = {},
                onPostCommentClick = {},
                onPostMoreClick = {},
                onCommentLikeClick = {},
                onCommentClick = {},
                onCommentMoreClick = {},
                onProfileClick = { _, _ -> },
                onMentionClick = {}
            )
        }
    }
}
