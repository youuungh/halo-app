package com.ninezero.halo.core.ui.components.section

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.media.rememberImageTone
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.overlay.LockedCover
import com.ninezero.halo.core.ui.components.overlay.LockedCoverLabel
import com.ninezero.halo.core.ui.components.post.LocalSubscribeRequester
import com.ninezero.halo.core.ui.components.snackbar.LocalSnackbarRelay
import com.ninezero.halo.core.ui.components.snackbar.showOrToast
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import com.ninezero.halo.core.util.toFormattedCount
import com.ninezero.halo.core.util.toFormattedDate
import com.ninezero.halo.feature.feed.domain.model.Author
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.feed.domain.model.Post

/** 가로 줄 포스트 썸네일 폭 */
private val PostThumbnailWidth = 256.dp
private val PostCardHeight = 130.dp

// 일반 카드보다 조금 넓게
internal val PinnedPostWidth = 288.dp
internal val CardThumbnailSize = 64.dp

@Composable
fun PostThumbnail(
    post: Post,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (post.isRestricted) {
        LockedPostThumbnail(post = post, modifier = modifier, width = PostThumbnailWidth)
        return
    }
    PostTextCard(post = post, onClick = onClick, modifier = modifier.width(PostThumbnailWidth))
}

@Composable
fun PostThumbnailListItem(
    post: Post,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (post.isRestricted) {
        LockedPostThumbnail(post = post, modifier = modifier, width = null)
        return
    }
    PostTextCard(post = post, onClick = onClick, modifier = modifier.fillMaxWidth())
}

/** 사진 색을 배경에 옅게 쓰는 고정 포스트 카드 */
@Composable
fun PinnedPostThumbnail(
    post: Post,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (post.isRestricted) {
        LockedPostThumbnail(post = post, modifier = modifier, width = PinnedPostWidth)
        return
    }
    val isDark = LocalIsDarkTheme.current
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val tone = rememberImageTone(post.cardThumbnailUrl())
    val background by animateColorAsState(
        targetValue = tone?.let { lerp(surfaceVariant, it, if (isDark) 0.24f else 0.14f) } ?: surfaceVariant,
        label = "pinnedBackground"
    )
    val subColor by animateColorAsState(
        targetValue = tone?.let { lerp(it, if (isDark) Color.White else Color.Black, if (isDark) 0.52f else 0.28f) }
            ?: MaterialTheme.colorScheme.onSurfaceVariant,
        label = "pinnedSub"
    )
    PostTextCard(
        post = post,
        onClick = onClick,
        modifier = modifier.width(PinnedPostWidth),
        background = background,
        subColor = subColor,
        label = label
    )
}

