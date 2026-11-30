package com.ninezero.halo.feature.auth.presentation.welcome.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurStyle
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState

@Immutable
private data class GlassLook(
    val tint: Color,
    val border: Color,
    val shadow: Shadow,
    val outline: Shadow,
    val highlight: Shadow
)

private val LightGlass = GlassLook(
    tint = Color.White.copy(alpha = 0.5f),
    border = Color.White.copy(alpha = 0.75f),
    shadow = Shadow(radius = 22.dp, color = Color(0xFF465A96).copy(alpha = 0.12f), offset = DpOffset(0.dp, 8.dp)),
    outline = Shadow(radius = 0.dp, spread = 0.5.dp, color = Color.Black.copy(alpha = 0.07f)),
    highlight = Shadow(radius = 1.dp, color = Color.White.copy(alpha = 0.95f), offset = DpOffset(0.dp, 1.dp))
)

private val DarkGlass = GlassLook(
    tint = Color.White.copy(alpha = 0.1f),
    border = Color.White.copy(alpha = 0.16f),
    shadow = Shadow(radius = 22.dp, color = Color.Black.copy(alpha = 0.35f), offset = DpOffset(0.dp, 8.dp)),
    outline = Shadow(radius = 0.dp, spread = 0.5.dp, color = Color.Black.copy(alpha = 0.4f)),
    highlight = Shadow(radius = 1.dp, color = Color.White.copy(alpha = 0.22f), offset = DpOffset(0.dp, 1.dp))
)

@Composable
fun WelcomeGlassButton(
    text: String,
    onClick: () -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val glass = if (LocalIsDarkTheme.current) DarkGlass else LightGlass

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(if (enabled) Modifier.bounceClick() else Modifier)
            .dropShadow(CircleShape, glass.shadow)
            .dropShadow(CircleShape, glass.outline)
            .clip(CircleShape)
            .haloBlur(
                hazeState,
                HaloBlurStyle(
                    backgroundColor = MaterialTheme.colorScheme.background,
                    tint = glass.tint,
                    blurRadius = 16.dp,
                    noiseFactor = 0f
                )
            )
            .border(1.dp, glass.border, CircleShape)
            .innerShadow(CircleShape, glass.highlight)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 1f else 0.5f)
        )
    }
}
