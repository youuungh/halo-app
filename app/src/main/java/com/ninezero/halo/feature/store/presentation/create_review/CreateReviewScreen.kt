package com.ninezero.halo.feature.store.presentation.create_review

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.button.GlassActionButton
import com.ninezero.halo.core.ui.components.button.GlassIconButton
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.dialog.ConfirmDialog
import com.ninezero.halo.core.ui.components.layout.rememberSaveableDp
import com.ninezero.halo.core.ui.components.loading.LoadingIndicator
import com.ninezero.halo.core.ui.components.loading.LoadingIndicatorSize
import com.ninezero.halo.core.ui.components.media.Avatar
import com.ninezero.halo.core.ui.components.media.MediaPreviewSizes
import com.ninezero.halo.core.ui.components.media.SelectedMediaRow
import com.ninezero.halo.core.ui.components.modifiers.BringIntoViewGap
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.buttonNavigationPadding
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.section.HaloDivider
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.feature.store.presentation.create_review.components.RatingSelector
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun CreateReviewScreen(
    onNavigateBack: () -> Unit,
    onReviewSaved: () -> Unit = {},
    viewModel: CreateReviewViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val keyboardController = LocalSoftwareKeyboardController.current

    BackHandler { viewModel.onIntent(CreateReviewIntent.NavigateBack) }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is CreateReviewSideEffect.NavigateBack -> {
                keyboardController?.hide()
                onNavigateBack()
            }
            is CreateReviewSideEffect.ReviewSaved -> onReviewSaved()
        }
    }

    CreateReviewScreenContent(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState
    )

    if (state.showExitConfirmDialog) {
        ConfirmDialog(
            title = if (state.isEditMode) "수정을 취소할까요?" else "작성을 취소할까요?",
            message = if (state.isEditMode) "변경한 내용은 저장되지 않습니다" else "작성한 내용은 저장되지 않습니다",
            confirmText = "나가기",
            dismissText = if (state.isEditMode) "계속 수정" else "계속 작성",
            confirmTone = PillButtonTone.Destructive,
            onConfirm = { viewModel.onIntent(CreateReviewIntent.ConfirmExit) },
            onDismiss = { viewModel.onIntent(CreateReviewIntent.DismissExitConfirm) }
        )
    }
}

