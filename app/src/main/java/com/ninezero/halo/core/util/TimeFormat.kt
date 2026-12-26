package com.ninezero.halo.core.util

import android.os.SystemClock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private object DateFormatters {
    val MONTH_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("MM/dd")
    val SHORT_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yy/MM/dd")
    val MESSAGE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("a h:mm", Locale.KOREA)
    val DATE_SEPARATOR: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy년 M월 d일 EEEE", Locale.KOREA)
}

fun Long.toLocalDateTime(): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()

/** elapsedRealtime 기준 남은 초, 올림 */
fun secondsUntil(endAtMillis: Long): Int =
    ((endAtMillis - SystemClock.elapsedRealtime() + 999) / 1_000).coerceAtLeast(0).toInt()

/** ISO 8601 문자열을 epoch millis로 */
fun String.parseTimestamp(): Long {
    return try {
        LocalDateTime.parse(this, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            .toInstant(ZoneOffset.UTC).toEpochMilli()
    } catch (e: Exception) {
        0L
    }
}

/** epoch millis를 UTC ISO 문자열로 */
fun Long.toUtcIsoTimestamp(): String =  // 서버는 zone 없는 UTC
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDateTime()
        .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)

fun LocalDateTime.toEpochMillis(): Long =
    this.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun Long.toFormattedDate(pattern: String = "yyyy-MM-dd HH:mm:ss"): String {
    val formatter = DateTimeFormatter.ofPattern(pattern)
    return this.toLocalDateTime().format(formatter)
}

fun Long.toRelativeTime(): String {  // 6일까지는 상대 시간, 이후는 날짜
    val now = System.currentTimeMillis()
    val diff = now - this

    return when {
        diff < 60_000 -> "방금 전"
        diff < 3600_000 -> "${diff / 60_000}분 전"
        diff < 86400_000 -> "${diff / 3600_000}시간 전"
        diff < 604800_000 -> "${diff / 86400_000}일 전"
        this.toLocalDateTime().year == now.toLocalDateTime().year ->
            this.toLocalDateTime().format(DateFormatters.MONTH_DAY)
        else -> this.toLocalDateTime().format(DateFormatters.SHORT_DATE)
    }
}

/** 채팅 메시지 시각 표시 */
fun Long.toMessageTime(): String {
    return this.toLocalDateTime().format(DateFormatters.MESSAGE_TIME)
}

/** 짧은 날짜와 시각, 오늘은 시각만·다른 해는 날짜만 */
fun Long.toShortDateTime(): String {
    val dateTime = toLocalDateTime()
    val date = dateTime.toLocalDate()
    val today = LocalDate.now()
    return when {
        date == today -> toMessageTime()
        date == today.minusDays(1) -> "어제 ${toMessageTime()}"
        date.year == today.year -> "${dateTime.format(DateFormatters.MONTH_DAY)} ${toMessageTime()}"
        else -> dateTime.format(DateFormatters.SHORT_DATE)
    }
}

/** 채팅 날짜 구분선 표시 */
fun Long.toDateSeparator(): String {
    return this.toLocalDateTime().format(DateFormatters.DATE_SEPARATOR)
}

fun Long.isSameDay(other: Long): Boolean {
    return this.toLocalDateTime().toLocalDate() == other.toLocalDateTime().toLocalDate()
}

fun Long.isSameMinute(other: Long): Boolean {
    val a = this.toLocalDateTime()
    val b = other.toLocalDateTime()
    return a.toLocalDate() == b.toLocalDate() && a.hour == b.hour && a.minute == b.minute
}
