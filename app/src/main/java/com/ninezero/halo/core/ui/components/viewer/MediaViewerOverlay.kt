
package com.ninezero.halo.core.ui.components.viewer

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.ViewGroup
import android.webkit.MimeTypeMap
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.gif.AnimatedImageDecoder
import coil3.request.ImageRequest
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.bottomsheet.ViewerBottomSheet
import com.ninezero.halo.core.ui.components.loading.LoadingIndicator
import com.ninezero.halo.core.ui.components.loading.LoadingIndicatorSize
import com.ninezero.halo.core.ui.components.media.ImageThumbnailInfoStore
import com.ninezero.halo.core.ui.components.media.VideoMuteController
import com.ninezero.halo.core.ui.components.media.VideoPlayerHolder
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.modifiers.mediaSharedKey
import com.ninezero.halo.core.ui.components.overlay.CenterToast
import com.ninezero.halo.core.ui.theme.OnSurface
import com.ninezero.halo.core.ui.theme.ViewerSeekBubble
import com.ninezero.halo.core.util.toVideoDuration
import com.ninezero.halo.feature.feed.domain.model.Comment
import com.ninezero.halo.feature.feed.domain.model.MediaItem
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.feed.domain.model.Post
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.net.URL
import kotlin.math.abs
import kotlin.math.roundToInt

private const val DOUBLE_TAP_ZOOM = 2.5f
private const val MAX_ZOOM = 4f

private val ScrimFade = 16.dp

private val ScrimStops = arrayOf(
    0f to Color.Black.copy(alpha = 0.55f),
    0.5f to Color.Black.copy(alpha = 0.3f),
    0.8f to Color.Black.copy(alpha = 0.08f),
    1f to Color.Transparent
)

data class ViewerMediaItem(
    val url: String,
    val thumbnailUrl: String? = null,
    val type: ViewerMediaType = ViewerMediaType.IMAGE,
    val postId: Int? = null,
    val commentId: Int? = null
)

enum class ViewerMediaType {
    IMAGE,
    VIDEO
}

/** 도메인 미디어를 뷰어 항목으로 변환 */
private fun MediaItem.toViewerItem(): ViewerMediaItem = ViewerMediaItem(
    url = url,
    thumbnailUrl = thumbnailUrl,
    type = if (type == MediaType.VIDEO) ViewerMediaType.VIDEO else ViewerMediaType.IMAGE
)

/** 미디어 목록을 뷰어 항목으로 변환 */
fun List<MediaItem>.toViewerItems(): List<ViewerMediaItem> = map { it.toViewerItem() }

/** 포스트 미디어를 뷰어 항목으로 변환, 포스트 id 포함 */
fun Post.toViewerItems(): List<ViewerMediaItem> = mediaAttachments.map { it.toViewerItem().copy(postId = id) }

/** 댓글 미디어를 뷰어 항목으로 변환, 업로드 중이면 댓글 id 없이 */
fun Comment.toViewerItems(): List<ViewerMediaItem> =
    mediaAttachments.map { it.toViewerItem().copy(commentId = id.takeUnless { isUploading }) }

/** 미디어 뷰어 열림·항목·시작 위치 */
data class MediaViewerState(
    val isVisible: Boolean = false,
    val items: List<ViewerMediaItem> = emptyList(),
    val initialIndex: Int = 0,
    val ownerKey: String? = null
)