@Composable
internal fun CreateReviewScreenContent(
    state: CreateReviewState,
    onIntent: (CreateReviewIntent) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val scrollState = rememberScrollState()
    val hazeState = remember { HazeState() }
    val backgroundColor = MaterialTheme.colorScheme.background
    val density = LocalDensity.current
    var headerHeight by rememberSaveableDp()
    val placeholderColor = MaterialTheme.colorScheme.surfaceVariant
    val horizontalPadding = 16.dp
    val avatarSize = 40.dp
    val avatarSpacing = 12.dp
    val contentStartPadding = horizontalPadding + avatarSize + avatarSpacing

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onIntent(CreateReviewIntent.AddMedia(uris))
        }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { onIntent(CreateReviewIntent.SnackbarDismissed) }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .imePadding()
                .verticalScroll(scrollState)
                .buttonNavigationPadding()
        ) {
            Spacer(modifier = Modifier.height(headerHeight + 16.dp))

            // 상품 정보
            if (state.productName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding)
                ) {
                    val productImageSize = 80.dp
                    AsyncImage(
                        model = state.productImageUrl,
                        contentDescription = state.productName,
                        modifier = Modifier
                            .size(productImageSize)
                            .clip(MaterialTheme.shapes.small),
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(R.drawable.ic_image_placeholder),
                        error = painterResource(R.drawable.ic_image_placeholder),
                        fallback = painterResource(R.drawable.ic_image_placeholder)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(productImageSize),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.productName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        RatingSelector(
                            rating = state.rating,
                            onRatingChange = { onIntent(CreateReviewIntent.UpdateRating(it)) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                HaloDivider()
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
            ) {
                Avatar(
                    model = state.myAvatarUrl,
                    size = 40.dp,
                    contentDescription = "내 프로필"
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.myDisplayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // 힌트와 입력 글자의 높이를 맞춤
                    val contentTextStyle = MaterialTheme.typography.bodyMedium.copy(
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.None
                        ),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )

                    var contentFieldValue by remember { mutableStateOf(TextFieldValue(state.content)) }
                    if (contentFieldValue.text != state.content) {
                        contentFieldValue = TextFieldValue(
                            text = state.content,
                            selection = TextRange(state.content.length)
                        )
                    }

                    val bringIntoViewRequester = remember { BringIntoViewRequester() }
                    var contentLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
                    var isContentFocused by remember { mutableStateOf(false) }
                    val imeBottom = WindowInsets.ime.getBottom(density)
                    LaunchedEffect(isContentFocused, contentFieldValue.text, contentFieldValue.selection.start, imeBottom) {
                        if (!isContentFocused || imeBottom <= 0) return@LaunchedEffect
                        // 글자가 바뀐 직후라 한 프레임 뒤에 계산
                        withFrameNanos {}
                        val cursorRect = contentLayoutResult?.let { layout ->
                            val offset = contentFieldValue.selection.start.coerceIn(0, layout.layoutInput.text.length)
                            runCatching { layout.getCursorRect(offset) }.getOrNull()
                        } ?: return@LaunchedEffect
                        // 첨부가 없으면 아래 버튼까지 보이게 여백 추가
                        val attachReserve = if (state.selectedMediaUris.isEmpty()) 36.dp else 0.dp
                        val reservePx = with(density) { (attachReserve + BringIntoViewGap).toPx() }
                        bringIntoViewRequester.bringIntoView(
                            Rect(cursorRect.left, cursorRect.top, cursorRect.right, cursorRect.bottom + reservePx)
                        )
                    }

                    BasicTextField(
                        value = contentFieldValue,
                        onValueChange = {
                            contentFieldValue = it
                            onIntent(CreateReviewIntent.UpdateContent(it.text))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(bringIntoViewRequester)
                            .onFocusChanged { isContentFocused = it.isFocused },
                        onTextLayout = { contentLayoutResult = it },
                        textStyle = contentTextStyle.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            Box {
                                if (state.content.isEmpty()) {
                                    Text(
                                        text = "상품은 어떠셨나요?",
                                        style = contentTextStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }
            }

            // 기존 사진을 받는 중이거나 실패한 경우
            if (state.isImagesLoading) {
                Spacer(modifier = Modifier.height(12.dp))
                LoadingIndicator(
                    size = LoadingIndicatorSize.Small,
                    modifier = Modifier.padding(start = contentStartPadding)
                )
            } else if (state.imagesError != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.padding(start = contentStartPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.imagesError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "다시 시도",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable(
                                interactionSource = null,
                                indication = null
                            ) { onIntent(CreateReviewIntent.RetryLoadImages) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // 첨부 미디어
            if (state.selectedMediaUris.isNotEmpty()) {
                SelectedMediaRow(
                    uris = state.selectedMediaUris,
                    startPadding = contentStartPadding,
                    endPadding = horizontalPadding,
                    placeholderColor = placeholderColor,
                    sizes = MediaPreviewSizes.Post,
                    onRemove = { onIntent(CreateReviewIntent.RemoveMedia(it)) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Icon(
                painter = painterResource(R.drawable.ic_image),
                contentDescription = "이미지 첨부",
                modifier = Modifier
                    .padding(start = contentStartPadding)
                    .size(24.dp)
                    .clickable(
                        enabled = state.canEditImages,
                        interactionSource = null,
                        indication = null
                    ) {
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                tint = if (state.canEditImages) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            )

            Spacer(modifier = Modifier.height(32.dp))
        }

        // 헤더
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .haloBlur(hazeState, HaloBlurs.fadeDown(backgroundColor))
                .blockTouches()
                .onGloballyPositioned { coordinates ->
                    headerHeight = with(density) { coordinates.size.height.toDp() }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    onClick = { onIntent(CreateReviewIntent.NavigateBack) },
                    icon = R.drawable.ic_close,
                    contentDescription = "닫기",
                    hazeState = hazeState
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = if (state.isEditMode) "리뷰 수정" else "리뷰 작성",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(12.dp))

                val isEnabled = state.rating > 0 && state.content.isNotBlank()
                GlassActionButton(
                    onClick = { if (!state.isSubmitting) onIntent(CreateReviewIntent.Submit) },
                    hazeState = hazeState,
                    enabled = isEnabled
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = LocalContentColor.current,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (state.isEditMode) "수정" else "등록",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        DefaultSnackbarHost(
            hostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
        )

        // 저장 중에는 뒤로가기 막음
        BackHandler(enabled = state.isSubmitting) {}
        if (state.isSubmitting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blockTouches()
            )
        }
    }
}
