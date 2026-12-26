package com.ninezero.halo.feature.feed.presentation.create_post

import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ninezero.halo.core.media.MediaFileReader
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.core.util.Constants.Content.MAX_POST_CONTENT_LENGTH
import com.ninezero.halo.feature.feed.domain.model.NewMediaItem
import com.ninezero.halo.feature.feed.domain.model.PostContextType
import com.ninezero.halo.feature.feed.domain.model.PostDraft
import com.ninezero.halo.feature.feed.domain.model.PostType
import com.ninezero.halo.feature.feed.domain.repository.PendingPostRepository
import com.ninezero.halo.feature.feed.domain.repository.PostDraftRepository
import com.ninezero.halo.feature.feed.domain.repository.PostRepository
import com.ninezero.halo.feature.feed.domain.usecase.GetCachedPostUseCase
import com.ninezero.halo.feature.feed.domain.usecase.UpdatePostUseCase
import com.ninezero.halo.feature.feed.presentation.checkMediaSelection
import com.ninezero.halo.feature.profile.domain.usecase.GetCachedMyProfileUseCase
import com.ninezero.halo.feature.profile.domain.usecase.GetMyProfileUseCase
import com.ninezero.halo.feature.profile.domain.usecase.ObserveMyProfileUseCase
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionPlanTier
import com.ninezero.halo.feature.subscription.domain.usecase.GetMyPlanTiersUseCase
import com.ninezero.halo.feature.tag.domain.model.TagTargetType
import com.ninezero.halo.feature.tag.domain.usecase.CreateTagUseCase
import com.ninezero.halo.feature.tag.domain.usecase.DeleteTagUseCase
import com.ninezero.halo.feature.tag.domain.usecase.GetCreatorTagsUseCase
import com.ninezero.halo.feature.tag.domain.usecase.UpdateTagUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.blockingIntent
import org.orbitmvi.orbit.viewmodel.orbitContainer
import java.io.IOException
import javax.inject.Inject

private const val MAX_POST_MEDIA = 10
private const val MAX_POST_MEDIA_SIZE = 10 * 1024 * 1024L  // 10MB
private const val MAX_TAGS = 5
private const val MAX_SECTION_TAGS = 3

