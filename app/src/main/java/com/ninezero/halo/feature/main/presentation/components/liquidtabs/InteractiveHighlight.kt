package com.ninezero.halo.feature.main.presentation.components.liquidtabs

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.util.fastCoerceIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private val PressSpec = spring(0.5f, 300f, 0.001f)
private val SpreadSpec = spring(1f, 157.9f, 0.001f)

/** 누른 위치에서 바 전체로 퍼지는 빛 */
class InteractiveHighlight(
    private val animationScope: CoroutineScope,
    private val strength: Float,
    private val position: (size: Size) -> Offset
) {
    private val press = Animatable(0f, 0.001f)
    private val spread = Animatable(0f, 0.001f)  // 떼면 빛이 4배로 퍼지며 사라짐
    private val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) RuntimeShader(HIGHLIGHT_SHADER) else null

    val modifier: Modifier = Modifier.drawWithContent {
        val progress = press.value
        if (progress > 0f) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
                val center = position(size)
                shader.setColorUniform("color", Color.White.copy(0.15f * strength * progress).toArgb())
                shader.setFloatUniform("radius", size.minDimension * 1.5f * (1f + 3f * spread.value))
                shader.setFloatUniform("position", center.x.fastCoerceIn(0f, size.width), center.y.fastCoerceIn(0f, size.height))
                drawRect(Color.White.copy(0.08f * strength * progress), blendMode = BlendMode.Plus)
                drawRect(ShaderBrush(shader), blendMode = BlendMode.Plus)
            } else {
                drawRect(Color.White.copy(0.25f * strength * progress), blendMode = BlendMode.Plus)
            }
        }
        drawContent()
    }

    val gestureModifier: Modifier = Modifier.pointerInput(animationScope) {
        inspectDragGestures(
            onDragStart = {
                animationScope.launch {
                    launch { press.animateTo(1f, PressSpec) }
                    launch { spread.snapTo(0f) }
                }
            },
            onDragEnd = {
                animationScope.launch {
                    launch { press.animateTo(0f, SpreadSpec) }
                    launch { spread.animateTo(1f, SpreadSpec) }
                }
            },
            onDragCancel = { animationScope.launch { press.animateTo(0f, PressSpec) } }
        ) { _, _ -> }
    }
}

private const val HIGHLIGHT_SHADER = """
layout(color) uniform half4 color;
uniform float radius;
uniform float2 position;

half4 main(float2 coord) {
    return color * smoothstep(radius, radius * 0.5, distance(coord, position));
}
"""
