package com.ninezero.halo.feature.chat.presentation.chat_room

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ninezero.halo.core.fcm.ActiveChatRoomTracker
import com.ninezero.halo.core.media.MediaUtils
import com.ninezero.halo.core.model.ReportTargetType
import com.ninezero.halo.core.ui.components.bottomsheet.ProfileOptionBottomSheet
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.dialog.ConfirmDialog
import com.ninezero.halo.core.ui.components.dialog.LoadingDialog
import com.ninezero.halo.core.ui.components.layout.rememberSaveableDp
import com.ninezero.halo.core.ui.components.list.InfiniteScrollTrigger
import com.ninezero.halo.core.ui.components.list.ListErrorState
import com.ninezero.halo.core.ui.components.loading.CenteredLoadingIndicator
import com.ninezero.halo.core.ui.components.loading.ListLoadMoreIndicator
import com.ninezero.halo.core.ui.components.loading.LoadingIndicatorSize
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.post.LocalReportRequester
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.ui.components.viewer.MediaViewerOverlay
import com.ninezero.halo.core.ui.components.viewer.MediaViewerState
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.util.isSameDay
import com.ninezero.halo.core.util.isSameMinute
import com.ninezero.halo.feature.chat.domain.model.ChatMessageType
import com.ninezero.halo.feature.chat.domain.model.Message
import com.ninezero.halo.feature.chat.domain.model.MessageStatus
import com.ninezero.halo.feature.chat.presentation.chat_room.components.BlockedByOtherOverlay
import com.ninezero.halo.feature.chat.presentation.chat_room.components.BlockedUserOverlay
import com.ninezero.halo.feature.chat.presentation.chat_room.components.ChatRoomProfileHeader
import com.ninezero.halo.feature.chat.presentation.chat_room.components.ChatRoomTopBar
import com.ninezero.halo.feature.chat.presentation.chat_room.components.DateSeparator
import com.ninezero.halo.feature.chat.presentation.chat_room.components.MessageBubble
import com.ninezero.halo.feature.chat.presentation.chat_room.components.MessageInputBar
import com.ninezero.halo.feature.chat.presentation.chat_room.components.NewMessageBar
import com.ninezero.halo.feature.chat.presentation.chat_room.components.ScrollToBottomFAB
import com.ninezero.halo.feature.chat.presentation.chat_room.components.UnreadSeparator
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun ChatRoomScreen(
    onNavigateBack: () -> Unit,
    onNavigateToUserProfile: (Int) -> Unit,
    onNavigateToPostDetail: (Int) -> Unit,
    onNavigateToProductDetail: (Int) -> Unit,
    viewModel: ChatRoomViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }

    // 이 방의 알림을 지우고 보는 중인 방으로 등록
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, state.roomId) {
        val roomId = state.roomId
        // 화면이 열린 채로 방이 만들어지면 바로 등록
        if (roomId > 0 && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            ActiveChatRoomTracker.enter(roomId)
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.onIntent(ChatRoomIntent.ScreenResumed)
                    ActiveChatRoomTracker.enter(roomId)
                }
                Lifecycle.Event.ON_PAUSE -> ActiveChatRoomTracker.leave(roomId)
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            ActiveChatRoomTracker.leave(roomId)
        }
    }

    var mediaViewerState by remember { mutableStateOf(MediaViewerState()) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MediaUtils.MAX_IMAGES_PER_MESSAGE)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onIntent(ChatRoomIntent.AddImages(uris))
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.onIntent(ChatRoomIntent.SetVideo(it)) }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.onIntent(ChatRoomIntent.SetFile(it)) }
    }

    // 검색 중에만 뒤로가기를 직접 처리
    BackHandler(enabled = state.isSearchMode) {
        viewModel.onIntent(ChatRoomIntent.ToggleSearchMode)
    }

    val searchHighlight = remember { Animatable(0f) }
    var searchHighlightId by remember { mutableStateOf<Int?>(null) }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is ChatRoomSideEffect.NavigateBack -> {
                keyboardController?.hide()
                onNavigateBack()
            }
            is ChatRoomSideEffect.ScrollToBottom -> {
                coroutineScope.launch { listState.animateScrollToBottom() }
            }
            is ChatRoomSideEffect.HideKeyboard -> {
                focusManager.clearFocus()
            }
            is ChatRoomSideEffect.ScrollToMessage -> {
                val index = state.messages.indexOfFirst { it.id == sideEffect.messageId }
                if (index >= 0) {
                    coroutineScope.launch {
                        listState.animateScrollToItem(index)
                        searchHighlightId = sideEffect.messageId
                        searchHighlight.snapTo(1f)
                        delay(400)
                        searchHighlight.animateTo(0f, animationSpec = tween(durationMillis = 1200))
                    }
                }
            }
            is ChatRoomSideEffect.ScrollToUnread -> {
                // 첫 안 읽은 메시지를 화면 위쪽에 맞춤
                val index = state.messages.indexOfFirst { it.id == sideEffect.lastReadMessageId } - 1
                if (index >= 0) {
                    coroutineScope.launch {
                        listState.scrollToItem(index)
                        val layoutInfo = listState.layoutInfo
                        val itemSize = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.size ?: return@launch
                        val contentHeight = layoutInfo.viewportSize.height -
                            layoutInfo.beforeContentPadding - layoutInfo.afterContentPadding
                        listState.scrollBy((itemSize - contentHeight).toFloat())  // 화면보다 긴 메시지는 위쪽을 맞춤
                    }
                }
            }
            is ChatRoomSideEffect.NavigateToPostDetail -> {
                focusManager.clearFocus()
                onNavigateToPostDetail(sideEffect.postId)
            }
            is ChatRoomSideEffect.NavigateToProductDetail -> {
                focusManager.clearFocus()
                onNavigateToProductDetail(sideEffect.productId)
            }
            is ChatRoomSideEffect.ShowToast -> {
                Toast.makeText(context, sideEffect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(ChatRoomIntent.SnackbarDismissed) }
    )

    if (state.isSearching) {
        LoadingDialog()
    }

    if (state.showDeleteDialog) {
        // 묶어 보낸 사진은 한 메시지라 함께 삭제
        val photoCount = state.messageToDelete
            ?.takeIf { it.chatMessageType == ChatMessageType.IMAGE }
            ?.mediaAttachments?.size ?: 0
        ConfirmDialog(
            title = if (photoCount > 1) "사진 ${photoCount}장을 모두 삭제하시겠어요?" else "메시지를 삭제하시겠어요?",
            confirmText = "삭제",
            dismissText = "취소",
            confirmTone = PillButtonTone.Destructive,
            onConfirm = { viewModel.onIntent(ChatRoomIntent.ConfirmDeleteMessage) },
            onDismiss = { viewModel.onIntent(ChatRoomIntent.DismissDeleteDialog) }
        )
    }

    if (state.showProfileOptionsSheet) {
        val reportRequester = LocalReportRequester.current
        ProfileOptionBottomSheet(
            isBlocked = state.isBlocked,
            isMuted = state.isMuted,
            onMute = if (state.roomId > 0) ({ viewModel.onIntent(ChatRoomIntent.ToggleMute) }) else null,
            onDismiss = { viewModel.onIntent(ChatRoomIntent.DismissProfileOptions) },
            onReport = {
                state.otherUser?.let { reportRequester(ReportTargetType.USER, it.id) }
            },
            onBlock = {
                if (state.isBlocked) {
                    viewModel.onIntent(ChatRoomIntent.ShowUnblockConfirmDialog)
                } else {
                    viewModel.onIntent(ChatRoomIntent.ShowBlockConfirmDialog)
                }
            }
        )
    }

    state.otherUser?.let { otherUser ->
        if (state.showBlockConfirmDialog) {
            ConfirmDialog(
                profileImageUrl = otherUser.smallAvatarUrl,
                title = "${otherUser.name}님을 차단하시겠어요?",
                message = "차단하면 서로의 포스트와 프로필을 볼 수 없습니다.",
                confirmText = "차단",
                dismissText = "취소",
                confirmTone = PillButtonTone.Destructive,
                onConfirm = { viewModel.onIntent(ChatRoomIntent.ConfirmBlockUser) },
                onDismiss = { viewModel.onIntent(ChatRoomIntent.DismissBlockConfirmDialog) }
            )
        }

        if (state.showUnblockConfirmDialog) {
            ConfirmDialog(
                profileImageUrl = otherUser.smallAvatarUrl,
                title = "${otherUser.name}님의 차단을 해제하시겠어요?",
                message = "차단 해제하면 서로의 포스트와 프로필을 다시 볼 수 있습니다.",
                confirmText = "차단 해제",
                dismissText = "취소",
                onConfirm = { viewModel.onIntent(ChatRoomIntent.ConfirmUnblockUser) },
                onDismiss = { viewModel.onIntent(ChatRoomIntent.DismissUnblockConfirmDialog) }
            )
        }

    }

    ChatRoomScreenContent(
        state = state,
        listState = listState,
        searchHighlightId = searchHighlightId,
        searchHighlightAlpha = { searchHighlight.value },
        searchFocusRequester = searchFocusRequester,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
        onImagePickerClick = {
            imagePickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onVideoPickerClick = {
            videoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
            )
        },
        onFilePickerClick = {
            filePickerLauncher.launch(arrayOf("*/*"))
        },
        onUserClick = {
            state.otherUser?.let {
                focusManager.clearFocus()
                onNavigateToUserProfile(it.id)
            }
        },
        onProductClick = { productId, canAccess ->
            viewModel.onIntent(ChatRoomIntent.ProductLinkClicked(productId, canAccess))
        },
        onPostClick = { postId, canAccess ->
            viewModel.onIntent(ChatRoomIntent.PostLinkClicked(postId, canAccess))
        },
        onImageClick = { items, index ->
            focusManager.clearFocus()
            mediaViewerState = MediaViewerState(
                isVisible = true,
                items = items,
                initialIndex = index
            )
        },
        onVideoClick = { item ->
            focusManager.clearFocus()
            mediaViewerState = MediaViewerState(
                isVisible = true,
                items = listOf(item)
            )
        },
        onFileDownload = { url, fileName ->
            viewModel.onIntent(ChatRoomIntent.DownloadFile(url, fileName))
        }
    )

    MediaViewerOverlay(
        state = mediaViewerState,
        onDismiss = { mediaViewerState = mediaViewerState.copy(isVisible = false) },
        showVideoMoreButton = true
    )
}

