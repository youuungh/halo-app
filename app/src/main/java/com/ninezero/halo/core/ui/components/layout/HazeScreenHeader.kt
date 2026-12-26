package com.ninezero.halo.core.ui.components.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.modifiers.statusBarsPaddingIgnoringVisibility
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.preview.HaloSurfacePreview
import dev.chrisbanes.haze.HazeState

@Composable
fun HazeScreenHeader(
    title: String,
    hazeState: HazeState,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null,
    onHeightMeasured: ((Dp) -> Unit)? = null,  // 리스트 contentPadding용
    actions: @Composable BoxScope.() -> Unit = {}
) {
    val density = LocalDensity.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .haloBlur(hazeState, HaloBlurs.fadeDown(backgroundColor))
            .blockTouches()
            .then(
                if (onHeightMeasured != null) {
                    Modifier.onGloballyPositioned { onHeightMeasured(with(density) { it.size.height.toDp() }) }
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPaddingIgnoringVisibility()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            if (onNavigateBack != null) {
                GlassIconButton(
                    onClick = onNavigateBack,
                    icon = R.drawable.ic_chevron_left,
                    contentDescription = "뒤로가기",
                    hazeState = hazeState,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.Center)
            )

            actions()
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun HazeScreenHeaderPreview() {
    HaloSurfacePreview {
        HazeScreenHeader(
            title = "설정",
            hazeState = remember { HazeState() },
            backgroundColor = MaterialTheme.colorScheme.background,
            onNavigateBack = {}
        )
    }
}
