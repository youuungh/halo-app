package com.ninezero.halo.core.ui.components.layout

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** 접히는 헤더의 높이와 스크롤 */
@Stable
class CollapsibleHeaderState(initialScrollOffset: Float = 0f) {
    companion object {
        val Saver: Saver<CollapsibleHeaderState, Float> = Saver(
            save = { it.scrollOffset },
            restore = { CollapsibleHeaderState(initialScrollOffset = it) }
        )
    }

    internal var headerHeight by mutableFloatStateOf(0f)
    internal var scrollOffset by mutableFloatStateOf(initialScrollOffset)  // 0 펼침, -headerHeight 접힘

    val isFullyExpanded: Boolean
        get() = scrollOffset >= -0.5f

    suspend fun expand() {
        animate(scrollOffset, 0f) { value, _ ->
            scrollOffset = value
        }
    }
}

@Composable
fun rememberCollapsibleHeaderState(): CollapsibleHeaderState =
    rememberSaveable(saver = CollapsibleHeaderState.Saver) { CollapsibleHeaderState() }
