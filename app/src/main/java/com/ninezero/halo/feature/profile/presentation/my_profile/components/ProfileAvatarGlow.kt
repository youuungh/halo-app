package com.ninezero.halo.feature.profile.presentation.my_profile.components

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ninezero.halo.core.ui.components.media.rememberImageColorsRequest
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme

val isAvatarGlowSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

// 아래로 갈수록 투명해짐
private val GlowFade = Brush.verticalGradient(
    0f to Color.Black,
    0.3f to Color.Black,
    1f to Color.Transparent
)

// 색이 탁해지지 않게 채도를 크게 올림
private const val GLOW_SATURATION = 2.6f
private const val GLOW_BRIGHTNESS_LIGHT = 1.12f
private val GlowColorDark = ColorMatrix().apply { setToSaturation(GLOW_SATURATION) }
private val GlowColorLight = ColorMatrix().apply {
    setToSaturation(GLOW_SATURATION)
    timesAssign(ColorMatrix().apply { setToScale(GLOW_BRIGHTNESS_LIGHT, GLOW_BRIGHTNESS_LIGHT, GLOW_BRIGHTNESS_LIGHT, 1f) })
}

@Composable
fun ProfileAvatarGlow(
    imageUrl: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current

    Box(
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(GlowFade, blendMode = BlendMode.DstIn)
            }
    ) {
        AsyncImage(
            model = rememberImageColorsRequest(imageUrl),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(0f, -0.4f),
            colorFilter = ColorFilter.colorMatrix(if (isDark) GlowColorDark else GlowColorLight),
            modifier = Modifier
                .fillMaxSize()
                .scale(1.25f)
                .blur(60.dp, BlurredEdgeTreatment.Unbounded)
                .alpha(if (isDark) 0.55f else 0.7f)
        )
    }
}
