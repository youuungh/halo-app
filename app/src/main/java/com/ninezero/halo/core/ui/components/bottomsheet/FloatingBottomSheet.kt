package com.ninezero.halo.core.ui.components.bottomsheet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.modifiers.floatAboveNavigationBar
import kotlinx.coroutines.launch

private val SheetCornerRadius = 34.dp
private val StretchUpLimit = 24.dp
private val DismissDistance = 120.dp
private const val DISMISS_VELOCITY = 1800f
private val ReturnSpec = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

@Composable
fun FloatingBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberHaloSheetState(),
    showDragHandle: Boolean = true,
    dismissEnabled: Boolean = true,
    fullHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    // 상태바 아래로 8dp 띄움
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topGap = if (fullHeight) (statusBarTop + 8.dp - StretchUpLimit).coerceAtLeast(0.dp) else 0.dp

    // 배경은 안쪽 카드가 그려서 시트는 투명
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RectangleShape,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        dragHandle = null,
        sheetGesturesEnabled = false,  // 카드에서 직접 처리
        contentWindowInsets = { if (fullHeight) WindowInsets(0) else BottomSheetDefaults.modalWindowInsets },
        modifier = modifier.padding(top = topGap)
    ) {
        Column(
            modifier = Modifier
                .floatAboveNavigationBar()
                .padding(horizontal = 8.dp)
                .padding(top = StretchUpLimit)  // 위로 당길 때 늘어나는 공간
                .sheetDrag(
                    color = MaterialTheme.colorScheme.surface,
                    cornerRadius = SheetCornerRadius,
                    dismissEnabled = dismissEnabled,
                    onDismiss = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismissRequest() }
                    }
                )
                .clip(RoundedCornerShape(SheetCornerRadius))
                .background(MaterialTheme.colorScheme.surface)
        ) {
            if (showDragHandle) BottomSheetDragHandle()
            content()
        }
    }
}

/** 당길수록 저항이 커지는 거리 */
private fun resistPull(distance: Float, limit: Float): Float =
    (1f - 1f / (distance * 0.55f / limit + 1f)) * limit

/** 아래로 당기면 닫히는 세로 드래그 */
@Composable
private fun Modifier.sheetDrag(
    color: Color,
    cornerRadius: Dp,
    dismissEnabled: Boolean,
    onDismiss: () -> Unit
): Modifier {
    val canDismiss by rememberUpdatedState(dismissEnabled)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }
    val upLimit = with(density) { StretchUpLimit.toPx() }
    val dismissDistance = with(density) { DismissDistance.toPx() }
    val radius = with(density) { cornerRadius.toPx() }

    return this
        // graphicsLayer보다 먼저 둬야 손가락을 그대로 따라감
        .pointerInput(Unit) {
            val tracker = VelocityTracker()
            var raw = 0f
            detectVerticalDragGestures(
                onDragStart = {
                    tracker.resetTracking()
                    raw = offsetY.value
                    scope.launch { offsetY.stop() }
                },
                onDragEnd = {
                    val velocity = tracker.calculateVelocity().y
                    if (canDismiss && (raw > dismissDistance || velocity > DISMISS_VELOCITY)) {
                        onDismiss()
                    } else {
                        scope.launch { offsetY.animateTo(0f, ReturnSpec) }
                    }
                },
                onDragCancel = {
                    scope.launch { offsetY.animateTo(0f, ReturnSpec) }
                }
            ) { change, dragAmount ->
                change.consume()
                tracker.addPosition(change.uptimeMillis, change.position)
                raw += dragAmount
                val target = if (raw >= 0f) raw else -resistPull(-raw, upLimit)
                scope.launch { offsetY.snapTo(target) }
            }
        }
        .graphicsLayer { translationY = offsetY.value }
        // 위로 당길 때 아래 빈틈 채우기
        .drawBehind {
            val stretch = -offsetY.value
            if (stretch > 0f) {
                drawRoundRect(
                    color = color,
                    size = Size(size.width, size.height + stretch),
                    cornerRadius = CornerRadius(radius)
                )
            }
        }
}
