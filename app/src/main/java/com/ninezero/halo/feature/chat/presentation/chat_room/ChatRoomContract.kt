package com.ninezero.halo.feature.chat.presentation.chat_room

import android.graphics.Bitmap
import android.net.Uri
import com.ninezero.halo.core.model.UserSummary
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.feature.chat.domain.model.Message

data class AttachmentState(
    val uri: Uri,
    val fileName: String = "",
    val fileSize: Long = 0L,
    val thumbnail: Bitmap? = null,
    val duration: Long = 0L         // 동영상 길이 ms
)

enum class EntryPhase {
    CACHE_CHECKING,  // 캐시 확인 중
    LOADING,         // 첫 페이지 로딩 중
    READY,           // 첫 페이지 반영 끝 또는 새 대화
    FAILED           // 첫 페이지 로드 실패
}

data class ChatRoomState(
    val roomId: Int = 0,  // 아직 방이 없으면 0
    val otherUser: UserSummary? = null,
    val otherUserLoaded: Boolean = false,  // 프로필을 새로 받았는지, 사진을 다시 요청할 때 사용
    val messages: List<Message> = emptyList(),
    val unreadStartMessageId: Int? = null,
    val entryUnreadCount: Int = 0,
    val messageInput: String = "",
    val entryPhase: EntryPhase = EntryPhase.CACHE_CHECKING,
    val error: String? = null,  // 첫 로드 실패 문구
    val isLoadingMore: Boolean = false,
    val isSending: Boolean = false,
    val hasMore: Boolean = true,
    val snackbarState: SnackbarState? = null,
    // 검색
    val isSearchMode: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<Message> = emptyList(),
    val currentSearchIndex: Int = 0,
    val isSearching: Boolean = false,
    val searchPage: Int = 1,
    val hasMoreSearchResults: Boolean = false,
    val searchTotalCount: Int = 0,
    // 삭제 확인
    val messageToDelete: Message? = null,
    val showDeleteDialog: Boolean = false,
    val isMuted: Boolean = false,
    // 차단
    val isBlocked: Boolean = false,
    val isBlockedByOther: Boolean = false,
    val blockStatusLoaded: Boolean = false,  // 서버 값을 받았으면 캐시로 덮어쓰지 않음
    val showProfileOptionsSheet: Boolean = false,
    val showBlockConfirmDialog: Boolean = false,
    val showUnblockConfirmDialog: Boolean = false,
    // 첨부
    val isAttachmentExpanded: Boolean = false,
    val selectedImages: List<AttachmentState> = emptyList(),
    val selectedVideo: AttachmentState? = null,
    val selectedFile: AttachmentState? = null,
    val downloadingFiles: Map<String, Float> = emptyMap(),  // fileUrl별 진행률
) {
    val hasAttachment: Boolean
        get() = selectedImages.isNotEmpty() || selectedVideo != null || selectedFile != null

    val canSend: Boolean
        get() = (messageInput.isNotBlank() || hasAttachment) && !isSending

    // 첫 페이지 로딩 중에는 이전 페이지를 부르지 않음
    val isEntryLoading: Boolean
        get() = entryPhase == EntryPhase.CACHE_CHECKING || entryPhase == EntryPhase.LOADING
}

sealed interface ChatRoomIntent {
    data object ScreenResumed : ChatRoomIntent
    data object LoadMoreMessages : ChatRoomIntent
    data object Retry : ChatRoomIntent
    data class MessageInputChanged(val text: String) : ChatRoomIntent
    data object SendMessage : ChatRoomIntent
    data class RetryFailedMessage(val clientTempId: String) : ChatRoomIntent
    data class CancelFailedMessage(val clientTempId: String) : ChatRoomIntent
    data class ShowDeleteDialog(val message: Message) : ChatRoomIntent
    data object DismissDeleteDialog : ChatRoomIntent
    data object ConfirmDeleteMessage : ChatRoomIntent
    data object NavigateBack : ChatRoomIntent
    data class PostLinkClicked(val postId: Int, val canAccess: Boolean) : ChatRoomIntent
    data class ProductLinkClicked(val productId: Int, val canAccess: Boolean) : ChatRoomIntent
    // 검색
    data object ToggleSearchMode : ChatRoomIntent
    data class SearchQueryChanged(val query: String) : ChatRoomIntent
    data object SearchMessages : ChatRoomIntent
    data object ClearSearch : ChatRoomIntent
    data object NavigateToPreviousResult : ChatRoomIntent
    data object NavigateToNextResult : ChatRoomIntent
    // 차단
    data object ShowProfileOptions : ChatRoomIntent
    data object DismissProfileOptions : ChatRoomIntent
    data object ToggleMute : ChatRoomIntent
    data object ShowBlockConfirmDialog : ChatRoomIntent
    data object DismissBlockConfirmDialog : ChatRoomIntent
    data object ShowUnblockConfirmDialog : ChatRoomIntent
    data object DismissUnblockConfirmDialog : ChatRoomIntent
    data object ConfirmBlockUser : ChatRoomIntent
    data object ConfirmUnblockUser : ChatRoomIntent
    data class ShowLockedInfo(val message: String) : ChatRoomIntent
    data object SnackbarDismissed : ChatRoomIntent
    // 첨부
    data object ToggleAttachmentExpanded : ChatRoomIntent
    data class AddImages(val uris: List<Uri>) : ChatRoomIntent
    data class RemoveImage(val index: Int) : ChatRoomIntent
    data class SetVideo(val uri: Uri) : ChatRoomIntent
    data object RemoveVideo : ChatRoomIntent
    data class SetFile(val uri: Uri) : ChatRoomIntent
    data object RemoveFile : ChatRoomIntent
    data class DownloadFile(val fileUrl: String, val fileName: String) : ChatRoomIntent
    data class CancelFileDownload(val fileUrl: String) : ChatRoomIntent
}

sealed interface ChatRoomSideEffect {
    data object NavigateBack : ChatRoomSideEffect
    data object ScrollToBottom : ChatRoomSideEffect
    data object HideKeyboard : ChatRoomSideEffect
    data class ScrollToMessage(val messageId: Int) : ChatRoomSideEffect
    data class ScrollToUnread(val lastReadMessageId: Int) : ChatRoomSideEffect
    data class NavigateToPostDetail(val postId: Int) : ChatRoomSideEffect
    data class NavigateToProductDetail(val productId: Int) : ChatRoomSideEffect
    data class ShowToast(val message: String) : ChatRoomSideEffect
}
