package com.ninezero.halo.feature.store.presentation.product_detail

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.R
import com.ninezero.halo.core.deeplink.DeepLinks
import com.ninezero.halo.core.ui.components.button.GlassActionButton
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.meltInGlow
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.components.layout.OnReturnEffect
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.floatAboveNavigationBar
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.modifiers.navigationBarsPaddingIgnoringVisibility
import com.ninezero.halo.core.ui.components.modifiers.statusBarsPaddingIgnoringVisibility
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.ui.components.text.AnimatedCounter
import com.ninezero.halo.core.ui.components.viewer.MediaViewerOverlay
import com.ninezero.halo.core.ui.components.viewer.MediaViewerState
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.ui.theme.Like
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import com.ninezero.halo.core.util.Constants
import com.ninezero.halo.feature.share.presentation.ShareIntent
import com.ninezero.halo.feature.share.presentation.ShareSheetHost
import com.ninezero.halo.feature.store.domain.model.Product
import com.ninezero.halo.feature.store.domain.model.calcSingleCouponDiscount
import com.ninezero.halo.feature.store.domain.model.canBuy
import com.ninezero.halo.feature.store.domain.model.purchaseBlockedLabel
import com.ninezero.halo.feature.store.presentation.product_detail.components.DetailContentSection
import com.ninezero.halo.feature.store.presentation.product_detail.components.GlassPillActionButtons
import com.ninezero.halo.feature.store.presentation.product_detail.components.ProductDescriptionSection
import com.ninezero.halo.feature.store.presentation.product_detail.components.ProductDetailSkeleton
import com.ninezero.halo.feature.store.presentation.product_detail.components.ProductHeroHeight
import com.ninezero.halo.feature.store.presentation.product_detail.components.ProductHeroOverlap
import com.ninezero.halo.feature.store.presentation.product_detail.components.ProductImagePager
import com.ninezero.halo.feature.store.presentation.product_detail.components.ProductInfoSection
import com.ninezero.halo.feature.store.presentation.product_detail.components.PurchaseBottomSheet
import com.ninezero.halo.feature.store.presentation.product_detail.components.RelatedProductsSection
import com.ninezero.halo.feature.store.presentation.product_detail.components.ReviewEmptySection
import com.ninezero.halo.feature.store.presentation.product_detail.components.ReviewPreviewSection
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun ProductDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDirectCheckout: (productId: Int, quantity: Int) -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToReviewList: (Int) -> Unit,
    onNavigateToProductDetail: (Int) -> Unit,
    onNavigateToUserProfile: (Int) -> Unit,
    onNavigateToChatRoom: (Int) -> Unit,
    viewModel: ProductDetailViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    OnReturnEffect {
        viewModel.onIntent(ProductDetailIntent.RefreshCartCount)
        viewModel.onIntent(ProductDetailIntent.RefreshReviewPreview)
        viewModel.onIntent(ProductDetailIntent.RefreshProduct)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onAction = {
            when (state.snackbarState?.actionLabel) {
                Constants.SnackbarAction.OPEN_CART -> viewModel.onIntent(ProductDetailIntent.NavigateToCart)
                Constants.SnackbarAction.RETRY -> viewModel.onIntent(ProductDetailIntent.LoadProduct)
                Constants.SnackbarAction.OPEN_CHAT -> {
                    val roomId = state.navigateRoomId
                    if (roomId != null) {
                        viewModel.onIntent(ProductDetailIntent.NavigateToChatRoom(roomId))
                    }
                }
            }
        },
        onDismiss = { viewModel.onIntent(ProductDetailIntent.SnackbarDismissed) }
    )

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is ProductDetailSideEffect.NavigateBack -> onNavigateBack()
            is ProductDetailSideEffect.NavigateToCart -> onNavigateToCart()
            is ProductDetailSideEffect.NavigateToChatRoom -> onNavigateToChatRoom(sideEffect.roomId)
            is ProductDetailSideEffect.NavigateToDirectCheckout -> onNavigateToDirectCheckout(sideEffect.productId, sideEffect.quantity)
            is ProductDetailSideEffect.NavigateToReviewList -> onNavigateToReviewList(sideEffect.productId)
            is ProductDetailSideEffect.NavigateToProductDetail -> onNavigateToProductDetail(
                sideEffect.productId
            )
        }
    }

    val hazeState = remember { HazeState() }
    Box(modifier = Modifier.fillMaxSize()) {
        ProductDetailScreenContent(
            state = state,
            onIntent = viewModel::onIntent,
            onNavigateToUserProfile = onNavigateToUserProfile,
            hazeState = hazeState
        )

        DefaultSnackbarHost(
            hostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.BottomCenter),
            bottomBarPadding = if (state.product == null) 0.dp else 48.dp  // 버튼 높이
        )

        MediaViewerOverlay(
            state = MediaViewerState(
                isVisible = state.isImageViewerVisible,
                items = state.imageViewerUrls.map { ViewerMediaItem(url = it, canSave = false) },
                initialIndex = state.imageViewerInitialIndex
            ),
            onDismiss = { viewModel.onIntent(ProductDetailIntent.DismissImageViewer) }
        )
    }

    ShareSheetHost(
        visible = state.showShareSheet && state.product != null,
        shareAction = { shareViewModel -> state.product?.let { shareViewModel.onIntent(ShareIntent.ShareProduct(it.id)) } },
        onDismiss = { viewModel.onIntent(ProductDetailIntent.DismissShareSheet) },
        onShareSuccess = { roomIds, count ->
            viewModel.onIntent(
                ProductDetailIntent.ShareCompleted(
                    roomIds,
                    count
                )
            )
        },
        externalLink = state.product?.let { DeepLinks.productLink(it.id) }
    )
}