/** 글 왼쪽, 사진 오른쪽 위인 카드 */
@Composable
private fun PostTextCard(
    post: Post,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = MaterialTheme.colorScheme.surfaceVariant,
    subColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    label: String? = null
) {
    val thumbnailUrl = post.cardThumbnailUrl()
    val typography = MaterialTheme.typography
    val contentLines = 4 - (if (thumbnailUrl != null) 1 else 0) - (if (label != null) 1 else 0)

    Column(
        modifier = modifier
            .height(PostCardHeight)
            .bounceClick()
            .clip(MaterialTheme.shapes.medium)
            .background(background)
            .clickable(
                interactionSource = null,
                indication = null
            ) { onClick() }
            .padding(12.dp)
    ) {
        if (label != null) {
            Text(
                text = label,
                style = typography.labelSmall,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Row {
            Text(
                text = post.content,
                style = typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = contentLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (thumbnailUrl != null) {
                CardThumbnail(
                    url = thumbnailUrl,
                    isVideo = post.mediaAttachments.none { it.type == MediaType.IMAGE },
                    mediaCount = post.mediaAttachments.size,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        PostMetaRow(post = post, textStyle = typography.labelSmall.copy(color = subColor))
    }
}

/** 첫 이미지, 없으면 첫 동영상 포스터 */
internal fun Post.cardThumbnailUrl(): String? =
    mediaAttachments.firstOrNull { it.type == MediaType.IMAGE }?.let { it.thumbnailUrl ?: it.url }
        ?: mediaAttachments.firstOrNull { it.type == MediaType.VIDEO }?.thumbnailUrl

/** 카드 오른쪽 위 사진, 재생 표시나 남은 장수 */
@Composable
internal fun CardThumbnail(
    url: String,
    isVideo: Boolean,
    mediaCount: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(CardThumbnailSize)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        AsyncImage(
            model = url,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        val badgeModifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(4.dp)
            .height(18.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
        if (isVideo) {
            Box(modifier = badgeModifier.width(18.dp), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_play),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(9.dp)
                )
            }
        } else if (mediaCount > 1) {
            Box(modifier = badgeModifier.padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = "+${mediaCount - 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun PostMetaRow(post: Post, textStyle: TextStyle, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MetaCount(
            iconRes = if (post.isLiked) R.drawable.ic_post_heart_filled else R.drawable.ic_post_heart,
            text = post.likeCount.toFormattedCount(),
            textStyle = textStyle
        )
        MetaCount(iconRes = R.drawable.ic_post_comment, text = post.commentCount.toFormattedCount(), textStyle = textStyle)
        MetaCount(iconRes = R.drawable.ic_chart_column, text = post.viewCount.toFormattedCount(), textStyle = textStyle)
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = post.createdAt.toFormattedDate("MM.dd"),
            style = textStyle
        )
    }
}

@Composable
private fun MetaCount(iconRes: Int, text: String, textStyle: TextStyle) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            tint = textStyle.color
        )
        Text(
            text = text,
            style = textStyle
        )
    }
}

@Composable
private fun LockedPostThumbnail(
    post: Post,
    modifier: Modifier = Modifier,
    width: Dp? = null
) {
    val context = LocalContext.current
    val snackbarRelay = LocalSnackbarRelay.current
    val subscribeRequester = LocalSubscribeRequester.current

    LockedCover(
        photoUrl = post.mediaAttachments.firstOrNull()?.url,
        colorUrl = post.author.smallAvatarUrl.takeUnless { post.isSecret },
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .then(if (width == null) Modifier.fillMaxWidth() else Modifier.width(width))
            .height(PostCardHeight)
            .clickable(
                interactionSource = null,
                indication = null
            ) {
                if (post.isSecret) {
                    snackbarRelay.showOrToast(context, "크리에이터만 볼 수 있습니다")
                } else {
                    subscribeRequester(post.author.id, post.author.name)
                }
            }
    ) {
        LockedCoverLabel(
            title = if (post.isSecret) "비밀글" else "${post.requiredTier.label} 이상 멤버십 전용",
            iconSize = 18.dp
        )
    }
}

@Composable
fun PostThumbnailSkeleton(
    modifier: Modifier = Modifier,
    width: Dp = PostThumbnailWidth
) {
    Box(
        modifier = modifier
            .width(width)
            .height(PostCardHeight)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

private val previewAuthor = Author(
    id = 1,
    username = "creator",
    displayName = "크리에이터",
    avatarUrl = null
)

private val previewPost = Post(
    id = 1,
    content = "오늘의 일상을 공유합니다! 정말 좋은 하루였어요",
    author = previewAuthor,
    mediaAttachments = emptyList(),
    likeCount = 1234,
    commentCount = 56,
    viewCount = 9876,
    createdAt = System.currentTimeMillis(),
)

private val previewPostNoImage = Post(
    id = 2,
    content = "이미지가 없는 텍스트 포스트입니다.",
    author = previewAuthor,
    mediaAttachments = emptyList(),
    likeCount = 42,
    commentCount = 3,
    viewCount = 150,
    createdAt = System.currentTimeMillis() - 86400000 * 7,
)

@HaloLightDarkPreview
@Composable
private fun PostThumbnailWithImagePreview() {
    HaloTheme {
        Surface {
            PostThumbnail(
                post = previewPost,
                onClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostThumbnailPlaceholderPreview() {
    HaloTheme {
        Surface {
            PostThumbnail(
                post = previewPostNoImage,
                onClick = {}
            )
        }
    }
}
