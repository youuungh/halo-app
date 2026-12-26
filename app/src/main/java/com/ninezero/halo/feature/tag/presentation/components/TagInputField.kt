package com.ninezero.halo.feature.tag.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.input.InputClearButton
import com.ninezero.halo.core.ui.components.input.inputBorder
import com.ninezero.halo.core.ui.components.input.limitInput
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme

private const val MAX_TAG_LENGTH = 20

/** 태그 입력 필드 */
@Composable
fun TagInputField(
    value: String,
    onValueChange: (String) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "태그 입력",
    buttonText: String = "추가",
    isPlainButton: Boolean = false,
    enabled: Boolean = true
) {
    val isAddEnabled = enabled && value.isNotBlank() && value.length <= MAX_TAG_LENGTH

    // 힌트와 입력 글자의 높이를 맞춤
    val inputTextStyle = MaterialTheme.typography.bodyMedium.copy(
        color = MaterialTheme.colorScheme.onSurface,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None
        ),
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .inputBorder(MaterialTheme.shapes.small)
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small
            )
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "#",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        BasicTextField(
            value = value,
            onValueChange = { newValue ->
                // 공백·# 제거
                val filtered = newValue.replace(Regex("[\\s#]"), "")
                onValueChange(limitInput(value, filtered, MAX_TAG_LENGTH))
            },
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            enabled = enabled,
            textStyle = inputTextStyle,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = { if (isAddEnabled) onAddClick() }
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = inputTextStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    innerTextField()
                }
            }
        )

        if (value.isNotEmpty() && enabled) {
            Spacer(modifier = Modifier.width(8.dp))
            InputClearButton(onClick = { onValueChange("") })
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(
                    when {
                        !isAddEnabled -> MaterialTheme.colorScheme.surfaceVariant
                        isPlainButton -> MaterialTheme.colorScheme.surfaceVariant
                        else -> MaterialTheme.colorScheme.inverseSurface
                    }
                )
                .clickable(enabled = isAddEnabled, onClick = onAddClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = buttonText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = when {
                    !isAddEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    isPlainButton -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.inverseOnSurface
                }
            )
        }

        Spacer(modifier = Modifier.width(4.dp))
    }
}

@HaloLightDarkPreview
@Composable
private fun TagInputFieldPreview() {
    HaloTheme {
        Surface {
            TagInputField(
                value = "일상",
                onValueChange = {},
                onAddClick = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun TagInputFieldEmptyPreview() {
    HaloTheme {
        Surface {
            TagInputField(
                value = "",
                onValueChange = {},
                onAddClick = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