/** 스크롤에 따라 바뀌는 톱바 */
@Composable
private fun BoxScope.ProductDetailTopOverlay(  // 스크롤할 때 본문이 다시 그려지지 않게 분리
    scrollState: ScrollState,
    collapseThresholdPx: Float,
    backgroundColor: Color,
    hazeState: HazeState,
    statusBarHeight: Dp,
    isOverDarkPhoto: Boolean,
    cartItemCount: Int,
    onNavigateBack: () -> Unit,
    onNavigateToCart: () -> Unit,
    onShare: () -> Unit
) {
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(statusBarHeight + 56.dp)
            .graphicsLayer {
                val progress = if (collapseThresholdPx > 0f) {
                    1f - (scrollState.value.toFloat() / collapseThresholdPx).coerceIn(0f, 1f)
                } else 0f
                alpha = ((0.7f - progress) / 0.7f).coerceIn(0f, 1f)
            }
            .haloBlur(hazeState, HaloBlurs.fadeDown(backgroundColor))
    )

    val buttonIconTint = MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .statusBarsPaddingIgnoringVisibility()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        GlassIconButton(
            onClick = onNavigateBack,
            icon = R.drawable.ic_chevron_left,
            contentDescription = "뒤로가기",
            hazeState = hazeState,
            iconTint = buttonIconTint,
            isOverDarkPhoto = isOverDarkPhoto
        )

        GlassPillActionButtons(
            hazeState = hazeState,
            iconTint = buttonIconTint,
            isOverDarkPhoto = isOverDarkPhoto,
            cartItemCount = cartItemCount,
            onCartClick = onNavigateToCart,
            onShareClick = onShare
        )
    }
}

