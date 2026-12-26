package com.ninezero.halo.core.ui.components.modifiers

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/** 뒤 화면 터치 방지 */
fun Modifier.blockTouches(): Modifier = pointerInput(Unit) { detectTapGestures { } }
