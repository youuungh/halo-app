package com.ninezero.halo.feature.store.presentation.order_list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.core.util.Constants
import com.ninezero.halo.core.util.ListGeneration
import com.ninezero.halo.core.util.mergeFreshHead
import com.ninezero.halo.feature.store.domain.event.StoreEvent
import com.ninezero.halo.feature.store.domain.event.StoreEventBus
import com.ninezero.halo.feature.store.domain.model.OrderItem
import com.ninezero.halo.feature.store.domain.repository.OrderRepository
import com.ninezero.halo.feature.store.domain.usecase.AddOrderItemToCartUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

@HiltViewModel
class OrderListViewModel @Inject constructor(
    private val orderRepository: OrderRepository,
    private val addOrderItemToCartUseCase: AddOrderItemToCartUseCase,
    private val storeEventBus: StoreEventBus
) : ViewModel(), OrbitContainerHost<OrderListState, OrderListState, OrderListSideEffect> {

    override val container: OrbitContainer<OrderListState, OrderListState, OrderListSideEffect> =
        orbitContainer(OrderListState())

    private val listGeneration = ListGeneration()
    private val shippingGeneration = ListGeneration()  // 시트를 닫은 뒤 늦게 온 응답 무시용

    init {
        loadOrders()
        observeStoreEvents()
    }

    private fun observeStoreEvents() {
        storeEventBus.events
            .onEach { event ->
                when (event) {
                    is StoreEvent.OrderUpdated -> intent {
                        reduce { state.copy(orders = state.orders.map { if (it.id == event.order.id) event.order else it }) }
                    }

                    is StoreEvent.ReviewCreated -> intent {
                        val review = event.review
                        fun List<OrderItem>.reviewed() = map { if (it.productId == review.productId) it.copy(hasReview = true) else it }
                        reduce {
                            state.copy(
                                orders = state.orders.map { order ->
                                    if (order.id != review.orderId) order
                                    else order.copy(
                                        items = order.items.reviewed(),
                                        creatorGroups = order.creatorGroups.map { it.copy(items = it.items.reviewed()) }
                                    )
                                }
                            )
                        }
                    }

                    else -> Unit
                }
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: OrderListIntent) {
        when (intent) {
            is OrderListIntent.Load -> loadOrders()
            is OrderListIntent.LoadMore -> loadMore()
            is OrderListIntent.Refresh -> refresh()
            is OrderListIntent.ScreenResumed -> refreshOrdersSilently()
            is OrderListIntent.ToggleOrderExpand -> toggleExpand(intent.orderId)
            is OrderListIntent.WriteReview -> writeReview(intent.item, intent.orderId)
            is OrderListIntent.AddToCart -> addToCart(intent.item)
            is OrderListIntent.ShowShippingSheet -> showShippingSheet(intent.orderId, intent.creatorId)
            is OrderListIntent.DismissShippingSheet -> dismissShippingSheet()
            is OrderListIntent.NavigateBack -> navigateBack()
            is OrderListIntent.NavigateToDetail -> navigateToDetail(intent.orderId)
            is OrderListIntent.SnackbarDismissed -> dismissSnackbar()
        }
    }

    private fun loadOrders() = intent {
        reduce { state.copy(isLoading = true, error = null) }

        orderRepository.getMyOrders(cursor = null, limit = 20)
            .onSuccess { result ->
                listGeneration.next()
                reduce {
                    state.copy(
                        isLoading = false,
                        orders = result.items,
                        nextCursor = result.nextCursor,
                        hasMore = result.nextCursor != null
                    )
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        isLoading = false,
                        error = error.message ?: "주문 목록을 불러올 수 없습니다"
                    )
                }
            }
    }

    private fun loadMore(): Job = intent {
        if (!state.hasMore || state.isLoadingMore || state.isLoading) return@intent

        reduce { state.copy(isLoadingMore = true) }

        val generation = listGeneration.current()
        val cursor = state.nextCursor

        orderRepository.getMyOrders(cursor = cursor, limit = 20)
            .onSuccess { result ->
                if (listGeneration.current() != generation) {
                    reduce { state.copy(isLoadingMore = false) }
                    // 목록 수가 같으면 자동으로 더 불러오지 않아 직접 요청
                    if (state.hasMore) loadMore()
                    return@intent
                }
                reduce {
                    state.copy(
                        isLoadingMore = false,
                        orders = (state.orders + result.items).distinctBy { it.id },
                        nextCursor = result.nextCursor,
                        hasMore = result.nextCursor != null
                    )
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        isLoadingMore = false,
                        snackbarState = SnackbarState(error.message ?: "더 불러오지 못했습니다")
                    )
                }
            }
    }

    // 첫 페이지만 받아 앞에 합침
    private fun refreshOrdersSilently() = intent {
        if (state.isLoading || state.isRefreshing) return@intent
        orderRepository.getMyOrders(cursor = null, limit = 20)
            .onSuccess { result ->
                listGeneration.next()
                reduce {
                    val merged = state.orders.mergeFreshHead(result.items) { it.id }
                    // 기존 목록을 이어 붙였으면 커서도 그대로 사용
                    val keepsTail = merged.size > result.items.size
                    state.copy(
                        orders = merged,
                        hasMore = if (keepsTail) state.hasMore else result.nextCursor != null,
                        nextCursor = if (keepsTail) state.nextCursor else result.nextCursor,
                        error = null
                    )
                }
            }
    }

    private fun refresh() = intent {
        reduce { state.copy(isRefreshing = true, error = null) }

        orderRepository.getMyOrders(cursor = null, limit = 20)
            .onSuccess { result ->
                listGeneration.next()
                reduce {
                    state.copy(
                        isRefreshing = false,
                        isLoading = false,
                        orders = result.items,
                        nextCursor = result.nextCursor,
                        hasMore = result.nextCursor != null
                    )
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        isRefreshing = false,
                        snackbarState = SnackbarState(error.message ?: "새로고침에 실패했습니다", isSystem = true)
                    )
                }
            }
    }

    private fun toggleExpand(orderId: Int) = intent {
        val expanded = state.expandedOrderIds
        reduce {
            state.copy(
                expandedOrderIds = if (orderId in expanded) expanded - orderId else expanded + orderId
            )
        }
    }

    private fun writeReview(item: OrderItem, orderId: Int) = intent {
        postSideEffect(
            OrderListSideEffect.NavigateToCreateReview(
                productId = item.productId,
                orderId = orderId,
                productName = item.productName,
                productImageUrl = item.productImageUrl
            )
        )
    }

    private fun addToCart(item: OrderItem) = intent {
        addOrderItemToCartUseCase(item.productId)
            .onSuccess {
                reduce {
                    state.copy(
                        snackbarState = SnackbarState(
                            "장바구니에 담았습니다",
                            actionLabel = Constants.SnackbarAction.OPEN_CART
                        )
                    )
                }
            }
            .onFailure { error ->
                reduce { state.copy(snackbarState = SnackbarState(error.message ?: "장바구니 담기에 실패했습니다")) }
            }
    }

    private fun showShippingSheet(orderId: Int, creatorId: Int?) = intent {
        val generation = shippingGeneration.next()
        reduce {
            state.copy(
                shippingSheetOrderId = orderId,
                shippingSheetCreatorId = creatorId,
                shippingStatus = null,
                isShippingStatusLoading = true
            )
        }

        orderRepository.getShippingStatus(orderId, creatorId)
            .onSuccess { shipping ->
                if (shippingGeneration.current() != generation) return@intent
                reduce { state.copy(shippingStatus = shipping, isShippingStatusLoading = false) }
            }
            .onFailure {
                if (shippingGeneration.current() != generation) return@intent
                // 실패하면 주문에 있는 배송 정보만 표시
                reduce { state.copy(isShippingStatusLoading = false) }
            }
    }

    private fun dismissShippingSheet() = intent {
        shippingGeneration.next()
        reduce {
            state.copy(
                shippingSheetOrderId = null,
                shippingSheetCreatorId = null,
                shippingStatus = null,
                isShippingStatusLoading = false
            )
        }
    }

    private fun navigateBack() = intent {
        postSideEffect(OrderListSideEffect.NavigateBack)
    }

    private fun navigateToDetail(orderId: Int) = intent {
        postSideEffect(OrderListSideEffect.NavigateToDetail(orderId))
    }

    private fun dismissSnackbar() = intent {
        reduce { state.copy(snackbarState = null) }
    }
}
