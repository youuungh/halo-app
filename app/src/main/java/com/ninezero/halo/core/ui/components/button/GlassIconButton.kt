package com.ninezero.halo.core.ui.components.button

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.meltInGlow
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.components.modifiers.ShrinkSwap
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.preview.HaloSurfacePreview
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    contentDescription: String?,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 40.dp,
    width: Dp = size,
    iconSize: Dp = 24.dp,
    enabled: Boolean = true,
    isOverDarkPhoto: Boolean = false,  // 테마와 상관없이 어두운 유리에 흰 아이콘
    neighbor: Dp = 0.dp
) {
    val glassTint by animateColorAsState(if (isOverDarkPhoto) Color.White else iconTint, label = "glassIconTint")
    val actualIconTint = if (enabled) glassTint else glassTint.copy(alpha = 0.38f)

    val interactionSource = remember { MutableInteractionSource() }
    val press = remember { GlassPress() }
    press.Follow(interactionSource)
    val isDarkGlass = isOverDarkPhoto || LocalIsDarkTheme.current
    Box(
        modifier = modifier
            .size(width, size)
            .pressGlass(hazeState, press, isDarkGlass = isDarkGlass, neighbor = neighbor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        ShrinkSwap(icon, modifier = Modifier.meltInGlow(press, isDarkGlass)) {
            Icon(
                painter = painterResource(it),
                contentDescription = contentDescription,
                modifier = Modifier.size(iconSize),
                tint = actualIconTint
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun GlassIconButtonPreview() {
    HaloSurfacePreview {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassIconButton(onClick = {}, icon = R.drawable.ic_close, contentDescription = "닫기", hazeState = remember { HazeState() })
            GlassIconButton(
                onClick = {},
                icon = R.drawable.ic_share,
                contentDescription = "공유",
                hazeState = remember { HazeState() },
                enabled = false
            )
        }
    }
}
