package com.ninezero.halo.feature.main.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import com.ninezero.halo.core.ui.components.glass.BarGlass
import com.ninezero.halo.core.ui.components.modifiers.DropMotion
import com.ninezero.halo.core.ui.components.modifiers.popClick
import com.ninezero.halo.core.ui.components.navigation.BottomBarDefaults
import com.ninezero.halo.core.ui.components.navigation.BottomBarSideButton

/** 옆 버튼이 나올 때 바가 줄어드는 폭 */
internal val SideButtonSlot = BottomBarDefaults.PillHeight + 8.dp

private val DropInset = 24.dp  // 붙어 있을 때 버튼이 바 안쪽에 있는 거리

/** 물방울 위 아이콘, 유리는 [bottomBarGlass]가 그림 */
@Composable
internal fun SideButtonIcon(
    sideButton: BottomBarSideButton?,
    motion: DropMotion,
    modifier: Modifier = Modifier
) {
    // 사라지는 동안 보여 줄 아이콘
    var lastSideButton by remember { mutableStateOf(sideButton) }
    LaunchedEffect(sideButton) {
        if (sideButton != null) lastSideButton = sideButton
    }
    val visible = sideButton != null
    val showsDrop by remember { derivedStateOf { motion.separation.value > 0f } }
    val current = (sideButton ?: lastSideButton).takeIf { visible || showsDrop } ?: return

    val hapticFeedback = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .offset { IntOffset(x = dropOffset(motion.separation.value).fastRoundToInt(), y = 0) }
            .size(BottomBarDefaults.PillHeight)
            .graphicsLayer {
                scaleX = motion.dropScale.value
                scaleY = motion.dropScale.value
                alpha = motion.iconAlpha.value
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .popClick(enabled = visible)
            .clickable(enabled = visible) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                current.onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(current.iconRes),
            contentDescription = current.contentDescription,
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** 하단 바와 옆 버튼을 이어 그리는 유리 */
internal fun Density.bottomBarGlass(size: Size, motion: DropMotion, barScale: Float, isDark: Boolean, backdrop: Color): BarGlass {
    val separation = motion.separation.value
    val radius = size.height / 2f
    return BarGlass(
        bar = Rect(0f, 0f, size.width - SideButtonSlot.toPx() * separation, size.height).scaleAround(barScale),
        dropCenter = Offset(size.width - radius + dropOffset(separation), radius),
        dropRadius = if (separation > 0f) radius * motion.dropScale.value else 0f,
        isDark = isDark,
        backdrop = backdrop
    )
}

/** 옆 버튼이 바 쪽으로 들어간 거리 */
private fun Density.dropOffset(separation: Float) = -DropInset.toPx() * (1f - separation)

private fun Rect.scaleAround(scale: Float): Rect {
    val halfWidth = width * scale / 2f
    val halfHeight = height * scale / 2f
    return Rect(center.x - halfWidth, center.y - halfHeight, center.x + halfWidth, center.y + halfHeight)
}
