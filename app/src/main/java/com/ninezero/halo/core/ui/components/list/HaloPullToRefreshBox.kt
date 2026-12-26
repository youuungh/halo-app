package com.ninezero.halo.core.ui.components.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.snackbar.SystemNotice
import com.ninezero.halo.core.ui.components.snackbar.SystemNoticeMotion
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter

/** 당겨서 새로고침 박스, 실패 안내는 동그라미가 펴짐 */
@Composable
fun HaloPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    snackbarHostState: SnackbarHostState,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    indicatorPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val state = rememberPullToRefreshState()
    val noticeMotion = remember { SystemNoticeMotion() }
    PullToRefreshThresholdHaptic(state = state, isRefreshing = isRefreshing)

    Box(modifier = modifier.pullToRefresh(isRefreshing = isRefreshing, state = state, onRefresh = onRefresh)) {
        content()
        Indicator(
            state = state,
            isRefreshing = isRefreshing,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(indicatorPadding)
                .graphicsLayer { alpha = if (noticeMotion.hidesIndicator) 0f else 1f },
            containerColor = MaterialTheme.colorScheme.surface,
            color = MaterialTheme.colorScheme.onSurface
        )
        SystemNotice(
            hostState = snackbarHostState,
            hazeState = hazeState,
            pullState = state,
            isRefreshing = isRefreshing,
            motion = noticeMotion,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(indicatorPadding)
        )
    }
}

@Composable
fun PullToRefreshThresholdHaptic(state: PullToRefreshState, isRefreshing: Boolean) {
    val hapticFeedback = LocalHapticFeedback.current
    val currentIsRefreshing by rememberUpdatedState(isRefreshing)
    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction >= 1f }
            .distinctUntilChanged()
            .drop(1)
            .filter { it && !currentIsRefreshing }
            .collect { hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) }
    }
}
