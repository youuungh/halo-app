package com.ninezero.halo.feature.chat.presentation.chat_room

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ninezero.halo.core.fcm.ActiveChatRoomTracker
import com.ninezero.halo.core.media.MediaFileReader
import com.ninezero.halo.core.media.MediaUtils
import com.ninezero.halo.core.model.UserSummary
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.core.util.Constants
import com.ninezero.halo.feature.chat.domain.cache.ChatMessageMemoryCache
import com.ninezero.halo.feature.chat.domain.model.ChatDownloadEvent
import com.ninezero.halo.feature.chat.domain.model.ChatEvent
import com.ninezero.halo.feature.chat.domain.model.ChatMessageType
import com.ninezero.halo.feature.chat.domain.model.ChatUploadEvent
import com.ninezero.halo.feature.chat.domain.model.Message
import com.ninezero.halo.feature.chat.domain.repository.ChatEventRepository
import com.ninezero.halo.feature.chat.domain.repository.ChatMediaRepository
import com.ninezero.halo.feature.chat.domain.repository.ChatRepository
import com.ninezero.halo.feature.feed.domain.event.BlockEventBus
import com.ninezero.halo.feature.feed.domain.event.FollowEvent
import com.ninezero.halo.feature.feed.domain.event.FollowEventBus
import com.ninezero.halo.feature.feed.domain.event.SubscriptionEvent
import com.ninezero.halo.feature.feed.domain.event.SubscriptionEventBus
import com.ninezero.halo.feature.feed.domain.repository.BlockRepository
import com.ninezero.halo.feature.feed.domain.usecase.BlockUserUseCase
import com.ninezero.halo.feature.notification.fcm.TrayNotifications
import com.ninezero.halo.feature.profile.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.blockingIntent
import org.orbitmvi.orbit.syntax.Syntax
import org.orbitmvi.orbit.viewmodel.orbitContainer
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject

private const val SEARCH_PAGE_SIZE = 50
private const val SHOW_TIMEOUT_MS = 3_000L

