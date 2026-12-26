package com.ninezero.halo.feature.profile.presentation.my_profile.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.navigation.LocalBottomBarPadding
import com.ninezero.halo.core.ui.components.section.PinnedPostRow
import com.ninezero.halo.core.ui.components.section.PostThumbnailRow
import com.ninezero.halo.core.ui.components.section.ProductThumbnailRow
import com.ninezero.halo.core.ui.components.section.ProfileHomeSkeleton
import com.ninezero.halo.core.ui.components.section.ProfileSectionHeader
import com.ninezero.halo.feature.feed.domain.model.Post
import com.ninezero.halo.feature.profile.domain.model.PostTagSection
import com.ninezero.halo.feature.profile.domain.model.ProductTagSection
import com.ninezero.halo.feature.profile.presentation.components.ProfileTabRowHeight
import com.ninezero.halo.feature.profile.presentation.my_profile.MyProfileState
import com.ninezero.halo.feature.store.domain.model.Product

@Composable
fun MyHomeTabContent(
    state: MyProfileState,
    topPadding: Dp,
    listState: LazyListState,
    onPostClick: (Post) -> Unit,
    onProductClick: (Product) -> Unit,
    onViewAllPostSectionClick: (PostTagSection) -> Unit,
    onViewAllProductSectionClick: (ProductTagSection) -> Unit
) {
    val isEmpty = state.pinnedPosts.isEmpty() &&
            state.postSections.isEmpty() &&
            state.productSections.isEmpty()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topPadding + ProfileTabRowHeight, bottom = LocalBottomBarPadding.current)
    ) {
        // 로딩 상태
        if (state.isHomeSectionsLoading && isEmpty) {
            item(key = "loading_skeleton") {
                ProfileHomeSkeleton()
            }
        }
        // 빈 상태
        else if (isEmpty) {
            item(key = "empty_home") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "아직 콘텐츠가 없어요",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        // 본문
        else {
            // 고정 포스트 섹션
            if (state.pinnedPosts.isNotEmpty()) {
                item(key = "pinned_posts") {
                    PinnedPostRow(
                        posts = state.pinnedPosts,
                        label = { "고정됨" },
                        onPostClick = onPostClick,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }

            // 포스트 태그 섹션
            state.postSections.forEach { section ->
                item(key = "post_section_header_${section.tag.id}") {
                    ProfileSectionHeader(
                        title = section.tag.name,
                        showViewAll = section.hasMore,
                        onViewAllClick = { onViewAllPostSectionClick(section) }
                    )
                }
                item(key = "post_section_${section.tag.id}") {
                    PostThumbnailRow(
                        posts = section.posts,
                        onPostClick = onPostClick
                    )
                }
            }

            // 상품 태그 섹션
            state.productSections.forEachIndexed { index, section ->
                item(key = "product_section_header_${section.tag.id}") {
                    ProfileSectionHeader(
                        // 포스트 섹션 다음에 오는 첫 상품 섹션
                        groupStart = index == 0 && (state.pinnedPosts.isNotEmpty() || state.postSections.isNotEmpty()),
                        title = section.tag.name,
                        showViewAll = section.hasMore,
                        onViewAllClick = { onViewAllProductSectionClick(section) }
                    )
                }
                item(key = "product_section_${section.tag.id}") {
                    ProductThumbnailRow(
                        products = section.products,
                        onProductClick = onProductClick
                    )
                }
            }
        }
    }
}
