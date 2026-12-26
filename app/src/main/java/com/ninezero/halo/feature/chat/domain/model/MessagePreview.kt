package com.ninezero.halo.feature.chat.domain.model

private const val PREVIEW_LENGTH = 50

/** 서버와 같은 한 줄 미리보기 문구 */
fun Message.previewText(): String {
    if (!content.isNullOrBlank()) return content.take(PREVIEW_LENGTH)
    val count = mediaAttachments?.size ?: 1
    return when (chatMessageType) {
        ChatMessageType.TEXT -> "메시지를 보냈습니다"
        ChatMessageType.IMAGE -> if (count > 1) "사진 ${count}장을 보냈습니다" else "사진을 보냈습니다"
        ChatMessageType.VIDEO -> if (count > 1) "동영상 ${count}개를 보냈습니다" else "동영상을 보냈습니다"
        ChatMessageType.FILE -> if (count > 1) "파일 ${count}개를 보냈습니다" else "파일을 보냈습니다"
        ChatMessageType.PRODUCT_LINK -> "상품을 공유했습니다"
        ChatMessageType.POST_LINK -> "포스트를 공유했습니다"
    }
}
