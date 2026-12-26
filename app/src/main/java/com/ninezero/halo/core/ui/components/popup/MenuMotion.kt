package com.ninezero.halo.core.ui.components.popup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

private const val OPEN_SECONDS = 0.4f
private const val CLOSE_SECONDS = 0.27f

// 실측보다 빠르게 재생하는 배율
private const val OPEN_SPEED = 1.25f
private const val CLOSE_SPEED = 1.5f

private val MenuCorner = 26.dp

// 이보다 낮은 메뉴는 처음부터 한 줄 높이
private val ShortMenuHeight = 130.dp
private val DropHeight = 44.dp

// 시간(초)과 크기 비율
private val OpenWidth = Track(
    0f to 0.22f, 0.035f to 0.45f, 0.068f to 0.57f, 0.085f to 0.67f, 0.115f to 0.83f,
    0.165f to 0.95f, 0.195f to 1f, 0.235f to 1.025f, 0.3f to 1.005f, 0.4f to 1f
)
private val OpenHeight = Track(
    0f to 0.2f, 0.035f to 0.43f, 0.068f to 0.56f, 0.085f to 0.65f, 0.115f to 0.8f,
    0.165f to 0.92f, 0.195f to 0.98f, 0.235f to 1.035f, 0.3f to 1.01f, 0.4f to 1f
)
private val OpenX = Track(
    0f to 0.2f, 0.035f to 0.43f, 0.068f to 0.6f, 0.085f to 0.69f, 0.115f to 0.86f, 0.165f to 0.97f, 0.195f to 1f, 0.4f to 1f
)
private val OpenY = Track(0f to 0.14f, 0.035f to 0.55f, 0.068f to 0.8f, 0.085f to 0.9f, 0.115f to 0.96f, 0.165f to 1f, 0.4f to 1f)
private val OpenTextBlur = Track(0.04f to 8f, 0.085f to 6f, 0.115f to 3.4f, 0.135f to 2.4f, 0.165f to 0.8f, 0.2f to 0f, 0.4f to 0f)
private val OpenGlow = Track(0f to 0.95f, 0.035f to 0.5f, 0.085f to 0.22f, 0.2f to 0f, 0.4f to 0f)
private val CloseWidth = Track(
    0f to 1f, 0.028f to 0.95f, 0.05f to 0.75f, 0.08f to 0.58f, 0.125f to 0.42f,
    0.165f to 0.3f, 0.195f to 0.2f, 0.225f to 0.13f, 0.265f to 0.07f
)
private val CloseHeight = Track(
    0f to 1f, 0.028f to 0.9f, 0.05f to 0.68f, 0.08f to 0.52f, 0.125f to 0.38f,
    0.165f to 0.27f, 0.195f to 0.19f, 0.225f to 0.1f, 0.265f to 0.04f
)
private val CloseX = Track(
    0f to 0f, 0.028f to 0.04f, 0.05f to 0.2f, 0.08f to 0.34f, 0.125f to 0.46f,
    0.165f to 0.57f, 0.195f to 0.66f, 0.225f to 0.7f, 0.265f to 0.75f
)
private val CloseY = Track(
    0f to 0f, 0.028f to 0f, 0.05f to 0.02f, 0.08f to 0.23f, 0.125f to 0.44f,
    0.165f to 0.62f, 0.195f to 0.78f, 0.225f to 0.86f, 0.265f to 1f
)

// 메뉴 밖으로 끌 때 늘어나는 최대 길이
private val PullLimit = 26.dp
private val PullRange = 130.dp
private val PullSpec: AnimationSpec<Offset> = spring(0.8f, 220f)

/** 한 프레임의 메뉴 모양, 메뉴 왼쪽 위 기준 px */
internal data class MenuFrame(
    val bounds: Rect,
    val corner: Float,
    val alpha: Float = 1f,
    val frost: Float = 1f,  // 0 = 맑음, 1 = 뿌연 유리
    val glow: Float = 0f,
    val tipCenter: Offset = Offset.Zero,  // 버튼 쪽으로 뾰족한 끝
    val tipRadius: Float = 0f,
    val tipBlend: Float = 0f,
    val textAlpha: Float = 1f,
    val textBlur: Float = 0f,
    val textWarp: Float = 0f  // 가장자리 글자가 휘는 정도
)

/** 버튼에서 펼쳐졌다 돌아가는 메뉴 애니메이션 */
internal class MenuMotion {
    private val open = Animatable(0f)
    private val close = Animatable(0f)
    private val pull = Animatable(Offset.Zero, Offset.VectorConverter)

    // 버튼 위치, 정해지기 전에는 그리지 않음
    var trigger by mutableStateOf<Rect?>(null)
    var size by mutableStateOf(Size.Zero)
    var closing by mutableStateOf(false)
        private set

    suspend fun open() {
        open.animateTo(OPEN_SECONDS, tween((OPEN_SECONDS * 1000 / OPEN_SPEED).toInt(), easing = LinearEasing))
    }

    suspend fun close() {
        closing = true
        close.animateTo(CLOSE_SECONDS, tween((CLOSE_SECONDS * 1000 / CLOSE_SPEED).toInt(), easing = LinearEasing))
    }

    /** [distance]는 손가락이 메뉴 밖으로 나간 거리 */
    suspend fun pullTo(distance: Offset, density: Density) {
        val limit = with(density) { PullLimit.toPx() }
        val range = with(density) { PullRange.toPx() }
        fun soften(v: Float) = sign(v) * limit * (1f - exp(-abs(v) / range))
        pull.animateTo(Offset(soften(distance.x), soften(distance.y)), PullSpec)
    }

