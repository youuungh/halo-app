package com.ninezero.halo.feature.store.presentation.wishlist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.core.ui.components.layout.OnReturnEffect
import com.ninezero.halo.core.ui.components.list.PagedListScreenShell
import com.ninezero.halo.core.ui.components.loading.ListLoadMoreIndicator
import com.ninezero.halo.core.ui.components.modifiers.buttonNavigationHeight
import com.ninezero.halo.core.ui.components.section.HaloDivider
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.feature.store.presentation.wishlist.components.WishlistItem
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun WishlistScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToProductDetail: (Int) -> Unit,
    viewModel: WishlistViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    OnReturnEffect { viewModel.onIntent(WishlistIntent.ScreenResumed) }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is WishlistSideEffect.NavigateBack -> onNavigateBack()
            is WishlistSideEffect.NavigateToCart -> onNavigateToCart()
            is WishlistSideEffect.NavigateToProductDetail -> onNavigateToProductDetail(sideEffect.productId)
        }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onAction = { viewModel.onIntent(WishlistIntent.SnackbarActionClicked) },
        onSecondaryAction = { viewModel.onIntent(WishlistIntent.SnackbarSecondaryActionClicked) },
        onDismiss = { viewModel.onIntent(WishlistIntent.SnackbarDismissed) }
    )

    WishlistScreenContent(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState
    )
}

@Composable
internal fun WishlistScreenContent(
    state: WishlistState,
    onIntent: (WishlistIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    PagedListScreenShell(
        title = "위시리스트",
        isRefreshing = state.isRefreshing,
        isLoading = state.isLoadingMore || state.isLoading,
        hasMore = state.hasMore,
        isEmpty = state.items.isEmpty(),
        error = state.error,
        errorTitle = "위시리스트를 불러오지 못했습니다",
        emptyTitle = "위시리스트가 비어있어요",
        emptyDescription = "마음에 드는 상품을 위시리스트에 담아보세요",
        onNavigateBack = { onIntent(WishlistIntent.NavigateBack) },
        onRefresh = { onIntent(WishlistIntent.Refresh) },
        onRetry = { onIntent(WishlistIntent.Load) },
        onLoadMore = { onIntent(WishlistIntent.LoadMore) },
        snackbarHostState = snackbarHostState
    ) { listState, headerHeight ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = headerHeight, bottom = 32.dp + buttonNavigationHeight())
        ) {
            items(
                items = state.items,
                key = { "wishlist_${it.id}" }
            ) { wishlist ->
                Column(modifier = Modifier.animateItem()) {
                    WishlistItem(
                        wishlist = wishlist,
                        onClick = { onIntent(WishlistIntent.NavigateToProductDetail(wishlist.product.id)) },
                        onRemove = { onIntent(WishlistIntent.RemoveItem(wishlist.product.id)) },
                        onMoveToCart = { onIntent(WishlistIntent.MoveToCart(wishlist.product.id)) }
                    )
                    HaloDivider()
                }
            }

            if (state.isLoadingMore) {
                item(key = "loading_more") {
                    ListLoadMoreIndicator()
                }
            }
        }
    }
}
