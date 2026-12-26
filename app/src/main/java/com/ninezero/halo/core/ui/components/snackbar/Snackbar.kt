package com.ninezero.halo.core.ui.components.snackbar

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import dev.chrisbanes.haze.HazeState

/** 스낵바 내용 */
data class SnackbarState(
    val message: String,
    val actionLabel: String? = null,
    val secondaryActionLabel: String? = null,
    val persistent: Boolean = false,  // 직접 닫을 때까지 유지
    val isSystem: Boolean = false,  // 톱바 아래에 뜨는 새로고침 실패 안내
    val timestamp: Long = System.currentTimeMillis()
)

/** 보조 버튼을 포함한 스낵바 표시 값 */
data class CustomSnackbarVisuals(
    override val message: String,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
    val secondaryActionLabel: String? = null,
    val onSecondaryAction: (() -> Unit)? = null,
    val isSystem: Boolean = false
) : SnackbarVisuals

/** 기본 스낵바 위치, 하단 바·키보드 위 */
@Composable
fun DefaultSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,  // 없으면 불투명하게
    bottomBarPadding: Dp = 0.dp,  // 하단 바 높이, 키보드와 비교해 큰 값 사용
    applyWindowInsets: Boolean = true
) {
    // 시트에서도 이 화면의 스낵바를 띄울 수 있게 등록
    val snackbarRelay = LocalSnackbarRelay.current
    val relayScope = rememberCoroutineScope()
    DisposableEffect(snackbarRelay, hostState) {  // 탭이 바뀌면 다시 등록
        snackbarRelay.register(hostState, relayScope)
        onDispose { snackbarRelay.unregister(hostState) }
    }

    SnackbarPillHost(
        hostState = hostState,
        modifier = modifier,
        hazeState = hazeState,
        pillModifier = Modifier
            .then(
                if (applyWindowInsets) Modifier.windowInsetsPadding(
                    WindowInsets.ime.union(
                        WindowInsets.navigationBars.add(WindowInsets(bottom = bottomBarPadding))
                    )
                ) else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) { snackbarData ->
        val actionLabel = snackbarData.visuals.actionLabel
        val customVisuals = snackbarData.visuals as? CustomSnackbarVisuals
        val secondaryActionLabel = customVisuals?.secondaryActionLabel
        val hasAction = actionLabel != null || secondaryActionLabel != null

        Row(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(
                    start = 18.dp,
                    end = if (hasAction) 8.dp else 18.dp,
                    top = 8.dp,
                    bottom = 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = snackbarData.visuals.message,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier = Modifier
                    .weight(1f, fill = false)
                    // 두 줄이어도 아래쪽 옅은 배경에 걸리지 않게
                    .padding(vertical = 4.dp)
            )

            if (secondaryActionLabel != null) {
                SnackbarActionButton(secondaryActionLabel) {
                    customVisuals.onSecondaryAction?.invoke()
                    snackbarData.dismiss()
                }
            }
            if (actionLabel != null) SnackbarActionButton(actionLabel) { snackbarData.performAction() }
        }
    }
}

@Composable
private fun SnackbarActionButton(label: String, onClick: () -> Unit) {
    val hapticFeedback = LocalHapticFeedback.current
    TextButton(
        onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = Modifier
            .padding(start = 8.dp)
            .height(28.dp)
            .bounceClick(),
        shape = CircleShape,
        colors = ButtonDefaults.textButtonColors(
            containerColor = Color.White.copy(alpha = 0.15f),
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** SnackbarState 변경 시 표시 */
@Composable
fun SnackbarHandler(
    snackbarState: SnackbarState?,
    hostState: SnackbarHostState,
    onAction: () -> Unit = {},
    onSecondaryAction: () -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    val latestOnSecondaryAction by rememberUpdatedState(onSecondaryAction)
    val latestOnAction by rememberUpdatedState(onAction)
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(snackbarState?.timestamp) {
        snackbarState?.let { state ->
            hostState.currentSnackbarData?.dismiss()

            val result = hostState.showSnackbar(
                visuals = CustomSnackbarVisuals(
                    message = state.message,
                    actionLabel = state.actionLabel,
                    duration = when {
                        state.persistent -> SnackbarDuration.Indefinite
                        state.actionLabel != null || state.secondaryActionLabel != null -> SnackbarDuration.Long
                        else -> SnackbarDuration.Short
                    },
                    secondaryActionLabel = state.secondaryActionLabel,
                    onSecondaryAction = { latestOnSecondaryAction() },
                    isSystem = state.isSystem
                )
            )

            when (result) {
                SnackbarResult.ActionPerformed -> latestOnAction()
                SnackbarResult.Dismissed -> latestOnDismiss()
            }
        }
    }

    // 화면을 벗어나면 떠 있던 스낵바 제거
    val latestSnackbarState by rememberUpdatedState(snackbarState)
    DisposableEffect(Unit) {
        onDispose {
            latestSnackbarState?.let { s ->
                if (!s.persistent) latestOnDismiss()
            }
        }
    }
}

/** 메시지가 바뀌면 표시, 시트 안 안내용 */
@Composable
fun SnackbarHandler(
    message: String?,
    hostState: SnackbarHostState,
    onDismiss: () -> Unit
) {
    SnackbarHandler(
        snackbarState = remember(message) { message?.let { SnackbarState(it) } },
        hostState = hostState,
        onDismiss = onDismiss
    )
}
