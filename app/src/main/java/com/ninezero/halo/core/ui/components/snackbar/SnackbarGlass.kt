package com.ninezero.halo.core.ui.components.snackbar

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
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
import com.ninezero.halo.core.ui.theme.SnackbarColor
import dev.chrisbanes.haze.HazeEffectFactory
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.min

private val BackdropBlur = 1.dp
private val BaseInset = 1.dp

/** 아래로 갈수록 투명해지는 유리, 블러가 없으면 불투명 */
@Composable
internal fun Modifier.snackbarGlass(state: HazeState?, shape: RoundedCornerShape): Modifier {
    val tint = SnackbarColor
    if (state == null) return clip(shape).background(tint.copy(alpha = 0.98f))
    val backdrop = MaterialTheme.colorScheme.background
    val corner = shape.topStart
    return drawBehind {
        // 뒤에 비칠 화면이 없을 때의 배경, 유리보다 조금 작게
        val inset = BaseInset.toPx()
        val base = Size(size.width - inset * 2f, size.height - inset * 2f)
        if (base.width <= 0f || base.height <= 0f) return@drawBehind
        drawRoundRect(
            brush = tintGradient(tint),
            topLeft = Offset(inset, inset),
            size = base,
            cornerRadius = CornerRadius(min(corner.toPx(size, this), size.height / 2f))
        )
    }.hazeEffect(
        factory = SnackbarGlassFactory,
        input = HazeInput.Sources(state),
        style = LensStyle(0.dp) { size ->
            SnackbarGlass(
                size = size,
                corner = corner.toPx(size, this),
                tint = tint,
                backdrop = backdrop
            )
        }
    )
}

private data class SnackbarGlass(
    val size: Size,
    val corner: Float,
    val tint: Color,
    override val backdrop: Color
) : LensValue

private val SnackbarGlassFactory = HazeEffectFactory<LensStyle<SnackbarGlass>> { SnackbarGlassRenderer() }

private class SnackbarGlassRenderer : LensRenderer<SnackbarGlass>(SNACKBAR_GLASS_SHADER) {
    override fun Density.blurRadius(value: SnackbarGlass): Float = BackdropBlur.toPx()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun Density.setUniforms(shader: RuntimeShader, value: SnackbarGlass, origin: Offset) {
        shader.setBox("box", value.size.toRect(), density)
        shader.setFloatUniform("corner", value.corner / density)
        shader.setColorUniform("tint", value.tint.copy(alpha = 1f).toArgb())
    }

    // 셰이더가 없으면 색만 옅어지게
    override fun DrawScope.drawFallback(layer: GraphicsLayer, value: SnackbarGlass) {
        clipPath(roundPath(value.size.toRect(), min(value.corner, value.size.height / 2f))) {
            drawLayer(layer)
            drawRect(tintGradient(value.tint))
        }
    }
}

/** 셰이더의 색 농도를 그라데이션으로 흉내 냄 */
private fun tintGradient(tint: Color) =
    Brush.verticalGradient(0.08f to tint, 0.68f to tint.copy(alpha = 0.57f), 1f to tint.copy(alpha = 0.04f))

private const val SNACKBAR_GLASS_SHADER = GLASS_SHADER + """
uniform float4 box;
uniform float corner;
layout(color) uniform half4 tint;

const float LINE_HEIGHT = 44.0;
const float RIM = 0.55;

float sdBox(float2 p) {
    return sdRoundBox(p, box, corner);
}

half4 main(float2 coord) {
    float2 p = (coord - origin) / unit;
    float sd = sdBox(p);
    float coverage = clamp(0.5 - sd * unit, 0.0, 1.0);
    if (coverage <= 0.0) {
        return half4(0.0);
    }
    float2 h = float2(0.5, 0.0);
    float2 n = normalize(float2(sdBox(p + h.xy) - sdBox(p - h.xy), sdBox(p + h.yx) - sdBox(p - h.yx)) + float2(1e-5));
    float depth = max(-sd, 0.0);
    // 두 줄이어도 글자 뒤 농도가 같게 아래쪽 한 줄 높이에서만 옅어짐
    float height = box.w * 2.0;
    float y = clamp(1.0 - (height - p.y) / min(height, LINE_HEIGHT), 0.0, 1.0);

    float3 b = behind(p - n * 24.0 * foldMap(clamp(1.0 - depth / 13.0, 0.0, 1.0)));
    // 글자 아래부터는 거의 투명하게 풀림
    float density = mix(1.0, 0.4, smoothstep(0.08, 1.0, y)) * mix(1.0, 0.1, smoothstep(0.68, 1.0, y));
    float3 color = mix(b, float3(tint.rgb), density);
    float line = (depth - 0.55) / 0.38;
    color = mix(color, float3(1.0), RIM * exp(-line * line) * smoothstep(0.0, 0.9, n.y));
    return half4(half3(clamp(color, 0.0, 1.0)) * coverage, coverage);
}
"""
