package com.ninezero.halo.feature.store.presentation.product_detail.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ninezero.halo.core.ui.components.layout.CoverStatusBarIcons
import com.ninezero.halo.core.ui.components.layout.CoverTopShade
import com.ninezero.halo.core.ui.components.layout.rememberCoverLuma
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.section.PageTicks
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

internal val ProductHeroHeight = 400.dp
internal val ProductHeroOverlap = 44.dp

private val HeroFadeHeight = 120.dp
private val ProductFadeEasing = CubicBezierEasing(0.45f, 0f, 0.75f, 0.85f)
private const val LOOP_PAGE_COUNT = 100_000

@Composable
fun ProductImagePager(
    imageUrls: List<String>,
    onImageClick: (index: Int) -> Unit,
    parallaxOffset: () -> Float,
    isBehindStatusBar: Boolean,
    onIsTopDarkChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (imageUrls.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(ProductHeroHeight)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "이미지 없음",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val imageCount = imageUrls.size
    val isLooping = imageCount > 1
    val pagerState = rememberPagerState(
        initialPage = if (isLooping) LOOP_PAGE_COUNT / 2 - (LOOP_PAGE_COUNT / 2) % imageCount else 0,
        pageCount = { if (isLooping) LOOP_PAGE_COUNT else imageCount }
    )
    val hazeState = remember { HazeState() }
    val backgroundColor = MaterialTheme.colorScheme.background

    val isDark = LocalIsDarkTheme.current
    val luma = rememberCoverLuma(imageUrls[pagerState.currentPage % imageCount])
    // 사진 밝기를 알기 전에는 테마 색 사용
    val darkIcons = luma?.isTopBright ?: !isDark
    CoverStatusBarIcons(enabled = isBehindStatusBar, darkIcons = darkIcons)
    val currentOnIsTopDarkChange by rememberUpdatedState(onIsTopDarkChange)
    LaunchedEffect(luma) { currentOnIsTopDarkChange(luma?.isTopBright == false) }
    var isPhotoReady by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ProductHeroHeight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .hazeSource(hazeState)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationY = parallaxOffset() }
            ) { page ->
                val imageIndex = page % imageCount
                AsyncImage(
                    model = imageUrls[imageIndex],
                    contentDescription = "상품 이미지 ${imageIndex + 1}",
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onImageClick(imageIndex) },
                    contentScale = ContentScale.Crop,
                    onSuccess = { isPhotoReady = true },
                    onError = { isPhotoReady = true }
                )
            }

            CoverTopShade()
        }

        // 사진 아래쪽을 배경색으로 흐림
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(HeroFadeHeight)
                .haloBlur(hazeState, HaloBlurs.fadeUp(backgroundColor, end = 1f, easing = ProductFadeEasing))
        )

        // 첫 사진이 뜰 때까지 스켈레톤을 이어서 보임
        AnimatedVisibility(visible = !isPhotoReady, enter = EnterTransition.None, exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor)
            ) {
                ProductHeroSkeleton()
            }
        }

        if (isLooping && isPhotoReady) {
            PageTicks(
                pagerState = pagerState,
                pageCount = imageCount,
                contentDescription = "사진 ${imageCount}장 중 ${pagerState.currentPage % imageCount + 1}번째",
                color = if (luma?.isBottomDark == true) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = ProductHeroOverlap + 4.dp)
            )
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun ProductImagePagerPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                ProductImagePager(
                    imageUrls = List(3) { "https://picsum.photos/400/400?random=$it" },
                    onImageClick = {},
                    parallaxOffset = { 0f },
                    isBehindStatusBar = false,
                    onIsTopDarkChange = {}
                )
            }
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun ProductImagePagerEmptyPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                ProductImagePager(
                    imageUrls = emptyList(),
                    onImageClick = {},
                    parallaxOffset = { 0f },
                    isBehindStatusBar = false,
                    onIsTopDarkChange = {}
                )
            }
        }
    }
}