@HiltViewModel
class ChatRoomViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val chatRepository: ChatRepository,
    private val blockRepository: BlockRepository,
    private val blockUserUseCase: BlockUserUseCase,
    private val blockEventBus: BlockEventBus,
    private val followEventBus: FollowEventBus,
    private val subscriptionEventBus: SubscriptionEventBus,
    private val chatEventRepository: ChatEventRepository,
    private val chatMediaRepository: ChatMediaRepository,
    private val profileRepository: ProfileRepository,
    private val messageCache: ChatMessageMemoryCache,
    private val trayNotifications: TrayNotifications,
    private val mediaFileReader: MediaFileReader
) : ViewModel(), OrbitContainerHost<ChatRoomState, ChatRoomState, ChatRoomSideEffect> {

    @Volatile
    private var roomId: Int = savedStateHandle.get<String>("roomId")?.toIntOrNull() ?: 0
    private val targetUserId: Int = savedStateHandle.get<Int>("targetUserId") ?: 0

    private val seedOtherUser: UserSummary? = run {  // 새 대화 헤더에 바로 보여 줄 상대 정보
        fun arg(key: String) = savedStateHandle.get<String>(key).orEmpty()

        val username = arg("targetUsername")
        val displayName = arg("targetDisplayName")
        val avatarUrl = arg("targetAvatarUrl")
        val role = savedStateHandle.get<String>("targetRole") ?: "USER"
        if (targetUserId > 0 && (displayName.isNotBlank() || username.isNotBlank())) {
            UserSummary(
                id = targetUserId,
                username = username,
                displayName = displayName.ifBlank { null },
                avatarUrl = avatarUrl.ifBlank { null },
                role = role
            )
        } else null
    }

    private val isDraftMode: Boolean
        get() = roomId == 0 && targetUserId > 0

    private val seedMessages: List<Message> = messageCache.get(roomId).orEmpty()  // 다시 들어왔을 때 바로 보여 줄 메시지

    override val container: OrbitContainer<ChatRoomState, ChatRoomState, ChatRoomSideEffect> =
        orbitContainer(
            ChatRoomState(
                roomId = roomId,
                otherUser = seedOtherUser,
                isBlocked = savedStateHandle.get<Boolean>("targetBlockedByMe") ?: false,
                isBlockedByOther = savedStateHandle.get<Boolean>("targetBlockedByOther") ?: false,
                messages = seedMessages,
                hasMore = !messageCache.isHistoryComplete(roomId)
            )
        )

    private var observeMessagesJob: Job? = null
    private val cancelledDownloadUrls = ConcurrentHashMap.newKeySet<String>()  // 취소한 뒤 늦게 온 진행률 무시용

    // 마지막에 고른 종류만 남기기 위한 순번
    private val attachPickSeq = AtomicInteger(0)
    @Volatile private var lastImagePickSeq = 0
    @Volatile private var lastOtherPickSeq = 0  // 동영상·파일

    init {
        // 새 대화면 기존 방이 있는지 확인, 없으면 첫 메시지 때 생성
        if (isDraftMode) {
            loadBlockStatus(targetUserId)
            initDraftMode()
        } else {
            failStuckTextMessages()
            loadChatRoom()
            loadMessages(isEntry = true)
        }
        observeMessagesFromDb()
        observeRoomHeaderFromCache()
        observeWebSocket()
        observeUploadResults()
        observeDownloadResults()
        observeBlockEvents()
        observeFollowEvents()
        observeSubscriptionEvents()
    }

    private fun failStuckTextMessages() = intent {
        chatRepository.failStuckTextMessages(roomId)
    }

    private fun observeMessagesFromDb() {
        observeMessagesJob?.cancel()
        if (roomId == 0) return
        var isFirstLoad = true
        observeMessagesJob = chatRepository.observeMessages(roomId)
            .onEach { messages ->
                if (messages.isNotEmpty()) messageCache.put(roomId, messages)
                // 첫 화면에서는 저장된 값으로 프로필 헤더 표시
                val storedComplete = isFirstLoad && chatRepository.isChatHistoryComplete(roomId)
                isFirstLoad = false
                intent {
                    reduce {
                        state.copy(
                            messages = messages,
                            entryPhase = if (state.entryPhase == EntryPhase.CACHE_CHECKING) {
                                EntryPhase.LOADING
                            } else {
                                state.entryPhase
                            },
                            hasMore = state.hasMore && !(storedComplete && state.entryPhase != EntryPhase.READY)
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeRoomHeaderFromCache() {
        if (roomId == 0) return
        chatRepository.observeChatRoom(roomId)
            .onEach { chat ->
                if (chat != null) {
                    intent {
                        if (!state.otherUserLoaded) {
                            reduce { state.copy(otherUser = chat.otherUser) }
                        }
                        reduce {
                            val muted = state.copy(isMuted = chat.isMuted)
                            if (state.blockStatusLoaded) muted
                            else muted.copy(isBlocked = chat.isBlockedByMe, isBlockedByOther = chat.isBlockedByOther)
                        }
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    // 캐시 반영은 저장소, 여기선 읽음 처리만
    private fun observeWebSocket() {
        chatEventRepository.events
            .onEach { event ->
                when (event) {
                    is ChatEvent.MessageReceived -> {
                        if (event.message.roomId == roomId && !event.message.isFromMe && isRoomVisible()) markAsRead()
                    }

                    is ChatEvent.Connected -> {
                        // 끊긴 동안 놓친 메시지 다시 받기
                        if (roomId != 0) loadMessages(isEntry = false)
                    }

                    else -> {}
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeUploadResults() {
        chatMediaRepository.uploadEvents
            .onEach { result ->
                if (result !is ChatUploadEvent.Failure || result.roomId != roomId) return@onEach
                intent { notifyTransfer("업로드에 실패했습니다: ${result.errorMessage}") }
            }
            .launchIn(viewModelScope)
    }

    private fun observeDownloadResults() {
        chatMediaRepository.downloadEvents
            .onEach { result ->
                intent {
                    when (result) {
                        is ChatDownloadEvent.Progress -> {
                            if (result.fileUrl in cancelledDownloadUrls) return@intent
                            reduce {
                                state.copy(
                                    downloadingFiles = state.downloadingFiles + (result.fileUrl to result.progress)
                                )
                            }
                        }

                        is ChatDownloadEvent.Success -> {
                            reduce { state.copy(downloadingFiles = state.downloadingFiles - result.fileUrl) }
                            notifyTransfer("${result.fileName} 다운로드 완료")
                        }

                        is ChatDownloadEvent.Failure -> {
                            reduce { state.copy(downloadingFiles = state.downloadingFiles - result.fileUrl) }
                            notifyTransfer("다운로드에 실패했습니다")
                        }
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeBlockEvents() {
        blockEventBus.events
            .onEach { event ->
                val targetId = container.stateFlow.value.otherUser?.id ?: return@onEach
                if (event.userId == targetId) {
                    loadBlockStatus(targetId)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeFollowEvents() {
        followEventBus.events
            .onEach { event ->
                intent {
                    val other = state.otherUser ?: return@intent
                    if (event.userId != other.id) return@intent
                    val newIsFollowing = event is FollowEvent.Followed
                    if (other.isFollowing == newIsFollowing) return@intent
                    reduce {
                        state.copy(otherUser = other.copy(isFollowing = newIsFollowing))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeSubscriptionEvents() {  // 구독하면 잠금 카드가 풀리도록 다시 받음
        subscriptionEventBus.events
            .onEach { event ->
                if (event is SubscriptionEvent.Subscribed) {
                    intent {
                        val affectsRoom = state.messages.any {
                            it.postInfo?.creatorId == event.creatorId ||
                                    it.productInfo?.creatorId == event.creatorId
                        }
                        if (affectsRoom) loadMessages(isEntry = false)
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun initDraftMode() = intent {
        chatRepository.findChatRoomWithUser(targetUserId)
            .onSuccess { existingChat ->
                if (existingChat != null) {
                    roomId = existingChat.id
                    // 앱이 꺼져 멈춘 전송은 실패로 표시
                    chatRepository.failStuckTextMessages(existingChat.id)
                    // 첫 ON_RESUME 때는 roomId가 0이라 여기서 다시 알림 정리
                    clearRoomTrayNotifications()
                    reduce {
                        state.copy(
                            roomId = existingChat.id,
                            otherUser = existingChat.otherUser,
                            otherUserLoaded = true,
                            isMuted = existingChat.isMuted
                        )
                    }
                    observeMessagesFromDb()
                    loadMessages(isEntry = true)
                } else {
                    reduce { state.copy(entryPhase = EntryPhase.READY) }
                    loadOtherUserProfile()
                }
            }
            .onFailure { error ->
                Timber.e(error, "기존 채팅방 조회 실패")
                reduce { state.copy(entryPhase = EntryPhase.READY) }
                loadOtherUserProfile()
            }
    }

    private fun loadOtherUserProfile() = intent {
        profileRepository.getUserProfile(targetUserId)
            .onSuccess { profile ->
                val summary = UserSummary(
                    id = profile.userId,
                    username = profile.username.ifBlank { profile.displayName },
                    displayName = profile.displayName,
                    avatarUrl = profile.avatarUrl,
                    avatarThumbUrl = profile.avatarThumbUrl,
                    role = profile.role,
                    followerCount = profile.followerCount,
                    followingCount = profile.followingCount,
                    postCount = profile.postCount,
                    isFollowing = profile.isFollowing
                )
                reduce { state.copy(otherUser = summary, otherUserLoaded = true) }
            }
            .onFailure { error ->
                Timber.e(error, "draft 상대 사용자 로드 실패")
            }
    }

    fun onIntent(intent: ChatRoomIntent) {
        when (intent) {
            is ChatRoomIntent.ScreenResumed -> onScreenResumed()
            is ChatRoomIntent.LoadMoreMessages -> loadMoreMessages()
            is ChatRoomIntent.Retry -> loadMessages(isEntry = true)
            is ChatRoomIntent.MessageInputChanged -> messageInputChanged(intent.text)
            is ChatRoomIntent.SendMessage -> sendMessage()
            is ChatRoomIntent.RetryFailedMessage -> retryFailedMessage(intent.clientTempId)
            is ChatRoomIntent.CancelFailedMessage -> cancelFailedMessage(intent.clientTempId)
            is ChatRoomIntent.ShowDeleteDialog -> showDeleteDialog(intent.message)
            is ChatRoomIntent.DismissDeleteDialog -> dismissDeleteDialog()
            is ChatRoomIntent.ConfirmDeleteMessage -> confirmDeleteMessage()
            is ChatRoomIntent.NavigateBack -> navigateBack()
            is ChatRoomIntent.PostLinkClicked -> postLinkClicked(intent.postId, intent.canAccess)
            is ChatRoomIntent.ProductLinkClicked -> productLinkClicked(
                intent.productId,
                intent.canAccess
            )

            is ChatRoomIntent.ToggleSearchMode -> toggleSearchMode()
            is ChatRoomIntent.SearchQueryChanged -> searchQueryChanged(intent.query)
            is ChatRoomIntent.SearchMessages -> searchMessages()
            is ChatRoomIntent.ClearSearch -> clearSearch()
            is ChatRoomIntent.NavigateToPreviousResult -> navigateToPreviousResult()
            is ChatRoomIntent.NavigateToNextResult -> navigateToNextResult()
            // 차단
            is ChatRoomIntent.ShowProfileOptions -> showProfileOptions()
            is ChatRoomIntent.DismissProfileOptions -> dismissProfileOptions()
            is ChatRoomIntent.ToggleMute -> toggleMute()
            is ChatRoomIntent.ShowBlockConfirmDialog -> showBlockConfirmDialog()
            is ChatRoomIntent.DismissBlockConfirmDialog -> dismissBlockConfirmDialog()
            is ChatRoomIntent.ShowUnblockConfirmDialog -> showUnblockConfirmDialog()
            is ChatRoomIntent.DismissUnblockConfirmDialog -> dismissUnblockConfirmDialog()
            is ChatRoomIntent.ConfirmBlockUser -> confirmBlockUser()
            is ChatRoomIntent.ConfirmUnblockUser -> confirmUnblockUser()
            is ChatRoomIntent.ShowLockedInfo -> showLockedInfo(intent.message)
            is ChatRoomIntent.SnackbarDismissed -> dismissSnackbar()
            // 첨부
            is ChatRoomIntent.ToggleAttachmentExpanded -> toggleAttachmentExpanded()
            is ChatRoomIntent.AddImages -> addImages(intent.uris)
            is ChatRoomIntent.RemoveImage -> removeImage(intent.index)
            is ChatRoomIntent.SetVideo -> setVideo(intent.uri)
            is ChatRoomIntent.RemoveVideo -> removeVideo()
            is ChatRoomIntent.SetFile -> setFile(intent.uri)
            is ChatRoomIntent.RemoveFile -> removeFile()
            is ChatRoomIntent.DownloadFile -> downloadFile(intent.fileUrl, intent.fileName)
            is ChatRoomIntent.CancelFileDownload -> cancelFileDownload(intent.fileUrl)
        }
    }

    private fun loadChatRoom() = intent {
        chatRepository.getChatRoom(roomId)
            .onSuccess { chat ->
                reduce { state.copy(otherUser = chat.otherUser, otherUserLoaded = true, isMuted = chat.isMuted) }
                loadBlockStatus(chat.otherUser.id)
            }
            .onFailure { error ->
                Timber.e(error, "채팅방 로드 실패")
            }
    }

    private fun loadBlockStatus(userId: Int) = intent {
        blockRepository.getBlockRelation(userId)
            .onSuccess { relation ->
                reduce {
                    state.copy(
                        isBlocked = relation.isBlockedByMe,
                        isBlockedByOther = relation.isBlockedByOther,
                        blockStatusLoaded = true
                    )
                }
            }
    }

    private fun loadMessages(isEntry: Boolean) = intent {
        val pageSize = Constants.DEFAULT_PAGE_SIZE * 2

        if (state.entryPhase == EntryPhase.FAILED) {
            reduce { state.copy(entryPhase = EntryPhase.LOADING, error = null) }
        }

        chatRepository.getMessages(
            roomId = roomId,
            limit = pageSize,
            beforeMessageId = null
        ).onSuccess { result ->
            if (isEntry) {
                chatRepository.cacheLatestMessages(roomId, result.messages, result.hasNext)
                messageCache.putHistoryComplete(roomId, !result.hasNext)
            } else {
                chatRepository.cacheMessages(result.messages)
            }
            // 처음 성공했을 때만 입장 처리, 안 읽은 위치는 메시지가 표시된 뒤 계산
            if (state.entryPhase != EntryPhase.READY) {
                if (!isEntry && !result.hasNext) markHistoryComplete()
                awaitMessagesShown(result.messages)
                // 재연결과 겹쳐도 한 번만
                var completesEntry = false
                reduce {
                    completesEntry = state.entryPhase != EntryPhase.READY
                    if (completesEntry) {
                        state.copy(entryPhase = EntryPhase.READY, hasMore = result.hasNext, error = null)
                    } else {
                        state
                    }
                }
                if (completesEntry) initEntryUnread(result.lastReadMessageId)
            }
            if (isRoomVisible()) markAsRead()
        }.onFailure { error ->
            if (state.entryPhase != EntryPhase.READY) {
                reduce {
                    state.copy(
                        entryPhase = EntryPhase.FAILED,
                        error = error.message ?: "메시지를 불러올 수 없습니다"
                    )
                }
            }
        }
    }

    // 받은 메시지가 화면에 표시될 때까지 대기
    private suspend fun awaitMessagesShown(fetched: List<Message>) {
        val ids = fetched.mapTo(HashSet()) { it.id }
        withTimeoutOrNull(SHOW_TIMEOUT_MS) {
            container.stateFlow.first { state ->
                state.entryPhase != EntryPhase.CACHE_CHECKING &&
                        (ids.isEmpty() || state.messages.any { it.id in ids })
            }
        }
    }

    private fun onScreenResumed() {
        clearRoomTrayNotifications()
        // 첫 진입 때는 안 읽은 위치를 찾은 뒤 읽음 처리
        if (roomId > 0 && container.stateFlow.value.entryPhase == EntryPhase.READY) markAsRead()
    }

    private fun clearRoomTrayNotifications() {
        if (roomId > 0) trayNotifications.cancelChatRoom(roomId)
    }

    // 다음에 들어올 때 프로필 헤더를 바로 표시하기 위해 기록
    private suspend fun markHistoryComplete() {
        chatRepository.markChatHistoryComplete(roomId)
        messageCache.putHistoryComplete(roomId, true)
    }

    private fun loadMoreMessages() = intent {
        if (state.isEntryLoading || state.isLoadingMore || !state.hasMore || state.messages.isEmpty()) return@intent

        val oldestMessageId = state.messages.oldestServerMessageId() ?: return@intent
        reduce { state.copy(isLoadingMore = true) }

        chatRepository.getMessages(
            roomId = roomId,
            limit = Constants.DEFAULT_PAGE_SIZE,
            beforeMessageId = oldestMessageId
        ).onSuccess { result ->
            chatRepository.cacheMessages(result.messages)
            if (!result.hasNext) markHistoryComplete()
            reduce {
                state.copy(
                    isLoadingMore = false,
                    hasMore = result.hasNext
                )
            }
        }.onFailure { error ->
            reduce {
                state.copy(
                    isLoadingMore = false,
                    snackbarState = SnackbarState("더 불러오지 못했습니다")
                )
            }
        }
    }

    private fun messageInputChanged(text: String) = blockingIntent {
        reduce { state.copy(messageInput = text) }
    }

    private fun retryFailedMessage(clientTempId: String) = intent {
        val message = state.messages.find { it.clientTempId == clientTempId }
        val type = message?.chatMessageType
        val localUris = message?.mediaAttachments

        when {
            type != null && type != ChatMessageType.TEXT && !localUris.isNullOrEmpty() -> {
                if (chatMediaRepository.retryUpload(clientTempId)) {
                    chatRepository.markMediaMessageSending(clientTempId)
                    return@intent
                }

                // 대기 기록이 없으면 새로 전송
                chatRepository.cancelFailedMessage(clientTempId)
                val handle = chatMediaRepository.enqueueUpload(
                    roomId = roomId,
                    content = message.content,
                    messageType = type,
                    mediaUris = localUris
                )
                val newClientTempId = handle.clientTempId
                when (type) {
                    ChatMessageType.IMAGE -> chatRepository.insertImageMessage(
                        roomId = roomId,
                        localUris = handle.mediaUris,
                        clientTempId = newClientTempId,
                        content = message.content,
                        mediaWidth = message.mediaWidth,
                        mediaHeight = message.mediaHeight
                    )

                    else -> chatRepository.insertMediaMessage(
                        roomId = roomId,
                        messageType = type,
                        localUri = handle.mediaUris.first(),
                        clientTempId = newClientTempId,
                        content = message.content,
                        fileName = message.fileName,
                        fileSize = message.fileSize,
                        duration = message.duration,
                        mediaWidth = message.mediaWidth,
                        mediaHeight = message.mediaHeight
                    )
                }
            }
            else -> {
                chatRepository.retryFailedMessage(clientTempId)
                    .onFailure { error ->
                        reduce {
                            state.copy(snackbarState = SnackbarState(error.message ?: "재전송에 실패했습니다"))
                        }
                    }
            }
        }
    }

    private fun cancelFailedMessage(clientTempId: String) = intent {
        chatRepository.cancelFailedMessage(clientTempId)
        chatMediaRepository.discardUpload(clientTempId)
    }

    private fun sendMessage() = intent {
        val content = state.messageInput.trim()
        val hasImages = state.selectedImages.isNotEmpty()
        val hasVideo = state.selectedVideo != null
        val hasFile = state.selectedFile != null

        if (content.isBlank() && !hasImages && !hasVideo && !hasFile) return@intent

        if (content.length > Constants.Content.MAX_MESSAGE_LENGTH) {
            reduce {
                state.copy(snackbarState = SnackbarState("메시지는 ${Constants.Content.MAX_MESSAGE_LENGTH}자를 초과할 수 없습니다"))
            }
            return@intent
        }

        reduce {
            state.copy(
                isSending = true,
                messageInput = "",
                isAttachmentExpanded = false
            )
        }
        // 글만 보내면 키보드 유지
        if (hasImages || hasVideo || hasFile) postSideEffect(ChatRoomSideEffect.HideKeyboard)

        // 화면을 나가도 전송은 계속
        withContext(NonCancellable) {
            // 방이 없으면 먼저 생성
            if (isDraftMode) {
                val created = chatRepository.createOrGetChatRoom(targetUserId)
                created.onFailure { error ->
                    reduce {
                        state.copy(
                            isSending = false,
                            messageInput = content,
                            snackbarState = SnackbarState(error.message ?: "채팅방을 열 수 없습니다")
                        )
                    }
                    return@withContext
                }
                val chat = created.getOrNull() ?: run {
                    reduce {
                        state.copy(
                            isSending = false,
                            messageInput = content,
                            snackbarState = SnackbarState("채팅방을 열 수 없습니다")
                        )
                    }
                    return@withContext
                }
                roomId = chat.id
                chatRepository.failStuckTextMessages(chat.id)
                clearRoomTrayNotifications()
                reduce {
                    state.copy(
                        roomId = chat.id,
                        otherUser = chat.otherUser,
                        otherUserLoaded = true
                    )
                }
                observeMessagesFromDb()
                // 빈 방이면 로딩이 깜빡이지 않게 조회 생략
                if (chat.lastMessage != null) {
                    reduce { state.copy(entryPhase = EntryPhase.LOADING) }
                    loadMessages(isEntry = true)
                } else {
                    markHistoryComplete()
                    reduce { state.copy(entryPhase = EntryPhase.READY, hasMore = false) }
                }
            }

            try {
                when {
                    hasImages -> {
                        sendImagesWithText(content.ifBlank { null })
                    }

                    hasVideo -> {
                        sendVideoWithText(content.ifBlank { null })
                    }

                    hasFile -> {
                        sendFileWithText(content.ifBlank { null })
                    }

                    else -> {
                        chatRepository.sendMessage(
                            roomId = roomId,
                            content = content,
                            messageType = ChatMessageType.TEXT
                        ).onSuccess {
                            reduce { state.copy(isSending = false) }
                            postSideEffect(ChatRoomSideEffect.ScrollToBottom)
                        }.onFailure { error ->
                            // 실패하면 말풍선에서 재전송, 입력창은 비워 둠
                            reduce {
                                state.copy(
                                    isSending = false,
                                    snackbarState = SnackbarState(error.message ?: "메시지 전송에 실패했습니다")
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "메시지 전송 실패")
                reduce {
                    state.copy(
                        isSending = false,
                        messageInput = content,
                        snackbarState = SnackbarState("메시지 전송 중 오류가 발생했습니다")
                    )
                }
            }
        }
    }

    // 첨부

    private fun toggleAttachmentExpanded() = intent {
        reduce { state.copy(isAttachmentExpanded = !state.isAttachmentExpanded) }
    }

    private fun addImages(uris: List<Uri>) = intent {
        val pickSeq = attachPickSeq.incrementAndGet()

        val currentCount = state.selectedImages.size
        val availableSlots = MediaUtils.MAX_IMAGES_PER_MESSAGE - currentCount

        if (availableSlots <= 0) {
            postSideEffect(ChatRoomSideEffect.ShowToast("이미지는 최대 10개까지 첨부할 수 있습니다"))
            return@intent
        }

        val newUris = uris.take(availableSlots)
        val newAttachments = newUris.mapNotNull { uri ->
            val fileInfo = mediaFileReader.getFileInfo(uri) ?: return@mapNotNull null

            val validation = MediaUtils.validateImage(fileInfo)
            if (!validation.isValid) {
                postSideEffect(
                    ChatRoomSideEffect.ShowToast(
                        validation.errorMessage ?: "유효하지 않은 이미지"
                    )
                )
                return@mapNotNull null
            }

            val thumbnail = mediaFileReader.createImageThumbnail(uri)

            AttachmentState(
                uri = uri,
                fileName = fileInfo.fileName,
                fileSize = fileInfo.fileSize,
                thumbnail = thumbnail
            )
        }

        if (newAttachments.isEmpty()) return@intent
        var overflowed = false
        reduce {
            if (lastOtherPickSeq > pickSeq) return@reduce state  // 그사이 동영상·파일을 골랐으면 무시
            if (pickSeq > lastImagePickSeq) lastImagePickSeq = pickSeq
            val merged = state.selectedImages + newAttachments
            overflowed = merged.size > MediaUtils.MAX_IMAGES_PER_MESSAGE
            state.copy(
                selectedImages = merged.take(MediaUtils.MAX_IMAGES_PER_MESSAGE),
                selectedVideo = null,
                selectedFile = null,
                isAttachmentExpanded = false
            )
        }
        if (overflowed) postSideEffect(ChatRoomSideEffect.ShowToast("이미지는 최대 10개까지 첨부할 수 있습니다"))
    }

    private fun removeImage(index: Int) = intent {
        if (index in state.selectedImages.indices) {
            reduce {
                state.copy(
                    selectedImages = state.selectedImages.toMutableList().apply { removeAt(index) }
                )
            }
        }
    }

    private fun setVideo(uri: Uri) = intent {
        val pickSeq = attachPickSeq.incrementAndGet()

        val fileInfo = mediaFileReader.getFileInfo(uri)
        if (fileInfo == null) {
            postSideEffect(ChatRoomSideEffect.ShowToast("동영상을 불러올 수 없습니다"))
            return@intent
        }

        val validation = MediaUtils.validateVideo(fileInfo)
        if (!validation.isValid) {
            postSideEffect(ChatRoomSideEffect.ShowToast(validation.errorMessage ?: "유효하지 않은 동영상"))
            return@intent
        }

        val thumbnail = mediaFileReader.extractVideoThumbnail(uri)
        val duration = mediaFileReader.getVideoDuration(uri)

        reduce {
            if (maxOf(lastImagePickSeq, lastOtherPickSeq) > pickSeq) return@reduce state  // 그사이 다른 첨부를 골랐으면 무시
            lastOtherPickSeq = pickSeq
            state.copy(
                selectedVideo = AttachmentState(
                    uri = uri,
                    fileName = fileInfo.fileName,
                    fileSize = fileInfo.fileSize,
                    thumbnail = thumbnail,
                    duration = duration
                ),
                selectedImages = emptyList(),
                selectedFile = null,
                isAttachmentExpanded = false
            )
        }
    }

    private fun removeVideo() = intent {
        reduce { state.copy(selectedVideo = null) }
    }

    private fun setFile(uri: Uri) = intent {
        val pickSeq = attachPickSeq.incrementAndGet()

        val fileInfo = mediaFileReader.getFileInfo(uri)
        if (fileInfo == null) {
            postSideEffect(ChatRoomSideEffect.ShowToast("파일을 불러올 수 없습니다"))
            return@intent
        }

        val validation = MediaUtils.validateFile(fileInfo)
        if (!validation.isValid) {
            postSideEffect(ChatRoomSideEffect.ShowToast(validation.errorMessage ?: "유효하지 않은 파일"))
            return@intent
        }

        reduce {
            if (maxOf(lastImagePickSeq, lastOtherPickSeq) > pickSeq) return@reduce state  // 그사이 다른 첨부를 골랐으면 무시
            lastOtherPickSeq = pickSeq
            state.copy(
                selectedFile = AttachmentState(
                    uri = uri,
                    fileName = fileInfo.fileName,
                    fileSize = fileInfo.fileSize
                ),
                selectedImages = emptyList(),
                selectedVideo = null,
                isAttachmentExpanded = false
            )
        }
    }

    private fun removeFile() = intent {
        reduce { state.copy(selectedFile = null) }
    }

    private fun downloadFile(fileUrl: String, fileName: String) = intent {
        cancelledDownloadUrls.remove(fileUrl)
        chatMediaRepository.enqueueFileDownload(fileUrl, fileName)
    }

    private fun cancelFileDownload(fileUrl: String) = intent {
        cancelledDownloadUrls.add(fileUrl)
        chatMediaRepository.cancelFileDownload(fileUrl)
        reduce { state.copy(downloadingFiles = state.downloadingFiles - fileUrl) }
    }

    private suspend fun Syntax<ChatRoomState, ChatRoomSideEffect>.sendImagesWithText(content: String?) {
        val imageUris = state.selectedImages.map { it.uri.toString() }
        val [imgWidth, imgHeight] = if (state.selectedImages.size == 1) {
            mediaFileReader.getImageDimensions(state.selectedImages.first().uri)
        } else null to null

        // 화면을 나가도 업로드는 계속
        withContext(NonCancellable) {
            val handle = chatMediaRepository.enqueueUpload(
                roomId = roomId,
                content = content,
                messageType = ChatMessageType.IMAGE,
                mediaUris = imageUris
            )

            val clientTempId = handle.clientTempId
            chatRepository.insertImageMessage(
                roomId = roomId,
                localUris = handle.mediaUris,
                clientTempId = clientTempId,
                content = content,
                mediaWidth = imgWidth,
                mediaHeight = imgHeight
            )
        }

        reduce {
            state.copy(
                isSending = false,
                selectedImages = emptyList()
            )
        }
        postSideEffect(ChatRoomSideEffect.ScrollToBottom)
    }

    private suspend fun Syntax<ChatRoomState, ChatRoomSideEffect>.sendVideoWithText(content: String?) {
        val video = state.selectedVideo ?: return
        val [vidWidth, vidHeight] = mediaFileReader.getVideoDimensions(video.uri)
        val videoDuration = mediaFileReader.getVideoDuration(video.uri)

        // 화면을 나가도 업로드는 계속
        withContext(NonCancellable) {
            val handle = chatMediaRepository.enqueueUpload(
                roomId = roomId,
                content = content,
                messageType = ChatMessageType.VIDEO,
                mediaUris = listOf(video.uri.toString())
            )

            val clientTempId = handle.clientTempId
            chatRepository.insertMediaMessage(
                roomId = roomId,
                messageType = ChatMessageType.VIDEO,
                localUri = handle.mediaUris.first(),
                clientTempId = clientTempId,
                content = content,
                fileName = video.fileName,
                fileSize = video.fileSize,
                duration = videoDuration,
                mediaWidth = vidWidth,
                mediaHeight = vidHeight
            )
        }

        reduce {
            state.copy(
                isSending = false,
                selectedVideo = null
            )
        }
        postSideEffect(ChatRoomSideEffect.ScrollToBottom)
    }

    private suspend fun Syntax<ChatRoomState, ChatRoomSideEffect>.sendFileWithText(content: String?) {
        val file = state.selectedFile ?: return

        // 화면을 나가도 업로드는 계속
        withContext(NonCancellable) {
            val handle = chatMediaRepository.enqueueUpload(
                roomId = roomId,
                content = content,
                messageType = ChatMessageType.FILE,
                mediaUris = listOf(file.uri.toString())
            )

            val clientTempId = handle.clientTempId
            chatRepository.insertMediaMessage(
                roomId = roomId,
                messageType = ChatMessageType.FILE,
                localUri = handle.mediaUris.first(),
                clientTempId = clientTempId,
                content = content,
                fileName = file.fileName,
                fileSize = file.fileSize
            )
        }

        reduce {
            state.copy(
                isSending = false,
                selectedFile = null
            )
        }
        postSideEffect(ChatRoomSideEffect.ScrollToBottom)
    }

    private fun showDeleteDialog(message: Message) = intent {
        reduce {
            state.copy(
                messageToDelete = message,
                showDeleteDialog = true
            )
        }
    }

    private fun dismissDeleteDialog() = intent {
        reduce {
            state.copy(
                messageToDelete = null,
                showDeleteDialog = false
            )
        }
    }

    private fun confirmDeleteMessage() = intent {
        val messageId = state.messageToDelete?.id ?: return@intent

        // 낙관적 갱신
        reduce {
            state.copy(
                showDeleteDialog = false,
                messages = state.messages.map { message ->
                    if (message.id == messageId) message.copy(isDeleted = true)
                    else message
                }
            )
        }

        chatRepository.deleteMessage(messageId)
            .onSuccess {
                reduce {
                    state.copy(
                        messageToDelete = null,
                        snackbarState = SnackbarState("메시지가 삭제되었습니다")
                    )
                }
            }
            .onFailure { error ->
                // 롤백
                reduce {
                    state.copy(
                        messages = state.messages.map { message ->
                            if (message.id == messageId) message.copy(isDeleted = false)
                            else message
                        },
                        messageToDelete = null,
                        snackbarState = SnackbarState(error.message ?: "삭제에 실패했습니다")
                    )
                }
            }
    }

    private fun markAsRead() = intent {
        chatRepository.markMessagesAsRead(roomId)
    }

    private fun navigateBack() = intent {
        postSideEffect(ChatRoomSideEffect.NavigateBack)
    }

    private fun productLinkClicked(productId: Int, canAccess: Boolean) = intent {
        if (!canAccess) {
            reduce { state.copy(snackbarState = SnackbarState("멤버십 전용 상품입니다")) }
            return@intent
        }
        postSideEffect(ChatRoomSideEffect.NavigateToProductDetail(productId))
    }

    private fun postLinkClicked(postId: Int, canAccess: Boolean) = intent {
        if (!canAccess) {
            reduce { state.copy(snackbarState = SnackbarState("접근할 수 없는 포스트입니다")) }
            return@intent
        }
        postSideEffect(ChatRoomSideEffect.NavigateToPostDetail(postId))
    }

    private fun toggleSearchMode() = intent {
        if (state.isSearchMode) {
            // 검색 값은 닫히는 동안 보이므로 다음에 열 때 비움
            reduce { state.copy(isSearchMode = false) }
            postSideEffect(ChatRoomSideEffect.HideKeyboard)
            return@intent
        }
        reduce {
            state.copy(
                isSearchMode = true,
                searchQuery = "",
                searchResults = emptyList(),
                currentSearchIndex = 0,
                searchPage = 1,
                hasMoreSearchResults = false,
                searchTotalCount = 0
            )
        }
    }

    private fun searchQueryChanged(query: String) = blockingIntent {
        reduce { state.copy(searchQuery = query) }
    }

    private fun searchMessages() = intent {
        val query = state.searchQuery.trim()
        if (query.isBlank()) return@intent

        reduce { state.copy(isSearching = true) }

        chatRepository.searchMessages(
            roomId = roomId,
            query = query,
            page = 1,
            limit = SEARCH_PAGE_SIZE
        ).onSuccess { result ->
            // 오래된 순으로 저장
            val ordered = result.items.reversed()
            reduce {
                state.copy(
                    searchResults = ordered,
                    currentSearchIndex = 0,
                    searchPage = 1,
                    hasMoreSearchResults = result.hasNext,
                    searchTotalCount = result.totalCount
                )
            }
            postSideEffect(ChatRoomSideEffect.HideKeyboard)

            if (ordered.isNotEmpty()) {
                // 검색 결과로 이동하려면 그 메시지까지 받아야 함
                val oldestResultId = ordered.first().id
                loadPagesUntilMessage(oldestResultId)
                reduce { state.copy(isSearching = false) }
                postSideEffect(ChatRoomSideEffect.ScrollToMessage(oldestResultId))
            } else {
                reduce { state.copy(isSearching = false) }
            }
        }.onFailure { error ->
            reduce {
                state.copy(
                    isSearching = false,
                    snackbarState = SnackbarState(error.message ?: "검색에 실패했습니다")
                )
            }
            postSideEffect(ChatRoomSideEffect.HideKeyboard)
        }
    }

    private suspend fun Syntax<ChatRoomState, ChatRoomSideEffect>.loadMoreSearchResults(): Boolean {
        if (!state.hasMoreSearchResults || state.isSearching) return false
        val query = state.searchQuery.trim()
        if (query.isBlank()) return false

        reduce { state.copy(isSearching = true) }
        val nextPage = state.searchPage + 1
        val result = chatRepository.searchMessages(
            roomId = roomId,
            query = query,
            page = nextPage,
            limit = SEARCH_PAGE_SIZE
        )
        result.onSuccess { searchResult ->
            val olderItems = searchResult.items.reversed()
            val merged = olderItems + state.searchResults
            reduce {
                state.copy(
                    searchResults = merged,
                    searchPage = nextPage,
                    hasMoreSearchResults = searchResult.hasNext,
                    searchTotalCount = searchResult.totalCount,
                    currentSearchIndex = state.currentSearchIndex + olderItems.size,
                    isSearching = false
                )
            }
            if (olderItems.isNotEmpty()) {
                loadPagesUntilMessage(olderItems.first().id)
            }
        }.onFailure { error ->
            reduce {
                state.copy(
                    isSearching = false,
                    snackbarState = SnackbarState(error.message ?: "더 불러오지 못했습니다")
                )
            }
        }
        return result.isSuccess
    }

    private fun clearSearch() = intent {
        reduce {
            state.copy(
                searchQuery = "",
                searchResults = emptyList(),
                currentSearchIndex = 0,
                searchPage = 1,
                hasMoreSearchResults = false,
                searchTotalCount = 0
            )
        }
    }

    private fun navigateToPreviousResult() = intent {
        val results = state.searchResults
        if (results.isEmpty()) return@intent

        // 더 오래된 검색 결과 이어 받기
        if (state.currentSearchIndex <= 0) {
            if (!loadMoreSearchResults()) return@intent
        }

        val updatedResults = state.searchResults
        val newIndex = (state.currentSearchIndex - 1).coerceAtLeast(0)
        if (newIndex >= updatedResults.size) return@intent

        reduce { state.copy(currentSearchIndex = newIndex) }
        postSideEffect(ChatRoomSideEffect.ScrollToMessage(updatedResults[newIndex].id))
    }

    private fun navigateToNextResult() = intent {
        val currentIndex = state.currentSearchIndex
        val results = state.searchResults
        if (results.isEmpty() || currentIndex >= results.lastIndex) return@intent

        val newIndex = currentIndex + 1
        reduce { state.copy(currentSearchIndex = newIndex) }
        postSideEffect(ChatRoomSideEffect.ScrollToMessage(results[newIndex].id))
    }

    // 임시 메시지(음수 id)는 제외
    private fun List<Message>.oldestServerMessageId(): Int? = lastOrNull { it.id > 0 }?.id

    private suspend fun Syntax<ChatRoomState, ChatRoomSideEffect>.loadPagesUntilMessage(
        messageId: Int
    ): Boolean {
        if (state.messages.any { it.id == messageId }) return true

        var hasMore = state.hasMore
        var beforeMessageId = state.messages.oldestServerMessageId()

        while (hasMore && beforeMessageId != null) {
            val result = chatRepository.getMessages(
                roomId = roomId,
                limit = Constants.DEFAULT_PAGE_SIZE,
                beforeMessageId = beforeMessageId
            ).getOrElse { return false }

            chatRepository.cacheMessages(result.messages)
            if (!result.hasNext) markHistoryComplete()
            awaitMessagesShown(result.messages)
            reduce { state.copy(hasMore = result.hasNext) }

            if (result.messages.any { it.id == messageId }) return true
            hasMore = result.hasNext
            beforeMessageId = result.messages.minOfOrNull { it.id }
        }

        return state.messages.any { it.id == messageId }
    }

    private suspend fun Syntax<ChatRoomState, ChatRoomSideEffect>.initEntryUnread(
        lastReadMessageId: Int?
    ) {
        if (lastReadMessageId == null) {
            reduce {
                state.copy(
                    unreadStartMessageId = null,
                    entryUnreadCount = 0
                )
            }
            postSideEffect(ChatRoomSideEffect.ScrollToBottom)
            return
        }

        var boundaryIndex = state.messages.indexOfFirst { it.id == lastReadMessageId }
        if (boundaryIndex == -1 && state.hasMore) {
            loadPagesUntilMessage(lastReadMessageId)
            boundaryIndex = state.messages.indexOfFirst { it.id == lastReadMessageId }
        }

        if (boundaryIndex == -1) {
            reduce {
                state.copy(
                    unreadStartMessageId = null,
                    entryUnreadCount = 0
                )
            }
            postSideEffect(ChatRoomSideEffect.ScrollToBottom)
            return
        }

        val entryUnreadCount = state.messages
            .take(boundaryIndex)
            .count { !it.isFromMe }

        if (entryUnreadCount <= 0) {
            reduce {
                state.copy(
                    unreadStartMessageId = null,
                    entryUnreadCount = 0
                )
            }
            postSideEffect(ChatRoomSideEffect.ScrollToBottom)
            return
        }

        reduce {
            state.copy(
                unreadStartMessageId = lastReadMessageId,
                entryUnreadCount = entryUnreadCount
            )
        }
        postSideEffect(ChatRoomSideEffect.ScrollToUnread(lastReadMessageId))
    }

    private fun showLockedInfo(message: String) = intent {
        reduce { state.copy(snackbarState = SnackbarState(message)) }
    }

    private fun dismissSnackbar() = intent {
        reduce { state.copy(snackbarState = null) }
    }

    // 차단

    private fun showProfileOptions() = intent {
        reduce { state.copy(showProfileOptionsSheet = true) }
    }

    private fun dismissProfileOptions() = intent {
        reduce { state.copy(showProfileOptionsSheet = false) }
    }

    private fun toggleMute() = intent {
        val muted = !state.isMuted
        reduce { state.copy(isMuted = muted) }

        chatRepository.setMuted(roomId, muted)
            .onSuccess {
                reduce {
                    state.copy(snackbarState = SnackbarState(if (muted) "채팅방 알림을 껐습니다" else "채팅방 알림을 켰습니다"))
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        isMuted = !muted,
                        snackbarState = SnackbarState(error.message ?: "알림 변경에 실패했습니다")
                    )
                }
            }
    }

    private fun showBlockConfirmDialog() = intent {
        reduce { state.copy(showProfileOptionsSheet = false, showBlockConfirmDialog = true) }
    }

    private fun dismissBlockConfirmDialog() = intent {
        reduce { state.copy(showBlockConfirmDialog = false) }
    }

    private fun showUnblockConfirmDialog() = intent {
        reduce { state.copy(showProfileOptionsSheet = false, showUnblockConfirmDialog = true) }
    }

    private fun dismissUnblockConfirmDialog() = intent {
        reduce { state.copy(showUnblockConfirmDialog = false) }
    }

    private fun confirmBlockUser() = intent {
        val userId = state.otherUser?.id ?: return@intent
        reduce { state.copy(showBlockConfirmDialog = false) }

        blockUserUseCase(userId)
            .onSuccess { isBlocked ->
                reduce { state.copy(isBlocked = isBlocked) }
            }
            .onFailure { error ->
                reduce {
                    state.copy(snackbarState = SnackbarState(error.message ?: "차단에 실패했습니다"))
                }
            }
    }

    private fun confirmUnblockUser() = intent {
        val userId = state.otherUser?.id ?: return@intent
        reduce { state.copy(showUnblockConfirmDialog = false) }

        blockUserUseCase(userId)
            .onSuccess { isBlocked ->
                reduce {
                    state.copy(
                        isBlocked = isBlocked,
                        snackbarState = SnackbarState("차단이 해제되었습니다")
                    )
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(snackbarState = SnackbarState(error.message ?: "차단 해제에 실패했습니다"))
                }
            }
    }

    private fun isRoomVisible(): Boolean = ActiveChatRoomTracker.activeRoomId == roomId

    // 방이 보이면 스낵바, 나간 뒤면 토스트
    private suspend fun Syntax<ChatRoomState, ChatRoomSideEffect>.notifyTransfer(message: String) {
        if (isRoomVisible()) {
            reduce { state.copy(snackbarState = SnackbarState(message)) }
        } else {
            postSideEffect(ChatRoomSideEffect.ShowToast(message))
        }
    }
}
