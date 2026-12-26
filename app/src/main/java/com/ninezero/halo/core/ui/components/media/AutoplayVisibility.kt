package com.ninezero.halo.core.ui.components.media

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs

private const val START_FRACTION = 0.5f  // 새 동영상 자동재생을 시작할 최소 가시 비율
private const val KEEP_FRACTION = 0.15f  // 재생 중 동영상을 유지할 최소 가시 비율
private const val AUTOPLAY_DEBOUNCE_MS = 150L
private const val START_MAX_VELOCITY_ITEMS_PER_SEC = 2.0f

private fun LazyListItemInfo.visibleFraction(layoutInfo: LazyListLayoutInfo): Float {
    if (size <= 0) return 0f
    val visible = (minOf(offset + size, layoutInfo.viewportEndOffset) -
        maxOf(offset, layoutInfo.viewportStartOffset)).coerceAtLeast(0)
    return visible.toFloat() / size
}

private fun <K> selectAutoplayTarget(  // 시작은 중앙 가까운 것, 유지는 이전 대상 우선
    layoutInfo: LazyListLayoutInfo,
    prev: K?,
    allowNewStart: Boolean,
    keyOf: (LazyListItemInfo) -> K?
): K? {
    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
    var startId: K? = null
    var startDistance = Int.MAX_VALUE
    var canKeepPrev = false
    for (item in layoutInfo.visibleItemsInfo) {
        val id = keyOf(item) ?: continue
        val fraction = item.visibleFraction(layoutInfo)
        if (id == prev && fraction >= KEEP_FRACTION) canKeepPrev = true
        if (fraction >= START_FRACTION) {
            val distance = abs((item.offset + item.size / 2) - viewportCenter)
            if (distance < startDistance) {
                startDistance = distance
                startId = id
            }
        }
    }
    // 빠르게 스크롤 중이면 새로 재생하지 않음
    val isNewStart = startId != null && startId != prev
    val resolved = if (isNewStart && !allowNewStart) null else startId
    return resolved ?: prev?.takeIf { canKeepPrev }
}

/** 숨겨진 탭에서 자동재생을 끄는 값 */
val LocalAutoplayEnabled = compositionLocalOf { true }

@Composable
fun <K : Any> rememberAutoplayTarget(
    listState: LazyListState,
    keyOf: (LazyListItemInfo) -> K?
): State<K?> {
    val target = remember { mutableStateOf<K?>(null) }
    val keyState = rememberUpdatedState(keyOf)
    val enabled = LocalAutoplayEnabled.current

    // 스크롤 속도, 초당 아이템 수
    val scrollVelocity = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(listState) {
        var lastPosition = Float.NaN
        var lastTimeNanos = 0L
        snapshotFlow {
            val firstSize = listState.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 1
            listState.firstVisibleItemIndex +
                listState.firstVisibleItemScrollOffset.toFloat() / firstSize.coerceAtLeast(1)
        }.collect { position ->
            val now = System.nanoTime()
            if (!lastPosition.isNaN() && lastTimeNanos != 0L) {
                val dt = (now - lastTimeNanos) / 1_000_000_000f
                if (dt > 0f) scrollVelocity.floatValue = abs(position - lastPosition) / dt
            }
            lastPosition = position
            lastTimeNanos = now
        }
    }

    LaunchedEffect(listState, enabled) {
        if (!enabled) {
            target.value = null
            return@LaunchedEffect
        }
        snapshotFlow {
            val allowNewStart = !listState.isScrollInProgress ||
                scrollVelocity.floatValue <= START_MAX_VELOCITY_ITEMS_PER_SEC
            selectAutoplayTarget(listState.layoutInfo, target.value, allowNewStart, keyState.value)
        }.collectLatest { value ->
            delay(AUTOPLAY_DEBOUNCE_MS)
            target.value = value
        }
    }
    return target
}

@Composable
fun rememberSettledVideoPostId(
    listState: LazyListState,
    videoPostIds: Set<Int>,
    keyToId: (Any?) -> Int?
): State<Int?> = rememberAutoplayTarget(listState) { item ->
    keyToId(item.key)?.takeIf { it in videoPostIds }
}
