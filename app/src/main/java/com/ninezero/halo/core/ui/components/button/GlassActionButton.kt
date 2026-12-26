package com.ninezero.halo.core.ui.components.button

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.glass.GlassFill
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.preview.HaloSurfacePreview
import com.ninezero.halo.core.ui.theme.GlassAccentBlue
import dev.chrisbanes.haze.HazeState

// 활성화될 때 색이 차오르는 속도
private const val FILL_STIFFNESS = 190f

/** 저장·구매용 파란 유리 버튼, 비활성은 맑은 유리 */
@Composable
fun GlassActionButton(
    onClick: () -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val fillAmount by animateFloatAsState(if (enabled) 1f else 0f, spring(1f, FILL_STIFFNESS), label = "glassFill")
    val contentColor by animateColorAsState(
        if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        spring(1f, FILL_STIFFNESS),
        label = "glassContent"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val press = remember { GlassPress() }
    press.Follow(interactionSource)
    Box(
        modifier = modifier
            .height(height)
            .pressGlass(hazeState, press, fill = GlassFill(GlassAccentBlue), fillAmount = { fillAmount })
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun GlassActionButtonPreview() {
    HaloSurfacePreview {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassActionButton(onClick = {}, hazeState = remember { HazeState() }) { Text("팔로우") }
            GlassActionButton(onClick = {}, hazeState = remember { HazeState() }, enabled = false) { Text("팔로잉") }
        }
    }
}
