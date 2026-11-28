package com.ninezero.halo.core.ui.components.viewer

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.theme.ViewerControlBorder
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs

internal const val SHEET_HALF_TOP = 0.44f  // 절반일 때 시트 위 끝, 화면 높이 비율
internal val SheetMediaCorner = 16.dp
internal val SheetHandleArea = 20.dp  // 손잡이 띠, 시트 본문 위 여백과 같게
internal val SheetMediaGap = 12.dp
internal const val SHEET_SETTLE_VELOCITY = 1200f

/** 상세 시트 단계 */
internal enum class ViewerSheetValue { Hidden, Half, Full }

/** 뷰어 안에서 연 뷰어, 시스템 바는 바깥 뷰어가 맡음 */
internal val LocalNestedMediaViewer = staticCompositionLocalOf { false }

/** 시트가 열렸을 때 미디어 칸, 화면 가운데 놓인 미디어를 옮겨 넣음 */
internal class SheetMediaFrame(
    val rect: Rect,
    val containerCenter: Offset,
    val cornerRadius: Float,
    val fadeHeight: Float  // 칸이 이보다 낮아지면 흐려짐
)

/** 시트가 열린 만큼 미디어를 칸에 비율대로 줄여 옮김, 원래보다 키우지 않음 */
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
        // 줄인 뒤 보이는 모서리가 같은 크기
        shape = RoundedCornerShape(target.cornerRadius / scale)
        clip = true
    }
}

/** 목록은 지금 높이 안에서만 스크롤, 펼치기는 손잡이로·목록 맨 위에서 더 당기면 시트를 내림 */
internal class SheetNestedScrollConnection(
    private val state: AnchoredDraggableState<ViewerSheetValue>
) : NestedScrollConnection {
    // 당기다 놓아 단계 사이에 걸린 경우만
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
        // 당겨 내리던 시트를 다시 올리면 원래 단계까지만, 그 위로는 목록 스크롤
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

    // 목록을 맨 위까지 튕겨도 시트는 그대로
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

@Composable
internal fun Modifier.viewerGlass(hazeState: HazeState, shape: Shape): Modifier = this
    .clip(shape)
    .haloBlur(hazeState, HaloBlurs.MediaControl)
    .border(0.5.dp, ViewerControlBorder, shape)

@Composable
internal fun ViewerRoundButton(
    hazeState: HazeState,
    icon: Int,
    contentDescription: String,
    iconSize: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .bounceClick()
            .size(32.dp)
            .viewerGlass(hazeState, CircleShape)
            .clickable(onClick = onClick),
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
