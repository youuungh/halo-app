package com.ninezero.halo.feature.explore.presentation.search.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.glass.GLASS_SHADER
import com.ninezero.halo.core.ui.components.glass.LensRenderer
import com.ninezero.halo.core.ui.components.glass.LensStyle
import com.ninezero.halo.core.ui.components.glass.LensValue
import com.ninezero.halo.core.ui.components.glass.roundPath
import com.ninezero.halo.core.ui.components.glass.setBox
import dev.chrisbanes.haze.HazeEffectFactory
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect

private val FieldBlurRadius = 20.dp

/** 검색칸과 뒤로가기 버튼을 이어 그리는 블러 */
internal data class SearchFieldShape(
    val field: Rect,
    val dropCenter: Offset,
    val dropRadius: Float,  // 0이면 버튼 없음
    val tint: Color,
    override val backdrop: Color
) : LensValue

/** 바뀌는 값은 [shape] 안에서 읽기 */
internal fun Modifier.searchFieldBlur(
    state: HazeState,
    shape: Density.(Size) -> SearchFieldShape
): Modifier = hazeEffect(factory = SearchFieldBlurFactory, input = HazeInput.Sources(state), style = LensStyle(0.dp, shape))

private val SearchFieldBlurFactory = HazeEffectFactory { SearchFieldBlurRenderer() }

private class SearchFieldBlurRenderer : LensRenderer<SearchFieldShape>(SEARCH_FIELD_SHADER) {
    override fun Density.blurRadius(value: SearchFieldShape): Float = FieldBlurRadius.toPx()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun Density.setUniforms(shader: RuntimeShader, value: SearchFieldShape, origin: Offset) {
        val unit = density
        shader.setBox("field", value.field, unit)
        shader.setFloatUniform("drop", value.dropCenter.x / unit, value.dropCenter.y / unit, value.dropRadius / unit)
        shader.setColorUniform("tint", value.tint.copy(alpha = 1f).toArgb())
        shader.setFloatUniform("tintAlpha", value.tint.alpha)
    }

    // 셰이더가 없으면 흐린 배경만
    override fun DrawScope.drawFallback(layer: GraphicsLayer, value: SearchFieldShape) {
        val shape = roundPath(value.field)
        if (value.dropRadius > 0f) shape.addOval(Rect(value.dropCenter, value.dropRadius))
        clipPath(shape) {
            drawRect(value.backdrop)
            drawLayer(layer)
            drawRect(value.tint)
        }
    }
}

private const val SEARCH_FIELD_SHADER = GLASS_SHADER + """
uniform float4 field;
uniform float3 drop;
layout(color) uniform half4 tint;
uniform float tintAlpha;

float sdShape(float2 p) {
    float d = sdRoundBox(p, field, field.w);
    return drop.z > 0.0 ? sdJoin(d, length(p - drop.xy) - drop.z, 8.0) : d;
}

half4 main(float2 coord) {
    float2 p = (coord - origin) / unit;
    float coverage = clamp(0.5 - sdShape(p) * unit, 0.0, 1.0);
    if (coverage <= 0.0) {
        return half4(0.0);
    }
    return half4(half3(mix(behind(p), float3(tint.rgb), tintAlpha)) * coverage, coverage);
}
"""
