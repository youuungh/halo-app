package com.ninezero.halo.core.ui.components.post

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.badge.VerifiedBadge
import com.ninezero.halo.core.ui.components.media.Avatar
import com.ninezero.halo.core.ui.components.overlay.LockedCover
import com.ninezero.halo.core.ui.components.overlay.LockedCoverLabel
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.util.toFormattedCount
import com.ninezero.halo.core.util.toRelativeTime
import com.ninezero.halo.feature.feed.domain.model.Author
import com.ninezero.halo.feature.feed.domain.model.Post
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionPlanTier

@Composable
fun LockedPostCard(
    post: Post,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            )
    ) {
        // 헤더
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .padding(top = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Avatar(
                model = post.author.smallAvatarUrl,
                size = 40.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                }

                val photoUrl = post.mediaAttachments.firstOrNull()?.url
                LockedCover(
                    photoUrl = photoUrl,
                    colorUrl = post.author.smallAvatarUrl.takeUnless { post.isSecret },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .heightIn(min = if (photoUrl != null) 180.dp else 0.dp)
                ) {
                    LockedCoverLabel(
                        title = if (post.isSecret) "비밀글" else "${post.requiredTier.label} 이상 멤버십 전용",
                        subtitle = if (post.isSecret) "크리에이터만 볼 수 있습니다" else "멤버십 가입하고 보기",
                        showArrow = !post.isSecret,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
            }
        }

        // 푸터, 카운트만
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = PostLayout.ContentStart, end = PostLayout.SidePadding, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(if (post.isLiked) R.drawable.ic_post_heart_filled else R.drawable.ic_post_heart),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = post.likeCount.toFormattedCount(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_post_comment),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = post.commentCount.toFormattedCount(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun LockedPostCardPreview() {
    val author = Author(id = 1, username = "creator1", displayName = "크리에이터", avatarUrl = null, role = "CREATOR")
    val createdAt = System.currentTimeMillis() - 3 * 60 * 60 * 1000L
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                LockedPostCard(
                    post = Post(
                        id = 1,
                        content = "",
                        author = author,
                        requiredTier = SubscriptionPlanTier.TIER1,
                        canAccess = false,
                        createdAt = createdAt
                    ),
                    onClick = {}
                )
                LockedPostCard(
                    post = Post(id = 2, content = "", author = author, isSecret = true, canAccess = false, createdAt = createdAt),
                    onClick = {}
                )
            }
        }
    }
}