@Composable
internal fun ChatRoomScreenContent(
    state: ChatRoomState,
    onIntent: (ChatRoomIntent) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    searchHighlightId: Int? = null,
    searchHighlightAlpha: () -> Float = { 0f },
    searchFocusRequester: FocusRequester = remember { FocusRequester() },
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onImagePickerClick: () -> Unit = {},
    onVideoPickerClick: () -> Unit = {},
    onFilePickerClick: () -> Unit = {},
    onUserClick: () -> Unit = {},
    onProductClick: (Int, Boolean) -> Unit = { _, _ -> },
    onPostClick: (Int, Boolean) -> Unit = { _, _ -> },
    onImageClick: (List<ViewerMediaItem>, Int) -> Unit = { _, _ -> },
    onVideoClick: (ViewerMediaItem) -> Unit = {},
    onFileDownload: (String, String) -> Unit = { _, _ -> }
) {
    val hazeState = remember { HazeState() }
    val backgroundColor = MaterialTheme.colorScheme.surface
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    var topBarHeight by rememberSaveableDp()
    var bottomBarHeight by rememberSaveableDp()

    // 맨 아래에서 200dp 넘게 올라왔을 때만 표시
    val scrollToBottomThresholdPx = with(density) { 200.dp.roundToPx() }
    val showScrollToBottom by remember {
        derivedStateOf {
            // reverseLayout이라 0번이 맨 아래 메시지
            listState.firstVisibleItemIndex > 0 ||
                listState.firstVisibleItemScrollOffset > scrollToBottomThresholdPx
        }
    }

    // 위로 올려 보던 중 도착한 새 메시지
    var newMessageBarData by remember { mutableStateOf<Message?>(null) }
    val latestKey = state.messages.firstOrNull()?.listKey
    val previousLatestKey = remember { mutableStateOf(latestKey) }
    // 새 메시지가 추가되기 전 위치로 판단
    val wasScrolledUp = remember(latestKey) { Snapshot.withoutReadObservation { showScrollToBottom } }
    // 새로 온 메시지에만 등장 효과
    val appearKey = remember(latestKey) {
        val previousKey = Snapshot.withoutReadObservation { previousLatestKey.value }
        val latestMessage = state.messages.firstOrNull()
        latestKey.takeIf {
            previousKey != null && latestKey != previousKey && latestMessage != null &&
                (latestMessage.isFromMe || !wasScrolledUp)
        }
    }

    LaunchedEffect(latestKey) {
        if (latestKey != null && latestKey != previousLatestKey.value) {
            val latestMessage = state.messages.firstOrNull()
            // 스크롤이 중단돼도 남도록 먼저 기록
            val hadPrevious = previousLatestKey.value != null
            previousLatestKey.value = latestKey
            when {
                // 내가 보낸 메시지는 맨 아래로 스크롤
                latestMessage?.isFromMe == true -> listState.animateScrollToBottom()
                // 위로 올려 보는 중이면 새 메시지 바 표시
                latestMessage != null && wasScrolledUp -> newMessageBarData = latestMessage
                // 맨 아래를 보고 있었으면 따라 스크롤
                latestMessage != null && hadPrevious -> listState.animateScrollToBottom()
            }
        }
        previousLatestKey.value = latestKey
    }

    // 맨 아래로 내려오면 새 메시지 바 숨김
    LaunchedEffect(showScrollToBottom) {
        if (!showScrollToBottom) {
            newMessageBarData = null
        }
    }

    val showNewMessageBar = newMessageBarData != null
    val newMessageBarVisible = showNewMessageBar && !state.isBlocked && !state.isBlockedByOther
    val inputBlurExtension by animateDpAsState(
        targetValue = if (newMessageBarVisible) 52.dp else 0.dp,
        label = "input_blur_extension"
    )
    val unreadSeparatorIndex = remember(
        state.messages,
        state.unreadStartMessageId,
        state.entryUnreadCount
    ) {
        findUnreadSeparatorIndex(
            messages = state.messages,
            boundaryMessageId = state.unreadStartMessageId,
            entryUnreadCount = state.entryUnreadCount
        )
    }

    InfiniteScrollTrigger(
        listState = listState,
        isLoading = state.isLoadingMore || state.isEntryLoading,
        hasMore = state.hasMore,
        onLoadMore = { onIntent(ChatRoomIntent.LoadMoreMessages) }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .imePadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) {
            when {
                // 캐시 확인 전에는 빈 화면
                state.entryPhase == EntryPhase.CACHE_CHECKING && state.messages.isEmpty() -> {}

                // 첫 로드 실패
                state.entryPhase == EntryPhase.FAILED && state.messages.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topBarHeight, bottom = bottomBarHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        ListErrorState(
                            title = "메시지를 불러오지 못했습니다",
                            reason = state.error,
                            onRetry = { onIntent(ChatRoomIntent.Retry) }
                        )
                    }
                }

                (state.entryPhase == EntryPhase.LOADING || state.otherUser == null) && state.messages.isEmpty() -> {
                    // 캐시도 없는 첫 진입만 로딩 표시
                    CenteredLoadingIndicator(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topBarHeight, bottom = bottomBarHeight),
                        size = LoadingIndicatorSize.Large
                    )
                }

                // 빈 상태
                state.messages.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topBarHeight, bottom = bottomBarHeight),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ChatRoomProfileHeader(
                            otherUser = state.otherUser,
                            onProfileClick = onUserClick
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Text(
                            text = "메시지를 보내 대화를 시작해보세요",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 32.dp)
                        )
                    }
                }

                // 메시지 목록
                else -> {
                    // 메시지가 적을 때 위쪽에 남는 높이
                    val spacerHeightPx by remember {
                        derivedStateOf {
                            val info = listState.layoutInfo
                            if (info.totalItemsCount == 0) return@derivedStateOf 0
                            val allVisible = info.visibleItemsInfo.size == info.totalItemsCount
                            if (!allVisible) return@derivedStateOf 0
                            val viewportInside = info.viewportSize.height -
                                info.beforeContentPadding - info.afterContentPadding
                            val contentSum = info.visibleItemsInfo
                                .filter { it.key != "spacer" }
                                .sumOf { it.size }
                            (viewportInside - contentSum).coerceAtLeast(0)
                        }
                    }
                    val spacerHeight = with(density) { spacerHeightPx.toDp() }

                    // 메시지가 적으면 위치가 정해질 때까지 숨김
                    var listRevealed by remember { mutableStateOf(state.hasMore) }
                    LaunchedEffect(state.hasMore) {
                        if (state.hasMore) {
                            listRevealed = true
                        } else {
                            var frames = 0
                            while (spacerHeightPx == 0 && frames < 5) {
                                withFrameNanos { }
                                frames++
                            }
                            listRevealed = true
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (listRevealed) 1f else 0f),
                            contentPadding = PaddingValues(
                                top = topBarHeight + 8.dp,
                                bottom = bottomBarHeight + 8.dp
                            ),
                            reverseLayout = true
                        ) {
                            itemsIndexed(
                                items = state.messages,
                                key = { _, message -> message.listKey },
                                contentType = { _, message -> message.chatMessageType }
                            ) { index, message ->
                                MessageListItem(
                                    index = index,
                                    message = message,
                                    state = state,
                                    unreadSeparatorIndex = unreadSeparatorIndex,
                                    highlightProgress = if (message.id == searchHighlightId) searchHighlightAlpha else null,
                                    onIntent = onIntent,
                                    onImageClick = onImageClick,
                                    onVideoClick = onVideoClick,
                                    onProductClick = onProductClick,
                                    onPostClick = onPostClick,
                                    onFileDownload = onFileDownload,
                                    modifier = Modifier.newMessageAppear(
                                        enabled = message.listKey == appearKey,
                                        fromMe = message.isFromMe
                                    )
                                )
                            }

                            if (state.isLoadingMore) {
                                item {
                                    ListLoadMoreIndicator()
                                }
                            }

                            if (!state.hasMore && spacerHeight > 0.dp) {
                                item(key = "spacer") {
                                    Spacer(modifier = Modifier.height(spacerHeight))
                                }
                            }

                            if (!state.hasMore) {
                                item(key = "profile_header") {
                                    ChatRoomProfileHeader(
                                        otherUser = state.otherUser,
                                        onProfileClick = onUserClick
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .blockTouches()
                .onGloballyPositioned { coordinates ->
                    topBarHeight = with(density) { coordinates.size.height.toDp() }
                }
        ) {
            ChatRoomTopBar(
                otherUser = state.otherUser,
                otherUserLoaded = state.otherUserLoaded,
                hazeState = hazeState,
                backgroundColor = backgroundColor,
                onBackClick = {
                    if (state.isSearchMode) {
                        onIntent(ChatRoomIntent.ToggleSearchMode)
                    } else {
                        onIntent(ChatRoomIntent.NavigateBack)
                    }
                },
                onUserClick = onUserClick,
                onSearchClick = { onIntent(ChatRoomIntent.ToggleSearchMode) },
                onMoreClick = {
                    focusManager.clearFocus(force = true)
                    onIntent(ChatRoomIntent.ShowProfileOptions)
                },
                showActions = state.messages.isNotEmpty(),
                isSearchMode = state.isSearchMode,
                searchQuery = state.searchQuery,
                onSearchQueryChange = { onIntent(ChatRoomIntent.SearchQueryChanged(it)) },
                onSearch = { onIntent(ChatRoomIntent.SearchMessages) },
                onClearSearch = { onIntent(ChatRoomIntent.ClearSearch) },
                searchFocusRequester = searchFocusRequester
            )
        }

        // 맨 아래로 버튼
        ScrollToBottomFAB(
            visible = showScrollToBottom && !state.isBlocked && !state.isBlockedByOther && !showNewMessageBar &&
                !state.isSearchMode,
            onClick = {
                coroutineScope.launch {
                    listState.animateScrollToBottom()
                }
            },
            hazeState = hazeState,
            backgroundColor = backgroundColor,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = bottomBarHeight)
        )

        NewMessageBar(
            visible = newMessageBarVisible,
            messageType = newMessageBarData?.chatMessageType ?: ChatMessageType.TEXT,
            messageContent = newMessageBarData?.content,
            onClick = {
                newMessageBarData = null
                coroutineScope.launch {
                    listState.animateScrollToBottom()
                }
            },
            hazeState = hazeState,
            backgroundColor = backgroundColor,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomBarHeight)
                .zIndex(1f)  // 입력 바 블러보다 위에 표시
        )

        DefaultSnackbarHost(
            hostState = snackbarHostState,
            hazeState = hazeState,
            applyWindowInsets = false,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomBarHeight)
                .offset { IntOffset(0, -inputBlurExtension.roundToPx()) }  // 새 메시지 바가 뜨면 그 위로
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .blockTouches()
        ) {
            Box(
                modifier = Modifier
                    .onGloballyPositioned { coordinates ->
                        bottomBarHeight = with(density) { coordinates.size.height.toDp() }
                    }
            ) {
                if (state.isBlocked) {
                    // 내가 차단한 상태
                    BlockedUserOverlay(
                        userName = state.otherUser?.name ?: "",
                        onUnblockClick = { onIntent(ChatRoomIntent.ShowUnblockConfirmDialog) }
                    )
                } else if (state.isBlockedByOther) {
                    // 상대가 나를 차단한 상태
                    BlockedByOtherOverlay()
                } else {
                    MessageInputBar(
                        value = state.messageInput,
                        onValueChange = { onIntent(ChatRoomIntent.MessageInputChanged(it)) },
                        onSendClick = { onIntent(ChatRoomIntent.SendMessage) },
                        hazeState = hazeState,
                        backgroundColor = backgroundColor,
                        blurTopExtension = { inputBlurExtension },
                        isSearchMode = state.isSearchMode,
                        searchResultIndex = state.searchTotalCount -
                            state.searchResults.size + state.currentSearchIndex,
                        searchResultCount = state.searchTotalCount,
                        searchResultDate = state.searchResults.getOrNull(state.currentSearchIndex)?.createdAt,
                        onPreviousResult = { onIntent(ChatRoomIntent.NavigateToPreviousResult) },
                        onNextResult = { onIntent(ChatRoomIntent.NavigateToNextResult) },
                        isAttachmentExpanded = state.isAttachmentExpanded,
                        onAttachmentToggle = { onIntent(ChatRoomIntent.ToggleAttachmentExpanded) },
                        onImageClick = onImagePickerClick,
                        onVideoClick = onVideoPickerClick,
                        onFileClick = onFilePickerClick,
                        selectedImages = state.selectedImages,
                        selectedVideo = state.selectedVideo,
                        selectedFile = state.selectedFile,
                        onRemoveImage = { index -> onIntent(ChatRoomIntent.RemoveImage(index)) },
                        onRemoveVideo = { onIntent(ChatRoomIntent.RemoveVideo) },
                        onRemoveFile = { onIntent(ChatRoomIntent.RemoveFile) },
                        canSend = state.canSend
                    )
                }
            }
        }
    }
}

