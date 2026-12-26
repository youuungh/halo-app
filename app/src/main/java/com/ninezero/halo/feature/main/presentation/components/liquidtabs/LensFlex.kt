package com.ninezero.halo.feature.main.presentation.components.liquidtabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.tanh

private const val SCALE_POINTS = 40f
private const val MIN_SCALE = 0.85f
private const val MAX_SCALE = 1.117f
private const val NORMALIZATION = 2167f
private const val RESPONSE = 0.463f
private const val DAMPING = 0.707f
private const val TRACKING_DAMPING = 0.673f
private const val STEP_S = 1f / 480f

/** 속도에 따라 늘어나고 줄어드는 렌즈 모양, 단위 dp */
@Stable
class LensFlex {
    var scaleX by mutableFloatStateOf(1f)
        private set
    var scaleY by mutableFloatStateOf(1f)
        private set
    var driftX by mutableFloatStateOf(0f)
        private set

    private var position = Float.NaN
    private var velocity = 0f
    private var acceleration = 0f
    private val speed = FloatArray(3)

    internal val isSettled: Boolean
        get() = abs(scaleX - 1f) < 0.0005f && abs(scaleY - 1f) < 0.0005f && abs(driftX) < 0.01f &&
            abs(speed[0]) < 0.005f && abs(speed[1]) < 0.005f && abs(speed[2]) < 0.1f

    internal fun step(sample: Float, width: Float, height: Float, tracking: Boolean, dt: Float) {
        if (position.isNaN()) {
            position = sample
            return
        }
        // 초당 120번 기준 이동 평균
        val weight = 1f - 0.7f.pow(dt * 120f)
        val filtered = position + (sample - position) * weight
        val newVelocity = velocity + ((filtered - position) / dt - velocity) * weight
        // 방향을 뺀 가속도
        acceleration += ((abs(newVelocity) - abs(velocity)) / dt - acceleration) * weight
        position = filtered
        velocity = newVelocity

        val normalized = acceleration / NORMALIZATION
        val maxX = min((width + SCALE_POINTS) / width, MAX_SCALE)
        val minX = max(MIN_SCALE, (width - SCALE_POINTS) / width)
        val maxY = min((height + SCALE_POINTS) / height, MAX_SCALE)
        val minY = max(MIN_SCALE, (height - SCALE_POINTS) / height)
        val targetX = softClamp(1f + normalized * (maxX - 1f), minX, maxX)
        val targetY = softClamp(1f + normalized * (minY - 1f), minY, maxY)
        // 앞쪽 끝은 그대로, 뒤쪽 끝이 늦게 따라옴
        val targetDrift = (1f - targetX) * 0.5f * width * sign(velocity)

        val stiffness = (2f * PI.toFloat() / RESPONSE).pow(2)
        val damping = 4f * PI.toFloat() * (if (tracking) TRACKING_DAMPING else DAMPING) / RESPONSE
        var remaining = min(dt, 0.1f)
        while (remaining > 0f) {
            val h = min(remaining, STEP_S)
            remaining -= h
            speed[0] += (-stiffness * (scaleX - targetX) - damping * speed[0]) * h
            scaleX += speed[0] * h
            speed[1] += (-stiffness * (scaleY - targetY) - damping * speed[1]) * h
            scaleY += speed[1] * h
            speed[2] += (-stiffness * (driftX - targetDrift) - damping * speed[2]) * h
            driftX += speed[2] * h
        }
    }

    /** 한계를 넘으면 범위의 3분의 1까지만 천천히 증가 */
    private fun softClamp(value: Float, lower: Float, upper: Float): Float {
        val reach = (upper - lower) / 3f
        return when {
            reach <= 0f -> value.coerceIn(lower, upper)
            value < lower -> lower + reach * tanh(0.55f * (value - lower) / reach)
            value > upper -> upper + reach * tanh(0.55f * (value - upper) / reach)
            else -> value
        }
    }
}

/** [position]이 움직이는 동안만 매 프레임 계산 */
@Composable
fun rememberLensFlex(position: () -> Float, width: Float, height: Float, tracking: () -> Boolean): LensFlex {
    val flex = remember { LensFlex() }
    val latestWidth by rememberUpdatedState(width)
    val latestHeight by rememberUpdatedState(height)
    LaunchedEffect(flex) {
        var last = position()
        while (true) {
            var lastNanos = 0L
            do {
                withFrameNanos { nanos ->
                    val dt = if (lastNanos == 0L) 1f / 120f else (nanos - lastNanos) / 1e9f
                    lastNanos = nanos
                    last = position()
                    if (latestWidth > 0f && latestHeight > 0f) {
                        flex.step(last, latestWidth, latestHeight, tracking(), dt.coerceAtLeast(1e-4f))
                    }
                }
            } while (!flex.isSettled || position() != last)
            snapshotFlow { position() }.first { it != last }
        }
    }
    return flex
}
