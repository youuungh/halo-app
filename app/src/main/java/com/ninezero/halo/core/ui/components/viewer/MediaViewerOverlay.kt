package com.ninezero.halo.core.ui.components.viewer

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import com.ninezero.halo.core.media.saveToGallery
import com.ninezero.halo.core.ui.components.loading.LoadingIndicator
import com.ninezero.halo.core.ui.components.loading.LoadingIndicatorSize
import com.ninezero.halo.core.ui.components.media.VideoPlayerHolder
import com.ninezero.halo.core.ui.components.modifiers.floatAboveNavigationBar
import com.ninezero.halo.core.ui.components.modifiers.mediaSharedKey
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.LocalSnackbarRelay
import com.ninezero.halo.core.ui.components.snackbar.SnackbarRelay
import com.ninezero.halo.core.ui.components.snackbar.showOrToast
import com.ninezero.halo.feature.feed.domain.model.Comment
import com.ninezero.halo.feature.feed.domain.model.Post
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val DISMISS_DRAG_PX = 200f  // 이만큼 끌면 닫힘

private val ScrimFade = 16.dp
private val TopScrimFade = 32.dp

private val TopScrimStops = arrayOf(
    0f to Color.Black.copy(alpha = 0.6f),
    0.5f to Color.Black.copy(alpha = 0.44f),
    0.8f to Color.Black.copy(alpha = 0.15f),
    1f to Color.Transparent
)
private val ScrimStops = arrayOf(
    0f to Color.Black.copy(alpha = 0.55f),
    0.5f to Color.Black.copy(alpha = 0.3f),
    0.8f to Color.Black.copy(alpha = 0.08f),
    1f to Color.Transparent
)

