package com.ninezero.halo.feature.store.presentation.create_product

import com.ninezero.halo.feature.store.domain.model.DetailContentBlock
import com.ninezero.halo.feature.store.domain.model.RichTextAlignment
import com.ninezero.halo.feature.store.domain.model.RichTextBlockStyle
import java.util.UUID

/** 편집 결과 */
internal data class BlockEdit(
    val blocks: List<EditorBlock>,
    val focusId: String? = null  // 포커스를 옮길 블록, null이면 그대로
)

/** 묶음 순서 변경, 글끼리 합치지 않음 */
internal fun List<EditorBlock>.moveRegion(fromBlockId: String, toIndex: Int): List<EditorBlock>? {
    val regions = toDetailRegions()
    val from = regions.indexOfFirst { region -> region.any { it.id == fromBlockId } }
    if (from < 0) return null
    val target = toIndex.coerceIn(0, regions.lastIndex)
    if (target == from) return null
    return regions.toMutableList().apply { add(target, removeAt(from)) }.flatten()
}

/** 커서 위치에 이미지 추가 */
internal fun List<EditorBlock>.insertImages(
    imageBlocks: List<EditorBlock>,
    focusedBlockId: String?,
    cursorOffset: Int?
): BlockEdit {
    val focusedIndex = indexOfFirst { it.id == focusedBlockId }
    // 포커스가 없으면 맨 끝에 추가
    val anchorIndex = if (focusedIndex >= 0) focusedIndex else lastIndex
    val anchorBlock = getOrNull(anchorIndex)
    val currentBlocks = toMutableList()

    // 이미지 다음에 이어 쓸 블록
    val continuationBlock: EditorBlock = when {
        anchorBlock == null || anchorBlock.type != EditorBlockType.TEXT -> {
            // 이미지 뒤: 이미지와 빈 글 추가
            val nextTextBlock = EditorBlock(type = EditorBlockType.TEXT)
            val at = if (anchorIndex >= 0) anchorIndex + 1 else currentBlocks.size
            currentBlocks.addAll(at, imageBlocks + nextTextBlock)
            nextTextBlock
        }
        anchorBlock.text.isEmpty() -> {
            // 빈 글: 앞에 이미지 추가
            currentBlocks.addAll(anchorIndex, imageBlocks)
            anchorBlock
        }
        else -> {
            // 글 중간: 커서에서 나눠 이미지 추가
            val offset = (cursorOffset ?: anchorBlock.text.length).coerceIn(0, anchorBlock.text.length)
            when (offset) {
                0 -> {
                    // 글 맨 앞: 앞에 이미지 추가
                    currentBlocks.addAll(anchorIndex, imageBlocks)
                    anchorBlock
                }
                anchorBlock.text.length -> {
                    // 글 맨 뒤: 이미지와 빈 글 추가
                    val nextTextBlock = EditorBlock(
                        type = EditorBlockType.TEXT,
                        textStyle = anchorBlock.textStyle,
                        textAlignment = anchorBlock.textAlignment
                    )
                    currentBlocks.addAll(anchorIndex + 1, imageBlocks + nextTextBlock)
                    nextTextBlock
                }
                else -> {
                    val fullFormats = formatsOfLength(anchorBlock.text, anchorBlock.formats)
                    val beforeBlock = anchorBlock.copy(
                        text = anchorBlock.text.substring(0, offset),
                        formats = fullFormats.subList(0, offset).toList()
                    )
                    val afterBlock = EditorBlock(
                        type = EditorBlockType.TEXT,
                        text = anchorBlock.text.substring(offset),
                        formats = fullFormats.subList(offset, anchorBlock.text.length).toList(),
                        textStyle = anchorBlock.textStyle,
                        textAlignment = anchorBlock.textAlignment
                    )
                    currentBlocks[anchorIndex] = beforeBlock
                    currentBlocks.addAll(anchorIndex + 1, imageBlocks + afterBlock)
                    afterBlock
                }
            }
        }
    }

    return BlockEdit(currentBlocks, focusId = continuationBlock.id)
}

