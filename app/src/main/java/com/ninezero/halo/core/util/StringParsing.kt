package com.ninezero.halo.core.util

import kotlinx.serialization.json.Json
import timber.log.Timber

/** 금액 문자열을 원 단위 숫자로, "12000.00"도 받음 */
fun String?.toAmountLong(): Long = toAmountLongOrNull() ?: 0L

fun String?.toAmountLongOrNull(): Long? = this?.trim()?.toBigDecimalOrNull()?.toLong()

/** JSON 목록을 파싱, 없거나 깨졌으면 null */
inline fun <reified T> String?.toJsonListOrNull(): List<T>? =
    this?.let { runCatching { Json.decodeFromString<List<T>>(it) }.onFailure { e -> Timber.e(e, "JSON 목록 파싱 실패") }.getOrNull() }

/** 문자열을 enum으로 */
inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T =  // 모르는 값은 기본값
    this?.let { runCatching { enumValueOf<T>(it.uppercase()) }.getOrNull() } ?: default
