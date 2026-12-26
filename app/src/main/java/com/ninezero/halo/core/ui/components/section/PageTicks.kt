package com.ninezero.halo.core.ui.components.section

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

// 현재 페이지 눈금이 가장 김
private val TickWidth = 2.dp
private val TickGap = 6.dp
private val TickMinHeight = 7.dp
private val TickMaxHeight = 18.dp
private const val TICK_MIN_ALPHA = 0.32f
private const val TICK_WAVE_SPREAD = 1.1f  // 클수록 옆 눈금까지 길어짐

/** 스크롤에 따라 움직이는 페이지 눈금 */
@Composable
fun PageTicks(
    pagerState: PagerState,
    pageCount: Int,
    contentDescription: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val tickColor by animateColorAsState(color, label = "pageTickColor")
    Canvas(
        modifier = modifier
            .size(width = TickWidth * pageCount + TickGap * (pageCount - 1), height = TickMaxHeight)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val position = pagerState.currentPage % pageCount + pagerState.currentPageOffsetFraction
        val tickWidth = TickWidth.toPx()
        repeat(pageCount) { index ->
            // 끝과 처음이 이어져 있어 가까운 쪽으로 잼
            val direct = abs(index - position)
            val distance = min(direct, pageCount - direct)
            val height = lerp(TickMinHeight.toPx(), TickMaxHeight.toPx(), exp(-distance * distance / TICK_WAVE_SPREAD))
            drawRoundRect(
                color = tickColor,
                topLeft = Offset(index * (TickWidth + TickGap).toPx(), size.height - height),
                size = Size(tickWidth, height),
                cornerRadius = CornerRadius(tickWidth / 2f),
                alpha = lerp(TICK_MIN_ALPHA, 1f, max(0f, 1f - distance))
            )
        }
    }
}
