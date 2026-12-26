package com.ninezero.halo.feature.store.data.local

import com.ninezero.halo.core.datastore.PreferencesManager
import com.ninezero.halo.core.di.ApplicationScope
import com.ninezero.halo.feature.store.domain.repository.CartSelectionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** 장바구니 선택 저장소 */
@Singleton
class CartSelectionStoreImpl @Inject constructor(
    private val preferencesManager: PreferencesManager,
    @param:ApplicationScope private val scope: CoroutineScope
) : CartSelectionStore {
    private val mutex = Mutex()  // 동시 저장 방지

    override suspend fun sync(availableIds: Set<Int>): Set<Int> = mutex.withLock {
        // known = 이미 본 항목의 id
        val [selected, known] = preferencesManager.getCartSelection()
        // 새로 담은 항목은 자동 선택
        val resolved = selected.intersect(availableIds) + (availableIds - known)
        preferencesManager.setCartSelection(resolved, availableIds)
        resolved
    }

    override fun remember(selected: Set<Int>) {
        scope.launch {
            mutex.withLock {
                preferencesManager.setCartSelectedItemIds(selected)
            }
        }
    }
}
