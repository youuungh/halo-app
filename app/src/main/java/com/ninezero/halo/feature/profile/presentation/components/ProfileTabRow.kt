package com.ninezero.halo.feature.profile.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.selector.CapsuleTabDefaults
import com.ninezero.halo.core.ui.components.selector.capsuleTabItem
import com.ninezero.halo.core.ui.components.selector.capsuleTabPress
import com.ninezero.halo.core.ui.components.selector.capsuleTabSurface
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.roundToInt

val ProfileTabRowHeight = CapsuleTabDefaults.Height + 16.dp

private const val INDICATOR_JUMP_THRESHOLD = 0.5f

enum class ProfileTab(val displayName: String) {
    // 공통 탭
    POSTS("포스트"),
    REPLIES("답글"),
    // 크리에이터 전용 탭
    HOME("홈"),
    COMMUNITY("커뮤니티"),
    STORE("스토어")
}

@Composable
fun ProfileTabRow(
    onTabSelected: (ProfileTab) -> Unit,
    tabs: List<ProfileTab>,
    hazeState: HazeState,
    scrollFraction: () -> Float,
    modifier: Modifier = Modifier,
    hazeBackgroundColor: Color = MaterialTheme.colorScheme.background
) {
    // 탭을 눌러 이동할 때만 애니메이션
    val currentFraction by rememberUpdatedState(scrollFraction)
    val indicatorFraction = remember { Animatable(scrollFraction()) }
    LaunchedEffect(Unit) {
        snapshotFlow { currentFraction() }.collectLatest { fraction ->
            if (abs(fraction - indicatorFraction.targetValue) >= INDICATOR_JUMP_THRESHOLD) {
                indicatorFraction.animateTo(fraction, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
            } else {
                indicatorFraction.snapTo(fraction)
            }
        }
    }
    val currentSelectedIndex by remember(tabs) {
        derivedStateOf { currentFraction().roundToInt().coerceIn(0, tabs.lastIndex) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        // 배경 컨테이너
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CapsuleTabDefaults.Height)
                .capsuleTabSurface(hazeState, hazeBackgroundColor, tabs.size, fraction = { indicatorFraction.value })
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
                            text = tab.displayName,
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

@HaloLightDarkPreview
@Composable
private fun ProfileTabRowPreview() {
    HaloTheme {
        Column {
            ProfileTabRow(
                onTabSelected = {},
                tabs = listOf(ProfileTab.POSTS, ProfileTab.REPLIES),
                hazeState = remember { HazeState() },
                scrollFraction = { 0f }
            )
            ProfileTabRow(
                onTabSelected = {},
                tabs = listOf(ProfileTab.HOME, ProfileTab.POSTS, ProfileTab.COMMUNITY, ProfileTab.STORE),
                hazeState = remember { HazeState() },
                scrollFraction = { 1f }
            )
        }
    }
}
