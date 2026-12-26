package com.ninezero.halo.core.ui.components.picker

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.ninezero.halo.core.ui.components.bottomsheet.blockSheetDrag
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.preview.HaloSurfacePreview
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

private val ItemHeight = 40.dp

@Composable
fun WheelPicker(
    items: List<String>,
    selectedIndex: Int,
    onSelectedChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    visibleItemCount: Int = 5
) {
    val halfVisible = visibleItemCount / 2
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    LaunchedEffect(selectedIndex) {
        if (listState.firstVisibleItemIndex != selectedIndex) {
            listState.scrollToItem(selectedIndex)
        }
    }

    val currentItems = rememberUpdatedState(items)
    val currentSelectedIndex = rememberUpdatedState(selectedIndex)
    val currentOnSelectedChanged = rememberUpdatedState(onSelectedChanged)
    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex
        }
            .distinctUntilChanged()
            .collect { index ->
                if (index in currentItems.value.indices && index != currentSelectedIndex.value) {
                    currentOnSelectedChanged.value(index)
                }
            }
    }

    Box(
        modifier = modifier.height(ItemHeight * visibleItemCount),
        contentAlignment = Alignment.Center
    ) {
        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            modifier = Modifier.matchParentSize().blockSheetDrag(),
            overscrollEffect = null
        ) {
            // 첫 항목을 가운데 두기 위한 빈 칸
            items(halfVisible) {
                Box(modifier = Modifier.height(ItemHeight).fillMaxWidth())
            }

            items(items.size) { index ->
                val layoutInfo = listState.layoutInfo
                val viewportCenter = layoutInfo.viewportStartOffset +
                        (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset) / 2
                val lazyIndex = index + halfVisible
                val itemInfo = layoutInfo.visibleItemsInfo.find { it.index == lazyIndex }
                val distanceFromCenter = if (itemInfo != null) {
                    abs((itemInfo.offset + itemInfo.size / 2) - viewportCenter).toFloat()
                } else {
                    Float.MAX_VALUE
                }
                val maxDistance = ItemHeight.value * halfVisible * 2
                val fraction = (distanceFromCenter / maxDistance).coerceIn(0f, 1f)
                val itemAlpha = 1f - fraction * 0.7f
                val fontSize = lerp(18.sp, 14.sp, fraction)

                Box(
                    modifier = Modifier
                        .height(ItemHeight)
                        .fillMaxWidth()
                        .alpha(itemAlpha),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = items[index],
                        fontSize = fontSize,
                        fontWeight = if (fraction < 0.2f) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // 마지막 항목을 가운데 두기 위한 빈 칸
            items(halfVisible) {
                Box(modifier = Modifier.height(ItemHeight).fillMaxWidth())
            }
        }

        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .offset(y = -(ItemHeight / 2)),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )

        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .offset(y = ItemHeight / 2),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun WheelPickerPreview() {
    HaloSurfacePreview {
        WheelPicker(
            items = (1..12).map { "${it}월" },
            selectedIndex = 4,
            onSelectedChanged = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
