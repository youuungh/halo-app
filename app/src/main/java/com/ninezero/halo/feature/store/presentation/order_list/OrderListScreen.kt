package com.ninezero.halo.feature.store.presentation.order_list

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
import com.ninezero.halo.feature.store.domain.model.creatorGroupsOrFallback
import com.ninezero.halo.feature.store.presentation.components.ShippingTrackingBottomSheet
import com.ninezero.halo.feature.store.presentation.order_list.components.OrderCard
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun OrderListScreen(
    onNavigateBack: () -> Unit,
    onNavigateToOrderDetail: (Int) -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToCreateReview: (productId: Int, orderId: Int, productName: String, productImageUrl: String?) -> Unit,
    viewModel: OrderListViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    OnReturnEffect { viewModel.onIntent(OrderListIntent.ScreenResumed) }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is OrderListSideEffect.NavigateBack -> onNavigateBack()
            is OrderListSideEffect.NavigateToDetail -> onNavigateToOrderDetail(sideEffect.orderId)
            is OrderListSideEffect.NavigateToCreateReview -> onNavigateToCreateReview(
                sideEffect.productId, sideEffect.orderId, sideEffect.productName, sideEffect.productImageUrl
            )
        }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onAction = onNavigateToCart,
        onDismiss = { viewModel.onIntent(OrderListIntent.SnackbarDismissed) }
    )

    OrderListScreenContent(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState
    )
}

@Composable
internal fun OrderListScreenContent(
    state: OrderListState,
    onIntent: (OrderListIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    PagedListScreenShell(
        title = "주문/배송",
        isRefreshing = state.isRefreshing,
        isLoading = state.isLoadingMore || state.isLoading,
        hasMore = state.hasMore,
        isEmpty = state.orders.isEmpty(),
        error = state.error,
        errorTitle = "주문 목록을 불러오지 못했습니다",
        emptyTitle = "주문 내역이 없어요",
        emptyDescription = "상품을 주문하면 여기에 표시돼요",
        onNavigateBack = { onIntent(OrderListIntent.NavigateBack) },
        onRefresh = { onIntent(OrderListIntent.Refresh) },
        onRetry = { onIntent(OrderListIntent.Load) },
        onLoadMore = { onIntent(OrderListIntent.LoadMore) },
        snackbarHostState = snackbarHostState
    ) { listState, headerHeight ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = headerHeight, bottom = 32.dp + buttonNavigationHeight())
        ) {
            items(
                items = state.orders,
                key = { "order_${it.id}" }
            ) { order ->
                OrderCard(
                    order = order,
                    isExpanded = order.id in state.expandedOrderIds,
                    onOrderClick = { onIntent(OrderListIntent.NavigateToDetail(order.id)) },
                    onToggleExpand = { onIntent(OrderListIntent.ToggleOrderExpand(order.id)) },
                    onWriteReview = { item -> onIntent(OrderListIntent.WriteReview(item, order.id)) },
                    onAddToCart = { onIntent(OrderListIntent.AddToCart(it)) },
                    onTrackShipping = { creatorId -> onIntent(OrderListIntent.ShowShippingSheet(order.id, creatorId)) }
                )
                HaloDivider()
            }

            if (state.isLoadingMore) {
                item(key = "loading_more") {
                    ListLoadMoreIndicator()
                }
            }
        }
    }

    val shippingOrderId = state.shippingSheetOrderId
    if (shippingOrderId != null) {
        val groups = state.orders.firstOrNull { it.id == shippingOrderId }?.creatorGroupsOrFallback().orEmpty()
        ShippingTrackingBottomSheet(
            group = groups.firstOrNull { it.creatorId == state.shippingSheetCreatorId } ?: groups.firstOrNull(),
            shippingStatus = state.shippingStatus,
            isLoading = state.isShippingStatusLoading,
            onDismiss = { onIntent(OrderListIntent.DismissShippingSheet) }
        )
    }
}
