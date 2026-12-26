package com.ninezero.halo.feature.explore.presentation.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.core.ui.components.list.HaloPullToRefreshBox
import com.ninezero.halo.core.ui.components.list.InfiniteScrollTrigger
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.navigation.BottomBarDefaults
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.feature.explore.presentation.search.components.RecommendationsSection
import com.ninezero.halo.feature.explore.presentation.search.components.SearchBar
import com.ninezero.halo.feature.explore.presentation.search.components.SearchHistorySection
import com.ninezero.halo.feature.explore.presentation.search.components.SearchResultsSection
import dev.chrisbanes.haze.HazeState
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun SearchScreen(
    isActive: Boolean,
    onNavigateToProfile: (Int) -> Unit,
    onBackPressed: () -> Unit,
    onSearchFocusChange: (Boolean) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(state.isSearchFocused) { onSearchFocusChange(state.isSearchFocused) }

    // 검색 중이면 첫 화면으로, 첫 화면이면 탐색으로
    BackHandler(enabled = isActive) {
        if (state.isSearchFocused) {
            focusManager.clearFocus()
            viewModel.onIntent(SearchIntent.ClearSearch)
        } else {
            onBackPressed()
        }
    }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is SearchSideEffect.NavigateToProfile -> onNavigateToProfile(sideEffect.userId)
        }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(SearchIntent.SnackbarDismissed) }
    )

    SearchScreenContent(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState
    )
}

@Composable
internal fun SearchScreenContent(
    state: SearchState,
    onIntent: (SearchIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val hazeState = remember { HazeState() }
    val topBarBlurColor = MaterialTheme.colorScheme.background
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    InfiniteScrollTrigger(
        listState = listState,
        isLoading = state.isSearching,
        hasMore = state.hasMoreSearchResults && state.searchQuery.isNotBlank(),
        onLoadMore = { onIntent(SearchIntent.LoadMoreSearchResults) }
    )

    Scaffold(
        snackbarHost = {
            DefaultSnackbarHost(
                hostState = snackbarHostState,
                hazeState = hazeState,
                bottomBarPadding = BottomBarDefaults.PillSpace
            )
        },
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets.statusBarsIgnoringVisibility,
                title = {
                    SearchBar(
                        query = state.searchQuery,
                        isFocused = state.isSearchFocused,
                        onQueryChange = { onIntent(SearchIntent.UpdateSearchQuery(it)) },
                        onSearch = { onIntent(SearchIntent.Search(state.searchQuery)) },
                        onFocusChange = { focused ->
                            if (focused) {
                                onIntent(SearchIntent.FocusSearchBar)
                            }
                        },
                        onBackClick = {
                            focusManager.clearFocus()
                            onIntent(SearchIntent.ClearSearch)
                        },
                        focusRequester = focusRequester,
                        hazeState = hazeState,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                modifier = Modifier
                    .blockTouches()
                    .haloBlur(hazeState, HaloBlurs.fadeDown(topBarBlurColor))
            )
        }
    ) { paddingValues ->
        val topPadding = paddingValues.calculateTopPadding()

        AnimatedContent(
            targetState = state.isSearchFocused,
            transitionSpec = {
                if (targetState) {
                    slideInHorizontally { it } + fadeIn() togetherWith
                            slideOutHorizontally { -it } + fadeOut()
                } else {
                    slideInHorizontally { -it } + fadeIn() togetherWith
                            slideOutHorizontally { it } + fadeOut()
                }
            },
            label = "contentTransition",
            modifier = Modifier.fillMaxSize()
        ) { isFocused ->
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { focusManager.clearFocus() })
                        }
                ) {
                    if (state.isSearchQueryValid) {
                        SearchResultsSection(
                            results = state.searchResults,
                            isLoading = state.isSearching,
                            hazeState = hazeState,
                            listState = listState,
                            topPadding = topPadding,
                            onCreatorClick = {
                                focusManager.clearFocus(force = true)
                                onIntent(SearchIntent.NavigateToProfile(it))
                            }
                        )
                    } else {
                        SearchHistorySection(
                            history = state.searchHistory,
                            isLoading = state.isHistoryLoading,
                            isEditing = state.isEditingHistory,
                            hazeState = hazeState,
                            topPadding = topPadding,
                            onHistoryClick = { onIntent(SearchIntent.SelectHistoryItem(it)) },
                            onDeleteClick = { onIntent(SearchIntent.DeleteSearchHistoryItem(it)) },
                            onEditClick = { onIntent(SearchIntent.ToggleEditHistory) },
                            onClearAll = { onIntent(SearchIntent.ClearSearchHistory) }
                        )
                    }
                }
            } else {
                HaloPullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { onIntent(SearchIntent.RefreshRecommendations) },
                    snackbarHostState = snackbarHostState,
                    hazeState = hazeState,
                    modifier = Modifier.fillMaxSize(),
                    indicatorPadding = PaddingValues(top = topPadding)
                ) {
                    RecommendationsSection(
                        recommendations = state.recommendations,
                        isLoading = state.isRecommendationsLoading,
                        hazeState = hazeState,
                        topPadding = topPadding,
                        onUserClick = { onIntent(SearchIntent.NavigateToProfile(it)) },
                        onFollowClick = { onIntent(SearchIntent.ToggleFollow(it)) }
                    )
                }
            }
        }
    }
}
