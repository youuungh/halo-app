package com.ninezero.halo.feature.profile.presentation.my_profile.components

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.layout.CollapsibleHeaderState
import com.ninezero.halo.core.ui.components.layout.ResetListsWhenHeaderShows
import com.ninezero.halo.core.ui.components.layout.clipAboveCollapsingTab
import com.ninezero.halo.core.ui.components.layout.collapsingTabDrag
import com.ninezero.halo.core.ui.components.layout.rememberCollapsibleHeaderScroll
import com.ninezero.halo.core.ui.components.layout.rememberCollapsibleHeaderState
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.feature.profile.domain.model.SectionType
import com.ninezero.halo.feature.profile.presentation.components.ProfileTab
import com.ninezero.halo.feature.profile.presentation.components.ProfileTabRow
import com.ninezero.halo.feature.profile.presentation.components.ProfileTabRowHeight
import com.ninezero.halo.feature.profile.presentation.my_profile.MyProfileIntent
import com.ninezero.halo.feature.profile.presentation.my_profile.MyProfileState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val GlowHeight = 280.dp
private val HeaderFadeDistance = 96.dp
private val TopBarRevealDistance = 56.dp
private val TopBarBlurInDistance = 24.dp

@Composable
fun MyProfileHeaderLayout(
    state: MyProfileState,
    pagerState: PagerState,
    homeListState: LazyListState,
    postsListState: LazyListState,
    repliesListState: LazyListState,
    communityListState: LazyListState,
    storeListState: LazyListState,
    tabs: List<ProfileTab>,
    hazeState: HazeState,
    topBarHeight: Dp,
    topBar: @Composable (collapseReveal: () -> Float, blurAlpha: () -> Float) -> Unit,
    onShowMediaViewer: (List<ViewerMediaItem>, Int, String?) -> Unit,
    onShowProfileImageViewer: (String?) -> Unit,
    onProfileClick: (Int, IntRect) -> Unit,
    onFollowerClick: () -> Unit,
    onFollowingClick: () -> Unit,
    onSubscriberClick: () -> Unit,
    onMembershipClick: () -> Unit,
    onAddressClick: () -> Unit,
    onMembershipManageClick: () -> Unit,
    onReviewClick: () -> Unit,
    onPointClick: () -> Unit,
    onCouponClick: () -> Unit,
    onCouponManageClick: () -> Unit,
    onStoreClick: () -> Unit,
    onSalesClick: () -> Unit,
    onOrderClick: () -> Unit,
    onCartClick: () -> Unit,
    onWishlistClick: () -> Unit,
    headerState: CollapsibleHeaderState = rememberCollapsibleHeaderState(),
    onIntent: (MyProfileIntent) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    val isCollapsed by remember(headerState) {
        derivedStateOf { headerState.headerHeight > 0f && headerState.scrollOffset <= -headerState.headerHeight }
    }

    fun currentListState(): LazyListState = when (tabs.getOrNull(pagerState.currentPage)) {
        ProfileTab.HOME -> homeListState
        ProfileTab.REPLIES -> repliesListState
        ProfileTab.COMMUNITY -> communityListState
        ProfileTab.STORE -> storeListState
        ProfileTab.POSTS, null -> postsListState
    }

    // 헤더가 톱바 뒤로 비치지 않게 미리 흐려짐
    val headerFadePx = with(LocalDensity.current) { HeaderFadeDistance.toPx() }
    val headerAlpha = remember(headerState, headerFadePx) {
        { ((headerState.headerHeight + headerState.scrollOffset) / headerFadePx).coerceIn(0f, 1f) }
    }

    // 다 접히기 전에 톱바 블러를 탭 뒤까지 늘림
    val topBarRevealPx = with(LocalDensity.current) { TopBarRevealDistance.toPx() }
    val topBarReveal = remember(headerState, topBarRevealPx) {
        {
            val height = headerState.headerHeight
            if (height > 0f) (1f - (height + headerState.scrollOffset) / topBarRevealPx).coerceIn(0f, 1f) else 0f
        }
    }

    // 맨 위에서는 톱바 블러 없음
    val topBarBlurInPx = with(LocalDensity.current) { TopBarBlurInDistance.toPx() }
    val topBarBlurAlpha = remember(headerState, topBarBlurInPx) {
        { (-headerState.scrollOffset / topBarBlurInPx).coerceIn(0f, 1f) }
    }

    ResetListsWhenHeaderShows(
        lists = listOf(homeListState, postsListState, repliesListState, communityListState, storeListState),
        activeList = { currentListState() },
        isHeaderVisible = { headerState.headerHeight > 0f && !isCollapsed }
    )

    val headerScroll = rememberCollapsibleHeaderScroll(headerState, maxCollapse = { headerState.headerHeight })

    Box(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(headerScroll)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        if (headerState.headerHeight > 0f) {
                            placeable.place(0, (headerState.headerHeight + headerState.scrollOffset).roundToInt())
                        }
                    }
                }.clipAboveCollapsingTab(topBarHeight + ProfileTabRowHeight) { isCollapsed }
            ) { page ->
                when (tabs.getOrNull(page)) {
                    ProfileTab.HOME -> MyHomeTabContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = homeListState,
                        onPostClick = { post -> onIntent(MyProfileIntent.NavigateToPostDetail(post.id)) },
                        onProductClick = { product ->
                            onIntent(MyProfileIntent.NavigateToProductDetail(product.id))
                        },
                        onViewAllPostSectionClick = { section ->
                            onIntent(
                                MyProfileIntent.NavigateToSectionDetail(SectionType.POST_TAG, section.tag.id, section.tag.name)
                            )
                        },
                        onViewAllProductSectionClick = { section ->
                            onIntent(
                                MyProfileIntent.NavigateToSectionDetail(SectionType.PRODUCT_TAG, section.tag.id, section.tag.name)
                            )
                        }
                    )

                    ProfileTab.POSTS -> MyPostsTabContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = postsListState,
                        onShowMediaViewer = { items, mediaIndex -> onShowMediaViewer(items, mediaIndex, null) },
                        onIntent = onIntent
                    )

                    ProfileTab.REPLIES -> MyRepliesTabContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = repliesListState,
                        onShowMediaViewer = onShowMediaViewer,
                        onProfileClick = onProfileClick,
                        onIntent = onIntent
                    )

                    ProfileTab.COMMUNITY -> MyCommunityTabContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = communityListState,
                        onIntent = onIntent,
                        onPostClick = { postId ->
                            onIntent(MyProfileIntent.NavigateToPostDetail(postId))
                        },
                        onShowMediaViewer = { items, mediaIndex -> onShowMediaViewer(items, mediaIndex, null) },
                        onProfileClick = onProfileClick
                    )

                    ProfileTab.STORE -> MyStoreTabContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = storeListState,
                        onIntent = onIntent,
                        onProductClick = { productId ->
                            onIntent(MyProfileIntent.NavigateToProductDetail(productId))
                        }
                    )

                    null -> {}
                }
            }

            // 버튼 유리에 비칠 프로필 사진 색
            val glowState = remember { HazeState() }
            // 프로필 사진 색으로 물든 배경
            val glowUrl = state.profile?.smallAvatarUrl?.takeIf { isAvatarGlowSupported }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(glowState)
            ) {
                if (glowUrl != null) {
                    ProfileAvatarGlow(
                        imageUrl = glowUrl,
                        modifier = Modifier
                            .layout { measurable, constraints ->
                                val height = (topBarHeight.toPx() + minOf(GlowHeight.toPx(), headerState.headerHeight)).roundToInt()
                                val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                                layout(constraints.maxWidth, height) {
                                    if (headerState.headerHeight > 0f) placeable.place(0, 0)
                                }
                            }
                            .graphicsLayer {
                                translationY = headerState.scrollOffset
                                alpha = headerAlpha()
                            }
                    )
                }
            }

            // 프로필 헤더
            Box(
                modifier = Modifier
                    .offset(y = topBarHeight)
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        headerState.headerHeight = coordinates.size.height.toFloat()
                    }
                    .graphicsLayer {
                        translationY = headerState.scrollOffset
                        alpha = headerAlpha()
                    }
                    // 헤더에서 스크롤해도 현재 목록이 움직이게
                    .scrollable(state = currentListState(), orientation = Orientation.Vertical, reverseDirection = true)
            ) {
                state.profile?.let { profile ->
                    MyProfileHeaderContent(
                        profile = profile,
                        hazeState = glowState,
                        onEditClick = { onIntent(MyProfileIntent.NavigateToEditProfile) },
                        onProfileImageClick = {
                            onShowProfileImageViewer(profile.smallAvatarUrl)
                        },
                        onOrderClick = onOrderClick,
                        onCartClick = onCartClick,
                        onWishlistClick = onWishlistClick,
                        onFollowerClick = onFollowerClick,
                        onFollowingClick = onFollowingClick,
                        onSubscriberClick = onSubscriberClick,
                        onReviewClick = onReviewClick,
                        onMembershipClick = onMembershipClick,
                        onAddressClick = onAddressClick,
                        onMembershipManageClick = onMembershipManageClick,
                        onPointClick = onPointClick,
                        onCouponClick = onCouponClick,
                        onCouponManageClick = onCouponManageClick,
                        onStoreClick = onStoreClick,
                        onSalesClick = onSalesClick
                    )
                }
            }
        }

        topBar(topBarReveal, topBarBlurAlpha)

        // 탭
        ProfileTabRow(
            onTabSelected = { tab ->
                // 같은 탭을 다시 누르면 목록만 맨 위로
                if (tab == tabs.getOrNull(pagerState.currentPage)) {
                    coroutineScope.launch { currentListState().animateScrollToItem(0) }
                } else {
                    onIntent(MyProfileIntent.SelectTab(tab))
                }
            },
            tabs = tabs,
            hazeState = hazeState,
            scrollFraction = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            modifier = Modifier
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) {
                        if (headerState.headerHeight > 0f) {
                            placeable.place(
                                x = 0,
                                y = (topBarHeight.toPx() + headerState.headerHeight + headerState.scrollOffset).roundToInt()
                            )
                        }
                    }
                }
                .collapsingTabDrag(currentListState())
        )
    }
}
