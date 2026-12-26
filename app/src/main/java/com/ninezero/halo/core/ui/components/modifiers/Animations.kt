package com.ninezero.halo.core.ui.components.modifiers

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.launch

private val BounceSpec: AnimationSpec<Float> = spring(visibilityThreshold = 0.01f)

private val PopSpec: AnimationSpec<Float> = spring(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMedium
)

private val LikePopSpec: AnimationSpec<Float> = spring(
    dampingRatio = 0.4f,
    stiffness = Spring.StiffnessMedium
)

private val ShrinkSwapSpec: AnimationSpec<Float> = tween(durationMillis = 75, easing = LinearEasing)
private const val SHRINK_SWAP_SCALE = 0.5f

/** bounceClick·popClick 공통 노드 */
private class PressScaleNode(
    var pressedScale: Float,
    var spec: AnimationSpec<Float>
) : DelegatingNode(), LayoutModifierNode {

    private val scale = Animatable(1f)

    init {
        delegate(
            SuspendingPointerInputModifierNode {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    coroutineScope.launch { scale.animateTo(pressedScale, spec) }
                    waitForUpOrCancellation()
                    coroutineScope.launch { scale.animateTo(1f, spec) }
                }
            }
        )
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                scaleX = scale.value
                scaleY = scale.value
            }
        }
    }
}

private data class PressScaleElement(
    val pressedScale: Float,
    val spec: AnimationSpec<Float>
) : ModifierNodeElement<PressScaleNode>() {
    override fun create() = PressScaleNode(pressedScale, spec)

    override fun update(node: PressScaleNode) {
        node.pressedScale = pressedScale
        node.spec = spec
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "pressScale"
        properties["pressedScale"] = pressedScale
    }
}

/** 눌림 축소 클릭 효과 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    scaleFactor: Float = 0.96f
): Modifier =
    if (!enabled) this
    else this then PressScaleElement(pressedScale = scaleFactor, spec = BounceSpec)

/** 눌림 확대 클릭 효과 */
fun Modifier.popClick(enabled: Boolean = true): Modifier =
    if (!enabled) this
    else this then PressScaleElement(pressedScale = 0.85f, spec = PopSpec)

/** 좋아요를 누르면 하트가 튀고 진동 */
@Composable
fun Modifier.likePop(liked: Boolean): Modifier {
    val hapticFeedback = LocalHapticFeedback.current
    val scale = remember { Animatable(1f) }
    // 처음 그릴 때는 효과 없음
    var lastLiked by remember { mutableStateOf(liked) }
    LaunchedEffect(liked) {
        val turnedOn = liked && !lastLiked
        lastLiked = liked
        if (turnedOn) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOn)
            scale.animateTo(1.25f, tween(durationMillis = 90))
            scale.animateTo(1f, LikePopSpec)
        } else {
            scale.snapTo(1f)
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** 작아졌다가 내용이 바뀌며 다시 커짐 */
@Composable
fun <T> ShrinkSwap(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    var shown by remember { mutableStateOf(targetState) }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(targetState) {
        if (targetState != shown) {
            scale.animateTo(SHRINK_SWAP_SCALE, ShrinkSwapSpec)
            shown = targetState
        }
        scale.animateTo(1f, ShrinkSwapSpec)
    }
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
        contentAlignment = Alignment.Center
    ) {
        content(shown)
    }
}

/** 스켈레톤 깜빡임 효과 */
@Composable
fun Modifier.shimmer(): Modifier {
    val color = rememberShimmerColor()
    return drawBehind { drawRect(color()) }
}

/** 지금 스켈레톤 색, 그리는 단계에서 읽을 것 */
@Composable
fun rememberShimmerColor(): () -> Color {
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val highlightColor = lerp(baseColor, MaterialTheme.colorScheme.surface, 0.7f)
    val progress by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerProgress"
    )
    return { lerp(baseColor, highlightColor, progress) }
}
