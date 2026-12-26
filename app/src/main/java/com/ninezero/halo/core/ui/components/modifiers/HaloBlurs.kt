package com.ninezero.halo.core.ui.components.modifiers

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.theme.BlurFieldTint
import dev.chrisbanes.haze.HazeProgressive

private val FadeDownEasing = CubicBezierEasing(0.4f, 0f, 0.95f, 1f)

/** 화면 공통 블러 스타일 */
object HaloBlurs {

    /** 위에서 아래로 옅어지는 블러 */
    fun fadeDown(color: Color) = HaloBlurStyle(
        backgroundColor = color,
        tint = color.copy(alpha = 0.72f),
        saturation = 1.35f,
        blurRadius = 28.dp,
        noiseFactor = 0f,
        progressive = HazeProgressive.verticalGradient(easing = FadeDownEasing, startIntensity = 1f, endIntensity = 0f)
    )

    /** 아래로 갈수록 짙어지는 블러 */
    fun fadeUp(color: Color, end: Float = 0.5f, easing: Easing = EaseIn) = HaloBlurStyle(
        backgroundColor = color,
        tint = color,
        noiseFactor = 0f,
        progressive = HazeProgressive.verticalGradient(easing = easing, startIntensity = 0f, endIntensity = end)
    )

    /** 탭·검색칸·첨부 칸 블러 */
    @Composable
    @ReadOnlyComposable
    fun field(background: Color, tint: Color = BlurFieldTint) = HaloBlurStyle(
        backgroundColor = background,
        tint = tint,
        blurRadius = 20.dp,
        noiseFactor = 0f
    )

    /** 떠 있는 필터 헤더 블러 */
    fun floatingHeader(color: Color) = HaloBlurStyle(
        backgroundColor = color,
        tint = color.copy(alpha = 0.4f),
        blurRadius = 20.dp,
        noiseFactor = 0f
    )
}
