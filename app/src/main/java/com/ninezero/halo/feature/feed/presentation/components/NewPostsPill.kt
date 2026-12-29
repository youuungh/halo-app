package com.ninezero.halo.feature.feed.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.shadow.Shadow as DropShadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.media.Avatar
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.modifiers.cardBorder
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.theme.FloatingCardTint
import com.ninezero.halo.feature.feed.domain.model.Author
import dev.chrisbanes.haze.HazeState

private val PillShadow = DropShadow(radius = 7.dp, color = Color.Black.copy(alpha = 0.14f), offset = DpOffset(0.dp, 1.dp))
private val AvatarSize = 20.dp
private val AvatarOverlap = 5.dp
private val AvatarGap = 1.5.dp
private val OverlappedAvatarShape = GenericShape { size, _ ->
    val nextCenter = Offset(size.width * (1.5f - AvatarOverlap / AvatarSize), size.height / 2)
    val nextAvatar = Path().apply { addOval(Rect(nextCenter, size.width * (0.5f + AvatarGap / AvatarSize))) }
    addRect(size.toRect())
    op(this, nextAvatar, PathOperation.Difference)
}

@Composable
fun NewPostsPill(
    authors: List<Author>,
    hazeState: HazeState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var shownAuthors by remember { mutableStateOf(authors) }
    if (authors.isNotEmpty()) shownAuthors = authors

    AnimatedVisibility(
        visible = authors.isNotEmpty(),
        modifier = modifier,
        enter = fadeIn(tween(150)) + scaleIn(spring(dampingRatio = 0.7f, stiffness = 400f), initialScale = 0.8f),
        exit = fadeOut(tween(150))
    ) {
        Row(
            modifier = Modifier
                .padding(8.dp)
                .bounceClick()
                .height(36.dp)
                .dropShadow(CircleShape, PillShadow)
                .cardBorder(CircleShape)
                .clip(CircleShape)
                .haloBlur(hazeState, HaloBlurs.field(MaterialTheme.colorScheme.background, FloatingCardTint))
                .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
                .padding(start = 11.dp, end = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_up),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(-AvatarOverlap)) {
                shownAuthors.forEachIndexed { index, author ->
                    Avatar(
                        model = author.smallAvatarUrl,
                        size = AvatarSize,
                        modifier = if (index < shownAuthors.lastIndex) Modifier.clip(OverlappedAvatarShape) else Modifier
                    )
                }
            }
            Text(
                text = "새 포스트",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
