package com.ninezero.halo.core.ui.components.viewer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.pressGlass
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs

internal const val SHEET_HALF_TOP = 0.44f  // 절반일 때 시트 위쪽 위치, 화면 높이 비율
internal val SheetMediaCorner = 16.dp
internal val SheetHandleArea = 20.dp  // 손잡이 영역 높이, 시트 본문 위 여백과 같은 값
internal val SheetMediaGap = 12.dp
internal const val SHEET_SETTLE_VELOCITY = 1200f

internal enum class ViewerSheetValue { Hidden, Half, Full }

/** 뷰어 안에서 연 뷰어인지 여부 */
internal val LocalNestedMediaViewer = staticCompositionLocalOf { false }

/** 시트가 열렸을 때 미디어 영역 */
internal class SheetMediaFrame(
    val rect: Rect,
    val containerCenter: Offset,
    val cornerRadius: Float,
    val fadeHeight: Float  // 이보다 낮아지면 흐려짐
)

/** 시트가 열린 만큼 미디어를 줄임 */
internal fun Modifier.sheetFit(frame: () -> SheetMediaFrame?): Modifier = graphicsLayer {
    val target = frame() ?: return@graphicsLayer
    if (size.width <= 0f || size.height <= 0f) return@graphicsLayer
    val scale = minOf(1f, target.rect.width / size.width, target.rect.height / size.height).coerceAtLeast(0f)
    scaleX = scale
    scaleY = scale
    translationX = target.rect.center.x - target.containerCenter.x
    translationY = target.rect.center.y - target.containerCenter.y
    alpha = (target.rect.height / target.fadeHeight).coerceIn(0f, 1f)
    if (scale > 0f) {
        // 줄여도 모서리 크기가 같게
        shape = RoundedCornerShape(target.cornerRadius / scale)
        clip = true
    }
}

/** 목록 맨 위에서 더 당기면 시트를 내림 */
internal class SheetNestedScrollConnection(
    private val state: AnchoredDraggableState<ViewerSheetValue>
) : NestedScrollConnection {
    // 시트가 두 단계 사이에 멈춰 있는지 여부
    private val isBetweenAnchors: Boolean
        get() {
            val offset = state.offset
            if (offset.isNaN()) return false
            val nearest = state.anchors.closestAnchor(offset) ?: return false
            return abs(state.anchors.positionOf(nearest) - offset) >= 1f
        }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y >= 0 || source != NestedScrollSource.UserInput) return Offset.Zero
        val offset = state.offset
        if (offset.isNaN()) return Offset.Zero
        // 원래 단계까지만 올리고 그다음은 목록 스크롤
        val room = state.anchors.positionOf(state.settledValue) - offset
        if (room >= 0f) return Offset.Zero
        return Offset(0f, state.dispatchRawDelta(maxOf(available.y, room)))
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0 && source == NestedScrollSource.UserInput) {
            Offset(0f, state.dispatchRawDelta(available.y))
        } else {
            Offset.Zero
        }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!isBetweenAnchors) return Velocity.Zero
        state.settleTo(available.y)
        return available
    }

    // 목록을 던져도 시트는 움직이지 않음
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (!isBetweenAnchors) return Velocity.Zero
        state.settleTo(available.y)
        return available
    }
}

/** 빠르게 밀면 그 방향 다음 단계, 아니면 가까운 단계 */
internal suspend fun AnchoredDraggableState<ViewerSheetValue>.settleTo(velocity: Float) {
    if (offset.isNaN()) return
    val target = if (abs(velocity) > SHEET_SETTLE_VELOCITY) {
        anchors.closestAnchor(offset, searchUpwards = velocity > 0)
    } else {
        anchors.closestAnchor(offset)
    }
    if (target != null) animateTo(target)
}

/** 사진 위 어두운 유리, [source]가 있으면 누를 때 빛남 */
@Composable
internal fun Modifier.viewerGlass(hazeState: HazeState, source: InteractionSource? = null, corner: Dp? = null): Modifier {
    val press = remember { GlassPress() }
    if (source != null) press.Follow(source)
    return pressGlass(hazeState, press, backdrop = Color.Black, isDarkGlass = true, corner = corner)
}

@Composable
internal fun ViewerRoundButton(
    hazeState: HazeState,
    icon: Int,
    contentDescription: String,
    iconSize: Dp,
    size: Dp,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(size)
            .viewerGlass(hazeState, source)
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}
