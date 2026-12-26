package com.ninezero.halo.feature.chat.presentation.chat_room.components

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.glass.FIELD_WHITENESS
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.meltInGlow
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.modifiers.floatAboveNavigationBar
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.GlassAccentBlue
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import com.ninezero.halo.core.util.toFormattedDate
import com.ninezero.halo.feature.chat.presentation.chat_room.AttachmentState
import dev.chrisbanes.haze.HazeState

private val InputCorner = 20.dp
private val AttachmentCorner = 20.dp
private val ButtonSize = 40.dp
private val ButtonGap = 8.dp
private const val BUTTON_WHITENESS = 0.9f

@Composable
fun MessageInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSendClick: () -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Transparent,
    isSearchMode: Boolean = false,
    searchResultIndex: Int = 0,
    searchResultCount: Int = 0,
    searchResultDate: Long? = null,
    onPreviousResult: () -> Unit = {},
    onNextResult: () -> Unit = {},
    isAttachmentExpanded: Boolean = false,
    onAttachmentToggle: () -> Unit = {},
    onImageClick: () -> Unit = {},
    onVideoClick: () -> Unit = {},
    onFileClick: () -> Unit = {},
    selectedImages: List<AttachmentState> = emptyList(),
    selectedVideo: AttachmentState? = null,
    selectedFile: AttachmentState? = null,
    onRemoveImage: (Int) -> Unit = {},
    onRemoveVideo: () -> Unit = {},
    onRemoveFile: () -> Unit = {},
    canSend: Boolean = false,
    blurTopExtension: () -> Dp = { 0.dp }  // 블러를 위로 더 늘리는 높이
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .layout { measurable, constraints ->
                    val extension = blurTopExtension().roundToPx()
                    val height = constraints.maxHeight + extension
                    val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, -extension) }
                }
                .haloBlur(hazeState, HaloBlurs.fadeUp(backgroundColor))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .floatAboveNavigationBar()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp)
            ) {
                InputSearchRow(
                    isSearchMode = isSearchMode,
                    hazeState = hazeState,
                    backgroundColor = backgroundColor,
                    isAttachmentExpanded = isAttachmentExpanded,
                    onAttachmentToggle = onAttachmentToggle,
                    canGoPrevious = searchResultIndex > 0,
                    canGoNext = searchResultIndex < searchResultCount - 1,
                    onPreviousClick = onPreviousResult,
                    onNextClick = onNextResult,
                    result = {
                        SearchResultText(
                            currentIndex = searchResultIndex,
                            totalCount = searchResultCount,
                            resultDate = searchResultDate
                        )
                    },
                    field = { fieldSource ->
                        MessageField(
                            value = value,
                            onValueChange = onValueChange,
                            onSendClick = onSendClick,
                            interactionSource = fieldSource,
                            canSend = canSend,
                            hazeState = hazeState,
                            selectedImages = selectedImages,
                            selectedVideo = selectedVideo,
                            selectedFile = selectedFile,
                            onRemoveImage = onRemoveImage,
                            onRemoveVideo = onRemoveVideo,
                            onRemoveFile = onRemoveFile
                        )
                    }
                )
            }

            AttachmentExpandedPanel(
                isExpanded = isAttachmentExpanded && !isSearchMode,
                onImageClick = onImageClick,
                onVideoClick = onVideoClick,
                onFileClick = onFileClick,
                hazeState = hazeState,
                backgroundColor = backgroundColor
            )
        }
    }
}

