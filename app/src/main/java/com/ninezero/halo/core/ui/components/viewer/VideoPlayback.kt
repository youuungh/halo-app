package com.ninezero.halo.core.ui.components.viewer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

private const val FOLLOW_INTERVAL_MILLIS = 100L

/** 뷰어 동영상의 재생 여부와 위치 */
@androidx.annotation.OptIn(UnstableApi::class)
@Stable
internal class VideoPlayback(val player: ExoPlayer) {
    var isPlaying by mutableStateOf(true)
        private set
    var isBuffering by mutableStateOf(player.playbackState == Player.STATE_BUFFERING)
        private set
    var position by mutableLongStateOf(0L)
        private set
    var duration by mutableLongStateOf(0L)
        private set
    var isSeeking by mutableStateOf(false)
        private set
    private var bufferedPosition by mutableLongStateOf(0L)

    val fraction: Float
        get() = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val bufferedFraction: Float
        get() = if (duration > 0) bufferedPosition.toFloat() / duration else 0f

    val listener = object : Player.Listener {
        // 탐색·로딩 중에도 재생 중으로 표시
        override fun onEvents(player: Player, events: Player.Events) {
            isPlaying = !Util.shouldShowPlayButton(player)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            isBuffering = playbackState == Player.STATE_BUFFERING
        }
    }

    fun togglePlay() {
        if (isPlaying) player.pause() else Util.handlePlayButtonAction(player)
    }

    fun seekTo(fraction: Float) {
        position = (fraction * duration).toLong()
        player.seekTo(position)
    }

    /** 끄는 동안은 시간만 바꾸고, 놓으면 이동 */
    fun drag(fraction: Float) {
        isSeeking = true
        position = (fraction * duration).toLong()
    }

    fun finishDrag() {
        player.seekTo(position)
        isSeeking = false
    }

    suspend fun followPosition() {
        position = 0L
        bufferedPosition = 0L
        duration = 0L
        while (true) {
            // 뒤로 이동한 직후 0이 와서 막대가 깜빡이는 것 방지
            if (player.bufferedPosition > player.currentPosition) bufferedPosition = player.bufferedPosition
            if (!isSeeking) {
                position = player.currentPosition
                if (player.duration > 0) duration = player.duration
            }
            delay(FOLLOW_INTERVAL_MILLIS)
        }
    }
}

/** [settledUrl] 동영상에 머무는 동안만 위치 추적 */
@Composable
internal fun rememberVideoPlayback(player: ExoPlayer, settledUrl: String?): VideoPlayback {
    val playback = remember(player) { VideoPlayback(player) }
    DisposableEffect(playback) {
        player.addListener(playback.listener)
        onDispose { player.removeListener(playback.listener) }
    }
    LaunchedEffect(playback, settledUrl) {
        if (settledUrl != null) playback.followPosition()
    }
    return playback
}
