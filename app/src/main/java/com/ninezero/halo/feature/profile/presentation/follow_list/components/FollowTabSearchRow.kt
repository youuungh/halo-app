package com.ninezero.halo.feature.profile.presentation.follow_list.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.ShrinkSwap
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.selector.CapsuleTabDefaults
import com.ninezero.halo.core.ui.components.selector.capsuleTabSurface
import dev.chrisbanes.haze.HazeState

private val ControlSize = 40.dp

/** 탭 캡슐, 돋보기를 누르면 검색창으로 바뀜 */
@Composable
fun FollowTabSearchRow(
    isSearchMode: Boolean,
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onToggleSearch: () -> Unit,
    focusRequester: FocusRequester,
    hazeState: HazeState,
    hazeBackgroundColor: Color,
    tabCount: Int,
    tabFraction: () -> Float,
    modifier: Modifier = Modifier,
    tabs: @Composable () -> Unit
) {
    val chipAlpha by animateFloatAsState(if (isSearchMode) 0f else 1f, tween(200), label = "follow_tab_chip")
    val fieldSlidePx = with(LocalDensity.current) { 10.dp.roundToPx() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(ControlSize)
                .capsuleTabSurface(hazeState, hazeBackgroundColor, tabCount, tabFraction, chipAlpha = { chipAlpha })
        ) {
            AnimatedContent(
                targetState = isSearchMode,
                // 탭은 작아지며 사라지고 검색창은 옆에서 나타남
                transitionSpec = {
                    if (targetState) {
                        (fadeIn(tween(250, delayMillis = 60)) +
                            slideInHorizontally(tween(250, delayMillis = 60, easing = LinearOutSlowInEasing)) { fieldSlidePx }) togetherWith
                            (fadeOut(tween(120)) + scaleOut(tween(300, easing = LinearOutSlowInEasing), targetScale = 0.95f))
                    } else {
                        (fadeIn(tween(240, delayMillis = 60)) +
                            scaleIn(tween(300, easing = LinearOutSlowInEasing), initialScale = 0.95f)) togetherWith
                            (fadeOut(tween(120)) + slideOutHorizontally(tween(250, easing = LinearOutSlowInEasing)) { fieldSlidePx })
                    }
                },
                label = "follow_tab_search"
            ) { searching ->
                if (searching) {
                    SearchField(
                        query = query,
                        placeholder = placeholder,
                        onQueryChange = onQueryChange,
                        onSearch = onSearch,
                        focusRequester = focusRequester
                    )
                } else {
                    tabs()
                }
            }
        }

        Box(
            modifier = Modifier
                .size(ControlSize)
                .clip(CircleShape)
                .haloBlur(hazeState, HaloBlurs.field(hazeBackgroundColor))
                .clickable(role = Role.Button, onClick = onToggleSearch),
            contentAlignment = Alignment.Center
        ) {
            ShrinkSwap(if (isSearchMode) R.drawable.ic_close else R.drawable.ic_search) {
                Icon(
                    painter = painterResource(it),
                    contentDescription = if (isSearchMode) "검색 닫기" else "검색",
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    // 화면에 돌아왔을 때는 키보드를 띄우지 않음
    var wasSearchMode by rememberSaveable { mutableStateOf(isSearchMode) }
    LaunchedEffect(isSearchMode) {
        if (isSearchMode && !wasSearchMode) focusRequester.requestFocus()
        wasSearchMode = isSearchMode
    }
}

@Composable
private fun SearchField(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    focusRequester: FocusRequester
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = CapsuleTabDefaults.UNSELECTED_TEXT_ALPHA)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = CapsuleTabDefaults.UNSELECTED_TEXT_ALPHA),
                    maxLines = 1
                )
            }

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() })
            )
        }
    }
}
