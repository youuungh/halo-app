package com.ninezero.halo.core.ui.components.button

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.loading.LoadingIndicator
import com.ninezero.halo.core.ui.components.loading.LoadingIndicatorSize
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.preview.HaloSurfacePreview
import com.ninezero.halo.core.ui.theme.GlassAccentBlue
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme

enum class PrimaryButtonStyle {
    Filled,
    Tonal,
    Destructive
}

/** 주 버튼 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PrimaryButtonStyle = PrimaryButtonStyle.Filled,
    isLoading: Boolean = false,
    enabled: Boolean = true
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val [fill, contentColor] = when {
        !enabled -> colorScheme.surfaceVariant to colorScheme.onSurfaceVariant
        style == PrimaryButtonStyle.Filled -> GlassAccentBlue to Color.White
        style == PrimaryButtonStyle.Destructive -> colorScheme.error to colorScheme.onError
        else -> colorScheme.onSurface.copy(alpha = if (isDark) 0.11f else 0.065f) to colorScheme.onSurface
    }
    val brightens = isDark || style != PrimaryButtonStyle.Tonal
    PillSurface(
        onClick = onClick,
        fill = fill,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        enabled = enabled && !isLoading,
        brightens = brightens
    ) { press ->
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (brightens) contentColor else contentColor.copy(alpha = 1f - PRESSED_TEXT_FADE * press)
        )
        ButtonLoadingIndicator(isLoading = isLoading, color = contentColor)
    }
}

/** 버튼 오른쪽 끝의 로딩 표시 */
@Composable
internal fun BoxScope.ButtonLoadingIndicator(isLoading: Boolean, color: Color) {
    if (!isLoading) return
    LoadingIndicator(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(end = 24.dp),
        size = LoadingIndicatorSize.Small,
        color = color
    )
}

/** 금액 카운터처럼 글자 대신 다른 내용을 넣는 주 버튼 */
@Composable
fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val contentColor = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    PillSurface(
        onClick = onClick,
        fill = if (enabled) GlassAccentBlue else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.height(48.dp),
        enabled = enabled && !isLoading
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
        ButtonLoadingIndicator(isLoading = isLoading, color = contentColor)
    }
}

@HaloLightDarkPreview
@Composable
private fun PrimaryButtonPreview() {
    HaloSurfacePreview {
        Column(modifier = Modifier.padding(16.dp)) {
            PrimaryButton(
                text = "보내기",
                onClick = {}
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row {
                PrimaryButton(
                    text = "장바구니",
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    style = PrimaryButtonStyle.Tonal
                )
                Spacer(modifier = Modifier.width(8.dp))
                PrimaryButton(
                    text = "구매하기",
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            PrimaryButton(
                text = "보내기",
                onClick = {},
                isLoading = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            PrimaryButton(
                text = "사용하기",
                onClick = {},
                enabled = false
            )
        }
    }
}
