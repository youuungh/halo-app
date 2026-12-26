package com.ninezero.halo.feature.feed.presentation.comment_detail

import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.feature.feed.domain.model.Comment
import com.ninezero.halo.feature.feed.domain.model.Post
import com.ninezero.halo.feature.feed.presentation.BlockTargetUser
import com.ninezero.halo.feature.feed.presentation.CommentSortType
import com.ninezero.halo.feature.feed.presentation.UnavailablePostReason

data class CommentDetailState(
    // 내 정보
    val myUserId: Int? = null,
    val isCurrentUserCreator: Boolean = false,
    // 알림 진입
    val highlightAnchor: Boolean = false,
    // 답글 알림으로 들어온 경우 강조할 답글
    val highlightReplyId: Int? = null,
    // 조상 체인
    val parentChain: List<Comment> = emptyList(),
    // 누른 댓글
    val parentComment: Comment? = null,
    val isParentLoading: Boolean = true,  // 처음부터 true여야 스크롤 위치가 맞음
    // 원본 포스트
    val post: Post? = null,
    val isPostLoading: Boolean = true,
    val unavailablePost: UnavailablePostReason? = null,
    // 답글 목록
    val replies: List<Comment> = emptyList(),
    val pendingReplies: List<Comment> = emptyList(),  // 업로드 중인 답글
    val isRepliesLoading: Boolean = true,
    val repliesError: String? = null,
    val repliesPage: Int = 1,
    val hasMoreReplies: Boolean = true,
    val isRefreshing: Boolean = false,
    val repliesSortBy: CommentSortType = CommentSortType.POPULAR,
    val isChangingSort: Boolean = false,  // 정렬 변경 중, 정렬 버튼과 입력창은 유지
    // 댓글 시트
    val showCommentOptionsSheet: Boolean = false,
    val selectedComment: Comment? = null,
    // 포스트 시트
    val showPostOptionsSheet: Boolean = false,
    // 차단 다이얼로그
    val showBlockConfirmDialog: Boolean = false,
    val blockTargetUser: BlockTargetUser? = null,
    val showBlockCompletedDialog: Boolean = false,
    val snackbarState: SnackbarState? = null
)

sealed interface CommentDetailIntent {
    data object RefreshReplies : CommentDetailIntent
    data object NavigateBack : CommentDetailIntent
    data object NavigateToReply : CommentDetailIntent
    // 포스트 상호작용
    data object LikePost : CommentDetailIntent
    data object UnlikePost : CommentDetailIntent
    // 부모 댓글 상호작용
    data object LikeParentComment : CommentDetailIntent
    data object UnlikeParentComment : CommentDetailIntent
    // 답글
    data object LoadMoreReplies : CommentDetailIntent
    data class ChangeSortType(val sortType: CommentSortType) : CommentDetailIntent
    // 답글 상호작용
    data class LikeReply(val commentId: Int) : CommentDetailIntent
    data class UnlikeReply(val commentId: Int) : CommentDetailIntent
    data class FollowAuthor(val authorId: Int) : CommentDetailIntent
    data class UnfollowAuthor(val authorId: Int) : CommentDetailIntent
    // 댓글 옵션
    data class ShowCommentOptions(val comment: Comment) : CommentDetailIntent
    data object DismissCommentOptions : CommentDetailIntent
    data object DeleteComment : CommentDetailIntent
    data object BookmarkComment : CommentDetailIntent
    // 포스트 옵션
    data object ShowPostOptions : CommentDetailIntent
    data object DismissPostOptions : CommentDetailIntent
    data object EditPost : CommentDetailIntent
    data object DeletePost : CommentDetailIntent
    data object PinPost : CommentDetailIntent
    data object BookmarkPost : CommentDetailIntent
    // 차단 다이얼로그
    data object BlockCommentAuthor : CommentDetailIntent
    data object BlockPostAuthor : CommentDetailIntent
    data object DismissBlockConfirmDialog : CommentDetailIntent
    data object ConfirmBlockUser : CommentDetailIntent
    data object DismissBlockCompletedDialog : CommentDetailIntent
    data class NavigateToUserProfile(val userId: Int) : CommentDetailIntent
    data class NavigateToCommentDetail(val commentId: Int) : CommentDetailIntent
    data object NavigateToPost : CommentDetailIntent
    data object SnackbarDismissed : CommentDetailIntent
}

sealed interface CommentDetailSideEffect {
    data object NavigateBack : CommentDetailSideEffect
    data class NavigateToUserProfile(val userId: Int) : CommentDetailSideEffect
    data class NavigateToCommentDetail(val commentId: Int) : CommentDetailSideEffect
    data class NavigateToPost(val postId: Int) : CommentDetailSideEffect
    data class NavigateToReply(val postId: Int, val parentCommentId: Int) : CommentDetailSideEffect
    data class NavigateToEditPost(val postId: Int) : CommentDetailSideEffect
}
