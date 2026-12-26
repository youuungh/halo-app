package com.ninezero.halo.core.ui.components.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.button.PillButton
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.media.Avatar
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.preview.HaloPreview

/** 확인 다이얼로그, 버튼이 셋이면 위아래로 쌓음 */
@Composable
fun ConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    profileImageUrl: String? = null,
    title: String? = null,
    message: String? = null,
    confirmText: String = "확인",
    dismissText: String = "취소",
    neutralText: String? = null,
    confirmTone: PillButtonTone = PillButtonTone.Accent,  // 지우거나 끊는 버튼은 빨강
    dismissTone: PillButtonTone = PillButtonTone.Neutral,
    onNeutral: (() -> Unit)? = null
) {
    DialogCard(onDismissRequest = onNeutral ?: onDismiss) { close ->
        DialogText(profileImageUrl = profileImageUrl, title = title, message = message)
        if (neutralText != null && onNeutral != null) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PillButton(confirmText, confirmTone, { close(onConfirm) }, Modifier.fillMaxWidth())
                PillButton(dismissText, dismissTone, { close(onDismiss) }, Modifier.fillMaxWidth())
                PillButton(neutralText, PillButtonTone.Neutral, { close(onNeutral) }, Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PillButton(dismissText, dismissTone, { close(onDismiss) }, Modifier.weight(1f))
                PillButton(confirmText, confirmTone, { close(onConfirm) }, Modifier.weight(1f))
            }
        }
    }
}

/** 확인창 위쪽 사진·제목·설명, 왼쪽 정렬 */
@Composable
internal fun DialogText(profileImageUrl: String? = null, title: String? = null, message: String? = null) {
    Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
        if (profileImageUrl != null) {
            Avatar(model = profileImageUrl, size = 48.dp, contentDescription = "프로필 이미지")
            Spacer(modifier = Modifier.height(14.dp))
        }
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (message != null) {
            if (title != null) Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun ConfirmDialogTitleOnlyPreview() {
    ConfirmDialogPreviewContainer {
        ConfirmDialog(
            title = "타이틀타이틀타이틀타이틀타이틀",
            confirmText = "확인",
            onConfirm = {},
            onDismiss = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun ConfirmDialogMessageOnlyPreview() {
    ConfirmDialogPreviewContainer {
        ConfirmDialog(
            message = "내용내용내용내용내용내용내용내용내용",
            confirmText = "확인",
            onConfirm = {},
            onDismiss = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun ConfirmDialogBothPreview() {
    ConfirmDialogPreviewContainer {
        ConfirmDialog(
            title = "타이틀타이틀타이틀타이틀타이틀",
            message = "내용내용내용내용내용내용내용내용내용",
            confirmText = "확인",
            onConfirm = {},
            onDismiss = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun ConfirmDialogThreeButtonsPreview() {
    ConfirmDialogPreviewContainer {
        ConfirmDialog(
            title = "임시 저장할까요?",
            confirmText = "저장",
            dismissText = "저장 안 함",
            neutralText = "계속 수정",
            dismissTone = PillButtonTone.Destructive,
            onConfirm = {},
            onDismiss = {},
            onNeutral = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun ConfirmDialogWithProfileImagePreview() {
    ConfirmDialogPreviewContainer {
        ConfirmDialog(
            profileImageUrl = "https://picsum.photos/100",
            title = "사용자님을 차단하시겠어요?",
            confirmText = "차단",
            dismissText = "취소",
            confirmTone = PillButtonTone.Destructive,
            onConfirm = {},
            onDismiss = {}
        )
    }
}

@Composable
private fun ConfirmDialogPreviewContainer(
    content: @Composable () -> Unit
) {
    HaloPreview {
        content()
    }
}
