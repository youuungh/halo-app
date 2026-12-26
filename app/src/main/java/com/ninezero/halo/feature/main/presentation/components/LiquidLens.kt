package com.ninezero.halo.feature.main.presentation.components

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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.glass.GLASS_SHADER
import com.ninezero.halo.core.ui.components.glass.LensRenderer
import com.ninezero.halo.core.ui.components.glass.LensStyle
import com.ninezero.halo.core.ui.components.glass.LensValue
import com.ninezero.halo.core.ui.components.glass.PILL_GLASS
import com.ninezero.halo.core.ui.components.glass.roundPath
import com.ninezero.halo.core.ui.components.glass.setBox
import dev.chrisbanes.haze.HazeEffectFactory
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.hazeEffect

// 렌즈 가장자리에서 아이콘이 휘는 정도
private val ContentFold = 17.5.dp
private val ContentBevel = 11.2.dp
private val Aberration = 2.7.dp
private val AberrationBand = 14.dp

private val LightChip = Color.Black.copy(alpha = 0.13f)
private val DarkChip = Color.Black.copy(alpha = 0.5f)

/** 선택 칩이자 맑은 렌즈, [lift] 0 = 칩, 1 = 렌즈 */
internal data class SelectionLens(
    val bounds: Rect,
    val lift: Float,
    val isDark: Boolean,
    override val backdrop: Color
) : LensValue

/** 렌즈에 비치는 아이콘 */
internal data class LensContent(
    val lens: Rect,
    val lift: Float,
    override val backdrop: Color  // 렌즈 배경색
) : LensValue

/** 선택된 탭의 렌즈 */
internal fun Modifier.selectionLens(
    input: HazeInput.Sources,
    outset: Dp,
    lens: Density.(Size) -> SelectionLens
): Modifier = hazeEffect(factory = SelectionLensFactory, input = input, style = LensStyle(outset, lens))

/** 렌즈 가장자리에서 아이콘이 휘는 효과 */
internal fun Modifier.lensContent(
    input: HazeInput.Sources,
    outset: Dp,
    content: Density.(Size) -> LensContent
): Modifier = hazeEffect(factory = LensContentFactory, input = input, style = LensStyle(outset, content))

private val SelectionLensFactory = HazeEffectFactory { SelectionLensRenderer() }
private val LensContentFactory = HazeEffectFactory { LensContentRenderer() }

private class SelectionLensRenderer : LensRenderer<SelectionLens>(SELECTION_LENS_SHADER) {
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun Density.setUniforms(shader: RuntimeShader, value: SelectionLens, origin: Offset) {
        shader.setBox("lens", value.bounds, density)
        shader.setFloatUniform("lift", value.lift)
        shader.setFloatUniform("dark", if (value.isDark) 1f else 0f)
    }

    // 셰이더가 없으면 칩 색만 옅어짐
    override fun DrawScope.drawFallback(layer: GraphicsLayer, value: SelectionLens) {
        clipPath(roundPath(value.bounds)) {
            drawLayer(layer)
            drawRect(if (value.isDark) DarkChip else LightChip, alpha = 1f - 0.6f * value.lift)
        }
    }
}

private class LensContentRenderer : LensRenderer<LensContent>(LENS_CONTENT_SHADER) {
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun Density.setUniforms(shader: RuntimeShader, value: LensContent, origin: Offset) {
        shader.setFloatUniform("lens", value.lens.left, value.lens.top, value.lens.right, value.lens.bottom)
        shader.setFloatUniform("fold", -ContentFold.toPx() * value.lift)
        shader.setFloatUniform("bevel", ContentBevel.toPx())
        shader.setFloatUniform("aberration", Aberration.toPx() * value.lift)
        shader.setFloatUniform("band", AberrationBand.toPx())
    }

    // 셰이더가 없으면 렌즈 모양으로 자르기만
    override fun DrawScope.drawFallback(layer: GraphicsLayer, value: LensContent) {
        clipPath(roundPath(value.lens)) { drawLayer(layer) }
    }
}