private val savingUrls = mutableSetOf<String>()  // 저장 중인 파일 중복 저장 방지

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

    // 시스템 바 숨김
    DisposableEffect(state.isVisible) {
        // 뷰어 위에 연 뷰어는 시스템 바를 건드리지 않음
        if (!state.isVisible || isNested) {
            return@DisposableEffect onDispose {}
        }
        val window = (context as? Activity)?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
            ?: return@DisposableEffect onDispose {}
        val prevLightStatus = insetsController.isAppearanceLightStatusBars
        val prevLightNav = insetsController.isAppearanceLightNavigationBars
        // 내비게이션 바까지 숨기면 쓸어 넘길 때 반투명 바가 나타남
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

    // 배경 어두워지는 시간, 이미지 80ms·동영상 200ms
    val initialIsVideo = state.items.getOrNull(state.initialIndex)?.type == ViewerMediaType.VIDEO
    val fadeDuration = if (initialIsVideo) 200 else 80

    AnimatedVisibility(
        visible = state.isVisible,
        enter = fadeIn(tween(fadeDuration)),
        exit = fadeOut(tween(fadeDuration))
    ) {
        // 열릴 때 등록해야 NavHost보다 먼저 받음
        BackHandler(enabled = state.isVisible) { onDismiss() }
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

/** 저장 후 결과 안내, 뷰어를 닫아도 계속 진행 */
private fun saveMedia(context: Context, item: ViewerMediaItem, snackbarRelay: SnackbarRelay) {
    if (!savingUrls.add(item.url)) return
    ProcessLifecycleOwner.get().lifecycleScope.launch {
        val isVideo = item.type == ViewerMediaType.VIDEO
        val isSaved = saveToGallery(context, item.url, isVideo)
        savingUrls.remove(item.url)
        snackbarRelay.showOrToast(
            context,
            when {
                isVideo -> if (isSaved) "동영상이 저장되었습니다" else "동영상 저장에 실패했습니다"
                else -> if (isSaved) "이미지가 저장되었습니다" else "이미지 저장에 실패했습니다"
            }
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
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarRelay = LocalSnackbarRelay.current

    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { items.size }
    )
    val currentItem = items.getOrNull(pagerState.currentPage)
    val currentIsVideo = currentItem?.type == ViewerMediaType.VIDEO
    val settledItem = items.getOrNull(pagerState.settledPage)
    val settledIsVideo = settledItem?.type == ViewerMediaType.VIDEO

    // 처음 연 사진만 확대 전환, 넘긴 뒤에는 fade
    var hasLeftInitialPage by remember { mutableStateOf(false) }
    val isMorphing = sharedTransitionScope?.isTransitionActive == true

    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
        if (pagerState.currentPage != initialIndex) hasLeftInitialPage = true
    }

    val hasVideo = items.any { it.type == ViewerMediaType.VIDEO }
    val playback = if (hasVideo) {
        rememberVideoPlayback(
            player = remember { VideoPlayerHolder.obtain(context) },
            settledUrl = settledItem?.url?.takeIf { settledIsVideo }
        )
    } else {
        null
    }
    val toggleMute = rememberViewerMute(settledIsVideo)

    // 시간 말풍선 위치, 창 기준
    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
    var overlaySize by remember { mutableStateOf(IntSize.Zero) }
    var seekBarBounds by remember { mutableStateOf(Rect.Zero) }
    var topChromeHeight by remember { mutableStateOf(0.dp) }
    var bottomChromeHeight by remember { mutableStateOf(0.dp) }

    // 끌어서 닫기 상태
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    var zoomedPage by remember { mutableStateOf<Int?>(null) }
    val isZoomed = zoomedPage == pagerState.currentPage
    val zoomByPage = remember { mutableMapOf<Int, ZoomState>() }

    val target = items.firstOrNull()?.let { item ->
        item.postId?.let { ViewerTarget.Post(it) } ?: item.commentId?.let { ViewerTarget.Comment(it) }
    }
    val contentLayer = LocalViewerContentLayer.current?.takeIf { target != null }
    val sheet = rememberViewerSheetState(enabled = contentLayer != null, overlaySize = { overlaySize })
    val openSheet: () -> Unit = {
        scope.launch { zoomByPage[pagerState.currentPage]?.animateToFit() }
        sheet.openHalf()
    }
    PauseWhileSheetFull(sheet, playback?.player)
    // 시트가 열려 있으면 시트부터 닫기
    BackHandler(enabled = sheet.isVisible) {
        if (sheet.isFull) sheet.openHalf() else sheet.close()
    }

    var commentViewer by rememberSaveable(stateSaver = MediaViewerStateSaver) { mutableStateOf(MediaViewerState()) }
    var positionBeforeCommentViewer by rememberSaveable { mutableLongStateOf(0L) }
    val showCommentMedia: (List<ViewerMediaItem>, Int) -> Unit = { mediaItems, index ->
        positionBeforeCommentViewer = if (currentIsVideo) playback?.player?.currentPosition ?: 0L else 0L
        commentViewer = MediaViewerState(isVisible = true, items = mediaItems, initialIndex = index)
    }
    LaunchedEffect(commentViewer.isVisible) {
        if (!commentViewer.isVisible && positionBeforeCommentViewer > 0L) {
            playback?.player?.seekTo(positionBeforeCommentViewer)
            positionBeforeCommentViewer = 0L
        }
    }
    SheetNavigationBarIcons(isOverSheet = sheet.isVisible && !commentViewer.isVisible)

    val loadingImages = remember { mutableStateSetOf<String>() }
    val isWaiting = pagerState.settledPage == pagerState.currentPage &&
        if (settledIsVideo) playback?.isBuffering == true else settledItem?.url in loadingImages
    val showsLoading = rememberShowsLoading(isWaiting)

    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var isHolding by remember { mutableStateOf(false) }  // 길게 눌러 일시정지
    val hasBottomRow = contentLayer != null || items.size > 1
    val showsChrome = controlsVisible && !isHolding && !isDragging && !sheet.isVisible
    val showsBottomChrome = showsChrome && (currentIsVideo || hasBottomRow)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onGloballyPositioned {
                overlayOrigin = it.positionInWindow()
                overlaySize = it.size
            }
    ) {
        // 그림자까지 블러에 포함해 버튼 색이 튀지 않게
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState).background(Color.Black)) {
            // 미디어 페이저
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isZoomed && !sheet.isVisible,
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(offsetX.toInt(), offsetY.toInt()) }
                    .pointerInput(isZoomed, sheet.isVisible) {
                        if (isZoomed || sheet.isVisible) return@pointerInput
                        detectDragGestures(
                            onDragStart = {
                                isDragging = true
                                controlsVisible = false
                            },
                            onDragEnd = {
                                isDragging = false
                                if (abs(offsetX) > DISMISS_DRAG_PX || abs(offsetY) > DISMISS_DRAG_PX) {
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

                val zoom = remember(item.url) { ZoomState() }
                LaunchedEffect(zoom.isZoomed) {
                    if (zoom.isZoomed) zoomedPage = page
                    else if (zoomedPage == page) zoomedPage = null
                }
                LaunchedEffect(pagerState.settledPage) {
                    if (pagerState.settledPage != page) zoom.reset()
                }
                DisposableEffect(zoom) {
                    zoomByPage[page] = zoom
                    onDispose { if (zoomByPage[page] === zoom) zoomByPage.remove(page) }
                }

                val onPageTap = { if (sheet.isVisible) sheet.close() else controlsVisible = !controlsVisible }

                if (item.type == ViewerMediaType.VIDEO && playback != null) {
                    VideoPage(
                        item = item,
                        isActive = pagerState.settledPage == page && !commentViewer.isVisible,
                        exoPlayer = playback.player,
                        zoom = zoom,
                        zoomEnabled = !sheet.isVisible,
                        modifier = Modifier.sheetFit(sheet::mediaFrame),
                        onTap = onPageTap,
                        onHoldStart = {
                            if (playback.isPlaying) {
                                isHolding = true
                                playback.player.pause()
                            }
                        },
                        onHoldEnd = {
                            if (isHolding) {
                                isHolding = false
                                playback.player.play()
                            }
                        }
                    )
                } else {
                    val morphs = page == pagerState.currentPage && !isDragging && !hasLeftInitialPage && !zoom.isZoomed
                    val sharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null && morphs) {
                        with(sharedTransitionScope) {
                            Modifier.sharedElement(
                                sharedContentState = rememberSharedContentState(key = mediaSharedKey(item.url, ownerKey)),
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                        }
                    } else Modifier
                    ImagePage(
                        item = item,
                        description = "이미지 ${page + 1}",
                        zoom = zoom,
                        zoomEnabled = !sheet.isVisible,
                        isMorphing = isMorphing,
                        sharedModifier = sharedModifier,
                        modifier = Modifier.sheetFit(sheet::mediaFrame),
                        onTap = onPageTap,
                        onLoadingChange = { loading -> if (loading) loadingImages.add(item.url) else loadingImages.remove(item.url) }
                    )
                }
            }

            // 위 그림자
            EdgeScrim(
                visible = showsChrome,
                height = topChromeHeight + TopScrimFade,
                brush = Brush.verticalGradient(*TopScrimStops),
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // 아래 그림자
            EdgeScrim(
                visible = showsBottomChrome,
                height = bottomChromeHeight + ScrimFade,
                brush = Brush.verticalGradient(*ScrimStops, startY = Float.POSITIVE_INFINITY, endY = 0f),
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // 로딩 인디케이터
        AnimatedVisibility(
            visible = showsLoading && !isDragging,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            LoadingIndicator(size = LoadingIndicatorSize.Large, color = Color.White)
        }

        // 톱바
        AnimatedVisibility(
            visible = !isDragging && !isHolding && if (sheet.isVisible) !sheet.isFull else controlsVisible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .onSizeChanged { topChromeHeight = with(density) { it.height.toDp() } }
        ) {
            ViewerTopBar(
                hazeState = hazeState,
                item = currentItem,
                showMoreButton = currentItem?.canSave != false && (!currentIsVideo || showVideoMoreButton),
                onClose = onDismiss,
                onSave = { item -> saveMedia(context.applicationContext, item, snackbarRelay) }
            )
        }

        // 하단: 반응 알약·페이지 번호, 동영상은 재생 컨트롤도
        AnimatedVisibility(
            visible = showsBottomChrome,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { bottomChromeHeight = with(density) { it.height.toDp() } }
                    .floatAboveNavigationBar(WindowInsets.navigationBarsIgnoringVisibility)
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hasBottomRow) {
                    // 시간 말풍선과 겹치지 않게 숨김
                    val bottomRowAlpha by animateFloatAsState(if (playback?.isSeeking == true) 0f else 1f, label = "bottomRow")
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

                if (playback != null && currentIsVideo) {
                    VideoControls(
                        playback = playback,
                        hazeState = hazeState,
                        seekBar = seekBarBounds,
                        onSeekBarPlaced = { seekBarBounds = it },
                        onToggleMute = toggleMute
                    )
                }
            }
        }

        if (playback != null) {
            SeekTimeBubble(
                playback = playback,
                visible = playback.isSeeking && currentIsVideo,
                seekBar = { seekBarBounds.translate(-overlayOrigin) },
                maxWidth = { overlaySize.width }
            )

            // 시트가 절반일 때의 재생·음소거 버튼
            AnimatedVisibility(
                visible = currentIsVideo && sheet.isVisible && sheet.isHalf,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(200)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-16.dp.roundToPx(), (sheet.top() - 48.dp.toPx()).roundToInt()) }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayButton(playback = playback, hazeState = hazeState, iconSize = 16.dp, size = 32.dp)
                    MuteButton(hazeState = hazeState, iconSize = 18.dp, size = 32.dp, onClick = toggleMute)
                }
            }
        }

        if (contentLayer != null && target != null) {
            contentLayer.Effects(
                target = target,
                isSheetOpen = sheet.isVisible,
                snackbarBottomPadding = bottomChromeHeight,
                onDismissViewer = onDismiss
            )

            ViewerDetailSheet(sheet) {
                contentLayer.SheetContent(
                    target = target,
                    nestedScrollConnection = sheet.scrollConnection,
                    onShowMediaViewer = showCommentMedia
                )
            }
        }

        // 시트에서 연 댓글 미디어 뷰어
        CompositionLocalProvider(LocalNestedMediaViewer provides true) {
            MediaViewerOverlay(
                state = commentViewer,
                onDismiss = { commentViewer = commentViewer.copy(isVisible = false) }
            )
        }
    }

    // 스낵바, 시트가 열려 있으면 시트에서 표시
    if (!sheet.isVisible) {
        val navigationBar = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
        val snackbarBottom by animateDpAsState(
            targetValue = if (showsBottomChrome) maxOf(bottomChromeHeight, navigationBar) else navigationBar,
            label = "viewerSnackbarBottom"
        )
        Box(modifier = Modifier.fillMaxSize()) {
            DefaultSnackbarHost(
                hostState = snackbarHostState,
                hazeState = hazeState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = snackbarBottom),
                applyWindowInsets = false
            )
        }
    }
}

/** 버튼 뒤 위아래 그림자 */
@Composable
private fun EdgeScrim(visible: Boolean, height: Dp, brush: Brush, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(200)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(brush)
        )
    }
}