internal fun List<EditorBlock>.mergeBackward(blockId: String): BlockEdit? {
    val index = indexOfFirst { it.id == blockId }
    if (index <= 0) return null
    val current = this[index]
    if (current.type != EditorBlockType.TEXT) return null
    val prev = this[index - 1]
    if (prev.type != EditorBlockType.TEXT) return null

    // 커서는 이어 붙인 위치
    val mergedBlock = prev.copy(
        text = prev.text + current.text,
        formats = formatsOfLength(prev.text, prev.formats) + formatsOfLength(current.text, current.formats)
    )
    val newBlocks = toMutableList()
    newBlocks[index - 1] = mergedBlock
    newBlocks.removeAt(index)
    return BlockEdit(newBlocks, focusId = mergedBlock.id)
}

/** 커서가 있는 줄의 문단 스타일 변경 */
internal fun List<EditorBlock>.changeTextStyle(
    blockId: String,
    textStyle: RichTextBlockStyle,
    cursorOffset: Int
): BlockEdit? {
    val index = indexOfFirst { it.id == blockId }
    if (index < 0) return null
    val block = this[index]
    val updated = toMutableList()

    // 같은 스타일이면 본문으로 되돌림
    if (block.textStyle == textStyle) {
        updated[index] = block.copy(textStyle = RichTextBlockStyle.PARAGRAPH)
        return BlockEdit(updated)
    }

    val text = block.text
    val cursor = cursorOffset.coerceIn(0, text.length)
    // 커서가 맨 앞이면 lastIndexOf 범위를 벗어남
    val lineStart = if (cursor == 0) 0 else text.lastIndexOf('\n', cursor - 1) + 1
    val lineEnd = text.indexOf('\n', cursor).let { if (it < 0) text.length else it }

    // 한 줄이면 블록 전체 변경
    if (lineStart == 0 && lineEnd == text.length) {
        updated[index] = block.copy(textStyle = textStyle)
        return BlockEdit(updated)
    }

    val fullFormats = formatsOfLength(text, block.formats)
    val hasBefore = lineStart > 0           // 앞줄이 있는지
    val hasAfter = lineEnd < text.length    // 뒷줄이 있는지
    val beforeEnd = (lineStart - 1).coerceAtLeast(0)
    val afterStart = (lineEnd + 1).coerceAtMost(text.length)

    val newBlocks = mutableListOf<EditorBlock>()
    if (hasBefore) {
        newBlocks.add(
            EditorBlock(
                type = EditorBlockType.TEXT,
                regionId = block.regionId,
                text = text.substring(0, beforeEnd),
                formats = fullFormats.subList(0, beforeEnd).toList(),
                textStyle = block.textStyle,
                textAlignment = block.textAlignment
            )
        )
    }
    // 커서가 있는 줄은 기존 id 유지
    val currentBlock = block.copy(
        text = text.substring(lineStart, lineEnd),
        formats = fullFormats.subList(lineStart, lineEnd).toList(),
        textStyle = textStyle
    )
    newBlocks.add(currentBlock)
    if (hasAfter) {
        newBlocks.add(
            EditorBlock(
                type = EditorBlockType.TEXT,
                regionId = block.regionId,
                text = text.substring(afterStart, text.length),
                formats = fullFormats.subList(afterStart, text.length).toList(),
                textStyle = block.textStyle,
                textAlignment = block.textAlignment
            )
        )
    }

    updated.removeAt(index)
    updated.addAll(index, newBlocks)
    return BlockEdit(updated, focusId = currentBlock.id)
}

/** 목록 항목을 줄바꿈에서 나눔 */
internal fun List<EditorBlock>.splitListItem(blockId: String, splitOffset: Int): BlockEdit? {
    val index = indexOfFirst { it.id == blockId }
    if (index < 0) return null
    val block = this[index]
    // splitOffset 바로 앞이 줄바꿈
    val p = (splitOffset - 1).coerceIn(0, block.text.length)
    val beforeText = block.text.substring(0, p)
    val afterText = block.text.substring(p)

    val newBlocks = toMutableList()
    // 빈 항목에서 엔터를 누르면 본문으로
    if (beforeText.isEmpty() && afterText.isEmpty()) {
        newBlocks[index] = block.copy(textStyle = RichTextBlockStyle.PARAGRAPH)
        return BlockEdit(newBlocks)
    }

    val fullFormats = formatsOfLength(block.text, block.formats)
    val beforeBlock = block.copy(text = beforeText, formats = fullFormats.subList(0, p).toList())
    val afterBlock = EditorBlock(
        type = EditorBlockType.TEXT,
        regionId = block.regionId,
        text = afterText,
        formats = fullFormats.subList(p, block.text.length).toList(),
        textStyle = block.textStyle,
        textAlignment = block.textAlignment
    )
    newBlocks[index] = beforeBlock
    newBlocks.add(index + 1, afterBlock)
    return BlockEdit(newBlocks, focusId = afterBlock.id)
}

