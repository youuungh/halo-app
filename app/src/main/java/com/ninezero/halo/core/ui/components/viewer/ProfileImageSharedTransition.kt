package com.ninezero.halo.core.ui.components.viewer

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.compositionLocalOf

/** 프로필 사진 morph용 SharedTransitionScope */
val LocalProfileImageTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** 프로필 사진 뷰어 표시 여부 */
val LocalProfileImageOverlayVisible = compositionLocalOf { false }

/** 프로필 사진·오버레이 공유 키 */
const val PROFILE_IMAGE_SHARED_KEY = "profile-image-viewer"
