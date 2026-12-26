package com.ninezero.halo.feature.feed.presentation.liked_posts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.core.util.ListGeneration
import com.ninezero.halo.feature.auth.domain.usecase.GetCurrentUserIdUseCase
import com.ninezero.halo.feature.feed.domain.delegate.PostMutationDelegate
import com.ninezero.halo.feature.feed.domain.delegate.PostShareDelegate
import com.ninezero.halo.feature.feed.domain.model.Comment
import com.ninezero.halo.feature.feed.domain.model.LikeTargetType
import com.ninezero.halo.feature.feed.domain.model.LikedItem
import com.ninezero.halo.feature.feed.domain.model.Post
import com.ninezero.halo.feature.feed.domain.repository.CommentRepository
import com.ninezero.halo.feature.feed.domain.repository.LikeRepository
import com.ninezero.halo.feature.feed.domain.repository.PostRepository
import com.ninezero.halo.feature.feed.domain.usecase.CacheCommentsUseCase
import com.ninezero.halo.feature.feed.domain.usecase.DeleteCommentUseCase
import com.ninezero.halo.feature.feed.domain.usecase.DeletePostUseCase
import com.ninezero.halo.feature.feed.domain.usecase.TogglePinPostUseCase
import com.ninezero.halo.feature.profile.domain.usecase.GetCachedMyProfileUseCase
import com.ninezero.halo.feature.profile.domain.usecase.GetMyProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

private const val PAGE_SIZE = 10