/** 입력 줄과 검색 결과 줄 전환 */
@Composable
private fun InputSearchRow(
    isSearchMode: Boolean,
    hazeState: HazeState,
    backgroundColor: Color,
    isAttachmentExpanded: Boolean,
    onAttachmentToggle: () -> Unit,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    result: @Composable () -> Unit,
    field: @Composable (MutableInteractionSource) -> Unit
) {
    val density = LocalDensity.current
    val transition = updateTransition(isSearchMode, label = "inputSearch")
    val split by transition.animateFloat({ splitSpec() }, label = "split") { if (it) 1f else 0f }
    val plusAlpha by transition.animateFloat(
        { if (targetState) tween(70) else tween(70, delayMillis = 90) }, label = "plus"
    ) { if (it) 0f else 1f }
    val resultAlpha by transition.animateFloat(
        { if (targetState) tween(140, delayMillis = 90) else tween(70) }, label = "result"
    ) { if (it) 1f else 0f }
    val fieldAlpha by transition.animateFloat(
        { if (targetState) tween(80) else tween(140, delayMillis = 200) }, label = "field"
    ) { if (it) 0f else 1f }
    val arrowAlpha by transition.animateFloat(
        { if (targetState) tween(120, delayMillis = 200) else tween(80) }, label = "arrow"
    ) { if (it) 1f else 0f }
    // 입력칸과 겹쳐 있어 나뉠 때만 표시
    val upGlassAlpha by transition.animateFloat(
        { if (targetState) tween(120, delayMillis = 50) else tween(120, delayMillis = 300) }, label = "upGlass"
    ) { if (it) 1f else 0f }
    val showsInput = !transition.currentState || !transition.targetState
    val showsSearch = transition.currentState || transition.targetState

    val plusSource = remember { MutableInteractionSource() }
    val plusPress = remember { GlassPress() }
    plusPress.Follow(plusSource)
    val upSource = remember { MutableInteractionSource() }
    val upPress = remember { GlassPress() }
    upPress.Follow(upSource)
    // 입력칸이 아래 버튼으로 바뀌므로 누름 효과를 함께 사용
    val fieldSource = remember { MutableInteractionSource() }
    val downSource = remember { MutableInteractionSource() }
    val fieldPress = remember { GlassPress() }
    fieldPress.Follow(fieldSource)
    fieldPress.Follow(downSource)

    val attachmentIconRotation by animateFloatAsState(
        targetValue = if (isAttachmentExpanded) 45f else 0f,
        label = "attachmentRotation"
    )
    var resultWidth by remember { mutableStateOf(ButtonSize) }
    val leftWidth by animateDpAsState(
        targetValue = if (isSearchMode) resultWidth else ButtonSize,
        animationSpec = splitSpec(),
        label = "leftWidth"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
        val fieldStart = ButtonSize + ButtonGap
        val fieldWidth = maxWidth - fieldStart
        val downTravel = fieldWidth - ButtonSize
        val upTravel = downTravel - ButtonSize - ButtonGap

        Box(
            modifier = Modifier
                .width { leftWidth }
                .height(ButtonSize)
                .barGlass(hazeState, plusPress, backgroundColor)
                .clip(CircleShape)
        ) {
            if (showsInput) {
                Box(
                    modifier = Modifier
                        .size(ButtonSize)
                        .graphicsLayer { alpha = plusAlpha }
                        .clickable(
                            enabled = !isSearchMode,
                            interactionSource = plusSource,
                            indication = null,
                            onClick = onAttachmentToggle
                        )
                        .meltInGlow(plusPress, LocalIsDarkTheme.current),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = if (isAttachmentExpanded) "닫기" else "첨부",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = attachmentIconRotation }
                    )
                }
            }
            if (showsSearch) {
                Box(
                    modifier = Modifier
                        .wrapContentWidth(Alignment.Start, unbounded = true)
                        .onSizeChanged { resultWidth = with(density) { it.width.toDp() } }
                        .height(ButtonSize)
                        .graphicsLayer { alpha = resultAlpha }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) { result() }
            }
        }

        if (showsSearch) {
            Box(
                modifier = Modifier
                    .offset { IntOffset((fieldStart + upTravel * split).roundToPx(), 0) }
                    .width { lerp(fieldWidth, ButtonSize, split) }
                    .height(ButtonSize)
                    .graphicsLayer { alpha = upGlassAlpha }
                    .barGlass(hazeState, upPress, backgroundColor)
                    .clickable(
                        enabled = isSearchMode && canGoPrevious,
                        interactionSource = upSource,
                        indication = null,
                        onClick = onPreviousClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                ArrowIcon(R.drawable.ic_chevron_up, "이전 결과", canGoPrevious, upPress) { arrowAlpha }
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset((fieldStart + downTravel * split).roundToPx(), 0) }
                .width { lerp(fieldWidth, ButtonSize, split) }
                .barGlass(
                    hazeState = hazeState,
                    press = fieldPress,
                    backgroundColor = backgroundColor,
                    whiteness = lerp(FIELD_WHITENESS, BUTTON_WHITENESS, split.coerceIn(0f, 1f)),
                    growth = { split }
                )
                .clip(RoundedCornerShape(InputCorner))
        ) {
            if (showsInput) {
                // 줄바꿈이 바뀌지 않게 원래 폭으로 측정
                Box(
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(Constraints.fixedWidth(fieldWidth.roundToPx()))
                            val height = lerp(placeable.height, ButtonSize.roundToPx(), split.coerceIn(0f, 1f))
                            layout(constraints.maxWidth, height) { placeable.place(0, 0) }
                        }
                        .graphicsLayer { alpha = fieldAlpha }
                ) { field(fieldSource) }
            }
            if (showsSearch) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ButtonSize)
                        .clickable(
                            enabled = isSearchMode && canGoNext,
                            interactionSource = downSource,
                            indication = null,
                            onClick = onNextClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    ArrowIcon(R.drawable.ic_chevron_down, "다음 결과", canGoNext, fieldPress) { arrowAlpha }
                }
            }
        }
    }
}

