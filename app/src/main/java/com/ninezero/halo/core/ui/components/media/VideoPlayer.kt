package com.ninezero.halo.core.ui.components.media

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.ninezero.halo.R
import com.ninezero.halo.core.util.toVideoDuration
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayer(
    videoUrl: String,
    thumbnailUrl: String?,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showMuteButton: Boolean = true,
    fixedHeight: Dp = 200.dp,
    maxWidth: Dp? = null,
    preferredAspectRatio: Float? = null,
    minAspectRatio: Float = 4f / 5f,
    maxAspectRatio: Float = 16f / 9f,
    durationMs: Long? = null
) {
    val isPreview = LocalInspectionMode.current

    if (isPreview) {
        VideoPlayerPreviewContent(
            thumbnailUrl = thumbnailUrl,
            onClick = onClick,
            showMuteButton = showMuteButton,
            fixedHeight = fixedHeight,
            maxWidth = maxWidth,
            durationMs = durationMs,
            modifier = modifier
        )
        return
    }

    var aspectRatio by remember(preferredAspectRatio) { mutableFloatStateOf(preferredAspectRatio ?: 1f) }

    val clampedRatio = aspectRatio.coerceIn(
        minimumValue = minOf(minAspectRatio, maxAspectRatio),
        maximumValue = maxOf(minAspectRatio, maxAspectRatio)
    )
    val calculatedWidth = fixedHeight * clampedRatio

    val [targetWidth, targetHeight] = if (maxWidth != null && calculatedWidth > maxWidth) {
        val scaledHeight = maxWidth / clampedRatio
        maxWidth to scaledHeight
    } else {
        calculatedWidth to fixedHeight
    }

    Box(
        modifier = modifier
            .width(targetWidth)
            .height(targetHeight)
            .background(Color.Black)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            )
    ) {
        if (isPlaying) {
            VideoSurface(
                videoUrl = videoUrl,
                thumbnailUrl = thumbnailUrl,
                onAspectRatioChange = { aspectRatio = it }
            )
        } else if (thumbnailUrl != null) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = "동영상 썸네일",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        if (durationMs != null && durationMs > 0L) {
            VideoDurationBadge(
                videoUrl = videoUrl,
                isPlaying = isPlaying,
                durationMs = durationMs,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }

        if (showMuteButton) {
            VideoMuteButton(modifier = Modifier.align(Alignment.BottomEnd))
        }
    }
}

@Composable
private fun VideoDurationBadge(
    videoUrl: String,
    isPlaying: Boolean,
    durationMs: Long,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var text by remember(durationMs) { mutableStateOf(durationMs.toVideoDuration()) }

    LaunchedEffect(isPlaying, videoUrl, durationMs) {
        if (!isPlaying) {
            text = durationMs.toVideoDuration()
            return@LaunchedEffect
        }
        val player = VideoPlayerHolder.obtain(context)
        while (true) {
            // 재생 준비가 끝나면 남은 시간, 그 전에는 전체 길이
            text = if (VideoPlayerHolder.isCurrent(videoUrl) && player.playbackState == Player.STATE_READY) {
                val total = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: durationMs
                (total - player.currentPosition).coerceAtLeast(0L).toVideoDuration()
            } else {
                durationMs.toVideoDuration()
            }
            delay(250L)
        }
    }

    VideoDurationPill(text = text, modifier = modifier)
}

@Composable
private fun VideoDurationPill(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(8.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.5f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")  // 숫자가 바뀌어도 폭이 그대로
        )
    }
}

/** 음소거 버튼, 누르는 영역만 40dp */
@Composable
private fun VideoMuteButton(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = { VideoMuteController.toggle() }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(
                    if (VideoMuteController.muted) R.drawable.ic_speaker_x_mark
                    else R.drawable.ic_speaker_wave
                ),
                contentDescription = if (VideoMuteController.muted) "음소거 해제" else "음소거",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/** 동영상이 그려지는 표면 */
@OptIn(UnstableApi::class)
@Composable
private fun VideoSurface(
    videoUrl: String,
    thumbnailUrl: String?,
    onAspectRatioChange: (Float) -> Unit
) {
    val context = LocalContext.current
    val owner = remember { Any() }
    val player = remember { VideoPlayerHolder.obtain(context) }
    var showVideo by remember(videoUrl) {
        mutableStateOf(VideoPlayerHolder.isCurrent(videoUrl) && player.playbackState == Player.STATE_READY)
    }

    val playerView = remember {
        (LayoutInflater.from(context).inflate(R.layout.view_texture_player, null) as PlayerView).apply {
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)  // 준비 전 검은 화면 방지
            isClickable = false
            isFocusable = false
            isFocusableInTouchMode = false
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    LaunchedEffect(videoUrl) {
        VideoPlayerHolder.play(context, owner, videoUrl, VideoMuteController.muted)
    }
    LaunchedEffect(VideoMuteController.muted) {
        VideoPlayerHolder.setMuted(owner, VideoMuteController.muted)
    }

    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            // 이 동영상이 준비됐을 때만 표시
            private fun revealIfReady() {
                if (VideoPlayerHolder.isCurrent(videoUrl) && player.playbackState == Player.STATE_READY) {
                    showVideo = true
                }
            }

            override fun onRenderedFirstFrame() = revealIfReady()

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) revealIfReady()
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (VideoPlayerHolder.isCurrent(videoUrl) &&
                    player.playbackState == Player.STATE_READY &&
                    videoSize.width > 0 && videoSize.height > 0
                ) {
                    onAspectRatioChange(videoSize.width.toFloat() / videoSize.height.toFloat())
                }
            }
        }
        player.addListener(listener)
        VideoPlayerHolder.attach(playerView)

        onDispose {
            player.removeListener(listener)
            VideoPlayerHolder.detach(playerView)
            VideoPlayerHolder.release(owner)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (thumbnailUrl != null) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = "동영상 썸네일",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        AndroidView(
            factory = { playerView },
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (showVideo) 1f else 0f)
        )
    }
}

@Composable
private fun VideoPlayerPreviewContent(
    thumbnailUrl: String?,
    onClick: () -> Unit,
    fixedHeight: Dp,
    modifier: Modifier = Modifier,
    showMuteButton: Boolean = true,
    maxWidth: Dp? = null,
    durationMs: Long? = null
) {
    val placeholderColor = MaterialTheme.colorScheme.surfaceVariant
    val previewRatio = 16f / 9f
    val calculatedWidth = fixedHeight * previewRatio
    val actualMaxWidth = maxWidth ?: (fixedHeight * 1.5f)

    val [previewWidth, previewHeight] = if (calculatedWidth > actualMaxWidth) {
        val scaledHeight = actualMaxWidth / previewRatio
        actualMaxWidth to scaledHeight
    } else {
        calculatedWidth to fixedHeight
    }

    Box(
        modifier = modifier
            .width(previewWidth)
            .height(previewHeight)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            )
    ) {
        // 썸네일 또는 placeholder
        AsyncImage(
            model = thumbnailUrl,
            contentDescription = "동영상 썸네일",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            placeholder = ColorPainter(placeholderColor),
            error = ColorPainter(placeholderColor)
        )

        // 동영상 길이
        if (durationMs != null && durationMs > 0L) {
            VideoDurationPill(
                text = durationMs.toVideoDuration(),
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }

        if (showMuteButton) {
            VideoMuteButton(modifier = Modifier.align(Alignment.BottomEnd))
        }
    }
}
