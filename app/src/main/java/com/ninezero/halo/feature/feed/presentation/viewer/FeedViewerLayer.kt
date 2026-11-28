package com.ninezero.halo.feature.feed.presentation.viewer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.os.bundleOf
import androidx.hilt.lifecycle.viewmodel.compose.rememberHiltViewModelFactory
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ninezero.halo.core.ui.components.viewer.ViewerContentLayer
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.ui.components.viewer.ViewerTarget
import com.ninezero.halo.feature.feed.presentation.comment_detail.CommentViewerActions
import com.ninezero.halo.feature.feed.presentation.comment_detail.CommentViewerEffects
import com.ninezero.halo.feature.feed.presentation.post_detail.PostViewerActions
import com.ninezero.halo.feature.feed.presentation.post_detail.PostViewerEffects
import com.ninezero.halo.feature.feed.presentation.post_detail.PostViewerSheetContent
import dev.chrisbanes.haze.HazeState

internal val ViewerSheetHandleArea = 20.dp

/** 뷰어 시트에서 다른 화면으로, 뷰어는 닫지 않고 위로 */
class FeedViewerNavigation(
    val onNavigateToUserProfile: (Int) -> Unit,
    val onNavigateToCommentDetail: (Int) -> Unit,
    val onNavigateToPost: (Int) -> Unit,
    val onNavigateToEditPost: (Int) -> Unit,
    val onNavigateToReply: (postId: Int, parentCommentId: Int?) -> Unit,
    val onNavigateToChatRoom: (Int) -> Unit
)

/** 포스트·댓글 미디어 뷰어의 반응 알약·상세 시트, 각 상세 화면과 같은 ViewModel */
class FeedViewerLayer(private val navigation: FeedViewerNavigation) : ViewerContentLayer {

    @Composable
    override fun Actions(target: ViewerTarget, hazeState: HazeState, onCommentClick: () -> Unit) = when (target) {
        is ViewerTarget.Post -> PostViewerActions(target.id, hazeState, onCommentClick)
        is ViewerTarget.Comment -> CommentViewerActions(target.id, hazeState, navigation)
    }

    @Composable
    override fun SheetContent(
        target: ViewerTarget,
        nestedScrollConnection: NestedScrollConnection,
        onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit
    ) = when (target) {
        is ViewerTarget.Post -> PostViewerSheetContent(target.id, nestedScrollConnection, onShowMediaViewer, navigation)
        // 댓글은 답글 알약이 댓글 상세 화면으로 이동해 시트를 열지 않음
        is ViewerTarget.Comment -> Unit
    }

    @Composable
    override fun Effects(
        target: ViewerTarget,
        isSheetOpen: Boolean,
        snackbarBottomPadding: Dp,
        onDismissViewer: () -> Unit
    ) = when (target) {
        is ViewerTarget.Post -> PostViewerEffects(target.id, isSheetOpen, snackbarBottomPadding, navigation, onDismissViewer)
        is ViewerTarget.Comment -> CommentViewerEffects(target.id, snackbarBottomPadding, onDismissViewer)
    }
}

/** 뷰어에서 연 포스트·댓글의 상세 ViewModel, 뷰어 위 뷰어까지 최근 몇 개만 두고 오래된 것은 정리 */
internal class ViewerViewModelStores : ViewModel() {
    private val stores = object : LinkedHashMap<String, ViewModelStore>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ViewModelStore>): Boolean {
            val evict = size > MAX_STORES
            if (evict) eldest.value.clear()
            return evict
        }
    }

    fun ownerFor(key: String): ViewModelStoreOwner {
        val store = stores.getOrPut(key) { ViewModelStore() }
        return object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }

    override fun onCleared() {
        stores.values.forEach { it.clear() }
        stores.clear()
    }

    private companion object {
        const val MAX_STORES = 4
    }
}

/** 화면 이동 인자 대신 args를 넣어 상세 ViewModel 생성 */
@Composable
internal inline fun <reified VM : ViewModel> viewerViewModel(key: String, vararg args: Pair<String, Any?>): VM {
    val entry = checkNotNull(LocalViewModelStoreOwner.current)
    val defaults = entry as HasDefaultViewModelProviderFactory
    val stores = viewModel<ViewerViewModelStores>(viewModelStoreOwner = entry)
    val owner = remember(stores, key) { stores.ownerFor(key) }
    return viewModel(
        viewModelStoreOwner = owner,
        key = key,
        factory = rememberHiltViewModelFactory(defaults.defaultViewModelProviderFactory),
        extras = MutableCreationExtras(defaults.defaultViewModelCreationExtras).apply {
            set(DEFAULT_ARGS_KEY, bundleOf(*args))
        }
    )
}
