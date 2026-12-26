package com.ninezero.halo.core.ui.components.layout

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private const val FAR_SCROLL_ITEM_COUNT = 2

/** 톱바가 차지하는 높이 */
@Composable
fun collapsingGlassTopBarHeight(): Dp =
    WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding() +
        TopAppBarDefaults.TopAppBarExpandedHeight

/** 스크롤된 목록이 탭 뒤로 비치지 않게 자름 */
fun Modifier.clipAboveCollapsingTab(listTop: Dp, isCollapsed: () -> Boolean): Modifier =
    drawWithContent {
        clipRect(top = if (isCollapsed()) 0f else listTop.toPx()) {
            this@drawWithContent.drawContent()
        }
    }

/** 탭을 밀면 [list] 스크롤, 누르면 멈춤 */
@Composable
fun Modifier.collapsingTabDrag(list: LazyListState): Modifier {
    val coroutineScope = rememberCoroutineScope()
    val dragState = remember(list) { TabDragState(list) }
    return pointerInput(list) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            coroutineScope.launch { list.stopScroll() }
        }
    }.scrollable(state = dragState, orientation = Orientation.Vertical, reverseDirection = true)
}

// 누름까지 스크롤로 처리하면 맨 위 이동이 끊김
private class TabDragState(list: LazyListState) : ScrollableState by list {
    override val isScrollInProgress = false
}

/** 맨 위로 이동, 멀면 애니메이션 없이 */
suspend fun LazyListState.jumpOrAnimateToTop() {
    if (firstVisibleItemIndex >= FAR_SCROLL_ITEM_COUNT) scrollToItem(0) else animateScrollToItem(0)
}

/** 헤더가 보이면 다른 탭의 목록을 맨 위로 */
@Composable
fun ResetListsWhenHeaderShows(
    lists: List<LazyListState>,
    activeList: () -> LazyListState,
    isHeaderVisible: () -> Boolean
) {
    val currentActiveList by rememberUpdatedState(activeList)
    val currentIsHeaderVisible by rememberUpdatedState(isHeaderVisible)
    LaunchedEffect(lists) {
        snapshotFlow { currentIsHeaderVisible() }
            .filter { it }
            .collect {
                val active = currentActiveList()
                lists.filter { it !== active }.forEach { it.requestScrollToItem(0) }
            }
    }
}
