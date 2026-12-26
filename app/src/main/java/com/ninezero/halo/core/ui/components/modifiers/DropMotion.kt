package com.ninezero.halo.core.ui.components.modifiers

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.util.fastRoundToInt
import kotlinx.coroutines.launch

private const val DROP_MIN_SCALE = 0.7f
private const val SETTLE_FRAMES = 2
private const val SHOW_MILLIS = 340
private const val SHOW_SCALE_MILLIS = 460
private const val HIDE_MILLIS = 260
private const val ICON_FADE_MILLIS = 160
private const val ICON_DELAY_MILLIS = 120
private val ShowEasing = CubicBezierEasing(0.25f, 0.9f, 0.3f, 1f)
private val HideEasing = CubicBezierEasing(0.35f, 0.1f, 0.6f, 1f)
private val HideScaleEasing = CubicBezierEasing(0.36f, -0.3f, 0.6f, 1f)
private val ShowScaleEasing = CubicBezierEasing(0.34f, 1.45f, 0.5f, 1f)

/** 바에서 물방울처럼 떨어졌다 붙는 버튼 애니메이션 */
@Stable
internal class DropMotion {
    val separation = Animatable(0f)  // 0 = 바에 붙음, 1 = 완전히 떨어짐
    val dropScale = Animatable(DROP_MIN_SCALE)
    val iconAlpha = Animatable(0f)
}

/** 다른 화면에서 돌아왔을 때는 애니메이션 없음 */
@Composable
internal fun rememberDropMotion(visible: Boolean): DropMotion {
    val motion = remember { DropMotion() }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        repeat(SETTLE_FRAMES) { withFrameNanos { } }
        settled = true
    }
    LaunchedEffect(visible) {
        if (!settled) {
            motion.separation.snapTo(if (visible) 1f else 0f)
            motion.dropScale.snapTo(if (visible) 1f else DROP_MIN_SCALE)
            motion.iconAlpha.snapTo(if (visible) 1f else 0f)
            return@LaunchedEffect
        }
        if (visible) {
            // 위치가 튕기면 다시 붙어 보여 크기만 튕김
            launch { motion.separation.animateTo(1f, tween(SHOW_MILLIS, easing = ShowEasing)) }
            launch { motion.dropScale.animateTo(1f, tween(SHOW_SCALE_MILLIS, easing = ShowScaleEasing)) }
            launch { motion.iconAlpha.animateTo(1f, tween(ICON_FADE_MILLIS, delayMillis = ICON_DELAY_MILLIS)) }
        } else {
            launch { motion.separation.animateTo(0f, tween(HIDE_MILLIS, easing = HideEasing)) }
            launch { motion.dropScale.animateTo(DROP_MIN_SCALE, tween(HIDE_MILLIS, easing = HideScaleEasing)) }
            launch { motion.iconAlpha.animateTo(0f, tween((HIDE_MILLIS * 0.45f).fastRoundToInt())) }
        }
    }
    return motion
}
