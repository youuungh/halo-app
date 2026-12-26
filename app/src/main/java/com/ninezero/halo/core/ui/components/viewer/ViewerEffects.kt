package com.ninezero.halo.core.ui.components.viewer

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.media3.common.Player
import com.ninezero.halo.core.ui.components.media.VideoMuteController
import kotlinx.coroutines.delay

private const val LOADING_DELAY_MILLIS = 400L  // 이보다 오래 걸릴 때만 로딩 표시

/** 뷰어에서 동영상을 보면 소리 켜고 나가면 되돌림 */
@Composable
internal fun rememberViewerMute(settledIsVideo: Boolean): () -> Unit {
    var mutedBeforeViewer by rememberSaveable { mutableStateOf<Boolean?>(null) }
    // 다른 화면에 다녀와도 음소거 선택 유지
    var mutedInViewer by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(settledIsVideo) {
        if (settledIsVideo) {
            if (mutedBeforeViewer == null) mutedBeforeViewer = VideoMuteController.muted
            VideoMuteController.updateMuted(mutedInViewer)
        }
    }
    DisposableEffect(Unit) {
        onDispose { mutedBeforeViewer?.let { VideoMuteController.updateMuted(it) } }
    }
    return {
        VideoMuteController.toggle()
        mutedInViewer = VideoMuteController.muted
    }
}

/** 시트를 끝까지 올리면 일시정지 */
@Composable
internal fun PauseWhileSheetFull(sheet: ViewerSheetState, player: Player?) {
    var playingBeforeFullSheet by rememberSaveable { mutableStateOf(false) }
    val settledValue = sheet.draggable.settledValue
    LaunchedEffect(settledValue) {
        if (player == null) return@LaunchedEffect
        if (settledValue == ViewerSheetValue.Full) {
            if (player.playWhenReady) {
                playingBeforeFullSheet = true
                player.pause()
            }
        } else if (playingBeforeFullSheet) {
            playingBeforeFullSheet = false
            player.play()
        }
    }
}

/** 밝은 시트 위에선 내비게이션 바 아이콘을 어둡게 */
@Composable
internal fun SheetNavigationBarIcons(isOverSheet: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDarkIcons = isOverSheet && MaterialTheme.colorScheme.background.luminance() > 0.5f
    LaunchedEffect(isDarkIcons) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = isDarkIcons
    }
}

/** 로딩이 길어질 때만 true */
@Composable
internal fun rememberShowsLoading(isWaiting: Boolean): Boolean {
    var showsLoading by remember { mutableStateOf(false) }
    LaunchedEffect(isWaiting) {
        if (isWaiting) delay(LOADING_DELAY_MILLIS)
        showsLoading = isWaiting
    }
    return showsLoading
}
