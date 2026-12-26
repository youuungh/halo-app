package com.ninezero.halo.feature.profile.presentation.user_profile.components

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ninezero.halo.core.ui.components.layout.CoverTopShade
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurStyle
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import com.ninezero.halo.core.ui.theme.NoPhotoBottomDark
import com.ninezero.halo.core.ui.theme.NoPhotoBottomLight
import com.ninezero.halo.core.ui.theme.NoPhotoTopDark
import com.ninezero.halo.core.ui.theme.NoPhotoTopLight
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

// 화면 폭 대비 사진 높이와 사진 높이 대비 이름 위치
private const val PHOTO_HEIGHT_RATIO = 1.1f
private const val NAME_TOP_RATIO = 0.8f

// 얼굴이 잘리지 않게 사진 위쪽 1/4을 기준으로 자름
private const val PHOTO_FOCUS_BIAS = -0.5f

// 사진이 흐려지는 구간, 사진 높이 대비
private const val PHOTO_BLUR_START = 0.64f
private const val PHOTO_BLUR_FULL = 1f
private val PhotoBlurRadius = 40.dp

private const val COVER_FADE_MILLIS = 150

// 배경색으로 흐려지기 시작하는 위치, 사진 높이 대비
private const val MIST_START = 0.62f

/** 커버 사진 높이 */
internal fun profilePhotoHeight(screenWidth: Dp): Dp = screenWidth * PHOTO_HEIGHT_RATIO

/** 헤더 맨 위에서 이름 줄까지의 거리 */
internal fun profileNameTop(screenWidth: Dp): Dp = profilePhotoHeight(screenWidth) * NAME_TOP_RATIO

/** 아래로 갈수록 흐려지며 배경색이 되는 프로필 사진 */
@Composable
internal fun ProfileCover(
    photoUrl: String?,
    photoHeight: Dp,
    nameTop: Dp,
    backgroundColor: Color,
    isLoaded: Boolean,
    onLoaded: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val coverAlpha by animateFloatAsState(if (isLoaded) 1f else 0f, tween(COVER_FADE_MILLIS), label = "profile_cover")
    val density = LocalDensity.current
    val coverHazeState = remember { HazeState() }

    Box(modifier = modifier.clipToBounds()) {
        if (coverAlpha < 1f) ProfileCoverSkeleton(height = nameTop)

        // 사진과 블러가 함께 나타나게 묶음
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = coverAlpha }
        ) {
            if (photoUrl != null) {
                val context = LocalContext.current
                val model = remember(photoUrl, context) {
                    ImageRequest.Builder(context)
                        .data(photoUrl)
                        // 작은 사진을 먼저 띄우면 잘리는 범위가 달라 화면이 튐
                        .memoryCacheKey(photoUrl)
                        .crossfade(false)
                        .build()
                }
                val photoAlignment = BiasAlignment(0f, PHOTO_FOCUS_BIAS)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(coverHazeState)
                ) {
                    // 사진 끝이 선으로 보이지 않게 뒤집어 이어 붙임
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(photoHeight)
                            .offset(y = photoHeight - 1.dp)
                            .graphicsLayer { scaleY = -1f },
                        contentScale = ContentScale.Crop,
                        alignment = photoAlignment
                    )
                    AsyncImage(
                        model = model,
                        contentDescription = "프로필 사진",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(photoHeight),
                        contentScale = ContentScale.Crop,
                        alignment = photoAlignment,
                        onSuccess = { onLoaded() },
                        onError = { onFailed() }
                    )
                }

                val blurStyle = remember(photoHeight, density, backgroundColor) {
                    with(density) {
                        HaloBlurStyle(
                            backgroundColor = backgroundColor,
                            tint = Color.Transparent,
                            blurRadius = PhotoBlurRadius,
                            noiseFactor = 0f,
                            progressive = HazeProgressive.verticalGradient(
                                easing = FastOutLinearInEasing,
                                startY = (photoHeight * PHOTO_BLUR_START).toPx(),
                                startIntensity = 0f,
                                endY = (photoHeight * PHOTO_BLUR_FULL).toPx(),
                                endIntensity = 1f
                            )
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .haloBlur(coverHazeState, blurStyle)
                )
            } else {
                val top = if (isDark) NoPhotoTopDark else NoPhotoTopLight
                val bottom = if (isDark) NoPhotoBottomDark else NoPhotoBottomLight
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val gray = Brush.verticalGradient(listOf(top, bottom), endY = photoHeight.toPx())
                            onDrawBehind { drawRect(gray) }
                        }
                )
            }

            CoverTopShade()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val mist = Brush.verticalGradient(
                            0f to backgroundColor.copy(alpha = 0f),
                            0.2f to backgroundColor.copy(alpha = 0.2f),
                            0.42f to backgroundColor.copy(alpha = 0.46f),
                            0.62f to backgroundColor.copy(alpha = 0.7f),
                            0.8f to backgroundColor.copy(alpha = 0.86f),
                            0.92f to backgroundColor.copy(alpha = 0.95f),
                            1f to backgroundColor,
                            startY = photoHeight.toPx() * MIST_START,
                            endY = size.height
                        )
                        onDrawBehind { drawRect(mist) }
                    }
            )
        }
    }
}
