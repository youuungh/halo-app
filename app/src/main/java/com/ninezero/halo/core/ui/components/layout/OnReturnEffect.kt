package com.ninezero.halo.core.ui.components.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** 화면에 돌아왔을 때만 실행 */
@Composable
fun OnReturnEffect(onReturn: () -> Unit) {  // 첫 진입은 제외
    // 화면을 떠났다 돌아와도 유지되도록 저장
    var hasEntered by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (hasEntered) onReturn() else hasEntered = true
    }
}
