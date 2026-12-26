package com.ninezero.halo.feature.explore.presentation.components

import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.layout.CollapsibleHeaderState
import com.ninezero.halo.core.ui.components.layout.ResetListsWhenHeaderShows
import com.ninezero.halo.core.ui.components.layout.clipAboveCollapsingTab
import com.ninezero.halo.core.ui.components.layout.collapsingTabDrag
import com.ninezero.halo.core.ui.components.layout.rememberCollapsibleHeaderScroll
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.feature.explore.presentation.ExploreIntent
import com.ninezero.halo.feature.explore.presentation.ExploreState
import com.ninezero.halo.feature.explore.presentation.ExploreTab
import com.ninezero.halo.feature.feed.domain.model.Author
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlin.math.roundToInt

private val BannerFadeDistance = 96.dp
private val TopBarRevealDistance = 56.dp
private val TopBarBlurInDistance = 24.dp

/** 배너가 올라가면 탭이 톱바 아래에 고정되는 헤더 */
@Composable
fun ExploreHeaderLayout(
    state: ExploreState,
    pagerState: PagerState,
    trendingListState: LazyListState,
    popularListState: LazyListState,
    hazeState: HazeState,
    headerState: CollapsibleHeaderState,
    topBarHeight: Dp,
    onTabClick: (ExploreTab) -> Unit,
    topBar: @Composable (collapseReveal: () -> Float, blurAlpha: () -> Float) -> Unit,
    onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit,
    onProfileClick: (Author, IntRect) -> Unit,
    onIntent: (ExploreIntent) -> Unit
) {
    val density = LocalDensity.current

    val bannerPresent = state.isBannersLoading || state.banners.isNotEmpty()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val targetBannerHeightDp = if (bannerPresent) screenWidthDp + 16.dp else 0.dp
    val bannerHeightDp by animateDpAsState(targetValue = targetBannerHeightDp, label = "exploreBannerHeight")
    val bannerPx = with(density) { bannerHeightDp.toPx() }
    SideEffect { headerState.headerHeight = bannerPx }

    val isCollapsed by remember(headerState) {
        derivedStateOf { headerState.scrollOffset <= -headerState.headerHeight }
    }

    // 배너가 톱바 뒤로 비치지 않게 미리 흐려짐
    val bannerFadePx = with(density) { BannerFadeDistance.toPx() }
    val bannerAlpha = { ((headerState.headerHeight + headerState.scrollOffset) / bannerFadePx).coerceIn(0f, 1f) }

    // 다 접히기 전에 톱바 블러를 탭 뒤까지 늘림
    val topBarRevealPx = with(density) { TopBarRevealDistance.toPx() }
    val topBarReveal = {
        (1f - (headerState.headerHeight + headerState.scrollOffset) / topBarRevealPx).coerceIn(0f, 1f)
    }

    // 맨 위에서는 톱바 블러 없음
    val topBarBlurInPx = with(density) { TopBarBlurInDistance.toPx() }
    val topBarBlurAlpha = {
        if (headerState.headerHeight > 0f) (-headerState.scrollOffset / topBarBlurInPx).coerceIn(0f, 1f) else 1f
    }

    fun currentListState(): LazyListState = if (pagerState.currentPage == 0) trendingListState else popularListState

    ResetListsWhenHeaderShows(
        lists = listOf(trendingListState, popularListState),
        activeList = { currentListState() },
        isHeaderVisible = { !isCollapsed }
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
                        placeable.place(0, (bannerPx + headerState.scrollOffset).coerceAtLeast(0f).roundToInt())
                    }
                }.clipAboveCollapsingTab(topBarHeight + ExploreTabRowHeight) { isCollapsed }
            ) { page ->
                when (page) {
                    0 -> TrendingPostsContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = trendingListState,
                        onShowMediaViewer = onShowMediaViewer,
                        onProfileClick = onProfileClick,
                        onIntent = onIntent
                    )
                    1 -> PopularPostsContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = popularListState,
                        onShowMediaViewer = onShowMediaViewer,
                        onProfileClick = onProfileClick,
                        onIntent = onIntent
                    )
                }
            }

            // 배너 섹션
            Box(
                modifier = Modifier
                    .offset(y = topBarHeight)
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = headerState.scrollOffset
                        alpha = bannerAlpha()
                    }
                    // 헤더에서 스크롤해도 현재 목록이 움직이게
                    .scrollable(state = currentListState(), orientation = Orientation.Vertical, reverseDirection = true)
            ) {
                BannerSection(
                    banners = state.banners,
                    isLoading = state.isBannersLoading,
                    onBannerClick = { banner ->
                        onIntent(ExploreIntent.NavigateToBannerLink(banner))
                    }
                )
            }
        }

        topBar(topBarReveal, topBarBlurAlpha)

        // 탭
        ExploreTabRow(
            onTabSelected = onTabClick,
            hazeState = hazeState,
            scrollFraction = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            modifier = Modifier
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) {
                        val bannerBottom = (bannerPx + headerState.scrollOffset).coerceAtLeast(0f)
                        placeable.place(x = 0, y = (topBarHeight.toPx() + bannerBottom).roundToInt())
                    }
                }
                .collapsingTabDrag(currentListState())
        )
    }
}