/** 빈 줄에서 인용 끝내기 */
internal fun List<EditorBlock>.exitQuote(blockId: String, splitOffset: Int): BlockEdit? {
    val index = indexOfFirst { it.id == blockId }
    if (index < 0) return null
    val block = this[index]
    val length = block.text.length
    // 빈 줄을 지우고 뒤는 새 문단으로
    val stripPosition = (splitOffset - 2).coerceIn(0, length)
    val afterStart = (stripPosition + 1).coerceIn(0, length)
    val beforeText = block.text.substring(0, stripPosition)
    val afterText = block.text.substring(afterStart)
    val fullFormats = formatsOfLength(block.text, block.formats)

    val newBlocks = toMutableList()
    if (beforeText.isEmpty()) {
        // 인용이 비었으면 본문으로 변경
        newBlocks[index] = block.copy(
            text = afterText,
            formats = fullFormats.subList(afterStart, length).toList(),
            textStyle = RichTextBlockStyle.PARAGRAPH
        )
        return BlockEdit(newBlocks, focusId = block.id)
    }
    val quoteBlock = block.copy(text = beforeText, formats = fullFormats.subList(0, stripPosition).toList())
    val paragraphBlock = EditorBlock(
        type = EditorBlockType.TEXT,
        regionId = block.regionId,
        text = afterText,
        formats = fullFormats.subList(afterStart, length).toList(),
        textStyle = RichTextBlockStyle.PARAGRAPH,
        textAlignment = block.textAlignment
    )
    newBlocks[index] = quoteBlock
    newBlocks.add(index + 1, paragraphBlock)
    return BlockEdit(newBlocks, focusId = paragraphBlock.id)
}

/** 바뀐 글에 맞춰 서식 목록 조정 */
internal fun adjustFormats(
    oldText: String,
    newText: String,
    oldFormats: List<CharFormat>,
    cursorPosition: Int,
    typingFormat: CharFormat? = null
): List<CharFormat> {
    val delta = newText.length - oldText.length
    if (delta == 0 && oldFormats.size == newText.length) return oldFormats

    val formats = oldFormats.toMutableList()
    while (formats.size < oldText.length) formats.add(CharFormat())

    if (delta > 0) {
        val insertPosition = (cursorPosition - delta).coerceIn(0, formats.size)
        val inheritFormat = typingFormat ?: if (insertPosition > 0) formats[insertPosition - 1] else CharFormat()
        repeat(delta) { formats.add(insertPosition, inheritFormat) }
    } else if (delta < 0) {
        val deleteStart = cursorPosition.coerceIn(0, formats.size)
        repeat((-delta).coerceAtMost(formats.size - deleteStart)) {
            if (deleteStart < formats.size) formats.removeAt(deleteStart)
        }
    }

    while (formats.size > newText.length) formats.removeAt(formats.lastIndex)
    while (formats.size < newText.length) formats.add(CharFormat())
    return formats
}

/** 커서 위치의 서식 */
internal fun currentFormatAt(formats: List<CharFormat>, cursorPosition: Int): CharFormat {
    if (formats.isEmpty()) return CharFormat()
    val index = when {
        cursorPosition in formats.indices -> cursorPosition
        cursorPosition - 1 in formats.indices -> cursorPosition - 1
        else -> formats.lastIndex
    }
    return formats.getOrElse(index) { CharFormat() }
}

/** 서식 목록 길이를 글 길이에 맞춤 */
private fun formatsOfLength(text: String, formats: List<CharFormat>): List<CharFormat> {
    val f = formats.toMutableList()
    while (f.size < text.length) f.add(CharFormat())
    while (f.size > text.length) f.removeAt(f.lastIndex)
    return f
}

