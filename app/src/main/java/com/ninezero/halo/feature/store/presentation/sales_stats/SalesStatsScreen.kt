package com.ninezero.halo.feature.store.presentation.sales_stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.bottomsheet.MonthPickerBottomSheet
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.layout.rememberSaveableDp
import com.ninezero.halo.core.ui.components.list.HaloPullToRefreshBox
import com.ninezero.halo.core.ui.components.list.ListEmptyState
import com.ninezero.halo.core.ui.components.list.ListErrorState
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.buttonNavigationHeight
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.picker.MonthNavigationBar
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.ui.theme.Error
import com.ninezero.halo.core.util.toFormattedPrice
import com.ninezero.halo.feature.store.domain.model.CreatorMonthlySales
import com.ninezero.halo.feature.store.presentation.sales_stats.components.BestSellerRow
import com.ninezero.halo.feature.store.presentation.sales_stats.components.SalesDeltaPill
import com.ninezero.halo.feature.store.presentation.sales_stats.components.SalesInfoTooltip
import com.ninezero.halo.feature.store.presentation.sales_stats.components.SalesKpiData
import com.ninezero.halo.feature.store.presentation.sales_stats.components.SalesKpiList
import com.ninezero.halo.feature.store.presentation.sales_stats.components.SalesTrendBars
import com.ninezero.halo.feature.store.presentation.sales_stats.components.StatSection
import com.ninezero.halo.feature.store.presentation.sales_stats.components.salesStatsSkeleton
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun SalesStatsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToProductDetail: (productId: Int) -> Unit,
    viewModel: SalesStatsViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is SalesStatsSideEffect.NavigateBack -> onNavigateBack()
            is SalesStatsSideEffect.NavigateToProductDetail -> onNavigateToProductDetail(sideEffect.productId)
        }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(SalesStatsIntent.SnackbarDismissed) }
    )

    SalesStatsScreenContent(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState
    )
}

@Composable
internal fun SalesStatsScreenContent(
    state: SalesStatsState,
    onIntent: (SalesStatsIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val hazeState = remember { HazeState() }
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    var headerHeight by rememberSaveableDp()

    // 달이 바뀔 때만 맨 위로
    var scrolledMonth by rememberSaveable { mutableStateOf(state.selectedMonth) }
    LaunchedEffect(state.selectedMonth) {
        if (state.selectedMonth != scrolledMonth) {
            scrolledMonth = state.selectedMonth
            listState.scrollToItem(0)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        HaloPullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onIntent(SalesStatsIntent.RefreshData) },
            snackbarHostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier.fillMaxSize(),
            indicatorPadding = PaddingValues(top = headerHeight)
        ) {
            when {
                state.isLoading && state.monthly == null -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentPadding = PaddingValues(top = headerHeight, bottom = 32.dp + buttonNavigationHeight())
                    ) {
                        salesStatsSkeleton()
                    }
                }

                // 반드시 빈 상태보다 먼저 확인
                state.error != null && state.monthly == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentAlignment = Alignment.Center
                    ) {
                        ListErrorState(
                            title = "매출 통계를 불러오지 못했습니다",
                            reason = state.error,
                            onRetry = { onIntent(SalesStatsIntent.LoadData) }
                        )
                    }
                }

                state.monthly == null || state.monthly.grossRevenue == 0L -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentAlignment = Alignment.Center
                    ) {
                        ListEmptyState(
                            title = "이 달의 매출이 없어요",
                            description = "상품이 판매되면 통계가 표시돼요"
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
                        salesStatsContent(
                            monthly = state.monthly,
                            onBestSellerClick = { onIntent(SalesStatsIntent.NavigateToProductDetail(it)) }
                        )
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
                    onClick = { onIntent(SalesStatsIntent.NavigateBack) },
                    icon = R.drawable.ic_chevron_left,
                    contentDescription = "뒤로가기",
                    hazeState = hazeState,
                    modifier = Modifier.align(Alignment.CenterStart)
                )

                Text(
                    text = "매출 통계",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            MonthNavigationBar(
                monthDisplay = state.selectedMonthDisplay,
                dateRange = state.selectedMonthDateRange,
                canGoPrevious = state.canGoPreviousMonth,
                canGoNext = state.canGoNextMonth,
                onPreviousMonth = { onIntent(SalesStatsIntent.GoToPreviousMonth) },
                onNextMonth = { onIntent(SalesStatsIntent.GoToNextMonth) },
                onMonthClick = { onIntent(SalesStatsIntent.ShowMonthPicker) }
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        DefaultSnackbarHost(
            hostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (state.showMonthPicker) {
        MonthPickerBottomSheet(
            availableMonths = state.availableMonths,
            selectedMonth = state.selectedMonth,
            onMonthSelected = { onIntent(SalesStatsIntent.SelectMonth(it)) },
            onDismiss = { onIntent(SalesStatsIntent.HideMonthPicker) }
        )
    }
}

private fun LazyListScope.salesStatsContent(
    monthly: CreatorMonthlySales,
    onBestSellerClick: (productId: Int) -> Unit
) {
    item {
        val prevRevenue =
            monthly.monthlyTrend.getOrNull(monthly.monthlyTrend.size - 2)?.revenue ?: 0L
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "총 매출",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    SalesInfoTooltip(text = "결제 완료 기준이에요. 취소·환불 금액은 빠져 있어요.")
                }
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = monthly.grossRevenue.toFormattedPrice(),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                SalesDeltaPill(thisMonth = monthly.grossRevenue, lastMonth = prevRevenue)
            }

            Spacer(modifier = Modifier.height(20.dp))
            SalesTrendBars(
                trend = monthly.monthlyTrend,
                selectedMonth = monthly.month,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }

    // 핵심 지표
    item {
        StatSection(
            title = "핵심 지표",
            modifier = Modifier.padding(top = 28.dp)
        ) {
            SalesKpiList(items = buildKpiItems(monthly))
        }
    }

    // 베스트셀러
    if (monthly.bestSellers.isNotEmpty()) {
        item {
            StatSection(
                title = "베스트셀러",
                modifier = Modifier.padding(top = 28.dp)
            ) {
                monthly.bestSellers.forEachIndexed { index, item ->
                    BestSellerRow(
                        rank = index + 1,
                        item = item,
                        totalRevenue = monthly.grossRevenue,
                        onClick = { onBestSellerClick(item.productId) }
                    )
                }
            }
        }
    }
}

private fun buildKpiItems(monthly: CreatorMonthlySales): List<SalesKpiData> = listOf(
    SalesKpiData(label = "순매출", value = monthly.netRevenue.toFormattedPrice()),
    SalesKpiData(label = "주문 건수", value = "${monthly.orderCount}건"),
    SalesKpiData(label = "평균 주문가", value = monthly.avgOrderValue.toFormattedPrice()),
    SalesKpiData(
        label = "환불",
        value = monthly.refundAmount.toFormattedPrice(),
        tint = if (monthly.refundAmount > 0L) Error else null
    )
)
