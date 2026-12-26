package com.ninezero.halo.feature.store.presentation.create_review

import android.net.Uri
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState

data class CreateReviewState(
    val productId: Int = 0,
    val orderId: Int = 0,
    val productName: String = "",
    val productImageUrl: String? = null,
    val rating: Int = 0,
    val content: String = "",
    val selectedMediaUris: List<Uri> = emptyList(),
    val isImagesLoading: Boolean = false,  // 기존 사진을 받기 전에는 사진 편집 막음
    val imagesError: String? = null,
    val isSubmitting: Boolean = false,
    val snackbarState: SnackbarState? = null,
    val isEditMode: Boolean = false,
    val editReviewId: Int? = null,
    val myAvatarUrl: String? = null,
    val myDisplayName: String = "",
    // 나가기 확인용 처음 값
    val initialRating: Int = 0,
    val initialContent: String = "",
    val initialMediaUris: List<Uri> = emptyList(),
    val showExitConfirmDialog: Boolean = false
) {
    val canEditImages: Boolean
        get() = !isImagesLoading && imagesError == null
    val hasUnsavedChanges: Boolean
        get() = rating != initialRating || content != initialContent || selectedMediaUris != initialMediaUris
}

sealed interface CreateReviewIntent {
    data object NavigateBack : CreateReviewIntent
    data object ConfirmExit : CreateReviewIntent
    data object DismissExitConfirm : CreateReviewIntent
    data class UpdateRating(val rating: Int) : CreateReviewIntent
    data class UpdateContent(val content: String) : CreateReviewIntent
    data class AddMedia(val uris: List<Uri>) : CreateReviewIntent
    data class RemoveMedia(val uri: Uri) : CreateReviewIntent
    data object RetryLoadImages : CreateReviewIntent
    data object Submit : CreateReviewIntent
    data object SnackbarDismissed : CreateReviewIntent
}

sealed interface CreateReviewSideEffect {
    data object NavigateBack : CreateReviewSideEffect
    data object ReviewSaved : CreateReviewSideEffect
}