@HiltViewModel
class CreatePostViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val pendingPostRepository: PendingPostRepository,
    private val postDraftRepository: PostDraftRepository,
    private val postRepository: PostRepository,
    private val getCachedMyProfileUseCase: GetCachedMyProfileUseCase,
    private val observeMyProfileUseCase: ObserveMyProfileUseCase,
    private val getMyProfileUseCase: GetMyProfileUseCase,
    private val getCachedPostUseCase: GetCachedPostUseCase,
    private val updatePostUseCase: UpdatePostUseCase,
    private val getCreatorTagsUseCase: GetCreatorTagsUseCase,
    private val createTagUseCase: CreateTagUseCase,
    private val updateTagUseCase: UpdateTagUseCase,
    private val deleteTagUseCase: DeleteTagUseCase,
    private val mediaFileReader: MediaFileReader,
    private val getMyPlanTiersUseCase: GetMyPlanTiersUseCase
) : ViewModel(), OrbitContainerHost<CreatePostState, CreatePostState, CreatePostSideEffect> {

    // postId가 있으면 수정 모드
    private val editPostId: Int? = savedStateHandle.get<Int>("postId")?.takeIf { it > 0 }
    // creatorId가 있으면 커뮤니티 글
    private val communityCreatorId: Int? = savedStateHandle.get<Int>("creatorId")?.takeIf { it > 0 }
    // 섹션 태그는 한 번만 로드
    private var sectionTagsRequested = false
    private var planTiersRequested = false
    @Volatile private var draftSaveInFlight = false
    @Volatile private var exitWhenDraftSaved = false  // 저장이 끝나면 화면 나가기
    @Volatile private var openDraftsWhenSaved = false

    override val container: OrbitContainer<CreatePostState, CreatePostState, CreatePostSideEffect> = orbitContainer(
        CreatePostState(
            myProfile = getCachedMyProfileUseCase(),
            isEditMode = editPostId != null,
            editPostId = editPostId,
            isCommunityMode = communityCreatorId != null,
            communityCreatorId = communityCreatorId
        )
    )

    init {
        if (editPostId != null) {
            loadPostForEdit(editPostId)
        } else {
            observeDrafts()
        }
        val myProfile = getCachedMyProfileUseCase()
        if (myProfile?.isCreator == true) {
            loadSectionTags()
            loadPlanTiers()
        }
        observeMyProfile()
    }

    private fun observeMyProfile() {
        observeMyProfileUseCase()
            .filterNotNull()
            .onEach { profile ->
                intent {
                    reduce { state.copy(myProfile = profile) }
                    if (profile.isCreator) {
                        loadSectionTags()
                        loadPlanTiers()
                    }
                }
            }
            .launchIn(viewModelScope)
        if (container.stateFlow.value.myProfile == null) intent { getMyProfileUseCase() }
    }

    private fun loadPostForEdit(postId: Int) = intent {
        val post = getCachedPostUseCase(postId)
        if (post != null) {
            val originalImageUrls = post.mediaAttachments.map { it.url }
            reduce {
                state.copy(
                    content = post.content,
                    originalContent = post.content,
                    selectedMediaUris = originalImageUrls.map { it.toUri() },
                    originalMediaItems = post.mediaAttachments,
                    // 커뮤니티 글은 이미지만 첨부 가능
                    isCommunityMode = post.contextType == PostContextType.COMMUNITY
                )
            }
        } else {
            reduce { state.copy(snackbarState = SnackbarState("포스트를 불러올 수 없습니다")) }
            postSideEffect(CreatePostSideEffect.NavigateBack)
        }
    }

    private fun observeDrafts() {
        postDraftRepository.getAllDrafts()
            .onEach { drafts ->
                intent { reduce { state.copy(drafts = drafts) } }
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: CreatePostIntent) {
        when (intent) {
            is CreatePostIntent.UpdateContent -> updateContent(intent.content)
            is CreatePostIntent.AddMedia -> addMedia(intent.uris)
            is CreatePostIntent.RemoveMedia -> removeMedia(intent.uri)
            is CreatePostIntent.ClearAllMedia -> clearAllMedia()
            is CreatePostIntent.SubmitPost -> submitPost()
            is CreatePostIntent.NavigateBack -> navigateBack()
            is CreatePostIntent.SnackbarDismissed -> dismissSnackbar()
            // 임시 저장
            is CreatePostIntent.OpenDraftBottomSheet -> openDraftBottomSheet()
            is CreatePostIntent.CloseDraftBottomSheet -> closeDraftBottomSheet()
            is CreatePostIntent.SaveDraft -> saveDraft(intent.exitAfterSave, intent.openDraftsAfterSave)
            is CreatePostIntent.LoadDraft -> loadDraft(intent.draft)
            is CreatePostIntent.DeleteDraft -> deleteDraft(intent.draft)
            is CreatePostIntent.DismissDraftDeletedSnackbar -> dismissDraftDeletedSnackbar()
            // 태그
            is CreatePostIntent.OpenTagBottomSheet -> openTagBottomSheet()
            is CreatePostIntent.CloseTagBottomSheet -> closeTagBottomSheet()
            is CreatePostIntent.ConfirmTagChanges -> confirmTagChanges()
            is CreatePostIntent.AddTag -> addTag(intent.tag)
            is CreatePostIntent.RemoveTag -> removeTag(intent.tag)
            is CreatePostIntent.SelectSectionTag -> selectSectionTag(intent.tagId)
            is CreatePostIntent.CreateSectionTag -> createSectionTag(intent.name)
            is CreatePostIntent.UpdateSectionTag -> updateSectionTag(intent.tagId, intent.name)
            is CreatePostIntent.DeleteSectionTag -> deleteSectionTag(intent.tagId)
            is CreatePostIntent.DismissTagSnackbar -> dismissTagSnackbar()
            // 상세설정
            is CreatePostIntent.OpenSettingsBottomSheet -> openSettingsBottomSheet()
            is CreatePostIntent.CloseSettingsBottomSheet -> closeSettingsBottomSheet()
            is CreatePostIntent.SetIsSecret -> setIsSecret(intent.isSecret)
            is CreatePostIntent.SetRequiredTier -> setRequiredTier(intent.tier)
        }
    }

    private fun updateContent(content: String) = blockingIntent {
        reduce { state.copy(content = content) }
    }

    private fun addMedia(uris: List<Uri>) = intent {
        val currentUris = state.selectedMediaUris
        val availableSlots = MAX_POST_MEDIA - currentUris.size

        if (availableSlots <= 0) {
            reduce {
                state.copy(snackbarState = SnackbarState("미디어는 최대 ${MAX_POST_MEDIA}개까지 첨부 가능합니다"))
            }
            return@intent
        }

        val selection = checkMediaSelection(mediaFileReader, uris.take(availableSlots), MAX_POST_MEDIA_SIZE)
        selection.errors.forEach { message ->
            reduce { state.copy(snackbarState = SnackbarState(message)) }
        }
        val validUris = selection.validUris

        if (validUris.isEmpty()) return@intent

        // 검사하는 사이 지운 항목이 다시 생기지 않게
        reduce {
            val newUris = (state.selectedMediaUris + validUris).distinct()
            if (newUris.size > MAX_POST_MEDIA) {
                state.copy(
                    selectedMediaUris = newUris.take(MAX_POST_MEDIA),
                    snackbarState = SnackbarState("미디어는 최대 ${MAX_POST_MEDIA}개까지 첨부 가능합니다")
                )
            } else {
                state.copy(selectedMediaUris = newUris)
            }
        }
    }

    private fun removeMedia(uri: Uri) = intent {
        reduce {
            state.copy(selectedMediaUris = state.selectedMediaUris - uri)
        }
    }

    private fun clearAllMedia() = intent {
        reduce { state.copy(selectedMediaUris = emptyList()) }
    }

    private fun submitPost() = intent {
        if (state.isSubmitting) return@intent  // 연타 방지

        val content = state.content.trim()
        if (content.isBlank() && state.selectedMediaUris.isEmpty()) return@intent

        val contentWithTags = if (state.tags.isNotEmpty()) {
            val hashTags = state.tags.joinToString(" ") { "#$it" }
            "$content\n\n$hashTags".trimStart()
        } else {
            content
        }

        if (contentWithTags.length > MAX_POST_CONTENT_LENGTH) {
            reduce {
                state.copy(
                    snackbarState = SnackbarState("내용은 ${MAX_POST_CONTENT_LENGTH}자를 초과할 수 없습니다")
                )
            }
            return@intent
        }

        reduce { state.copy(isSubmitting = true) }

        if (state.isEditMode) {
            updatePost(contentWithTags)
        } else {
            createNewPost(contentWithTags)
        }
    }

    private fun createNewPost(content: String) = intent {
        val myProfile = state.myProfile ?: getMyProfileUseCase().getOrNull() ?: run {
            reduce { state.copy(isSubmitting = false, snackbarState = SnackbarState("프로필을 불러올 수 없습니다")) }
            return@intent
        }

        val creatorId = if (state.isCommunityMode) state.communityCreatorId else null
        if (state.isCommunityMode && creatorId == null) {
            reduce {
                state.copy(
                    isSubmitting = false,
                    snackbarState = SnackbarState("커뮤니티 정보를 찾을 수 없습니다")
                )
            }
            return@intent
        }

        val mediaUris = state.selectedMediaUris
        val postType = if (mediaUris.isEmpty()) PostType.TEXT else PostType.MEDIA

        val tagIds = state.selectedSectionTagId?.let { listOf(it) }

        // 대기 글로 저장하고 업로드는 워커가 처리
        try {
            pendingPostRepository.addPendingPost(
                content = content,
                postType = postType,
                mediaUris = mediaUris.ifEmpty { null },
                authorId = myProfile.userId,
                authorUsername = myProfile.username,
                authorDisplayName = myProfile.displayName,
                authorAvatarUrl = myProfile.smallAvatarUrl,
                tagIds = tagIds,
                sectionTagId = state.selectedSectionTagId,
                requiredTier = state.requiredTier,
                creatorId = creatorId,
                isSecret = state.isCommunityMode && state.isSecret
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val message = if (e is IOException) "첨부한 사진·동영상을 저장하지 못했습니다" else "게시에 실패했습니다"
            reduce { state.copy(isSubmitting = false, snackbarState = SnackbarState(message)) }
            return@intent
        }

        reduce { state.copy(isSubmitting = false) }
        postSideEffect(CreatePostSideEffect.PostSubmitted)
    }

    private fun updatePost(content: String) = intent {
        val postId = state.editPostId ?: run {
            reduce { state.copy(isSubmitting = false) }
            return@intent
        }

        val currentUris = state.selectedMediaUris
        val originalMediaByUrl = state.originalMediaItems.associateBy { it.url }

        // 고른 순서대로 기존·새 미디어 목록 만들기
        val keepMediaIds = currentUris
            .map { it.toString() }
            .filter { uri -> uri.startsWith("http://") || uri.startsWith("https://") }
            .mapNotNull { url -> originalMediaByUrl[url]?.id }

        val newMediaUris = currentUris.filterNot { uri ->
            val value = uri.toString()
            value.startsWith("http://") || value.startsWith("https://")
        }
        // 새 동영상만 먼저 업로드
        val newItems = mutableListOf<NewMediaItem>()
        for (uri in newMediaUris) {
            if (mediaFileReader.resolveMimeType(uri).startsWith("video/")) {
                val uploadId = postRepository.uploadPostVideo(postId, uri.toString()).getOrElse { error ->
                    reduce {
                        state.copy(
                            isSubmitting = false,
                            snackbarState = SnackbarState(error.message ?: "수정에 실패했습니다")
                        )
                    }
                    return@intent
                }
                newItems += NewMediaItem.DirectUpload(uploadId)
            } else {
                newItems += NewMediaItem.Image(uri)
            }
        }
        val result = updatePostUseCase(
            postId = postId,
            content = content,
            keepMediaIds = keepMediaIds,
            reorder = keepMediaIds,
            items = newItems
        )

        result.onSuccess { updatedPost ->
            postRepository.cachePost(updatedPost)
            reduce { state.copy(isSubmitting = false) }
            postSideEffect(CreatePostSideEffect.PostUpdated)
        }.onFailure { error ->
            reduce {
                state.copy(
                    isSubmitting = false,
                    snackbarState = SnackbarState(error.message ?: "수정에 실패했습니다")
                )
            }
        }
    }

    private fun navigateBack() = intent {
        postSideEffect(CreatePostSideEffect.NavigateBack)
    }

    private fun dismissSnackbar() = intent {
        reduce { state.copy(snackbarState = null) }
    }

    // 임시 저장
    private fun openDraftBottomSheet() = intent {
        reduce { state.copy(showDraftBottomSheet = true) }
    }

    private fun closeDraftBottomSheet() = intent {
        reduce { state.copy(showDraftBottomSheet = false) }
    }

    private fun saveDraft(exitAfterSave: Boolean, openDraftsAfterSave: Boolean) = intent {
        if (state.isSubmitting) {  // 저장이 두 번 되지 않게
            // 진행 중인 저장이 끝난 뒤 실행
            if (draftSaveInFlight) {
                if (exitAfterSave) exitWhenDraftSaved = true
                if (openDraftsAfterSave) openDraftsWhenSaved = true
            }
            return@intent
        }
        val content = state.content.trim()
        val mediaUris = state.selectedMediaUris

        if (content.isBlank() && mediaUris.isEmpty()) {
            if (exitAfterSave) postSideEffect(CreatePostSideEffect.NavigateBack)
            if (openDraftsAfterSave) reduce { state.copy(showDraftBottomSheet = true) }
            return@intent
        }

        // 저장이 끝날 때까지 게시와 재저장 막음
        draftSaveInFlight = true
        reduce { state.copy(isSubmitting = true) }
        val myProfile = state.myProfile ?: getMyProfileUseCase().getOrNull() ?: run {
            draftSaveInFlight = false
            exitWhenDraftSaved = false
            openDraftsWhenSaved = false
            reduce { state.copy(isSubmitting = false, snackbarState = SnackbarState("프로필을 불러올 수 없습니다")) }
            return@intent
        }

        try {
            postDraftRepository.saveDraft(
                content = content,
                mediaUris = mediaUris,
                authorId = myProfile.userId,
                authorUsername = myProfile.username,
                authorDisplayName = myProfile.displayName,
                authorAvatarUrl = myProfile.smallAvatarUrl
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            draftSaveInFlight = false
            exitWhenDraftSaved = false
            openDraftsWhenSaved = false
            val message = if (e is IOException) "첨부한 사진·동영상을 저장하지 못했습니다" else "임시 저장에 실패했습니다"
            reduce { state.copy(isSubmitting = false, snackbarState = SnackbarState(message)) }
            return@intent
        }
        val exit = exitAfterSave || exitWhenDraftSaved
        val openDrafts = openDraftsAfterSave || openDraftsWhenSaved
        draftSaveInFlight = false
        exitWhenDraftSaved = false
        openDraftsWhenSaved = false

        reduce {
            state.copy(
                isSubmitting = false,
                content = "",
                selectedMediaUris = emptyList(),
                tags = emptyList(),
                selectedSectionTagId = null,
                isSecret = false,
                requiredTier = SubscriptionPlanTier.FREE,
                showDraftBottomSheet = if (openDrafts && !exit) true else state.showDraftBottomSheet
            )
        }
        postSideEffect(CreatePostSideEffect.ShowToast("임시 저장됨"))
        if (exit) postSideEffect(CreatePostSideEffect.NavigateBack)
    }

    private fun loadDraft(draft: PostDraft) = intent {
        if (state.isSubmitting) {  // 저장이 끝나며 입력을 비우면 불러온 글이 사라짐
            postSideEffect(CreatePostSideEffect.ShowToast("저장·게시가 끝난 뒤 불러올 수 있습니다"))
            return@intent
        }
        reduce {
            state.copy(
                content = draft.content,
                selectedMediaUris = draft.mediaUris,
                showDraftBottomSheet = false
            )
        }

        // 사본 파일은 다시 쓰므로 기록만 삭제
        postDraftRepository.deleteDraftRecordOnly(draft.id)
    }

    private fun deleteDraft(draft: PostDraft) = intent {
        postDraftRepository.deleteDraft(draft.id)
        reduce { state.copy(showDraftDeletedSnackbar = true) }
    }

    private fun dismissDraftDeletedSnackbar() = intent {
        reduce { state.copy(showDraftDeletedSnackbar = false) }
    }

    // 태그
    private fun openTagBottomSheet() = intent {
        reduce {
            state.copy(
                showTagBottomSheet = true,
                pendingTags = state.tags,
                tempSectionTagId = state.selectedSectionTagId
            )
        }
    }

    private fun closeTagBottomSheet() = intent {
        reduce {
            state.copy(
                showTagBottomSheet = false,
                pendingTags = emptyList(),
                tempSectionTagId = null
            )
        }
    }

    private fun confirmTagChanges() = intent {
        reduce {
            state.copy(
                showTagBottomSheet = false,
                tags = state.pendingTags,
                selectedSectionTagId = state.tempSectionTagId,
                pendingTags = emptyList(),
                tempSectionTagId = null
            )
        }
    }

    private fun addTag(tag: String) = intent {
        val trimmedTag = tag.trim()
        if (trimmedTag.isBlank()) return@intent

        if (state.pendingTags.size >= MAX_TAGS) {
            reduce {
                state.copy(
                    tagSnackbarMessage = "태그는 최대 ${MAX_TAGS}개까지 추가할 수 있습니다"
                )
            }
            return@intent
        }

        if (state.pendingTags.any { it.equals(trimmedTag, ignoreCase = true) }) {
            reduce {
                state.copy(
                    tagSnackbarMessage = "이미 추가된 태그입니다"
                )
            }
            return@intent
        }

        reduce {
            state.copy(pendingTags = state.pendingTags + trimmedTag)
        }
    }

    private fun removeTag(tag: String) = intent {
        reduce {
            state.copy(pendingTags = state.pendingTags - tag)
        }
    }

    private fun selectSectionTag(tagId: Int?) = intent {
        reduce {
            state.copy(tempSectionTagId = tagId)
        }
    }

    private fun createSectionTag(name: String) = intent {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return@intent

        val myProfile = state.myProfile ?: return@intent
        if (!myProfile.isCreator) return@intent
        // 늦게 온 목록이 새 태그를 덮지 않게 로딩 중에는 막음
        if (state.isLoadingSectionTags) return@intent

        if (state.sectionTags.size >= MAX_SECTION_TAGS) {
            reduce {
                state.copy(
                    tagSnackbarMessage = "섹션 태그는 최대 ${MAX_SECTION_TAGS}개까지 추가할 수 있습니다"
                )
            }
            return@intent
        }

        reduce { state.copy(isLoadingSectionTags = true) }

        createTagUseCase(
            name = trimmedName,
            targetType = TagTargetType.POST,
            isSectionEnabled = true
        ).onSuccess { newTag ->
            reduce {
                state.copy(
                    sectionTags = state.sectionTags + newTag,
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = "섹션 태그가 추가되었습니다"
                )
            }
        }.onFailure { error ->
            reduce {
                state.copy(
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = error.message ?: "섹션 태그 추가에 실패했습니다"
                )
            }
        }
    }

    private fun updateSectionTag(tagId: Int, name: String) = intent {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return@intent
        if (state.isLoadingSectionTags) return@intent

        reduce { state.copy(isLoadingSectionTags = true) }

        updateTagUseCase(
            tagId = tagId,
            name = trimmedName
        ).onSuccess { updatedTag ->
            reduce {
                state.copy(
                    sectionTags = state.sectionTags.map { if (it.id == tagId) updatedTag else it },
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = "섹션 태그가 수정되었습니다"
                )
            }
        }.onFailure { error ->
            reduce {
                state.copy(
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = error.message ?: "섹션 태그 수정에 실패했습니다"
                )
            }
        }
    }

    private fun deleteSectionTag(tagId: Int) = intent {
        if (state.isLoadingSectionTags) return@intent
        reduce { state.copy(isLoadingSectionTags = true) }

        deleteTagUseCase(tagId).onSuccess {
            reduce {
                state.copy(
                    sectionTags = state.sectionTags.filter { it.id != tagId },
                    selectedSectionTagId = if (state.selectedSectionTagId == tagId) null else state.selectedSectionTagId,
                    // 고른 태그를 지웠으면 선택 해제
                    tempSectionTagId = if (state.tempSectionTagId == tagId) null else state.tempSectionTagId,
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = "섹션 태그가 삭제되었습니다"
                )
            }
        }.onFailure { error ->
            reduce {
                state.copy(
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = error.message ?: "섹션 태그 삭제에 실패했습니다"
                )
            }
        }
    }

    private fun dismissTagSnackbar() = intent {
        reduce { state.copy(tagSnackbarMessage = null) }
    }

    // 플랜이 없는 등급은 게시할 수 없어 선택지에서 제외
    private fun loadPlanTiers() {
        if (planTiersRequested) return
        planTiersRequested = true
        intent {
            getMyPlanTiersUseCase()
                .onSuccess { tiers -> reduce { state.copy(planTiers = tiers) } }
                .onFailure { planTiersRequested = false }  // 상세설정을 열 때 다시 받음
        }
    }

    private fun loadSectionTags() {
        if (sectionTagsRequested) return
        sectionTagsRequested = true
        fetchSectionTags()
    }

    private fun fetchSectionTags() = intent {
        val myProfile = state.myProfile ?: return@intent
        if (!myProfile.isCreator) return@intent

        reduce { state.copy(isLoadingSectionTags = true) }

        getCreatorTagsUseCase(
            creatorId = myProfile.userId,
            targetType = TagTargetType.POST
        ).onSuccess { tags ->
            reduce {
                state.copy(
                    sectionTags = tags.filter { it.isSectionEnabled },
                    isLoadingSectionTags = false
                )
            }
        }.onFailure {
            reduce { state.copy(isLoadingSectionTags = false) }
        }
    }

    // 상세설정
    private fun openSettingsBottomSheet() = intent {
        reduce { state.copy(showSettingsBottomSheet = true) }
        if (state.myProfile?.isCreator == true) loadPlanTiers()
    }

    private fun closeSettingsBottomSheet() = intent {
        reduce { state.copy(showSettingsBottomSheet = false) }
    }

    private fun setIsSecret(isSecret: Boolean) = intent {
        reduce { state.copy(isSecret = isSecret) }
    }

    private fun setRequiredTier(tier: SubscriptionPlanTier) = intent {
        reduce { state.copy(requiredTier = tier) }
    }
}
