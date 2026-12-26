package com.ninezero.halo.core.ui.components.dialog

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ninezero.halo.core.ui.theme.DarkDialogColor
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch

private val DialogShape = RoundedCornerShape(34.dp)

/** 확인창 바탕, close는 닫힌 뒤 동작 실행 */
@Composable
internal fun DialogCard(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.(close: (() -> Unit) -> Unit) -> Unit
) {
    val scale = remember { Animatable(0.86f) }
    val alpha = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, spring(0.72f, 420f)) }
        alpha.animateTo(1f, tween(140))
    }
    val close: (() -> Unit) -> Unit = { action ->
        if (!closing) {
            closing = true
            scope.launch {
                launch { scale.animateTo(0.94f, tween(140)) }
                alpha.animateTo(0f, tween(140))
                action()
            }
        }
    }
    Dialog(
        onDismissRequest = { close(onDismissRequest) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                }
                .clip(DialogShape)
                .background(if (LocalIsDarkTheme.current) DarkDialogColor else Color.White)
                .padding(top = 24.dp, bottom = 14.dp)
        ) {
            content(close)
        }
    }
}
