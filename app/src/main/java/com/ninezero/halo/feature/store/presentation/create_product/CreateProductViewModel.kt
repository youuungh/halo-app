package com.ninezero.halo.feature.store.presentation.create_product

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.feature.feed.domain.model.MediaDraftTargetType
import com.ninezero.halo.feature.feed.domain.repository.MediaDraftRepository
import com.ninezero.halo.feature.profile.domain.usecase.GetCachedMyProfileUseCase
import com.ninezero.halo.feature.profile.domain.usecase.GetMyProfileUseCase
import com.ninezero.halo.feature.store.domain.model.CreateProductRequest
import com.ninezero.halo.feature.store.domain.model.DetailContentBlock
import com.ninezero.halo.feature.store.domain.model.ProductImageRef
import com.ninezero.halo.feature.store.domain.model.RichTextAlignment
import com.ninezero.halo.feature.store.domain.model.RichTextBlockStyle
import com.ninezero.halo.feature.store.domain.model.UpdateProductRequest
import com.ninezero.halo.feature.store.domain.repository.ProductRepository
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionPlanTier
import com.ninezero.halo.feature.subscription.domain.usecase.GetMyPlanTiersUseCase
import com.ninezero.halo.feature.tag.domain.model.TagTargetType
import com.ninezero.halo.feature.tag.domain.usecase.CreateTagUseCase
import com.ninezero.halo.feature.tag.domain.usecase.DeleteTagUseCase
import com.ninezero.halo.feature.tag.domain.usecase.GetCreatorTagsUseCase
import com.ninezero.halo.feature.tag.domain.usecase.UpdateTagUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.blockingIntent
import org.orbitmvi.orbit.syntax.Syntax
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

private const val MAX_TAGS = 5
private const val MAX_SECTION_TAGS = 3
private const val MAX_IMAGES = 10
private const val MAX_DETAIL_CONTENT_IMAGES = 30

