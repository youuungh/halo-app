package com.ninezero.halo.feature.feed.domain.model

enum class PostType {
    TEXT,
    MEDIA,  // 앱에서만 쓰는 값, 서버로 보내지 않음
    IMAGE,
    VIDEO,
    PRODUCT
}
