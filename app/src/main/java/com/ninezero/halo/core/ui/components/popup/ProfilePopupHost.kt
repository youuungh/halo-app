package com.ninezero.halo.core.ui.components.popup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import com.ninezero.halo.core.ui.components.snackbar.LocalSnackbarRelay
import com.ninezero.halo.core.ui.components.snackbar.showOrToast
import dev.chrisbanes.haze.HazeState

data class ProfilePopupData(
    val id: Int,
    val isFollowing: Boolean
)

class ProfilePopupHostState {
    var showPopup by mutableStateOf(false)
        internal set
    var authorId by mutableStateOf<Int?>(null)
        internal set
    var trigger by mutableStateOf(IntRect.Zero)
        internal set

    fun show(authorId: Int, trigger: IntRect) {
        this.authorId = authorId
        this.trigger = trigger
        this.showPopup = true
    }

    fun dismiss() {
        showPopup = false
        authorId = null
    }
}

@Composable
fun rememberProfilePopupHostState(): ProfilePopupHostState {
    return remember { ProfilePopupHostState() }
}

@Composable
fun ProfilePopupHost(
    state: ProfilePopupHostState,
    hazeState: HazeState,
    resolveAuthor: (Int) -> ProfilePopupData?,
    onNavigateToProfile: (Int) -> Unit,
    onFollow: (Int) -> Unit,
    onUnfollow: (Int) -> Unit
) {
    val context = LocalContext.current
    val snackbarRelay = LocalSnackbarRelay.current
    val author = state.authorId?.let { resolveAuthor(it) }

    if (state.showPopup && author != null) {
        ProfilePopupMenu(
            isFollowing = author.isFollowing,
            hazeState = hazeState,
            trigger = state.trigger,
            onDismiss = { state.dismiss() },
            onVisitProfile = {
                onNavigateToProfile(author.id)
                state.dismiss()
            },
            onToggleFollow = {
                if (author.isFollowing) {
                    onUnfollow(author.id)
                    snackbarRelay.showOrToast(context, "팔로우를 취소했습니다")
                } else {
                    onFollow(author.id)
                    snackbarRelay.showOrToast(context, "팔로우했습니다")
                }
            }
        )
    }
}

/** 팝업이 펼쳐질 버튼의 창 좌표 */
fun LayoutCoordinates.windowRect(): IntRect {
    val position = positionInWindow()
    return IntRect(IntOffset(position.x.toInt(), position.y.toInt()), size)
}