@HiltViewModel
class CreateProductViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productRepository: ProductRepository,
    private val mediaDraftRepository: MediaDraftRepository,
    private val getCachedMyProfileUseCase: GetCachedMyProfileUseCase,
    private val getMyProfileUseCase: GetMyProfileUseCase,
    private val getCreatorTagsUseCase: GetCreatorTagsUseCase,
    private val createTagUseCase: CreateTagUseCase,
    private val updateTagUseCase: UpdateTagUseCase,
    private val deleteTagUseCase: DeleteTagUseCase,
    private val getMyPlanTiersUseCase: GetMyPlanTiersUseCase
) : ViewModel(), OrbitContainerHost<CreateProductState, CreateProductState, CreateProductSideEffect> {

    private val productId: Int? = savedStateHandle.get<Int>("productId")?.takeIf { it > 0 }

    override val container: OrbitContainer<CreateProductState, CreateProductState, CreateProductSideEffect> =
        orbitContainer(
            CreateProductState(
                isEditMode = productId != null,
                productId = productId
            ).let { if (productId == null) it.copy(initialForm = it.toFormSnapshot()) else it }
        )

    init {
        if (productId != null) loadProduct(productId)
        loadSectionTags()
        loadPlanTiers()
    }

    // 플랜이 없는 등급은 등록할 수 없음
    private fun loadPlanTiers() = intent {
        getMyPlanTiersUseCase()
            .onSuccess { tiers -> reduce { state.copy(planTiers = tiers) } }
            .onFailure { reduce { state.copy(planTiersLoadFailed = true) } }
    }

    private fun retryPlanTiers() = intent {
        if (state.isRetryingPlanTiers) return@intent
        reduce { state.copy(isRetryingPlanTiers = true) }
        getMyPlanTiersUseCase()
            .onSuccess { tiers ->
                reduce { state.copy(planTiers = tiers, planTiersLoadFailed = false, isRetryingPlanTiers = false) }
            }
            .onFailure { error ->
                reduce {
                    state.copy(
                        isRetryingPlanTiers = false,
                        snackbarState = SnackbarState(error.message ?: "멤버십 등급을 불러오지 못했습니다")
                    )
                }
            }
    }

    fun onIntent(intent: CreateProductIntent) {
        when (intent) {
            is CreateProductIntent.NavigateBack -> navigateBack()
            is CreateProductIntent.ConfirmExit -> confirmExit()
            is CreateProductIntent.DismissExitConfirm -> dismissExitConfirm()
            is CreateProductIntent.UpdateName -> updateName(intent.name)
            is CreateProductIntent.UpdateDescription -> updateDescription(intent.description)
            is CreateProductIntent.UpdatePrice -> updatePrice(intent.price)
            is CreateProductIntent.UpdateOriginalPrice -> updateOriginalPrice(intent.originalPrice)
            is CreateProductIntent.UpdateStock -> updateStock(intent.stock)
            is CreateProductIntent.UpdateRequiredTier -> updateRequiredTier(intent.tier)
            is CreateProductIntent.RetryPlanTiers -> retryPlanTiers()
            is CreateProductIntent.AddImages -> addImages(intent.uris)
            is CreateProductIntent.RemoveImage -> removeImage(intent.uri)
            is CreateProductIntent.RemoveExistingImage -> removeExistingImage(intent.url)
            is CreateProductIntent.Save -> save()
            is CreateProductIntent.SnackbarDismissed -> dismissSnackbar()
            // 상세 콘텐츠 블록 에디터
            is CreateProductIntent.UpdateBlockText -> updateBlockText(intent.blockId, intent.text, intent.cursorPosition)
            is CreateProductIntent.RemoveBlock -> removeBlock(intent.blockId)
            is CreateProductIntent.MoveRegion -> moveRegion(intent.fromBlockId, intent.toIndex)
            is CreateProductIntent.ToggleTextAfterImage -> toggleTextAfterImage(intent.imageId)
            is CreateProductIntent.InsertDetailImages -> insertDetailImages(intent.uris, intent.cursorOffset)
            is CreateProductIntent.MergeBlockBackward -> mergeBlockBackward(intent.blockId)
            is CreateProductIntent.SplitListItem -> splitListItem(intent.blockId, intent.splitOffset)
            is CreateProductIntent.ExitQuote -> exitQuote(intent.blockId, intent.splitOffset)
            is CreateProductIntent.FocusBlock -> focusBlock(intent.blockId)
            is CreateProductIntent.ToggleTextFormatBar -> toggleTextFormatBar()
            is CreateProductIntent.ToggleBold -> toggleBold(intent.blockId, intent.start, intent.end)
            is CreateProductIntent.ToggleItalic -> toggleItalic(intent.blockId, intent.start, intent.end)
            is CreateProductIntent.ToggleUnderline -> toggleUnderline(intent.blockId, intent.start, intent.end)
            is CreateProductIntent.ToggleStrikethrough -> toggleStrikethrough(intent.blockId, intent.start, intent.end)
            is CreateProductIntent.SetTextColor -> setTextColor(intent.blockId, intent.start, intent.end, intent.colorHex)
            is CreateProductIntent.UpdateBlockTextStyle -> updateBlockTextStyle(intent.blockId, intent.textStyle, intent.cursorOffset)
            is CreateProductIntent.UpdateBlockTextAlignment -> updateBlockAlign(intent.blockId, intent.alignment)
            // 태그
            is CreateProductIntent.OpenTagBottomSheet -> openTagBottomSheet()
            is CreateProductIntent.CloseTagBottomSheet -> closeTagBottomSheet()
            is CreateProductIntent.ConfirmTagChanges -> confirmTagChanges()
            is CreateProductIntent.AddTag -> addTag(intent.tag)
            is CreateProductIntent.RemoveTag -> removeTag(intent.tag)
            is CreateProductIntent.SelectSectionTag -> selectSectionTag(intent.tagId)
            is CreateProductIntent.CreateSectionTag -> createSectionTag(intent.name)
            is CreateProductIntent.UpdateSectionTag -> updateSectionTag(intent.tagId, intent.name)
            is CreateProductIntent.DeleteSectionTag -> deleteSectionTag(intent.tagId)
            is CreateProductIntent.DismissTagSnackbar -> dismissTagSnackbar()
            is CreateProductIntent.ToggleSectionCollapse -> toggleSectionCollapse(intent.section)
            is CreateProductIntent.Retry -> productId?.let { loadProduct(it) }
        }
    }

    private fun toggleSectionCollapse(section: String) = intent {
        val updated = if (section in state.collapsedSections) {
            state.collapsedSections - section
        } else {
            state.collapsedSections + section
        }
        reduce { state.copy(collapsedSections = updated) }
    }

    private fun loadProduct(productId: Int) = intent {
        reduce { state.copy(isLoading = true, error = null) }

        productRepository.getProduct(productId).onSuccess { product ->
            val blocks = mergeDetailContentToBlocks(product.detailContent).ifEmpty { listOf(EditorBlock()) }

            reduce {
                state.copy(
                    isLoading = false,
                    name = product.name,
                    description = product.description,
                    price = (product.basePrice ?: product.price).toString(),  // 타임딜 중이면 할인 전 가격
                    originalPrice = product.baseOriginalPrice?.toString() ?: "",
                    stock = product.stock.toString(),
                    brandName = product.brandName ?: "",
                    requiredTier = product.requiredTier,
                    loadedStock = product.stock,
                    loadedRequiredTier = product.requiredTier,
                    tags = product.tags,
                    selectedSectionTagId = product.sectionTag?.id,
                    existingImageUrls = product.imageUrls,
                    detailBlocks = blocks
                ).let { it.copy(initialForm = it.toFormSnapshot()) }
            }
        }.onFailure { error ->
            reduce {
                state.copy(
                    isLoading = false,
                    error = error.message ?: "상품 정보를 불러올 수 없습니다"
                )
            }
        }
    }

    private fun updateName(name: String) = blockingIntent {
        reduce { state.copy(name = name, nameError = null) }
    }

    private fun updateDescription(description: String) = blockingIntent {
        reduce { state.copy(description = description, descriptionError = null) }
    }

    private fun updatePrice(price: String) = blockingIntent {
        if (price.isEmpty() || price.all { it.isDigit() }) {
            reduce { state.copy(price = price, priceError = null) }
        }
    }

    private fun updateOriginalPrice(originalPrice: String) = blockingIntent {
        if (originalPrice.isEmpty() || originalPrice.all { it.isDigit() }) {
            reduce { state.copy(originalPrice = originalPrice) }
        }
    }

    private fun updateStock(stock: String) = blockingIntent {
        if (stock.isEmpty() || stock.all { it.isDigit() }) {
            reduce { state.copy(stock = stock, stockError = null) }
        }
    }

    private fun updateRequiredTier(tier: SubscriptionPlanTier) = intent {
        reduce { state.copy(requiredTier = tier) }
    }

    private fun addImages(uris: List<Uri>) = intent {
        val currentCount = state.selectedImageUris.size + state.existingImageUrls.size - state.removedImageUrls.size
        val available = MAX_IMAGES - currentCount
        if (available <= 0) {
            postSideEffect(CreateProductSideEffect.ShowToast("이미지는 최대 ${MAX_IMAGES}장까지 추가할 수 있습니다"))
            return@intent
        }
        val newUris = uris.take(available)
        reduce { state.copy(selectedImageUris = (state.selectedImageUris + newUris).distinct()) }
    }

    private fun removeImage(uri: Uri) = intent {
        reduce { state.copy(selectedImageUris = state.selectedImageUris - uri) }
    }

    private fun removeExistingImage(url: String) = intent {
        reduce { state.copy(removedImageUrls = state.removedImageUrls + url) }
    }

    private fun save() = intent {
        var hasError = false
        var nameError: String? = null
        var descriptionError: String? = null
        var priceError: String? = null
        var stockError: String? = null

        if (state.name.isBlank()) {
            nameError = "상품명을 입력해주세요"
            hasError = true
        } else if (state.name.length < 2) {
            nameError = "상품명은 2자 이상 입력해주세요"
            hasError = true
        }
        if (state.description.isBlank()) {
            descriptionError = "상품 설명을 입력해주세요"
            hasError = true
        }
        if (state.price.isBlank()) {
            priceError = "가격을 입력해주세요"
            hasError = true
        } else if ((state.price.toLongOrNull() ?: 0) <= 0) {
            priceError = "올바른 가격을 입력해주세요"
            hasError = true
        }
        if (state.stock.isBlank()) {
            stockError = "재고를 입력해주세요"
            hasError = true
        } else if (state.stock.toIntOrNull() == null) {
            stockError = "올바른 재고를 입력해주세요"
            hasError = true
        }

        if (hasError) {
            reduce {
                state.copy(
                    nameError = nameError,
                    descriptionError = descriptionError,
                    priceError = priceError,
                    stockError = stockError
                )
            }
            return@intent
        }

        val currentState = state
        reduce { state.copy(isSaving = true) }

        // 이미지를 먼저 올린 뒤 상품 저장
        val imageDraftIds = mediaDraftRepository
            .createDrafts(MediaDraftTargetType.PRODUCT, currentState.selectedImageUris.map { it.toString() })
            .getOrElse { return@intent failSave("이미지 업로드에 실패했습니다") }
        val detailImageUris = currentState.detailBlocks
            .filter { it.type == EditorBlockType.IMAGE && it.imageUrl == null }
            .mapNotNull { it.imageUri?.toString() }
        val detailDraftIds = mediaDraftRepository.createDrafts(MediaDraftTargetType.PRODUCT, detailImageUris)
            .getOrElse { return@intent failSave("상세 이미지 업로드에 실패했습니다") }
        if (detailDraftIds.size != detailImageUris.size) {  // 빠진 이미지가 있으면 블록 순서가 어긋남
            return@intent failSave("상세 이미지 업로드에 실패했습니다")
        }
        val detailContent = buildDetailContentBlocks(currentState.detailBlocks, ArrayDeque(detailDraftIds))

        val currentProductId = currentState.productId
        val result = if (currentState.isEditMode && currentProductId != null) {
            productRepository.updateProduct(
                productId = currentProductId,
                request = buildUpdateRequest(currentState, imageDraftIds, detailContent)
            )
        } else {
            productRepository.createProduct(
                request = buildCreateRequest(currentState, imageDraftIds, detailContent)
            )
        }

        result.onSuccess {
            reduce { state.copy(isSaving = false) }
            postSideEffect(CreateProductSideEffect.SaveSuccess)
        }.onFailure { error ->
            failSave(error.message ?: "저장에 실패했습니다")
        }
    }

    /** 저장 중단 */
    private suspend fun Syntax<CreateProductState, CreateProductSideEffect>.failSave(message: String) {  // 올린 이미지는 서버가 나중에 정리
        reduce { state.copy(isSaving = false, snackbarState = SnackbarState(message)) }
    }

    private fun buildCreateRequest(
        currentState: CreateProductState,
        imageDraftIds: List<Int>,
        detailContent: List<DetailContentBlock>
    ): CreateProductRequest {
        val tagIds = currentState.selectedSectionTagId?.let { listOf(it) }
        return CreateProductRequest(
            name = currentState.name.trim(),
            description = currentState.description.trim(),
            price = currentState.price,
            originalPrice = currentState.originalPrice.ifBlank { null },
            stock = currentState.stock.toIntOrNull() ?: 0,
            brandName = currentState.brandName.ifBlank { null },
            requiredTier = currentState.requiredTier,
            imageDraftIds = imageDraftIds,
            detailContent = detailContent.ifEmpty { null },
            tags = currentState.tags.ifEmpty { null },
            tagIds = tagIds,
            sectionTagId = currentState.selectedSectionTagId
        )
    }

    private fun buildUpdateRequest(
        currentState: CreateProductState,
        imageDraftIds: List<Int>,
        detailContent: List<DetailContentBlock>
    ): UpdateProductRequest {
        // 남긴 기존 이미지 뒤에 새 이미지
        val images = currentState.existingImageUrls
            .filterNot { it in currentState.removedImageUrls }
            .map { ProductImageRef.Existing(it) } + imageDraftIds.map { ProductImageRef.Draft(it) }
        return UpdateProductRequest(
            name = currentState.name.trim(),
            description = currentState.description.trim(),
            price = currentState.price,
            originalPrice = currentState.originalPrice.trim(),  // 빈 값을 보내면 정가 삭제
            // 재고·티어는 바꾼 경우만, 서버 값 덮지 않게
            stock = (currentState.stock.toIntOrNull() ?: 0).takeIf { it != currentState.loadedStock },
            brandName = currentState.brandName.ifBlank { null },
            requiredTier = currentState.requiredTier.takeIf { it != currentState.loadedRequiredTier },
            images = images,
            // null이면 유지되므로 비었어도 전송
            detailContent = detailContent,
            tags = currentState.tags,
            tagIds = listOfNotNull(currentState.selectedSectionTagId),
            sectionTagId = currentState.selectedSectionTagId
        )
    }

    private fun navigateBack() = intent {
        if (state.hasUnsavedChanges) {
            reduce { state.copy(showExitConfirmDialog = true) }
        } else {
            postSideEffect(CreateProductSideEffect.NavigateBack)
        }
    }

    private fun confirmExit() = intent {
        reduce { state.copy(showExitConfirmDialog = false) }
        postSideEffect(CreateProductSideEffect.NavigateBack)
    }

    private fun dismissExitConfirm() = intent {
        reduce { state.copy(showExitConfirmDialog = false) }
    }

    private fun dismissSnackbar() = intent {
        reduce { state.copy(snackbarState = null) }
    }

    // 상세 콘텐츠 블록 에디터
    private fun updateBlockText(blockId: String, newText: String, cursorPosition: Int) = blockingIntent {
        reduce {
            state.copy(
                detailBlocks = state.detailBlocks.map { block ->
                    if (block.id == blockId) {
                        val newFormats = adjustFormats(
                            oldText = block.text,
                            newText = newText,
                            oldFormats = block.formats,
                            cursorPosition = cursorPosition,
                            typingFormat = state.typingFormats[blockId]
                        )
                        block.copy(text = newText, formats = newFormats)
                    } else block
                }
            )
        }
    }

    private fun removeBlock(blockId: String) = intent {
        val blocks = state.detailBlocks.filter { it.id != blockId }
        // 앞뒤 글은 합치지 않음
        reduce {
            state.copy(
                detailBlocks = blocks.ifEmpty { listOf(EditorBlock()) }
            )
        }
    }

    private fun moveRegion(fromBlockId: String, toIndex: Int) = intent {
        val blocks = state.detailBlocks.moveRegion(fromBlockId, toIndex) ?: return@intent
        reduce { state.copy(detailBlocks = blocks) }
    }

    private fun toggleTextAfterImage(imageId: String) = intent {
        val blocks = state.detailBlocks
        val index = blocks.indexOfFirst { it.id == imageId }
        if (index < 0) return@intent
        val next = blocks.getOrNull(index + 1)
        when {
            next != null && next.type == EditorBlockType.TEXT && next.text.isEmpty() -> {
                val updated = blocks.toMutableList().also { it.removeAt(index + 1) }
                reduce {
                    state.copy(
                        detailBlocks = updated.ifEmpty { listOf(EditorBlock()) },
                        focusedBlockId = null
                    )
                }
            }
            next != null && next.type == EditorBlockType.TEXT -> {
                reduce { state.copy(focusedBlockId = next.id, pendingFocusBlockId = next.id) }
            }
            else -> {
                val newBlock = EditorBlock(type = EditorBlockType.TEXT)
                val updated = blocks.toMutableList().also { it.add(index + 1, newBlock) }
                reduce {
                    state.copy(
                        detailBlocks = updated,
                        focusedBlockId = newBlock.id,
                        pendingFocusBlockId = newBlock.id
                    )
                }
            }
        }
    }

    private fun insertDetailImages(uris: List<Uri>, cursorOffset: Int?) = intent {
        val currentImageCount = state.detailBlocks.count { it.type == EditorBlockType.IMAGE }
        val available = MAX_DETAIL_CONTENT_IMAGES - currentImageCount
        if (available <= 0) {
            postSideEffect(CreateProductSideEffect.ShowToast("상세 콘텐츠 이미지는 최대 ${MAX_DETAIL_CONTENT_IMAGES}장까지 추가할 수 있습니다"))
            return@intent
        }
        val imageBlocks = uris.take(available).map { EditorBlock(type = EditorBlockType.IMAGE, imageUri = it) }
        applyEdit(state.detailBlocks.insertImages(imageBlocks, state.focusedBlockId, cursorOffset))
    }

    private fun mergeBlockBackward(blockId: String) = intent {
        applyEdit(state.detailBlocks.mergeBackward(blockId))
    }

    private fun focusBlock(blockId: String?) = intent {
        // 포커스를 옮겼으면 요청 해제
        val pending = if (state.pendingFocusBlockId == blockId) null else state.pendingFocusBlockId
        reduce { state.copy(focusedBlockId = blockId, pendingFocusBlockId = pending) }
    }

    private fun toggleTextFormatBar() = intent {
        reduce { state.copy(showTextFormatBar = !state.showTextFormatBar) }
    }

    private fun toggleBold(blockId: String, start: Int, end: Int) = intent {
        toggleInlineFormat(blockId, start, end, { it.bold }) { format, enabled -> format.copy(bold = enabled) }
    }

    private fun toggleItalic(blockId: String, start: Int, end: Int) = intent {
        toggleInlineFormat(blockId, start, end, { it.italic }) { format, enabled -> format.copy(italic = enabled) }
    }

    private fun toggleUnderline(blockId: String, start: Int, end: Int) = intent {
        toggleInlineFormat(blockId, start, end, { it.underline }) { format, enabled -> format.copy(underline = enabled) }
    }

    private fun toggleStrikethrough(blockId: String, start: Int, end: Int) = intent {
        toggleInlineFormat(blockId, start, end, { it.strikethrough }) { format, enabled ->
            format.copy(strikethrough = enabled)
        }
    }

    private fun setTextColor(blockId: String, start: Int, end: Int, colorHex: String?) = intent {
        toggleInlineFormat(blockId, start, end, { it.textColor == colorHex }) { format, enabled ->
            format.copy(textColor = if (enabled) colorHex else null)
        }
    }

    private fun updateBlockTextStyle(blockId: String, textStyle: RichTextBlockStyle, cursorOffset: Int) = intent {
        applyEdit(state.detailBlocks.changeTextStyle(blockId, textStyle, cursorOffset))
    }

    private fun splitListItem(blockId: String, splitOffset: Int) = intent {
        applyEdit(state.detailBlocks.splitListItem(blockId, splitOffset))
    }

    private fun exitQuote(blockId: String, splitOffset: Int) = intent {
        applyEdit(state.detailBlocks.exitQuote(blockId, splitOffset))
    }

    private fun updateBlockAlign(blockId: String, alignment: RichTextAlignment) = intent {
        reduce {
            state.copy(
                detailBlocks = state.detailBlocks.map { block ->
                    if (block.id == blockId) block.copy(textAlignment = alignment) else block
                }
            )
        }
    }

    /** 편집 결과와 포커스 반영 */
    private suspend fun Syntax<CreateProductState, CreateProductSideEffect>.applyEdit(edit: BlockEdit?) {
        if (edit == null) return
        reduce {
            if (edit.focusId == null) {
                state.copy(detailBlocks = edit.blocks)
            } else {
                state.copy(detailBlocks = edit.blocks, focusedBlockId = edit.focusId, pendingFocusBlockId = edit.focusId)
            }
        }
    }

    private suspend fun Syntax<CreateProductState, CreateProductSideEffect>.toggleInlineFormat(
        blockId: String,
        start: Int,
        end: Int,
        isEnabled: (CharFormat) -> Boolean,
        update: (CharFormat, Boolean) -> CharFormat
    ) {
        reduce {
            state.copy(
                detailBlocks = state.detailBlocks.map { block ->
                    if (block.id == blockId) {
                        if (start == end) return@map block
                        val newFormats = block.formats.toMutableList()
                        val allEnabled = (start until end).all { i -> i < newFormats.size && isEnabled(newFormats[i]) }
                        for (i in start until end.coerceAtMost(newFormats.size)) {
                            newFormats[i] = update(newFormats[i], !allEnabled)
                        }
                        block.copy(formats = newFormats)
                    } else block
                },
                typingFormats = state.typingFormats.toMutableMap().apply {
                    val targetBlock = state.detailBlocks.firstOrNull { it.id == blockId }
                    if (targetBlock != null && start == end) {
                        val baseFormat = this[blockId] ?: currentFormatAt(targetBlock.formats, start)
                        val nextEnabled = !isEnabled(baseFormat)
                        this[blockId] = update(baseFormat, nextEnabled)
                    }
                }
            )
        }
    }

    // 태그
    private fun openTagBottomSheet() = intent {
        reduce {
            state.copy(
                showTagBottomSheet = true,
                pendingTags = state.tags,
                pendingSectionTagId = state.selectedSectionTagId
            )
        }
    }

    private fun closeTagBottomSheet() = intent {
        reduce {
            state.copy(
                showTagBottomSheet = false,
                pendingTags = emptyList(),
                pendingSectionTagId = null
            )
        }
    }

    private fun confirmTagChanges() = intent {
        reduce {
            state.copy(
                showTagBottomSheet = false,
                tags = state.pendingTags,
                selectedSectionTagId = state.pendingSectionTagId,
                pendingTags = emptyList(),
                pendingSectionTagId = null
            )
        }
    }

    private fun addTag(tag: String) = intent {
        val trimmedTag = tag.trim()
        if (trimmedTag.isBlank()) return@intent

        if (state.pendingTags.size >= MAX_TAGS) {
            reduce { state.copy(tagSnackbarMessage = "태그는 최대 ${MAX_TAGS}개까지 추가할 수 있습니다") }
            return@intent
        }

        if (state.pendingTags.any { it.equals(trimmedTag, ignoreCase = true) }) {
            reduce { state.copy(tagSnackbarMessage = "이미 추가된 태그입니다") }
            return@intent
        }

        reduce {
            state.copy(pendingTags = state.pendingTags + trimmedTag)
        }
    }

    private fun removeTag(tag: String) = intent {
        reduce {
            state.copy(pendingTags = state.pendingTags - tag)
        }
    }

    private fun selectSectionTag(tagId: Int?) = intent {
        reduce {
            state.copy(pendingSectionTagId = tagId)
        }
    }

    private fun createSectionTag(name: String) = intent {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return@intent
        // 늦게 온 목록이 새 태그를 덮지 않게 로딩 중에는 막음
        if (state.isLoadingSectionTags) return@intent

        if (state.sectionTags.size >= MAX_SECTION_TAGS) {
            reduce { state.copy(tagSnackbarMessage = "섹션 태그는 최대 ${MAX_SECTION_TAGS}개까지 추가할 수 있습니다") }
            return@intent
        }

        reduce { state.copy(isLoadingSectionTags = true) }

        createTagUseCase(
            name = trimmedName,
            targetType = TagTargetType.PRODUCT,
            isSectionEnabled = true
        ).onSuccess { newTag ->
            reduce {
                state.copy(
                    sectionTags = state.sectionTags + newTag,
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = "섹션 태그가 추가되었습니다"
                )
            }
        }.onFailure { error ->
            reduce {
                state.copy(
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = error.message ?: "섹션 태그 추가에 실패했습니다"
                )
            }
        }
    }

    private fun updateSectionTag(tagId: Int, name: String) = intent {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return@intent
        if (state.isLoadingSectionTags) return@intent

        reduce { state.copy(isLoadingSectionTags = true) }

        updateTagUseCase(
            tagId = tagId,
            name = trimmedName
        ).onSuccess { updatedTag ->
            reduce {
                state.copy(
                    sectionTags = state.sectionTags.map { if (it.id == tagId) updatedTag else it },
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = "섹션 태그가 수정되었습니다"
                )
            }
        }.onFailure { error ->
            reduce {
                state.copy(
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = error.message ?: "섹션 태그 수정에 실패했습니다"
                )
            }
        }
    }

    private fun deleteSectionTag(tagId: Int) = intent {
        if (state.isLoadingSectionTags) return@intent
        reduce { state.copy(isLoadingSectionTags = true) }

        deleteTagUseCase(tagId).onSuccess {
            reduce {
                state.copy(
                    sectionTags = state.sectionTags.filter { it.id != tagId },
                    selectedSectionTagId = if (state.selectedSectionTagId == tagId) null else state.selectedSectionTagId,
                    pendingSectionTagId = if (state.pendingSectionTagId == tagId) null else state.pendingSectionTagId,
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = "섹션 태그가 삭제되었습니다"
                )
            }
        }.onFailure { error ->
            reduce {
                state.copy(
                    isLoadingSectionTags = false,
                    tagSnackbarMessage = error.message ?: "섹션 태그 삭제에 실패했습니다"
                )
            }
        }
    }

    private fun dismissTagSnackbar() = intent {
        reduce { state.copy(tagSnackbarMessage = null) }
    }

    private fun loadSectionTags() = intent {
        // 프로필을 받는 동안에도 태그 편집 막음
        reduce { state.copy(isLoadingSectionTags = true) }
        // 캐시에 없으면 서버에서 받음
        val myProfile = getCachedMyProfileUseCase() ?: getMyProfileUseCase().getOrNull()
        if (myProfile == null || !myProfile.isCreator) {
            reduce { state.copy(isLoadingSectionTags = false) }
            return@intent
        }

        getCreatorTagsUseCase(
            creatorId = myProfile.userId,
            targetType = TagTargetType.PRODUCT
        ).onSuccess { tags ->
            reduce {
                state.copy(
                    sectionTags = tags.filter { it.isSectionEnabled },
                    isLoadingSectionTags = false
                )
            }
        }.onFailure {
            reduce { state.copy(isLoadingSectionTags = false) }
        }
    }
}
