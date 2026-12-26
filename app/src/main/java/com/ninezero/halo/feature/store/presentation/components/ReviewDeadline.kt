package com.ninezero.halo.feature.store.presentation.components

import com.ninezero.halo.core.util.Constants
import java.util.concurrent.TimeUnit

/** 리뷰 작성 마감까지 'D-3', 지났으면 null */
fun reviewDeadlineLabel(deliveredAt: Long): String? {
    val daysPassed = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - deliveredAt).toInt()
    val daysLeft = Constants.Commerce.REVIEW_WRITE_DEADLINE_DAYS - daysPassed
    return when {
        daysLeft < 0 -> null
        daysLeft == 0 -> "D-Day"
        else -> "D-$daysLeft"
    }
}
