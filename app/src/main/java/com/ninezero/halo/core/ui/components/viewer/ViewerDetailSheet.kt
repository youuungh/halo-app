package com.ninezero.halo.core.ui.components.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** 상세 시트의 단계와 위치 */
@Stable
internal class ViewerSheetState(
    val draggable: AnchoredDraggableState<ViewerSheetValue>,
    private val isEnabled: () -> Boolean,
    private val overlaySize: () -> IntSize,
    private val statusBarTop: Float,
    private val density: Density,
    private val scope: CoroutineScope
) {
    val scrollConnection = SheetNestedScrollConnection(draggable)

    val isVisible by derivedStateOf { isEnabled() && top() < overlaySize().height - 1f }
    val isFull: Boolean get() = draggable.targetValue == ViewerSheetValue.Full
    val isHalf: Boolean get() = draggable.targetValue == ViewerSheetValue.Half

    /** 시트 위쪽 위치, 배치 단계에서만 읽기 */
    fun top(): Float = draggable.offset.takeUnless { it.isNaN() } ?: overlaySize().height.toFloat()

    /** 시트가 열렸을 때 미디어 영역, 그리기 단계에서만 읽기 */
    fun mediaFrame(): SheetMediaFrame? {
        if (!isVisible) return null
        val size = overlaySize()
        val top = top()
        // 숨김 0 → 절반 1
        val progress = ((size.height - top) / (size.height * (1f - SHEET_HALF_TOP))).coerceIn(0f, 1f)
        return with(density) {
            val side = 16.dp.toPx() * progress
            SheetMediaFrame(
                rect = Rect(
                    left = side,
                    top = statusBarTop * progress,
                    right = size.width - side,
                    bottom = top - SheetMediaGap.toPx() * progress
                ),
                containerCenter = Offset(size.width / 2f, size.height / 2f),
                cornerRadius = SheetMediaCorner.toPx() * progress,
                fadeHeight = 80.dp.toPx()
            )
        }
    }

    fun openHalf() {
        scope.launch { draggable.animateTo(ViewerSheetValue.Half) }
    }

    fun close() {
        scope.launch { draggable.animateTo(ViewerSheetValue.Hidden) }
    }
}

@Composable
internal fun rememberViewerSheetState(enabled: Boolean, overlaySize: () -> IntSize): ViewerSheetState {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val statusBarTop = WindowInsets.statusBarsIgnoringVisibility.getTop(density).toFloat()
    val currentEnabled by rememberUpdatedState(enabled)

    var savedValue by rememberSaveable { mutableStateOf(ViewerSheetValue.Hidden) }
    val draggable = remember { AnchoredDraggableState(initialValue = savedValue) }
    LaunchedEffect(draggable.settledValue) { savedValue = draggable.settledValue }

    val overlayHeight = overlaySize().height
    LaunchedEffect(overlayHeight, statusBarTop) {
        if (overlayHeight == 0) return@LaunchedEffect
        draggable.updateAnchors(
            DraggableAnchors {
                ViewerSheetValue.Hidden at overlayHeight.toFloat()
                ViewerSheetValue.Half at overlayHeight * SHEET_HALF_TOP
                ViewerSheetValue.Full at statusBarTop
            }
        )
    }

    return remember(density, statusBarTop) {
        ViewerSheetState(draggable, { currentEnabled }, overlaySize, statusBarTop, density, scope)
    }
}

/** 상세 시트, 보이는 높이만큼만 그려 입력창이 화면 안에 */
@Composable
internal fun ViewerDetailSheet(sheet: ViewerSheetState, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .layout { measurable, constraints ->
                val top = if (sheet.draggable.offset.isNaN()) constraints.maxHeight
                else sheet.top().roundToInt().coerceIn(0, constraints.maxHeight)
                val placeable = measurable.measure(
                    Constraints.fixed(constraints.maxWidth, constraints.maxHeight - top)
                )
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, top) }
            }
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(MaterialTheme.colorScheme.background)
            .anchoredDraggable(
                state = sheet.draggable,
                orientation = Orientation.Vertical,
                flingBehavior = AnchoredDraggableDefaults.flingBehavior(sheet.draggable)
            )
    ) {
        if (sheet.isVisible) content()
        // 손잡이
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(SheetHandleArea)
                .anchoredDraggable(
                    state = sheet.draggable,
                    orientation = Orientation.Vertical,
                    flingBehavior = AnchoredDraggableDefaults.flingBehavior(sheet.draggable)
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            )
        }
    }
}
