package com.ninezero.halo.core.ui.components.viewer

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.lerp

private const val DOUBLE_TAP_ZOOM = 2.5f
private const val MAX_ZOOM = 4f

/** 확대 배율과 위치 */
@Stable
internal class ZoomState {
    var scale by mutableFloatStateOf(1f)
    var pan by mutableStateOf(Offset.Zero)

    /** 화면에 보이는 실제 이미지 크기, 이동 범위 계산용 */
    var contentSize by mutableStateOf(IntSize.Zero)

    val isZoomed: Boolean get() = scale > 1f

    fun reset() {
        scale = 1f
        pan = Offset.Zero
    }

    /** 원래 크기로 되돌리기 */
    suspend fun animateToFit() {
        if (!isZoomed) return
        val startScale = scale
        val startPan = pan
        animate(0f, 1f, animationSpec = tween(250)) { t, _ ->
            scale = lerp(startScale, 1f, t)
            pan = lerp(startPan, Offset.Zero, t)
        }
    }

    /** 두 번 탭하면 확대, 확대 중이면 원래 크기로 */
    suspend fun toggleAt(tap: Offset, containerSize: IntSize) {
        val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
        val zoomedNow = isZoomed
        val targetScale = if (zoomedNow) 1f else DOUBLE_TAP_ZOOM
        val targetPan = if (zoomedNow) Offset.Zero
        else clampZoomPan((tap - center) * (1f - DOUBLE_TAP_ZOOM), DOUBLE_TAP_ZOOM, contentSize, containerSize)
        val startScale = scale
        val startPan = pan
        animate(0f, 1f, animationSpec = tween(250)) { t, _ ->
            scale = lerp(startScale, targetScale, t)
            pan = lerp(startPan, targetPan, t)
        }
    }
}

/** 두 손가락 확대, 확대 중에는 이동도 */
internal fun Modifier.pinchZoom(zoom: ZoomState): Modifier = pointerInput(zoom) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val pressedCount = event.changes.count { it.pressed }
            if (pressedCount >= 2 || zoom.isZoomed) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val newScale = (zoom.scale * event.calculateZoom()).coerceIn(1f, MAX_ZOOM)
                val centroid = event.calculateCentroid(useCurrent = false)
                val focus = if (centroid == Offset.Unspecified) Offset.Zero else centroid - center
                // 두 손가락 가운데를 기준으로 확대
                val newPan = focus + (zoom.pan - focus) * (newScale / zoom.scale) + event.calculatePan()
                zoom.scale = newScale
                zoom.pan = clampZoomPan(newPan, newScale, zoom.contentSize, size)
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (event.changes.any { it.pressed })
        if (zoom.scale < 1.01f) zoom.reset()
    }
}

/** 확대 배율·위치 적용 */
internal fun Modifier.zoomTransform(zoom: ZoomState): Modifier = graphicsLayer {
    scaleX = zoom.scale
    scaleY = zoom.scale
    translationX = zoom.pan.x
    translationY = zoom.pan.y
}

/** 이미지가 화면 밖으로 나가지 않는 이동 범위 */
private fun clampZoomPan(pan: Offset, scale: Float, contentSize: IntSize, containerSize: IntSize): Offset {
    val maxX = ((contentSize.width * scale - containerSize.width) / 2f).coerceAtLeast(0f)
    val maxY = ((contentSize.height * scale - containerSize.height) / 2f).coerceAtLeast(0f)
    return Offset(pan.x.coerceIn(-maxX, maxX), pan.y.coerceIn(-maxY, maxY))
}
