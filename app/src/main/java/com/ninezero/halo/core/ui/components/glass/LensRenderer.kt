package com.ninezero.halo.core.ui.components.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import dev.chrisbanes.haze.HazeEffectDrawScope
import dev.chrisbanes.haze.HazeEffectLayoutScope
import dev.chrisbanes.haze.HazeEffectRenderer

// 커질 때 잘리지 않게 두는 여유
private val LensMargin = 16.dp

/** 셰이더에 넘길 값, 단위 px */
internal interface LensValue {
    val backdrop: Color  // 뒤에 화면이 없는 자리의 색
}

/** 노드 크기로 계산하는 렌즈 값, null이면 안 그림 */
internal data class LensStyle<T : LensValue>(val outset: Dp, val value: Density.(Size) -> T?)

/** 뒤 화면을 흐려 [source] 셰이더로 그림 */
internal abstract class LensRenderer<T : LensValue>(private val source: String) : HazeEffectRenderer<LensStyle<T>> {
    private var shader: RuntimeShader? = null
    private var graphicsContext: GraphicsContext? = null
    private var layer: GraphicsLayer? = null
    private var applied: Any? = null

    override fun HazeEffectLayoutScope.calculateLayerBounds(style: LensStyle<T>): Rect =
        modifierBounds.inflate(style.outset.toPx())

    override fun HazeEffectDrawScope.draw(style: LensStyle<T>) {
        val scope = this
        val value = style.value(this, modifierBounds.size) ?: return
        val margin = LensMargin.roundToPx()
        val layer = layer ?: currentValueOf(LocalGraphicsContext).let { context ->
            graphicsContext = context
            context.createGraphicsLayer().also { layer = it }
        }
        val expanded = Size(
            modifierBounds.width + modifierBounds.left * 2f,
            modifierBounds.height + modifierBounds.top * 2f
        )
        layer.record(IntSize(expanded.width.fastRoundToInt() + margin * 2, expanded.height.fastRoundToInt() + margin * 2)) {
            translate(margin.toFloat(), margin.toFloat()) { scope.drawInput() }
        }
        // 넓힌 만큼 그리는 위치를 되돌림
        val nodeOffset = modifierBounds.topLeft
        layer.topLeft = IntOffset(-margin - nodeOffset.x.fastRoundToInt(), -margin - nodeOffset.y.fastRoundToInt())
        // 셰이더 좌표에서 노드 왼쪽 위
        val origin = nodeOffset + Offset(margin.toFloat(), margin.toFloat())
        val key = value to origin
        if (key != applied) {
            layer.renderEffect = renderEffect(value, origin)?.asComposeRenderEffect()
            applied = key
        }
        // 자르지 않으면 화면 크기만큼 GPU 메모리를 씀
        clipRect(
            left = -nodeOffset.x - margin,
            top = -nodeOffset.y - margin,
            right = expanded.width - nodeOffset.x + margin,
            bottom = expanded.height - nodeOffset.y + margin
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) drawLayer(layer) else drawFallback(layer, value)
        }
    }

    open fun Density.blurRadius(value: T): Float = 0f

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    abstract fun Density.setUniforms(shader: RuntimeShader, value: T, origin: Offset)

    /** 셰이더가 없는 기기의 그리기 */
    abstract fun DrawScope.drawFallback(layer: GraphicsLayer, value: T)

    override fun dispose() {
        layer?.let { graphicsContext?.releaseGraphicsLayer(it) }
        layer = null
        graphicsContext = null
    }

    private fun Density.renderEffect(value: T, origin: Offset): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val radius = blurRadius(value)
        val blur = if (radius > 0f) RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP) else null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return blur
        val shader = shader ?: RuntimeShader(source).also { shader = it }
        shader.setFloatUniform("origin", origin.x, origin.y)
        shader.setFloatUniform("unit", density)
        shader.setColorUniform("backdrop", value.backdrop.copy(alpha = 1f).toArgb())
        setUniforms(shader, value, origin)
        val lens = RenderEffect.createRuntimeShaderEffect(shader, "content")
        return if (blur != null) RenderEffect.createChainEffect(lens, blur) else lens
    }
}
