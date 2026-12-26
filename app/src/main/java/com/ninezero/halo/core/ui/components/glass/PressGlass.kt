package com.ninezero.halo.core.ui.components.glass

import android.graphics.RuntimeShader
import android.os.Build
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeEffectFactory
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

// 누를 때 커지는 만큼의 여유
private val GlassOutset = 20.dp
private val GlassBlur = 8.dp
private val LightInset = 8.dp  // 빛과 가장자리 사이 거리

// 누를 때 커지는 길이
private val CircleGrow = 7.2.dp
private val PillGrowWidth = 6.dp
private val PillGrowHeight = 4.dp

private val LightSurface = Color(0xFFF7F7F7).copy(alpha = 0.6f)
private val DarkSurface = Color(0xFF464648).copy(alpha = 0.7f)
private val NoFill = GlassFill(Color.Black)
private const val FILL_MIDDLE = 0.45f  // 가운데 색 위치, 셰이더와 같은 값

private val GrowSpec: AnimationSpec<Float> = spring(0.67f, 800f, 0.001f)
private val ShrinkSpec: AnimationSpec<Float> = spring(0.46f, 324f, 0.001f)
private val GlowSpec: AnimationSpec<Float> = spring(1f, 1300f, 0.001f)
private val DimSpec: AnimationSpec<Float> = spring(1f, 260f, 0.001f)
private const val MIN_PRESS_MILLIS = 110L  // 톡 눌러도 빛이 보이는 시간

/** 입력칸·금액 바처럼 넓은 유리의 흰 정도 */
const val FIELD_WHITENESS = 0.74f

/** 부풀지 않고 빛나기만 하는 유리 */
val NoGrowth: () -> Float = { 0f }

/** 유리 버튼이 눌린 정도 */
@Stable
class GlassPress {
    private val growth = Animatable(0f, 0.001f)
    private val light = Animatable(0f, 0.001f)
    val grow: Float get() = growth.value
    val glow: Float get() = light.value

    /** 아이콘이 둘인 알약에서 오른쪽 아이콘이 눌렸는지 */
    var isAtEnd by mutableStateOf(false)
        private set

    /** 누른 위치, 왼쪽 위 기준 */
    var finger by mutableStateOf(Offset.Zero)
        private set
    private var fingerFromEnd by mutableFloatStateOf(0f)

    /** [source]가 눌리면 빛남 */
    @Composable
    fun Follow(source: InteractionSource, atEnd: Boolean = false) {
        LaunchedEffect(source, atEnd) {
            coroutineScope {
                var pressedAt = 0L
                var release: Job? = null
                source.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> {
                            release?.cancel()
                            pressedAt = SystemClock.uptimeMillis()
                            isAtEnd = atEnd
                            launch { growth.animateTo(1f, GrowSpec) }
                            launch { light.animateTo(1f, GlowSpec) }
                        }

                        is PressInteraction.Release, is PressInteraction.Cancel -> release = launch {
                            delay(MIN_PRESS_MILLIS - (SystemClock.uptimeMillis() - pressedAt))
                            launch { growth.animateTo(0f, ShrinkSpec) }
                            launch { light.animateTo(0f, DimSpec) }
                        }
                    }
                }
            }
        }
    }

    suspend fun PointerInputScope.trackFinger() = awaitPointerEventScope {
        while (true) {
            val touch = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.pressed } ?: continue
            finger = touch.position
            fingerFromEnd = touch.position.x - size.width
        }
    }

    /** 가운데에서 누른 위치까지의 거리 */
    fun lightFromCenter(size: Size, inset: Float): Offset {
        val reachX = (size.width / 2f - inset).coerceAtLeast(0f)
        val reachY = (size.height / 2f - inset).coerceAtLeast(0f)
        val x = if (isAtEnd) fingerFromEnd + size.width / 2f else finger.x - size.width / 2f
        return Offset(x.coerceIn(-reachX, reachX), (finger.y - size.height / 2f).coerceIn(-reachY, reachY))
    }
}

/** 유리를 채우는 색, 왼쪽에서 오른쪽으로 번짐 */
data class GlassFill(val start: Color, val middle: Color = start, val end: Color = start)

/** 누를 때 늘어나는 길이 */
internal fun Density.glassGrowth(press: GlassPress, size: Size): Offset {
    val isCircle = size.width == size.height
    return Offset(
        (if (isCircle) CircleGrow else PillGrowWidth).toPx(),
        (if (isCircle) CircleGrow else PillGrowHeight).toPx()
    ) * press.grow
}

