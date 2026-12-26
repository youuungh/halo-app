package com.ninezero.halo.feature.store.presentation.cart

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.dialog.LoadingDialog
import com.ninezero.halo.core.ui.components.layout.OnReturnEffect
import com.ninezero.halo.core.ui.components.layout.rememberSaveableDp
import com.ninezero.halo.core.ui.components.list.HaloPullToRefreshBox
import com.ninezero.halo.core.ui.components.list.ListEmptyState
import com.ninezero.halo.core.ui.components.list.ListErrorState
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.cardBorder
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.section.HaloDivider
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.ui.components.toggle.HaloCheckbox
import com.ninezero.halo.core.ui.theme.MembershipColors
import com.ninezero.halo.feature.store.domain.model.CartItem
import com.ninezero.halo.feature.store.domain.model.calcStorePricing
import com.ninezero.halo.feature.store.domain.model.canBuy
import com.ninezero.halo.feature.store.domain.model.earnRatePercent
import com.ninezero.halo.feature.store.domain.model.toOrderLine
import com.ninezero.halo.feature.store.presentation.cart.components.CartBarSummary
import com.ninezero.halo.feature.store.presentation.cart.components.CartBottomBar
import com.ninezero.halo.feature.store.presentation.cart.components.CartItemRow
import com.ninezero.halo.feature.store.presentation.cart.components.CartSkeleton
import com.ninezero.halo.feature.store.presentation.cart.components.CreatorGroupHeader
import com.ninezero.halo.feature.store.presentation.cart.components.FreeShippingNotice
import com.ninezero.halo.feature.store.presentation.cart.components.GroupSummarySection
import com.ninezero.halo.feature.store.presentation.components.calcCreatorPriceLines
import com.ninezero.halo.feature.subscription.domain.model.UserTierInfo
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun CartScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCheckout: (List<Int>) -> Unit,
    onNavigateToProductDetail: (Int) -> Unit,
    onNavigateToUserProfile: (Int) -> Unit,
    viewModel: CartViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    OnReturnEffect { viewModel.onIntent(CartIntent.Refresh) }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is CartSideEffect.NavigateBack -> onNavigateBack()
            is CartSideEffect.NavigateToCheckout -> onNavigateToCheckout(sideEffect.selectedItemIds)
            is CartSideEffect.NavigateToProductDetail -> onNavigateToProductDetail(sideEffect.productId)
            is CartSideEffect.NavigateToUserProfile -> onNavigateToUserProfile(sideEffect.userId)
        }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(CartIntent.SnackbarDismissed) }
    )

    CartScreenContent(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState
    )
}

