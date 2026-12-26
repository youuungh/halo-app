package com.ninezero.halo.core.ui.components.overlay

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.media.rememberImageColorsRequest
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.LockedCoverColor
import com.ninezero.halo.core.ui.theme.LockedCoverShade

/** 잠금 글 배경, 사진이 없으면 [colorUrl]의 색 */
@Composable
fun LockedCover(
    photoUrl: String?,
    colorUrl: String?,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val showColor = photoUrl == null && colorUrl != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Box(
        modifier = modifier
            .clip(shape)
            .background(LockedCoverColor),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl != null || showColor) {
            AsyncImage(
                model = photoUrl ?: rememberImageColorsRequest(colorUrl.orEmpty()),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .scale(1.3f)
                    .blur(if (showColor) 34.dp else 14.dp, BlurredEdgeTreatment.Unbounded)
            )
            Box(modifier = Modifier.matchParentSize().background(LockedCoverShade))
        }
        content()
    }
}

@Composable
fun LockedCoverLabel(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showArrow: Boolean = false,
    iconSize: Dp = 20.dp
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_lock),
            contentDescription = null,
            tint = LockedOverlayLabelColor,
            modifier = Modifier.size(iconSize)
        )
        Text(
            text = title,
            style = if (subtitle != null) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = LockedOverlayLabelColor
        )
        if (subtitle != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LockedOverlaySubLabelColor
                )
                if (showArrow) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = LockedOverlaySubLabelColor,
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(14.dp)
                    )
                }
            }
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun LockedCoverPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            LockedCover(
                photoUrl = null,
                colorUrl = null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                LockedCoverLabel(title = "비밀글", subtitle = "크리에이터만 볼 수 있습니다")
            }
        }
    }
}