@Composable
private fun ArrowIcon(@DrawableRes icon: Int, contentDescription: String, enabled: Boolean, press: GlassPress, alpha: () -> Float) {
    val tint by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f),
        label = "arrowTint"
    )
    Icon(
        painter = painterResource(icon),
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier
            .size(24.dp)
            .graphicsLayer { this.alpha = alpha() }
            .meltInGlow(press, LocalIsDarkTheme.current)
    )
}

private fun <T> splitSpec() = spring<T>(dampingRatio = 0.8f, stiffness = 250f)

private fun Modifier.width(width: () -> Dp): Modifier = layout { measurable, constraints ->
    val px = width().roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(constraints.copy(minWidth = px, maxWidth = px))
    layout(px, placeable.height) { placeable.place(0, 0) }
}

@Composable
private fun Modifier.barGlass(
    hazeState: HazeState,
    press: GlassPress,
    backgroundColor: Color,
    whiteness: Float = BUTTON_WHITENESS,
    growth: () -> Float = { 1f }
): Modifier = pressGlass(hazeState, press, backgroundColor, whiteness = whiteness, corner = InputCorner, growth = growth)

@Composable
private fun MessageField(
    value: String,
    onValueChange: (String) -> Unit,
    onSendClick: () -> Unit,
    interactionSource: MutableInteractionSource,
    canSend: Boolean,
    hazeState: HazeState,
    selectedImages: List<AttachmentState>,
    selectedVideo: AttachmentState?,
    selectedFile: AttachmentState?,
    onRemoveImage: (Int) -> Unit,
    onRemoveVideo: () -> Unit,
    onRemoveFile: () -> Unit
) {
    val hasAttachment = selectedImages.isNotEmpty() || selectedVideo != null || selectedFile != null

    Column(modifier = Modifier.fillMaxWidth()) {
        if (hasAttachment) {
            AttachmentPreviewArea(
                images = selectedImages,
                video = selectedVideo,
                file = selectedFile,
                onRemoveImage = onRemoveImage,
                onRemoveVideo = onRemoveVideo,
                onRemoveFile = onRemoveFile,
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = InputCorner, topEnd = InputCorner))
                    .padding(top = 8.dp),
                horizontalPadding = 14.dp
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            val inputTextStyle = MaterialTheme.typography.bodyMedium.copy(
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.None
                ),
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp),
                textStyle = inputTextStyle.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (canSend) onSendClick()
                    }
                ),
                interactionSource = interactionSource,
                singleLine = false,
                maxLines = 5,
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                text = "메시지 입력",
                                style = inputTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                }
            )

            Spacer(modifier = Modifier.width(8.dp))

            SendButton(
                onClick = onSendClick,
                canSend = canSend,
                hazeState = hazeState
            )
        }
    }
}

