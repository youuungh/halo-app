package com.ninezero.halo.core.ui.components.button

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.theme.GlassAccentBlue
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme

// 누를 때 글자가 옅어지는 정도
internal const val PRESSED_TEXT_FADE = 0.35f

enum class PillButtonTone { Neutral, Destructive, Accent }

/** 확인창·시트의 알약 버튼 */
@Composable
fun PillButton(
    text: String,
    tone: PillButtonTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val isDark = LocalIsDarkTheme.current
    val enabledAlpha by animateFloatAsState(if (enabled) 1f else 0.4f, label = "dialogButtonEnabled")
    val error = MaterialTheme.colorScheme.error
    val [fill, content] = when (tone) {
        PillButtonTone.Accent -> GlassAccentBlue to Color.White
        PillButtonTone.Destructive -> error.copy(alpha = if (isDark) 0.2f else 0.11f) to error
        PillButtonTone.Neutral -> MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.11f else 0.065f) to
            MaterialTheme.colorScheme.onSurface
    }
    val brightens = isDark || tone == PillButtonTone.Accent
    PillSurface(
        onClick = onClick,
        fill = fill,
        modifier = modifier
            .height(48.dp)
            .graphicsLayer { alpha = enabledAlpha },
        enabled = enabled,
        brightens = brightens
    ) { press ->
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (brightens) content else content.copy(alpha = 1f - PRESSED_TEXT_FADE * press)
        )
    }
}

/** 누르면 커지고 [brightens]면 밝아지는 알약 바탕 */
@Composable
internal fun PillSurface(
    onClick: () -> Unit,
    fill: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    brightens: Boolean = true,
    content: @Composable BoxScope.(press: Float) -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(0.67f, 800f), label = "pillPress")
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = 1f + 0.05f * press
                scaleY = 1f + 0.06f * press
            }
            .clip(CircleShape)
            .background(fill)
            .background(Color.White.copy(alpha = if (brightens) 0.1f * press else 0f))
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content(press)
    }
}
