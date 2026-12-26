package com.ninezero.halo.feature.profile.presentation.user_profile.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.glass.BarGlass
import com.ninezero.halo.core.ui.components.glass.barGlass
import com.ninezero.halo.core.ui.components.modifiers.popClick
import com.ninezero.halo.core.ui.components.navigation.BottomBarDefaults
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState

@Composable
private fun ScrollAwareFAB(
    hazeState: HazeState,
    onClick: () -> Unit,
    contentDescription: String? = null
) {
    val hapticFeedback = LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current
    val backdrop = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .size(BottomBarDefaults.PillHeight)
            .barGlass(HazeInput.Sources(hazeState)) { size ->
                BarGlass(
                    bar = size.toRect(),
                    dropCenter = Offset.Zero,
                    dropRadius = 0f,
                    isDark = isDark,
                    backdrop = backdrop
                )
            }
            .popClick()
            .clickable(interactionSource = null, indication = null) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_chat_bubbles),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** 스크롤하면 숨는 글쓰기 버튼 */
@Composable
fun AnimatedScrollAwareFAB(
    visible: Boolean,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    onClick: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = scaleIn(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            initialScale = 0.5f
        ) + fadeIn(animationSpec = tween(durationMillis = 150)),
        exit = scaleOut(
            animationSpec = tween(durationMillis = 150),
            targetScale = 0.5f
        ) + fadeOut(animationSpec = tween(durationMillis = 150))
    ) {
        ScrollAwareFAB(
            hazeState = hazeState,
            contentDescription = contentDescription,
            onClick = onClick
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun ScrollAwareFABPreview() {
    HaloTheme {
        ScrollAwareFAB(
            hazeState = remember { HazeState() },
            contentDescription = "Add",
            onClick = {}
        )
    }
}
