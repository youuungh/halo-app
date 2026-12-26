package com.ninezero.halo.feature.store.presentation.review_list

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.core.ui.components.bottomsheet.EditDeleteOptionBottomSheet
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.dialog.ConfirmDialog
import com.ninezero.halo.core.ui.components.layout.HazeScreenHeader
import com.ninezero.halo.core.ui.components.layout.OnReturnEffect
import com.ninezero.halo.core.ui.components.layout.rememberSaveableDp
import com.ninezero.halo.core.ui.components.list.HaloPullToRefreshBox
import com.ninezero.halo.core.ui.components.list.InfiniteScrollTrigger
import com.ninezero.halo.core.ui.components.list.ListErrorState
import com.ninezero.halo.core.ui.components.modifiers.buttonNavigationHeight
import com.ninezero.halo.core.ui.components.popup.SortPopupMenu
import com.ninezero.halo.core.ui.components.section.HaloDivider
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.ui.components.viewer.ViewerOverlayHost
import com.ninezero.halo.core.ui.components.viewer.rememberViewerOverlayHostState
import com.ninezero.halo.feature.store.presentation.review_list.components.ReviewItem
import com.ninezero.halo.feature.store.presentation.review_list.components.ReviewItemSkeleton
import com.ninezero.halo.feature.store.presentation.review_list.components.ReviewSummaryCard
import com.ninezero.halo.feature.store.presentation.review_list.components.ReviewSummarySkeleton
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun ReviewListScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEditReview: (
        productId: Int, orderId: Int, productName: String, productImageUrl: String?,
        reviewId: Int, rating: Int, content: String
    ) -> Unit,
    viewModel: ReviewListViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    OnReturnEffect { viewModel.onIntent(ReviewListIntent.ScreenResumed) }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(ReviewListIntent.SnackbarDismissed) }
    )

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is ReviewListSideEffect.NavigateBack -> onNavigateBack()
            is ReviewListSideEffect.NavigateToEditReview -> onNavigateToEditReview(
                sideEffect.productId, sideEffect.orderId, sideEffect.productName,
                sideEffect.productImageUrl, sideEffect.reviewId, sideEffect.rating, sideEffect.content
            )
        }
    }

    ReviewListScreenContent(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState
    )
}

