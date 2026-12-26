package com.ninezero.halo.feature.profile.presentation.follow_list

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.dialog.ConfirmDialog
import com.ninezero.halo.core.ui.components.list.InfiniteScrollTrigger
import com.ninezero.halo.core.ui.components.loading.LoadingIndicator
import com.ninezero.halo.core.ui.components.loading.LoadingIndicatorSize
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.feature.profile.presentation.follow_list.components.FollowListPage
import com.ninezero.halo.feature.profile.presentation.follow_list.components.FollowTabRow
import com.ninezero.halo.feature.profile.presentation.follow_list.components.FollowTabSearchRow
import com.ninezero.halo.feature.profile.presentation.follow_list.components.FollowTabSpec
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun FollowListScreen(
    onNavigateBack: () -> Unit,
    onNavigateToUserProfile: (Int) -> Unit,
    onNavigateToNewChat: (targetUserId: Int, username: String, displayName: String, avatarUrl: String, role: String) -> Unit,
    viewModel: FollowListViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is FollowListSideEffect.NavigateBack -> onNavigateBack()
            is FollowListSideEffect.NavigateToUserProfile -> onNavigateToUserProfile(sideEffect.userId)
            is FollowListSideEffect.NavigateToNewChat -> onNavigateToNewChat(
                sideEffect.targetUserId, sideEffect.username, sideEffect.displayName, sideEffect.avatarUrl, sideEffect.role
            )
        }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(FollowListIntent.SnackbarDismissed) }
    )

    FollowListScreenContent(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState
    )
}

