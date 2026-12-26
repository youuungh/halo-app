package com.ninezero.halo.core.ui.components.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 떠 있는 하단 바가 차지하는 높이 */
val LocalBottomBarPadding = compositionLocalOf { 16.dp }

/** 떠 있는 하단 바 크기 값 */
object BottomBarDefaults {
    val PillHeight: Dp = 56.dp

    val HorizontalMargin: Dp = 20.dp

    val ContentGap: Dp = 16.dp

    val PillSpace: Dp = PillHeight + ContentGap  // 내비게이션 바 높이는 제외

    /** 알약을 피할 하단 여백 */
    @Composable
    fun reservedContentPadding(): Dp {
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        return navBottom + PillSpace
    }
}