/** 전송 버튼, 보낼 내용이 있으면 파란색 */
@Composable
private fun SendButton(onClick: () -> Unit, canSend: Boolean, hazeState: HazeState) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val offColor = MaterialTheme.colorScheme.onSurfaceVariant
        .copy(alpha = if (LocalIsDarkTheme.current) 0.56f else 0.28f)
        .compositeOver(surfaceColor)
    val color by animateColorAsState(if (canSend) GlassAccentBlue else offColor, tween(220), label = "sendColor")
    val scale = remember { Animatable(1f) }
    // 처음 그릴 때는 효과 없음
    var wasOn by remember { mutableStateOf(canSend) }
    LaunchedEffect(canSend) {
        val turnedOn = canSend && !wasOn
        wasOn = canSend
        if (turnedOn) scale.snapTo(0.88f)
        scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 500f))
    }
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .padding(end = 1.dp, bottom = 1.dp)
            .bounceClick(enabled = canSend, scaleFactor = 0.9f)
            .size(44.dp, 30.dp)
            .clip(CircleShape)
            .haloBlur(hazeState, HaloBlurs.field(surfaceColor, tint = color.copy(alpha = 0.85f)))
            .clickable(enabled = canSend, interactionSource = null, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_up),
            contentDescription = "전송",
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun AttachmentExpandedPanel(
    isExpanded: Boolean,
    onImageClick: () -> Unit,
    onVideoClick: () -> Unit,
    onFileClick: () -> Unit,
    hazeState: HazeState,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AttachmentTypeButton(
                icon = R.drawable.ic_image,
                label = "이미지",
                onClick = onImageClick,
                hazeState = hazeState,
                backgroundColor = backgroundColor,
                modifier = Modifier.weight(1f)
            )
            AttachmentTypeButton(
                icon = R.drawable.ic_video,
                label = "동영상",
                onClick = onVideoClick,
                hazeState = hazeState,
                backgroundColor = backgroundColor,
                modifier = Modifier.weight(1f)
            )
            AttachmentTypeButton(
                icon = R.drawable.ic_file,
                label = "파일",
                onClick = onFileClick,
                hazeState = hazeState,
                backgroundColor = backgroundColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AttachmentTypeButton(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    hazeState: HazeState,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .bounceClick(scaleFactor = 0.955f)
            .clip(RoundedCornerShape(AttachmentCorner))
            .haloBlur(hazeState, HaloBlurs.field(backgroundColor))
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = label,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SearchResultText(currentIndex: Int, totalCount: Int, resultDate: Long?) {
    val style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant
    if (totalCount == 0) {
        Text(text = "검색결과 없음", style = style, color = subColor, maxLines = 1)
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row {
            val numberStyle = style.copy(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            AnimatedContent(
                targetState = currentIndex,
                // 다음 결과는 아래에서, 이전 결과는 위에서 나타남
                transitionSpec = {
                    val from = if (targetState > initialState) 1 else -1
                    (slideInVertically { it * from } + fadeIn()) togetherWith
                        (slideOutVertically { -it * from } + fadeOut()) using SizeTransform(clip = true)
                },
                label = "resultIndex"
            ) { Text(text = "${it + 1}", style = numberStyle) }
            Text(text = " / $totalCount", style = numberStyle, maxLines = 1)
        }
        if (resultDate != null) {
            Box(
                modifier = Modifier
                    .size(3.dp)
                    .background(subColor, CircleShape)
            )
            Text(text = resultDate.toSearchResultDate(), style = style, color = subColor, maxLines = 1)
        }
    }
}

// 올해면 월·일만 표시
private fun Long.toSearchResultDate(): String {
    val isThisYear = toFormattedDate("yyyy") == System.currentTimeMillis().toFormattedDate("yyyy")
    return toFormattedDate(if (isThisYear) "M월 d일" else "yyyy년 M월 d일")
}

@HaloLightDarkPreview
@Composable
private fun MessageInputBarPreview() {
    HaloTheme {
        MessageInputBar(
            hazeState = remember { HazeState() },
            value = "",
            onValueChange = {},
            onSendClick = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun MessageInputBarWithTextPreview() {
    HaloTheme {
        MessageInputBar(
            hazeState = remember { HazeState() },
            value = "안녕하세요!",
            onValueChange = {},
            onSendClick = {},
            canSend = true
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun MessageInputBarAttachmentExpandedPreview() {
    HaloTheme {
        MessageInputBar(
            hazeState = remember { HazeState() },
            value = "",
            onValueChange = {},
            onSendClick = {},
            isAttachmentExpanded = true,
            onAttachmentToggle = {},
            onImageClick = {},
            onVideoClick = {},
            onFileClick = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun MessageInputBarWithImagesPreview() {
    HaloTheme {
        MessageInputBar(
            hazeState = remember { HazeState() },
            value = "이미지 첨부 테스트",
            onValueChange = {},
            onSendClick = {},
            canSend = true,
            selectedImages = listOf(
                AttachmentState(
                    uri = Uri.EMPTY,
                    fileName = "image1.jpg",
                    fileSize = 1024 * 500
                ),
                AttachmentState(
                    uri = Uri.EMPTY,
                    fileName = "image2.jpg",
                    fileSize = 1024 * 800
                ),
                AttachmentState(
                    uri = Uri.EMPTY,
                    fileName = "image3.jpg",
                    fileSize = 1024 * 300
                ),
                AttachmentState(
                    uri = Uri.EMPTY,
                    fileName = "image4.jpg",
                    fileSize = 1024 * 650
                ),
                AttachmentState(
                    uri = Uri.EMPTY,
                    fileName = "image5.jpg",
                    fileSize = 1024 * 420
                ),
                AttachmentState(
                    uri = Uri.EMPTY,
                    fileName = "image6.jpg",
                    fileSize = 1024 * 780
                ),
                AttachmentState(
                    uri = Uri.EMPTY,
                    fileName = "image7.jpg",
                    fileSize = 1024 * 550
                )
            )
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun MessageInputBarWithVideoPreview() {
    HaloTheme {
        MessageInputBar(
            hazeState = remember { HazeState() },
            value = "",
            onValueChange = {},
            onSendClick = {},
            canSend = true,
            selectedVideo = AttachmentState(
                uri = Uri.EMPTY,
                fileName = "video.mp4",
                fileSize = 1024 * 1024 * 15,
                duration = 40_000
            )
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun MessageInputBarWithFilePreview() {
    HaloTheme {
        MessageInputBar(
            hazeState = remember { HazeState() },
            value = "파일 첨부합니다",
            onValueChange = {},
            onSendClick = {},
            canSend = true,
            selectedFile = AttachmentState(
                uri = Uri.EMPTY,
                fileName = "document.pdf",
                fileSize = 1024 * 1024 * 2
            )
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun MessageInputBarSearchModePreview() {
    HaloTheme {
        MessageInputBar(
            hazeState = remember { HazeState() },
            value = "",
            onValueChange = {},
            onSendClick = {},
            isSearchMode = true,
            searchResultIndex = 2,
            searchResultCount = 10,
            onPreviousResult = {},
            onNextResult = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun MessageInputBarSearchModeNoResultsPreview() {
    HaloTheme {
        MessageInputBar(
            hazeState = remember { HazeState() },
            value = "",
            onValueChange = {},
            onSendClick = {},
            isSearchMode = true,
            searchResultIndex = 0,
            searchResultCount = 0,
            onPreviousResult = {},
            onNextResult = {}
        )
    }
}