@Composable
internal fun FollowListScreenContent(
    state: FollowListState,
    onIntent: (FollowListIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val hazeState = remember { HazeState() }
    val density = LocalDensity.current
    var headerHeightPx by rememberSaveable { mutableFloatStateOf(0f) }
    val headerHeight = with(density) { headerHeightPx.toDp() }
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    val closeSearch = {
        focusManager.clearFocus()
        onIntent(FollowListIntent.CloseSearch)
    }

    BackHandler(enabled = state.isSearchMode, onBack = closeSearch)

    // 키보드를 내린 뒤 이동
    val navigate = { intent: FollowListIntent ->
        focusManager.clearFocus()
        onIntent(intent)
    }

    val pageCount = if (state.showSubscribers) 3 else 2
    val pagerState = rememberPagerState(
        initialPage = state.selectedTab.ordinal,
        pageCount = { pageCount }
    )

    val followersListState = rememberLazyListState()
    val followingListState = rememberLazyListState()
    val subscribersListState = rememberLazyListState()
    fun listStateOf(tab: FollowTab) = when (tab) {
        FollowTab.FOLLOWERS -> followersListState
        FollowTab.FOLLOWING -> followingListState
        FollowTab.SUBSCRIBERS -> subscribersListState
    }
    val coroutineScope = rememberCoroutineScope()

    // 탭 선택 시 페이저 동기화
    val targetPage = state.selectedTab.ordinal
    LaunchedEffect(state.selectedTab) {
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    // 탭 전환 시 키보드·포커스 해제
    LaunchedEffect(pagerState.currentPage) {
        focusManager.clearFocus()
    }

    LaunchedEffect(pagerState.settledPage) {
        val newTab = when (pagerState.settledPage) {
            1 -> FollowTab.FOLLOWING
            2 -> FollowTab.SUBSCRIBERS
            else -> FollowTab.FOLLOWERS
        }
        if (state.selectedTab != newTab) {
            onIntent(FollowListIntent.SelectTab(newTab))
        }
    }

    InfiniteScrollTrigger(
        listState = followersListState,
        isLoading = state.isFollowersLoading,
        hasMore = state.hasMoreFollowers,
        onLoadMore = { onIntent(FollowListIntent.LoadMoreFollowers) }
    )
    InfiniteScrollTrigger(
        listState = followingListState,
        isLoading = state.isFollowingLoading,
        hasMore = state.hasMoreFollowing,
        onLoadMore = { onIntent(FollowListIntent.LoadMoreFollowing) }
    )
    InfiniteScrollTrigger(
        listState = subscribersListState,
        isLoading = state.isSubscribersLoading,
        hasMore = state.hasMoreSubscribers,
        onLoadMore = { onIntent(FollowListIntent.LoadMoreSubscribers) }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        // 콘텐츠
        when {
            state.isInitialLoading -> {
                // 로딩 중에도 블러 소스가 있어야 탭이 보임
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(hazeState),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingIndicator(size = LoadingIndicatorSize.Large)
                }
            }
            else -> {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !state.isSearchMode,  // 검색 중에는 탭 전환 막음
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(hazeState)
                ) { page ->
                    val tab = FollowTab.entries[page]
                    FollowListPage(
                        hazeState = hazeState,
                        users = state.usersOf(tab),
                        isLoading = state.isLoadingOf(tab),
                        error = state.errorOf(tab),
                        errorTitle = "${tab.displayName} 목록을 불러오지 못했습니다",
                        emptyText = if (state.searchQueryOf(tab).isNotBlank()) "검색 결과가 없어요" else tab.emptyText,
                        isMyProfile = state.isMyProfile,
                        isFollowingTab = tab == FollowTab.FOLLOWING,
                        listState = listStateOf(tab),
                        headerHeight = headerHeight,
                        onRetry = { onIntent(FollowListIntent.Retry) },
                        onUserClick = { navigate(FollowListIntent.NavigateToUserProfile(it)) },
                        onFollowClick = { onIntent(FollowListIntent.ToggleFollow(it)) },
                        onMessageClick = { navigate(FollowListIntent.NavigateToMessage(it)) },
                        onUnfollowClick = { user ->
                            focusManager.clearFocus(force = true)
                            onIntent(FollowListIntent.ShowUnfollowConfirmDialog(user))
                        }
                    )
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
                    headerHeightPx = coordinates.size.height.toFloat()
                }
        ) {
            // 톱바
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    onClick = { navigate(FollowListIntent.NavigateBack) },
                    icon = R.drawable.ic_close,
                    contentDescription = "닫기",
                    hazeState = hazeState
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = state.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            val tabs = buildList {
                add(FollowTabSpec(FollowTab.FOLLOWERS, state.followerCount))
                add(FollowTabSpec(FollowTab.FOLLOWING, state.followingCount))
                if (state.showSubscribers) {
                    add(FollowTabSpec(FollowTab.SUBSCRIBERS, state.subscriberCount))
                }
            }
            val tabFraction = { pagerState.currentPage + pagerState.currentPageOffsetFraction }
            FollowTabSearchRow(
                isSearchMode = state.isSearchMode,
                query = state.searchQueryOf(state.selectedTab),
                placeholder = "${state.selectedTab.displayName} 검색",
                onQueryChange = { onIntent(FollowListIntent.UpdateSearchQuery(it)) },
                onSearch = {
                    focusManager.clearFocus()
                    onIntent(FollowListIntent.Search)
                },
                onToggleSearch = {
                    if (state.isSearchMode) closeSearch() else onIntent(FollowListIntent.OpenSearch)
                },
                focusRequester = searchFocusRequester,
                hazeState = hazeState,
                hazeBackgroundColor = backgroundColor,
                tabCount = tabs.size,
                tabFraction = tabFraction
            ) {
                FollowTabRow(
                    tabs = tabs,
                    onTabSelected = { tab ->
                        val currentPage = pagerState.currentPage
                        val tappedSamePage = tab.ordinal == currentPage
                        if (tappedSamePage) {
                            // 같은 탭을 다시 누르면 목록만 맨 위로
                            val listState = listStateOf(tab)
                            coroutineScope.launch {
                                listState.animateScrollToItem(0)
                            }
                        } else {
                            onIntent(FollowListIntent.SelectTab(tab))
                        }
                    },
                    scrollFraction = tabFraction
                )
            }
        }

        DefaultSnackbarHost(
            hostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (state.showUnfollowConfirmDialog && state.unfollowTargetUser != null) {
        val displayName = state.unfollowTargetUser.name
        ConfirmDialog(
            profileImageUrl = state.unfollowTargetUser.smallAvatarUrl,
            title = "${displayName}님을 팔로우 취소하시겠어요?",
            confirmText = "팔로우 취소",
            dismissText = "취소",
            confirmTone = PillButtonTone.Destructive,
            onConfirm = { onIntent(FollowListIntent.ConfirmUnfollow) },
            onDismiss = { onIntent(FollowListIntent.DismissUnfollowConfirmDialog) }
        )
    }
}
