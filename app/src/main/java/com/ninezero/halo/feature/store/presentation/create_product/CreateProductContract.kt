package com.ninezero.halo.feature.store.presentation.create_product

import android.net.Uri
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.feature.store.domain.model.RichTextAlignment
import com.ninezero.halo.feature.store.domain.model.RichTextBlockStyle
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionPlanTier
import com.ninezero.halo.feature.tag.domain.model.Tag
import java.util.UUID

data class CharFormat(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val textColor: String? = null
)

/** 서식이 같은 글자끼리 묶음 */
internal fun splitByFormat(text: String, formats: List<CharFormat>): List<Pair<String, CharFormat>> {
    if (text.isEmpty()) return emptyList()
    val result = mutableListOf<Pair<String, CharFormat>>()
    var currentFormat = formats.getOrElse(0) { CharFormat() }
    var start = 0
    for (i in text.indices) {
        val format = formats.getOrElse(i) { CharFormat() }
        if (format != currentFormat) {
            result.add(text.substring(start, i) to currentFormat)
            currentFormat = format
            start = i
        }
    }
    result.add(text.substring(start) to currentFormat)
    return result
}

/** 상세 설명 편집 블록 */
data class EditorBlock(
    val id: String = UUID.randomUUID().toString(),
    // 함께 옮겨지는 글 묶음 id
    val regionId: String = UUID.randomUUID().toString(),
    val type: EditorBlockType = EditorBlockType.TEXT,
    val text: String = "",
    val formats: List<CharFormat> = emptyList(),
    val textStyle: RichTextBlockStyle = RichTextBlockStyle.PARAGRAPH,
    val textAlignment: RichTextAlignment = RichTextAlignment.START,
    val imageUri: Uri? = null,
    val imageUrl: String? = null,
    // 기존 이미지의 원본 크기
    val imageWidth: Int? = null,
    val imageHeight: Int? = null
)

enum class EditorBlockType { TEXT, IMAGE }

/** 끌어서 옮기는 단위로 묶음 */
fun List<EditorBlock>.toDetailRegions(): List<List<EditorBlock>> {  // regionId가 같은 연속된 글은 한 묶음
    val regions = mutableListOf<List<EditorBlock>>()
    val run = mutableListOf<EditorBlock>()
    fun flush() {
        if (run.isNotEmpty()) {
            regions.add(run.toList())
            run.clear()
        }
    }
    forEach { block ->
        if (block.type == EditorBlockType.TEXT) {
            if (run.isNotEmpty() && run.first().regionId != block.regionId) flush()
            run.add(block)
        } else {
            flush()
            regions.add(listOf(block))
        }
    }
    flush()
    return regions
}

data class CreateProductState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSaving: Boolean = false,
    val isEditMode: Boolean = false,
    val productId: Int? = null,
    // 폼 필드
    val name: String = "",
    val description: String = "",
    val price: String = "",
    val originalPrice: String = "",
    val stock: String = "",
    val brandName: String = "",
    val requiredTier: SubscriptionPlanTier = SubscriptionPlanTier.FREE,
    val planTiers: Set<SubscriptionPlanTier> = emptySet(),  // 활성 플랜이 있는 등급
    val planTiersLoadFailed: Boolean = false,
    val isRetryingPlanTiers: Boolean = false,
    // 불러온 값, 바뀐 경우만 전송
    val loadedStock: Int? = null,
    val loadedRequiredTier: SubscriptionPlanTier? = null,
    // 대표 이미지
    val selectedImageUris: List<Uri> = emptyList(),
    val existingImageUrls: List<String> = emptyList(),
    val removedImageUrls: List<String> = emptyList(),
    // 상세 콘텐츠
    val detailBlocks: List<EditorBlock> = listOf(EditorBlock()),
    val focusedBlockId: String? = null,
    // 포커스를 옮길 블록
    val pendingFocusBlockId: String? = null,
    val showTextFormatBar: Boolean = false,
    val typingFormats: Map<String, CharFormat> = emptyMap(),
    // 태그
    val showTagBottomSheet: Boolean = false,
    val tags: List<String> = emptyList(),
    val pendingTags: List<String> = emptyList(),
    val sectionTags: List<Tag> = emptyList(),
    val selectedSectionTagId: Int? = null,
    val pendingSectionTagId: Int? = null,
    val isLoadingSectionTags: Boolean = false,
    val tagSnackbarMessage: String? = null,
    // 검증
    val nameError: String? = null,
    val descriptionError: String? = null,
    val priceError: String? = null,
    val stockError: String? = null,
    // 섹션 접기
    val collapsedSections: Set<String> = emptySet(),
    // 나가기 확인에 쓰는 처음 값, 수정이면 불러온 값
    val initialForm: ProductFormSnapshot? = null,
    val showExitConfirmDialog: Boolean = false,
    // 스낵바
    val snackbarState: SnackbarState? = null
) {
    val hasUnsavedChanges: Boolean
        get() = initialForm != null && toFormSnapshot() != initialForm
}

