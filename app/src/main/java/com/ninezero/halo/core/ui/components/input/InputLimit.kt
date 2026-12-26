package com.ninezero.halo.core.ui.components.input

/** 새로 넣은 부분만 잘라 글자 수 제한에 맞춤 */
internal fun limitInput(current: String, input: String, maxLength: Int): String {
    if (input.length <= maxLength) return input
    val before = input.commonPrefixWith(current)
    val after = input.drop(before.length).commonSuffixWith(current.drop(before.length))
    val inserted = input.substring(before.length, input.length - after.length)
    return before + inserted.take((maxLength - before.length - after.length).coerceAtLeast(0)) + after
}
