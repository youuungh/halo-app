package com.ninezero.halo.core.ui.components.button

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.modifiers.ShrinkSwap
import kotlinx.coroutines.delay

private const val COPIED_MILLIS = 1400L

/** 복사했음을 잠깐 알리고 스스로 꺼지는 상태 */
@Composable
fun rememberCopiedState(): MutableState<Boolean> {
    val isCopied = remember { mutableStateOf(false) }
    LaunchedEffect(isCopied.value) {
        if (isCopied.value) {
            delay(COPIED_MILLIS)
            isCopied.value = false
        }
    }
    return isCopied
}

/** 복사 아이콘, 복사하면 잠깐 체크로 */
@Composable
fun CopyIcon(
    isCopied: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    ShrinkSwap(targetState = isCopied) { copied ->
        Icon(
            painter = painterResource(if (copied) R.drawable.ic_check else R.drawable.ic_copy),
            contentDescription = contentDescription,
            modifier = modifier,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
