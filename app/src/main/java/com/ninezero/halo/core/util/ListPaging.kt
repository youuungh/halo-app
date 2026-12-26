package com.ninezero.halo.core.util

import java.util.concurrent.atomic.AtomicInteger

/** 목록 세대 번호, 첫 페이지를 새로 받을 때마다 증가 */
class ListGeneration {
    private val value = AtomicInteger(0)

    fun current(): Int = value.get()

    fun next(): Int = value.incrementAndGet()
}

/** 새 첫 페이지에 기존 나머지를 붙임, 시간순 전용 */
fun <T> List<T>.mergeFreshHead(freshHead: List<T>, id: (T) -> Any): List<T> {
    val positions = withIndex().associate { [index, item] -> id(item) to index }
    // 새 페이지와 기존 목록이 겹치는 마지막 항목
    val boundary = freshHead.asReversed().firstNotNullOfOrNull { positions[id(it)] } ?: -1
    val tail = if (boundary >= 0) drop(boundary + 1) else emptyList()
    return (freshHead + tail).distinctBy(id)
}
