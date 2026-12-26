package com.ninezero.halo.feature.profile.presentation.follow_list.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.ninezero.halo.core.ui.components.selector.CapsuleTabDefaults
import com.ninezero.halo.core.ui.components.selector.capsuleTabItem
import com.ninezero.halo.core.ui.components.selector.capsuleTabPress
import com.ninezero.halo.core.util.toFormattedCount
import com.ninezero.halo.feature.profile.presentation.follow_list.FollowTab
import kotlin.math.roundToInt

data class FollowTabSpec(
    val tab: FollowTab,
    val count: Int
)

@Composable
fun FollowTabRow(
    tabs: List<FollowTabSpec>,
    onTabSelected: (FollowTab) -> Unit,
    modifier: Modifier = Modifier,
    scrollFraction: () -> Float = { 0f }
) {
    val currentFraction by rememberUpdatedState(scrollFraction)
    val activeIndex by remember(tabs.size) {
        derivedStateOf { currentFraction().roundToInt().coerceIn(0, tabs.lastIndex.coerceAtLeast(0)) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(CapsuleTabDefaults.Height)
            .capsuleTabPress(tabs.size) { onTabSelected(tabs[it].tab) }
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            tabs.forEachIndexed { index, spec ->
                FollowTabItem(
                    label = spec.tab.displayName,
                    count = spec.count,
                    isSelected = index == activeIndex,
                    modifier = Modifier
                        .weight(1f)
                        .capsuleTabItem(index == activeIndex) { onTabSelected(spec.tab) }
                )
            }
        }
    }
}

@Composable
private fun FollowTabItem(
    label: String,
    count: Int,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val color = if (isSelected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = CapsuleTabDefaults.UNSELECTED_TEXT_ALPHA)
    }
    Box(
        modifier = modifier.height(CapsuleTabDefaults.Height),
        contentAlignment = Alignment.Center
    ) {
        // 한글과 숫자의 아래쪽 선을 맞추려고 한 Text로 표시
        Text(
            text = buildAnnotatedString {
                append("$label ")
                withStyle(SpanStyle(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold)) {
                    append(count.toFormattedCount())
                }
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = color,
            maxLines = 1
        )
    }
}
