package com.ninezero.halo.feature.feed.presentation.create_post.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.floatAboveNavigationBar
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import dev.chrisbanes.haze.HazeState

@Composable
fun CreatePostBottomBar(
    hazeState: HazeState,
    backgroundColor: Color,
    showSettingsButton: Boolean,
    onSettingsClick: () -> Unit,
    onTagClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .haloBlur(hazeState, HaloBlurs.fadeUp(backgroundColor))
            .blockTouches()
            .imePadding()
            .floatAboveNavigationBar()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showSettingsButton) {
            GlassIconButton(
                onClick = onSettingsClick,
                icon = R.drawable.ic_sliders,
                contentDescription = "설정",
                hazeState = hazeState,
                size = 36.dp,
                width = 54.dp,
                iconSize = 20.dp
            )
        }

        GlassIconButton(
            onClick = onTagClick,
            icon = R.drawable.ic_tag,
            contentDescription = "태그",
            hazeState = hazeState,
            size = 36.dp,
            width = 54.dp,
            iconSize = 20.dp
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun CreatePostBottomBarWithSettingsPreview() {
    HaloTheme {
        val hazeState = remember { HazeState() }
        val backgroundColor = MaterialTheme.colorScheme.background

        Surface(color = backgroundColor) {
            CreatePostBottomBar(
                hazeState = hazeState,
                backgroundColor = backgroundColor,
                showSettingsButton = true,
                onSettingsClick = {},
                onTagClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun CreatePostBottomBarWithoutSettingsPreview() {
    HaloTheme {
        val hazeState = remember { HazeState() }
        val backgroundColor = MaterialTheme.colorScheme.background

        Surface(color = backgroundColor) {
            CreatePostBottomBar(
                hazeState = hazeState,
                backgroundColor = backgroundColor,
                showSettingsButton = false,
                onSettingsClick = {},
                onTagClick = {}
            )
        }
    }
}
