package com.ninezero.halo.feature.feed.presentation.reply.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.model.UserSummary
import com.ninezero.halo.core.ui.components.badge.VerifiedBadge
import com.ninezero.halo.core.ui.components.glass.FIELD_WHITENESS
import com.ninezero.halo.core.ui.components.glass.GlassFill
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.NoGrowth
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.components.media.Avatar
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState

internal const val MENTION_HEIGHT_MILLIS = 220
internal val MentionHeightEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private val CardCorner = 26.dp
private val CardPadding = 6.dp
private val CardMaxHeight = 147.dp  // 세 명까지 보이는 높이
private val RowShape = RoundedCornerShape(CardCorner - CardPadding)
private val LightFill = GlassFill(Color(0xFFFCFCFD))
private val DarkFill = GlassFill(Color(0xFF2C2C2F))

/** 언급할 사용자 목록 */
@Composable
internal fun MentionSuggestions(
    users: List<UserSummary>,
    hazeState: HazeState,
    onUserClick: (UserSummary) -> Unit,
    onHeightChange: (Dp) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val press = remember { GlassPress() }
    val listState = rememberLazyListState()

    LaunchedEffect(users) { listState.scrollToItem(0) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .pressGlass(
                state = hazeState,
                press = press,
                whiteness = FIELD_WHITENESS,
                fill = if (isDark) DarkFill else LightFill,
                fillAmount = { if (isDark) 0.62f else 0.82f },
                corner = CardCorner,
                growth = NoGrowth
            )
            .clip(RoundedCornerShape(CardCorner))
            .animateContentSize(tween(MENTION_HEIGHT_MILLIS, easing = MentionHeightEasing))
            .onSizeChanged { onHeightChange(with(density) { it.height.toDp() }) }
            .heightIn(max = CardMaxHeight),
        contentPadding = PaddingValues(CardPadding)
    ) {
        items(users, key = { it.id }) { user ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RowShape)
                    .clickable { onUserClick(user) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(
                    model = user.smallAvatarUrl,
                    size = 34.dp,
                    contentDescription = null
                )

                Spacer(modifier = Modifier.width(12.dp))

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
    }
}
