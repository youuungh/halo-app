package com.ninezero.halo.feature.subscription.presentation.my_subscriptions

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.chip.HaloFilterChip
import com.ninezero.halo.core.ui.components.dialog.ConfirmDialog
import com.ninezero.halo.core.ui.components.layout.rememberSaveableDp
import com.ninezero.halo.core.ui.components.list.HaloPullToRefreshBox
import com.ninezero.halo.core.ui.components.list.InfiniteScrollTrigger
import com.ninezero.halo.core.ui.components.list.ListErrorState
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.buttonNavigationHeight
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.section.HaloDivider
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionStatus
import com.ninezero.halo.feature.subscription.presentation.my_subscriptions.components.SubscriptionCard
import com.ninezero.halo.feature.subscription.presentation.my_subscriptions.components.SubscriptionCardSkeleton
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun MySubscriptionsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCreatorProfile: (Int) -> Unit,
    viewModel: MySubscriptionsViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is MySubscriptionsSideEffect.NavigateBack -> onNavigateBack()
            is MySubscriptionsSideEffect.NavigateToCreatorProfile -> onNavigateToCreatorProfile(
                sideEffect.creatorId
            )
        }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(MySubscriptionsIntent.SnackbarDismissed) }
    )

    MySubscriptionsScreenContent(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState
    )
}

@Composable
internal fun MySubscriptionsScreenContent(
    state: MySubscriptionsState,
    onIntent: (MySubscriptionsIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val hazeState = remember { HazeState() }
    val density = LocalDensity.current
    val listState = rememberLazyListState()

    var headerHeight by rememberSaveableDp()

    InfiniteScrollTrigger(
        listState = listState,
        isLoading = state.isLoading,
        hasMore = state.hasMore,
        onLoadMore = { onIntent(MySubscriptionsIntent.LoadMoreSubscriptions) }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        HaloPullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onIntent(MySubscriptionsIntent.RefreshSubscriptions) },
            snackbarHostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier.fillMaxSize(),
            indicatorPadding = PaddingValues(top = headerHeight)
        ) {
            // 본문
            when {
                state.isLoading && state.subscriptions.isEmpty() -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentPadding = PaddingValues(top = headerHeight, bottom = 32.dp + buttonNavigationHeight())
                    ) {
                        items(5) {
                            SubscriptionCardSkeleton()
                        }
                    }
                }

                // 오류 상태
                !state.isLoading && state.error != null && state.subscriptions.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentAlignment = Alignment.Center
                    ) {
                        ListErrorState(
                            title = "구독 목록을 불러오지 못했습니다",
                            reason = state.error,
                            onRetry = { onIntent(MySubscriptionsIntent.RefreshSubscriptions) }
                        )
                    }
                }

                !state.isLoading && state.subscriptions.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "구독 중인 크리에이터가 없어요",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentPadding = PaddingValues(
                            top = headerHeight,
                            bottom = 32.dp + buttonNavigationHeight()
                        )
                    ) {
                        items(
                            items = state.subscriptions,
                            key = { it.id }
                        ) { subscription ->
                            Column(modifier = Modifier.animateItem()) {
                                SubscriptionCard(
                                    subscription = subscription,
                                    onAutoRenewChange = { autoRenew ->
                                        if (autoRenew) {
                                            onIntent(MySubscriptionsIntent.EnableAutoRenew(subscription.id))
                                        } else {
                                            onIntent(
                                                MySubscriptionsIntent.RequestAutoRenewOff(
                                                    subscription
                                                )
                                            )
                                        }
                                    },
                                    onClick = {
                                        onIntent(
                                            MySubscriptionsIntent.NavigateToCreatorProfile(
                                                subscription.creatorId
                                            )
                                        )
                                    },
                                    isUpdatingAutoRenew = state.isUpdatingAutoRenew
                                )
                                HaloDivider()
                            }
                        }

                        // 추가 로딩 스켈레톤
                        if (state.isLoading) {
                            items(3) {
                                HaloDivider()
                                SubscriptionCardSkeleton()
                            }
                        }
                    }
                }
            }
        }

        // 헤더
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .haloBlur(hazeState, HaloBlurs.fadeDown(backgroundColor))
                .blockTouches()
                .onGloballyPositioned { coordinates ->
                    headerHeight = with(density) { coordinates.size.height.toDp() }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                GlassIconButton(
                    onClick = { onIntent(MySubscriptionsIntent.NavigateBack) },
                    icon = R.drawable.ic_chevron_left,
                    contentDescription = "뒤로가기",
                    hazeState = hazeState,
                    modifier = Modifier.align(Alignment.CenterStart)
                )

                Text(
                    text = "내 멤버십",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // 필터 칩
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 1.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HaloFilterChip(
                    selected = state.selectedStatus == null,
                    label = "전체",
                    onClick = { onIntent(MySubscriptionsIntent.FilterByStatus(null)) },
                    hazeState = hazeState
                )

                HaloFilterChip(
                    selected = state.selectedStatus == SubscriptionStatus.ACTIVE,
                    label = "활성",
                    onClick = { onIntent(MySubscriptionsIntent.FilterByStatus(SubscriptionStatus.ACTIVE)) },
                    hazeState = hazeState
                )

                HaloFilterChip(
                    selected = state.selectedStatus == SubscriptionStatus.EXPIRED,
                    label = "만료됨",
                    onClick = { onIntent(MySubscriptionsIntent.FilterByStatus(SubscriptionStatus.EXPIRED)) },
                    hazeState = hazeState
                )
            }
        }

        DefaultSnackbarHost(
            hostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    // 자동 갱신 해제 확인 다이얼로그
    state.autoRenewOffTarget?.let { target ->
        ConfirmDialog(
            profileImageUrl = target.creatorAvatarUrl,
            title = "${target.creatorUsername}님 멤버십 자동 갱신을 해제할까요?",
            message = "만료일까지 혜택은 그대로 유지됩니다.",
            confirmText = "해제",
            dismissText = "취소",
            confirmTone = PillButtonTone.Destructive,
            onConfirm = { onIntent(MySubscriptionsIntent.ConfirmAutoRenewOff) },
            onDismiss = { onIntent(MySubscriptionsIntent.DismissAutoRenewOffDialog) }
        )
    }
}
