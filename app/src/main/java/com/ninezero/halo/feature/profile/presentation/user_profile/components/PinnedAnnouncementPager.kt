package com.ninezero.halo.feature.profile.presentation.user_profile.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.badge.VerifiedBadge
import com.ninezero.halo.core.ui.components.button.LikeButton
import com.ninezero.halo.core.ui.components.button.ReactionButton
import com.ninezero.halo.core.ui.components.media.Avatar
import com.ninezero.halo.core.ui.components.popup.windowRect
import com.ninezero.halo.core.ui.components.section.CardThumbnail
import com.ninezero.halo.core.ui.components.section.CardThumbnailSize
import com.ninezero.halo.core.ui.components.section.PageTicks
import com.ninezero.halo.core.ui.components.section.cardThumbnailUrl
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.util.toRelativeTime
import com.ninezero.halo.feature.feed.domain.model.Author
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.feed.domain.model.Post

private val RowHeight = 20.dp

/** 옆으로 넘기는 커뮤니티 공지 */
@Composable
fun PinnedAnnouncementPager(
    posts: List<Post>,
    creatorName: String,
    onPostClick: (Int) -> Unit,
    onProfileClick: (Int, IntRect) -> Unit,
    onLikeClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (posts.isEmpty()) return

    val isInfinite = posts.size > 1
    val pagerState = rememberPagerState(
        initialPage = if (isInfinite) posts.size * 1000 else 0,
        pageCount = { if (isInfinite) Int.MAX_VALUE else posts.size }
    )

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val post = posts[page % posts.size]
            PinnedPost(
                post = post,
                creatorName = creatorName,
                onClick = { onPostClick(post.id) },
                onProfileClick = { onProfileClick(post.author.id, it) },
                onLikeClick = { onLikeClick(post.id) }
            )
        }

        if (isInfinite) {
            PageTicks(
                pagerState = pagerState,
                pageCount = posts.size,
                contentDescription = "공지 ${posts.size}개 중 ${pagerState.currentPage % posts.size + 1}번째",
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 10.dp)
            )
        }
    }
}

/** 고정 글 */
@Composable
private fun PinnedPost(
    post: Post,
    creatorName: String,
    onClick: () -> Unit,
    onProfileClick: (IntRect) -> Unit,
    onLikeClick: () -> Unit
) {
    val typography = MaterialTheme.typography
    val colorScheme = MaterialTheme.colorScheme
    // 글자 크기를 키워도 세 줄 높이 유지
    val density = LocalDensity.current
    val bodyHeight = max(CardThumbnailSize, with(density) { 60.sp.toDp() })
    val rowHeight = max(RowHeight, with(density) { 20.sp.toDp() })
    // 클릭할 때만 쓰는 값이라 state로 두지 않음
    val profilePosition = remember { object { var value = IntRect.Zero } }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            )
            .padding(start = 8.dp, top = 8.dp, end = 16.dp, bottom = 14.dp)
    ) {
        Avatar(
            model = post.author.smallAvatarUrl,
            size = 40.dp,
            contentDescription = "프로필 이미지",
            modifier = Modifier
                .onGloballyPositioned { profilePosition.value = it.windowRect() }
                .clickable(
                    interactionSource = null,
                    indication = null,
                    enabled = !post.author.isDeleted
                ) { onProfileClick(profilePosition.value) }
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.height(rowHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = post.author.name,
                        style = typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    VerifiedBadge(role = post.author.role, size = 14.dp)
                    Text(
                        text = " · ${post.createdAt.toRelativeTime()}",
                        style = typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .widthIn(max = 154.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_pin),
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "${creatorName}님이 고정",
                        style = typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .height(bodyHeight)
            ) {
                Text(
                    text = when {
                        !post.isRestricted -> post.content
                        post.isSecret -> "비밀글"
                        else -> "${post.requiredTier.label} 이상 멤버십 전용"
                    },
                    style = typography.bodyMedium,
                    color = if (post.isRestricted) colorScheme.onSurfaceVariant else colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val thumbnailUrl = post.cardThumbnailUrl()
                if (thumbnailUrl != null && !post.isRestricted) {
                    CardThumbnail(
                        url = thumbnailUrl,
                        isVideo = post.mediaAttachments.none { it.type == MediaType.IMAGE },
                        mediaCount = post.mediaAttachments.size,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.height(rowHeight),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LikeButton(
                    isLiked = post.isLiked,
                    count = post.likeCount,
                    onClick = onLikeClick
                )
                ReactionButton(
                    icon = R.drawable.ic_post_comment,
                    contentDescription = "댓글",
                    count = post.commentCount,
                    onClick = null
                )
            }
        }
    }
}

private val previewAuthor = Author(
    id = 1,
    username = "creator",
    displayName = "크리에이터",
    avatarUrl = "https://picsum.photos/200"
)

private val previewPosts = listOf(
    Post(
        id = 1,
        content = "[공지] 이번 주 라이브 방송 일정 안내드립니다!\n\n금요일 저녁 8시에 팬미팅 라이브가 있을 예정이에요. 많은 참여 부탁드려요~",
        author = previewAuthor,
        likeCount = 234,
        commentCount = 56,
        isPinned = true,
        isLiked = true,
        createdAt = System.currentTimeMillis() - 3600000,
    ),
    Post(
        id = 2,
        content = "[공지] 새 앨범 발매 기념 이벤트!\n\n멤버십 회원분들께 특별 포토카드를 증정합니다. 자세한 내용은 링크를 확인해주세요.",
        author = previewAuthor,
        likeCount = 189,
        commentCount = 42,
        isPinned = true,
        createdAt = System.currentTimeMillis() - 86400000,
    ),
    Post(
        id = 3,
        content = "[공지] 커뮤니티 이용 규칙을 꼭 확인해주세요. 서로 존중하는 문화를 만들어가요!",
        author = previewAuthor,
        likeCount = 128,
        commentCount = 23,
        isPinned = true,
        createdAt = System.currentTimeMillis() - 172800000,
    )
)

@HaloLightDarkPreview
@Composable
private fun PinnedAnnouncementPagerPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PinnedAnnouncementPager(
                posts = previewPosts,
                creatorName = "크리에이터",
                onPostClick = {},
                onProfileClick = { _, _ -> },
                onLikeClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PinnedAnnouncementPagerSinglePreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            PinnedAnnouncementPager(
                posts = listOf(previewPosts.first()),
                creatorName = "크리에이터",
                onPostClick = {},
                onProfileClick = { _, _ -> },
                onLikeClick = {}
            )
        }
    }
}
