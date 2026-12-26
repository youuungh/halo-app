package com.ninezero.halo.core.ui.components.section

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.model.UserSummary
import com.ninezero.halo.core.ui.components.modifiers.blockHorizontalScrollLeak
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.feature.feed.domain.model.Author
import com.ninezero.halo.feature.feed.domain.model.Post
import com.ninezero.halo.feature.store.domain.model.Product
import com.ninezero.halo.feature.store.domain.model.ProductStatus
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionPlanTier

@Composable
fun PostThumbnailRow(
    posts: List<Post>,
    onPostClick: (Post) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.blockHorizontalScrollLeak(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = posts,
            key = { post -> "post_thumb_${post.id}" }
        ) { post ->
            PostThumbnail(
                post = post,
                onClick = { onPostClick(post) }
            )
        }
    }
}

/** 고정 포스트 가로 행, [label]은 카드 위 문구 */
@Composable
fun PinnedPostRow(
    posts: List<Post>,
    label: (Post) -> String,
    onPostClick: (Post) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.blockHorizontalScrollLeak(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = posts,
            key = { post -> "pinned_thumb_${post.id}" }
        ) { post ->
            PinnedPostThumbnail(
                post = post,
                label = label(post),
                onClick = { onPostClick(post) }
            )
        }
    }
}

@Composable
fun ProductThumbnailRow(
    products: List<Product>,
    onProductClick: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .blockHorizontalScrollLeak()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        products.forEach { product ->
            key(product.id) {
                ProductThumbnail(
                    product = product,
                    onClick = { onProductClick(product) }
                )
            }
        }
    }
}

/** 프로필 홈 스켈레톤 */
@Composable
fun ProfileHomeSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        LazyRow(
            modifier = Modifier
                .padding(top = 12.dp)
                .blockHorizontalScrollLeak(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(2) {
                PostThumbnailSkeleton(width = PinnedPostWidth)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        PostThumbnailRowSkeleton()
        Spacer(modifier = Modifier.height(16.dp))
        PostThumbnailRowSkeleton()
    }
}

/** 상품 썸네일 행 스켈레톤 */
@Composable
fun ProductThumbnailRowSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        SectionHeaderSkeleton()
        Row(
            modifier = Modifier
                .blockHorizontalScrollLeak()
                .horizontalScroll(rememberScrollState(), enabled = false)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(3) {
                ProductThumbnailSkeleton()
            }
        }
    }
}

@Composable
fun PostThumbnailRowSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        SectionHeaderSkeleton()
        LazyRow(
            modifier = Modifier.blockHorizontalScrollLeak(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(3) {
                PostThumbnailSkeleton()
            }
        }
    }
}

private val previewAuthor = Author(
    id = 1,
    username = "creator",
    displayName = "크리에이터",
    avatarUrl = null
)

private val previewPosts = List(5) { index ->
    Post(
        id = index + 1,
        content = "오늘의 일상을 공유합니다! 정말 좋은 하루였어요 #일상 #데일리",
        author = previewAuthor,
        mediaAttachments = emptyList(),
        likeCount = (100 + index * 50),
        commentCount = (10 + index * 5),
        viewCount = (1000 + index * 500),
        createdAt = System.currentTimeMillis() - (index * 86400000L),
    )
}

private val previewCreator = UserSummary(
    id = 1,
    username = "creator",
    displayName = "크리에이터",
    avatarUrl = null
)

private val previewProducts = List(5) { index ->
    Product(
        id = index + 1,
        name = "테스트 상품 $index",
        description = "설명",
        price = 10000L + index * 5000,
        originalPrice = if (index % 2 == 0) 15000L + index * 5000 else null,
        discountRate = if (index % 2 == 0) 20 else null,
        imageUrls = if (index % 3 != 0) listOf("https://example.com/product$index.jpg") else emptyList(),
        brandName = "브랜드",
        tags = listOf("태그1"),
        stock = 100,
        status = ProductStatus.ACTIVE,
        isActive = true,
        viewCount = 100,
        likeCount = 10,
        salesCount = 5,
        creator = previewCreator,
        requiredTier = SubscriptionPlanTier.FREE,
        canAccess = true,
    )
}

@HaloLightDarkPreview
@Composable
private fun PostThumbnailRowPreview() {
    HaloTheme {
        Column {
            SectionHeader(title = "고정 포스트", onViewAllClick = {})
            PostThumbnailRow(
                posts = previewPosts,
                onPostClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun ProductThumbnailRowPreview() {
    HaloTheme {
        Column {
            SectionHeader(title = "인기 상품", onViewAllClick = {})
            ProductThumbnailRow(
                products = previewProducts,
                onProductClick = {}
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PostThumbnailRowSkeletonPreview() {
    HaloTheme {
        PostThumbnailRowSkeleton()
    }
}
