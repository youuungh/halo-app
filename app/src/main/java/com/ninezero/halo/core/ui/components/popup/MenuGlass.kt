package com.ninezero.halo.core.ui.components.popup

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.ninezero.halo.core.ui.components.glass.GLASS_SHADER
import com.ninezero.halo.core.ui.components.glass.LensRenderer
import com.ninezero.halo.core.ui.components.glass.LensStyle
import com.ninezero.halo.core.ui.components.glass.LensValue
import com.ninezero.halo.core.ui.components.glass.roundPath
import com.ninezero.halo.core.ui.components.glass.setBox
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeEffectFactory
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect

private val ClearBlur = 3.dp
private val FrostBlur = 18.dp
private val LightSurface = Color(0xFFF7F7F7).copy(alpha = 0.75f)
private val DarkSurface = Color(0xFF464648).copy(alpha = 0.8f)

/** 메뉴 배경 유리, 그림자용으로 [margin]만큼 크게 그림 */
@Composable
internal fun Modifier.menuGlass(state: HazeState, motion: MenuMotion, press: MenuPress, margin: Dp, backdrop: Color): Modifier {
    val isDark = LocalIsDarkTheme.current
    return hazeEffect(
        factory = MenuGlassFactory,
        input = HazeInput.Sources(state),
        style = LensStyle(0.dp) {
            motion.frame(this)?.let { MenuGlass(it, margin.toPx(), press.glow.coerceIn(0f, 1f), press.finger, isDark, backdrop) }
        }
    )
}

/** 펼쳐질 때 가장자리 글자가 휘고 흐려지는 효과 */
@Composable
internal fun Modifier.menuText(motion: MenuMotion, margin: Dp): Modifier {
    val shader = remember { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) RuntimeShader(MENU_TEXT_SHADER) else null }
    return graphicsLayer {
        val frame = motion.frame(this)
        alpha = if (frame != null) frame.textAlpha * frame.alpha else 0f
        renderEffect = if (frame != null && (frame.textBlur > 0f || frame.textWarp > 0f)) {
            textEffect(frame, margin.toPx(), shader)?.asComposeRenderEffect()
        } else {
            null
        }
    }
}

private fun Density.textEffect(frame: MenuFrame, margin: Float, shader: RuntimeShader?): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val blur = if (frame.textBlur > 0.5f) {
        RenderEffect.createBlurEffect(frame.textBlur, frame.textBlur, Shader.TileMode.DECAL)
    } else {
        null
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || shader == null) return blur
    shader.setShape(frame, Offset(margin, margin), density)
    shader.setFloatUniform("warp", frame.textWarp)
    val warp = RenderEffect.createRuntimeShaderEffect(shader, "content")
    return if (blur != null) RenderEffect.createChainEffect(warp, blur) else warp
}

private data class MenuGlass(
    val frame: MenuFrame,
    val margin: Float,
    val touchGlow: Float,
    val finger: Offset,
    val isDark: Boolean,
    override val backdrop: Color
) : LensValue

private val MenuGlassFactory = HazeEffectFactory<LensStyle<MenuGlass>> { MenuGlassRenderer() }

private class MenuGlassRenderer : LensRenderer<MenuGlass>(MENU_GLASS_SHADER) {
    override fun Density.blurRadius(value: MenuGlass): Float = lerp(ClearBlur.toPx(), FrostBlur.toPx(), value.frame.frost)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun Density.setUniforms(shader: RuntimeShader, value: MenuGlass, origin: Offset) {
        val frame = value.frame
        shader.setShape(frame, origin + Offset(value.margin, value.margin), density)
        shader.setFloatUniform("glow", frame.glow)
        shader.setFloatUniform("touchGlow", value.touchGlow)
        shader.setFloatUniform("finger", value.finger.x / density, value.finger.y / density)
        shader.setFloatUniform("frost", frame.frost)
        shader.setFloatUniform("alpha", frame.alpha)
        shader.setFloatUniform("dark", if (value.isDark) 1f else 0f)
    }

    // 셰이더가 없으면 흐린 유리만
    override fun DrawScope.drawFallback(layer: GraphicsLayer, value: MenuGlass) {
        val frame = value.frame
        val bounds = frame.bounds.translate(value.margin, value.margin)
        clipPath(roundPath(bounds, frame.corner)) {
            drawLayer(layer)
            drawRect(if (value.isDark) DarkSurface else LightSurface, bounds.topLeft, bounds.size, alpha = frame.alpha)
            drawRect(Color.White, bounds.topLeft, bounds.size, alpha = 0.12f * value.touchGlow * frame.alpha)
        }
    }
}