/** 메시지 한 줄 */
@Composable
private fun MessageListItem(
    index: Int,
    message: Message,
    state: ChatRoomState,
    unreadSeparatorIndex: Int?,
    highlightProgress: (() -> Float)?,
    onIntent: (ChatRoomIntent) -> Unit,
    onImageClick: (List<ViewerMediaItem>, Int) -> Unit,
    onVideoClick: (ViewerMediaItem) -> Unit,
    onProductClick: (Int, Boolean) -> Unit,
    onPostClick: (Int, Boolean) -> Unit,
    onFileDownload: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val messages = state.messages
    val hapticFeedback = LocalHapticFeedback.current

    // 같은 사람이 같은 분에 보낸 마지막 메시지에만 시간 표시
    val showTime = if (message.status != MessageStatus.SENT) {
        false
    } else {
        val nextSent = (index - 1 downTo 0).asSequence()
            .map { messages[it] }
            .firstOrNull { it.status == MessageStatus.SENT }
        nextSent == null ||
            message.sender.id != nextSent.sender.id ||
            !message.createdAt.isSameMinute(nextSent.createdAt)
    }

    // 날짜가 바뀌면 구분선 표시
    val showDateSeparator = index == messages.lastIndex ||
        !message.createdAt.isSameDay(messages[index + 1].createdAt)

    val searchHighlightColor = MaterialTheme.colorScheme.primary
    val searchQueryForHighlight = if (state.isSearchMode &&
        state.searchResults.any { it.id == message.id }) {
        state.searchQuery
    } else ""

    Column(modifier = modifier) {
        if (showDateSeparator) {
            DateSeparator(timestamp = message.createdAt)
        }

        if (index == unreadSeparatorIndex) {
            UnreadSeparator()
        }

        val fileUrl = message.mediaAttachments?.firstOrNull() ?: ""
        val downloadProgress = state.downloadingFiles[fileUrl]
        val isDownloading = downloadProgress != null

        MessageBubble(
            message = message,
            modifier = if (highlightProgress != null) {
                Modifier.drawBehind {
                    val alpha = highlightProgress() * 0.08f
                    if (alpha > 0f) drawRect(searchHighlightColor.copy(alpha = alpha))
                }
            } else {
                Modifier
            },
            showTime = showTime,
            searchQuery = searchQueryForHighlight,
            isCurrentSearchMatch = searchQueryForHighlight.isNotEmpty() &&
                state.searchResults.getOrNull(state.currentSearchIndex)?.id == message.id,
            isDownloading = isDownloading,
            downloadProgress = downloadProgress ?: 0f,
            onLongClick = {
                if (message.isFromMe && message.status == MessageStatus.SENT) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    onIntent(ChatRoomIntent.ShowDeleteDialog(message))
                }
            },
            onImageClick = onImageClick,
            onVideoClick = onVideoClick,
            onProductClick = onProductClick,
            onPostClick = onPostClick,
            onLockedInfo = { onIntent(ChatRoomIntent.ShowLockedInfo(it)) },
            onFileClick = onFileDownload,
            onRetryFailed = {
                message.clientTempId?.let {
                    onIntent(ChatRoomIntent.RetryFailedMessage(it))
                }
            },
            onCancelFailed = {
                message.clientTempId?.let {
                    onIntent(ChatRoomIntent.CancelFailedMessage(it))
                }
            },
            onFileDownloadCancel = { onIntent(ChatRoomIntent.CancelFileDownload(fileUrl)) }
        )
    }
}

