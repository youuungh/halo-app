package com.ninezero.halo.feature.profile.presentation.section_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ninezero.halo.core.ui.components.snackbar.SnackbarState
import com.ninezero.halo.core.util.ListGeneration
import com.ninezero.halo.feature.feed.domain.model.CachedPostsTracker
import com.ninezero.halo.feature.feed.domain.model.syncWithCache
import com.ninezero.halo.feature.feed.domain.usecase.ObserveCachedPostsUseCase
import com.ninezero.halo.feature.profile.domain.model.SectionType
import com.ninezero.halo.feature.profile.domain.repository.ProfileRepository
import com.ninezero.halo.feature.store.domain.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

@HiltViewModel
class SectionDetailViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val productRepository: ProductRepository,
    private val observeCachedPostsUseCase: ObserveCachedPostsUseCase
) : ViewModel(), OrbitContainerHost<SectionDetailState, SectionDetailState, SectionDetailSideEffect> {

    private val cachedPostsTracker = CachedPostsTracker()
    private var initialized = false
    private val listGeneration = ListGeneration()

    override val container: OrbitContainer<SectionDetailState, SectionDetailState, SectionDetailSideEffect> =
        orbitContainer(SectionDetailState())

    init {
        observeCachedPosts()
    }

    private fun observeCachedPosts() {
        observeCachedPostsUseCase()
            .onEach { cachedPosts ->
                // 동시에 바뀌어도 빠지지 않게 reduce 안에서 반영
                val [cachedPostsMap, previousCachedIds] = cachedPostsTracker.track(cachedPosts)
                intent {
                    reduce {
                        state.copy(
                            posts = state.posts.syncWithCache(cachedPostsMap, previousCachedIds)
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: SectionDetailIntent) {
        when (intent) {
            is SectionDetailIntent.Initialize -> initialize(
                intent.sectionType,
                intent.creatorId,
                intent.tagId,
                intent.title
            )
            is SectionDetailIntent.LoadMore -> loadMore()
            is SectionDetailIntent.Refresh -> refresh()
            is SectionDetailIntent.NavigateToPostDetail -> navigateToPostDetail(intent.postId)
            is SectionDetailIntent.NavigateToProductDetail -> navigateToProductDetail(intent.productId)
            is SectionDetailIntent.ShowRestrictedContentSnackbar -> showRestrictedSnackbar(intent.message)
            is SectionDetailIntent.SnackbarDismissed -> dismissSnackbar()
        }
    }

    private fun initialize(
        sectionType: SectionType,
        creatorId: Int,
        tagId: Int?,
        title: String
    ) = intent {
        // 화면에 돌아와도 목록과 스크롤 유지
        if (initialized) return@intent
        initialized = true
        reduce {
            state.copy(
                sectionType = sectionType,
                creatorId = creatorId,
                tagId = tagId,
                title = title,
                isLoading = true,
                posts = emptyList(),
                products = emptyList(),
                page = 1,
                hasMore = true,
                error = null
            )
        }
        loadData()
    }

    private fun loadData() = intent {
        when (state.sectionType) {
            SectionType.POST_TAG -> loadPostsByTag()
            SectionType.PRODUCT_TAG -> loadProductsByTag()
        }
    }

    private fun loadPostsByTag() = intent {
        val tagId = state.tagId ?: return@intent
        val generation = listGeneration.current()
        val page = state.page

        profileRepository.getPostsByTag(tagId, page)
            .onSuccess { [posts, hasMore] ->
                if (listGeneration.current() != generation || state.page != page) return@intent
                reduce {
                    state.copy(
                        posts = if (page == 1) posts else (state.posts + posts).distinctBy { it.id },
                        isLoading = false,
                        hasMore = hasMore,
                        error = null
                    )
                }
            }
            .onFailure { error ->
                if (listGeneration.current() != generation || state.page != page) return@intent
                val message = error.message ?: "불러오지 못했습니다"
                reduce {
                    state.copy(
                        isLoading = false,
                        page = (state.page - 1).coerceAtLeast(1),  // 실패한 페이지를 다음에 다시 받도록 되돌림
                        error = message,
                        snackbarState = SnackbarState(message, isSystem = true)
                    )
                }
            }
    }

    private fun loadProductsByTag() = intent {
        val tagId = state.tagId ?: return@intent
        val generation = listGeneration.current()
        val page = state.page

        productRepository.getProductsByTag(tagId, page)
            .onSuccess { [products, hasMore] ->
                if (listGeneration.current() != generation || state.page != page) return@intent
                reduce {
                    state.copy(
                        products = if (page == 1) products else (state.products + products).distinctBy { it.id },
                        isLoading = false,
                        hasMore = hasMore,
                        error = null
                    )
                }
            }
            .onFailure { error ->
                if (listGeneration.current() != generation || state.page != page) return@intent
                val message = error.message ?: "불러오지 못했습니다"
                reduce {
                    state.copy(
                        isLoading = false,
                        page = (state.page - 1).coerceAtLeast(1),  // 실패한 페이지를 다음에 다시 받도록 되돌림
                        error = message,
                        snackbarState = SnackbarState(message, isSystem = true)
                    )
                }
            }
    }

    private fun loadMore() = intent {
        if (state.isLoading || !state.hasMore) return@intent

        reduce {
            state.copy(
                page = state.page + 1,
                isLoading = true
            )
        }
        loadData()
    }

    private fun refresh() = intent {
        listGeneration.next()  // 진행 중인 로드 응답 무시
        reduce {
            state.copy(
                page = 1,
                isLoading = true,
                posts = emptyList(),
                products = emptyList(),
                hasMore = true,
                error = null
            )
        }
        loadData()
    }

    private fun navigateToPostDetail(postId: Int) = intent {
        postSideEffect(SectionDetailSideEffect.NavigateToPostDetail(postId))
    }

    private fun navigateToProductDetail(productId: Int) = intent {
        postSideEffect(SectionDetailSideEffect.NavigateToProductDetail(productId))
    }

    private fun showRestrictedSnackbar(message: String) = intent {
        reduce { state.copy(snackbarState = SnackbarState(message)) }
    }

    private fun dismissSnackbar() = intent {
        reduce { state.copy(snackbarState = null) }
    }
}