/** 나가기 확인용 입력값 */
data class ProductFormSnapshot(
    val name: String,
    val description: String,
    val price: String,
    val originalPrice: String,
    val stock: String,
    val brandName: String,
    val requiredTier: SubscriptionPlanTier,
    val selectedImageUris: List<Uri>,
    val existingImageUrls: List<String>,
    val removedImageUrls: List<String>,
    val detailBlocks: List<EditorBlock>,
    val tags: List<String>,
    val selectedSectionTagId: Int?
)

fun CreateProductState.toFormSnapshot() = ProductFormSnapshot(
    name = name,
    description = description,
    price = price,
    originalPrice = originalPrice,
    stock = stock,
    brandName = brandName,
    requiredTier = requiredTier,
    selectedImageUris = selectedImageUris,
    existingImageUrls = existingImageUrls,
    removedImageUrls = removedImageUrls,
    detailBlocks = detailBlocks.map { it.copy(id = "", regionId = "") },
    tags = tags,
    selectedSectionTagId = selectedSectionTagId
)

sealed interface CreateProductIntent {
    data object NavigateBack : CreateProductIntent
    data object ConfirmExit : CreateProductIntent
    data object DismissExitConfirm : CreateProductIntent
    data class UpdateName(val name: String) : CreateProductIntent
    data class UpdateDescription(val description: String) : CreateProductIntent
    data class UpdatePrice(val price: String) : CreateProductIntent
    data class UpdateOriginalPrice(val originalPrice: String) : CreateProductIntent
    data class UpdateStock(val stock: String) : CreateProductIntent
    data class UpdateRequiredTier(val tier: SubscriptionPlanTier) : CreateProductIntent
    data object RetryPlanTiers : CreateProductIntent
    data class AddImages(val uris: List<Uri>) : CreateProductIntent
    data class RemoveImage(val uri: Uri) : CreateProductIntent
    data class RemoveExistingImage(val url: String) : CreateProductIntent
    data object Save : CreateProductIntent
    // 스낵바
    data object SnackbarDismissed : CreateProductIntent
    // 상세 콘텐츠 블록 에디터
    data class UpdateBlockText(val blockId: String, val text: String, val cursorPosition: Int) : CreateProductIntent
    data class RemoveBlock(val blockId: String) : CreateProductIntent
    // 순서 변경
    data class MoveRegion(val fromBlockId: String, val toIndex: Int) : CreateProductIntent
    // 이미지를 누르면 아래에 글 추가
    data class ToggleTextAfterImage(val imageId: String) : CreateProductIntent
    data class InsertDetailImages(val uris: List<Uri>, val cursorOffset: Int? = null) : CreateProductIntent  // null이면 끝에 삽입
    data class MergeBlockBackward(val blockId: String) : CreateProductIntent
    // 목록에서 엔터를 누르면 새 항목
    data class SplitListItem(val blockId: String, val splitOffset: Int) : CreateProductIntent
    // 인용에서 엔터를 두 번 누르면 새 문단
    data class ExitQuote(val blockId: String, val splitOffset: Int) : CreateProductIntent
    data class FocusBlock(val blockId: String?) : CreateProductIntent
    data object ToggleTextFormatBar : CreateProductIntent
    data class ToggleBold(val blockId: String, val start: Int, val end: Int) : CreateProductIntent
    data class ToggleItalic(val blockId: String, val start: Int, val end: Int) : CreateProductIntent
    data class ToggleUnderline(val blockId: String, val start: Int, val end: Int) : CreateProductIntent
    data class ToggleStrikethrough(val blockId: String, val start: Int, val end: Int) : CreateProductIntent
    data class SetTextColor(val blockId: String, val start: Int, val end: Int, val colorHex: String?) : CreateProductIntent
    // 커서 줄에만 적용
    data class UpdateBlockTextStyle(val blockId: String, val textStyle: RichTextBlockStyle, val cursorOffset: Int) : CreateProductIntent
    data class UpdateBlockTextAlignment(val blockId: String, val alignment: RichTextAlignment) : CreateProductIntent
    // 태그
    data object OpenTagBottomSheet : CreateProductIntent
    data object CloseTagBottomSheet : CreateProductIntent
    data object ConfirmTagChanges : CreateProductIntent
    data class AddTag(val tag: String) : CreateProductIntent
    data class RemoveTag(val tag: String) : CreateProductIntent
    data class SelectSectionTag(val tagId: Int?) : CreateProductIntent
    data class CreateSectionTag(val name: String) : CreateProductIntent
    data class UpdateSectionTag(val tagId: Int, val name: String) : CreateProductIntent
    data class DeleteSectionTag(val tagId: Int) : CreateProductIntent
    data object DismissTagSnackbar : CreateProductIntent
    // 섹션 접기
    data class ToggleSectionCollapse(val section: String) : CreateProductIntent
    data object Retry : CreateProductIntent
}

sealed interface CreateProductSideEffect {
    data object NavigateBack : CreateProductSideEffect
    data object SaveSuccess : CreateProductSideEffect
    data class ShowToast(val message: String) : CreateProductSideEffect
}
