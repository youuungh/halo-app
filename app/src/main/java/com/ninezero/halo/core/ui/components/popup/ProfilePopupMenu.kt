package com.ninezero.halo.core.ui.components.popup

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import dev.chrisbanes.haze.HazeState

@Composable
fun ProfilePopupMenu(
    isFollowing: Boolean,
    hazeState: HazeState,
    trigger: IntRect,
    onDismiss: () -> Unit,
    onVisitProfile: () -> Unit,
    onToggleFollow: () -> Unit
) {
    HaloPopupMenu(
        hazeState = hazeState,
        onDismiss = onDismiss,
        trigger = trigger
    ) {
        ProfilePopupItems(isFollowing, onVisitProfile, onToggleFollow)
    }
}

@Composable
private fun ProfilePopupItems(
    isFollowing: Boolean,
    onVisitProfile: () -> Unit,
    onToggleFollow: () -> Unit
) {
    HaloPopupMenuItem(text = "프로필 방문", icon = R.drawable.ic_profile, onClick = onVisitProfile)
    HaloPopupMenuItem(
        text = if (isFollowing) "팔로우 취소" else "팔로우",
        icon = if (isFollowing) R.drawable.ic_circle_minus else R.drawable.ic_circle_plus,
        onClick = onToggleFollow,
        destructive = isFollowing
    )
}

@Composable
private fun ProfilePopupPreviewFrame(isFollowing: Boolean) {
    HaloTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .widthIn(min = 168.dp)
            ) {
                Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                    ProfilePopupItems(isFollowing, onVisitProfile = {}, onToggleFollow = {})
                }
            }
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun ProfilePopupMenuNotFollowingPreview() {
    ProfilePopupPreviewFrame(isFollowing = false)
}

@HaloLightDarkPreview
@Composable
private fun ProfilePopupMenuFollowingPreview() {
    ProfilePopupPreviewFrame(isFollowing = true)
}