@Composable
internal fun ProductDetailScreenContent(
    state: ProductDetailState,
    onIntent: (ProductDetailIntent) -> Unit,
    onNavigateToUserProfile: (Int) -> Unit,
    hazeState: HazeState = remember { HazeState() }
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val density = LocalDensity.current
    val scrollState = rememberScrollState()

    val statusBarHeight = with(density) {
        // 뷰어가 바를 숨겨도 높이 유지
        WindowInsets.statusBarsIgnoringVisibility.getTop(this).toDp()
    }

    val imageHeightPx = with(density) { ProductHeroHeight.toPx() }
    val topBarHeightPx = with(density) { (statusBarHeight + 56.dp).toPx() }
    val collapseThresholdPx = imageHeightPx - topBarHeightPx

    // 톱바가 반 이상 나타나면 상태바 글자를 테마 색으로 변경
    val isPhotoBehindStatusBar by remember(scrollState, collapseThresholdPx) {
        derivedStateOf { scrollState.value < collapseThresholdPx * 0.65f }
    }
    var isPhotoTopDark by remember { mutableStateOf(false) }

    // 배경은 블러 소스 밖에 칠해야 유리가 진하게 보임
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        val product = state.product
        if (product == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
            ) {
                ProductDetailSkeleton()
            }
        } else {
            ProductDetailBody(
                product = product,
                state = state,
                hazeState = hazeState,
                scrollState = scrollState,
                isPhotoBehindStatusBar = isPhotoBehindStatusBar,
                backgroundColor = backgroundColor,
                onIsPhotoTopDarkChange = { isPhotoTopDark = it },
                onIntent = onIntent,
                onNavigateToUserProfile = onNavigateToUserProfile
            )
        }

        ProductDetailTopOverlay(
            scrollState = scrollState,
            collapseThresholdPx = collapseThresholdPx,
            backgroundColor = backgroundColor,
            hazeState = hazeState,
            statusBarHeight = statusBarHeight,
            isOverDarkPhoto = isPhotoBehindStatusBar && isPhotoTopDark,
            cartItemCount = state.cartItemCount,
            onNavigateBack = { onIntent(ProductDetailIntent.NavigateBack) },
            onNavigateToCart = { onIntent(ProductDetailIntent.NavigateToCart) },
            onShare = { if (product != null) onIntent(ProductDetailIntent.ShareProduct) }
        )
    }
}

/** 찜 버튼과 전체 찜 수 */
@Composable
private fun WishlistButton(
    isWishlisted: Boolean,
    count: Int,
    hazeState: HazeState,
    backgroundColor: Color,
    onClick: () -> Unit
) {
    val contentColor by animateColorAsState(
        targetValue = if (isWishlisted) Like else MaterialTheme.colorScheme.onSurface,
        label = "wishlistColor"
    )
    val source = remember { MutableInteractionSource() }
    val press = remember { GlassPress() }
    press.Follow(source)
    Row(
        modifier = Modifier
            .height(48.dp)
            .pressGlass(hazeState, press, backgroundColor)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(start = 10.dp, end = 14.dp)
            .meltInGlow(press, LocalIsDarkTheme.current),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            painter = painterResource(if (isWishlisted) R.drawable.ic_heart_filled else R.drawable.ic_heart),
            contentDescription = if (isWishlisted) "위시리스트에서 제거" else "위시리스트에 추가",
            modifier = Modifier.size(22.dp),
            tint = contentColor
        )
        AnimatedCounter(
            count = count,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor
        )
    }
}

/** 영역 사이의 굵은 구분선 */
@Composable
private fun DetailSectionBand() {
    Spacer(modifier = Modifier.height(28.dp))
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
    Spacer(modifier = Modifier.height(24.dp))
}

