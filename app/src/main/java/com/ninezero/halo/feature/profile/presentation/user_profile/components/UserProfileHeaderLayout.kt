package com.ninezero.halo.feature.profile.presentation.user_profile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import coil3.memory.MemoryCache
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.layout.CoverStatusBarIcons
import com.ninezero.halo.core.ui.components.layout.ResetListsWhenHeaderShows
import com.ninezero.halo.core.ui.components.layout.clipAboveCollapsingTab
import com.ninezero.halo.core.ui.components.layout.collapsingGlassTopBarHeight
import com.ninezero.halo.core.ui.components.layout.collapsingTabDrag
import com.ninezero.halo.core.ui.components.layout.rememberCollapsibleHeaderScroll
import com.ninezero.halo.core.ui.components.layout.rememberCollapsibleHeaderState
import com.ninezero.halo.core.ui.components.layout.rememberCoverLuma
import com.ninezero.halo.core.ui.components.list.PullToRefreshThresholdHaptic
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.floatAboveNavigationBar
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.modifiers.statusBarsPaddingIgnoringVisibility
import com.ninezero.halo.core.ui.components.navigation.BottomBarDefaults
import com.ninezero.halo.core.ui.components.popup.ProfilePopupHostState
import com.ninezero.halo.core.ui.components.post.LocalSubscribeRequester
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.util.launchCustomTab
import com.ninezero.halo.feature.profile.domain.model.SectionType
import com.ninezero.halo.feature.profile.presentation.components.ProfileTab
import com.ninezero.halo.feature.profile.presentation.components.ProfileTabRow
import com.ninezero.halo.feature.profile.presentation.components.ProfileTabRowHeight
import com.ninezero.halo.feature.profile.presentation.user_profile.UserProfileIntent
import com.ninezero.halo.feature.profile.presentation.user_profile.UserProfileState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// 헤더 높이를 재기 전 첫 프레임은 화면 밖에 둠
private const val OFFSCREEN_OFFSET = 100_000

// 톱바 이름·블러가 나타나는 거리
private val TopBarRevealDistance = 40.dp

// 버튼 색이 톱바 뒤로 비치지 않게 다 접히기 전에 헤더를 지움
private val HeaderFadeDistance = 96.dp

// 블러 끝이 보이지 않게 탭 뒤까지 늘림
private val TopBarBlurExtra = 24.dp

// 버튼 40 + 간격 8
private val ActionSpacing = 48.dp

