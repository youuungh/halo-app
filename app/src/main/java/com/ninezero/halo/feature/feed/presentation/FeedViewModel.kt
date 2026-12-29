package com.ninezero.halo.feature.feed.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.core.util.AppReturnMonitor
import com.ninezero.halo.core.util.ListGeneration
import com.ninezero.halo.feature.auth.domain.usecase.GetCurrentUserIdUseCase
import com.ninezero.halo.feature.explore.domain.usecase.GetPopularCreatorsUseCase
import com.ninezero.halo.feature.feed.domain.delegate.PostMutationDelegate
import com.ninezero.halo.feature.feed.domain.delegate.PostShareDelegate
import com.ninezero.halo.feature.feed.domain.event.SubscriptionEventBus
import com.ninezero.halo.feature.feed.domain.model.CachedPostsTracker
import com.ninezero.halo.feature.feed.domain.model.Post
import com.ninezero.halo.feature.feed.domain.model.PostUploadEvent
import com.ninezero.halo.feature.feed.domain.model.syncWithCache
import com.ninezero.halo.feature.feed.domain.repository.PendingPostRepository
import com.ninezero.halo.feature.feed.domain.repository.PostUploadEventRepository
import com.ninezero.halo.feature.feed.domain.usecase.DeletePostUseCase
import com.ninezero.halo.feature.feed.domain.usecase.GetHomeFeedUseCase
import com.ninezero.halo.feature.feed.domain.usecase.ObserveCachedPostsUseCase
import com.ninezero.halo.feature.feed.domain.usecase.TogglePinPostUseCase
import com.ninezero.halo.feature.profile.domain.usecase.ObserveMyProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