@Composable
internal fun ReviewListScreenContent(
    state: ReviewListState,
    onIntent: (ReviewListIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val hazeState = remember { HazeState() }
    val listState = rememberLazyListState()
    var headerHeight by rememberSaveableDp()
    val viewerHostState = rememberViewerOverlayHostState()

    InfiniteScrollTrigger(
        listState = listState,
        isLoading = state.isLoadingMore,
        hasMore = state.hasMore,
        onLoadMore = { onIntent(ReviewListIntent.LoadMore) }
    )

    var reviewHighlightPlayed by rememberSaveable { mutableStateOf(false) }
    val reviewHighlight = remember { Animatable(0f) }
    val highlightTargetId = state.highlightReviewId
    var reviewHighlightItemIndex by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.reviews, headerHeight) {
        if (highlightTargetId != null && !reviewHighlightPlayed && headerHeight > 0.dp) {
            val index = state.reviews.indexOfFirst { it.id == highlightTargetId }
            if (index >= 0) {
                reviewHighlightPlayed = true
                reviewHighlightItemIndex = 4 + index  // 리뷰 앞에 있는 아이템 4개
            }
        }
    }
    LaunchedEffect(reviewHighlightItemIndex) {
        val itemIndex = reviewHighlightItemIndex ?: return@LaunchedEffect
        listState.scrollToItem(itemIndex)
        reviewHighlight.snapTo(1f)
        delay(400)
        reviewHighlight.animateTo(0f, animationSpec = tween(durationMillis = 1200))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        val isInitialLoading = state.isLoading && state.reviews.isEmpty()

        HaloPullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onIntent(ReviewListIntent.Refresh) },
            snackbarHostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier.fillMaxSize(),
            indicatorPadding = PaddingValues(top = headerHeight)
        ) {
            when {
                // 초기 로딩 스켈레톤
                isInitialLoading -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentPadding = PaddingValues(top = headerHeight, bottom = 32.dp + buttonNavigationHeight())
                    ) {
                        item { ReviewSummarySkeleton() }
                        items(5) { ReviewItemSkeleton() }
                    }
                }

                // 오류 상태
                state.error != null && state.reviews.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState)
                            .padding(top = headerHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        ListErrorState(
                            title = "리뷰를 불러오지 못했습니다",
                            reason = state.error,
                            onRetry = { onIntent(ReviewListIntent.LoadReviews) }
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentPadding = PaddingValues(top = headerHeight, bottom = 32.dp + buttonNavigationHeight())
                    ) {
                        if (state.reviewSummary != null) {
                            item(key = "summary") {
                                ReviewSummaryCard(summary = state.reviewSummary)
                            }
                        }

                        item(key = "sort_divider_top") {
                            HaloDivider()
                        }

                        // 리뷰가 있을 때만 정렬 표시
                        if (state.reviews.isNotEmpty()) {
                            item(key = "sort") {
                                SortPopupMenu(
                                    hazeState = hazeState,
                                    options = ReviewSortType.entries,
                                    currentSort = state.sortBy,
                                    label = { it.displayName },
                                    onSortChange = { onIntent(ReviewListIntent.ChangeSortBy(it)) }
                                )
                            }

                            item(key = "sort_divider_bottom") {
                                HaloDivider()
                            }
                        }

                        items(
                            items = state.reviews,
                            key = { "review_${it.id}" }
                        ) { review ->
                            // 알림으로 들어온 리뷰 강조
                            val highlightColor = MaterialTheme.colorScheme.primary
                            Column(
                                modifier = if (review.id == highlightTargetId) {
                                    Modifier.drawBehind {
                                        val alpha = reviewHighlight.value * 0.08f
                                        if (alpha > 0f) drawRect(highlightColor.copy(alpha = alpha))
                                    }
                                } else {
                                    Modifier
                                }
                            ) {
                                ReviewItem(
                                    review = review,
                                    isMyReview = state.currentUserId != null && review.user.id == state.currentUserId,
                                    onMoreClick = { onIntent(ReviewListIntent.ShowOptions(review)) },
                                    onImageClick = { images, index ->
                                        viewerHostState.showReviewImages(images, index)
                                    }
                                )
                                HaloDivider()
                            }
                        }

                        // 추가 로딩 스켈레톤
                        if (state.isLoadingMore) {
                            items(2, key = { "loading_more_$it" }) {
                                ReviewItemSkeleton()
                            }
                        }

                        // 빈 상태
                        if (state.reviews.isEmpty() && !state.isLoading) {
                            item(key = "empty") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "아직 리뷰가 없어요",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HazeScreenHeader(
            title = "리뷰",
            hazeState = hazeState,
            backgroundColor = backgroundColor,
            onNavigateBack = { onIntent(ReviewListIntent.NavigateBack) },
            onHeightMeasured = { headerHeight = it }
        )

        DefaultSnackbarHost(
            hostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (state.showOptionSheet) {
        EditDeleteOptionBottomSheet(
            onDismiss = { onIntent(ReviewListIntent.DismissOptions) },
            onEdit = { state.selectedReview?.let { onIntent(ReviewListIntent.EditReview(it)) } },
            onDelete = { onIntent(ReviewListIntent.ShowDeleteConfirm) }
        )
    }

    if (state.showDeleteConfirm) {
        ConfirmDialog(
            title = "리뷰를 삭제하시겠어요?",
            confirmText = "삭제",
            dismissText = "취소",
            confirmTone = PillButtonTone.Destructive,
            onConfirm = { onIntent(ReviewListIntent.ConfirmDelete) },
            onDismiss = { onIntent(ReviewListIntent.DismissDeleteConfirm) }
        )
    }

    ViewerOverlayHost(state = viewerHostState)
}