/** [origin]은 셰이더 좌표에서 메뉴 왼쪽 위 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun RuntimeShader.setShape(frame: MenuFrame, origin: Offset, unit: Float) {
    setFloatUniform("origin", origin.x, origin.y)
    setFloatUniform("unit", unit)
    setBox("menu", frame.bounds, unit)
    setFloatUniform("corner", frame.corner / unit)
    setFloatUniform("tip", frame.tipCenter.x / unit, frame.tipCenter.y / unit, frame.tipRadius / unit, frame.tipBlend / unit)
}

private const val MENU_SHAPE = GLASS_SHADER + """
uniform float4 menu;
uniform float corner;
uniform float4 tip;

// 큰 원과 작은 원을 접선으로 이은 물방울
float sdDrop(float2 p, float2 a, float2 b, float r1, float r2) {
    float2 ba = b - a;
    float h = length(ba);
    if (h <= r1 - r2) {
        return length(p - a) - r1;
    }
    float2 axis = ba / h;
    float2 q = p - a;
    q = float2(abs(dot(q, float2(-axis.y, axis.x))), dot(q, axis));
    float m = (r1 - r2) / h;
    float n = sqrt(1.0 - m * m);
    float k = dot(q, float2(-m, n));
    if (k < 0.0) {
        return length(q) - r1;
    }
    if (k > n * h) {
        return length(q - float2(0.0, h)) - r2;
    }
    return dot(q, float2(n, m)) - r1;
}

float sdShape(float2 p) {
    float d = sdRoundBox(p, menu, corner);
    if (tip.z <= 0.2) {
        return d;
    }
    float2 from = float2(menu.x, menu.y - max(menu.w - menu.z, 0.0) * 0.8);
    float drop = sdDrop(p, from, tip.xy, min(menu.z, menu.w) * 0.97, tip.z);
    return sdJoin(d, drop, max(tip.w, 0.01));
}

float2 normalAt(float2 p) {
    float2 h = float2(0.5, 0.0);
    float2 grad = float2(sdShape(p + h.xy) - sdShape(p - h.xy), sdShape(p + h.yx) - sdShape(p - h.yx));
    return grad / max(length(grad), 0.0001);
}
"""

// 라이트에서 글자가 보이도록 최소 밝기 적용
private const val MENU_GLASS_SHADER = MENU_SHAPE + """
uniform float glow;
uniform float touchGlow;
uniform float2 finger;
uniform float frost;
uniform float alpha;
uniform float dark;

const float LIGHT_FLOOR = 0.80;

float3 saturated(float3 c, float k) {
    float m = luma(c);
    return clamp(m + (c - m) * k, 0.0, 1.0);
}

half4 main(float2 coord) {
    float2 p = (coord - origin) / unit;
    float sd = sdShape(p);
    float coverage = clamp(0.5 - sd * unit, 0.0, 1.0) * alpha;
    float shadow = mix(0.03, 0.05, dark) * (1.0 - smoothstep(-16.0, 26.0, sdShape(p - float2(0.0, 7.0)))) * alpha * frost;
    if (coverage <= 0.0) {
        return half4(0.0, 0.0, 0.0, shadow);
    }
    float2 n = normalAt(p);
    float depth = max(-sd, 0.0);

    // 가장자리로 갈수록 바깥 색이 휘어 들어옴
    float3 b = behind(p + n * circleMap(1.0 - depth / 14.0) * 12.0);
    float3 color;
    if (dark > 0.5) {
        color = darkGlass(saturated(b, 1.1));
    } else {
        float k = max(0.48, (LIGHT_FLOOR - luma(b)) / max(1.0 - luma(b), 0.01));
        color = lightGlass(saturated(b, 1.15), k);
    }

    if (glow > 0.0) {
        float2 u = (p - menu.xy) / menu.zw;
        float3 hue = behind(p);
        hue -= luma(hue);
        float3 lit = clamp(mix(0.97, 0.74, dark) + hue * 1.9, 0.0, 1.0);
        color = mix(color, lit, glow * (1.0 - 0.35 * min(dot(u, u), 1.0)));
    }

    // 누른 손끝에서 줄을 따라 넓게 퍼짐
    if (touchGlow > 0.0) {
        float2 u = p - finger;
        float fall = exp(-(u.x * u.x / 3600.0 + u.y * u.y / 900.0));
        float3 hue = behind(p);
        hue -= luma(hue);
        float3 lit = clamp(float3(mix(1.0, 0.92, dark)) + hue * 1.3, 0.0, 1.0);
        color = mix(color, lit, touchGlow * mix(0.06 + 0.64 * fall, 0.03 + 0.28 * fall, dark));
    }

    float rim = (depth - 1.2) / 0.8;
    color += mix(0.05, 0.055, dark) * exp(-rim * rim) * (0.25 + 0.75 * abs(n.y));
    float line = mix(0.10, mix(0.16, 0.26, dark), abs(n.x)) * (1.0 - smoothstep(0.3, 1.1, depth));
    color = clamp(color * (1.0 - line), 0.0, 1.0);
    return half4(half3(color) * coverage, coverage + shadow * (1.0 - coverage));
}
"""

private const val MENU_TEXT_SHADER = MENU_SHAPE + """
uniform float warp;

half4 main(float2 coord) {
    float2 p = (coord - origin) / unit;
    float sd = sdShape(p);
    float coverage = clamp(0.5 - sd * unit, 0.0, 1.0);
    if (coverage <= 0.0) {
        return half4(0.0);
    }
    float2 source = p - normalAt(p) * warp * 17.0 * circleMap(1.0 - max(-sd, 0.0) / 26.0);
    return content.eval(source * unit + origin) * coverage;
}
"""
