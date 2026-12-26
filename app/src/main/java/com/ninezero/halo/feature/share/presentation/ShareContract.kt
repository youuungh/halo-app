package com.ninezero.halo.feature.share.presentation

import com.ninezero.halo.core.model.UserSummary
import com.ninezero.halo.feature.share.domain.model.ShareResult

data class ShareState(
    val searchQuery: String = "",
    val followingUsers: List<UserSummary> = emptyList(),
    val filteredUsers: List<UserSummary> = emptyList(),
    val selectedUserIds: Set<Int> = emptySet(),
    val message: String = "",
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    // 중복 공유 방지용 id
    val shareTempId: String? = null,
    val shareTempTarget: String? = null,  // 받는 대상이 바뀌면 새 id 사용
    // 함께 보내는 메시지의 중복 방지용 id
    val messageTempId: String? = null,
    val shareTempMessage: String? = null  // 메시지가 바뀌면 새 id 사용
)

sealed interface ShareIntent {
    data object LoadFollowing : ShareIntent
    data class SearchUsers(val query: String) : ShareIntent
    data class ToggleUser(val userId: Int) : ShareIntent
    data class UpdateMessage(val text: String) : ShareIntent
    data class SharePost(val postId: Int) : ShareIntent
    data class ShareProduct(val productId: Int) : ShareIntent
    data object Reset : ShareIntent
}

sealed interface ShareSideEffect {
    data class ShareSuccess(val result: ShareResult) : ShareSideEffect
    data class ShareError(val message: String) : ShareSideEffect
}
