package com.ninezero.halo.core.ui.components.post

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** 포스트·댓글의 프로필 사진과 글 위치 값 */
object PostLayout {
    val SidePadding = 8.dp
    val AvatarSize = 40.dp
    val AvatarSpacing = 12.dp
    val ContentStart = SidePadding + AvatarSize + AvatarSpacing

    // 프로필 사진 아래로 이어지는 선
    val LineWidth = 1.5.dp
    val LineStart = SidePadding + (AvatarSize - LineWidth) / 2
    val lineColor: Color
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
}
