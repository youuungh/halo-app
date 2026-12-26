package com.ninezero.halo.feature.feed.presentation

import com.ninezero.halo.core.network.ApiException

/** 포스트를 볼 수 없는 이유 */
enum class UnavailablePostReason {
    NOT_FOUND,  // 삭제·블라인드·숨김
    BLOCKED     // 차단
}

/** 볼 수 없는 포스트면 이유, 다른 오류면 null */
fun Throwable.toUnavailablePostReason(): UnavailablePostReason? =
    when ((this as? ApiException)?.code) {
        404 -> UnavailablePostReason.NOT_FOUND
        403 -> UnavailablePostReason.BLOCKED
        else -> null
    }