/** 라이트 유리에서 빛날 때 살짝 옅어지는 아이콘 */
fun Modifier.meltInGlow(press: GlassPress, isDarkGlass: Boolean): Modifier = graphicsLayer {
    alpha = if (isDarkGlass) 1f else 1f - 0.35f * press.glow
}

/** 누르면 커지고 누른 자리가 빛나는 유리 */
@Composable
fun Modifier.pressGlass(
    state: HazeState,
    press: GlassPress,
    backdrop: Color = MaterialTheme.colorScheme.background,
    isDarkGlass: Boolean = LocalIsDarkTheme.current,
    neighbor: Dp = 0.dp,  // 부풀 때 이어질 옆 버튼까지의 거리
    whiteness: Float = 0.9f,  // 라이트 유리가 하얘지는 정도
    fill: GlassFill? = null,
    fillAmount: () -> Float = { 1f },
    corner: Dp? = null,  // 알약보다 각진 모서리
    growth: () -> Float = { 1f }
): Modifier {
    val dark by animateFloatAsState(if (isDarkGlass) 1f else 0f, label = "glassDark")
    return pointerInput(press) { with(press) { trackFinger() } }.hazeEffect(
        factory = PressGlassFactory,
        input = HazeInput.Sources(state),
        style = LensStyle(GlassOutset) { size ->
            val grown = glassGrowth(press, size) * growth()
            PressGlass(
                bounds = Rect(-grown.x, -grown.y, size.width + grown.x, size.height + grown.y),
                corner = corner?.let { it.toPx() + grown.y } ?: size.height,  // 커진 만큼 모서리도 키워야 원이 유지됨
                glow = press.glow.coerceIn(0f, 1f),
                light = press.lightFromCenter(size, LightInset.toPx()),
                whiteness = whiteness,
                neighbor = if (neighbor != 0.dp && press.grow > 0f) Offset(size.width / 2f + neighbor.toPx(), size.height / 2f) else null,
                neighborRadius = size.height / 2f,
                dark = dark,
                fill = fill,
                fillAmount = if (fill != null) fillAmount().coerceIn(0f, 1f) else 0f,
                backdrop = backdrop
            )
        }
    )
}

private data class PressGlass(
    val bounds: Rect,
    val corner: Float,
    val glow: Float,
    val light: Offset,
    val whiteness: Float,
    val neighbor: Offset?,
    val neighborRadius: Float,
    val dark: Float,
    val fill: GlassFill?,
    val fillAmount: Float,
    override val backdrop: Color
) : LensValue

private val PressGlassFactory = HazeEffectFactory { PressGlassRenderer() }

private class PressGlassRenderer : LensRenderer<PressGlass>(PRESS_GLASS_SHADER) {
    override fun Density.blurRadius(value: PressGlass): Float = GlassBlur.toPx()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun Density.setUniforms(shader: RuntimeShader, value: PressGlass, origin: Offset) {
        val unit = density
        shader.setBox("glass", value.bounds, unit)
        shader.setFloatUniform("corner", value.corner / unit)
        val neighbor = value.neighbor ?: Offset.Zero
        val neighborRadius = if (value.neighbor == null) 0f else value.neighborRadius
        shader.setFloatUniform("neighbor", neighbor.x / unit, neighbor.y / unit, neighborRadius / unit)
        shader.setFloatUniform("glow", value.glow)
        shader.setFloatUniform("finger", value.light.x / unit, value.light.y / unit)
        shader.setFloatUniform("whiteness", value.whiteness)
        shader.setFloatUniform("dark", value.dark)
        val fill = value.fill ?: NoFill
        shader.setColorUniform("fillStart", fill.start.toArgb())
        shader.setColorUniform("fillMiddle", fill.middle.toArgb())
        shader.setColorUniform("fillEnd", fill.end.toArgb())
        shader.setFloatUniform("fillAmount", value.fillAmount)
    }

    // 흐린 유리에 흰빛만
    override fun DrawScope.drawFallback(layer: GraphicsLayer, value: PressGlass) {
        val bounds = value.bounds
        clipPath(roundPath(bounds, min(value.corner, bounds.height / 2f))) {
            drawLayer(layer)
            drawRect(lerp(LightSurface, DarkSurface, value.dark), bounds.topLeft, bounds.size)
            value.fill?.let {
                val brush = Brush.horizontalGradient(
                    0f to it.start, FILL_MIDDLE to it.middle, 1f to it.end,
                    startX = bounds.left,
                    endX = bounds.right
                )
                drawRect(brush, bounds.topLeft, bounds.size, alpha = value.fillAmount)
            }
            drawRect(Color.White.copy(alpha = 0.25f * value.glow), bounds.topLeft, bounds.size)
        }
    }
}