@Composable
internal fun CartScreenContent(
    state: CartState,
    onIntent: (CartIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val hazeState = remember { HazeState() }
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    var headerHeight by rememberSaveableDp()
    // 하단 바 높이
    var bottomBarHeight by rememberSaveableDp()
    // 하단 바 높이, 내비게이션 바 제외
    var barContentHeight by remember { mutableStateOf(0.dp) }
    // 스낵바 위치용, 펼쳐지는 중의 하단 바 높이
    var barVisibleHeight by remember { mutableStateOf(0.dp) }
    var isBarExpanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    DisposableEffect(Unit) {
        onDispose { focusManager.clearFocus(force = true) }
    }
    var isQuantityFocused by remember { mutableStateOf(false) }
    var pendingCheckout by remember { mutableStateOf(false) }

    // 수량 입력을 확정한 뒤 주문 진행
    LaunchedEffect(pendingCheckout, isQuantityFocused) {
        if (!pendingCheckout || isQuantityFocused) return@LaunchedEffect
        pendingCheckout = false
        onIntent(CartIntent.NavigateToCheckout)
    }
    val cart = state.cart
    val hasItems = cart != null && cart.items.isNotEmpty()
    val isInitialLoading = state.isLoading && cart == null
    val canBuy: (CartItem) -> Boolean = { item -> item.product.canBuy() }

    val creatorGroups = remember(cart) {
        cart?.items?.groupBy { it.product.creator.id }
            ?.map { [_, items] -> items.first().product.creator to items }
            ?: emptyList()
    }

    // 구매할 수 없는 상품 제외
    val selectedItems = remember(cart, state.selectedItemIds) {
        cart?.items?.filter { item ->
            item.id in state.selectedItemIds && canBuy(item)
        } ?: emptyList()
    }
    val barSummary = remember(selectedItems, state.creatorTierMap) {
        buildCartBarSummary(selectedItems, state.creatorTierMap)
    }
    val availableCount = remember(cart) { cart?.items?.count(canBuy) ?: 0 }
    val isAllSelected = availableCount > 0 && selectedItems.size == availableCount

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            // 빈 영역 탭 시 포커스 해제
            .pointerInput(Unit) {
                detectTapGestures { focusManager.clearFocus() }
            }
    ) {
        HaloPullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onIntent(CartIntent.Refresh) },
            snackbarHostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier
                .fillMaxSize()
                .onFocusChanged { isQuantityFocused = it.hasFocus },
            indicatorPadding = PaddingValues(top = headerHeight)
        ) {
            when {
                isInitialLoading -> {
                    CartSkeleton(
                        topPadding = headerHeight,
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState)
                    )
                }

                state.error != null && cart == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentAlignment = Alignment.Center
                    ) {
                        ListErrorState(
                            title = "장바구니를 불러오지 못했습니다",
                            reason = state.error,
                            onRetry = { onIntent(CartIntent.LoadCart) }
                        )
                    }
                }

                !state.isLoading && !hasItems -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentAlignment = Alignment.Center
                    ) {
                        ListEmptyState(
                            title = "장바구니가 비어있어요",
                            description = "마음에 드는 상품을 담아보세요"
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .hazeSource(hazeState),
                        contentPadding = PaddingValues(top = headerHeight, bottom = bottomBarHeight)
                    ) {
                        creatorGroups.forEachIndexed { groupIndex, [creator, items] ->
                            val availableCreatorItemIds = items.filter(canBuy).map { it.id }.toSet()
                            val isCreatorAllSelected = availableCreatorItemIds.isNotEmpty() &&
                                availableCreatorItemIds.all { it in state.selectedItemIds }

                            val isSubscribed = state.creatorTierMap.containsKey(creator.id)
                            // 구매할 수 없는 상품 제외
                            val groupSelectedItems = items.filter { item ->
                                item.id in state.selectedItemIds && canBuy(item)
                            }
                            val cardShape = RoundedCornerShape(20.dp)

                            item(key = "creator_group_${creator.id}") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = if (groupIndex == 0) 0.dp else 12.dp
                                        )
                                        .then(
                                            if (isSubscribed) {
                                                Modifier
                                                    .background(MembershipColors.groupCardBrush, cardShape)
                                                    .border(0.5.dp, MembershipColors.groupCardBorder, cardShape)
                                            } else {
                                                Modifier.cardBorder(cardShape)
                                            }
                                        )
                                        .clip(cardShape)
                                        .padding(top = 2.dp, bottom = 16.dp)
                                ) {
                                    CreatorGroupHeader(
                                        creator = creator,
                                        isAllSelected = isCreatorAllSelected,
                                        isSubscribed = isSubscribed,
                                        onToggleSelection = { onIntent(CartIntent.ToggleCreatorSelection(creator.id)) },
                                        onCreatorClick = { onIntent(CartIntent.NavigateToUserProfile(creator.id)) }
                                    )

                                    HaloDivider()

                                    // 멤버십은 항상 무료배송이라 안내 없음
                                    if (!isSubscribed && groupSelectedItems.isNotEmpty()) {
                                        FreeShippingNotice(
                                            subtotal = groupSelectedItems.sumOf { it.toOrderLine().subtotal }
                                        )
                                        HaloDivider()
                                    }

                                    items.forEachIndexed { itemIndex, cartItem ->
                                        CartItemRow(
                                            cartItem = cartItem,
                                            isSelected = cartItem.id in state.selectedItemIds,
                                            onClick = {
                                                if (cartItem.product.canAccess == false) {
                                                    onIntent(
                                                        CartIntent.ShowRestrictedContentSnackbar(
                                                            "${cartItem.product.requiredTier.label} 멤버십 전용 상품입니다"
                                                        )
                                                    )
                                                } else {
                                                    onIntent(CartIntent.NavigateToProductDetail(cartItem.product.id))
                                                }
                                            },
                                            onToggleSelection = { onIntent(CartIntent.ToggleItemSelection(cartItem.id)) },
                                            onUpdateQuantity = { quantity ->
                                                onIntent(CartIntent.UpdateQuantity(cartItem.id, quantity))
                                            },
                                            onQuantityLimit = { max ->
                                                pendingCheckout = false  // 수량이 줄었으면 확인 후 다시 누르게
                                                onIntent(CartIntent.ShowQuantityLimitSnackbar(max))
                                            },
                                            onRemove = { onIntent(CartIntent.RemoveItem(cartItem.id)) },
                                            isMembershipCard = isSubscribed,
                                            bottomReservedSpace = barContentHeight,
                                            modifier = Modifier.padding(top = if (itemIndex == 0) 14.dp else 20.dp)
                                        )
                                    }

                                    if (groupSelectedItems.isNotEmpty()) {
                                        HaloDivider(
                                            modifier = Modifier.padding(
                                                start = 16.dp,
                                                end = 16.dp,
                                                top = 16.dp,
                                                bottom = 12.dp
                                            )
                                        )
                                        GroupSummarySection(
                                            selectedItems = groupSelectedItems,
                                            earnRatePercent = earnRatePercent(state.creatorTierMap[creator.id]?.tier),
                                            isCreatorSubscribed = isSubscribed
                                        )
                                    }
                                }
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
            // 톱바
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                GlassIconButton(
                    onClick = { onIntent(CartIntent.NavigateBack) },
                    icon = R.drawable.ic_chevron_left,
                    contentDescription = "뒤로가기",
                    hazeState = hazeState,
                    modifier = Modifier.align(Alignment.CenterStart)
                )

                Text(
                    text = "장바구니",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // 전체 선택, 로딩 중에도 같은 높이 유지
            if (hasItems || isInitialLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .alignByBaseline()
                            .toggleable(
                                value = isAllSelected,
                                interactionSource = null,
                                indication = null,
                                role = Role.Checkbox,
                                onValueChange = { onIntent(CartIntent.ToggleSelectAll) }
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HaloCheckbox(
                            checked = isAllSelected,
                            modifier = Modifier.padding(start = 15.dp, top = 15.dp, end = 11.dp, bottom = 15.dp)
                        )
                        Text(
                            text = "전체선택",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (availableCount > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${selectedItems.size}/$availableCount",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (state.selectedItemIds.isNotEmpty()) {
                        Text(
                            text = "선택삭제",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onIntent(CartIntent.RemoveSelectedItems) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 가격 내역을 펼치면 시트처럼 뒤를 어둡게
        val showBreakdown = isBarExpanded && hasItems && barSummary.itemCount > 0
        LaunchedEffect(showBreakdown) {
            if (!showBreakdown) isBarExpanded = false
        }
        BackHandler(enabled = showBreakdown) { isBarExpanded = false }
        val expandProgress by animateFloatAsState(
            targetValue = if (showBreakdown) 1f else 0f,
            // 끝에서 높이가 튀지 않게 작은 값까지 계산
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 0.001f),
            label = "cart_bar_expand"
        )
        val isBarCollapsed by remember { derivedStateOf { expandProgress == 0f } }
        // 하단 바 뒤 흐림, 펼쳐도 높이는 그대로
        if (hasItems) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(bottomBarHeight)
                    .haloBlur(hazeState, HaloBlurs.fadeUp(backgroundColor))
            )
        }
        val scrimColor = BottomSheetDefaults.ScrimColor
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawRect(scrimColor, alpha = expandProgress) }
                .then(
                    if (showBreakdown) {
                        Modifier.clickable(
                            interactionSource = null,
                            indication = null,
                            onClickLabel = "가격 내역 접기"
                        ) { isBarExpanded = false }
                    } else Modifier
                )
        )

        // 하단 바
        if (hasItems) {
            CartBottomBar(
                summary = barSummary,
                hazeState = hazeState,
                backgroundColor = backgroundColor,
                isExpanded = showBreakdown,
                expandProgress = { expandProgress },
                onExpandedChange = { expanded ->
                    if (expanded) focusManager.clearFocus()
                    isBarExpanded = expanded
                },
                isCollapsed = isBarCollapsed,
                onCheckout = {
                    if (isQuantityFocused) {
                        pendingCheckout = true
                        focusManager.clearFocus()
                    } else {
                        onIntent(CartIntent.NavigateToCheckout)
                    }
                },
                onBottomBarHeightChanged = { bottomBarHeight = it },
                onVisibleHeightChanged = { barVisibleHeight = it },
                onContentHeightChanged = { barContentHeight = it },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        BottomBarSnackbarHost(
            hostState = snackbarHostState,
            hazeState = hazeState,
            bottomPadding = { if (hasItems) barVisibleHeight else 0.dp },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        if (state.isDeleting) {
            LoadingDialog()
        }
    }
}

private fun buildCartBarSummary(
    selectedItems: List<CartItem>,
    creatorTierMap: Map<Int, UserTierInfo>
): CartBarSummary {
    val orderLines = selectedItems.map { it.toOrderLine() }
    val pricing = calcStorePricing(items = orderLines, subscribedCreatorIds = creatorTierMap.keys)
    return CartBarSummary(
        itemCount = selectedItems.size,
        productAmount = pricing.subtotal + pricing.productDiscount,
        productDiscount = pricing.productDiscount,
        shippingFee = pricing.shipping.finalShippingFee,
        orderTotal = pricing.totalBeforePoints,
        creatorLines = calcCreatorPriceLines(
            items = orderLines,
            pricing = pricing,
            subscribedCreatorIds = creatorTierMap.keys,
            tierOf = { creatorTierMap[it]?.tier }
        )
    )
}

@Composable
private fun BottomBarSnackbarHost(
    hostState: SnackbarHostState,
    hazeState: HazeState,
    bottomPadding: () -> Dp,
    modifier: Modifier = Modifier
) {
    DefaultSnackbarHost(
        hostState = hostState,
        hazeState = hazeState,
        modifier = modifier.padding(bottom = bottomPadding())
    )
}
