package com.ninezero.halo.core.ui.components.button

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.modifiers.likePop
import com.ninezero.halo.core.ui.components.text.AnimatedCounter
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.preview.HaloSurfacePreview
import com.ninezero.halo.core.ui.theme.Like

@Composable
fun ReactionButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    count: Int,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = reactionColor(enabled)
) {
    Row(
        modifier = if (onClick != null) {
            modifier.clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
        } else {
            modifier
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = color,
            modifier = Modifier
                .size(20.dp)
                .bounceClick(enabled = enabled && onClick != null)
                .then(iconModifier)
        )
        if (count > 0) {
            Spacer(modifier = Modifier.width(4.dp))
            AnimatedCounter(
                count = count,
                style = MaterialTheme.typography.bodySmall,
                color = color
            )
        }
    }
}

@Composable
fun LikeButton(
    isLiked: Boolean,
    count: Int,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    ReactionButton(
        icon = if (isLiked) R.drawable.ic_post_heart_filled else R.drawable.ic_post_heart,
        contentDescription = "좋아요",
        count = count,
        onClick = onClick,
        iconModifier = Modifier.likePop(isLiked),
        enabled = enabled,
        color = if (isLiked && enabled) Like else reactionColor(enabled)
    )
}

@Composable
private fun reactionColor(enabled: Boolean): Color =
    if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant

@HaloLightDarkPreview
@Composable
private fun ReactionButtonPreview() {
    HaloSurfacePreview {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LikeButton(isLiked = true, count = 1234, onClick = {})
            ReactionButton(icon = R.drawable.ic_post_comment, contentDescription = "댓글", count = 12_345, onClick = {})
            ReactionButton(icon = R.drawable.ic_post_send, contentDescription = "공유", count = 0, onClick = {}, enabled = false)
        }
    }
}
