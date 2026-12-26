package com.ninezero.halo.feature.store.presentation.product_detail.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.meltInGlow
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState

/** 장바구니·공유 버튼 */
@Composable
fun GlassPillActionButtons(
    hazeState: HazeState,
    iconTint: Color,
    onCartClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    cartItemCount: Int = 0,
    isOverDarkPhoto: Boolean = false
) {
    val tint by animateColorAsState(if (isOverDarkPhoto) Color.White else iconTint, label = "glassPillTint")
    val isDarkGlass = isOverDarkPhoto || LocalIsDarkTheme.current
    val cartSource = remember { MutableInteractionSource() }
    val shareSource = remember { MutableInteractionSource() }
    val press = remember { GlassPress() }
    press.Follow(cartSource)
    press.Follow(shareSource, atEnd = true)
    Row(
        modifier = modifier.pressGlass(hazeState, press, isDarkGlass = isDarkGlass),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 장바구니 버튼
        Box(
            modifier = Modifier
                .clickable(interactionSource = cartSource, indication = null) { onCartClick() }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_cart),
                contentDescription = "장바구니",
                modifier = Modifier
                    .size(22.dp)
                    .then(if (!press.isAtEnd) Modifier.meltInGlow(press, isDarkGlass) else Modifier),
                tint = tint
            )
            if (cartItemCount > 0) {
                Badge(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = 0.dp)
                        .size(6.dp),
                    containerColor = MaterialTheme.colorScheme.error
                )
            }
        }

        // 구분선
        Box(
            modifier = Modifier
                .width(0.5.dp)
                .height(20.dp)
                .background(tint.copy(alpha = 0.3f))
        )

        // 공유 버튼
        Box(
            modifier = Modifier
                .clickable(interactionSource = shareSource, indication = null) { onShareClick() }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_share),
                contentDescription = "공유",
                modifier = Modifier
                    .size(22.dp)
                    .then(if (press.isAtEnd) Modifier.meltInGlow(press, isDarkGlass) else Modifier),
                tint = tint
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun GlassPillActionButtonsPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.padding(16.dp)) {
                GlassPillActionButtons(
                    hazeState = remember { HazeState() },
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onCartClick = {},
                    onShareClick = {},
                    cartItemCount = 3
                )
            }
        }
    }
}
