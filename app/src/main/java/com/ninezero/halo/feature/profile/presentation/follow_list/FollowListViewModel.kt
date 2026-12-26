package com.ninezero.halo.feature.profile.presentation.follow_list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ninezero.halo.core.model.UserSummary
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.core.util.ListGeneration
import com.ninezero.halo.core.util.isValidSearchQuery
import com.ninezero.halo.feature.feed.domain.event.FollowEvent
import com.ninezero.halo.feature.feed.domain.event.FollowEventBus
import com.ninezero.halo.feature.feed.domain.usecase.ToggleAuthorFollowUseCase
import com.ninezero.halo.feature.profile.domain.repository.FollowRepository
import com.ninezero.halo.feature.subscription.domain.repository.SubscriptionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.blockingIntent
import org.orbitmvi.orbit.syntax.Syntax
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

private const val PAGE_SIZE = 20

@OptIn(FlowPreview::class)
@HiltViewModel
class FollowListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val followRepository: FollowRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val toggleAuthorFollowUseCase: ToggleAuthorFollowUseCase,
    private val followEventBus: FollowEventBus
) : ViewModel(), OrbitContainerHost<FollowListState, FollowListState, FollowListSideEffect> {

    private val userId: Int = savedStateHandle.get<Int>("userId") ?: 0
    private val displayName: String = savedStateHandle.get<String>("displayName") ?: ""
    private val initialTab: Int = savedStateHandle.get<Int>("initialTab") ?: 0
    private val followerCount: Int = savedStateHandle.get<Int>("followerCount") ?: 0
    private val followingCount: Int = savedStateHandle.get<Int>("followingCount") ?: 0
    private val subscriberCount: Int = savedStateHandle.get<Int>("subscriberCount") ?: 0
    private val isMyProfile: Boolean = savedStateHandle.get<Boolean>("isMyProfile") ?: false
    private val showSubscribers: Boolean = savedStateHandle.get<Boolean>("showSubscribers") ?: false
    private val followersSearchQueryFlow = MutableStateFlow(SearchInput(""))
    private val followingSearchQueryFlow = MutableStateFlow(SearchInput(""))
    private val subscribersSearchQueryFlow = MutableStateFlow(SearchInput(""))
    private val followersGeneration = ListGeneration()
    private val followingGeneration = ListGeneration()
    private val subscribersGeneration = ListGeneration()

    // immediate = 지우기·검색 버튼, 기다리지 않고 자모만 있어도 검색
    private data class SearchInput(val query: String, val immediate: Boolean = false)

    private fun SearchInput.sendsRequest() = immediate || query.isBlank() || query.isValidSearchQuery()

    override val container: OrbitContainer<FollowListState, FollowListState, FollowListSideEffect> =
        orbitContainer(
            FollowListState(
                displayName = displayName,
                isMyProfile = isMyProfile,
                selectedTab = when (initialTab) {
                    1 -> FollowTab.FOLLOWING
                    2 -> FollowTab.SUBSCRIBERS
                    else -> FollowTab.FOLLOWERS
                },
                followerCount = followerCount,
                followingCount = followingCount,
                subscriberCount = subscriberCount,
                showSubscribers = showSubscribers
            )
        )

    init {
        loadInitialData()
        setupDebouncedSearch()
        observeFollowEvents()
    }

    private fun observeFollowEvents() {
        followEventBus.events
            .onEach { event ->
                intent {
                    val updated = state.withFollowing(event.userId, event is FollowEvent.Followed)
                    if (updated != state) reduce { updated }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun setupDebouncedSearch() {
        // 같은 검색어여도 로딩을 꺼야 하므로 거르지 않음
        followersSearchQueryFlow
            .drop(1)  // 첫 빈 검색어는 초기 로드에서 처리
            .debounce { if (it.immediate) 0L else 300L }
            .filter { it.sendsRequest() }
            .onEach { intent { loadFollowers(reset = true) } }
            .launchIn(viewModelScope)

        followingSearchQueryFlow
            .drop(1)  // 첫 빈 검색어는 초기 로드에서 처리
            .debounce { if (it.immediate) 0L else 300L }
            .filter { it.sendsRequest() }
            .onEach { intent { loadFollowing(reset = true) } }
            .launchIn(viewModelScope)

        subscribersSearchQueryFlow
            .drop(1)  // 첫 빈 검색어는 초기 로드에서 처리
            .debounce { if (it.immediate) 0L else 300L }
            .filter { it.sendsRequest() }
            .onEach { intent { loadSubscribers(reset = true) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: FollowListIntent) {
        when (intent) {
            is FollowListIntent.NavigateBack -> navigateBack()
            is FollowListIntent.SelectTab -> selectTab(intent.tab)
            is FollowListIntent.UpdateSearchQuery -> updateSearchQuery(intent.query)
            is FollowListIntent.Search -> search()
            is FollowListIntent.OpenSearch -> intent { reduce { state.copy(isSearchMode = true) } }
            is FollowListIntent.CloseSearch -> closeSearch()
            is FollowListIntent.LoadMoreFollowers -> loadMoreFollowers()
            is FollowListIntent.LoadMoreFollowing -> loadMoreFollowing()
            is FollowListIntent.LoadMoreSubscribers -> loadMoreSubscribers()
            is FollowListIntent.ToggleFollow -> toggleFollow(intent.userId)
            is FollowListIntent.NavigateToUserProfile -> navigateToUserProfile(intent.userId)
            is FollowListIntent.NavigateToMessage -> navigateToMessage(intent.userId)
            is FollowListIntent.ShowUnfollowConfirmDialog -> showUnfollowConfirmDialog(intent.user)
            is FollowListIntent.ConfirmUnfollow -> confirmUnfollow()
            is FollowListIntent.DismissUnfollowConfirmDialog -> dismissUnfollowConfirmDialog()
            is FollowListIntent.Retry -> retry()
            is FollowListIntent.SnackbarDismissed -> dismissSnackbar()
        }
    }

    private fun loadInitialData() = intent {
        reduce { state.copy(isInitialLoading = true) }

        when (state.selectedTab) {
            FollowTab.FOLLOWERS -> loadFollowers(reset = true)
            FollowTab.FOLLOWING -> loadFollowing(reset = true)
            FollowTab.SUBSCRIBERS -> loadSubscribers(reset = true)
        }
    }

    private fun navigateBack() = intent {
        postSideEffect(FollowListSideEffect.NavigateBack)
    }

    private fun selectTab(tab: FollowTab) = intent {
        if (state.selectedTab == tab) return@intent

        reduce { state.copy(selectedTab = tab) }

        when (tab) {
            FollowTab.FOLLOWERS -> {
                if (state.followers.isEmpty() && !state.isFollowersLoading) {
                    loadFollowers(reset = true)
                }
            }

            FollowTab.FOLLOWING -> {
                if (state.following.isEmpty() && !state.isFollowingLoading) {
                    loadFollowing(reset = true)
                }
            }

            FollowTab.SUBSCRIBERS -> {
                if (state.subscribers.isEmpty() && !state.isSubscribersLoading) {
                    loadSubscribers(reset = true)
                }
            }
        }
    }

    private fun updateSearchQuery(query: String) = blockingIntent {
        submitSearch { SearchInput(query) }
    }

    private fun search() = intent {
        submitSearch { query -> SearchInput(query, immediate = true) }
    }

    /** 검색창을 닫으면 전체 목록으로 */
    private fun closeSearch() = intent {
        reduce { state.copy(isSearchMode = false) }
        if (state.searchQueryOf(state.selectedTab).isNotEmpty()) submitSearch { SearchInput("", immediate = true) }
    }

    /** 입력이 멈추길 기다리는 동안에도 로딩 표시 */
    private suspend fun Syntax<FollowListState, FollowListSideEffect>.submitSearch(
        inputFor: (currentQuery: String) -> SearchInput
    ) {
        when (state.selectedTab) {
            FollowTab.FOLLOWERS -> {
                val input = inputFor(state.followersSearchQuery)
                val sends = input.sendsRequest()
                followersGeneration.next()
                reduce {
                    state.copy(
                        followersSearchQuery = input.query,
                        followers = if (sends) emptyList() else state.followers,
                        hasMoreFollowers = if (sends) false else state.hasMoreFollowers,
                        isFollowersLoading = sends
                    )
                }
                // 같은 값은 Flow로 전달되지 않아 직접 요청
                if (followersSearchQueryFlow.value == input) loadFollowers(reset = true) else followersSearchQueryFlow.value = input
            }

            FollowTab.FOLLOWING -> {
                val input = inputFor(state.followingSearchQuery)
                val sends = input.sendsRequest()
                followingGeneration.next()
                reduce {
                    state.copy(
                        followingSearchQuery = input.query,
                        following = if (sends) emptyList() else state.following,
                        hasMoreFollowing = if (sends) false else state.hasMoreFollowing,
                        isFollowingLoading = sends
                    )
                }
                // 같은 값은 Flow로 전달되지 않아 직접 요청
                if (followingSearchQueryFlow.value == input) loadFollowing(reset = true) else followingSearchQueryFlow.value = input
            }

            FollowTab.SUBSCRIBERS -> {
                val input = inputFor(state.subscribersSearchQuery)
                val sends = input.sendsRequest()
                subscribersGeneration.next()
                reduce {
                    state.copy(
                        subscribersSearchQuery = input.query,
                        subscribers = if (sends) emptyList() else state.subscribers,
                        hasMoreSubscribers = if (sends) false else state.hasMoreSubscribers,
                        isSubscribersLoading = sends
                    )
                }
                // 같은 값은 Flow로 전달되지 않아 직접 요청
                if (subscribersSearchQueryFlow.value == input) loadSubscribers(reset = true) else subscribersSearchQueryFlow.value = input
            }
        }
    }

    private fun loadFollowers(reset: Boolean) = intent {
        // 새 검색은 로딩 중이어도 바로 요청
        if (!reset && state.isFollowersLoading) return@intent
        if (!reset && !state.hasMoreFollowers) return@intent

        val cursor = if (reset) null else state.followersNextCursor
        val generation = if (reset) followersGeneration.next() else followersGeneration.current()
        reduce { state.copy(isFollowersLoading = true, followersError = null) }

        val query = state.followersSearchQuery.takeIf { it.isNotBlank() }
        // 그사이 다시 받기 시작했는지 여부
        fun isStale() = followersGeneration.current() != generation
        val result = if (state.isMyProfile) {
            followRepository.getMyFollowersWithSearch(cursor, PAGE_SIZE, query)
        } else {
            followRepository.getFollowersWithSearch(userId, cursor, PAGE_SIZE, query)
        }

        val isSearching = query != null
        result.onSuccess { listResult ->
            if (isStale()) return@intent
            reduce {
                state.copy(
                    // 중복 key로 앱이 종료되지 않게 중복 제거
                    followers = if (reset) listResult.items else (state.followers + listResult.items).distinctBy { it.id },
                    followersNextCursor = listResult.nextCursor,
                    hasMoreFollowers = listResult.nextCursor != null,
                    isFollowersLoading = false,
                    isInitialLoading = if (reset) false else state.isInitialLoading,
                    loadedTabs = state.loadedTabs + FollowTab.FOLLOWERS,
                    // 검색 중에는 탭의 전체 수 유지
                    followerCount = if (isSearching) state.followerCount else listResult.totalCount,
                    followersError = null
                )
            }
        }.onFailure { error ->
            if (isStale()) return@intent
            reduce {
                state.copy(
                    isFollowersLoading = false,
                    isInitialLoading = if (reset) false else state.isInitialLoading,
                    loadedTabs = state.loadedTabs + FollowTab.FOLLOWERS,
                    followersError = if (state.followers.isEmpty()) error.message
                        ?: "팔로워 목록을 불러올 수 없습니다" else null,
                    snackbarState = if (state.followers.isNotEmpty()) SnackbarState(
                        error.message ?: "더 불러오지 못했습니다"
                    ) else null
                )
            }
        }
    }

    private fun loadFollowing(reset: Boolean) = intent {
        // 새 검색은 로딩 중이어도 바로 요청
        if (!reset && state.isFollowingLoading) return@intent
        if (!reset && !state.hasMoreFollowing) return@intent

        val cursor = if (reset) null else state.followingNextCursor
        val generation = if (reset) followingGeneration.next() else followingGeneration.current()
        reduce { state.copy(isFollowingLoading = true, followingError = null) }

        val query = state.followingSearchQuery.takeIf { it.isNotBlank() }
        // 그사이 다시 받기 시작했는지 여부
        fun isStale() = followingGeneration.current() != generation
        val result = if (state.isMyProfile) {
            followRepository.getMyFollowingWithSearch(cursor, PAGE_SIZE, query)
        } else {
            followRepository.getFollowingWithSearch(userId, cursor, PAGE_SIZE, query)
        }

        val isSearching = query != null
        result.onSuccess { listResult ->
            if (isStale()) return@intent
            reduce {
                state.copy(
                    following = if (reset) listResult.items else (state.following + listResult.items).distinctBy { it.id },
                    followingNextCursor = listResult.nextCursor,
                    hasMoreFollowing = listResult.nextCursor != null,
                    isFollowingLoading = false,
                    isInitialLoading = if (reset) false else state.isInitialLoading,
                    loadedTabs = state.loadedTabs + FollowTab.FOLLOWING,
                    // 검색 중에는 탭의 전체 수 유지
                    followingCount = if (isSearching) state.followingCount else listResult.totalCount,
                    followingError = null
                )
            }
        }.onFailure { error ->
            if (isStale()) return@intent
            reduce {
                state.copy(
                    isFollowingLoading = false,
                    isInitialLoading = if (reset) false else state.isInitialLoading,
                    loadedTabs = state.loadedTabs + FollowTab.FOLLOWING,
                    followingError = if (state.following.isEmpty()) error.message
                        ?: "팔로잉 목록을 불러올 수 없습니다" else null,
                    snackbarState = if (state.following.isNotEmpty()) SnackbarState(
                        error.message ?: "더 불러오지 못했습니다"
                    ) else null
                )
            }
        }
    }

    private fun loadMoreFollowers() = intent {
        loadFollowers(reset = false)
    }

    private fun loadMoreFollowing() = intent {
        loadFollowing(reset = false)
    }

    private fun loadSubscribers(reset: Boolean) = intent {
        if (!state.showSubscribers) return@intent  // 구독자 탭은 크리에이터 전용
        // 새 검색은 로딩 중이어도 바로 요청
        if (!reset && state.isSubscribersLoading) return@intent
        if (!reset && !state.hasMoreSubscribers) return@intent

        val page = if (reset) 1 else state.subscribersPage
        val generation = if (reset) subscribersGeneration.next() else subscribersGeneration.current()
        reduce { state.copy(isSubscribersLoading = true, subscribersError = null) }

        val query = state.subscribersSearchQuery.takeIf { it.isNotBlank() }
        // 그사이 다시 받기 시작했는지 여부
        fun isStale() = subscribersGeneration.current() != generation
        val result = subscriptionRepository.getMySubscribers(page, PAGE_SIZE, query)

        val isSearching = query != null
        result.onSuccess { listResult ->
            if (isStale()) return@intent
            reduce {
                state.copy(
                    subscribers = if (reset) listResult.items else (state.subscribers + listResult.items).distinctBy { it.id },
                    subscribersPage = page + 1,
                    hasMoreSubscribers = listResult.hasNext,
                    isSubscribersLoading = false,
                    isInitialLoading = if (reset) false else state.isInitialLoading,
                    loadedTabs = state.loadedTabs + FollowTab.SUBSCRIBERS,
                    // 검색 중에는 탭의 전체 수 유지
                    subscriberCount = if (isSearching) state.subscriberCount else listResult.totalCount,
                    subscribersError = null
                )
            }
        }.onFailure { error ->
            if (isStale()) return@intent
            reduce {
                state.copy(
                    isSubscribersLoading = false,
                    isInitialLoading = if (reset) false else state.isInitialLoading,
                    loadedTabs = state.loadedTabs + FollowTab.SUBSCRIBERS,
                    subscribersError = if (state.subscribers.isEmpty()) error.message
                        ?: "구독자 목록을 불러올 수 없습니다" else null,
                    snackbarState = if (state.subscribers.isNotEmpty()) SnackbarState(
                        error.message ?: "더 불러오지 못했습니다"
                    ) else null
                )
            }
        }
    }

    private fun loadMoreSubscribers() = intent {
        loadSubscribers(reset = false)
    }

    private fun toggleFollow(targetUserId: Int) = intent {
        if (state.followInProgressIds.contains(targetUserId)) return@intent

        val currentUser = state.followers.find { it.id == targetUserId }
            ?: state.following.find { it.id == targetUserId }
            ?: state.subscribers.find { it.id == targetUserId }
            ?: return@intent
        val shouldFollow = !currentUser.isFollowing

        // 버튼은 바로 바꾸고 실패하면 되돌림
        reduce {
            state.withFollowing(targetUserId, shouldFollow)
                .withMyFollowingCount(shouldFollow)
                .copy(followInProgressIds = state.followInProgressIds + targetUserId)
        }

        toggleAuthorFollowUseCase(targetUserId, shouldFollow)
            .onSuccess {
                reduce { state.copy(followInProgressIds = state.followInProgressIds - targetUserId) }
            }
            .onFailure { error ->
                reduce {
                    state.withFollowing(targetUserId, !shouldFollow).withMyFollowingCount(!shouldFollow).copy(
                        followInProgressIds = state.followInProgressIds - targetUserId,
                        snackbarState = SnackbarState(error.message ?: "팔로우 상태를 변경할 수 없습니다")
                    )
                }
            }
    }

    private fun showUnfollowConfirmDialog(user: UserSummary) = intent {
        reduce {
            state.copy(
                showUnfollowConfirmDialog = true,
                unfollowTargetUser = user
            )
        }
    }

    private fun dismissUnfollowConfirmDialog() = intent {
        reduce {
            state.copy(
                showUnfollowConfirmDialog = false,
                unfollowTargetUser = null
            )
        }
    }

    private fun confirmUnfollow() = intent {
        val targetUser = state.unfollowTargetUser ?: return@intent
        val targetUserId = targetUser.id

        reduce {
            state.withFollowing(targetUserId, false).copy(
                showUnfollowConfirmDialog = false,
                unfollowTargetUser = null,
                followInProgressIds = state.followInProgressIds + targetUserId
            )
        }

        toggleAuthorFollowUseCase(targetUserId, shouldFollow = false)
            .onSuccess {
                reduce {
                    state.copy(
                        followingCount = (state.followingCount - 1).coerceAtLeast(0),
                        followInProgressIds = state.followInProgressIds - targetUserId,
                        snackbarState = SnackbarState("팔로우를 취소했습니다")
                    )
                }
            }
            .onFailure { error ->
                reduce {
                    state.withFollowing(targetUserId, true).copy(
                        followInProgressIds = state.followInProgressIds - targetUserId,
                        snackbarState = SnackbarState(error.message ?: "팔로우를 취소할 수 없습니다")
                    )
                }
            }
    }

    private fun navigateToUserProfile(targetUserId: Int) = intent {
        postSideEffect(FollowListSideEffect.NavigateToUserProfile(targetUserId))
    }

    private fun navigateToMessage(targetUserId: Int) = intent {
        val user = (state.followers + state.following + state.subscribers)
            .firstOrNull { it.id == targetUserId }
        postSideEffect(
            FollowListSideEffect.NavigateToNewChat(
                targetUserId = targetUserId,
                username = user?.username ?: "",
                displayName = user?.displayName ?: "",
                avatarUrl = user?.smallAvatarUrl ?: "",
                role = user?.role ?: "USER"
            )
        )
    }

    private fun retry() = intent {
        when (state.selectedTab) {
            FollowTab.FOLLOWERS -> loadFollowers(reset = true)
            FollowTab.FOLLOWING -> loadFollowing(reset = true)
            FollowTab.SUBSCRIBERS -> loadSubscribers(reset = true)
        }
    }

    private fun dismissSnackbar() = intent {
        reduce { state.copy(snackbarState = null) }
    }
}
