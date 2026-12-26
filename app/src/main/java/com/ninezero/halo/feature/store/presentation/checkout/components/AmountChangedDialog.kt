package com.ninezero.halo.feature.store.presentation.checkout.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.button.PillButton
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.dialog.DialogCard
import com.ninezero.halo.core.ui.components.dialog.DialogText
import com.ninezero.halo.core.ui.components.section.HaloDivider
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.util.toFormattedPrice

/** 결제 금액 변경 확인창 */
@Composable
fun AmountChangedDialog(
    before: Long,
    after: Long,
    onDismiss: () -> Unit
) {
    DialogCard(onDismissRequest = onDismiss) { close ->
        DialogText(title = "결제 금액이 바뀌었습니다", message = "확인하고 다시 결제해주세요")
        HaloDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AmountRow(label = "이전 금액") {
                Text(
                    text = before.toFormattedPrice(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = TextDecoration.LineThrough
                )
            }
            AmountRow(label = "바뀐 금액") {
                Text(
                    text = after.toFormattedPrice(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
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

@Composable
private fun AmountRow(label: String, amount: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        amount()
    }
}

@HaloLightDarkPreview
@Composable
private fun AmountChangedDialogPreview() {
    HaloTheme {
        AmountChangedDialog(before = 21_900L, after = 28_200L, onDismiss = {})
    }
}
