package com.ninezero.halo.feature.store.domain.repository

interface CartSelectionStore {
    /** 없어진 항목은 선택에서 제외 */
    suspend fun sync(availableIds: Set<Int>): Set<Int>  // 새 항목은 자동 선택

    /** 선택 저장 */
    fun remember(selected: Set<Int>)
}
