package com.ninezero.halo.core.ui.components.snackbar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

private val ShortPillWidth = 120.dp
private val ShowOffset = 12.dp
private val HideOffset = 8.dp

// 한 줄이면 알약, 두 줄이면 크게 둥근 사각형
private val PillShape = RoundedCornerShape(22.dp)

private val ExpandSpec: AnimationSpec<Float> = tween(durationMillis = 460, easing = CubicBezierEasing(0.34f, 1.25f, 0.64f, 1f))
private val RiseSpec: AnimationSpec<Float> = tween(durationMillis = 300, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
private val HideSpec: AnimationSpec<Float> = tween(durationMillis = 260)

/** 짧은 알약에서 옆으로 펼쳐지는 스낵바 */
@Composable
internal fun SnackbarPillHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    pillModifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    content: @Composable (SnackbarData) -> Unit
) {
    val relay = LocalSnackbarRelay.current
    // 시스템 안내는 톱바 아래에 자리가 있으면 그쪽에서 표시
    val current = hostState.currentSnackbarData?.takeUnless { it.isSystem && relay.hasNotice(hostState) }
    val motion = remember { SnackbarPillMotion() }
    // 사라지는 동안 보여 줄 내용
    var shown by remember { mutableStateOf<SnackbarData?>(null) }
    LaunchedEffect(current) {
        if (current != null) {
            motion.prepare(isReplacing = shown != null)
            shown = current
            motion.show()
        } else if (shown != null) {
            motion.hide()
            shown = null
        }
    }

    val accessibilityManager = LocalAccessibilityManager.current
    LaunchedEffect(current) {
        if (current == null) return@LaunchedEffect
        val millis = when (current.visuals.duration) {
            SnackbarDuration.Short -> 4_000L
            SnackbarDuration.Long -> 10_000L
            SnackbarDuration.Indefinite -> return@LaunchedEffect
        }
        delay(
            accessibilityManager?.calculateRecommendedTimeoutMillis(
                originalTimeoutMillis = millis,
                containsIcons = true,
                containsText = true,
                containsControls = current.visuals.actionLabel != null
            ) ?: millis
        )
        current.dismiss()
    }

    Box(modifier = modifier) {
        shown?.let { data ->
            key(data) {
                Box(
                    modifier = pillModifier
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            dismiss {
                                data.dismiss()
                                true
                            }
                        }
                        .graphicsLayer {
                            alpha = motion.alpha.value
                            translationY = motion.offset.value * density
                        }
                        .snackbarGlass(hazeState, PillShape)
                        .expandFromShortPill(motion),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.graphicsLayer { alpha = motion.contentAlpha.value }) {
                        content(data)
                    }
                }
            }
        }
    }
}

private class SnackbarPillMotion {
    val expand = Animatable(0f)
    val offset = Animatable(ShowOffset.value)
    val alpha = Animatable(0f)
    val contentAlpha = Animatable(0f)

    /** 다른 스낵바로 바뀌면 위치는 유지하고 폭만 다시 펼침 */
    suspend fun prepare(isReplacing: Boolean) {
        expand.snapTo(0f)
        contentAlpha.snapTo(0f)
        if (!isReplacing) {
            offset.snapTo(ShowOffset.value)
            alpha.snapTo(0f)
        }
    }

    suspend fun show() = coroutineScope {
        launch { alpha.animateTo(1f, tween(durationMillis = 180)) }
        launch { offset.animateTo(0f, RiseSpec) }
        launch {
            delay(40)
            launch { expand.animateTo(1f, ExpandSpec) }
            contentAlpha.animateTo(1f, tween(durationMillis = 180, delayMillis = 160))
        }
    }

    suspend fun hide() = coroutineScope {
        launch { contentAlpha.animateTo(0f, tween(durationMillis = 100)) }
        launch { expand.animateTo(0f, HideSpec) }
        launch { offset.animateTo(HideOffset.value, HideSpec) }
        launch { alpha.animateTo(0f, tween(durationMillis = 180, delayMillis = 80)) }
    }
}

/** 내용 크기는 그대로, 바깥 폭만 늘림 */
private fun Modifier.expandFromShortPill(motion: SnackbarPillMotion): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shortWidth = min(ShortPillWidth.toPx(), placeable.width * 0.6f)
    val width = lerp(shortWidth, placeable.width.toFloat(), motion.expand.value).roundToInt()
    layout(width, placeable.height) { placeable.place((width - placeable.width) / 2, 0) }
}
