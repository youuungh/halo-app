package com.ninezero.halo.core.ui.components.layout

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// 끝에서 이 거리 안에 멈추면 완전히 접거나 펼침
private val CollapseSettleDistance = 96.dp
private val ExpandSettleDistance = 48.dp

@Composable
fun rememberCollapsibleHeaderScroll(headerState: CollapsibleHeaderState, maxCollapse: () -> Float): CollapsibleHeaderScroll {
    val density = LocalDensity.current
    return remember(headerState, maxCollapse, density) { CollapsibleHeaderScroll(headerState, maxCollapse, density) }
}

/** 헤더와 목록을 한 스크롤처럼 이음 */
class CollapsibleHeaderScroll(
    private val headerState: CollapsibleHeaderState,
    private val maxCollapse: () -> Float,
    private val density: Density
) : NestedScrollConnection {
    private var settling: Job? = null

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        // 다시 스크롤하면 자동 맞춤 취소
        if (source == NestedScrollSource.UserInput) settling?.cancel()
        return if (available.y < 0f) Offset(0f, moveHeader(available.y)) else Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0f) Offset(0f, moveHeader(available.y)) else Offset.Zero

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val target = settleTarget() ?: return Velocity.Zero
        coroutineScope {
            settling = launch {
                animate(
                    initialValue = headerState.scrollOffset,
                    targetValue = target,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) { value, _ -> headerState.scrollOffset = value }
            }
        }
        return Velocity.Zero
    }

    private fun settleTarget(): Float? {
        val offset = headerState.scrollOffset
        val collapsed = -maxCollapse()
        if (offset >= 0f || offset <= collapsed) return null
        return with(density) {
            when {
                offset - collapsed < CollapseSettleDistance.toPx() -> collapsed
                -offset < ExpandSettleDistance.toPx() -> 0f
                else -> null
            }
        }
    }

    private fun moveHeader(delta: Float): Float {
        val before = headerState.scrollOffset
        headerState.scrollOffset = (before + delta).coerceIn(-maxCollapse(), 0f)
        return headerState.scrollOffset - before
    }
}