@HiltViewModel
class LikedPostsViewModel @Inject constructor(
    private val likeRepository: LikeRepository,
    private val postRepository: PostRepository,
    private val commentRepository: CommentRepository,
    private val postMutationDelegate: PostMutationDelegate,
    private val postShareDelegate: PostShareDelegate,
    private val deletePostUseCase: DeletePostUseCase,
    private val deleteCommentUseCase: DeleteCommentUseCase,
    private val togglePinPostUseCase: TogglePinPostUseCase,
    private val cacheCommentsUseCase: CacheCommentsUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val getCachedMyProfileUseCase: GetCachedMyProfileUseCase,
    private val getMyProfileUseCase: GetMyProfileUseCase
) : ViewModel(), OrbitContainerHost<LikedPostsState, LikedPostsState, LikedPostsSideEffect> {

    override val container: OrbitContainer<LikedPostsState, LikedPostsState, LikedPostsSideEffect> =
        orbitContainer(LikedPostsState(isLoading = true))

    private val listGeneration = ListGeneration()  // 새로고침 전에 보낸 더보기 응답 무시용

    // init에서 쓰므로 그보다 먼저 선언
    private var cachedPostIds: Set<Int> = emptySet()
    private var cachedCommentIds: Set<Int> = emptySet()

    init {
        observeCache()
        loadCurrentUser()
        loadItems()
    }

    private fun observeCache() {
        combine(
            postRepository.observeCachedPosts(),
            commentRepository.observeCachedComments()
        ) { posts, comments ->
            posts.associateBy { it.id } to comments
        }.onEach { [postsById, commentsById] ->
            // 다른 화면에서 삭제된 글은 목록에서도 제거
            val previousPostIds = cachedPostIds
            val previousCommentIds = cachedCommentIds
            cachedPostIds = postsById.keys
            cachedCommentIds = commentsById.keys
            intent {
                reduce {
                    state.syncWithCache(
                        postsById = postsById,
                        commentsById = commentsById,
                        previousPostIds = previousPostIds,
                        previousCommentIds = previousCommentIds
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    fun onIntent(intent: LikedPostsIntent) {
        when (intent) {
            // 데이터 로딩
            is LikedPostsIntent.LoadItems -> loadItems()
            is LikedPostsIntent.RefreshItems -> refreshItems()
            is LikedPostsIntent.LoadMoreItems -> loadMoreItems()
            is LikedPostsIntent.SelectTab -> selectTab(intent.tabIndex)
            // 포스트 상호작용
            is LikedPostsIntent.LikePost -> likePost(intent.postId)
            is LikedPostsIntent.UnlikePost -> unlikePost(intent.postId)
            is LikedPostsIntent.BookmarkPost -> bookmarkPost(intent.postId)
            is LikedPostsIntent.BlockUser -> blockUser(intent.userId)
            is LikedPostsIntent.FollowUser -> followUser(intent.userId)
            is LikedPostsIntent.UnfollowUser -> unfollowUser(intent.userId)
            // 포스트 옵션 시트
            is LikedPostsIntent.ShowPostOptions -> showPostOptions(intent.post)
            is LikedPostsIntent.DismissPostOptions -> dismissPostOptions()
            is LikedPostsIntent.EditPost -> editPost()
            is LikedPostsIntent.DeletePost -> deletePost()
            is LikedPostsIntent.PinPost -> pinPost()
            // 댓글 상호작용
            is LikedPostsIntent.LikeComment -> likeComment(intent.commentId)
            is LikedPostsIntent.UnlikeComment -> unlikeComment(intent.commentId)
            // 댓글 옵션 시트
            is LikedPostsIntent.ShowCommentOptions -> showCommentOptions(intent.comment)
            is LikedPostsIntent.DismissCommentOptions -> dismissCommentOptions()
            is LikedPostsIntent.DeleteComment -> deleteComment()
            is LikedPostsIntent.BookmarkComment -> bookmarkComment()
            is LikedPostsIntent.BlockCommentAuthor -> blockUser(intent.userId)
            // 공유
            is LikedPostsIntent.SharePost -> sharePost(intent.postId)
            is LikedPostsIntent.DismissShareSheet -> dismissShareSheet()
            is LikedPostsIntent.ShareCompleted -> shareCompleted(intent.sharedRoomIds, intent.recipientCount)
            // 내비게이션
            is LikedPostsIntent.NavigateToPostDetail -> navigateToPostDetail(intent.postId)
            is LikedPostsIntent.NavigateToCommentDetail -> navigateToCommentDetail(intent.commentId)
            is LikedPostsIntent.NavigateToUserProfile -> navigateToUserProfile(intent.userId)
            // 스낵바
            is LikedPostsIntent.SnackbarDismissed -> dismissSnackbar()
        }
    }

    private fun loadCurrentUser() = intent {
        val userId = getCurrentUserIdUseCase()
        reduce { state.copy(currentUserId = userId) }

        val profile = getCachedMyProfileUseCase() ?: getMyProfileUseCase().getOrNull()
        reduce { state.copy(isCurrentUserCreator = profile?.isCreator == true) }
    }

    // 데이터 로딩

    private fun loadItems() = intent {
        reduce { state.copy(isLoading = true, error = null) }

        val tab = state.selectedTab
        val targetType = tabFilterValue(tab)
        likeRepository.getMyLikedItems(targetType, limit = PAGE_SIZE)
            .onSuccess { (items, nextCursor) ->
                if (state.selectedTab != tab) return@intent
                listGeneration.next()
                cacheLoadedItems(items)
                // 받은 항목이 모두 걸러졌으면 다음 페이지까지 로딩 유지
                val chain = items.isEmpty() && nextCursor != null
                reduce {
                    state.copy(
                        items = bindItems(items),
                        isLoading = chain,
                        nextCursor = nextCursor,
                        hasMore = nextCursor != null
                    )
                }
                if (chain) loadMoreItems(chained = true)
            }
            .onFailure { error ->
                if (state.selectedTab != tab) return@intent
                reduce {
                    state.copy(
                        isLoading = false,
                        error = error.message ?: "좋아요 목록을 불러올 수 없습니다"
                    )
                }
            }
    }

    private fun refreshItems() = intent {
        reduce { state.copy(isRefreshing = true, error = null) }

        val tab = state.selectedTab
        val targetType = tabFilterValue(tab)
        likeRepository.getMyLikedItems(targetType, limit = PAGE_SIZE)
            .onSuccess { (items, nextCursor) ->
                if (state.selectedTab != tab) {
                    reduce { state.copy(isRefreshing = false) }
                    return@intent
                }
                listGeneration.next()
                cacheLoadedItems(items)
                val chain = items.isEmpty() && nextCursor != null
                reduce {
                    state.copy(
                        items = bindItems(items),
                        isRefreshing = false,
                        isLoading = chain,
                        nextCursor = nextCursor,
                        hasMore = nextCursor != null
                    )
                }
                if (chain) loadMoreItems(chained = true)
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        isRefreshing = false,
                        snackbarState = SnackbarState(error.message ?: "새로고침에 실패했습니다", isSystem = true)
                    )
                }
            }
    }

    // chained = 모두 걸러진 페이지에 이어서 받는 요청, 로딩 중에도 진행
    private fun loadMoreItems(chained: Boolean = false): Job = intent {
        if ((state.isLoading && !chained) || !state.hasMore) return@intent

        reduce { state.copy(isLoading = true) }

        val tab = state.selectedTab
        val targetType = tabFilterValue(tab)
        val generation = listGeneration.current()
        val cursor = state.nextCursor
        likeRepository.getMyLikedItems(targetType, cursor = cursor, limit = PAGE_SIZE)
            .onSuccess { [newItems, nextCursor] ->
                if (state.selectedTab != tab) return@intent
                if (listGeneration.current() != generation) {
                    // 목록 수가 같으면 자동으로 더 불러오지 않아 직접 요청
                    if (!state.isLoading && state.items.isNotEmpty()) loadMoreItems()
                    return@intent
                }
                cacheLoadedItems(newItems)
                // 받은 항목이 없으면 다음 페이지까지 이어서 요청
                val chain = newItems.isEmpty() && nextCursor != null
                reduce {
                    state.copy(
                        items = bindItems((state.items + newItems).distinctBy { it.targetType to it.targetId }),
                        isLoading = chain,
                        nextCursor = nextCursor,
                        hasMore = nextCursor != null
                    )
                }
                if (chain) loadMoreItems(chained = true)
            }
            .onFailure { error ->
                if (state.selectedTab != tab || listGeneration.current() != generation) return@intent
                reduce {
                    state.copy(
                        isLoading = false,
                        snackbarState = SnackbarState(error.message ?: "더 불러오지 못했습니다")
                    )
                }
            }
    }

    private fun selectTab(tabIndex: Int) = intent {
        if (state.selectedTab == tabIndex) return@intent
        listGeneration.next()  // 이전 탭의 더보기 응답 무시
        reduce { state.copy(selectedTab = tabIndex, items = emptyList(), nextCursor = null, hasMore = true) }
        loadItems()
    }

    // 포스트 상호작용

    private fun likePost(postId: Int) = intent {
        postMutationDelegate.togglePostLike(postId, shouldLike = true)
            ?.onFailure {
                reduce { state.copy(snackbarState = SnackbarState("좋아요에 실패했습니다")) }
            }
    }

    private fun unlikePost(postId: Int) = intent {
        val index = state.items.indexOfFirst { it.targetType == LikeTargetType.POST && it.targetId == postId }
        val removed = state.items.getOrNull(index)
        postMutationDelegate.togglePostLike(postId, shouldLike = false)
            ?.onSuccess {
                // 좋아요를 취소하면 목록에서 제거
                reduce {
                    state.copy(
                        items = state.items.filter {
                            !(it.targetType == LikeTargetType.POST && it.targetId == postId)
                        }
                    )
                }
            }
            ?.onFailure {
                reduce {
                    state.copy(
                        items = state.items.restoredIfMissing(index, removed),
                        snackbarState = SnackbarState("좋아요 취소에 실패했습니다")
                    )
                }
            }
    }

    private fun bookmarkPost(postId: Int) = intent {
        val targetItem = state.items.find {
            it.targetType == LikeTargetType.POST && it.targetId == postId
        }
        val shouldBookmark = targetItem?.post?.isBookmarked != true

        postMutationDelegate.togglePostBookmark(postId, shouldBookmark)
            ?.onSuccess {
                reduce {
                    state.copy(
                        snackbarState = SnackbarState(if (shouldBookmark) "저장됨" else "저장 취소됨")
                    )
                }
            }
            ?.onFailure {
                reduce { state.copy(snackbarState = SnackbarState("저장에 실패했습니다")) }
            }
    }

    // 포스트 옵션

    private fun showPostOptions(post: Post) = intent {
        reduce { state.copy(selectedPost = postRepository.getCachedPost(post.id) ?: post, showPostOptionsSheet = true) }
    }

    private fun dismissPostOptions() = intent {
        reduce { state.copy(selectedPost = null, showPostOptionsSheet = false) }
    }

    private fun editPost() = intent {
        val postId = state.selectedPost?.id ?: return@intent
        reduce { state.copy(selectedPost = null, showPostOptionsSheet = false) }
        postSideEffect(LikedPostsSideEffect.NavigateToEditPost(postId))
    }

    private fun deletePost() = intent {
        val postId = state.selectedPost?.id ?: return@intent
        reduce { state.copy(selectedPost = null, showPostOptionsSheet = false) }

        deletePostUseCase(postId)
            .onSuccess {
                reduce {
                    state.copy(
                        items = state.items.filter {
                            !(it.targetType == LikeTargetType.POST && it.targetId == postId)
                        },
                        snackbarState = SnackbarState("포스트가 삭제되었습니다")
                    )
                }
            }
            .onFailure { error ->
                reduce { state.copy(snackbarState = SnackbarState(error.message ?: "삭제에 실패했습니다")) }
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
                reduce { state.copy(snackbarState = SnackbarState(error.message ?: "고정 처리에 실패했습니다")) }
            }
    }

    private fun blockUser(userId: Int) = intent {
        reduce {
            state.copy(
                selectedPost = null,
                showPostOptionsSheet = false,
                selectedComment = null,
                showCommentOptionsSheet = false
            )
        }

        postMutationDelegate.blockUser(userId)
            .onSuccess { isBlocked ->
                if (isBlocked) {
                    reduce {
                        state.copy(
                            items = state.items.filter {
                                val authorId = when (it.targetType) {
                                    LikeTargetType.POST -> it.post?.author?.id
                                    LikeTargetType.COMMENT -> it.comment?.author?.id
                                }
                                authorId != userId
                            },
                            snackbarState = SnackbarState("사용자를 차단했습니다")
                        )
                    }
                } else {
                    reduce { state.copy(snackbarState = SnackbarState("차단 해제되었습니다")) }
                }
            }
            .onFailure { error ->
                reduce { state.copy(snackbarState = SnackbarState(error.message ?: "차단에 실패했습니다")) }
            }
    }

    // 팔로우

    private fun followUser(userId: Int) = intent {
        postMutationDelegate.toggleAuthorFollow(userId, shouldFollow = true)
            ?.onFailure { reduce { state.copy(snackbarState = SnackbarState("팔로우에 실패했습니다")) } }
    }

    private fun unfollowUser(userId: Int) = intent {
        postMutationDelegate.toggleAuthorFollow(userId, shouldFollow = false)
            ?.onFailure { reduce { state.copy(snackbarState = SnackbarState("팔로우 취소에 실패했습니다")) } }
    }

    // 댓글 상호작용

    private fun likeComment(commentId: Int) = intent {
        postMutationDelegate.toggleCommentLike(commentId, shouldLike = true)
            ?.onFailure {
                reduce { state.copy(snackbarState = SnackbarState("좋아요에 실패했습니다")) }
            }
    }

    private fun unlikeComment(commentId: Int) = intent {
        val index = state.items.indexOfFirst { it.targetType == LikeTargetType.COMMENT && it.targetId == commentId }
        val removed = state.items.getOrNull(index)
        postMutationDelegate.toggleCommentLike(commentId, shouldLike = false)
            ?.onSuccess {
                // 좋아요를 취소하면 목록에서 제거
                reduce {
                    state.copy(
                        items = state.items.filter {
                            !(it.targetType == LikeTargetType.COMMENT && it.targetId == commentId)
                        }
                    )
                }
            }
            ?.onFailure {
                reduce {
                    state.copy(
                        items = state.items.restoredIfMissing(index, removed),
                        snackbarState = SnackbarState("좋아요 취소에 실패했습니다")
                    )
                }
            }
    }

    // 댓글 옵션

    private fun showCommentOptions(comment: Comment) = intent {
        reduce {
            state.copy(
                selectedComment = commentRepository.getCachedComment(comment.id) ?: comment,
                showCommentOptionsSheet = true
            )
        }
    }

    private fun dismissCommentOptions() = intent {
        reduce { state.copy(selectedComment = null, showCommentOptionsSheet = false) }
    }

    private fun deleteComment() = intent {
        val commentId = state.selectedComment?.id ?: return@intent
        reduce { state.copy(selectedComment = null, showCommentOptionsSheet = false) }

        deleteCommentUseCase(commentId)
            .onSuccess {
                reduce {
                    state.copy(
                        items = state.items.filter {
                            !(it.targetType == LikeTargetType.COMMENT && it.targetId == commentId)
                        },
                        snackbarState = SnackbarState("댓글이 삭제되었습니다")
                    )
                }
            }
            .onFailure { error ->
                reduce { state.copy(snackbarState = SnackbarState(error.message ?: "삭제에 실패했습니다")) }
            }
    }

    private fun bookmarkComment() = intent {
        val comment = state.selectedComment ?: return@intent
        val shouldBookmark = !comment.isBookmarked
        reduce { state.copy(selectedComment = null, showCommentOptionsSheet = false) }

        postMutationDelegate.toggleCommentBookmark(comment.id, shouldBookmark)
            ?.onSuccess {
                reduce {
                    state.copy(
                        items = state.items.map { item ->
                            if (item.targetType == LikeTargetType.COMMENT && item.targetId == comment.id) {
                                item.copy(comment = item.comment?.copy(isBookmarked = shouldBookmark))
                            } else item
                        },
                        snackbarState = SnackbarState(if (shouldBookmark) "저장됨" else "저장 취소됨")
                    )
                }
            }
            ?.onFailure {
                reduce { state.copy(snackbarState = SnackbarState("저장에 실패했습니다")) }
            }
    }

    // 공유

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

    private fun navigateToPostDetail(postId: Int) = intent {
        postSideEffect(LikedPostsSideEffect.NavigateToPostDetail(postId))
    }

    private fun navigateToCommentDetail(commentId: Int) = intent {
        postSideEffect(LikedPostsSideEffect.NavigateToCommentDetail(commentId))
    }

    private fun navigateToUserProfile(userId: Int) = intent {
        postSideEffect(LikedPostsSideEffect.NavigateToUserProfile(userId))
    }

    private fun dismissSnackbar() = intent {
        reduce { state.copy(snackbarState = null, navigateRoomId = null) }
    }

    private fun tabFilterValue(tab: Int): String? {
        return when (tab) {
            0 -> null       // 전체
            1 -> "POST"
            2 -> "COMMENT"
            else -> null
        }
    }

    // 실패하면 지운 항목을 원래 자리에 되돌림
    private fun List<LikedItem>.restoredIfMissing(index: Int, item: LikedItem?): List<LikedItem> =
        if (item == null || any { it.targetType == item.targetType && it.targetId == item.targetId }) {
            this
        } else {
            toMutableList().apply { add(index.coerceIn(0, size), item) }
        }

    private fun cacheLoadedItems(items: List<LikedItem>) {
        postRepository.cachePosts(items.mapNotNull { it.post })
        cacheCommentsUseCase(items.mapNotNull { it.comment })
    }

    private fun bindItems(items: List<LikedItem>): List<LikedItem> {
        return items.mapNotNull(::bindItem)
    }

    private fun bindItem(item: LikedItem): LikedItem? {
        return when (item.targetType) {
            LikeTargetType.POST -> {
                val post = postRepository.getCachedPost(item.targetId) ?: item.post ?: return null
                if (!post.isLiked) null else item.copy(post = post)
            }

            LikeTargetType.COMMENT -> {
                val comment = commentRepository.getCachedComment(item.targetId) ?: item.comment ?: return null
                if (!comment.isLiked) null else item.copy(comment = comment)
            }
        }
    }

    private fun LikedPostsState.syncWithCache(
        postsById: Map<Int, Post>,
        commentsById: Map<Int, Comment>,
        previousPostIds: Set<Int>,
        previousCommentIds: Set<Int>
    ): LikedPostsState {
        val syncedItems = items.mapNotNull { item ->
            when (item.targetType) {
                LikeTargetType.POST -> {
                    if (item.targetId !in postsById && item.targetId in previousPostIds) return@mapNotNull null
                    val post = postsById[item.targetId] ?: item.post ?: return@mapNotNull null
                    if (!post.isLiked) null else item.copy(post = post)
                }

                LikeTargetType.COMMENT -> {
                    if (item.targetId !in commentsById && item.targetId in previousCommentIds) return@mapNotNull null
                    val comment = commentsById[item.targetId] ?: item.comment ?: return@mapNotNull null
                    if (!comment.isLiked) null else item.copy(comment = comment)
                }
            }
        }

        val syncedSelectedPost = selectedPost?.id?.let { postId ->
            postsById[postId] ?: syncedItems.firstOrNull {
                it.targetType == LikeTargetType.POST && it.targetId == postId
            }?.post
        }
        val syncedSelectedComment = selectedComment?.id?.let { commentId ->
            commentsById[commentId] ?: syncedItems.firstOrNull {
                it.targetType == LikeTargetType.COMMENT && it.targetId == commentId
            }?.comment
        }

        return copy(
            items = syncedItems,
            selectedPost = syncedSelectedPost,
            showPostOptionsSheet = showPostOptionsSheet && syncedSelectedPost != null,
            selectedComment = syncedSelectedComment,
            showCommentOptionsSheet = showCommentOptionsSheet && syncedSelectedComment != null
        )
    }
}