private const val PAGE_SIZE = 10
private const val NEW_POSTS_CHECK_MILLIS = 5 * 60 * 1000L

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val getHomeFeedUseCase: GetHomeFeedUseCase,
    private val getPopularCreatorsUseCase: GetPopularCreatorsUseCase,
    private val observeCachedPostsUseCase: ObserveCachedPostsUseCase,
    private val postMutationDelegate: PostMutationDelegate,
    private val postShareDelegate: PostShareDelegate,
    private val deletePostUseCase: DeletePostUseCase,
    private val togglePinPostUseCase: TogglePinPostUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val observeMyProfileUseCase: ObserveMyProfileUseCase,
    private val subscriptionEventBus: SubscriptionEventBus,
    private val pendingPostRepository: PendingPostRepository,
    private val postUploadEventRepository: PostUploadEventRepository,
    private val appReturnMonitor: AppReturnMonitor
) : ViewModel(), OrbitContainerHost<FeedState, FeedState, FeedSideEffect> {

    private val cachedPostsTracker = CachedPostsTracker()

    override val container: OrbitContainer<FeedState, FeedState, FeedSideEffect> =
        orbitContainer(FeedState(isLoading = true))

    private val listGeneration = ListGeneration()  // 새로고침 전에 보낸 더보기 응답 무시용

    init {
        observeCachedPosts()
        observeSubscriptionEvents()
        loadCurrentUser()
        observeMyProfile()
        loadRecommendedCreators()
        loadFeed()
        observeUploadResults()
        observeAppReturn()
    }

    private fun observeSubscriptionEvents() {
        subscriptionEventBus.events
            .onEach { refreshFeed() }
            .launchIn(viewModelScope)
    }

    private fun observeCachedPosts() {
        observeCachedPostsUseCase()
            .onEach { cachedPosts ->
                // 동시에 바뀌어도 빠지지 않게 reduce 안에서 반영
                val [cachedPostsMap, previousCachedIds] = cachedPostsTracker.track(cachedPosts)
                intent {
                    reduce {
                        state.copy(
                            posts = state.posts.syncWithCache(cachedPostsMap, previousCachedIds),
                            newPosts = state.newPosts?.let {
                                it.copy(items = it.items.syncWithCache(cachedPostsMap, previousCachedIds))
                            },
                            selectedPost = state.selectedPost?.syncWithCache(cachedPostsMap, previousCachedIds)
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun loadCurrentUser() = intent {
        val userId = getCurrentUserIdUseCase()
        reduce { state.copy(currentUserId = userId) }
        userId?.let { observePendingPosts(it) }
    }

    private fun observeMyProfile() {
        observeMyProfileUseCase()
            .filterNotNull()
            .onEach { profile ->
                intent { reduce { state.copy(isCurrentUserCreator = profile.isCreator) } }
            }
            .launchIn(viewModelScope)
    }

    private fun observePendingPosts(authorId: Int) {
        pendingPostRepository.getPendingPostsByAuthor(authorId)
            .onEach { pendingPosts ->
                intent { reduce { state.copy(pendingPosts = pendingPosts) } }
            }
            .launchIn(viewModelScope)
    }

    private fun observeUploadResults() {
        postUploadEventRepository.uploadEvents
            .onEach { event ->
                // 커뮤니티 글은 피드에 나오지 않음
                if (event is PostUploadEvent.Success && event.creatorId == null) {
                    mergeFirstPageSilently()
                }
            }
            .launchIn(viewModelScope)
    }

    // 첫 페이지만 새로 받아 합침, 스크롤 위치 유지
    private fun mergeFirstPageSilently() = intent {
        getHomeFeedUseCase(limit = PAGE_SIZE)
            .onSuccess { result ->
                reduce {
                    state.copy(
                        posts = (result.items + state.posts).distinctBy { it.id },
                        newPosts = null
                    )
                }
            }
    }

    private fun observeAppReturn() {
        appReturnMonitor.awayMillis
            .filter { it >= NEW_POSTS_CHECK_MILLIS }
            .onEach { checkNewPosts() }
            .launchIn(viewModelScope)
    }

    private fun checkNewPosts() = intent {
        if (state.posts.isEmpty()) return@intent

        val generation = listGeneration.current()
        getHomeFeedUseCase(limit = PAGE_SIZE)
            .onSuccess { result ->
                if (listGeneration.current() != generation) return@intent
                reduce {
                    val checked = state.copy(newPosts = result)
                    if (checked.newPostAuthors.isEmpty()) state.copy(newPosts = null) else checked
                }
            }
    }

    private fun showNewPosts() = intent {
        val newPosts = state.newPosts ?: return@intent
        listGeneration.next()
        reduce {
            state.copy(
                posts = newPosts.items,
                nextCursor = newPosts.nextCursor,
                hasMore = newPosts.nextCursor != null,
                newPosts = null
            )
        }
    }

    fun onIntent(intent: FeedIntent) {
        when (intent) {
            is FeedIntent.LoadFeed -> {
                loadRecommendedCreators()
                loadFeed()
            }
            is FeedIntent.RefreshFeed -> refreshFeed()
            is FeedIntent.LoadMorePosts -> loadMorePosts()
            is FeedIntent.ShowNewPosts -> showNewPosts()
            is FeedIntent.LikePost -> likePost(intent.postId)
            is FeedIntent.UnlikePost -> unlikePost(intent.postId)
            is FeedIntent.BookmarkPost -> bookmarkPost(intent.postId)
            is FeedIntent.HidePost -> hidePost(intent.postId)
            is FeedIntent.BlockUser -> blockUser(intent.userId)
            is FeedIntent.FollowUser -> followUser(intent.userId)
            is FeedIntent.UnfollowUser -> unfollowUser(intent.userId)
            is FeedIntent.ShowPostOptions -> showPostOptions(intent.post)
            is FeedIntent.DismissPostOptions -> dismissPostOptions()
            is FeedIntent.EditPost -> editPost()
            is FeedIntent.DeletePost -> deletePost()
            is FeedIntent.PinPost -> pinPost()
            is FeedIntent.SharePost -> sharePost(intent.postId)
            is FeedIntent.DismissShareSheet -> dismissShareSheet()
            is FeedIntent.ShareCompleted -> shareCompleted(intent.sharedRoomIds, intent.recipientCount)
            is FeedIntent.NavigateToPostDetail -> navigateToPostDetail(intent.postId)
            is FeedIntent.NavigateToUserProfile -> navigateToUserProfile(intent.userId)
            is FeedIntent.NavigateToCreatorProfile -> navigateToCreatorProfile(intent.creatorId)
            is FeedIntent.SnackbarDismissed -> dismissSnackbar()
        }
    }

    private fun dismissSnackbar() = intent {
        reduce { state.copy(snackbarState = null) }
    }

    private fun loadRecommendedCreators() = intent {
        reduce { state.copy(isCreatorsLoading = true) }

        getPopularCreatorsUseCase(limit = 10)
            .onSuccess { creators ->
                reduce {
                    state.copy(
                        isCreatorsLoading = false,
                        recommendedCreators = creators
                    )
                }
            }
            .onFailure {
                reduce { state.copy(isCreatorsLoading = false) }
            }
    }

    private fun loadFeed() = intent {
        reduce { state.copy(isLoading = true, error = null) }

        getHomeFeedUseCase(limit = PAGE_SIZE)
            .onSuccess { result ->
                listGeneration.next()
                reduce {
                    state.copy(
                        isLoading = false,
                        posts = result.items,
                        nextCursor = result.nextCursor,
                        hasMore = result.nextCursor != null,
                        newPosts = null,
                        error = null
                    )
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        isLoading = false,
                        error = error.message ?: "알 수 없는 오류가 발생했습니다",
                        snackbarState = SnackbarState("피드를 불러올 수 없습니다", isSystem = true)
                    )
                }
            }
    }

    private fun refreshFeed() = intent {
        reduce { state.copy(isRefreshing = true) }

        val [creatorsResult, feedResult] = coroutineScope {
            val creators = async { getPopularCreatorsUseCase(limit = 10) }
            val feed = async { getHomeFeedUseCase(limit = PAGE_SIZE) }
            creators.await() to feed.await()
        }

        creatorsResult
            .onSuccess { creators ->
                reduce { state.copy(recommendedCreators = creators) }
            }

        feedResult
            .onSuccess { result ->
                listGeneration.next()
                reduce {
                    state.copy(
                        isRefreshing = false,
                        posts = result.items,
                        nextCursor = result.nextCursor,
                        hasMore = result.nextCursor != null,
                        newPosts = null,
                        error = null
                    )
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        isRefreshing = false,
                        snackbarState = SnackbarState("피드 새로고침에 실패했습니다", isSystem = true)
                    )
                }
            }
    }

    private fun loadMorePosts() = intent {
        if (state.isLoading || !state.hasMore) return@intent

        val cursor = state.nextCursor
        val generation = listGeneration.current()
        reduce { state.copy(isLoading = true) }

        getHomeFeedUseCase(cursor = cursor, limit = PAGE_SIZE)
            .onSuccess { result ->
                if (listGeneration.current() != generation) {
                    reduce { state.copy(isLoading = false) }
                    return@intent
                }
                reduce {
                    state.copy(
                        isLoading = false,
                        posts = (state.posts + result.items).distinctBy { it.id },
                        nextCursor = result.nextCursor,
                        hasMore = result.nextCursor != null
                    )
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        isLoading = false,
                        snackbarState = SnackbarState("더 불러오지 못했습니다")
                    )
                }
            }
    }

    private fun likePost(postId: Int) = intent {
        postMutationDelegate.togglePostLike(postId, shouldLike = true)
            ?.onFailure { reduce { state.copy(snackbarState = SnackbarState("좋아요에 실패했습니다")) } }
    }

    private fun unlikePost(postId: Int) = intent {
        postMutationDelegate.togglePostLike(postId, shouldLike = false)
            ?.onFailure { reduce { state.copy(snackbarState = SnackbarState("좋아요 취소에 실패했습니다")) } }
    }

    private fun bookmarkPost(postId: Int) = intent {
        val targetPost = state.posts.find { it.id == postId }
        val shouldBookmark = targetPost?.isBookmarked != true

        reduce {
            state.copy(
                snackbarState = SnackbarState(if (shouldBookmark) "저장됨" else "저장 취소됨")
            )
        }

        postMutationDelegate.togglePostBookmark(postId, shouldBookmark)
            ?.onFailure { reduce { state.copy(snackbarState = SnackbarState("저장에 실패했습니다")) } }
    }

    private fun navigateToPostDetail(postId: Int) = intent {
        postSideEffect(FeedSideEffect.NavigateToPostDetail(postId))
    }

    private fun navigateToUserProfile(userId: Int) = intent {
        postSideEffect(FeedSideEffect.NavigateToUserProfile(userId))
    }

    private fun navigateToCreatorProfile(creatorId: Int) = intent {
        postSideEffect(FeedSideEffect.NavigateToCreatorProfile(creatorId))
    }

    private fun showPostOptions(post: Post) = intent {
        reduce {
            state.copy(
                selectedPost = post,
                showPostOptionsSheet = true
            )
        }
    }

    private fun dismissPostOptions() = intent {
        reduce {
            state.copy(
                selectedPost = null,
                showPostOptionsSheet = false
            )
        }
    }

    private fun editPost() = intent {
        val postId = state.selectedPost?.id ?: return@intent
        reduce {
            state.copy(
                selectedPost = null,
                showPostOptionsSheet = false
            )
        }
        postSideEffect(FeedSideEffect.NavigateToEditPost(postId))
    }

    private fun deletePost() = intent {
        val postId = state.selectedPost?.id ?: return@intent
        reduce {
            state.copy(
                selectedPost = null,
                showPostOptionsSheet = false
            )
        }

        deletePostUseCase(postId)
            .onSuccess {
                reduce {
                    state.copy(
                        posts = state.posts.filter { it.id != postId },
                        snackbarState = SnackbarState("포스트가 삭제되었습니다")
                    )
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(snackbarState = SnackbarState(error.message ?: "삭제에 실패했습니다"))
                }
            }
    }

    private fun pinPost() = intent {
        val post = state.selectedPost ?: return@intent
        val shouldPin = !post.isPinned
        reduce {
            state.copy(
                showPostOptionsSheet = false,
                selectedPost = null,
                snackbarState = SnackbarState(if (shouldPin) "고정됨" else "고정 해제됨")
            )
        }

        togglePinPostUseCase(post.id, shouldPin)
            .onFailure { error ->
                reduce {
                    state.copy(
                        snackbarState = SnackbarState(error.message ?: "고정 처리에 실패했습니다")
                    )
                }
            }
    }

    private fun hidePost(postId: Int) = intent {
        reduce {
            state.copy(
                selectedPost = null,
                showPostOptionsSheet = false
            )
        }

        postMutationDelegate.hidePost(postId)
            .onSuccess { isHidden ->
                if (isHidden) {
                    reduce {
                        state.copy(
                            posts = state.posts.filter { it.id != postId },
                            snackbarState = SnackbarState("관심없음 처리되었습니다")
                        )
                    }
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(snackbarState = SnackbarState(error.message ?: "처리에 실패했습니다"))
                }
            }
    }

    private fun blockUser(userId: Int) = intent {
        reduce {
            state.copy(
                selectedPost = null,
                showPostOptionsSheet = false
            )
        }

        postMutationDelegate.blockUser(userId)
            .onSuccess { isBlocked ->
                if (isBlocked) {
                    reduce {
                        state.copy(
                            posts = state.posts.filter { it.author.id != userId },
                            snackbarState = SnackbarState("사용자를 차단했습니다")
                        )
                    }
                } else {
                    reduce {
                        state.copy(snackbarState = SnackbarState("차단 해제되었습니다"))
                    }
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(snackbarState = SnackbarState(error.message ?: "차단에 실패했습니다"))
                }
            }
    }

    private fun followUser(userId: Int) = intent {
        postMutationDelegate.toggleAuthorFollow(userId, shouldFollow = true)
            ?.onFailure { reduce { state.copy(snackbarState = SnackbarState("팔로우에 실패했습니다")) } }
    }

    private fun unfollowUser(userId: Int) = intent {
        postMutationDelegate.toggleAuthorFollow(userId, shouldFollow = false)
            ?.onFailure { reduce { state.copy(snackbarState = SnackbarState("팔로우 취소에 실패했습니다")) } }
    }

    private fun sharePost(postId: Int) = intent {
        reduce { state.copy(showShareSheet = true, sharePostId = postId) }
    }

    private fun dismissShareSheet() = intent {
        reduce { state.copy(showShareSheet = false, sharePostId = null) }
    }

    private fun shareCompleted(sharedRoomIds: List<Int>, recipientCount: Int) = intent {
        val result = postShareDelegate.complete(state.sharePostId, sharedRoomIds, recipientCount)
        reduce {
            state.copy(
                showShareSheet = false,
                sharePostId = null,
                snackbarState = SnackbarState(result.message, actionLabel = result.actionLabel),
                navigateRoomId = result.navigateRoomId
            )
        }
    }
}
