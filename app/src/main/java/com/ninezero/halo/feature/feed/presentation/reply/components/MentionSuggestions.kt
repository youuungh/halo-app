package com.ninezero.halo.feature.feed.presentation.reply.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow as DropShadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.model.UserSummary
import com.ninezero.halo.core.ui.components.badge.VerifiedBadge
import com.ninezero.halo.core.ui.components.loading.CenteredLoadingIndicator
import com.ninezero.halo.core.ui.components.media.Avatar
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.modifiers.cardBorder
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.section.HaloDivider
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState

internal const val MENTION_HEIGHT_MILLIS = 220
internal val MentionHeightEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private val CardShape = RoundedCornerShape(20.dp)
private val CardMaxHeight = 210.dp
private val RowHeight = 60.dp
private val NameStart = 64.dp
private val CloseTop = 10.dp
private val CloseEnd = 4.dp
private val LightCard = Color.White.copy(alpha = 0.8f)
private val DarkCard = Color(0xFF2C2C2F).copy(alpha = 0.78f)
private val DarkClose = Color(0xFF3A3A3D)
private val CardShadow = DropShadow(radius = 6.dp, color = Color.Black.copy(alpha = 0.08f), offset = DpOffset(0.dp, 1.dp))
private val CloseShadow = DropShadow(radius = 5.dp, color = Color.Black.copy(alpha = 0.18f), offset = DpOffset(0.dp, 1.dp))

/** 언급할 사용자 목록 */
@Composable
internal fun MentionSuggestions(
    users: List<UserSummary>,
    hazeState: HazeState,
    onUserClick: (UserSummary) -> Unit,
    onCloseClick: () -> Unit,
    onHeightChange: (Dp) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    var listHeight by remember { mutableStateOf(RowHeight) }

    LaunchedEffect(users) { listState.scrollToItem(0) }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .padding(top = CloseTop, end = CloseEnd)
                .fillMaxWidth()
                .dropShadow(CardShape, CardShadow)
                .cardBorder(CardShape)
                .clip(CardShape)
                .haloBlur(hazeState, HaloBlurs.field(MaterialTheme.colorScheme.background, if (isDark) DarkCard else LightCard))
                .animateContentSize(tween(MENTION_HEIGHT_MILLIS, easing = MentionHeightEasing))
        ) {
            if (users.isEmpty()) {
                CenteredLoadingIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(listHeight)
                        .onSizeChanged { onHeightChange(listHeight + CloseTop) }
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged {
                            listHeight = with(density) { it.height.toDp() }
                            onHeightChange(listHeight + CloseTop)
                        }
                        .heightIn(max = CardMaxHeight)
                ) {
                    itemsIndexed(users, key = { _, user -> user.id }) { index, user ->
                        if (index > 0) {
                            HaloDivider(modifier = Modifier.padding(start = NameStart))
                        }
                        MentionUserRow(user = user, onClick = { onUserClick(user) })
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .bounceClick()
                .size(24.dp)
                .dropShadow(CircleShape, CloseShadow)
                .background(if (isDark) DarkClose else Color.White, CircleShape)
                .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onCloseClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = "닫기",
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MentionUserRow(user: UserSummary, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = RowHeight)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(
            model = user.smallAvatarUrl,
            size = 36.dp,
            contentDescription = null
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = user.username,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                VerifiedBadge(role = user.role, size = 14.dp)
            }
            user.displayName?.takeIf { it.isNotBlank() }?.let { displayName ->
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
