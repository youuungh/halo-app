package com.ninezero.halo.core.ui.components.media

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.ui.PlayerView

private val VideoAudioAttributes = AudioAttributes.Builder()
    .setUsage(C.USAGE_MEDIA)
    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
    .build()

@OptIn(UnstableApi::class)
object VideoPlayerHolder {
    private var player: ExoPlayer? = null
    private var currentUrl: String? = null
    private var owner: Any? = null  // 지금 재생을 맡은 화면
    private var attachedView: PlayerView? = null
    private var pausedForBackground = false

    fun obtain(context: Context): ExoPlayer {
        return player ?: ExoPlayer.Builder(context.applicationContext)
            .setMediaSourceFactory(VideoCache.mediaSourceFactory(context))
            .setLoadControl(seekFriendlyLoadControl())
            .setAudioAttributes(VideoAudioAttributes, false)
            .build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                setSeekParameters(SeekParameters.EXACT)
            }
            .also { player = it }
    }

    fun play(context: Context, requester: Any, url: String, muted: Boolean) {  // 같은 url이면 이어 재생
        val p = obtain(context)
        owner = requester
        if (currentUrl != url) {
            p.setMediaItem(MediaItem.fromUri(url))
            currentUrl = url
        }
        p.prepare()  // 재생에 실패해 멈춘 동영상도 다시 시작
        p.applyMuted(muted)
        p.playWhenReady = true
    }

    fun setMuted(requester: Any, muted: Boolean) {  // 지금 재생 중인 화면만 변경 가능
        if (owner === requester) player?.applyMuted(muted)
    }

    fun isCurrent(url: String): Boolean = currentUrl == url

    /** 재생 정지 */
    fun release(requester: Any) {  // 다른 화면이 이미 재생 중이면 유지
        if (owner === requester) {
            player?.playWhenReady = false
            player?.applyMuted(true)  // 다른 앱이 다시 소리를 낼 수 있게
            owner = null
        }
    }

    fun pauseForBackground() {  // 보던 위치는 유지
        val p = player ?: return
        if (p.playWhenReady) {
            pausedForBackground = true
            p.playWhenReady = false
        }
    }

    fun resumeFromBackground() {  // 백그라운드로 멈춘 경우만
        val p = player ?: return
        if (pausedForBackground) {
            pausedForBackground = false
            if (owner != null) {
                p.prepare()
                p.playWhenReady = true
            }
        }
    }

    fun attach(view: PlayerView) {
        if (attachedView !== view) {
            attachedView?.player = null
            view.player = player
            attachedView = view
        }
    }

    fun detach(view: PlayerView) {
        if (attachedView === view) {
            view.player = null
            attachedView = null
        }
    }

    private fun seekFriendlyLoadControl(): LoadControl =  // 이동 후 빨리 재생되도록 버퍼 기준을 낮춤
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                DefaultLoadControl.DEFAULT_MIN_BUFFER_MS,
                DefaultLoadControl.DEFAULT_MAX_BUFFER_MS,
                1_000,  // 기본 2500
                2_000  // 기본 5000
            )
            .setBackBuffer(10_000, true)  // 직전 10초 보관
            .build()

    /** 소리를 켤 때만 다른 앱 음악 정지, 이어폰이 빠지면 일시정지 */
    private fun ExoPlayer.applyMuted(muted: Boolean) {
        volume = if (muted) 0f else 1f
        setAudioAttributes(VideoAudioAttributes, !muted)
        setHandleAudioBecomingNoisy(!muted)
    }
}
