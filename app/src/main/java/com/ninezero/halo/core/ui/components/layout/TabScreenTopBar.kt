package com.ninezero.halo.core.ui.components.layout

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.button.TopBarIconButton
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.modifiers.statusBarsPaddingIgnoringVisibility
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

// 블러 끝이 보이지 않게 탭 뒤까지 늘림
private val TopBarBlurExtra = 24.dp

/** 아래에 탭이 붙는 첫 화면 톱바 */
@Composable
fun TabScreenTopBar(
    title: String,
    @DrawableRes actionIcon: Int,
    actionDescription: String,
    hazeState: HazeState,
    backgroundColor: Color,
    collapseReveal: () -> Float,  // 1 = 다 접힘
    blurAlpha: () -> Float,
    onActionClick: () -> Unit
) {
    val topBarHeight = collapsingGlassTopBarHeight()
    val statusBarHeight = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()

    Box {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val height = (topBarHeight.toPx() + TopBarBlurExtra.toPx() * collapseReveal()).roundToInt()
                    val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                    layout(constraints.maxWidth, height) { placeable.place(0, 0) }
                }
                .blockTouches()
                .graphicsLayer { alpha = blurAlpha() }
                .haloBlur(hazeState, HaloBlurs.fadeDown(backgroundColor))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPaddingIgnoringVisibility()
                .height(topBarHeight - statusBarHeight)
                .padding(start = 16.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TopBarIconButton(
                onClick = onActionClick,
                icon = actionIcon,
                contentDescription = actionDescription
            )
        }
    }
}
