package com.ninezero.halo.core.ui.components.viewer

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.media.VideoMuteController
import com.ninezero.halo.core.ui.components.media.VideoPlayerHolder
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun VideoPage(
    item: ViewerMediaItem,
    isActive: Boolean,
    exoPlayer: ExoPlayer,
    zoom: ZoomState,
    zoomEnabled: Boolean,
    modifier: Modifier,
    onTap: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit
) {
    val zoomScope = rememberCoroutineScope()
    val currentOnTap by rememberUpdatedState(onTap)
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var videoRatio by remember(item.url) { mutableFloatStateOf(0f) }
    LaunchedEffect(videoRatio, containerSize) {
        zoom.contentSize = fitContentSize(videoRatio, containerSize)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(isActive, zoomEnabled) {
                if (!isActive) return@pointerInput
                detectTapGestures(
                    onTap = { currentOnTap() },
                    // 확대를 끄면 두 번 탭을 기다리지 않음
                    onDoubleTap = if (zoomEnabled) {
                        { tap -> zoomScope.launch { zoom.toggleAt(tap, size) } }
                    } else {
                        null
                    },
                    onLongPress = { onHoldStart() },
                    onPress = {
                        tryAwaitRelease()
                        onHoldEnd()
                    }
                )
            }
            .then(if (isActive && zoomEnabled) Modifier.pinchZoom(zoom) else Modifier)
    ) {
        if (isActive) {
            val context = LocalContext.current
            val owner = remember { Any() }

            var showPoster by remember(item.url) { mutableStateOf(!VideoPlayerHolder.isCurrent(item.url)) }

            val playerView = remember {
                (LayoutInflater.from(context).inflate(R.layout.view_texture_player, null) as PlayerView).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            }

            // 화면에 연결하기 전에 재생부터 시작
            DisposableEffect(item.url) {
                showPoster = !VideoPlayerHolder.isCurrent(item.url)
                VideoPlayerHolder.play(context, owner, item.url, muted = VideoMuteController.muted)
                onDispose {}
            }

            LaunchedEffect(VideoMuteController.muted) {
                VideoPlayerHolder.setMuted(owner, VideoMuteController.muted)
            }

            DisposableEffect(Unit) {
                fun updateRatio(videoSize: VideoSize) {
                    if (videoSize.width == 0 || videoSize.height == 0) return
                    videoRatio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                }
                val listener = object : Player.Listener {
                    override fun onRenderedFirstFrame() {
                        showPoster = false
                    }

                    override fun onVideoSizeChanged(videoSize: VideoSize) = updateRatio(videoSize)
                }
                updateRatio(exoPlayer.videoSize)
                exoPlayer.addListener(listener)
                VideoPlayerHolder.attach(playerView)

                onDispose {
                    exoPlayer.removeListener(listener)
                    VideoPlayerHolder.detach(playerView)
                    VideoPlayerHolder.release(owner)
                }
            }

            val density = LocalDensity.current
            val videoBoxModifier = if (videoRatio > 0f) {
                val fitted = fitContentSize(videoRatio, containerSize)
                with(density) { Modifier.size(fitted.width.toDp(), fitted.height.toDp()) }
            } else {
                Modifier.fillMaxSize()
            }
            Box(
                modifier = Modifier.fillMaxSize().zoomTransform(zoom),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = videoBoxModifier.then(modifier)) {
                    AndroidView(
                        factory = { playerView },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (showPoster) {
                        VideoPoster(item.thumbnailUrl)
                    }
                }
            }
        } else {
            VideoPoster(item.thumbnailUrl)
        }
    }
}

@Composable
private fun VideoPoster(thumbnailUrl: String?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (thumbnailUrl != null) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}

/** 화면에 맞춘 동영상 크기, 비율을 모르면 화면 전체 */
private fun fitContentSize(ratio: Float, containerSize: IntSize): IntSize {
    if (ratio <= 0f || containerSize.height == 0) return containerSize
    val containerRatio = containerSize.width.toFloat() / containerSize.height
    return if (ratio > containerRatio) {
        IntSize(containerSize.width, (containerSize.width / ratio).toInt())
    } else {
        IntSize((containerSize.height * ratio).toInt(), containerSize.height)
    }
}