/** 이미지·동영상 통합 풀스크린 뷰어 */
@Composable
fun MediaViewerOverlay(
    state: MediaViewerState,
    onDismiss: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    onPageChanged: (Int) -> Unit = {},
    showVideoMoreButton: Boolean = false
) {
    val view = LocalView.current
    val context = LocalContext.current
    val isNested = LocalNestedMediaViewer.current

    // Immersive: 시스템 바 숨김
    DisposableEffect(state.isVisible) {
        // 안 보일 때는 캡처·복원 모두 안 함, 뷰어 안 뷰어는 바깥 뷰어가 맡음
        if (!state.isVisible || isNested) {
            return@DisposableEffect onDispose {}
        }
        val window = (context as? Activity)?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
            ?: return@DisposableEffect onDispose {}
        val prevLightStatus = insetsController.isAppearanceLightStatusBars
        val prevLightNav = insetsController.isAppearanceLightNavigationBars
        // 내비게이션 바는 두어 아래 가장자리에서 밀어도 시스템 바가 반투명으로 뜨지 않게
        insetsController.hide(WindowInsetsCompat.Type.statusBars())
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.isAppearanceLightStatusBars = false
        insetsController.isAppearanceLightNavigationBars = false

        onDispose {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
            insetsController.isAppearanceLightStatusBars = prevLightStatus
            insetsController.isAppearanceLightNavigationBars = prevLightNav
        }
    }

    // 이미지 스크림 80ms, 영상 200ms
    val initialIsVideo = state.items.getOrNull(state.initialIndex)?.type == ViewerMediaType.VIDEO
    val fadeDuration = if (initialIsVideo) 200 else 80

    AnimatedVisibility(
        visible = state.isVisible,
        enter = fadeIn(tween(fadeDuration)),
        exit = fadeOut(tween(fadeDuration))
    ) {
        // 열릴 때 등록해야 NavHost보다 먼저 받음
        BackHandler(enabled = state.isVisible) { onDismiss() }
        // AnimatedVisibilityScope, morph 동기화
        MediaViewerContent(
            items = state.items,
            initialIndex = state.initialIndex,
            onDismiss = onDismiss,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = this,
            onPageChanged = onPageChanged,
            ownerKey = state.ownerKey,
            showVideoMoreButton = showVideoMoreButton
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun MediaViewerContent(
    items: List<ViewerMediaItem>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onPageChanged: (Int) -> Unit = {},
    ownerKey: String? = null,
    showVideoMoreButton: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { items.size }
    )

    // 열었던 이미지만 morph, 옮긴 페이지는 fade
    var hasLeftInitialPage by remember { mutableStateOf(false) }

    // 현재 페이지를 호스트에 보고
    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
        if (pagerState.currentPage != initialIndex) hasLeftInitialPage = true
    }

    // morph 중 Crop, 끝나면 Fit
    val isMorphing = sharedTransitionScope?.isTransitionActive == true

    var showBottomSheet by remember { mutableStateOf(false) }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var toastVisible by remember { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf("") }

    // 드래그 dismiss 상태
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val dismissThreshold = 200f

    // 동영상 재생 상태, 안착 페이지만
    val hasVideo = items.any { it.type == ViewerMediaType.VIDEO }
    val exoPlayer = if (hasVideo) remember { VideoPlayerHolder.obtain(context) } else null

    var isPlaying by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var bufferedPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var isHolding by remember { mutableStateOf(false) }  // 길게 눌러 일시정지
    var isBuffering by remember { mutableStateOf(false) }

    // 시간 말풍선 위치, 창 기준
    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
    var overlayWidth by remember { mutableIntStateOf(0) }
    var overlayHeight by remember { mutableIntStateOf(0) }
    var seekBarBounds by remember { mutableStateOf(Rect.Zero) }
    // 그림자·스낵바 위치용 위아래 UI 높이
    var topChromeHeight by remember { mutableStateOf(0.dp) }
    var bottomChromeHeight by remember { mutableStateOf(0.dp) }

    // 반응 알약은 포스트·댓글 미디어, 상세 시트는 포스트만
    val density = LocalDensity.current
    val target = items.firstOrNull()?.let { item ->
        item.postId?.let { ViewerTarget.Post(it) } ?: item.commentId?.let { ViewerTarget.Comment(it) }
    }
    val contentLayer = LocalViewerContentLayer.current?.takeIf { target != null }
    val hasBottomRow = contentLayer != null || items.size > 1
    var sheetValue by rememberSaveable { mutableStateOf(ViewerSheetValue.Hidden) }
    val sheetState = remember { AnchoredDraggableState(initialValue = sheetValue) }
    val statusBarTopPx = WindowInsets.statusBarsIgnoringVisibility.getTop(density).toFloat()
    LaunchedEffect(overlayHeight, statusBarTopPx) {
        if (overlayHeight == 0) return@LaunchedEffect
        sheetState.updateAnchors(
            DraggableAnchors {
                ViewerSheetValue.Hidden at overlayHeight.toFloat()
                ViewerSheetValue.Half at overlayHeight * SHEET_HALF_TOP
                ViewerSheetValue.Full at statusBarTopPx
            }
        )
    }
    LaunchedEffect(sheetState.settledValue) { sheetValue = sheetState.settledValue }
    val sheetOffset = sheetState.offset.takeUnless { it.isNaN() } ?: overlayHeight.toFloat()
    val isSheetVisible = contentLayer != null && sheetOffset < overlayHeight - 1f
    val isSheetFull = sheetState.targetValue == ViewerSheetValue.Full
    // 시트가 열렸을 때 미디어가 들어갈 칸, 그리기 단계에서 읽어 확대·레이아웃은 그대로
    val sheetMediaFrame: () -> SheetMediaFrame? = {
        val offset = sheetState.offset
        if (contentLayer == null || offset.isNaN() || overlayHeight == 0 || offset >= overlayHeight - 1f) {
            null
        } else {
            // 숨김 0 → 절반 1
            val progress = ((overlayHeight - offset) / (overlayHeight * (1f - SHEET_HALF_TOP))).coerceIn(0f, 1f)
            if (progress == 0f) {
                null
            } else {
                with(density) {
                    val side = 16.dp.toPx() * progress
                    SheetMediaFrame(
                        rect = Rect(
                            left = side,
                            top = statusBarTopPx * progress,
                            right = overlayWidth - side,
                            bottom = offset - SheetMediaGap.toPx() * progress
                        ),
                        containerCenter = Offset(overlayWidth / 2f, overlayHeight / 2f),
                        cornerRadius = SheetMediaCorner.toPx() * progress,
                        fadeHeight = 80.dp.toPx()
                    )
                }
            }
        }
    }
    val sheetScrollConnection = remember(sheetState) { SheetNestedScrollConnection(sheetState) }
    // 페이지별 확대 상태, 시트를 열면 지금 페이지 확대가 함께 풀림
    val zoomByPage = remember { mutableMapOf<Int, ZoomState>() }
    val openSheet: () -> Unit = {
        scope.launch {
            launch { zoomByPage[pagerState.currentPage]?.animateToFit() }
            sheetState.animateTo(ViewerSheetValue.Half)
        }
    }
    // 댓글 미디어 뷰어, 닫으면 보던 영상 위치로·다른 화면에 다녀와도 열린 그대로
    var commentViewer by rememberSaveable(stateSaver = MediaViewerStateSaver) { mutableStateOf(MediaViewerState()) }
    var positionBeforeCommentViewer by rememberSaveable { mutableLongStateOf(0L) }
    val showCommentMedia: (List<ViewerMediaItem>, Int) -> Unit = { mediaItems, index ->
        val onVideo = items.getOrNull(pagerState.currentPage)?.type == ViewerMediaType.VIDEO
        positionBeforeCommentViewer = if (onVideo) exoPlayer?.currentPosition ?: 0L else 0L
        commentViewer = MediaViewerState(isVisible = true, items = mediaItems, initialIndex = index)
    }
    LaunchedEffect(commentViewer.isVisible) {
        if (!commentViewer.isVisible && positionBeforeCommentViewer > 0L) {
            exoPlayer?.seekTo(positionBeforeCommentViewer)
            positionBeforeCommentViewer = 0L
        }
    }
    val closeSheet: () -> Unit = { scope.launch { sheetState.animateTo(ViewerSheetValue.Hidden) } }

    // 확대 중인 페이지, 넘기기·끌어 닫기 제한
    var zoomedPage by remember { mutableStateOf<Int?>(null) }
    val isZoomed = zoomedPage == pagerState.currentPage

    val currentItem = items.getOrNull(pagerState.currentPage)
    val currentIsVideo = currentItem?.type == ViewerMediaType.VIDEO
    val settledItem = items.getOrNull(pagerState.settledPage)

    // 영상 페이지 첫 도달 시 음소거 해제, 피드로 돌아가면 다시 음소거
    // 다른 화면에 다녀와도 뷰어 안 음소거 선택 유지
    var mutedBeforeViewer by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var mutedInViewer by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(settledItem?.type) {
        if (settledItem?.type == ViewerMediaType.VIDEO) {
            if (mutedBeforeViewer == null) mutedBeforeViewer = VideoMuteController.muted
            VideoMuteController.updateMuted(mutedInViewer)
        }
    }
    val toggleMute: () -> Unit = {
        VideoMuteController.toggle()
        mutedInViewer = VideoMuteController.muted
    }
    DisposableEffect(Unit) {
        onDispose { mutedBeforeViewer?.let { VideoMuteController.updateMuted(it) } }
    }

    if (exoPlayer != null) {
        // 재생·일시정지 아이콘 동기화
        DisposableEffect(exoPlayer) {
            isBuffering = exoPlayer.playbackState == Player.STATE_BUFFERING
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                }
            }
            exoPlayer.addListener(listener)
            onDispose { exoPlayer.removeListener(listener) }
        }

        // 재생 위치 폴링, 영상 페이지 안착 중만
        val settledVideoUrl = if (settledItem?.type == ViewerMediaType.VIDEO) settledItem.url else null
        LaunchedEffect(settledVideoUrl) {
            if (settledVideoUrl == null) return@LaunchedEffect
            currentPosition = 0L
            bufferedPosition = 0L
            duration = 0L
            while (true) {
                bufferedPosition = exoPlayer.bufferedPosition
                if (!isSeeking) {
                    currentPosition = exoPlayer.currentPosition
                    // duration 유효값일 때만 갱신
                    val playerDuration = exoPlayer.duration
                    if (playerDuration > 0) duration = playerDuration
                }
                delay(100)
            }
        }
    }

    // 밝은 시트 위에선 내비게이션 바 아이콘을 어둡게
    val view = LocalView.current
    val sheetIsLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val darkNavigationIcons = isSheetVisible && sheetIsLight && !commentViewer.isVisible
    LaunchedEffect(darkNavigationIcons) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = darkNavigationIcons
    }

    // 시트를 끝까지 올리면 일시정지, 내리면 다시 재생
    var playingBeforeFullSheet by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(sheetState.settledValue) {
        val player = exoPlayer ?: return@LaunchedEffect
        if (sheetState.settledValue == ViewerSheetValue.Full) {
            if (player.playWhenReady) {
                playingBeforeFullSheet = true
                player.pause()
            }
        } else if (playingBeforeFullSheet) {
            playingBeforeFullSheet = false
            player.play()
        }
    }
    // 시트가 열려 있으면 뒤로 가기는 시트부터, 전체면 절반으로
    BackHandler(enabled = isSheetVisible) {
        if (sheetState.targetValue == ViewerSheetValue.Full) {
            scope.launch { sheetState.animateTo(ViewerSheetValue.Half) }
        } else {
            closeSheet()
        }
    }

    // 영상 버퍼링 중일 때만 로딩 표시
    val waitingForVideo = isBuffering && settledItem?.type == ViewerMediaType.VIDEO &&
        pagerState.settledPage == pagerState.currentPage
    var showLoading by remember { mutableStateOf(false) }
    LaunchedEffect(waitingForVideo) {
        if (waitingForVideo) {
            delay(400)
            showLoading = true
        } else {
            showLoading = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onGloballyPositioned {
                overlayOrigin = it.positionInWindow()
                overlayWidth = it.size.width
                overlayHeight = it.size.height
            }
    ) {
        // 블러 재료에 그림자 포함, 버튼이 튀지 않게
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
            // 미디어 페이저
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isZoomed && !isSheetVisible,
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(offsetX.toInt(), offsetY.toInt()) }
                    .pointerInput(isZoomed, isSheetVisible) {
                        // 확대 중엔 끌어 닫기 대신 화면 안 이동, 시트가 열려 있으면 막음
                        if (isZoomed || isSheetVisible) return@pointerInput
                        detectDragGestures(
                            onDragStart = {
                                isDragging = true
                                controlsVisible = false
                            },
                            onDragEnd = {
                                isDragging = false
                                // 충분히 끌면 닫힘
                                if (abs(offsetX) > dismissThreshold || abs(offsetY) > dismissThreshold) {
                                    onDismiss()
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                    controlsVisible = true
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                offsetX = 0f
                                offsetY = 0f
                                controlsVisible = true
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                offsetX += dragAmount.x
                                offsetY += dragAmount.y
                            }
                        )
                    }
            ) { page ->
                val item = items[page]

                // 확대 배율
                val zoom = remember(item.url) { ZoomState() }
                LaunchedEffect(zoom.isZoomed) {
                    if (zoom.isZoomed) zoomedPage = page
                    else if (zoomedPage == page) zoomedPage = null
                }
                // 다른 페이지에 안착하면 원래 크기
                LaunchedEffect(pagerState.settledPage) {
                    if (pagerState.settledPage != page) zoom.reset()
                }
                DisposableEffect(zoom) {
                    zoomByPage[page] = zoom
                    onDispose { if (zoomByPage[page] === zoom) zoomByPage.remove(page) }
                }

                if (item.type == ViewerMediaType.VIDEO && exoPlayer != null) {
                    VideoPage(
                        item = item,
                        isActive = pagerState.settledPage == page && !commentViewer.isVisible,
                        exoPlayer = exoPlayer,
                        zoom = zoom,
                        zoomEnabled = !isSheetVisible,
                        modifier = Modifier.sheetFit(sheetMediaFrame),
                        // 탭 = UI 숨기기, 사진과 같게·시트가 열려 있으면 시트 닫기
                        onTap = { if (isSheetVisible) closeSheet() else controlsVisible = !controlsVisible },
                        // 재생 중일 때만 hold-pause
                        onHoldStart = {
                            if (isPlaying) {
                                isHolding = true
                                exoPlayer.pause()
                            }
                        },
                        onHoldEnd = {
                            if (isHolding) {
                                isHolding = false
                                exoPlayer.play()
                            }
                        }
                    )
                } else {
                    val url = item.url
                    // 목록 썸네일이 남긴 캐시 키·비율
                    val thumbInfo = remember(url) { ImageThumbnailInfoStore.get(url) }
                    var imageRatio by remember(url) { mutableStateOf(thumbInfo?.aspectRatio) }
                    // 로드 URL, 실패 시 썸네일 폴백
                    var actualUrl by remember(url) { mutableStateOf(url) }

                    // 열었던 페이지만 morph, 확대 중엔 fade
                    val pageSharedModifier = if (
                        sharedTransitionScope != null &&
                        animatedVisibilityScope != null &&
                        page == pagerState.currentPage &&
                        !isDragging &&
                        !hasLeftInitialPage &&
                        !zoom.isZoomed
                    ) {
                        with(sharedTransitionScope) {
                            Modifier.sharedElement(
                                sharedContentState = rememberSharedContentState(key = mediaSharedKey(url, ownerKey)),
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                        }
                    } else Modifier

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(zoom, isSheetVisible) {
                                // 시트가 열려 있으면 두 번 탭을 기다리지 않고 바로 닫음
                                detectTapGestures(
                                    onTap = { if (isSheetVisible) closeSheet() else controlsVisible = !controlsVisible },
                                    onDoubleTap = if (isSheetVisible) {
                                        null
                                    } else {
                                        { tap -> scope.launch { zoom.toggleAt(tap, size) } }
                                    }
                                )
                            }
                            .then(if (isSheetVisible) Modifier else Modifier.pinchZoom(zoom)),
                        contentAlignment = Alignment.Center
                    ) {
                        // 비율 알면 레터박스 박스, 미상이면 fillMaxSize
                        val ratio = imageRatio
                        val sizeModifier = if (ratio != null && ratio > 0f) {
                            if (ratio >= maxWidth.value / maxHeight.value) {
                                Modifier.fillMaxWidth().aspectRatio(ratio)
                            } else {
                                Modifier.fillMaxHeight().aspectRatio(ratio)
                            }
                        } else {
                            Modifier.fillMaxSize()
                        }

                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(actualUrl)
                                .placeholderMemoryCacheKey(thumbInfo?.cacheKey)  // 썸네일을 placeholder로
                                .decoderFactory(AnimatedImageDecoder.Factory())
                                .build(),
                            contentDescription = "이미지 ${page + 1}",
                            modifier = sizeModifier
                                .then(pageSharedModifier)
                                .onSizeChanged { zoom.contentSize = it }
                                .zoomTransform(zoom)
                                .sheetFit(sheetMediaFrame),  // 확대 안쪽이라 풀리는 동안 잘리지 않음
                            contentScale = if (ratio != null) ContentScale.Crop
                            else if (isMorphing) ContentScale.Crop
                            else ContentScale.Fit,
                            onState = { state ->
                                when (state) {
                                    is AsyncImagePainter.State.Success -> {
                                        val image = state.result.image
                                        if (image.height > 0) imageRatio = image.width.toFloat() / image.height.toFloat()
                                    }
                                    is AsyncImagePainter.State.Error -> {
                                        // 원본이 캐시, 네트워크 둘다 없으면 피드 썸네일로 폴백
                                        val thumb = thumbInfo?.thumbnailUrl
                                        if (thumb != null && actualUrl != thumb) actualUrl = thumb
                                    }
                                    else -> {}
                                }
                            }
                        )
                    }
                }
            }

            // 이미지 위 그림자
            AnimatedVisibility(
                visible = !currentIsVideo && controlsVisible && !isDragging && !isSheetVisible,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(200)),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topChromeHeight + ScrimFade)
                        .background(Brush.verticalGradient(*ScrimStops))
                )
            }

            // 아래 그림자, 영상·아래 줄 있는 사진
            AnimatedVisibility(
                visible = (currentIsVideo || hasBottomRow) && controlsVisible && !isHolding && !isDragging &&
                    !isSheetVisible,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(200)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(bottomChromeHeight + ScrimFade)
                        .background(Brush.verticalGradient(*ScrimStops, startY = Float.POSITIVE_INFINITY, endY = 0f))
                )
            }
        }

        // 로딩 인디케이터
        AnimatedVisibility(
            visible = showLoading && !isDragging,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            LoadingIndicator(size = LoadingIndicatorSize.Large, color = Color.White)
        }

        // 상단 크롬
        // 시트 절반에서도 같은 자리, 끝까지 올리면 숨김
        AnimatedVisibility(
            visible = !isDragging && !isHolding && if (isSheetVisible) !isSheetFull else controlsVisible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .onSizeChanged { topChromeHeight = with(density) { it.height.toDp() } }
        ) {
            ViewerTopBar(
                hazeState = hazeState,
                showMoreButton = !currentIsVideo || showVideoMoreButton,
                onClose = onDismiss,
                onMoreClick = { showBottomSheet = true }
            )
        }

        // 하단: 반응 알약·페이지 번호 줄, 영상은 그 아래 재생 컨트롤
        AnimatedVisibility(
            visible = (currentIsVideo || hasBottomRow) && controlsVisible && !isHolding && !isDragging &&
                !isSheetVisible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { bottomChromeHeight = with(density) { it.height.toDp() } }
                    .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hasBottomRow) {
                    // 막대를 끄는 동안 시간 말풍선과 겹치지 않게 숨김
                    val bottomRowAlpha by animateFloatAsState(if (isSeeking) 0f else 1f, label = "bottomRow")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = bottomRowAlpha },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (contentLayer != null && target != null) {
                            contentLayer.Actions(target = target, hazeState = hazeState, onCommentClick = openSheet)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (items.size > 1) {
                            ViewerPill(hazeState = hazeState) {
                                Text(
                                    text = "${pagerState.currentPage + 1}/${items.size}",
                                    color = Color.White,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                if (exoPlayer != null && currentIsVideo) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .viewerGlass(hazeState, RoundedCornerShape(26.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 재생·일시정지 버튼
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                                ),
                                contentDescription = if (isPlaying) "일시정지" else "재생",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        val timeStyle = LocalTextStyle.current.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp,
                            fontFeatureSettings = "tnum"
                        )
                        // tnum 없는 글꼴도 있어 칸 폭을 고정, 늘어나는 시간에 막대 폭이 흔들리지 않게
                        val timeWidth = rememberTimeLabelWidth(duration, timeStyle)

                        // 현재 시간
                        Text(
                            text = currentPosition.toVideoDuration(),
                            color = Color.White,
                            textAlign = TextAlign.End,
                            style = timeStyle,
                            modifier = Modifier.widthIn(min = timeWidth)
                        )

                        VideoSeekBar(
                            progress = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f,
                            bufferedProgress = if (duration > 0) bufferedPosition.toFloat() / duration.toFloat() else 0f,
                            onSeek = { fraction ->
                                isSeeking = true
                                currentPosition = (fraction * duration).toLong()
                            },
                            onSeekFinished = {
                                exoPlayer.seekTo(currentPosition)
                                isSeeking = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .onGloballyPositioned { seekBarBounds = it.boundsInWindow() }
                        )

                        // 총 시간
                        Text(
                            text = duration.toVideoDuration(),
                            color = Color.White.copy(alpha = 0.7f),
                            style = timeStyle,
                            modifier = Modifier.widthIn(min = timeWidth)
                        )

                        // 음소거 토글 버튼
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = toggleMute
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (VideoMuteController.muted) R.drawable.ic_speaker_x_mark_filled
                                    else R.drawable.ic_speaker_wave_filled
                                ),
                                contentDescription = if (VideoMuteController.muted) "음소거 해제" else "음소거",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        if (exoPlayer != null) {
            // 끄는 동안 시간 말풍선, 컨트롤 바 위에서 손가락을 따라감
            var bubbleSize by remember { mutableStateOf(IntSize.Zero) }
            Box(
                modifier = Modifier
                    .offset {
                        val edge = 16.dp.roundToPx()
                        val bar = seekBarBounds.translate(-overlayOrigin)
                        val fraction = if (duration > 0) (currentPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f
                        val x = (bar.left + bar.width * fraction - bubbleSize.width / 2f).roundToInt()
                            .coerceIn(edge, (overlayWidth - edge - bubbleSize.width).coerceAtLeast(edge))
                        // 바 위 여백 10 + 말풍선 간격 10
                        val y = bar.top.roundToInt() - 20.dp.roundToPx() - bubbleSize.height
                        IntOffset(x, y)
                    }
                    .onSizeChanged { bubbleSize = it }
            ) {
                AnimatedVisibility(
                    visible = isSeeking && currentIsVideo,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(150))
                ) {
                    // 버튼들과 구분되는 얇은 반투명 흰 알약, 글자는 위아래 가운데
                    Box(
                        modifier = Modifier
                            .height(20.dp)
                            .background(ViewerSeekBubble, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currentPosition.toVideoDuration(),
                            color = OnSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = LocalTextStyle.current.copy(
                                letterSpacing = 0.sp,
                                lineHeight = 11.sp,
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both
                                ),
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }

            // 시트 절반에서 재생·음소거, 닫기처럼 화면 기준 오른쪽·시트 위
            AnimatedVisibility(
                visible = currentIsVideo && isSheetVisible && sheetState.targetValue == ViewerSheetValue.Half,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(200)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-16.dp.roundToPx(), (sheetOffset - 48.dp.toPx()).roundToInt()) }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ViewerRoundButton(
                        hazeState = hazeState,
                        icon = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                        contentDescription = if (isPlaying) "일시정지" else "재생",
                        iconSize = 16.dp,
                        onClick = { if (isPlaying) exoPlayer.pause() else exoPlayer.play() }
                    )
                    ViewerRoundButton(
                        hazeState = hazeState,
                        icon = if (VideoMuteController.muted) R.drawable.ic_speaker_x_mark_filled
                        else R.drawable.ic_speaker_wave_filled,
                        contentDescription = if (VideoMuteController.muted) "음소거 해제" else "음소거",
                        iconSize = 18.dp,
                        onClick = toggleMute
                    )
                }
            }
        }

        if (contentLayer != null && target != null) {
            contentLayer.Effects(
                target = target,
                isSheetOpen = isSheetVisible,
                snackbarBottomPadding = bottomChromeHeight,
                onDismissViewer = onDismiss
            )

            // 상세 시트, 보이는 높이만큼만 그려 입력창이 화면 안에
            Box(
                modifier = Modifier
                    .layout { measurable, constraints ->
                        // 단계 위치가 정해지기 전엔 숨김
                        val top = if (sheetState.offset.isNaN()) constraints.maxHeight
                        else sheetOffset.roundToInt().coerceIn(0, constraints.maxHeight)
                        val placeable = measurable.measure(
                            Constraints.fixed(constraints.maxWidth, constraints.maxHeight - top)
                        )
                        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, top) }
                    }
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .anchoredDraggable(
                        state = sheetState,
                        orientation = Orientation.Vertical,
                        flingBehavior = AnchoredDraggableDefaults.flingBehavior(sheetState)
                    )
            ) {
                if (isSheetVisible) {
                    contentLayer.SheetContent(
                        target = target,
                        nestedScrollConnection = sheetScrollConnection,
                        onShowMediaViewer = showCommentMedia
                    )
                }
                // 손잡이, 위쪽 띠 전체를 잡아 끌 수 있게
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(SheetHandleArea)
                        .anchoredDraggable(
                            state = sheetState,
                            orientation = Orientation.Vertical,
                            flingBehavior = AnchoredDraggableDefaults.flingBehavior(sheetState)
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                    )
                }
            }
        }

        // 시트 안 댓글 미디어, 지금 뷰어 위에 따로
        CompositionLocalProvider(LocalNestedMediaViewer provides true) {
            MediaViewerOverlay(
                state = commentViewer,
                onDismiss = { commentViewer = commentViewer.copy(isVisible = false) }
            )
        }
    }

    if (showBottomSheet && currentItem != null) {
        ViewerBottomSheet(
            mediaType = currentItem.type,
            onDismiss = { showBottomSheet = false },
            onSave = {
                scope.launch {
                    if (currentItem.type == ViewerMediaType.VIDEO) {
                        val result = saveVideoToGallery(context, currentItem.url)
                        toastMessage = if (result) "동영상이 저장되었습니다" else "동영상 저장에 실패했습니다"
                    } else {
                        val result = saveImageToGallery(context, currentItem.url)
                        toastMessage = if (result) "이미지가 저장되었습니다" else "이미지 저장에 실패했습니다"
                    }
                    toastVisible = true
                }
            }
        )
    }

    CenterToast(
        visible = toastVisible,
        message = toastMessage,
        onDismiss = { toastVisible = false }
    )
}

