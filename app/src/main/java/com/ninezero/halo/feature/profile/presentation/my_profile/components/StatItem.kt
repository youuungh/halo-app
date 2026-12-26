package com.ninezero.halo.feature.profile.presentation.my_profile.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.ninezero.halo.core.ui.components.text.AnimatedCounter
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.ProfileSubText

@Composable
fun StatItem(
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.Start,
        modifier = modifier.then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = onClick
                )
            } else {
                Modifier
            }
        )
    ) {
        AnimatedCounter(
            count = count,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ProfileSubText
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun StatItemPreview() {
    HaloTheme {
        Surface {
            StatItem(count = 1234, label = "팔로워")
        }
    }
}
