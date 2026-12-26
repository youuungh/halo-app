package com.ninezero.halo.feature.settings.presentation.my_account.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.button.PillButton
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.dialog.DialogCard
import com.ninezero.halo.core.ui.components.dialog.DialogText
import com.ninezero.halo.core.ui.components.toggle.HaloCheckbox

@Composable
internal fun DeleteAccountDialog(
    isAgreed: Boolean,
    onAgreementChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AgreementConfirmDialog(
        title = "계정을 삭제하시겠어요?",
        message = "삭제한 계정은 다시 로그인하거나 복구할 수 없습니다.\n" +
                "작성한 포스트와 댓글은 '탈퇴한 사용자'로 표시되어 남으며,\n" +
                "주문 및 결제 내역은 관계 법령에 따라 보관됩니다.",
        confirmText = "삭제하기",
        isAgreed = isAgreed,
        onAgreementChange = onAgreementChange,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
internal fun LeaveCreatorDialog(
    isAgreed: Boolean,
    onAgreementChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AgreementConfirmDialog(
        title = "크리에이터를 해제하시겠어요?",
        message = "판매 중인 상품이 모두 판매종료되고\n" +
                "멤버십 플랜이 비활성화됩니다.\n" +
                "커뮤니티 글과 멤버십 전용 글은 숨겨지며 재승인 시 복구됩니다.\n" +
                "해제 후 7일이 지나면 다시 신청할 수 있습니다.",
        confirmText = "해제하기",
        isAgreed = isAgreed,
        onAgreementChange = onAgreementChange,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
private fun AgreementConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    isAgreed: Boolean,
    onAgreementChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    DialogCard(onDismissRequest = onDismiss) { close ->
        DialogText(title = title, message = message)
        // 동의 체크박스
        Row(
            modifier = Modifier
                .padding(start = 16.dp, end = 20.dp, bottom = 20.dp)
                .clip(MaterialTheme.shapes.small)
                .clickable(
                    interactionSource = null,
                    indication = null
                ) { onAgreementChange(!isAgreed) }
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HaloCheckbox(checked = isAgreed, contentDescription = "동의함")
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "위 내용을 확인했으며 동의합니다",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillButton("취소", PillButtonTone.Neutral, { close(onDismiss) }, Modifier.weight(1f))
            PillButton(confirmText, PillButtonTone.Destructive, { close(onConfirm) }, Modifier.weight(1f), enabled = isAgreed)
        }
    }
}
