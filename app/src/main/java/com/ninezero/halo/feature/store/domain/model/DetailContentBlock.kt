package com.ninezero.halo.feature.store.domain.model

enum class RichTextBlockStyle(val wireValue: String) {
    PARAGRAPH("paragraph"),
    HEADING1("heading1"),
    HEADING2("heading2"),
    QUOTE("quote"),
    BULLET("bullet"),
    NUMBERED("numbered");

    companion object {
        fun fromWire(value: String?): RichTextBlockStyle {
            return entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PARAGRAPH
        }
    }
}

enum class RichTextAlignment(val wireValue: String) {
    START("start"),
    CENTER("center"),
    END("end");

    companion object {
        fun fromWire(value: String?): RichTextAlignment {
            return entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: START
        }
    }
}

/** 상품 상세 콘텐츠 블록 */
data class DetailContentBlock(  // 글은 content와 서식, 이미지는 url과 크기 사용
    val type: String,
    val blockId: String? = null,
    val content: String? = null,
    val url: String? = null,
    val draftId: Int? = null,  // 새 이미지를 저장할 때만 사용
    val width: Int? = null,
    val height: Int? = null,
    val textStyle: RichTextBlockStyle = RichTextBlockStyle.PARAGRAPH,
    val textAlignment: RichTextAlignment = RichTextAlignment.START,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val textColor: String? = null
)
