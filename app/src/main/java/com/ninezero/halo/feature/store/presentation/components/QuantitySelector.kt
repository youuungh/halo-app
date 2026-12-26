package com.ninezero.halo.feature.store.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.modifiers.bringIntoViewOnFocus

@Composable
fun QuantitySelector(
    quantity: Int,
    maxStock: Int,
    onQuantityChange: (Int) -> Unit,
    onQuantityLimit: (maxStock: Int) -> Unit,  // 재고보다 많이 입력했을 때 호출
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    bottomReservedSpace: Dp = 0.dp,
    buttonShape: Shape = RoundedCornerShape(6.dp),
    buttonSize: Dp = 36.dp,
    fieldWidth: Dp = 48.dp,
    buttonColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge
) {
    var isFocused by remember { mutableStateOf(false) }
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = "$quantity", selection = TextRange("$quantity".length)))
    }
    // 입력 중이 아닐 때만 바깥 값 반영
    LaunchedEffect(quantity) {
        if (!isFocused) {
            textFieldValue = TextFieldValue("$quantity", TextRange("$quantity".length))
        }
    }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (showLabel) Arrangement.SpaceBetween else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showLabel) {
            Text(
                text = "수량",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // 감소 버튼
            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .clip(buttonShape)
                    .background(buttonColor)
                    .clickable(
                        enabled = quantity > 1,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true)
                    ) {
                        onQuantityChange(quantity - 1)
                        focusManager.clearFocus()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_minus),
                    contentDescription = "감소",
                    modifier = Modifier.size(buttonSize / 2),
                    tint = if (quantity > 1) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    }
                )
            }

            // 수량 입력
            Box(
                modifier = Modifier
                    .then(
                        if (isFocused) Modifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = MaterialTheme.shapes.small
                        ) else Modifier
                    )
                    .width(fieldWidth)
                    .height(buttonSize)
                    // 하단 바에 가리지 않게 스크롤
                    .then(if (bottomReservedSpace > 0.dp) Modifier.bringIntoViewOnFocus(isFocused, bottomReservedSpace) else Modifier)
                    .clickable(
                        interactionSource = null,
                        indication = null
                    ) { focusRequester.requestFocus() },
                contentAlignment = Alignment.Center
            ) {
                // 숨기면 포커스를 줄 수 없어 항상 그림
                BasicTextField(
                    value = textFieldValue,
                    onValueChange = { newValue ->
                        // 숫자만 최대 6자리
                        val filtered = newValue.text.filter { it.isDigit() }.trimStart('0').take(6)
                        textFieldValue = if (filtered.isEmpty()) {
                            TextFieldValue(text = "", selection = TextRange.Zero)
                        } else {
                            TextFieldValue(text = filtered, selection = TextRange(filtered.length))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            isFocused = focusState.isFocused
                            if (focusState.isFocused) {
                                textFieldValue = TextFieldValue(
                                    text = "$quantity",
                                    selection = TextRange("$quantity".length)
                                )
                            } else {
                                // 입력이 끝나면 수량 확정
                                val number = textFieldValue.text.toIntOrNull()
                                when {
                                    // 비었거나 0이면 이전 수량으로
                                    number == null || number < 1 ->
                                        textFieldValue = TextFieldValue("$quantity", TextRange("$quantity".length))
                                    // 재고보다 많으면 최대 수량으로
                                    number > maxStock -> {
                                        textFieldValue = TextFieldValue("$maxStock", TextRange("$maxStock".length))
                                        if (maxStock != quantity) onQuantityChange(maxStock)
                                        onQuantityLimit(maxStock)
                                    }
                                    else -> {
                                        textFieldValue = TextFieldValue("$number", TextRange("$number".length))
                                        if (number != quantity) onQuantityChange(number)
                                    }
                                }
                            }
                        },
                    textStyle = textStyle.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.Center) {
                            Box(modifier = Modifier.alpha(if (isFocused) 1f else 0f)) {
                                innerTextField()
                            }
                            if (!isFocused) {
                                val shownText = textFieldValue.text.ifEmpty { "$quantity" }
                                AnimatedContent(
                                    targetState = shownText,
                                    transitionSpec = {
                                        val to = targetState.toIntOrNull() ?: 0
                                        val from = initialState.toIntOrNull() ?: 0
                                        if (to > from) {
                                            slideInVertically { -it } togetherWith slideOutVertically { it }
                                        } else {
                                            slideInVertically { it } togetherWith slideOutVertically { -it }
                                        }
                                    },
                                    label = "quantity",
                                    contentAlignment = Alignment.Center
                                ) { text ->
                                    Text(
                                        text = text,
                                        style = textStyle,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                )
            }

            // 증가 버튼
            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .clip(buttonShape)
                    .background(buttonColor)
                    .clickable(
                        enabled = quantity < maxStock,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true)
                    ) {
                        onQuantityChange(quantity + 1)
                        focusManager.clearFocus()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = "증가",
                    modifier = Modifier.size(buttonSize / 2),
                    tint = if (quantity < maxStock) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    }
                )
            }
        }
    }
}
