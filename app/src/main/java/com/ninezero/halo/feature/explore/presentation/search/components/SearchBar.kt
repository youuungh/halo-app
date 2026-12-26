package com.ninezero.halo.feature.explore.presentation.search.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.modifiers.rememberDropMotion
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.BlurFieldTint
import com.ninezero.halo.core.ui.theme.HaloTheme
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

private val FieldHeight = 40.dp
private val BackSlot = FieldHeight + 8.dp  // 뒤로가기가 떨어질 때 검색칸이 비켜나는 폭
private val BackInset = 18.dp  // 붙어 있을 때 뒤로가기 버튼이 검색칸 안쪽으로 들어간 거리
private const val HINT_ALPHA = 0.7f

/** 검색칸, 누르면 왼쪽에 뒤로가기 버튼이 나옴 */
@Composable
fun SearchBar(
    query: String,
    isFocused: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onBackClick: () -> Unit,
    focusRequester: FocusRequester,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val motion = rememberDropMotion(visible = isFocused)
    val tint = BlurFieldTint
    val backdrop = MaterialTheme.colorScheme.background
    val hintColor = MaterialTheme.colorScheme.onSurface.copy(alpha = HINT_ALPHA)

    // 검색어가 밖에서 바뀌면 커서를 끝으로
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(query, TextRange(query.length)))
    }
    LaunchedEffect(query) {
        if (textFieldValue.text != query) {
            textFieldValue = TextFieldValue(query, TextRange(query.length))
        }
    }

    Box(
        modifier = modifier
            .padding(end = 16.dp)
            .height(FieldHeight)
            .searchFieldBlur(hazeState) { size ->
                val separation = motion.separation.value
                val radius = size.height / 2f
                SearchFieldShape(
                    field = Rect(BackSlot.toPx() * separation, 0f, size.width, size.height),
                    dropCenter = Offset(radius + BackInset.toPx() * (1f - separation), radius),
                    dropRadius = if (separation > 0f) radius * motion.dropScale.value else 0f,
                    tint = tint,
                    backdrop = backdrop
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val showsBack by remember { derivedStateOf { motion.separation.value > 0f } }
        if (isFocused || showsBack) {
            Box(
                modifier = Modifier
                    .offset { IntOffset((BackInset.toPx() * (1f - motion.separation.value)).roundToInt(), 0) }
                    .size(FieldHeight)
                    .graphicsLayer {
                        scaleX = motion.dropScale.value
                        scaleY = motion.dropScale.value
                        alpha = motion.iconAlpha.value
                    }
                    .clip(CircleShape)
                    .clickable(enabled = isFocused, role = Role.Button, onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = "뒤로가기",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                // 애니메이션 중 재구성되지 않게 배치 단계에서 계산
                .layout { measurable, constraints ->
                    val start = (BackSlot.toPx() * motion.separation.value).roundToInt()
                    val width = (constraints.maxWidth - start).coerceAtLeast(0)
                    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                    layout(constraints.maxWidth, placeable.height) { placeable.place(start, 0) }
                }
                .padding(horizontal = 12.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = hintColor
            )

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "검색",
                        style = MaterialTheme.typography.bodyMedium,
                        color = hintColor
                    )
                }

                BasicTextField(
                    value = textFieldValue,
                    onValueChange = { newValue ->
                        textFieldValue = newValue
                        if (newValue.text != query) {
                            onQueryChange(newValue.text)
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { onFocusChange(it.isFocused) }
                )
            }

            if (query.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "지우기",
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun SearchBarEmptyPreview() {
    HaloTheme {
        SearchBar(
            query = "",
            isFocused = false,
            onQueryChange = {},
            onSearch = {},
            onFocusChange = {},
            onBackClick = {},
            focusRequester = remember { FocusRequester() },
            hazeState = remember { HazeState() }
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun SearchBarWithQueryPreview() {
    HaloTheme {
        SearchBar(
            query = "크리에이터",
            isFocused = true,
            onQueryChange = {},
            onSearch = {},
            onFocusChange = {},
            onBackClick = {},
            focusRequester = remember { FocusRequester() },
            hazeState = remember { HazeState() }
        )
    }
}
