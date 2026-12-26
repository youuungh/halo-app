package com.ninezero.halo.feature.main.presentation.components.liquidtabs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val VALUE_THRESHOLD = 0.001f
private const val EDGE_OVERSHOOT = 0.5f  // 끝을 넘어 끌 수 있는 폭, 탭 단위

private val FollowSpec = spring(1f, 1000f, VALUE_THRESHOLD)
private val TravelSpec = spring(0.85f, 246.7f, VALUE_THRESHOLD)  // 0.4초
private val LiftSpec = spring(1f, 631.65f, 0.001f)  // 0.25초
private val BarPressSpec = spring(0.593f, 310.8f, 0.001f)  // 바가 커졌다 돌아오는 움직임

/** 하단 바 렌즈의 위치와 떠오른 정도, 위치는 탭 번호 단위 */
class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    initialValue: Float,
    private val valueRange: ClosedRange<Float>,
    private val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit,
    private val onDragStopped: DampedDragAnimation.() -> Unit,
    private val onDrag: DampedDragAnimation.(dragAmount: Offset) -> Unit
) {
    private val position = Animatable(initialValue, VALUE_THRESHOLD)
    private val lift = Animatable(0f, 0.001f)
    private val barLift = Animatable(0f, 0.001f)

    val value: Float get() = position.value
    val targetValue: Float get() = position.targetValue
    val pressProgress: Float get() = lift.value
    val barPress: Float get() = barLift.value
    var isDragging: Boolean = false
        private set

    // 끌었는지 여부, 아니면 탭
    var hasMoved: Boolean = false
        private set
    private var travel = 0f

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        inspectDragGestures(
            onDragStart = { down ->
                isDragging = true
                hasMoved = false
                travel = 0f
                onDragStarted(down.position)
                press()
                animationScope.launch { barLift.animateTo(1f, BarPressSpec) }
            },
            onDragEnd = { stopDrag() },
            onDragCancel = { stopDrag() }
        ) { change, dragAmount ->
            travel += abs(dragAmount.x) + abs(dragAmount.y)
            if (travel > viewConfiguration.touchSlop) hasMoved = true
            if (hasMoved) {
                // 끄는 동안 탭이 눌리지 않게
                change.consume()
                onDrag(dragAmount)
            }
        }
    }

    /** 누른 탭으로 렌즈 이동 */
    fun pressTo(value: Float) {
        animationScope.launch { position.animateTo(value.coerceIn(valueRange), TravelSpec) }
    }

    fun updateValue(value: Float) {
        val target = value.coerceIn(valueRange.start - EDGE_OVERSHOOT, valueRange.endInclusive + EDGE_OVERSHOOT)
        animationScope.launch { position.animateTo(target, FollowSpec) }
    }

    fun animateToValue(value: Float) {
        val target = value.coerceIn(valueRange)
        // 이미 그 위치면 애니메이션 생략
        if (!isDragging && abs(this.value - target) < VALUE_THRESHOLD) return
        press()
        // 탭하면 바가 한 번 커졌다 돌아옴
        if (!isDragging) animationScope.launch { barLift.animateTo(0f, BarPressSpec, initialVelocity = 21f) }
        animationScope.launch { position.animateTo(target, if (isDragging) FollowSpec else TravelSpec) }
        release()
    }

    private fun stopDrag() {
        isDragging = false
        onDragStopped()
        release()
        animationScope.launch { barLift.animateTo(0f, BarPressSpec) }
    }

    private fun press() {
        animationScope.launch { lift.animateTo(1f, LiftSpec) }
    }

    /** 탭 위치에 도착하면 렌즈를 내려놓음 */
    private fun release() {
        animationScope.launch {
            awaitFrame()
            if (value != targetValue) {
                val threshold = (valueRange.endInclusive - valueRange.start) * 0.025f
                snapshotFlow { value }.first { abs(it - targetValue) < threshold }
            }
            lift.animateTo(0f, LiftSpec)
        }
    }
}
