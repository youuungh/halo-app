package com.ninezero.halo.feature.feed.presentation.post_detail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.badge.SecretPostBadge
import com.ninezero.halo.core.ui.components.badge.VerifiedBadge
import com.ninezero.halo.core.ui.components.button.FollowButton
import com.ninezero.halo.core.ui.components.button.LikeButton
import com.ninezero.halo.core.ui.components.button.ReactionButton
import com.ninezero.halo.core.ui.components.post.BlindedPostNotice
import com.ninezero.halo.core.ui.components.post.PostLayout
import com.ninezero.halo.core.ui.components.post.PostMediaAttachments
import com.ninezero.halo.core.ui.components.text.buildHashtagAnnotatedString
import com.ninezero.halo.core.ui.components.viewer.LocalViewerOverlayHostState
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.util.toFormattedNumber
import com.ninezero.halo.core.util.toRelativeTime
import com.ninezero.halo.feature.feed.domain.model.Author
import com.ninezero.halo.feature.feed.domain.model.Post

@Composable
fun PostContentSection(
    post: Post,
    isFollowing: Boolean,
    showFollowingButton: Boolean,
    isOwnPost: Boolean,
    onAuthorSectionPositioned: (Int) -> Unit,
    onProfileClick: () -> Unit,
    onFollowClick: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    modifier: Modifier = Modifier,
    onShareClick: () -> Unit = {},
    onMediaClick: (index: Int) -> Unit = {},
    isVideoPlaying: Boolean = false,
    showMedia: Boolean = true,  // 뷰어 시트에서는 숨김
    onMoreClick: (() -> Unit)? = null,  // 뷰어 시트에서만 사용
    showViewCount: Boolean = false
) {

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // 블라인드 글은 작성자에게만 보임
        if (post.isBlinded) {
            BlindedPostNotice()
        }
        // 프로필 섹션
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PostLayout.SidePadding)
                .heightIn(min = 48.dp)  // 팔로우 버튼이 없어도 같은 높이
                .onGloballyPositioned { coordinates ->
                    val bottom = coordinates.size.height
                    onAuthorSectionPositioned(bottom)
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = post.author.smallAvatarUrl,
                contentDescription = "프로필 이미지",
                modifier = Modifier
                    .size(PostLayout.AvatarSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        enabled = !post.author.isDeleted,
                        onClick = onProfileClick
                    ),
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.ic_profile_placeholder),
                error = painterResource(R.drawable.ic_profile_placeholder),
                fallback = painterResource(R.drawable.ic_profile_placeholder)
            )

            Spacer(modifier = Modifier.width(PostLayout.AvatarSpacing))

            // 이름 + 시간
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = post.author.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                VerifiedBadge(role = post.author.role, size = 14.dp)

                Text(
                    text = " · ${post.createdAt.toRelativeTime()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (post.isSecret) SecretPostBadge()
            }

            // 팔로우 버튼, 방금 팔로우한 경우만 팔로잉으로 표시
            if (!isOwnPost && (!isFollowing || showFollowingButton)) {
                FollowButton(isFollowing = isFollowing, onClick = onFollowClick)
            }

            if (onMoreClick != null) {
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedCircleIconButton(
                    icon = painterResource(R.drawable.ic_ellipsis_horizontal),
                    contentDescription = "더보기",
                    onClick = onMoreClick
                )
            }
        }

        // 본문
        if (post.content.isNotBlank() || post.mediaAttachments.isEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))

            val tagColor = MaterialTheme.colorScheme.onSurfaceVariant
            val annotatedContent = remember(post.content, tagColor) {
                buildHashtagAnnotatedString(post.content, tagColor)
            }
            Text(
                text = annotatedContent,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = PostLayout.SidePadding)
            )
        }

        // 미디어 첨부
        if (showMedia && post.mediaAttachments.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            // 동영상 뷰어가 열려 있으면 인라인 재생 정지
            val overlayOpen = LocalViewerOverlayHostState.current?.pauseInlineVideo ?: false
            PostMediaAttachments(
                attachments = post.mediaAttachments,
                startPadding = PostLayout.SidePadding,
                endPadding = PostLayout.SidePadding,
                isVideoPlaying = isVideoPlaying && !overlayOpen,
                onMediaClick = onMediaClick
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 액션 버튼
        val actionsEnabled = !post.isBlinded

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PostLayout.SidePadding),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LikeButton(
                isLiked = post.isLiked,
                count = post.likeCount,
                onClick = onLikeClick,
                enabled = actionsEnabled
            )

            ReactionButton(
                icon = R.drawable.ic_post_comment,
                contentDescription = "댓글",
                count = post.commentCount,
                onClick = onCommentClick,
                enabled = actionsEnabled
            )

            if (!post.isSecret) {
                ReactionButton(
                    icon = R.drawable.ic_post_send,
                    contentDescription = "공유",
                    count = post.shareCount,
                    onClick = onShareClick,
                    enabled = actionsEnabled
                )
            }

            if (showViewCount) {
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "조회 ${post.viewCount.toFormattedNumber()}회",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@HaloLightDarkPreview
@Composable
private fun PostContentSectionPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PostContentSection(
                post = Post(
                    id = 1,
                    content = "testtesttesttesttesttesttesttesttesttesttesttesttesttesttesttesttesttest",
                    author = Author(
                        id = 1,
                        username = "developer",
                        displayName = "개발자",
                        avatarUrl = null
                    ),
                    mediaAttachments = emptyList(),
                    likeCount = 42,
                    commentCount = 15,
                    viewCount = 1240,
                    isLiked = true,
                    isBookmarked = false,
                    createdAt = System.currentTimeMillis() - 3600000,
                ),
                isFollowing = false,
                showFollowingButton = false,
                isOwnPost = false,
                onAuthorSectionPositioned = {},
                onProfileClick = {},
                onFollowClick = {},
                onLikeClick = {},
                onCommentClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostContentSectionFollowingPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PostContentSection(
                post = Post(
                    id = 1,
                    content = "팔로우 중인 사용자의 포스트입니다.",
                    author = Author(
                        id = 1,
                        username = "friend",
                        displayName = "친구",
                        avatarUrl = null
                    ),
                    mediaAttachments = emptyList(),
                    likeCount = 10,
                    commentCount = 5,
                    viewCount = 500,
                    isLiked = false,
                    isBookmarked = false,
                    createdAt = System.currentTimeMillis() - 7200000,
                ),
                isFollowing = true,
                showFollowingButton = true,
                isOwnPost = false,
                onAuthorSectionPositioned = {},
                onProfileClick = {},
                onFollowClick = {},
                onLikeClick = {},
                onCommentClick = {}
            )
        }
    }
}
