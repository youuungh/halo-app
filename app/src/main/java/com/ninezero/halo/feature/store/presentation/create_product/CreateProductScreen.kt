package com.ninezero.halo.feature.store.presentation.create_product

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.bottomsheet.rememberHaloSheetState
import com.ninezero.halo.core.ui.components.button.GlassActionButton
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.dialog.ConfirmDialog
import com.ninezero.halo.core.ui.components.dialog.LoadingDialog
import com.ninezero.halo.core.ui.components.input.FormSection
import com.ninezero.halo.core.ui.components.input.FormTextField
import com.ninezero.halo.core.ui.components.layout.HazeScreenHeader
import com.ninezero.halo.core.ui.components.layout.rememberSaveableDp
import com.ninezero.halo.core.ui.components.list.ListErrorState
import com.ninezero.halo.core.ui.components.loading.CenteredLoadingIndicator
import com.ninezero.halo.core.ui.components.loading.LoadingIndicatorSize
import com.ninezero.halo.core.ui.components.modifiers.buttonNavigationPadding
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.util.toFormattedNumber
import com.ninezero.halo.core.util.toFormattedPrice
import com.ninezero.halo.feature.store.domain.model.RichTextBlockStyle
import com.ninezero.halo.feature.store.presentation.components.discountRatePercent
import com.ninezero.halo.feature.store.presentation.create_product.components.CollapsibleSectionHeader
import com.ninezero.halo.feature.store.presentation.create_product.components.CreateProductBottomBar
import com.ninezero.halo.feature.store.presentation.create_product.components.EditorDetailImageBlock
import com.ninezero.halo.feature.store.presentation.create_product.components.ProductImageGallery
import com.ninezero.halo.feature.store.presentation.create_product.components.RichEditorTextField
import com.ninezero.halo.feature.store.presentation.create_product.components.RichTextActionBar
import com.ninezero.halo.feature.store.presentation.create_product.components.SectionBand
import com.ninezero.halo.feature.store.presentation.create_product.components.TierSelector
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionPlanTier
import com.ninezero.halo.feature.tag.presentation.TagBottomSheet
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import sh.calvin.reorderable.ReorderableColumn

@Composable
fun CreateProductScreen(
    onNavigateBack: () -> Unit,
    onSaveSuccess: () -> Unit,
    viewModel: CreateProductViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    BackHandler {
        viewModel.onIntent(CreateProductIntent.NavigateBack)
    }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is CreateProductSideEffect.NavigateBack -> {
                keyboardController?.hide()
                onNavigateBack()
            }
            is CreateProductSideEffect.SaveSuccess -> {
                keyboardController?.hide()
                onSaveSuccess()
            }
            is CreateProductSideEffect.ShowToast -> {
                Toast.makeText(context, sideEffect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(CreateProductIntent.SnackbarDismissed) }
    )

    CreateProductScreenContent(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState
    )

    if (state.isSaving) {
        LoadingDialog()
    }

    if (state.showExitConfirmDialog) {
        ConfirmDialog(
            title = if (state.isEditMode) "수정을 취소할까요?" else "작성을 취소할까요?",
            message = if (state.isEditMode) "변경한 내용은 저장되지 않습니다" else "작성한 내용은 저장되지 않습니다",
            confirmText = "나가기",
            dismissText = if (state.isEditMode) "계속 수정" else "계속 작성",
            confirmTone = PillButtonTone.Destructive,
            onConfirm = { viewModel.onIntent(CreateProductIntent.ConfirmExit) },
            onDismiss = { viewModel.onIntent(CreateProductIntent.DismissExitConfirm) }
        )
    }
}