// 가장자리 굴절과 색 번짐
private const val SELECTION_LENS_SHADER = PILL_GLASS + """
uniform float4 lens;
uniform float lift;

float3 inside(float2 p, float2 n) {
    // 렌즈 밖은 담기지 않아 가장자리 색이 이어짐
    return behind(p - n * max(sdPill(p, lens), 0.0));
}

half4 main(float2 coord) {
    float2 p = (coord - origin) / unit;
    float sd = sdPill(p, lens);
    float coverage = clamp(0.5 - sd * unit, 0.0, 1.0);
    float under = 0.05 * lift * (1.0 - smoothstep(-8.0, 16.0, sdPill(p - float2(0.0, 5.0), lens)));
    if (coverage <= 0.0) {
        return half4(0.0, 0.0, 0.0, under);
    }
    float2 h = float2(0.5, 0.0);
    float2 n = normalize(float2(sdPill(p + h.xy, lens) - sdPill(p - h.xy, lens), sdPill(p + h.yx, lens) - sdPill(p - h.yx, lens)) + float2(1e-5));
    float2 fromCenter = p - lens.xy;
    n = normalize(mix(n, normalize(fromCenter / (lens.zw * lens.zw) + float2(1e-6)), 0.5));
    float depth = max(-sd, 0.0);

    float2 q = p + n * min(9.0 * circleMap(1.0 - depth / 36.0) * lift, depth + 0.2);
    float2 u = fromCenter / lens.zw;
    float2 split = normalize(u.yx + float2(1e-5)) * 2.7 * clamp(1.0 - depth / 14.0, 0.0, 1.0) * lift;
    float3 b = float3(inside(q + split, n).r, inside(q, n).g, inside(q - split, n).b);

    // 쉴 때는 바보다 어두운 칩
    float3 chip;
    if (dark > 0.5) {
        chip = b * mix(0.62, 0.30, clamp(u.y * 0.5 + 0.5, 0.0, 1.0));
    } else {
        float3 shaded = b * 0.87;
        float m = luma(shaded);
        chip = clamp(m + (shaded - m) * 1.28, 0.0, 1.0);
    }
    float3 color = mix(chip, b + mix(0.02, 0.05, dark), lift);
    color *= 1.0 - lift * mix(0.07, 0.10, dark) * exp(-depth / 5.0);
    float rim = (depth - 1.3) / 0.7;
    float facing = abs(dot(normalize(u + float2(1e-5)), float2(0.6, 0.8)));
    color += lift * mix(0.10, 0.16, dark) * exp(-rim * rim) * (0.35 + 0.65 * facing);
    color *= 1.0 - lift * mix(0.34, 0.55, dark) * (1.0 - smoothstep(0.3, 1.1, depth));
    return half4(half3(clamp(color, 0.0, 1.0)) * coverage, coverage + under * (1.0 - coverage));
}
"""

// 좌표는 px, 식은 MIT liquid_glass_widgets의 측정값
private const val LENS_CONTENT_SHADER = GLASS_SHADER + """
uniform float4 lens;
uniform float fold;
uniform float bevel;
uniform float aberration;
uniform float band;

half4 main(float2 coord) {
    float2 halfSize = (lens.zw - lens.xy) * 0.5;
    float2 q = coord - origin - (lens.xy + halfSize);
    float radius = min(halfSize.x, halfSize.y);
    float2 corner = abs(q) - halfSize + float2(radius);
    float sd = length(max(corner, 0.0)) + min(max(corner.x, corner.y), 0.0) - radius;
    float coverage = clamp(0.5 - sd, 0.0, 1.0);
    if (coverage <= 0.0) {
        return half4(0.0);
    }
    float2 side = float2(q.x >= 0.0 ? 1.0 : -1.0, q.y >= 0.0 ? 1.0 : -1.0);
    float2 rimNormal = (corner.x > 0.0 && corner.y > 0.0) ? normalize(corner) * side
        : (corner.x > corner.y ? float2(side.x, 0.0) : float2(0.0, side.y));
    float2 ellipse = q / (halfSize * halfSize);
    float ellipseLength = length(ellipse);
    ellipse = ellipseLength > 1e-6 ? ellipse / ellipseLength : rimNormal;
    float2 normal = normalize(mix(rimNormal, ellipse, 0.5) + float2(1e-6));

    // 가장자리로 갈수록 안쪽을 읽어 접혀 보임
    float d = max(-sd, 0.0);
    float2 source = coord + normal * fold * foldMap(clamp(1.0 - d / bevel, 0.0, 1.0));

    float amount = aberration * clamp(1.0 - d / band, 0.0, 1.0);
    if (amount < 0.01) {
        return content.eval(source) * coverage;
    }
    float2 rel = q / halfSize;
    float2 dir = float2(rel.y, rel.x);
    float dirLength = length(dir);
    dir = dirLength > 1e-4 ? dir / dirLength : float2(0.0);
    half4 red = content.eval(source + dir * amount);
    half4 green = content.eval(source);
    half4 blue = content.eval(source - dir * amount);
    // 빠진 채널은 렌즈 바탕색으로 채워야 어두운 아이콘도 무지개빛이 남
    half3 cover = half3(red.a, green.a, blue.a);
    half maxCover = max(cover.r, max(cover.g, cover.b));
    half fill = smoothstep(0.25, 0.65, luma(float3(backdrop.rgb)));
    half3 rgb = half3(red.r, green.g, blue.b) + (half3(maxCover) - cover) * backdrop.rgb * fill;
    half alpha = mix((cover.r + cover.g + cover.b) / 3.0, maxCover, fill);
    return half4(min(rgb, half3(alpha)), alpha) * coverage;
}
"""