    fun frame(density: Density): MenuFrame? {
        val button = trigger?.center ?: return null
        if (size == Size.Zero) return null
        return with(density) { if (closing) closingFrame(button) else openingFrame(button) }
    }

    private fun Density.openingFrame(button: Offset): MenuFrame {
        val t = open.value
        val full = size
        val menu = Offset(full.width / 2f, full.height / 2f)
        var width = full.width * OpenWidth.at(t)
        var height = full.height * OpenHeight.at(t)
        if (full.height < ShortMenuHeight.toPx()) {
            val drop = max(height, lerp(DropHeight.toPx(), full.height, smooth(0f, 0.16f, t)))
            height = lerp(drop, height, smooth(0.12f, 0.25f, t))
        }
        var center = Offset(lerp(button.x, menu.x, OpenX.at(t)), lerp(button.y, menu.y, OpenY.at(t)))
        val half = min(width, height) / 2f

        // 버튼 쪽은 뾰족하게 시작해 점점 둥글어짐
        val sharpness = 1f - smooth(0.045f, 0.125f, t)
        var tipCenter = Offset.Zero
        var tipRadius = 0f
        if (sharpness > 0f) {
            val toButton = button - center + Offset(10.dp.toPx() * sign(button.x - menu.x), -6.dp.toPx())
            val direction = toButton / (hypot(toButton.x, toButton.y) + 0.001f)
            tipCenter = center + direction * (half * (0.7f + 0.5f * sharpness)) - Offset(0f, max(0f, height - width) * 0.4f)
            tipRadius = half * (0.62f - 0.44f * sharpness)
        }

        val pulled = pull.value
        center += Offset(pulled.x * 0.6f, pulled.y * 0.7f)
        height *= 1f + (abs(pulled.y) - abs(pulled.x) * 0.4f) / full.height * 0.8f
        width *= 1f + (abs(pulled.x) - abs(pulled.y) * 0.5f) / full.width * 0.8f
        return MenuFrame(
            bounds = rectAt(center, width, height),
            corner = lerp(half, menuCorner(full), smooth(0.1f, 0.24f, t)),
            alpha = min(1f, t / 0.014f + 0.4f),
            frost = smooth(0.04f, 0.22f, t),
            glow = OpenGlow.at(t),
            tipCenter = tipCenter,
            tipRadius = tipRadius,
            tipBlend = half * 0.18f,
            textAlpha = smooth(0.05f, 0.15f, t),
            textBlur = OpenTextBlur.at(t).dp.toPx(),
            textWarp = 1f - smooth(0.17f, 0.28f, t)
        )
    }

    private fun Density.closingFrame(button: Offset): MenuFrame {
        val t = close.value
        val full = size
        val menu = Offset(full.width / 2f, full.height / 2f)
        val isShort = full.height < ShortMenuHeight.toPx()
        val width = full.width * CloseWidth.at(t)
        var height = full.height * CloseHeight.at(t)
        if (isShort) height = max(height, min(width, full.height * (1f - smooth(0.1f, 0.26f, t))))
        val center = Offset(
            lerp(menu.x, button.x, if (isShort) smooth(0f, 0.24f, t) else CloseX.at(t)),
            lerp(menu.y, button.y, if (isShort) smooth(0.02f, 0.24f, t) else CloseY.at(t))
        )
        val half = min(width, height) / 2f
        val side = sign(button.x - menu.x)
        val sharpness = smooth(0.03f, 0.07f, t) * (1f - smooth(0.11f, 0.15f, t))
        val tipCenter = if (isShort) {
            center + Offset(half * 1.12f * side, -half * 0.45f)
        } else {
            center + Offset(width * 0.3f * side, -height * 0.5f - half * 0.1f * sharpness)
        }
        return MenuFrame(
            bounds = rectAt(center, width, height),
            corner = lerp(menuCorner(full), half, smooth(0f, 0.1f, t)),
            alpha = 1f - smooth(0.2f, 0.27f, t),
            frost = 1f - smooth(0f, 0.07f, t) * 0.75f,
            tipCenter = tipCenter,
            tipRadius = if (sharpness > 0.02f) half * (if (isShort) 0.3f else 0.22f) else 0f,
            tipBlend = half * 0.3f * sharpness,
            textAlpha = 1f - smooth(0.01f, 0.05f, t),
            textBlur = 14.dp.toPx() * smooth(0f, 0.06f, t),
            textWarp = smooth(0f, 0.05f, t)
        )
    }

    private fun Density.menuCorner(full: Size) = min(MenuCorner.toPx(), full.height / 2f)
}

private fun rectAt(center: Offset, width: Float, height: Float) =
    Rect(center.x - width / 2f, center.y - height / 2f, center.x + width / 2f, center.y + height / 2f)

private fun smooth(from: Float, to: Float, value: Float): Float {
    val x = ((value - from) / (to - from)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/** 측정값 사이를 잇는 곡선 */
private class Track(private vararg val points: Pair<Float, Float>) {
    fun at(time: Float): Float {
        if (time <= points.first().first) return points.first().second
        val next = points.indexOfFirst { time < it.first }
        if (next < 0) return points.last().second
        val [startTime, start] = points[next - 1]
        val [endTime, end] = points[next]
        val span = endTime - startTime
        val u = (time - startTime) / span
        val u2 = u * u
        val u3 = u2 * u
        return (2f * u3 - 3f * u2 + 1f) * start + (u3 - 2f * u2 + u) * slope(next - 1) * span +
            (3f * u2 - 2f * u3) * end + (u3 - u2) * slope(next) * span
    }

    private fun slope(index: Int): Float {
        if (index == 0 || index == points.lastIndex) return 0f
        val before = points[index - 1]
        val after = points[index + 1]
        return (after.second - before.second) / (after.first - before.first)
    }
}
