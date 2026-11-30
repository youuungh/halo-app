package com.ninezero.halo.feature.auth.presentation.welcome.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.theme.HaloGradientMid1
import com.ninezero.halo.core.ui.theme.HaloGradientMid2
import com.ninezero.halo.core.ui.theme.HaloGradientStart
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme

private const val GLOW_SWAP_MILLIS = 5_000
private const val GLOW_TINT_MILLIS = 9_000
private const val LIGHT_GRAIN_ALPHA = 0.04f
private const val DARK_GRAIN_ALPHA = 0.16f

@Composable
fun WelcomeBackground(modifier: Modifier = Modifier) {
    val isDark = LocalIsDarkTheme.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val grain = ImageBitmap.imageResource(R.drawable.welcome_grain)
    val grainBrush = remember(grain) { ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated)) }
    val transition = rememberInfiniteTransition(label = "welcomeLight")
    val swap by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(GLOW_SWAP_MILLIS, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swap"
    )
    val tint by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(GLOW_TINT_MILLIS, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tint"
    )

    Canvas(modifier = modifier) {
        drawRect(backgroundColor)

        val topAlpha = lerp(1f, 0.45f, swap)
        val topRadius = 270.dp.toPx() * lerp(1.04f, 0.96f, swap)
        val topCenter = Offset(size.width / 2f, 70.dp.toPx())
        drawCircle(
            brush = Brush.radialGradient(
                0f to lerp(HaloGradientStart, HaloGradientMid1, tint).copy(alpha = 0.44f * topAlpha),
                0.45f to lerp(HaloGradientMid1, HaloGradientMid2, tint).copy(alpha = 0.21f * topAlpha),
                0.75f to Color.Transparent,
                center = topCenter,
                radius = topRadius
            ),
            radius = topRadius,
            center = topCenter
        )

        val bottomAlpha = lerp(0.5f, 1f, swap)
        val bottomRadius = 310.dp.toPx() * lerp(0.96f, 1.06f, swap)
        val bottomCenter = Offset(size.width / 2f, size.height + 20.dp.toPx())
        scale(scaleX = 1f, scaleY = 260f / 310f, pivot = bottomCenter) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to lerp(HaloGradientMid2, HaloGradientMid1, tint).copy(alpha = 0.38f * bottomAlpha),
                    0.45f to HaloGradientMid1.copy(alpha = 0.18f * bottomAlpha),
                    0.75f to Color.Transparent,
                    center = bottomCenter,
                    radius = bottomRadius
                ),
                radius = bottomRadius,
                center = bottomCenter
            )
        }

        drawRect(
            brush = grainBrush,
            alpha = if (isDark) DARK_GRAIN_ALPHA else LIGHT_GRAIN_ALPHA,
            blendMode = if (isDark) BlendMode.Overlay else BlendMode.Multiply
        )
    }
}