/** 확대한 그림이 화면 밖으로 안 빠지는 이동 범위 */
private fun clampZoomPan(pan: Offset, scale: Float, contentSize: IntSize, containerSize: IntSize): Offset {
    val maxX = ((contentSize.width * scale - containerSize.width) / 2f).coerceAtLeast(0f)
    val maxY = ((contentSize.height * scale - containerSize.height) / 2f).coerceAtLeast(0f)
    return Offset(pan.x.coerceIn(-maxX, maxX), pan.y.coerceIn(-maxY, maxY))
}

/** 확대 배율·이동, 배율 1이면 원래 크기 */
@Stable
private class ZoomState {
    var scale by mutableFloatStateOf(1f)
    var pan by mutableStateOf(Offset.Zero)

    /** 이동 범위를 자르는 기준, 화면 안 실제 그림 크기 */
    var contentSize by mutableStateOf(IntSize.Zero)

    val isZoomed: Boolean get() = scale > 1f

    fun reset() {
        scale = 1f
        pan = Offset.Zero
    }

    /** 확대 중이면 원래 크기로 부드럽게 */
    suspend fun animateToFit() {
        if (!isZoomed) return
        val startScale = scale
        val startPan = pan
        animate(0f, 1f, animationSpec = tween(250)) { t, _ ->
            scale = lerp(startScale, 1f, t)
            pan = lerp(startPan, Offset.Zero, t)
        }
    }

