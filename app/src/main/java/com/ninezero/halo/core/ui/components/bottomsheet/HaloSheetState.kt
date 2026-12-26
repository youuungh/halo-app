package com.ninezero.halo.core.ui.components.bottomsheet

import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable

private val SheetValues = setOf(SheetValue.Hidden, SheetValue.Expanded)

/** 반 열림 없이 닫힘·펼침만 쓰는 시트 상태 */
@Composable
fun rememberHaloSheetState(
    confirmValueChange: (SheetValue) -> Boolean = { true }
): SheetState = rememberBottomSheetState(SheetValue.Hidden, SheetValues, confirmValueChange)
