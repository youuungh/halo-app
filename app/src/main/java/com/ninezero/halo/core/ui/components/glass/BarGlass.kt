package com.ninezero.halo.core.ui.components.glass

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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeEffectFactory
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.hazeEffect

private val BarBlur = 8.dp
private val LightBarSurface = Color(0xFFF7F7F7).copy(alpha = 0.7f)
private val DarkBarSurface = Color(0xFF2C2C2E).copy(alpha = 0.7f)

/** 바와 옆 버튼 물방울을 합친 뿌연 유리, 단위 px */
internal data class BarGlass(
    val bar: Rect,
    val dropCenter: Offset,
    val dropRadius: Float,  // 0이면 물방울 없음
    val isDark: Boolean,
    override val backdrop: Color
) : LensValue

/** 바 유리, 움직이는 값은 [glass] 안에서 읽을 것 */
internal fun Modifier.barGlass(
    input: HazeInput.Sources,
    glass: Density.(Size) -> BarGlass
): Modifier = hazeEffect(factory = BarGlassFactory, input = input, style = LensStyle(0.dp, glass))

private val BarGlassFactory = HazeEffectFactory { BarGlassRenderer() }

private class BarGlassRenderer : LensRenderer<BarGlass>(BAR_GLASS_SHADER) {
    override fun Density.blurRadius(value: BarGlass): Float = BarBlur.toPx()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun Density.setUniforms(shader: RuntimeShader, value: BarGlass, origin: Offset) {
        val unit = density
        shader.setBox("bar", value.bar, unit)
        shader.setFloatUniform("drop", value.dropCenter.x / unit, value.dropCenter.y / unit, value.dropRadius / unit)
        shader.setFloatUniform("dark", if (value.isDark) 1f else 0f)
    }

    // 셰이더가 없으면 흐린 유리만
    override fun DrawScope.drawFallback(layer: GraphicsLayer, value: BarGlass) {
        val shape = roundPath(value.bar)
        if (value.dropRadius > 0f) shape.addOval(Rect(value.dropCenter, value.dropRadius))
        clipPath(shape) {
            drawLayer(layer)
            drawRect(if (value.isDark) DarkBarSurface else LightBarSurface)
        }
    }
}

/** 하단 바와 선택 렌즈가 같이 쓰는 알약 모양 */
internal const val PILL_GLASS = GLASS_SHADER + """
uniform float dark;

// 곧은 변부터 서서히 휘는 탭 바 곡선
float sdPill(float2 p, float4 pill) {
    float radius = min(pill.z, pill.w);
    float2 q = abs(p - pill.xy) - pill.zw + float2(radius);
    float reach = length(max(q, 0.0));
    float along = q.x / max(q.x > 0.0 ? reach : radius, 0.0001);
    float t = (along - 0.1) / 0.4;
    float ease = max(1.0 - t * t, 0.0);
    float room = clamp((pill.z - pill.w) / (0.3 * radius), 0.0, 1.0);  // 곧은 변이 없으면 원 그대로
    float shoulder = 0.0165 * room * ease * ease * min(reach, radius);
    return reach + min(max(q.x, q.y), 0.0) - radius + shoulder;
}
"""

// 바깥 색이 위아래 가장자리로 번지는 효과
private const val BAR_GLASS_SHADER = PILL_GLASS + """
uniform float4 bar;
uniform float3 drop;

float sdShape(float2 p) {
    float d = sdPill(p, bar);
    return drop.z > 0.0 ? sdJoin(d, length(p - drop.xy) - drop.z, 8.0) : d;
}

// 흐린 화면을 한 번 더 넓게 섞어 글자 모양이 안 남게 함
float3 frosted(float2 p) {
    float3 sum = behind(p);
    for (int i = 0; i < 12; i++) {
        float angle = float(i) * 2.39996;
        float radius = 15.0 * sqrt((float(i) + 0.5) / 12.0);
        sum += behind(p + radius * float2(cos(angle), sin(angle)));
    }
    return sum / 13.0;
}

half4 main(float2 coord) {
    float2 p = (coord - origin) / unit;
    float sd = sdShape(p);
    float coverage = clamp(0.5 - sd * unit, 0.0, 1.0);
    if (coverage <= 0.0) {
        return half4(0.0);
    }
    float2 h = float2(0.5, 0.0);
    float2 grad = float2(sdShape(p + h.xy) - sdShape(p - h.xy), sdShape(p + h.yx) - sdShape(p - h.yx));
    float2 n = grad / max(length(grad), 0.0001);
    float depth = max(-sd, 0.0);

    float3 b = frosted(p + n * circleMap(1.0 - depth / 8.0) * 7.0);
    float3 outer = behind(p + n * (11.0 + depth * 1.1));
    float facing = smoothstep(0.35, 0.95, abs(n.y));
    float3 color;
    if (dark > 0.5) {
        color = darkGlass(b) + outer * (0.125 * exp(-depth / 3.6) + 0.025 * exp(-depth / 10.0)) * facing;
    } else {
        float height = clamp((p.y - bar.y) / bar.w * 0.5 + 0.5, 0.0, 1.0);
        color = lightGlass(b, 0.74) * mix(0.968, 0.992, height);
        float bleed = 0.115 * smoothstep(-1.0, 5.5, depth) * exp(-pow(max(depth - 7.0, 0.0) / 8.0, 1.7));
        color = mix(color, outer, bleed * facing) + 0.04 * exp(-depth * depth / 5.0) * facing;
    }

    float rim = (depth - 1.2) / 0.8;
    color += mix(0.035, 0.065, dark) * exp(-rim * rim) * smoothstep(0.3, 1.0, abs(n.y));
    // 둘레 선, 다크는 바깥 색을 띤 밝은 선
    float edge = 1.0 - smoothstep(0.35, 1.15, depth);
    if (dark > 0.5) {
        color = mix(color, color + 0.05 + behind(p + n * 13.0) * 0.05, edge);
    } else {
        color *= 1.0 - mix(0.05, 0.22, abs(n.x)) * edge;
    }
    return half4(half3(clamp(color, 0.0, 1.0)) * coverage, coverage);
}
"""