    /** 두 번 탭: 그 자리로 확대, 확대 중이면 원래 크기 */
    suspend fun toggleAt(tap: Offset, containerSize: IntSize) {
        val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
        val zoomedNow = isZoomed
        val targetScale = if (zoomedNow) 1f else DOUBLE_TAP_ZOOM
        val targetPan = if (zoomedNow) Offset.Zero
        else clampZoomPan((tap - center) * (1f - DOUBLE_TAP_ZOOM), DOUBLE_TAP_ZOOM, contentSize, containerSize)
        val startScale = scale
        val startPan = pan
        animate(0f, 1f, animationSpec = tween(250)) { t, _ ->
            scale = lerp(startScale, targetScale, t)
            pan = lerp(startPan, targetPan, t)
        }
    }
}

/** 두 손가락·확대 중에만 받는 확대 제스처 */
private fun Modifier.pinchZoom(zoom: ZoomState): Modifier = pointerInput(zoom) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val pressedCount = event.changes.count { it.pressed }
            if (pressedCount >= 2 || zoom.isZoomed) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val newScale = (zoom.scale * event.calculateZoom()).coerceIn(1f, MAX_ZOOM)
                val centroid = event.calculateCentroid(useCurrent = false)
                val focus = if (centroid == Offset.Unspecified) Offset.Zero else centroid - center
                // 손가락 가운데를 기준으로 커지게
                val newPan = focus + (zoom.pan - focus) * (newScale / zoom.scale) + event.calculatePan()
                zoom.scale = newScale
                zoom.pan = clampZoomPan(newPan, newScale, zoom.contentSize, size)
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (event.changes.any { it.pressed })
        if (zoom.scale < 1.01f) zoom.reset()
    }
}

