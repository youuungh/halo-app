package com.ninezero.halo.feature.creator.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.dialog.ConfirmDialog
import com.ninezero.halo.core.ui.components.list.ListErrorState
import com.ninezero.halo.core.ui.components.loading.CenteredLoadingIndicator
import com.ninezero.halo.core.ui.components.loading.LoadingIndicatorSize
import com.ninezero.halo.feature.creator.presentation.CreatorApplicationIntent
import com.ninezero.halo.feature.creator.presentation.CreatorApplicationState

/** 신청 상태와 신청서, 신청 화면과 내 계정 시트에서 사용 */
@Composable
internal fun CreatorApplicationContent(
    state: CreatorApplicationState,
    onIntent: (CreatorApplicationIntent) -> Unit
) {
    when {
        state.isLoading -> CenteredLoadingIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 160.dp),
            size = LoadingIndicatorSize.Large
        )

        state.error != null -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 160.dp),
            contentAlignment = Alignment.Center
        ) {
            ListErrorState(
                title = "신청 정보를 불러오지 못했습니다",
                onRetry = { onIntent(CreatorApplicationIntent.LoadApplication) }
            )
        }

        state.application != null -> ApplicationStatusContent(
            application = state.application,
            isSubmitting = state.isSubmitting,
            onCancel = { onIntent(CreatorApplicationIntent.ShowCancelDialog) },
            onReapply = { onIntent(CreatorApplicationIntent.StartReapply) }
        )

        else -> ApplicationFormContent(
            reason = state.reason,
            portfolioUrl = state.portfolioUrl,
            isSubmitting = state.isSubmitting,
            onReasonChange = { onIntent(CreatorApplicationIntent.UpdateReason(it)) },
            onPortfolioUrlChange = { onIntent(CreatorApplicationIntent.UpdatePortfolioUrl(it)) },
            onSubmit = { onIntent(CreatorApplicationIntent.Submit) }
        )
    }

    if (state.showCancelDialog) {
        ConfirmDialog(
            title = "신청을 취소하시겠어요?",
            confirmText = "신청 취소",
            dismissText = "돌아가기",
            confirmTone = PillButtonTone.Destructive,
            onConfirm = { onIntent(CreatorApplicationIntent.ConfirmCancel) },
            onDismiss = { onIntent(CreatorApplicationIntent.DismissCancelDialog) }
        )
    }
}
