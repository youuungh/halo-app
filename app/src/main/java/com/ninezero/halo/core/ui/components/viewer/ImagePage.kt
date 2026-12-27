package com.ninezero.halo.core.ui.components.viewer

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.gif.AnimatedImageDecoder
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import com.ninezero.halo.core.ui.components.media.ImageThumbnailInfoStore
import kotlinx.coroutines.launch

/** 사진 페이지, 원본 로드에 실패하면 썸네일 표시 */
@Composable
internal fun ImagePage(
    item: ViewerMediaItem,
    description: String,
    zoom: ZoomState,
    zoomEnabled: Boolean,
    isMorphing: Boolean,
    modifier: Modifier,
    sharedModifier: Modifier,
    onTap: () -> Unit,
    onLoadingChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val url = item.url
    val thumbInfo = remember(url) { ImageThumbnailInfoStore.get(url) }
    var imageRatio by remember(url) { mutableStateOf(thumbInfo?.aspectRatio) }
    var actualUrl by remember(url) { mutableStateOf(url) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(zoom, zoomEnabled) {
                // 확대를 끄면 두 번 탭을 기다리지 않고 바로 받음
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = if (zoomEnabled) {
                        { tap -> scope.launch { zoom.toggleAt(tap, size) } }
                    } else {
                        null
                    }
                )
            }
            .then(if (zoomEnabled) Modifier.pinchZoom(zoom) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        val ratio = imageRatio
        val sizeModifier = when {
            ratio == null || ratio <= 0f -> Modifier.fillMaxSize()
            ratio >= maxWidth.value / maxHeight.value -> Modifier.fillMaxWidth().aspectRatio(ratio)
            else -> Modifier.fillMaxHeight().aspectRatio(ratio)
        }

        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(actualUrl)
                .placeholderMemoryCacheKey(thumbInfo?.cacheKey ?: item.thumbnailUrl?.let { MemoryCache.Key(it) })
                .decoderFactory(AnimatedImageDecoder.Factory())
                .build(),
            contentDescription = description,
            modifier = sizeModifier
                .then(sharedModifier)
                .onSizeChanged { zoom.contentSize = it }
                .zoomTransform(zoom)
                .then(modifier),  // 확대보다 뒤에 둬야 축소될 때 잘리지 않음
            contentScale = if (ratio != null || isMorphing) ContentScale.Crop else ContentScale.Fit,
            onState = { state ->
                onLoadingChange(state is AsyncImagePainter.State.Loading && state.painter == null)
                if (state is AsyncImagePainter.State.Success) {
                    val image = state.result.image
                    if (image.height > 0) imageRatio = image.width.toFloat() / image.height
                } else if (state is AsyncImagePainter.State.Error) {
                    actualUrl = thumbInfo?.thumbnailUrl ?: item.thumbnailUrl ?: actualUrl
                }
            }
        )
    }
}
