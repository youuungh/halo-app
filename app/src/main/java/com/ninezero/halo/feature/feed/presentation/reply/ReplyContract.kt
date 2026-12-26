package com.ninezero.halo.feature.feed.presentation.reply

import android.net.Uri
import com.ninezero.halo.core.model.UserSummary
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.feature.feed.domain.model.Comment
import com.ninezero.halo.feature.feed.domain.model.Post
import com.ninezero.halo.feature.profile.domain.model.UserProfile

data class ReplyState(
    val post: Post? = null,
    val parentComment: Comment? = null,
    val isReplyToComment: Boolean = false,
    val myProfile: UserProfile? = null,
    val replyContent: String = "",
    val mentionUsers: List<UserSummary> = emptyList(),
    val isMentionLoading: Boolean = false,
    val selectedMediaUris: List<Uri> = emptyList(),
    val isSubmitting: Boolean = false,
    val snackbarState: SnackbarState? = null
)

sealed interface ReplyIntent {
    data class UpdateReplyContent(val content: String) : ReplyIntent
    data class SearchMention(val query: String?) : ReplyIntent  // null이면 목록 닫기
    data class AddMedia(val uris: List<Uri>) : ReplyIntent
    data class RemoveMedia(val uri: Uri) : ReplyIntent
    data object ClearAllMedia : ReplyIntent
    data object SubmitReply : ReplyIntent
    data object NavigateBack : ReplyIntent
    data object SnackbarDismissed : ReplyIntent
    data class ToggleAuthorFollow(val authorId: Int, val shouldFollow: Boolean) : ReplyIntent
}

sealed interface ReplySideEffect {
    data object NavigateBack : ReplySideEffect
    data object ReplySubmitted : ReplySideEffect
}
