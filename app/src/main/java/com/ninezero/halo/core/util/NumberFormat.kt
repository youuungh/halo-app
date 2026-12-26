package com.ninezero.halo.core.util

import java.util.Locale

data class FormattedCount(val number: String, val suffix: String?)

/** 1만 미만은 쉼표, 이상은 1.2만처럼 표시 */
fun Int.toFormattedParts(): FormattedCount {
    if (this < 10_000) return FormattedCount(String.format(Locale.KOREA, "%,d", this), null)
    return FormattedCount(((this + 500) / 1000).toOneDecimal(), "만")
}

fun Int.toFormattedCount(): String = toFormattedParts().run { number + suffix.orEmpty() }

/** 소수 한 자리로, 끝이 0이면 정수만 */
private fun Int.toOneDecimal(): String =
    if (this % 10 == 0) "${this / 10}" else "${this / 10}.${this % 10}"

/** 세 자리마다 쉼표 */
fun Int.toFormattedNumber(): String = toLong().toFormattedNumber()

fun Long.toFormattedNumber(): String = String.format(Locale.KOREA, "%,d", this)

fun Int.toFormattedPrice(): String = "${toFormattedNumber()}원"

fun Long.toFormattedPrice(): String = "${toFormattedNumber()}원"

fun Long.toCompactWon(): String {  // 만·억 단위
    return when {
        this < 10_000L -> String.format(Locale.KOREA, "%,d", this)
        this < 100_000_000L -> String.format(Locale.KOREA, "%,d만", this / 10_000L)
        else -> String.format(Locale.KOREA, "%.1f억", this / 100_000_000.0)
    }
}

fun Long.toReadableFileSize(): String {
    return when {
        this < 1024 -> "0 KB"
        this < 1024 * 1024 -> "${this / 1024} KB"
        this < 1024 * 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f MB", this / (1024.0 * 1024.0))
        else -> String.format(Locale.getDefault(), "%.1f GB", this / (1024.0 * 1024.0 * 1024.0))
    }
}

fun Long.toVideoDuration(): String {
    val totalSeconds = this / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}
