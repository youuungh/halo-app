package com.ninezero.halo.feature.feed.presentation.reply

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ninezero.halo.core.media.MediaFileReader
import com.ninezero.halo.core.model.UserSummary
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.core.util.Constants.Content.MAX_COMMENT_CONTENT_LENGTH
import com.ninezero.halo.core.util.isValidSearchQuery
import com.ninezero.halo.feature.feed.domain.delegate.PostMutationDelegate
import com.ninezero.halo.feature.feed.domain.model.Author
import com.ninezero.halo.feature.feed.domain.repository.PendingCommentRepository
import com.ninezero.halo.feature.feed.domain.repository.PostRepository
import com.ninezero.halo.feature.feed.domain.usecase.GetCachedCommentUseCase
import com.ninezero.halo.feature.feed.domain.usecase.GetCachedPostUseCase
import com.ninezero.halo.feature.feed.domain.usecase.GetCommentThreadUseCase
import com.ninezero.halo.feature.feed.domain.usecase.GetParentChainUseCase
import com.ninezero.halo.feature.feed.presentation.checkMediaSelection
import com.ninezero.halo.feature.profile.domain.repository.ProfileRepository
import com.ninezero.halo.feature.profile.domain.usecase.GetCachedMyProfileUseCase
import com.ninezero.halo.feature.profile.domain.usecase.GetMyProfileUseCase
import com.ninezero.halo.feature.profile.domain.usecase.ObserveMyProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.blockingIntent
import org.orbitmvi.orbit.viewmodel.orbitContainer
import java.io.IOException
import javax.inject.Inject

private const val MENTION_SEARCH_DELAY_MILLIS = 300L
private const val MAX_COMMENT_MEDIA = 10
private const val MAX_COMMENT_MEDIA_SIZE = 10 * 1024 * 1024L  // 10MB