@Composable
fun UserProfileHeaderLayout(
    state: UserProfileState,
    pagerState: PagerState,
    hazeState: HazeState,
    homeListState: LazyListState,
    postsListState: LazyListState,
    repliesListState: LazyListState,
    communityListState: LazyListState,
    storeListState: LazyListState,
    tabs: List<ProfileTab>,
    profilePopupState: ProfilePopupHostState,
    onShowMediaViewer: (List<ViewerMediaItem>, Int, String?) -> Unit,
    onCreateCommunityPost: () -> Unit,
    onFollowerClick: () -> Unit,
    onFollowingClick: () -> Unit,
    onSubscriberClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onIntent: (UserProfileIntent) -> Unit
) {
    val profile = state.profile ?: return

    val backgroundColor = MaterialTheme.colorScheme.background
    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val pullToRefreshState = rememberPullToRefreshState()
    PullToRefreshThresholdHaptic(state = pullToRefreshState, isRefreshing = state.isRefreshing)
    val headerState = rememberCollapsibleHeaderState()

    val topBarHeight = collapsingGlassTopBarHeight()
    val statusBarHeight =
        WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val photoUrl = profile.avatarUrl ?: profile.avatarThumbUrl
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val photoHeight = profilePhotoHeight(screenWidth)
    val nameTop = profileNameTop(screenWidth)
    val topBarHeightPx = with(density) { topBarHeight.toPx() }
    // 이름이 톱바 아래에 닿을 때까지의 스크롤 거리
    val titleTravelPx = with(density) { (nameTop - topBarHeight).toPx() }
    val topBarRevealPx = with(density) { TopBarRevealDistance.toPx() }
    val headerFadePx = with(density) { HeaderFadeDistance.toPx() }

    val maxCollapse = remember(headerState, topBarHeightPx) {
        { (headerState.headerHeight - topBarHeightPx).coerceAtLeast(0f) }
    }
    val headerAlpha = remember(headerState, maxCollapse, headerFadePx) {
        { ((maxCollapse() + headerState.scrollOffset) / headerFadePx).coerceIn(0f, 1f) }
    }
    val belowHeaderAlpha = remember(headerState) {
        { if (headerState.headerHeight > 0f) 1f else 0f }
    }
    val topBarReveal = remember(headerState, titleTravelPx, topBarRevealPx) {
        { ((-headerState.scrollOffset - titleTravelPx) / topBarRevealPx).coerceIn(0f, 1f) }
    }
    val isCollapsed by remember(headerState, maxCollapse) {
        derivedStateOf { headerState.headerHeight > 0f && headerState.scrollOffset <= -maxCollapse() }
    }
    val showTopBarBlur by remember(topBarReveal) { derivedStateOf { topBarReveal() > 0f } }
    var isCoverFailed by remember(photoUrl) { mutableStateOf(false) }
    val coverUrl = photoUrl.takeUnless { isCoverFailed }
    // 이미 받은 사진이면 바로 표시
    var isCoverLoaded by remember(coverUrl) {
        mutableStateOf(coverUrl == null || context.imageLoader.memoryCache?.get(MemoryCache.Key(coverUrl)) != null)
    }
    // 상태바 글자색을 사진 밝기에 맞춤
    val coverLuma = rememberCoverLuma(coverUrl)
    val coverIsBright = coverLuma?.isTopBright == true
    val iconsOverCover by remember(topBarReveal) { derivedStateOf { topBarReveal() < 0.5f } }
    CoverStatusBarIcons(
        enabled = iconsOverCover && isCoverLoaded && (coverUrl == null || coverLuma != null),
        darkIcons = coverIsBright
    )
    val isOverDarkPhoto = iconsOverCover && isCoverLoaded && coverLuma?.isTopBright == false

    fun currentListState(): LazyListState = when (tabs.getOrNull(pagerState.currentPage)) {
        ProfileTab.HOME -> homeListState
        ProfileTab.REPLIES -> repliesListState
        ProfileTab.COMMUNITY -> communityListState
        ProfileTab.STORE -> storeListState
        ProfileTab.POSTS, null -> postsListState
    }

    val headerScroll = rememberCollapsibleHeaderScroll(headerState, maxCollapse = maxCollapse)

    ResetListsWhenHeaderShows(
        lists = listOf(
            homeListState,
            postsListState,
            repliesListState,
            communityListState,
            storeListState
        ),
        activeList = { currentListState() },
        isHeaderVisible = { headerState.headerHeight > 0f && !isCollapsed }
    )

    LaunchedEffect(state.isRefreshing) {
        if (!state.isRefreshing) {
            pullToRefreshState.animateToHidden()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pullToRefresh(
                state = pullToRefreshState,
                isRefreshing = state.isRefreshing,
                onRefresh = { onIntent(UserProfileIntent.RefreshProfile) }
            )
            .nestedScroll(headerScroll)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .offset {
                        // 투명도만으로는 첫 프레임에 잠깐 보임
                        if (headerState.headerHeight <= 0f) return@offset IntOffset(0, OFFSCREEN_OFFSET)
                        val y = headerState.headerHeight + headerState.scrollOffset - topBarHeightPx
                        IntOffset(0, y.roundToInt().coerceAtLeast(0))
                    }
                    .graphicsLayer { alpha = belowHeaderAlpha() }
                    .clipAboveCollapsingTab(topBarHeight + ProfileTabRowHeight) { isCollapsed }
            ) { page ->
                when (tabs.getOrElse(page) { tabs.first() }) {
                    ProfileTab.POSTS -> UserPostsTabContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = postsListState,
                        onShowMediaViewer = { items, mediaIndex ->
                            onShowMediaViewer(
                                items,
                                mediaIndex,
                                null
                            )
                        },
                        onProfileClick = { author, offset ->
                            if (profile.userId != author.id) {
                                profilePopupState.show(author.id, offset)
                            }
                        },
                        onIntent = onIntent
                    )

                    ProfileTab.REPLIES -> UserRepliesTabContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = repliesListState,
                        onShowMediaViewer = onShowMediaViewer,
                        onProfileClick = { author, offset ->
                            if (profile.userId != author.id) {
                                profilePopupState.show(author.id, offset)
                            }
                        },
                        onIntent = onIntent
                    )
                    // 크리에이터 전용 탭
                    ProfileTab.HOME -> CreatorHomeTabContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = homeListState,
                        onPostClick = { post ->
                            onIntent(UserProfileIntent.NavigateToPostDetail(post.id))
                        },
                        onProductClick = { product ->
                            if (product.canAccess == false) {
                                onIntent(
                                    UserProfileIntent.ShowRestrictedContentSnackbar(
                                        "${product.requiredTier.label} 멤버십 전용 상품입니다"
                                    )
                                )
                            } else {
                                onIntent(UserProfileIntent.NavigateToProductDetail(product.id))
                            }
                        },
                        onViewAllPostSectionClick = { section ->
                            onIntent(
                                UserProfileIntent.NavigateToSectionDetail(
                                    sectionType = SectionType.POST_TAG,
                                    tagId = section.tag.id,
                                    title = section.tag.name
                                )
                            )
                        },
                        onViewAllProductSectionClick = { section ->
                            onIntent(
                                UserProfileIntent.NavigateToSectionDetail(
                                    sectionType = SectionType.PRODUCT_TAG,
                                    tagId = section.tag.id,
                                    title = section.tag.name
                                )
                            )
                        }
                    )

                    ProfileTab.COMMUNITY -> UserCommunityTabContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = communityListState,
                        onIntent = onIntent,
                        onPostClick = { postId ->
                            onIntent(UserProfileIntent.NavigateToPostDetail(postId))
                        },
                        onProfileClick = { authorId, offset ->
                            if (profile.userId != authorId) {
                                profilePopupState.show(authorId, offset)
                            }
                        },
                        onShowMediaViewer = { items, index ->
                            onShowMediaViewer(items, index, null)
                        }
                    )

                    ProfileTab.STORE -> CreatorStoreTabContent(
                        state = state,
                        topPadding = topBarHeight,
                        listState = storeListState,
                        onIntent = onIntent,
                        onProductClick = { productId ->
                            onIntent(UserProfileIntent.NavigateToProductDetail(productId))
                        }
                    )
                }
            }

            // 프로필 헤더
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        // 소수점 위치면 커버 끝에 선이 보임
                        translationY = headerState.scrollOffset.roundToInt().toFloat()
                        alpha = headerAlpha()
                    }
                    .onGloballyPositioned { coordinates ->
                        headerState.headerHeight = coordinates.size.height.toFloat()
                    }
                    // 헤더에서 스크롤해도 현재 목록이 움직이게
                    .scrollable(state = currentListState(), orientation = Orientation.Vertical, reverseDirection = true)
            ) {
                // 버튼 유리에만 비치는 커버
                val coverGlassState = remember { HazeState() }
                ProfileCover(
                    photoUrl = coverUrl,
                    photoHeight = photoHeight,
                    nameTop = nameTop,
                    backgroundColor = backgroundColor,
                    isLoaded = isCoverLoaded,
                    onLoaded = { isCoverLoaded = true },
                    onFailed = { isCoverFailed = true },
                    modifier = Modifier
                        .matchParentSize()
                        .hazeSource(coverGlassState)
                )

                val subscribeRequester = LocalSubscribeRequester.current
                UserProfileHeaderContent(
                    profile = profile,
                    nameTop = nameTop,
                    hazeState = coverGlassState,
                    onPhotoClick = photoUrl?.let { url ->
                        {
                            onShowMediaViewer(
                                listOf(ViewerMediaItem(url = url, thumbnailUrl = profile.avatarThumbUrl, canSave = false)),
                                0,
                                null
                            )
                        }
                    },
                    onFollowClick = { onIntent(UserProfileIntent.ToggleFollow) },
                    onSubscribeClick = { subscribeRequester(profile.userId, profile.displayName) },
                    onMessageClick = { onIntent(UserProfileIntent.SendMessage) },
                    onWebsiteClick = { context.launchCustomTab(profile.website ?: "") },
                    onUnblockClick = { onIntent(UserProfileIntent.ShowUnblockConfirmDialog) },
                    onFollowerClick = onFollowerClick,
                    onFollowingClick = onFollowingClick,
                    onSubscriberClick = onSubscriberClick,
                    onEditProfileClick = onEditProfileClick
                )
            }
        }

        if (showTopBarBlur) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topBarHeight + TopBarBlurExtra)
                    .graphicsLayer { alpha = topBarReveal() }
                    .then(if (isCollapsed) Modifier.blockTouches() else Modifier)
                    .haloBlur(hazeState, HaloBlurs.fadeDown(backgroundColor))
            )
        }

        // 헤더 이름이 가려지면 톱바에 이름 표시
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPaddingIgnoringVisibility()
                .height(topBarHeight - statusBarHeight),
            contentAlignment = Alignment.Center
        ) {
            ProfileTopBarTitle(profile = profile, reveal = topBarReveal)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPaddingIgnoringVisibility()
                .height(topBarHeight - statusBarHeight)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassIconButton(
                onClick = { onIntent(UserProfileIntent.NavigateBack) },
                icon = R.drawable.ic_chevron_left,
                contentDescription = "뒤로가기",
                hazeState = hazeState,
                isOverDarkPhoto = isOverDarkPhoto
            )
            Spacer(modifier = Modifier.weight(1f))
            if (!profile.isOwnProfile) {
                // 알림 벨, 크리에이터만
                if (profile.isCreator) {
                    GlassIconButton(
                        onClick = { onIntent(UserProfileIntent.NotifyBellClick) },
                        icon = when {
                            !profile.isFollowing -> R.drawable.ic_bell
                            profile.isNotifyEnabled -> R.drawable.ic_bell_alert
                            else -> R.drawable.ic_bell_slash
                        },
                        contentDescription = when {
                            !profile.isFollowing -> "알림 설정"
                            profile.isNotifyEnabled -> "알림 켜짐"
                            else -> "알림 꺼짐"
                        },
                        hazeState = hazeState,
                        isOverDarkPhoto = isOverDarkPhoto,
                        neighbor = ActionSpacing
                    )
                }
                GlassIconButton(
                    onClick = { onIntent(UserProfileIntent.ShowMoreOptions) },
                    icon = R.drawable.ic_ellipsis_horizontal_circle,
                    contentDescription = "더보기",
                    hazeState = hazeState,
                    isOverDarkPhoto = isOverDarkPhoto,
                    neighbor = if (profile.isCreator) -ActionSpacing else 0.dp
                )
            }
        }

        ProfileTabRow(
            onTabSelected = { tab ->
                // 같은 탭을 다시 누르면 목록만 맨 위로
                if (tab == tabs.getOrNull(pagerState.currentPage)) {
                    coroutineScope.launch { currentListState().animateScrollToItem(0) }
                } else {
                    onIntent(UserProfileIntent.SelectTab(tab))
                }
            },
            tabs = tabs,
            hazeState = hazeState,
            hazeBackgroundColor = backgroundColor,
            scrollFraction = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            modifier = Modifier
                .offset {
                    if (headerState.headerHeight <= 0f) return@offset IntOffset(0, OFFSCREEN_OFFSET)
                    IntOffset(
                        0,
                        (headerState.headerHeight + headerState.scrollOffset).roundToInt()
                    )
                }
                .graphicsLayer { alpha = belowHeaderAlpha() }
                .collapsingTabDrag(currentListState())
        )

        PullToRefreshDefaults.Indicator(
            state = pullToRefreshState,
            isRefreshing = state.isRefreshing,
            modifier = Modifier.align(Alignment.TopCenter),
            containerColor = MaterialTheme.colorScheme.surface,
            color = MaterialTheme.colorScheme.onSurface
        )

        // 커뮤니티 글쓰기 버튼
        val canWriteCommunityPost = state.selectedTab == ProfileTab.COMMUNITY && profile.isFollowing
        AnimatedScrollAwareFAB(
            visible = canWriteCommunityPost,
            hazeState = hazeState,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .floatAboveNavigationBar()
                .padding(end = BottomBarDefaults.HorizontalMargin),
            contentDescription = "커뮤니티 글 작성",
            onClick = onCreateCommunityPost
        )
    }
}