/** 연속된 글 블록 합치기 */
internal fun mergeDetailContentToBlocks(blocks: List<DetailContentBlock>): List<EditorBlock> {
    val result = mutableListOf<EditorBlock>()
    val currentText = StringBuilder()
    val currentFormats = mutableListOf<CharFormat>()
    var currentBlockId: String? = null
    var currentTextStyle = RichTextBlockStyle.PARAGRAPH
    var currentTextAlignment = RichTextAlignment.START
    // 이미지가 나오기 전까지 같은 묶음
    var currentRegionId = UUID.randomUUID().toString()

    fun flushText() {
        if (currentText.isNotEmpty()) {
            result.add(
                EditorBlock(
                    id = currentBlockId ?: UUID.randomUUID().toString(),
                    regionId = currentRegionId,
                    type = EditorBlockType.TEXT,
                    text = currentText.toString(),
                    formats = currentFormats.toList(),
                    textStyle = currentTextStyle,
                    textAlignment = currentTextAlignment
                )
            )
            currentText.clear()
            currentFormats.clear()
            currentBlockId = null
            currentTextStyle = RichTextBlockStyle.PARAGRAPH
            currentTextAlignment = RichTextAlignment.START
        }
    }

    for (block in blocks) {
        when (block.type) {
            "text" -> {
                val content = block.content ?: ""
                val shouldFlush = currentText.isNotEmpty() && (
                    (block.blockId != null && currentBlockId != null && block.blockId != currentBlockId) ||
                        block.textStyle != currentTextStyle ||
                        block.textAlignment != currentTextAlignment
                    )
                if (shouldFlush) flushText()
                if (currentText.isEmpty()) {
                    currentBlockId = block.blockId
                    currentTextStyle = block.textStyle
                    currentTextAlignment = block.textAlignment
                }
                val format = CharFormat(
                    bold = block.bold,
                    italic = block.italic,
                    underline = block.underline,
                    strikethrough = block.strikethrough,
                    textColor = block.textColor
                )
                currentText.append(content)
                repeat(content.length) { currentFormats.add(format) }
            }
            "image" -> {
                flushText()
                block.url?.let {
                    result.add(
                        EditorBlock(
                            type = EditorBlockType.IMAGE,
                            imageUrl = it,
                            imageWidth = block.width,
                            imageHeight = block.height
                        )
                    )
                }
                // 이미지 다음 글은 새 묶음
                currentRegionId = UUID.randomUUID().toString()
            }
        }
    }
    flushText()
    return result
}

/** 서버 전송용으로 변환 */
internal fun buildDetailContentBlocks(blocks: List<EditorBlock>, draftIds: ArrayDeque<Int>): List<DetailContentBlock> {
    val result = mutableListOf<DetailContentBlock>()
    for (block in blocks) {
        when (block.type) {
            EditorBlockType.TEXT -> {
                if (block.text.isNotBlank()) {
                    val segments = splitByFormat(block.text, block.formats)
                    segments.forEach { [text, format] ->
                        // 공백과 줄바꿈만 있어도 유지
                        if (text.isNotEmpty()) {
                            result.add(
                                DetailContentBlock(
                                    type = "text",
                                    blockId = block.id,
                                    content = text,
                                    textStyle = block.textStyle,
                                    textAlignment = block.textAlignment,
                                    bold = format.bold,
                                    italic = format.italic,
                                    underline = format.underline,
                                    strikethrough = format.strikethrough,
                                    textColor = format.textColor
                                )
                            )
                        }
                    }
                }
            }
            EditorBlockType.IMAGE -> {
                if (block.imageUrl != null) {
                    result.add(
                        DetailContentBlock(
                            type = "image",
                            blockId = block.id,
                            url = block.imageUrl,
                            width = block.imageWidth,
                            height = block.imageHeight
                        )
                    )
                } else if (block.imageUri != null) {
                    // 새 이미지는 초안 id로 보냄
                    result.add(DetailContentBlock(type = "image", blockId = block.id, draftId = draftIds.removeFirst()))
                }
            }
        }
    }
    return result
}