/** 확대 배율·이동을 그림에 입힘 */
private fun Modifier.zoomTransform(zoom: ZoomState): Modifier = graphicsLayer {
    scaleX = zoom.scale
    scaleY = zoom.scale
    translationX = zoom.pan.x
    translationY = zoom.pan.y
}

/** 레터박스 안 영상 크기, 비율 미상이면 화면 */
private fun fitContentSize(ratio: Float, containerSize: IntSize): IntSize {
    if (ratio <= 0f || containerSize.height == 0) return containerSize
    val containerRatio = containerSize.width.toFloat() / containerSize.height
    return if (ratio > containerRatio) {
        IntSize(containerSize.width, (containerSize.width / ratio).toInt())
    } else {
        IntSize((containerSize.height * ratio).toInt(), containerSize.height)
    }
}

/** 시간 글자 칸 폭, 가장 넓은 숫자로 채운 총 시간 길이 */
@Composable
private fun rememberTimeLabelWidth(duration: Long, style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(duration, style, density) {
        val widest = ('0'..'9').maxBy { measurer.measure(it.toString(), style).size.width }
        val template = duration.toVideoDuration().replace(Regex("\\d"), widest.toString())
        with(density) { measurer.measure(template, style).size.width.toDp() }
    }
}

/** 영상 진행 막대, 받아 둔 부분 표시 */
@Composable
private fun VideoSeekBar(
    progress: Float,
    bufferedProgress: Float,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isScrubbing by remember { mutableStateOf(false) }
    // 평소엔 작게, 잡으면 핸들·막대 같이 커짐
    val thumbSize by animateDpAsState(if (isScrubbing) 14.dp else 8.dp, label = "seekThumb")
    val trackHeightDp by animateDpAsState(if (isScrubbing) 6.dp else 4.dp, label = "seekTrack")

    Canvas(
        modifier = modifier
            .height(32.dp)
            .pointerInput(Unit) {
                // 누른 자리로 바로 이동, 끄는 동안 따라감
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    isScrubbing = true
                    onSeek((down.position.x / size.width).coerceIn(0f, 1f))
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.pressed) {
                            onSeek((change.position.x / size.width).coerceIn(0f, 1f))
                            change.consume()
                        }
                    } while (change.pressed)
                    isScrubbing = false
                    onSeekFinished()
                }
            }
    ) {
        val trackHeight = trackHeightDp.toPx()
        val radius = CornerRadius(trackHeight / 2f)
        val top = (size.height - trackHeight) / 2f
        val played = progress.coerceIn(0f, 1f)
        val buffered = bufferedProgress.coerceIn(played, 1f)

        drawRoundRect(Color.White.copy(alpha = 0.22f), Offset(0f, top), Size(size.width, trackHeight), radius)
        drawRoundRect(Color.White.copy(alpha = 0.4f), Offset(0f, top), Size(size.width * buffered, trackHeight), radius)
        drawRoundRect(Color.White, Offset(0f, top), Size(size.width * played, trackHeight), radius)

        // 재생 위치 핸들
        val thumbRadius = thumbSize.toPx() / 2f
        val thumbCenter = Offset((size.width * played).coerceIn(thumbRadius, size.width - thumbRadius), size.height / 2f)
        drawCircle(Color.Black.copy(alpha = 0.25f), thumbRadius + 1.dp.toPx(), thumbCenter + Offset(0f, 1.dp.toPx()))
        drawCircle(Color.White, thumbRadius, thumbCenter)
    }
}