@Composable
private fun ProductDetailBody(
    product: Product,
    state: ProductDetailState,
    hazeState: HazeState,
    scrollState: ScrollState,
    isPhotoBehindStatusBar: Boolean,
    backgroundColor: Color,
    onIsPhotoTopDarkChange: (Boolean) -> Unit,
    onIntent: (ProductDetailIntent) -> Unit,
    onNavigateToUserProfile: (Int) -> Unit
) {
    val couponAppliedPrice = remember(state.bestCoupon, product.price) {
        val bestCoupon = state.bestCoupon ?: return@remember null
        val productPrice = product.price.toInt()
        val discount = calcSingleCouponDiscount(bestCoupon, productPrice.toLong()).toInt()
        if (discount > 0) productPrice - discount else null
    }

    val onRelatedProductClick: (Product) -> Unit = { related ->
        if (related.canAccess == false) {
            onIntent(
                ProductDetailIntent.ShowRestrictedContentSnackbar(
                    "${related.requiredTier.label} 멤버십 전용 상품입니다"
                )
            )
        } else {
            onIntent(ProductDetailIntent.NavigateToProductDetail(related.id))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .verticalScroll(scrollState)
        ) {
            // 본문이 사진 아래쪽을 덮도록 높이를 줄임
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ProductHeroHeight - ProductHeroOverlap)
                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
            ) {
                ProductImagePager(
                    imageUrls = product.imageUrls,
                    onImageClick = { index ->
                        onIntent(ProductDetailIntent.ShowImageViewer(product.imageUrls, index))
                    },
                    parallaxOffset = { scrollState.value * 0.5f },
                    isBehindStatusBar = isPhotoBehindStatusBar,
                    onIsTopDarkChange = onIsPhotoTopDarkChange
                )
            }

            // 본문
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                ProductInfoSection(
                    product = product,
                    reviewSummary = state.reviewSummary,
                    bestCoupon = state.bestCoupon,
                    couponAppliedPrice = couponAppliedPrice,
                    isCouponDetailExpanded = state.isCouponDetailExpanded,
                    userTierInfo = state.userTierInfo,
                    onCreatorClick = { onNavigateToUserProfile(product.creator.id) },
                    onReviewClick = {
                        onIntent(ProductDetailIntent.NavigateToReviewList(product.id))
                    },
                    onCouponDetailToggle = {
                        onIntent(ProductDetailIntent.ToggleCouponDetail)
                    }
                )

                DetailSectionBand()

                // 리뷰 미리보기
                if (state.recentReviews.isNotEmpty()) {
                    ReviewPreviewSection(
                        recentReviews = state.recentReviews,
                        totalReviews = state.reviewSummary?.totalReviews ?: state.recentReviews.size,
                        onViewAllClick = {
                            onIntent(ProductDetailIntent.NavigateToReviewList(product.id))
                        }
                    )
                } else if (!state.isLoading) {
                    ReviewEmptySection()
                }

                if (product.description.isNotBlank() || product.detailContent.isNotEmpty()) {
                    DetailSectionBand()
                }

                // 상품 설명
                if (product.description.isNotBlank()) {
                    ProductDescriptionSection(
                        description = product.description,
                        isExpanded = state.isInfoExpanded,
                        onToggleExpanded = { onIntent(ProductDetailIntent.ToggleInfoExpanded) }
                    )
                }

                // 상세 콘텐츠 블록
                if (product.detailContent.isNotEmpty()) {
                    DetailContentSection(
                        detailContent = product.detailContent,
                        isExpanded = state.isDetailExpanded,
                        onToggleExpanded = { onIntent(ProductDetailIntent.ToggleDetailExpanded) }
                    )
                }

                // 크리에이터의 다른 상품
                if (state.creatorProducts.isNotEmpty()) {
                    DetailSectionBand()
                    RelatedProductsSection(
                        title = "판매자의 다른 상품",
                        products = state.creatorProducts,
                        onProductClick = onRelatedProductClick
                    )
                }

                // 연관 상품
                if (state.relatedProducts.isNotEmpty()) {
                    DetailSectionBand()
                    RelatedProductsSection(
                        title = "연관 상품",
                        products = state.relatedProducts,
                        onProductClick = onRelatedProductClick
                    )
                }

                // 하단 바 여백
                Spacer(
                    modifier = Modifier
                        .navigationBarsPaddingIgnoringVisibility()
                        .height(60.dp)
                )
            }
        }

        // 하단 바
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .haloBlur(hazeState, HaloBlurs.fadeUp(backgroundColor))
                .blockTouches()
                .floatAboveNavigationBar(WindowInsets.navigationBarsIgnoringVisibility)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
        ) {
            val isAvailable = product.canBuy()
            val disabledText = product.purchaseBlockedLabel()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WishlistButton(
                    isWishlisted = state.isWishlisted,
                    count = product.likeCount,
                    hazeState = hazeState,
                    backgroundColor = backgroundColor,
                    onClick = { onIntent(ProductDetailIntent.ToggleWishlist) }
                )

                Spacer(modifier = Modifier.width(12.dp))

                GlassActionButton(
                    onClick = { onIntent(ProductDetailIntent.ShowPurchaseSheet) },
                    hazeState = hazeState,
                    height = 48.dp,
                    enabled = isAvailable,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = disabledText ?: "구매하기",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (state.showPurchaseSheet) {
            PurchaseBottomSheet(
                product = product,
                quantity = state.purchaseQuantity,
                isAddingToCart = state.isAddingToCart,
                userTierInfo = state.userTierInfo,
                onDismiss = { onIntent(ProductDetailIntent.DismissPurchaseSheet) },
                onQuantityChange = { onIntent(ProductDetailIntent.UpdateQuantity(it)) },
                onAddToCart = { onIntent(ProductDetailIntent.AddToCart) },
                onBuyNow = { onIntent(ProductDetailIntent.BuyNow) }
            )
        }
    }
}
