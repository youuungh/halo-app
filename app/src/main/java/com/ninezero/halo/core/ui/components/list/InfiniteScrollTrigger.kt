package com.ninezero.halo.core.ui.components.list

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue

private const val LOAD_MORE_THRESHOLD = 3

@Composable
fun InfiniteScrollTrigger(
    listState: LazyListState,
    isLoading: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit
) {
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    val nearEnd by remember(listState) {
        derivedStateOf {
            val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()
            lastVisibleItem != null && lastVisibleItem.index >= listState.layoutInfo.totalItemsCount - LOAD_MORE_THRESHOLD
        }
    }
    val totalCount by remember(listState) { derivedStateOf { listState.layoutInfo.totalItemsCount } }

    // 실패하면 목록 끝을 벗어났다 와야 재시도
    var firedAtCount by remember(listState) { mutableStateOf<Int?>(null) }
    LaunchedEffect(nearEnd) {
        if (!nearEnd) firedAtCount = null
    }
    LaunchedEffect(nearEnd, isLoading, hasMore, totalCount) {
        if (nearEnd && !isLoading && hasMore && firedAtCount != totalCount) {
            firedAtCount = totalCount
            currentOnLoadMore()
        }
    }
}