@Composable
internal fun CreateProductScreenContent(
    state: CreateProductState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    previewFocusedSelection: Pair<String, TextRange>? = null,
    onIntent: (CreateProductIntent) -> Unit = {}
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val hazeState = remember { HazeState() }
    val density = LocalDensity.current
    var headerHeight by rememberSaveableDp()
    var bottomContentHeight by remember { mutableStateOf(0.dp) }
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val isImeVisible = WindowInsets.isImeVisible
    // 입력 중인 상세 글, 없으면 하단 바 숨김
    val focusedEditorIds = remember { mutableStateMapOf<String, Boolean>() }
    // 삭제된 블록은 제외
    val isEditorFocused = focusedEditorIds.keys.any { id -> state.detailBlocks.any { it.id == id } }
    val tagSheetState = rememberHaloSheetState()
    val blockSelections = remember { mutableStateMapOf<String, TextRange>() }
    val detailImageAspectCache = remember { mutableStateMapOf<String, Float>() }
    // 번호 목록의 번호
    val numberedIndices = remember(state.detailBlocks) {
        buildMap {
            var n = 0
            state.detailBlocks.forEach { b ->
                if (b.type == EditorBlockType.TEXT && b.textStyle == RichTextBlockStyle.NUMBERED) {
                    n += 1
                    put(b.id, n)
                } else {
                    n = 0
                }
            }
        }
    }
    val focusedTextBlock = state.detailBlocks.firstOrNull {
        it.id == state.focusedBlockId && it.type == EditorBlockType.TEXT
    }
    val focusedSelection = previewFocusedSelection
        ?.takeIf { it.first == focusedTextBlock?.id }
        ?.second
        ?: focusedTextBlock?.id?.let { blockSelections[it] }
        ?: focusedTextBlock?.text?.length?.let(::TextRange)
        ?: TextRange(0)

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onIntent(CreateProductIntent.AddImages(uris))
        }
    }

    val detailImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            // 커서 위치에 이미지 추가
            val cursorOffset = state.focusedBlockId?.let { blockSelections[it]?.start }
            onIntent(CreateProductIntent.InsertDetailImages(uris, cursorOffset))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .verticalScroll(rememberScrollState())
                .buttonNavigationPadding()
                .pointerInput(Unit) {
                    detectTapGestures { focusManager.clearFocus() }
                }
        ) {
            Spacer(modifier = Modifier.height(headerHeight + 8.dp))

            val visibleImageCount = state.existingImageUrls.count { it !in state.removedImageUrls } + state.selectedImageUris.size

            CollapsibleSectionHeader(
                title = "사진",
                isCollapsed = "images" in state.collapsedSections,
                onToggle = { onIntent(CreateProductIntent.ToggleSectionCollapse("images")) },
                summary = "$visibleImageCount / 10"
            )

            AnimatedVisibility(
                visible = "images" !in state.collapsedSections,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                val allImages = state.existingImageUrls.filter { it !in state.removedImageUrls }

                ProductImageGallery(
                    existingImageUrls = allImages,
                    selectedImageUris = state.selectedImageUris,
                    onAddImagesClick = {
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemoveExistingImage = { onIntent(CreateProductIntent.RemoveExistingImage(it)) },
                    onRemoveNewImage = { onIntent(CreateProductIntent.RemoveImage(it)) }
                )
            }

            SectionBand()

            CollapsibleSectionHeader(
                title = "기본 정보",
                isCollapsed = "basic" in state.collapsedSections,
                onToggle = { onIntent(CreateProductIntent.ToggleSectionCollapse("basic")) },
                summary = state.name
            )

            AnimatedVisibility(
                visible = "basic" !in state.collapsedSections,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                BasicInfoFields(state = state, onIntent = onIntent)
            }

            SectionBand()

            // 판매 정보
            val tierLabel = if (state.requiredTier == SubscriptionPlanTier.FREE) "전체 공개" else state.requiredTier.label
            CollapsibleSectionHeader(
                title = "판매 정보",
                isCollapsed = "sales" in state.collapsedSections,
                onToggle = { onIntent(CreateProductIntent.ToggleSectionCollapse("sales")) },
                summary = listOfNotNull(
                    state.price.toLongOrNull()?.toFormattedPrice(),
                    state.stock.toLongOrNull()?.let { "재고 ${it.toFormattedNumber()}개" },
                    tierLabel
                ).joinToString(" · ")
            )

            AnimatedVisibility(
                visible = "sales" !in state.collapsedSections,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                SalesInfoFields(state = state, onIntent = onIntent)
            }

            SectionBand()

            CollapsibleSectionHeader(
                title = "상세 내용",
                isCollapsed = "detail" in state.collapsedSections,
                onToggle = { onIntent(CreateProductIntent.ToggleSectionCollapse("detail")) }
            )

            AnimatedVisibility(
                visible = "detail" !in state.collapsedSections,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column {
                    // 상세 내용, 끌어서 순서 변경
                    var regions by remember(state.detailBlocks) {
                        mutableStateOf(state.detailBlocks.toDetailRegions())
                    }
                    ReorderableColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(1f)  // 끄는 블록을 맨 위에 그림
                            .padding(bottom = 8.dp),
                        list = regions,
                        onSettle = { fromIndex, toIndex ->
                            val key = regions.getOrNull(fromIndex)?.firstOrNull()?.id
                            regions = regions.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
                            if (key != null) onIntent(CreateProductIntent.MoveRegion(key, toIndex))
                        }
                    ) { _, regionBlocks, isDragging ->
                        val firstBlock = regionBlocks.first()
                        val isImageRegion = regionBlocks.size == 1 && firstBlock.type == EditorBlockType.IMAGE
                        // 커서가 튀지 않게 고정 key 사용
                        key(firstBlock.id) {
                            ReorderableItem {
                                // 끄는 동안 작은 조각으로 표시
                                val dragShape = MaterialTheme.shapes.medium
                                val chipLift = Modifier
                                    .padding(horizontal = 16.dp)
                                    .shadow(8.dp, dragShape)
                                    .background(MaterialTheme.colorScheme.surface, dragShape)
                                    .border(1.dp, MaterialTheme.colorScheme.primary, dragShape)
                                if (isImageRegion) {
                                    val imageModel = firstBlock.imageUri ?: firstBlock.imageUrl
                                    val aspectKey = imageModel?.toString() ?: firstBlock.id
                                    // 손잡이를 바깥에 둬야 내용이 바뀌어도 끌기가 이어짐
                                    Box(
                                        modifier = Modifier.longPressDraggableHandle(
                                            onDragStarted = {
                                                focusManager.clearFocus()
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        )
                                    ) {
                                        if (isDragging) {
                                            DragChip(imageModel = imageModel, label = "사진", modifier = chipLift)
                                        } else {
                                            EditorDetailImageBlock(
                                                model = imageModel,
                                                onRemove = { onIntent(CreateProductIntent.RemoveBlock(firstBlock.id)) },
                                                onTap = { onIntent(CreateProductIntent.ToggleTextAfterImage(firstBlock.id)) },
                                                initialAspectRatio = detailImageAspectCache[aspectKey],
                                                onAspectRatioResolved = { detailImageAspectCache[aspectKey] = it }
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (isDragging) chipLift else Modifier),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // 끄는 동안 내용만 작은 조각으로 변경
                                        if (isDragging) {
                                            DragChip(
                                                imageModel = null,
                                                label = regionBlocks.firstOrNull { it.text.isNotBlank() }
                                                    ?.text?.lineSequence()?.first().orEmpty(),
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else Column(modifier = Modifier.weight(1f)) {
                                            regionBlocks.forEach { block ->
                                                key(block.id) {
                                                    RichEditorTextField(
                                                        block = block,
                                                        isFocused = block.id == state.focusedBlockId,
                                                        pendingFocus = block.id == state.pendingFocusBlockId,
                                                        onRequestMergeBackward = {
                                                            onIntent(CreateProductIntent.MergeBlockBackward(block.id))
                                                        },
                                                        onSplitListItem = { offset ->
                                                            onIntent(CreateProductIntent.SplitListItem(block.id, offset))
                                                        },
                                                        onExitQuote = { offset ->
                                                            onIntent(CreateProductIntent.ExitQuote(block.id, offset))
                                                        },
                                                        listNumber = numberedIndices[block.id],
                                                        onTextChange = { text, cursor ->
                                                            onIntent(CreateProductIntent.UpdateBlockText(block.id, text, cursor))
                                                        },
                                                        onSelectionChange = { selection ->
                                                            blockSelections[block.id] = selection
                                                        },
                                                        onFocus = { onIntent(CreateProductIntent.FocusBlock(block.id)) },
                                                        onFocusStateChange = { focused ->
                                                            if (focused) {
                                                                focusedEditorIds[block.id] = true
                                                            } else {
                                                                focusedEditorIds.remove(block.id)
                                                            }
                                                        },
                                                        modifier = Modifier.padding(start = 16.dp, end = 4.dp),
                                                        bottomReserve = bottomContentHeight,
                                                        selectionOverride = previewFocusedSelection
                                                            ?.takeIf { it.first == block.id }
                                                            ?.second
                                                    )
                                                }
                                            }
                                        }
                                        // 순서 변경 손잡이
                                        Icon(
                                            painter = painterResource(R.drawable.ic_chart_no_axes_gantt),
                                            contentDescription = "영역 순서 이동",
                                            tint = if (isDragging) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            },
                                            modifier = Modifier
                                                .padding(end = 10.dp)
                                                .size(24.dp)
                                                .draggableHandle(
                                                    onDragStarted = {
                                                        focusManager.clearFocus()
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DetailEndRow(
                        lastImageId = state.detailBlocks.lastOrNull()?.takeIf { it.type == EditorBlockType.IMAGE }?.id,
                        showAttach = !(isEditorFocused && isImeVisible),
                        onAddText = { onIntent(CreateProductIntent.ToggleTextAfterImage(it)) },
                        onAddImage = {
                            focusManager.clearFocus()
                            detailImagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(bottomContentHeight + 10.dp))
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }

        // 로딩·오류
        if (state.isLoading || state.error != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor)
                    .padding(top = headerHeight),
                contentAlignment = Alignment.Center
            ) {
                if (state.isLoading) {
                    CenteredLoadingIndicator(size = LoadingIndicatorSize.Large)
                } else {
                    ListErrorState(
                        title = "상품 정보를 불러오지 못했습니다",
                        reason = state.error,
                        onRetry = { onIntent(CreateProductIntent.Retry) }
                    )
                }
            }
        }

        HazeScreenHeader(
            title = if (state.isEditMode) "상품 수정" else "상품 등록",
            hazeState = hazeState,
            backgroundColor = backgroundColor,
            onNavigateBack = { onIntent(CreateProductIntent.NavigateBack) },
            onHeightMeasured = { headerHeight = it },
            actions = {
                GlassActionButton(
                    onClick = { onIntent(CreateProductIntent.Save) },
                    modifier = Modifier.align(Alignment.CenterEnd),
                    hazeState = hazeState,
                    enabled = !state.isSaving
                ) {
                    Text(
                        text = "저장",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onGloballyPositioned { coordinates ->
                    bottomContentHeight = with(density) { coordinates.size.height.toDp() }
                }
        ) {
            // 하단 바는 상세 글을 쓸 때만 표시
            if (focusedTextBlock != null && isEditorFocused && isImeVisible) {
                CreateProductBottomBar(
                    hazeState = hazeState,
                    backgroundColor = backgroundColor,
                    onImageClick = {
                        focusManager.clearFocus()
                        detailImagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onTextFormatClick = { onIntent(CreateProductIntent.ToggleTextFormatBar) },
                    isFormatOpen = state.showTextFormatBar
                ) {
                    val formatProgress by animateFloatAsState(
                        if (state.showTextFormatBar) 1f else 0f,
                        spring(1f, 1100f),
                        label = "formatBar"
                    )
                    val showsFormatBar by remember { derivedStateOf { formatProgress > 0f } }
                    if (showsFormatBar) {
                        RichTextActionBar(
                            block = focusedTextBlock,
                            selection = focusedSelection,
                            typingFormat = state.typingFormats[focusedTextBlock.id],
                            hazeState = hazeState,
                            backgroundColor = backgroundColor,
                            progress = { formatProgress },
                            modifier = Modifier.weight(1f),
                            onToggleBold = { onIntent(CreateProductIntent.ToggleBold(focusedTextBlock.id, it.start, it.end)) },
                            onToggleItalic = { onIntent(CreateProductIntent.ToggleItalic(focusedTextBlock.id, it.start, it.end)) },
                            onToggleUnderline = { onIntent(CreateProductIntent.ToggleUnderline(focusedTextBlock.id, it.start, it.end)) },
                            onToggleStrikethrough = {
                                onIntent(CreateProductIntent.ToggleStrikethrough(focusedTextBlock.id, it.start, it.end))
                            },
                            onSetTextColor = { colorHex ->
                                onIntent(
                                    CreateProductIntent.SetTextColor(
                                        focusedTextBlock.id,
                                        focusedSelection.start,
                                        focusedSelection.end,
                                        colorHex
                                    )
                                )
                            },
                            onUpdateTextStyle = {
                                onIntent(CreateProductIntent.UpdateBlockTextStyle(focusedTextBlock.id, it, focusedSelection.start))
                            },
                            onUpdateTextAlignment = { onIntent(CreateProductIntent.UpdateBlockTextAlignment(focusedTextBlock.id, it)) }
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
                .padding(bottom = bottomContentHeight)
        )
    }

    if (state.showTagBottomSheet) {
        TagBottomSheet(
            sheetState = tagSheetState,
            isCreator = true,
            tags = state.pendingTags,
            sectionTags = state.sectionTags,
            selectedSectionTagId = state.pendingSectionTagId,
            isLoadingSectionTags = state.isLoadingSectionTags,
            onAddTag = { tag -> onIntent(CreateProductIntent.AddTag(tag)) },
            onRemoveTag = { tag -> onIntent(CreateProductIntent.RemoveTag(tag)) },
            onSelectSectionTag = { tagId -> onIntent(CreateProductIntent.SelectSectionTag(tagId)) },
            onCreateSectionTag = { name -> onIntent(CreateProductIntent.CreateSectionTag(name)) },
            onUpdateSectionTag = { tagId, name -> onIntent(CreateProductIntent.UpdateSectionTag(tagId, name)) },
            onDeleteSectionTag = { tagId -> onIntent(CreateProductIntent.DeleteSectionTag(tagId)) },
            onConfirm = { onIntent(CreateProductIntent.ConfirmTagChanges) },
            onDismiss = { onIntent(CreateProductIntent.CloseTagBottomSheet) },
            snackbarMessage = state.tagSnackbarMessage,
            onSnackbarDismiss = { onIntent(CreateProductIntent.DismissTagSnackbar) }
        )
    }
}

/** 기본 정보 구역: 이름·설명 */
@Composable
private fun BasicInfoFields(
    state: CreateProductState,
    onIntent: (CreateProductIntent) -> Unit
) {
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FormSection(title = "상품명") {
            FormTextField(
                value = state.name,
                onValueChange = { onIntent(CreateProductIntent.UpdateName(it)) },
                placeholder = "상품명",
                isError = state.nameError != null,
                errorMessage = state.nameError
            )
        }
        FormSection(title = "상품 설명") {
            FormTextField(
                value = state.description,
                onValueChange = { onIntent(CreateProductIntent.UpdateDescription(it)) },
                placeholder = "상품 설명",
                singleLine = false,
                minLines = 2,
                maxLength = 2000,
                isError = state.descriptionError != null,
                errorMessage = state.descriptionError
            )
        }
    }
}

/** 판매 정보 구역: 정가·판매가·재고 */
@Composable
private fun SalesInfoFields(
    state: CreateProductState,
    onIntent: (CreateProductIntent) -> Unit
) {
    val focusManager = LocalFocusManager.current
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    FormSection(title = "정가") {
                        FormTextField(
                            value = state.originalPrice,
                            onValueChange = { onIntent(CreateProductIntent.UpdateOriginalPrice(it.filter { c -> c.isDigit() })) },
                            placeholder = "할인할 때만",
                            keyboardType = KeyboardType.Number,
                            prefix = "₩",
                            numberFormat = true
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    FormSection(title = "판매가") {
                        FormTextField(
                            value = state.price,
                            onValueChange = { onIntent(CreateProductIntent.UpdatePrice(it.filter { c -> c.isDigit() })) },
                            placeholder = "0",
                            keyboardType = KeyboardType.Number,
                            prefix = "₩",
                            numberFormat = true,
                            isError = state.priceError != null,
                            errorMessage = state.priceError
                        )
                    }
                }
            }
            // 정가가 판매가보다 클 때만 표시
            discountRatePercent(state.originalPrice, state.price)?.let { rate ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "할인율",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.alignByBaseline()
                    )
                    Text(
                        text = "$rate%",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                FormSection(title = "재고") {
                    FormTextField(
                        value = state.stock,
                        onValueChange = { onIntent(CreateProductIntent.UpdateStock(it.filter { c -> c.isDigit() })) },
                        placeholder = "0",
                        keyboardType = KeyboardType.Number,
                        numberFormat = true,
                        isError = state.stockError != null,
                        errorMessage = state.stockError
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
        }

        TierSelector(
            selectedTier = state.requiredTier,
            planTiers = state.planTiers,
            loadFailed = state.planTiersLoadFailed,
            isRetrying = state.isRetryingPlanTiers,
            onTierSelected = { onIntent(CreateProductIntent.UpdateRequiredTier(it)) },
            onRetry = { onIntent(CreateProductIntent.RetryPlanTiers) }
        )

        ProductTagField(
            sectionTagName = state.sectionTags.find { it.id == state.selectedSectionTagId }?.name,
            tags = state.tags,
            onClick = {
                focusManager.clearFocus()
                onIntent(CreateProductIntent.OpenTagBottomSheet)
            }
        )
    }
}

@Composable
private fun ProductTagField(
    sectionTagName: String?,
    tags: List<String>,
    onClick: () -> Unit
) {
    val isEmpty = sectionTagName == null && tags.isEmpty()
    Column {
        Text(
            text = "태그",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        FlowRow(
            modifier = Modifier.clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            ),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sectionTagName?.let { name ->
                TagPill(text = "#$name", isSection = true)
            }
            tags.forEach { tag -> TagPill(text = "#$tag", isSection = false) }
            AddTagPill(text = if (isEmpty) "태그 추가" else "추가")
        }
    }
}

@Composable
private fun TagPill(text: String, isSection: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (isSection) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .background(
                color = if (isSection) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant,
                shape = CircleShape
            )
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

/** 태그 추가 버튼 */
@Composable
private fun AddTagPill(text: String) {
    val dashColor = MaterialTheme.colorScheme.outline
    Row(
        modifier = Modifier
            .drawBehind {
                drawRoundRect(
                    color = dashColor,
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
                    cornerRadius = CornerRadius(size.height / 2)
                )
            }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_plus),
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 상세 내용 맨 아래, 글이나 사진 추가 */
@Composable
private fun DetailEndRow(
    lastImageId: String?,
    showAttach: Boolean,
    onAddText: (String) -> Unit,
    onAddImage: () -> Unit
) {
    val dashColor = MaterialTheme.colorScheme.outlineVariant
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        if (lastImageId != null) {
            Text(
                text = "내용을 입력하세요",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawLine(
                            color = dashColor,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
                        )
                    }
                    .clickable(
                        interactionSource = null,
                        indication = null
                    ) { onAddText(lastImageId) }
                    .padding(vertical = 12.dp)
            )
        }
        // 글을 쓰는 중에는 하단 바 버튼을 쓰므로 숨김
        if (showAttach) {
            Icon(
                painter = painterResource(R.drawable.ic_image),
                contentDescription = "사진 넣기",
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(24.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false),
                        onClick = onAddImage
                    ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 끄는 동안 보이는 작은 조각 */
@Composable
private fun DragChip(
    imageModel: Any?,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = null,
                modifier = Modifier
                    .size(36.dp)
                    .clip(MaterialTheme.shapes.small),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_type),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
