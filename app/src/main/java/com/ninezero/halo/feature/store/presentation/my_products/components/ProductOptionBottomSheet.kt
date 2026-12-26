package com.ninezero.halo.feature.store.presentation.my_products.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.bottomsheet.BottomSheetMenuItemData
import com.ninezero.halo.core.ui.components.bottomsheet.BottomSheetMenuItemGroup
import com.ninezero.halo.core.ui.components.bottomsheet.FloatingBottomSheet
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme

@Composable
fun ProductOptionBottomSheet(
    isDiscontinued: Boolean,
    isSoldOut: Boolean,
    hasDeal: Boolean,
    onDismiss: () -> Unit,
    onSetDeal: () -> Unit,
    onClearDeal: () -> Unit,
    onToggleStatus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val errorColor = MaterialTheme.colorScheme.error

    FloatingBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier
    ) {
        Column {
            // 타임딜 + 판매 상태
            val manageItems = buildList {
                // 예약된 타임딜도 취소 가능
                add(
                    BottomSheetMenuItemData(
                        text = if (hasDeal) "타임딜 해제" else "타임딜 설정",
                        iconRes = R.drawable.ic_timer,
                        onClick = {
                            if (hasDeal) onClearDeal() else onSetDeal()
                            onDismiss()
                        }
                    )
                )
                // 품절 상품은 재고로만 관리
                if (!isSoldOut) {
                    add(
                        BottomSheetMenuItemData(
                            text = if (isDiscontinued) "판매 재개" else "판매 종료",
                            iconRes = if (isDiscontinued) R.drawable.ic_play else R.drawable.ic_pause,
                            onClick = {
                                onToggleStatus()
                                onDismiss()
                            }
                        )
                    )
                }
            }
            BottomSheetMenuItemGroup(items = manageItems)

            BottomSheetMenuItemGroup(
                items = listOf(
                    BottomSheetMenuItemData(
                        text = "수정",
                        iconRes = R.drawable.ic_edit,
                        onClick = {
                            onEdit()
                            onDismiss()
                        }
                    ),
                    BottomSheetMenuItemData(
                        text = "삭제",
                        iconRes = R.drawable.ic_delete,
                        onClick = {
                            onDelete()
                            onDismiss()
                        },
                        textColor = errorColor,
                        iconTint = errorColor
                    )
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun ProductOptionBottomSheetPreview() {
    HaloTheme {
        val errorColor = MaterialTheme.colorScheme.error
        Column {
            BottomSheetMenuItemGroup(
                items = listOf(
                    BottomSheetMenuItemData(text = "타임딜 설정", iconRes = R.drawable.ic_timer, onClick = {}),
                    BottomSheetMenuItemData(text = "판매 종료", iconRes = R.drawable.ic_pause, onClick = {})
                )
            )
            BottomSheetMenuItemGroup(
                items = listOf(
                    BottomSheetMenuItemData(text = "수정", iconRes = R.drawable.ic_edit, onClick = {}),
                    BottomSheetMenuItemData(
                        text = "삭제",
                        iconRes = R.drawable.ic_delete,
                        onClick = {},
                        textColor = errorColor,
                        iconTint = errorColor
                    )
                )
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun ProductOptionBottomSheetDealActivePreview() {
    HaloTheme {
        val errorColor = MaterialTheme.colorScheme.error
        Column {
            BottomSheetMenuItemGroup(
                items = listOf(
                    BottomSheetMenuItemData(text = "타임딜 해제", iconRes = R.drawable.ic_timer, onClick = {}),
                    BottomSheetMenuItemData(text = "판매 재개", iconRes = R.drawable.ic_play, onClick = {})
                )
            )
            BottomSheetMenuItemGroup(
                items = listOf(
                    BottomSheetMenuItemData(text = "수정", iconRes = R.drawable.ic_edit, onClick = {}),
                    BottomSheetMenuItemData(
                        text = "삭제",
                        iconRes = R.drawable.ic_delete,
                        onClick = {},
                        textColor = errorColor,
                        iconTint = errorColor
                    )
                )
            )
        }
    }
}