/** 새 말풍선 등장 효과 */
@Composable
private fun Modifier.newMessageAppear(enabled: Boolean, fromMe: Boolean): Modifier {
    // 스크롤로 돌아와도 한 번만
    var played by rememberSaveable { mutableStateOf(!enabled) }
    val needsLayer = remember { !played }
    if (!needsLayer) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (!played) {
            played = true
            progress.animateTo(1f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
        }
    }
    return graphicsLayer {
        val value = progress.value
        alpha = value
        scaleX = 0.8f + 0.2f * value
        scaleY = 0.8f + 0.2f * value
        transformOrigin = TransformOrigin(if (fromMe) 1f else 0f, 1f)
    }
}

/** 전송 전후로 같은 key */
private val Message.listKey: String
    get() = clientTempId ?: "id_$id"

// animateScrollToItem은 평균 높이로 추정해 중간에 멈춤
private suspend fun LazyListState.animateScrollToBottom() {
    val info = layoutInfo
    val start = info.visibleItemsInfo.firstOrNull()
    if (start == null || info.visibleItemsInfo.any { it.index == 0 }) {
        animateScrollToItem(0)
        return
    }
    val viewport = info.viewportSize.height - info.beforeContentPadding - info.afterContentPadding
    scrollToItem(0)
    // 가까우면 그대로, 멀면 한 화면 위에서부터 스크롤
    val startAtBottom = layoutInfo.visibleItemsInfo.firstOrNull { it.key == start.key }
    val distance = startAtBottom?.let { it.offset - start.offset } ?: viewport
    val moved = scrollBy(distance.toFloat())  // reverseLayout이라 양수 = 위로
    animateScrollBy(-moved)
    scrollToItem(0)  // 스크롤 중 높이가 바뀐 만큼 다시 맞춤
}

private fun findUnreadSeparatorIndex(
    messages: List<Message>,
    boundaryMessageId: Int?,
    entryUnreadCount: Int
): Int? {
    if (boundaryMessageId == null || entryUnreadCount <= 0) return null

    val boundaryIndex = messages.indexOfFirst { it.id == boundaryMessageId }
    if (boundaryIndex <= 0) return null

    return boundaryIndex - 1
}