/** 뷰어 상단: 닫기·더보기 */
@Composable
private fun ViewerTopBar(
    hazeState: HazeState,
    showMoreButton: Boolean,  // 영상은 채팅에서만
    onClose: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // 닫기 버튼
        Box(
            modifier = Modifier
                .bounceClick()
                .size(36.dp)
                .viewerGlass(hazeState, CircleShape)
                .clickable { onClose() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = "닫기",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // 더보기, 영상은 채팅만
        if (showMoreButton) {
            Box(
                modifier = Modifier
                    .bounceClick()
                    .size(36.dp)
                    .viewerGlass(hazeState, CircleShape)
                    .clickable { onMoreClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_ellipsis_horizontal),
                    contentDescription = "더보기",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.size(36.dp))
        }
    }
}

/** 동영상 페이지 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun VideoPage(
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
    // 시트 열림 여부가 바뀌어도 제스처는 그대로
    val currentOnTap by rememberUpdatedState(onTap)
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    // 이동 범위 = 레터박스 안 영상 크기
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
                    // 두 번 탭 확대, 끄면 한 번 탭을 바로 받음
                    onDoubleTap = if (zoomEnabled) {
                        { tap -> zoomScope.launch { zoom.toggleAt(tap, size) } }
                    } else {
                        null
                    },
                    // 길게 누르면 일시정지, 떼면 재생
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

            // 새 영상만 포스터로 가림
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

            // 재생을 표면 부착보다 먼저
            DisposableEffect(item.url) {
                showPoster = !VideoPlayerHolder.isCurrent(item.url)
                VideoPlayerHolder.play(context, owner, item.url, muted = VideoMuteController.muted)
                onDispose {}
            }

            // 현재 주체 음소거 동기화
            LaunchedEffect(VideoMuteController.muted) {
                VideoPlayerHolder.setMuted(owner, VideoMuteController.muted)
            }

            // 첫 프레임 감지 + 표면 부착
            DisposableEffect(Unit) {
                fun updateRatio(videoSize: VideoSize) {
                    if (videoSize.width == 0 || videoSize.height == 0) return
                    videoRatio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                }
                val listener = object : Player.Listener {
                    override fun onRenderedFirstFrame() {
                        // 새 영상의 첫 프레임이 표면에 그려지면 포스터 제거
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
                    // 다른 주체 없으면 일시정지
                    VideoPlayerHolder.release(owner)
                }
            }

            // TextureView라 확대·시트 칸 맞춤 가능, 비율을 알면 영상 크기 박스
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

/** 동영상 포스터 */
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

private suspend fun saveImageToGallery(context: Context, imageUrl: String): Boolean = saveUrlToGallery(
    context = context,
    url = imageUrl,
    collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
    relativePath = Environment.DIRECTORY_PICTURES + "/Halo",
    fallbackExtension = "jpg",
    fallbackMime = "image/jpeg"
)

private suspend fun saveVideoToGallery(context: Context, videoUrl: String): Boolean = saveUrlToGallery(
    context = context,
    url = videoUrl,
    collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
    relativePath = Environment.DIRECTORY_MOVIES + "/Halo",
    fallbackExtension = "mp4",
    fallbackMime = "video/mp4"
)

/** URL 원본을 갤러리에 저장 */
private suspend fun saveUrlToGallery(
    context: Context,
    url: String,
    collection: Uri,
    relativePath: String,
    fallbackExtension: String,
    fallbackMime: String
): Boolean = withContext(Dispatchers.IO) {
    var insertedUri: Uri? = null  // 실패 시 갤러리에 남는 미완성 항목 삭제용
    try {
        val connection = URL(url).openConnection().apply {
            // 무한 대기 방지
            connectTimeout = 30_000
            readTimeout = 30_000
        }
        connection.connect()

        val mimeType = connection.contentType?.substringBefore(';')?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackMime
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: fallbackExtension
        val fileName = "Halo_${System.currentTimeMillis()}.$extension"

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val uri = context.contentResolver.insert(collection, values) ?: return@withContext false
        insertedUri = uri
        context.contentResolver.openOutputStream(uri)?.use { output ->
            BufferedInputStream(connection.getInputStream()).use { input ->
                input.copyTo(output)
            }
        }

        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
        true
    } catch (e: CancellationException) {
        insertedUri?.let { context.contentResolver.delete(it, null, null) }
        throw e
    } catch (e: Exception) {
        insertedUri?.let { context.contentResolver.delete(it, null, null) }
        false
    }
}
