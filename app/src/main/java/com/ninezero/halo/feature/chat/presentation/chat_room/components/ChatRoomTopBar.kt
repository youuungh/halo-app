package com.ninezero.halo.feature.chat.presentation.chat_room.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.ninezero.halo.R
import com.ninezero.halo.core.model.UserSummary
import com.ninezero.halo.core.ui.components.badge.VerifiedBadge
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.glass.FIELD_WHITENESS
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.meltInGlow
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.components.media.Avatar
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState

// 돋보기 46 + 선 1 + 더보기 46
private val PillCollapsedWidth = 93.dp
private val PillIconSlot = 46.dp
private val ExpandSpec: AnimationSpec<Float> = spring(1f, 1370f, 0.001f)
private val CollapseSpec: AnimationSpec<Float> = spring(1f, 900f, 0.001f)

@Composable
fun ChatRoomTopBar(
    otherUser: UserSummary?,
    hazeState: HazeState,
    backgroundColor: Color,
    onBackClick: () -> Unit,
    onUserClick: () -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    otherUserLoaded: Boolean = false,
    onMoreClick: () -> Unit = {},
    showActions: Boolean = true,
    isSearchMode: Boolean = false,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onClearSearch: () -> Unit = {},
    searchFocusRequester: FocusRequester? = null
) {
    // 버튼이 검색창으로 늘어난 정도
    val searchProgress by animateFloatAsState(
        targetValue = if (isSearchMode) 1f else 0f,
        animationSpec = if (isSearchMode) ExpandSpec else CollapseSpec,
        label = "chat_top_search_progress"
    )
    TopAppBar(
        title = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .blurFade(maxBlur = 7.dp) { 1f - searchProgress * 1.8f }
                        .clip(MaterialTheme.shapes.small)
                        .clickable(
                            enabled = !isSearchMode,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true)
                        ) { onUserClick() }
                        .padding(vertical = 4.dp, horizontal = 8.dp)
                ) {
                    key(otherUserLoaded) {
                        Avatar(
                            model = otherUser?.smallAvatarUrl,
                            size = 36.dp,
                            contentDescription = otherUser?.let { "${it.name} 프로필" }
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = otherUser?.name ?: "채팅",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            VerifiedBadge(role = otherUser?.role, size = 16.dp)
                        }
                        otherUser?.username?.let { username ->
                            Text(
                                text = username,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isSearchMode || showActions) {
                    ExpandingSearchPill(
                        expanded = isSearchMode,
                        progress = { searchProgress },
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onSearch = onSearch,
                        onClear = onClearSearch,
                        onSearchClick = onSearchClick,
                        onMoreClick = onMoreClick,
                        hazeState = hazeState,
                        focusRequester = searchFocusRequester,
                        modifier = Modifier.padding(start = 12.dp, end = 8.dp)
                    )
                }
            }
        },
        navigationIcon = {
            GlassIconButton(
                onClick = onBackClick,
                icon = if (isSearchMode) R.drawable.ic_close else R.drawable.ic_chevron_left,
                contentDescription = if (isSearchMode) "검색 닫기" else "뒤로가기",
                hazeState = hazeState,
                modifier = Modifier.padding(start = 8.dp)
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent
        ),
        modifier = modifier.haloBlur(hazeState, HaloBlurs.fadeDown(backgroundColor))
    )
}

/** 검색·더보기 유리 알약, 펼치면 검색창 */
@Composable
private fun ExpandingSearchPill(
    expanded: Boolean,
    progress: () -> Float,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    onSearchClick: () -> Unit,
    onMoreClick: () -> Unit,
    hazeState: HazeState,
    focusRequester: FocusRequester?,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        // 닫히는 동안에도 힌트 글자 표시
        val showsField by remember { derivedStateOf { progress() > 0f } }
        val searchSource = remember { MutableInteractionSource() }
        val moreSource = remember { MutableInteractionSource() }
        val press = remember { GlassPress() }
        press.Follow(searchSource)
        press.Follow(moreSource, atEnd = true)
        val isDark = LocalIsDarkTheme.current

        LaunchedEffect(expanded) {
            if (expanded) focusRequester?.requestFocus()
        }

        Box(
            modifier = Modifier
                .width(lerp(PillCollapsedWidth, maxWidth, progress()))
                .height(40.dp)
                .pressGlass(hazeState, press, whiteness = FIELD_WHITENESS)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(PillIconSlot)
                    .fillMaxHeight()
                    .clickable(
                        enabled = !expanded,
                        interactionSource = searchSource,
                        indication = null
                    ) { onSearchClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = "검색",
                    modifier = Modifier
                        .size(22.dp)
                        .then(if (!press.isAtEnd) Modifier.meltInGlow(press, isDark) else Modifier),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(20.dp)
                        .graphicsLayer { alpha = (1f - progress() * 2.6f).coerceAtLeast(0f) }
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
                )
                Box(
                    modifier = Modifier
                        .width(PillIconSlot)
                        .height(40.dp)
                        .clickable(enabled = !expanded, interactionSource = moreSource, indication = null) { onMoreClick() }
                        .blurFade(maxBlur = 8.dp) { 1f - progress() * 2.6f },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ellipsis_horizontal_circle),
                        contentDescription = "더보기",
                        modifier = Modifier
                            .size(22.dp)
                            .then(if (press.isAtEnd) Modifier.meltInGlow(press, isDark) else Modifier),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (expanded || showsField) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = PillIconSlot - 4.dp, end = 12.dp)
                        // 버튼이 어느 정도 늘어난 뒤 나타남
                        .blurFade(maxBlur = 6.dp) { (progress() - 0.35f) * 1.7f },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "메시지 검색",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            enabled = expanded,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
                                )
                        )
                    }

                    if (query.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                                .clickable(onClick = onClear),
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
    }
}

/** [visibility] 0이면 흐려져 숨고 1이면 또렷함 */
private fun Modifier.blurFade(maxBlur: Dp, visibility: () -> Float): Modifier = graphicsLayer {
    val shown = visibility().coerceIn(0f, 1f)
    alpha = shown
    val blur = maxBlur.toPx() * (1f - shown)
    renderEffect = if (blur > 0f) BlurEffect(blur, blur, TileMode.Decal) else null
}

@HaloLightDarkPreview
@Composable
private fun ChatRoomTopBarPreview() {
    HaloTheme {
        ChatRoomTopBar(
            otherUser = UserSummary(
                id = 1,
                username = "user1",
                displayName = "김민수",
                avatarUrl = "avatarUrl",
                isFollowing = false
            ),
            hazeState = remember { HazeState() },
            backgroundColor = MaterialTheme.colorScheme.surface,
            onBackClick = {},
            onUserClick = {},
            onSearchClick = {},
            onMoreClick = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun ChatRoomTopBarSearchModePreview() {
    HaloTheme {
        ChatRoomTopBar(
            otherUser = UserSummary(
                id = 1,
                username = "user1",
                displayName = "김민수",
                avatarUrl = "avatarUrl",
                isFollowing = false
            ),
            hazeState = remember { HazeState() },
            backgroundColor = MaterialTheme.colorScheme.surface,
            onBackClick = {},
            onUserClick = {},
            onSearchClick = {},
            onMoreClick = {},
            isSearchMode = true,
            searchQuery = "안녕하세요",
            onSearchQueryChange = {},
            onSearch = {}
        )
    }
}
