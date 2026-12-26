package com.ninezero.halo.core.ui.components.dialog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.button.PillButton
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.preview.HaloPreview

/** 알림 다이얼로그, 버튼 하나 */
@Composable
fun AlertDialog(
    title: String? = null,
    message: String? = null,
    onDismiss: () -> Unit
) {
    DialogCard(onDismissRequest = onDismiss) { close ->
        DialogText(title = title, message = message)
        PillButton(
            text = "확인",
            tone = PillButtonTone.Neutral,
            onClick = { close(onDismiss) },
            modifier = Modifier
                .padding(horizontal = 14.dp)
                .fillMaxWidth()
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun AlertDialogTitleOnlyPreview() {
    AlertDialogPreviewContainer {
        AlertDialog(
            title = "알림",
            onDismiss = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun AlertDialogMessageOnlyPreview() {
    AlertDialogPreviewContainer {
        AlertDialog(
            message = "저장되었습니다.",
            onDismiss = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun AlertDialogBothPreview() {
    AlertDialogPreviewContainer {
        AlertDialog(
            title = "알림",
            message = "변경사항이 저장되었습니다.",
            onDismiss = {}
        )
    }
}

@Composable
private fun AlertDialogPreviewContainer(
    content: @Composable () -> Unit
) {
    HaloPreview {
        content()
    }
}
