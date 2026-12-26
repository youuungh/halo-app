package com.ninezero.halo.feature.profile.presentation.edit_profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.feature.profile.domain.model.UpdateProfileRequest
import com.ninezero.halo.feature.profile.domain.usecase.GetMyProfileUseCase
import com.ninezero.halo.feature.profile.domain.usecase.UpdateProfileUseCase
import com.ninezero.halo.feature.profile.domain.usecase.UploadAvatarUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.blockingIntent
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val getMyProfileUseCase: GetMyProfileUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase,
    private val uploadAvatarUseCase: UploadAvatarUseCase
) : ViewModel(), OrbitContainerHost<EditProfileState, EditProfileState, EditProfileSideEffect> {

    override val container: OrbitContainer<EditProfileState, EditProfileState, EditProfileSideEffect> =
        orbitContainer(EditProfileState(isLoading = true))

    init {
        loadProfile()
    }

    fun onIntent(intent: EditProfileIntent) {
        when (intent) {
            is EditProfileIntent.LoadProfile -> loadProfile()
            is EditProfileIntent.DisplayNameChanged -> updateDisplayName(intent.displayName)
            is EditProfileIntent.BioChanged -> updateBio(intent.bio)
            is EditProfileIntent.LocationChanged -> updateLocation(intent.location)
            is EditProfileIntent.WebsiteChanged -> updateWebsite(intent.website)
            is EditProfileIntent.AvatarSelected -> updateAvatar(intent.uri)
            is EditProfileIntent.SaveProfile -> saveProfile()
            is EditProfileIntent.NavigateBack -> navigateBack()
            is EditProfileIntent.ConfirmExit -> confirmExit()
            is EditProfileIntent.DismissExitConfirm -> dismissExitConfirm()
            is EditProfileIntent.SnackbarDismissed -> dismissSnackbar()
        }
    }

    private fun dismissSnackbar() = intent {
        reduce { state.copy(snackbarState = null) }
    }

    private fun loadProfile() = intent {
        reduce { state.copy(isLoading = true, error = null) }

        getMyProfileUseCase()
            .onSuccess { profile ->
                reduce {
                    state.copy(
                        displayName = profile.displayName,
                        bio = profile.bio ?: "",
                        avatarUrl = profile.avatarUrl,
                        location = profile.location ?: "",
                        website = profile.website ?: "",
                        isLoading = false,
                        originalDisplayName = profile.displayName,
                        originalBio = profile.bio ?: "",
                        originalLocation = profile.location ?: "",
                        originalWebsite = profile.website ?: ""
                    )
                }
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        isLoading = false,
                        error = error.message ?: "프로필을 불러올 수 없습니다"
                    )
                }
            }
    }

    private fun updateDisplayName(displayName: String) = blockingIntent {
        if (displayName.length > 30) return@blockingIntent
        reduce {
            state.copy(
                displayName = displayName,
                displayNameError = null
            )
        }
    }

    private fun updateBio(bio: String) = blockingIntent {
        if (bio.length > 300) return@blockingIntent
        reduce { state.copy(bio = bio) }
    }

    private fun updateLocation(location: String) = blockingIntent {
        if (location.length > 100) return@blockingIntent
        reduce { state.copy(location = location) }
    }

    private fun updateWebsite(website: String) = blockingIntent {
        if (website.length > 200) return@blockingIntent
        reduce {
            state.copy(
                website = website,
                websiteError = null
            )
        }
    }

    private fun updateAvatar(uri: Uri) = intent {
        reduce { state.copy(selectedAvatarUri = uri) }
    }

    private fun saveProfile() = intent {
        var hasError = false

        if (state.displayName.isBlank()) {
            reduce { state.copy(displayNameError = "닉네임을 입력해주세요") }
            hasError = true
        }

        if (state.website.isNotBlank() &&
            !state.website.startsWith("http://") &&
            !state.website.startsWith("https://")
        ) {
            reduce { state.copy(websiteError = "http:// 또는 https://로 시작해야 합니다") }
            hasError = true
        }

        if (hasError) return@intent

        reduce { state.copy(isSaving = true) }

        // 프로필 사진 업로드
        var avatarUploadFailed = false
        state.selectedAvatarUri?.let { uri ->
            uploadAvatarUseCase(uri)
                .onSuccess { profile ->
                    reduce { state.copy(avatarUrl = profile.avatarUrl) }
                }
                .onFailure { error ->
                    avatarUploadFailed = true
                    reduce {
                        state.copy(
                            snackbarState = SnackbarState(
                                error.message ?: "프로필 사진 업로드에 실패했습니다"
                            )
                        )
                    }
                }
        }

        // 프로필 사진이 실패해도 나머지는 저장
        val request = UpdateProfileRequest(
            displayName = state.displayName,
            bio = state.bio.trim(),
            location = state.location.trim(),
            website = state.website.trim()
        )

        updateProfileUseCase(request)
            .onSuccess {
                reduce { state.copy(isSaving = false) }
                if (avatarUploadFailed) {
                    postSideEffect(EditProfileSideEffect.ShowToast("프로필은 저장했지만 프로필 사진 업로드에 실패했습니다"))
                }
                postSideEffect(EditProfileSideEffect.NavigateBack)
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        isSaving = false,
                        snackbarState = SnackbarState(
                            error.message ?: "프로필 저장에 실패했습니다"
                        )
                    )
                }
            }
    }

    private fun navigateBack() = intent {
        if (state.hasChanges) {
            reduce { state.copy(showExitConfirmDialog = true) }
        } else {
            postSideEffect(EditProfileSideEffect.NavigateBack)
        }
    }

    private fun confirmExit() = intent {
        reduce { state.copy(showExitConfirmDialog = false) }
        postSideEffect(EditProfileSideEffect.NavigateBack)
    }

    private fun dismissExitConfirm() = intent {
        reduce { state.copy(showExitConfirmDialog = false) }
    }
}