@HiltViewModel
class ReplyViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val postRepository: PostRepository,
    private val profileRepository: ProfileRepository,
    private val postMutationDelegate: PostMutationDelegate,
    private val pendingCommentRepository: PendingCommentRepository,
    private val getCachedPostUseCase: GetCachedPostUseCase,
    private val getCachedCommentUseCase: GetCachedCommentUseCase,
    private val getCommentThreadUseCase: GetCommentThreadUseCase,
    private val getParentChainUseCase: GetParentChainUseCase,
    private val getCachedMyProfileUseCase: GetCachedMyProfileUseCase,
    private val observeMyProfileUseCase: ObserveMyProfileUseCase,
    private val getMyProfileUseCase: GetMyProfileUseCase,
    private val mediaFileReader: MediaFileReader
) : ViewModel(), OrbitContainerHost<ReplyState, ReplyState, ReplySideEffect> {

    private val postId: Int = savedStateHandle.get<Int>("postId") ?: 0
    private val parentCommentId: Int? = savedStateHandle.get<Int>("parentCommentId")

    override val container: OrbitContainer<ReplyState, ReplyState, ReplySideEffect> = orbitContainer(
        ReplyState(
            post = if (parentCommentId == null) getCachedPostUseCase(postId) else null,
            parentComment = parentCommentId?.let { getCachedCommentUseCase(it) },
            isReplyToComment = parentCommentId != null,
            myProfile = getCachedMyProfileUseCase()
        )
    )

    private val mentionQueryFlow = MutableStateFlow<String?>(null)
    private var notFoundMention: String? = null

    init {
        when {
            parentCommentId == null -> loadPost()
            // 앱이 다시 시작돼 캐시가 비었으면 서버에서 받음
            container.stateFlow.value.parentComment == null -> loadParentComment(parentCommentId)
        }
        observeMyProfile()
        observeMentionQuery()
    }

    private fun observeMyProfile() {
        observeMyProfileUseCase()
            .filterNotNull()
            .onEach { profile ->
                intent { reduce { state.copy(myProfile = profile) } }
            }
            .launchIn(viewModelScope)
        if (container.stateFlow.value.myProfile == null) intent { getMyProfileUseCase() }
    }

    private fun observeMentionQuery() {
        viewModelScope.launch {
            mentionQueryFlow.collectLatest { query ->
                if (query == null || !query.isValidSearchQuery()) return@collectLatest
                delay(MENTION_SEARCH_DELAY_MILLIS)
                profileRepository.searchUsers(query)
                    .onSuccess { found ->
                        val users = (conversationUsers().filter { it.nameContains(query) } + found)
                            .filter { it.id != container.stateFlow.value.myProfile?.userId }
                            .distinctBy { it.id }
                        if (users.isEmpty()) notFoundMention = query
                        showMentionUsers(query, users)
                    }
                    .onFailure { showMentionUsers(query, emptyList()) }
            }
        }
    }

    private fun showMentionUsers(query: String, users: List<UserSummary>) = intent {
        if (mentionQueryFlow.value != query) return@intent
        reduce { state.copy(mentionUsers = users, isMentionLoading = false) }
    }

    private fun conversationUsers(): List<UserSummary> {
        val comments = parentCommentId?.let { getParentChainUseCase(it) }.orEmpty().asReversed()
        val authors = comments.filterNot { it.isDeleted || it.isBlocked }.map { it.author } +
                listOfNotNull(getCachedPostUseCase(postId)?.author)
        return authors
            .filter { !it.isDeleted && it.id != container.stateFlow.value.myProfile?.userId }
            .distinctBy { it.id }
            .map { it.toUserSummary() }
    }

    fun onIntent(intent: ReplyIntent) {
        when (intent) {
            is ReplyIntent.UpdateReplyContent -> updateReplyContent(intent.content)
            is ReplyIntent.SearchMention -> searchMention(intent.query)
            is ReplyIntent.AddMedia -> addMedia(intent.uris)
            is ReplyIntent.RemoveMedia -> removeMedia(intent.uri)
            is ReplyIntent.ClearAllMedia -> clearAllMedia()
            is ReplyIntent.SubmitReply -> submitReply()
            is ReplyIntent.NavigateBack -> navigateBack()
            is ReplyIntent.SnackbarDismissed -> dismissSnackbar()
            is ReplyIntent.ToggleAuthorFollow -> toggleAuthorFollow(intent.authorId, intent.shouldFollow)
        }
    }

    private fun toggleAuthorFollow(authorId: Int, shouldFollow: Boolean) = intent {
        reduce {
            state.copy(
                post = state.post?.takeIf { it.author.id == authorId }
                    ?.let { it.copy(author = it.author.copy(isFollowing = shouldFollow)) } ?: state.post,
                parentComment = state.parentComment?.takeIf { it.author.id == authorId }
                    ?.let { it.copy(author = it.author.copy(isFollowing = shouldFollow)) } ?: state.parentComment
            )
        }
        postMutationDelegate.toggleAuthorFollow(authorId, shouldFollow)
            ?.onFailure {
                // 롤백
                reduce {
                    state.copy(
                        post = state.post?.takeIf { it.author.id == authorId }
                            ?.let { it.copy(author = it.author.copy(isFollowing = !shouldFollow)) } ?: state.post,
                        parentComment = state.parentComment?.takeIf { it.author.id == authorId }
                            ?.let { it.copy(author = it.author.copy(isFollowing = !shouldFollow)) } ?: state.parentComment,
                        snackbarState = SnackbarState(if (shouldFollow) "팔로우에 실패했습니다" else "팔로우 취소에 실패했습니다")
                    )
                }
            }
    }

    private fun loadPost() = intent {
        postRepository.getPostById(postId)
            .onSuccess { post ->
                reduce { state.copy(post = post) }
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        snackbarState = SnackbarState(error.message ?: "포스트를 불러올 수 없습니다")
                    )
                }
            }
    }

    private fun loadParentComment(commentId: Int) = intent {
        getCommentThreadUseCase(commentId)
            .onSuccess { chain ->
                reduce { state.copy(parentComment = chain.find { it.id == commentId }) }
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        snackbarState = SnackbarState(error.message ?: "댓글을 불러올 수 없습니다")
                    )
                }
            }
    }

    private fun updateReplyContent(content: String) = blockingIntent {
        reduce { state.copy(replyContent = content) }
    }

    private fun searchMention(query: String?) {
        val isNotFound = notFoundMention?.let { query?.startsWith(it, ignoreCase = true) } == true
        if (!isNotFound) notFoundMention = null
        mentionQueryFlow.value = query.takeUnless { isNotFound }

        val isSearching = !isNotFound && query?.isValidSearchQuery() == true
        val users = if (query == null || isNotFound || isSearching) emptyList() else conversationUsers()
        intent { reduce { state.copy(mentionUsers = users, isMentionLoading = isSearching) } }
    }

    private fun addMedia(uris: List<Uri>) = intent {
        val currentUris = state.selectedMediaUris
        val availableSlots = MAX_COMMENT_MEDIA - currentUris.size

        if (availableSlots <= 0) {
            reduce {
                state.copy(snackbarState = SnackbarState("미디어는 최대 ${MAX_COMMENT_MEDIA}개까지 첨부 가능합니다"))
            }
            return@intent
        }

        val selection = checkMediaSelection(mediaFileReader, uris.take(availableSlots), MAX_COMMENT_MEDIA_SIZE)
        selection.errors.forEach { message ->
            reduce { state.copy(snackbarState = SnackbarState(message)) }
        }
        val validUris = selection.validUris

        if (validUris.isEmpty()) return@intent

        // 검사하는 사이 지운 항목이 다시 생기지 않게
        reduce {
            val newUris = (state.selectedMediaUris + validUris).distinct()
            if (newUris.size > MAX_COMMENT_MEDIA) {
                state.copy(
                    selectedMediaUris = newUris.take(MAX_COMMENT_MEDIA),
                    snackbarState = SnackbarState("미디어는 최대 ${MAX_COMMENT_MEDIA}개까지 첨부 가능합니다")
                )
            } else {
                state.copy(selectedMediaUris = newUris)
            }
        }
    }

    private fun removeMedia(uri: Uri) = intent {
        val updatedUris = state.selectedMediaUris.filter { it != uri }
        reduce { state.copy(selectedMediaUris = updatedUris) }
    }

    private fun clearAllMedia() = intent {
        reduce { state.copy(selectedMediaUris = emptyList()) }
    }

    private fun submitReply() = intent {
        if (state.isSubmitting) return@intent

        val content = state.replyContent.trim()
        if (content.isBlank() && state.selectedMediaUris.isEmpty()) return@intent

        if (content.length > MAX_COMMENT_CONTENT_LENGTH) {
            reduce {
                state.copy(snackbarState = SnackbarState("내용은 ${MAX_COMMENT_CONTENT_LENGTH}자를 초과할 수 없습니다"))
            }
            return@intent
        }

        val myProfile = state.myProfile ?: getMyProfileUseCase().getOrNull() ?: run {
            reduce { state.copy(snackbarState = SnackbarState("프로필을 불러올 수 없습니다")) }
            return@intent
        }

        reduce { state.copy(isSubmitting = true) }  // 연타 방지

        val mediaUris = state.selectedMediaUris.map { it.toString() }.ifEmpty { null }

        // 대기 댓글로 저장하고 업로드는 워커가 처리
        try {
            pendingCommentRepository.addPendingComment(
                postId = postId,
                content = content,
                parentCommentId = parentCommentId,
                authorId = myProfile.userId,
                authorUsername = myProfile.username,
                authorDisplayName = myProfile.displayName,
                authorAvatarUrl = myProfile.smallAvatarUrl,
                mediaUris = mediaUris
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val message = if (e is IOException) "첨부한 사진·동영상을 저장하지 못했습니다" else "게시에 실패했습니다"
            reduce { state.copy(isSubmitting = false, snackbarState = SnackbarState(message)) }
            return@intent
        }

        postSideEffect(ReplySideEffect.ReplySubmitted)
    }

    private fun navigateBack() = intent {
        postSideEffect(ReplySideEffect.NavigateBack)
    }

    private fun dismissSnackbar() = intent {
        reduce { state.copy(snackbarState = null) }
    }
}

private fun Author.toUserSummary() = UserSummary(
    id = id,
    username = username,
    displayName = displayName,
    avatarUrl = avatarUrl,
    avatarThumbUrl = avatarThumbUrl,
    role = role,
    isFollowing = isFollowing
)

private fun UserSummary.nameContains(query: String): Boolean =
    username.contains(query, ignoreCase = true) || displayName?.contains(query, ignoreCase = true) == true
