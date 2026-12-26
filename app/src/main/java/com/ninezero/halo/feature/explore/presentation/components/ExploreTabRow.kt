package com.ninezero.halo.feature.explore.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.selector.CapsuleTabDefaults
import com.ninezero.halo.core.ui.components.selector.capsuleTabItem
import com.ninezero.halo.core.ui.components.selector.capsuleTabPress
import com.ninezero.halo.core.ui.components.selector.capsuleTabSurface
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.feature.explore.presentation.ExploreTab
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

val ExploreTabRowHeight = CapsuleTabDefaults.Height + 16.dp

@Composable
fun ExploreTabRow(
    onTabSelected: (ExploreTab) -> Unit,
    hazeState: HazeState,
    scrollFraction: () -> Float,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(ExploreTab.TRENDING, ExploreTab.POPULAR)
    // 페이지 위치에 맞춰 선택 표시 이동
    val currentFraction by rememberUpdatedState(scrollFraction)
    val currentSelectedIndex by remember(tabs.size) {
        derivedStateOf { currentFraction().roundToInt().coerceIn(0, tabs.lastIndex) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        // 배경 컨테이너
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CapsuleTabDefaults.Height)
                .capsuleTabSurface(hazeState, MaterialTheme.colorScheme.background, tabs.size, fraction = { currentFraction() })
                .capsuleTabPress(tabs.size) { onTabSelected(tabs[it]) }
        ) {
            // 탭 Row
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = index == currentSelectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(CapsuleTabDefaults.Height)
                            .capsuleTabItem(isSelected) { onTabSelected(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (tab) {
                                ExploreTab.TRENDING -> "실시간"
                                ExploreTab.POPULAR -> "인기"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = CapsuleTabDefaults.UNSELECTED_TEXT_ALPHA)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ExploreTabRowPreview() {
    HaloTheme {
        Column {
            ExploreTabRow(
                onTabSelected = {},
                hazeState = remember { HazeState() },
                scrollFraction = { 0f }
            )
            ExploreTabRow(
                onTabSelected = {},
                hazeState = remember { HazeState() },
                scrollFraction = { 1f }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ExploreTabRowDarkPreview() {
    HaloTheme(darkTheme = true) {
        Column {
            ExploreTabRow(
                onTabSelected = {},
                hazeState = remember { HazeState() },
                scrollFraction = { 0f }
            )
            ExploreTabRow(
                onTabSelected = {},
                hazeState = remember { HazeState() },
                scrollFraction = { 1f }
            )
        }
    }
}
