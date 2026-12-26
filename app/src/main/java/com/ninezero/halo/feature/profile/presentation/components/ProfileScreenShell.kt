package com.ninezero.halo.feature.profile.presentation.components

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.ninezero.halo.core.ui.components.layout.OnReturnEffect
import com.ninezero.halo.core.ui.components.modifiers.LocalActiveViewerMediaKey
import com.ninezero.halo.core.ui.components.modifiers.LocalMediaSharedTransitionScope
import com.ninezero.halo.core.ui.components.viewer.LocalProfileImageOverlayVisible
import com.ninezero.halo.core.ui.components.viewer.LocalProfileImageTransitionScope
import com.ninezero.halo.core.ui.components.viewer.LocalViewerOverlayHostState
import com.ninezero.halo.core.ui.components.viewer.ProfileImageViewerOverlay
import com.ninezero.halo.core.ui.components.viewer.ProfileImageViewerState
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.ui.components.viewer.ViewerOverlayHost
import com.ninezero.halo.core.ui.components.viewer.rememberViewerOverlayHostState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

class ProfileShellCallbacks(
    val onShowMediaViewer: (items: List<ViewerMediaItem>, initialIndex: Int, ownerKey: String?) -> Unit,
    val onShowProfileImageViewer: (imageUrl: String?) -> Unit,
)

@Composable
fun ProfileScreenShell(
    onResume: () -> Unit,
    externalShowProfileImageViewer: ((String?) -> Unit)? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    content: @Composable (ProfileShellCallbacks) -> Unit
) {
    val parentViewerHost = LocalViewerOverlayHostState.current
    val localViewerHost = rememberViewerOverlayHostState()
    val viewerHostState = parentViewerHost ?: localViewerHost
    var profileImageViewerState by remember { mutableStateOf(ProfileImageViewerState()) }
    val profileViewerHazeState = remember { HazeState() }

    OnReturnEffect(onResume)

    val callbacks = ProfileShellCallbacks(
        onShowMediaViewer = { items, index, ownerKey ->
            viewerHostState.showMediaViewer(items, index, ownerKey)
        },
        onShowProfileImageViewer = { imageUrl ->
            if (externalShowProfileImageViewer != null) {
                externalShowProfileImageViewer(imageUrl)
            } else {
                profileImageViewerState = ProfileImageViewerState(
                    isVisible = true,
                    imageUrl = imageUrl
                )
            }
        }
    )

    val provideShared = externalShowProfileImageViewer == null && sharedTransitionScope != null
    val content2: @Composable () -> Unit = {
        CompositionLocalProvider(LocalViewerOverlayHostState provides viewerHostState) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (externalShowProfileImageViewer == null) {
                                Modifier.hazeSource(profileViewerHazeState)
                            } else Modifier
                        )
                ) {
                    content(callbacks)
                }

                if (externalShowProfileImageViewer == null) {
                    ProfileImageViewerOverlay(
                        state = profileImageViewerState,
                        onDismiss = {
                            profileImageViewerState =
                                profileImageViewerState.copy(isVisible = false)
                        },
                        hazeState = profileViewerHazeState,
                        sharedTransitionScope = sharedTransitionScope
                    )
                }

                if (parentViewerHost == null) {
                    ViewerOverlayHost(
                        state = viewerHostState,
                        sharedTransitionScope = sharedTransitionScope
                    )
                }
            }
        }
    }

    if (provideShared) {
        CompositionLocalProvider(
            LocalProfileImageTransitionScope provides sharedTransitionScope,
            LocalProfileImageOverlayVisible provides profileImageViewerState.isVisible,
            LocalMediaSharedTransitionScope provides sharedTransitionScope,
            LocalActiveViewerMediaKey provides viewerHostState.activeMediaKey
        ) {
            content2()
        }
    } else {
        content2()
    }
}