private const val PRESS_GLASS_SHADER = GLASS_SHADER + """
uniform float4 glass;
uniform float corner;
uniform float3 neighbor;
uniform float glow;
uniform float2 finger;
uniform float whiteness;
uniform float dark;
layout(color) uniform half4 fillStart;
layout(color) uniform half4 fillMiddle;
layout(color) uniform half4 fillEnd;
uniform float fillAmount;

const float NECK = 9.0;
const float FILL_MIDDLE = 0.45;

float sdGlass(float2 p) {
    return sdRoundBox(p, glass, corner);
}

float sdNeighbor(float2 p) {
    return length(p - neighbor.xy) - neighbor.z;
}

float sdShape(float2 p) {
    float d = sdGlass(p);
    return neighbor.z > 0.0 ? sdJoin(d, sdNeighbor(p), NECK) : d;
}

half4 main(float2 coord) {
    float2 p = (coord - origin) / unit;
    float sd = sdShape(p);
    float coverage = clamp(0.5 - sd * unit, 0.0, 1.0);
    if (neighbor.z > 0.0) {
        // 옆 버튼 자리는 옆 버튼이 그림
        coverage *= clamp(0.5 + sdNeighbor(p) * unit, 0.0, 1.0);
    }
    if (coverage <= 0.0) {
        return half4(0.0);
    }
    float2 h = float2(0.5, 0.0);
    float2 grad = float2(sdShape(p + h.xy) - sdShape(p - h.xy), sdShape(p + h.yx) - sdShape(p - h.yx));
    float2 n = grad / max(length(grad), 0.0001);
    float depth = max(-sd, 0.0);

    float3 b = behind(p + n * circleMap(1.0 - depth / 8.0) * 7.0);
    float m = luma(b);
    float height = clamp((p.y - glass.y) / glass.w * 0.5 + 0.5, 0.0, 1.0);
    float3 color = mix(lightGlass(b, whiteness) * mix(0.968, 0.992, height), darkGlass(b), dark);
    float across = clamp((p.x - glass.x) / glass.z * 0.5 + 0.5, 0.0, 1.0);
    float3 fill = across < FILL_MIDDLE
        ? mix(float3(fillStart.rgb), float3(fillMiddle.rgb), across / FILL_MIDDLE)
        : mix(float3(fillMiddle.rgb), float3(fillEnd.rgb), (across - FILL_MIDDLE) / (1.0 - FILL_MIDDLE));
    // 검정·흰 채움에는 색을 섞지 않음
    float vivid = clamp((max(fill.r, max(fill.g, fill.b)) - min(fill.r, min(fill.g, fill.b))) * 3.0, 0.0, 1.0);
    float3 filled = fill + vivid * (float3(0.05, 0.035, 0.0) * (1.0 - height) + (b - m) * 0.1 + (m - 0.5) * 0.05);
    color = mix(color, clamp(filled, 0.0, 1.0), fillAmount * mix(1.0, 0.96, vivid));

    // 빛은 버튼 안에서만 손끝에서 퍼짐
    float light = glow * clamp(0.5 - sdGlass(p) * 1.6, 0.0, 1.0);
    if (light > 0.0) {
        float2 u = p - glass.xy - finger;
        float fall = exp(-dot(u, u) / 1400.0);
        float3 hue = behind(p);
        hue -= luma(hue);
        float3 lit = clamp(float3(mix(1.0, 0.92, dark)) + hue * 1.3, 0.0, 1.0);
        float3 glassLit = mix(color, lit, light * mix(0.25 + 0.3 * fall, 0.1 + 0.22 * fall, dark));
        float3 vividLit = mix(color, mix(fill, float3(1.0), 0.6), light * (0.06 + 0.32 * fall));
        float3 plainLit = mix(color, float3(1.0), light * (0.1 + 0.22 * fall));
        color = mix(glassLit, mix(plainLit, vividLit, vivid), fillAmount);
        float edge = (depth - 0.75) / 0.4;
        color += dark * light * 0.07 * exp(-edge * edge) * smoothstep(0.45, 1.0, abs(n.y));
    }

    float rim = (depth - 1.2) / 0.8;
    color += mix(0.035, 0.065, dark) * exp(-rim * rim) * smoothstep(0.3, 1.0, abs(n.y));
    float fillRim = (depth - 0.8) / 0.5;
    color += fillAmount * 0.12 * exp(-fillRim * fillRim) * smoothstep(0.4, 1.0, abs(n.y));
    float line = mix(0.05, 0.22, abs(n.x)) * (1.0 - 0.45 * fillAmount);
    color *= 1.0 - line * (1.0 - smoothstep(0.35, 1.15, depth));
    return half4(half3(clamp(color, 0.0, 1.0)) * coverage, coverage);
}
"""
