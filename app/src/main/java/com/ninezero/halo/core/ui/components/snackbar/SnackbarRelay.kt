package com.ninezero.halo.core.ui.components.snackbar

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.staticCompositionLocalOf
import com.ninezero.halo.core.util.showToast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 시트 안에서도 화면 스낵바로 띄우는 중계 */
@Stable
class SnackbarRelay {
    // 띄운 쪽이 사라져도 스낵바가 남도록 화면 scope 사용
    private class Entry(val hostState: SnackbarHostState, val scope: CoroutineScope)

    private val stack = mutableStateListOf<Entry>()
    private val noticeHosts = mutableStateListOf<SnackbarHostState>()

    val current: SnackbarHostState? get() = stack.lastOrNull()?.hostState

    fun register(hostState: SnackbarHostState, scope: CoroutineScope) {
        stack.removeAll { it.hostState == hostState }
        stack.add(Entry(hostState, scope))
    }

    fun unregister(hostState: SnackbarHostState) {
        stack.removeAll { it.hostState == hostState }
    }

    /** 톱바 아래에 시스템 안내를 띄우는 host 등록 */
    fun registerNotice(hostState: SnackbarHostState) {
        noticeHosts.add(hostState)
    }

    fun unregisterNotice(hostState: SnackbarHostState) {
        noticeHosts.remove(hostState)
    }

    fun hasNotice(hostState: SnackbarHostState): Boolean = hostState in noticeHosts

    /** 현재 화면에 스낵바 표시, 등록된 host가 없으면 false */
    fun show(message: String): Boolean {
        val entry = stack.lastOrNull() ?: return false
        entry.hostState.currentSnackbarData?.dismiss()
        entry.scope.launch { entry.hostState.showSnackbar(message) }
        return true
    }
}

/** 스낵바 표시, 등록된 host가 없으면 토스트 */
fun SnackbarRelay.showOrToast(context: Context, message: String) {
    if (!show(message)) context.showToast(message)
}

val LocalSnackbarRelay = staticCompositionLocalOf { SnackbarRelay() }
