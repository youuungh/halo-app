package com.ninezero.halo.core.ui.components.modifiers

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

private val FloatGap = 8.dp
private val GestureBarMaxHeight = 32.dp

/** 시스템 바가 숨겨져도 유지되는 statusBars 패딩 */
@Composable
fun Modifier.statusBarsPaddingIgnoringVisibility(): Modifier =
    windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)

/** 시스템 바가 숨겨져도 유지되는 navigationBars 패딩 */
@Composable
fun Modifier.navigationBarsPaddingIgnoringVisibility(): Modifier =
    windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)

/** 제스처 막대 위로 띄우는 여백 */
@Composable
fun Modifier.floatAboveNavigationBar(navigationBars: WindowInsets = WindowInsets.navigationBars): Modifier {
    val ime = WindowInsets.ime
    return windowInsetsPadding(navigationBars).layout { measurable, constraints ->
        val barHeight = navigationBars.getBottom(this)
        val isGestureBar = barHeight in 1..GestureBarMaxHeight.roundToPx()
        val gap = FloatGap.roundToPx().let { if (isGestureBar) (ime.getBottom(this) - barHeight).coerceIn(0, it) else it }
        val placeable = measurable.measure(constraints.offset(vertical = -gap))
        layout(placeable.width, constraints.constrainHeight(placeable.height + gap)) { placeable.place(0, 0) }
    }
}

/** 버튼식 내비게이션 바 높이, 제스처 막대면 0 */
@Composable
fun buttonNavigationHeight(): Dp {
    val height = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (height > GestureBarMaxHeight) height else 0.dp
}

/** 스크롤 끝이 버튼식 내비게이션 바에 가리지 않게 띄움 */
@Composable
fun Modifier.buttonNavigationPadding(): Modifier =
    if (buttonNavigationHeight() > 0.dp) navigationBarsPadding() else this
