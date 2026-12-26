package com.ninezero.halo.feature.profile.presentation.my_profile.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.theme.DarkCreatorMenu
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState

internal val ProfileMenuCorner = 20.dp

private val LightTileTint = Color.White.copy(alpha = 0.62f)
private val DarkTileTint = Color.White.copy(alpha = 0.07f)
private val LightTileLine = Color.Black.copy(alpha = 0.11f)
private val DarkTileLine = Color.White.copy(alpha = 0.16f)

@Composable
fun ProfileMenuItem(
    @DrawableRes iconRes: Int,
    label: String,
    hazeState: HazeState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCreatorMenu: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    val contentColor = when {
        !isCreatorMenu -> MaterialTheme.colorScheme.onSurface
        isDark -> DarkCreatorMenu
        else -> MaterialTheme.colorScheme.primary
    }
    val shape = RoundedCornerShape(ProfileMenuCorner)

    Column(
        modifier = modifier
            .aspectRatio(4f / 3f)
            .bounceClick(scaleFactor = 0.955f)
            .clip(shape)
            .haloBlur(hazeState, HaloBlurs.field(MaterialTheme.colorScheme.background, tint = if (isDark) DarkTileTint else LightTileTint))
            .border(0.75.dp, if (isDark) DarkTileLine else LightTileLine, shape)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = contentColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isCreatorMenu) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
