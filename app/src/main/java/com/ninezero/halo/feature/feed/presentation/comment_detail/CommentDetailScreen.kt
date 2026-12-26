package com.ninezero.halo.feature.feed.presentation.comment_detail

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.core.deeplink.DeepLinks
import com.ninezero.halo.core.model.ReportTargetType
import com.ninezero.halo.core.ui.components.bottomsheet.CommentOptionBottomSheet
import com.ninezero.halo.core.ui.components.bottomsheet.PostOptionBottomSheet
import com.ninezero.halo.core.ui.components.button.PillButtonTone
import com.ninezero.halo.core.ui.components.comment.CommentItem
import com.ninezero.halo.core.ui.components.comment.CommentItemSkeleton
import com.ninezero.halo.core.ui.components.dialog.AlertDialog
import com.ninezero.halo.core.ui.components.dialog.ConfirmDialog
import com.ninezero.halo.core.ui.components.layout.HazeScreenHeader
import com.ninezero.halo.core.ui.components.layout.rememberSaveableDp
import com.ninezero.halo.core.ui.components.list.HaloPullToRefreshBox
import com.ninezero.halo.core.ui.components.list.InfiniteScrollTrigger
import com.ninezero.halo.core.ui.components.media.PreloadNextVideos
import com.ninezero.halo.core.ui.components.media.rememberAutoplayTarget
import com.ninezero.halo.core.ui.components.modifiers.LocalActiveViewerMediaKey
import com.ninezero.halo.core.ui.components.modifiers.LocalMediaSharedTransitionScope
import com.ninezero.halo.core.ui.components.popup.ProfilePopupData
import com.ninezero.halo.core.ui.components.popup.ProfilePopupHost
import com.ninezero.halo.core.ui.components.popup.ProfilePopupHostState
import com.ninezero.halo.core.ui.components.popup.SortPopupMenu
import com.ninezero.halo.core.ui.components.popup.rememberProfilePopupHostState
import com.ninezero.halo.core.ui.components.post.LocalReportRequester
import com.ninezero.halo.core.ui.components.post.LocalSubscribeRequester
import com.ninezero.halo.core.ui.components.section.HaloDivider
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.LocalSnackbarRelay
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.ui.components.snackbar.showOrToast
import com.ninezero.halo.core.ui.components.viewer.LocalViewerOverlayHostState
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.ui.components.viewer.ViewerOverlayHost
import com.ninezero.halo.core.ui.components.viewer.rememberViewerOverlayHostState
import com.ninezero.halo.feature.feed.domain.model.Comment
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.feed.domain.model.PostContextType
import com.ninezero.halo.feature.feed.presentation.CommentSortType
import com.ninezero.halo.feature.feed.presentation.comment_detail.components.ParentCommentItem
import com.ninezero.halo.feature.feed.presentation.comment_detail.components.ParentCommentSection
import com.ninezero.halo.feature.feed.presentation.comment_detail.components.PostPreviewSection
import com.ninezero.halo.feature.feed.presentation.components.CommentInputBar
import com.ninezero.halo.feature.feed.presentation.components.ReplyCurveContainer
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import kotlin.math.abs

@Composable
fun CommentDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToUserProfile: (Int) -> Unit,
    onNavigateToCommentDetail: (Int) -> Unit,
    onNavigateToPost: (Int) -> Unit,
    onNavigateToEditPost: (Int) -> Unit,
    onNavigateToReply: (Int, Int) -> Unit,
    viewModel: CommentDetailViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val viewerHostState = rememberViewerOverlayHostState()
    val keyboardController = LocalSoftwareKeyboardController.current

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is CommentDetailSideEffect.NavigateBack -> {
                keyboardController?.hide()
                onNavigateBack()
            }

            is CommentDetailSideEffect.NavigateToUserProfile -> onNavigateToUserProfile(sideEffect.userId)
            is CommentDetailSideEffect.NavigateToCommentDetail -> onNavigateToCommentDetail(
                sideEffect.commentId
            )

            is CommentDetailSideEffect.NavigateToPost -> onNavigateToPost(sideEffect.postId)
            is CommentDetailSideEffect.NavigateToEditPost -> onNavigateToEditPost(sideEffect.postId)

            is CommentDetailSideEffect.NavigateToReply -> onNavigateToReply(
                sideEffect.postId,
                sideEffect.parentCommentId
            )
        }
    }

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalViewerOverlayHostState provides viewerHostState,
            LocalMediaSharedTransitionScope provides this@SharedTransitionLayout,
            LocalActiveViewerMediaKey provides viewerHostState.activeMediaKey
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                CommentDetailScreenContent(
                    state = state,
                    snackbarHostState = snackbarHostState,
                    onNavigateBack = { viewModel.onIntent(CommentDetailIntent.NavigateBack) },
                    onNavigateToReply = { viewModel.onIntent(CommentDetailIntent.NavigateToReply) },
                    onShowMediaViewer = { items, index ->
                        viewerHostState.showMediaViewer(items, index)
                    },
                    onIntent = viewModel::onIntent
                )

                ViewerOverlayHost(
                    state = viewerHostState,
                    sharedTransitionScope = this@SharedTransitionLayout
                )
            }
        }
    }
}

@Composable
internal fun CommentDetailScreenContent(
    state: CommentDetailState,
    onNavigateBack: () -> Unit,
    onIntent: (CommentDetailIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onNavigateToReply: () -> Unit,
    onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit = { _, _ -> }
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val hazeState = remember { HazeState() }
    // 누른 댓글부터 보이게 상위 댓글 수만큼 건너뜀
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 1 + state.parentChain.size)
    val density = LocalDensity.current
    var headerHeight by rememberSaveableDp()
    // 스낵바를 입력창 위에 띄우기 위한 높이
    var inputBarHeight by remember { mutableStateOf(0.dp) }

    // 가운데 동영상 하나만 자동재생
    val orderedVideoUrls =
        remember(state.parentChain, state.parentComment, state.pendingReplies, state.replies) {
            buildList<Pair<Any, String>> {
                state.parentChain.forEach { p ->
                    p.mediaAttachments.firstOrNull { it.type == MediaType.VIDEO }
                        ?.let { add("parent_${p.id}" to it.url) }
                }
                state.parentComment?.mediaAttachments?.firstOrNull { it.type == MediaType.VIDEO }
                    ?.let { add("tapped_parent" to it.url) }
                state.pendingReplies.forEach { r ->
                    r.mediaAttachments.firstOrNull { it.type == MediaType.VIDEO }
                        ?.let { add((r.pendingId ?: r.id.toLong()) to it.url) }
                }
                state.replies.forEach { r ->
                    val url = r.mediaAttachments.firstOrNull { it.type == MediaType.VIDEO }?.url
                        ?: r.firstReply?.mediaAttachments?.firstOrNull { it.type == MediaType.VIDEO }?.url
                    url?.let { add("reply_${r.id}" to it) }
                }
            }
        }
    val videoItemKeys = remember(orderedVideoUrls) { orderedVideoUrls.mapTo(HashSet()) { it.first } }
    val activeVideoItemKey by rememberAutoplayTarget(listState) { item -> item.key.takeIf { it in videoItemKeys } }
    PreloadNextVideos(activeVideoItemKey, orderedVideoUrls)

    // 답글을 쓸 수 없는 이유, 입력창 대신 표시
    val parentComment = state.parentComment
    val replyDisabledText = when {
        state.post?.isBlocked == true || state.unavailablePost != null -> "볼 수 없는 포스트에는 답글을 남길 수 없습니다"
        state.post?.isBlinded == true -> "블라인드된 포스트에는 답글을 남길 수 없습니다"
        parentComment?.isBlinded == true -> "블라인드된 댓글에는 답글을 남길 수 없습니다"
        parentComment?.isDeleted == true -> "삭제된 댓글에는 답글을 남길 수 없습니다"
        parentComment?.isBlocked == true -> "차단된 사용자의 댓글에는 답글을 남길 수 없습니다"
        else -> null
    }

    // 잠금 글: 비밀글은 스낵바, 멤버십 글은 구독 시트
    val context = LocalContext.current
    val snackbarRelay = LocalSnackbarRelay.current
    val subscribeRequester = LocalSubscribeRequester.current
    val onReplyComposeClick: () -> Unit = {
        val restrictedPost = state.post?.takeIf { it.isRestricted }
        when {
            replyDisabledText != null -> Unit
            restrictedPost == null -> onNavigateToReply()
            restrictedPost.isSecret -> snackbarRelay.showOrToast(context, "크리에이터만 댓글을 남길 수 있습니다")
            else -> subscribeRequester(
                restrictedPost.author.id,
                restrictedPost.author.name
            )
        }
    }

    var hasAnchoredToParent by rememberSaveable { mutableStateOf(false) }
    var anchorBottomFiller by rememberSaveable { mutableFloatStateOf(0f) }
    LaunchedEffect(
        state.isParentLoading,
        state.parentComment,
        state.isPostLoading,
        state.isRepliesLoading,
        state.replies.size,
        state.parentChain.size
    ) {
        if (
            !hasAnchoredToParent &&
            !state.isParentLoading &&
            state.parentComment != null &&
            !state.isPostLoading &&
            !state.isRepliesLoading
        ) {
            // 누른 댓글은 이미 맨 위에 있으므로 여백만 정리
            withFrameNanos { }  // 배치가 끝나도록 한 프레임 대기

            // 답글이 충분하면 아래 여백 제거
            val info = listState.layoutInfo
            val fillerItem =
                info.visibleItemsInfo.firstOrNull { it.index == info.totalItemsCount - 1 }
            val requiredFillerPx = if (fillerItem != null) {
                (info.viewportEndOffset - fillerItem.offset).coerceAtLeast(0)
            } else {
                0
            }
            anchorBottomFiller = with(density) { requiredFillerPx.toDp().value }

            hasAnchoredToParent = true
        }
    }

    // 알림 진입 하이라이트
    val anchorHighlight = rememberAnchorHighlight(state.highlightAnchor, hasAnchoredToParent)

    // 답글 알림으로 들어온 경우 강조
    val replyHighlight = rememberReplyHighlight(state, listState, hasAnchoredToParent)

    val profilePopupState = rememberProfilePopupHostState()

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { onIntent(CommentDetailIntent.SnackbarDismissed) }
    )

    HaloPullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { onIntent(CommentDetailIntent.RefreshReplies) },
        snackbarHostState = snackbarHostState,
        hazeState = hazeState,
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        indicatorPadding = PaddingValues(top = headerHeight)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                // 헤더 높이를 재기 전 한 프레임은 숨김
                .graphicsLayer { alpha = if (headerHeight > 0.dp) 1f else 0f }
                .hazeSource(hazeState)
                .imePadding(),
            // 아이템으로 여백을 두면 위쪽이 로드될 때 누른 댓글이 밀려남
            contentPadding = PaddingValues(top = headerHeight + 8.dp)
        ) {
            // 원본 포스트, 높이가 0이면 누른 댓글이 밀려남
            item {
                PostPreviewItem(state = state, profilePopupState = profilePopupState, onIntent = onIntent)
            }

            // 조상 체인
            items(
                items = state.parentChain,
                key = { "parent_${it.id}" }
            ) { parent ->
                ParentCommentItem(
                    isPostAuthorReply = parent.parentCommentId != null && parent.author.id == state.post?.author?.id,
                    comment = parent,
                    onProfileClick = { offset ->
                        if (state.myUserId == parent.author.id) {
                            onIntent(CommentDetailIntent.NavigateToUserProfile(parent.author.id))
                        } else {
                            profilePopupState.show(parent.author.id, offset)
                        }
                    },
                    onMentionClick = { onIntent(CommentDetailIntent.NavigateToUserProfile(it)) },
                    onCommentClick = {
                        onIntent(CommentDetailIntent.NavigateToCommentDetail(parent.id))
                    },
                    onMoreClick = {
                        onIntent(CommentDetailIntent.ShowCommentOptions(parent))
                    },
                    onLikeClick = {
                        if (parent.isLiked) onIntent(CommentDetailIntent.UnlikeReply(parent.id))
                        else onIntent(CommentDetailIntent.LikeReply(parent.id))
                    },
                    onMediaClick = onShowMediaViewer,
                    isVideoPlaying = activeVideoItemKey == "parent_${parent.id}"
                )
            }

            // 부모 댓글
            item(key = "tapped_parent") {
                TappedParentComment(
                    isLoading = state.isParentLoading,
                    comment = state.parentComment,
                    postAuthorId = state.post?.author?.id,
                    myUserId = state.myUserId,
                    connectTop = state.parentChain.isNotEmpty(),
                    isVideoPlaying = activeVideoItemKey == "tapped_parent",
                    highlightProgress = { anchorHighlight.value },
                    profilePopupState = profilePopupState,
                    onIntent = onIntent,
                    onReplyComposeClick = onReplyComposeClick,
                    onShowMediaViewer = onShowMediaViewer
                )
            }

            // 답글
            val hasReplies = state.pendingReplies.isNotEmpty() || state.replies.isNotEmpty()

            if (hasReplies || state.isRepliesLoading) {
                // 구분선
                item {
                    HaloDivider()
                }

                if (hasReplies || state.isChangingSort) {
                    // 정렬 드롭다운
                    item {
                        SortPopupMenu(
                            hazeState = hazeState,
                            options = CommentSortType.entries,
                            currentSort = state.repliesSortBy,
                            label = { it.displayName },
                            onSortChange = { onIntent(CommentDetailIntent.ChangeSortType(it)) }
                        )
                    }

                    // 구분선
                    item {
                        HaloDivider()
                    }
                }
            }

            // 답글 로딩
            if (state.isRepliesLoading && !hasReplies) {
                items(3) {
                    CommentItemSkeleton(
                        modifier = Modifier.padding(top = 12.dp),
                        showLine = false
                    )
                }
            }

            // 업로드 중인 답글
            itemsIndexed(
                items = state.pendingReplies,
                key = { _, reply -> reply.pendingId ?: reply.id.toLong() }
            ) { index, reply ->
                Column {
                    if (index > 0 || state.replies.isNotEmpty()) {
                        HaloDivider()
                    }

                    CommentItem(
                        postAuthorId = state.post?.author?.id,
                        comment = reply,
                        onProfileClick = { _, _ -> },
                        onMentionClick = {},
                        onLikeClick = {},
                        onReplyClick = {},
                        onMoreClick = {},
                        modifier = Modifier.padding(top = 12.dp),
                        isUploading = true,
                        onMediaClick = onShowMediaViewer,
                        isVideoPlaying = activeVideoItemKey == (reply.pendingId
                            ?: reply.id.toLong())
                    )
                }
            }

            // 답글 목록
            itemsIndexed(
                items = state.replies,
                key = { _, reply -> "reply_${reply.id}" }
            ) { replyIndex, reply ->
                ReplyListItem(
                    reply = reply,
                    postAuthorId = state.post?.author?.id,
                    showTopDivider = replyIndex > 0 || state.pendingReplies.isNotEmpty(),
                    isVideoPlaying = activeVideoItemKey == "reply_${reply.id}",
                    highlightProgress = if (reply.id == state.highlightReplyId) {
                        { replyHighlight.value }
                    } else {
                        null
                    },
                    onIntent = onIntent,
                    onShowMediaViewer = onShowMediaViewer
                )
            }

            // 구분선
            if (hasReplies) {
                item {
                    HaloDivider()
                }
            }

            // 추가 로딩
            if (state.isRepliesLoading && hasReplies) {
                items(2) {
                    CommentItemSkeleton(
                        modifier = Modifier.padding(top = 12.dp),
                        showLine = false
                    )
                }
            }

            // 답글이 없는 경우
            if (!state.isRepliesLoading && !hasReplies && state.parentComment != null) {
                item {
                    HaloDivider()
                }
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "첫 번째 답글을 남겨보세요",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 하단 여백
            item {
                Spacer(modifier = Modifier.navigationBarsPadding().height(80.dp))
            }

            // 누른 댓글을 맨 위에 두기 위한 여백
            item {
                Spacer(
                    modifier = if (hasAnchoredToParent) {
                        Modifier.height(anchorBottomFiller.dp)
                    } else {
                        Modifier.fillParentMaxHeight()
                    }
                )
            }
        }

        InfiniteScrollTrigger(
            listState = listState,
            isLoading = state.isRepliesLoading,
            hasMore = state.hasMoreReplies,
            onLoadMore = { onIntent(CommentDetailIntent.LoadMoreReplies) }
        )

        HazeScreenHeader(
            title = "답글 달기",
            hazeState = hazeState,
            backgroundColor = backgroundColor,
            onNavigateBack = onNavigateBack,
            onHeightMeasured = { headerHeight = it }
        )

        // 답글 입력창
        val isFirstLoading = state.isRepliesLoading && state.replies.isEmpty() && !state.isChangingSort
        if (!isFirstLoading && state.repliesError == null && state.parentComment != null) {
            CommentInputBar(
                targetAuthorName = state.parentComment.author.name,
                replyTo = null,
                hazeState = hazeState,
                onInputClick = onReplyComposeClick,
                onCancelReply = {},
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onGloballyPositioned { coordinates ->
                        inputBarHeight = with(density) { coordinates.size.height.toDp() }
                    },
                actionText = "답글",
                disabledText = replyDisabledText
            )
        }

        DefaultSnackbarHost(
            hostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = inputBarHeight),
            applyWindowInsets = inputBarHeight <= 0.dp
        )
    }

    CommentDetailSheets(state = state, onIntent = onIntent)

    ProfilePopupHost(
        state = profilePopupState,
        hazeState = hazeState,
        resolveAuthor = { authorId ->
            val author = state.post?.author?.takeIf { it.id == authorId }
                ?: state.parentChain.find { it.author.id == authorId }?.author
                ?: state.parentComment?.author?.takeIf { it.id == authorId }
                ?: state.replies.find { it.author.id == authorId }?.author
                ?: state.replies.mapNotNull { it.firstReply }
                    .find { it.author.id == authorId }?.author
            author?.let { ProfilePopupData(it.id, it.isFollowing) }
        },
        onNavigateToProfile = { onIntent(CommentDetailIntent.NavigateToUserProfile(it)) },
        onFollow = { onIntent(CommentDetailIntent.FollowAuthor(it)) },
        onUnfollow = { onIntent(CommentDetailIntent.UnfollowAuthor(it)) }
    )
}

/** 원본 포스트 미리보기, 로딩 중에도 1dp 유지 */
@Composable
private fun PostPreviewItem(
    state: CommentDetailState,
    profilePopupState: ProfilePopupHostState,
    onIntent: (CommentDetailIntent) -> Unit
) {
    Box(modifier = Modifier.heightIn(min = 1.dp)) {
        PostPreviewSection(
            post = state.post,
            unavailableReason = state.unavailablePost,
            onPostClick = { onIntent(CommentDetailIntent.NavigateToPost) },
            onProfileClick = { offset ->
                state.post?.author?.let { author ->
                    if (state.myUserId == author.id) {
                        onIntent(CommentDetailIntent.NavigateToUserProfile(author.id))
                    } else {
                        profilePopupState.show(author.id, offset)
                    }
                }
            },
            onLikeClick = {
                state.post?.let { post ->
                    if (post.isLiked) {
                        onIntent(CommentDetailIntent.UnlikePost)
                    } else {
                        onIntent(CommentDetailIntent.LikePost)
                    }
                }
            },
            onCommentClick = { onIntent(CommentDetailIntent.NavigateToPost) },
            onMoreClick = {
                onIntent(CommentDetailIntent.ShowPostOptions)
            }
        )
    }
}

/** 알림으로 들어오면 누른 댓글을 잠깐 강조, 0~1 */
@Composable
private fun rememberAnchorHighlight(
    highlightAnchor: Boolean,
    hasAnchoredToParent: Boolean
): Animatable<Float, AnimationVector1D> {
    var anchorHighlightPlayed by rememberSaveable { mutableStateOf(false) }
    val anchorHighlight = remember { Animatable(0f) }
    LaunchedEffect(hasAnchoredToParent) {
        if (highlightAnchor && hasAnchoredToParent && !anchorHighlightPlayed) {
            anchorHighlightPlayed = true
            anchorHighlight.snapTo(1f)
            delay(400)
            anchorHighlight.animateTo(0f, animationSpec = tween(durationMillis = 1200))
        }
    }
    return anchorHighlight
}

/** 알림의 답글로 스크롤한 뒤 잠깐 강조, 0~1 */
@Composable
private fun rememberReplyHighlight(
    state: CommentDetailState,
    listState: LazyListState,
    hasAnchoredToParent: Boolean
): Animatable<Float, AnimationVector1D> {
    var replyHighlightPlayed by rememberSaveable { mutableStateOf(false) }
    val replyHighlight = remember { Animatable(0f) }
    var replyHighlightItemIndex by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(hasAnchoredToParent, state.replies, state.pendingReplies.size) {
        val targetId = state.highlightReplyId ?: return@LaunchedEffect
        if (replyHighlightPlayed || !hasAnchoredToParent) return@LaunchedEffect
        val replyIndex = state.replies.indexOfFirst { it.id == targetId }
        if (replyIndex < 0) return@LaunchedEffect
        replyHighlightPlayed = true

        // 원글·상위 댓글·누른 댓글·구분선 3개·업로드 중인 답글 다음
        replyHighlightItemIndex =
            5 + state.parentChain.size + state.pendingReplies.size + replyIndex
    }
    LaunchedEffect(replyHighlightItemIndex) {
        val itemIndex = replyHighlightItemIndex ?: return@LaunchedEffect
        listState.animateScrollToItem(itemIndex)
        // 위치가 멈출 때까지 다시 맞춤
        var stableFrames = 0
        var attempts = 0
        while (attempts < 10 && stableFrames < 2) {
            val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == itemIndex }
            if (item != null && abs(item.offset) <= 2) {
                stableFrames++
            } else {
                listState.scrollToItem(itemIndex)
                stableFrames = 0
            }
            withFrameNanos { }
            attempts++
        }
        replyHighlight.snapTo(1f)
        delay(400)
        replyHighlight.animateTo(0f, animationSpec = tween(durationMillis = 1200))
    }
    return replyHighlight
}

/** 누른 댓글, 알림으로 들어오면 잠깐 강조 */
@Composable
private fun TappedParentComment(
    isLoading: Boolean,
    comment: Comment?,
    postAuthorId: Int?,
    myUserId: Int?,
    connectTop: Boolean,
    isVideoPlaying: Boolean,
    highlightProgress: () -> Float,
    profilePopupState: ProfilePopupHostState,
    onIntent: (CommentDetailIntent) -> Unit,
    onReplyComposeClick: () -> Unit,
    onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit
) {
    if (isLoading) {
        CommentItemSkeleton(
            modifier = Modifier.padding(horizontal = 8.dp),
            showLine = false
        )
    } else {
        comment?.let { comment ->
            val highlightColor = MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val alpha = highlightProgress() * 0.08f
                        if (alpha > 0f) drawRect(highlightColor.copy(alpha = alpha))
                    }
            ) {
                ParentCommentSection(
                    isPostAuthorReply = comment.parentCommentId != null && comment.author.id == postAuthorId,
                    comment = comment,
                    onProfileClick = { offset ->
                        if (myUserId == comment.author.id) {
                            onIntent(CommentDetailIntent.NavigateToUserProfile(comment.author.id))
                        } else {
                            profilePopupState.show(comment.author.id, offset)
                        }
                    },
                    onMentionClick = { onIntent(CommentDetailIntent.NavigateToUserProfile(it)) },
                    onLikeClick = {
                        if (comment.isLiked) {
                            onIntent(CommentDetailIntent.UnlikeParentComment)
                        } else {
                            onIntent(CommentDetailIntent.LikeParentComment)
                        }
                    },
                    onCommentClick = onReplyComposeClick,
                    onMoreClick = {
                        onIntent(
                            CommentDetailIntent.ShowCommentOptions(
                                comment
                            )
                        )
                    },
                    onMediaClick = onShowMediaViewer,
                    isVideoPlaying = isVideoPlaying,
                    connectTop = connectTop
                )
            }
        }
    }
}

/** 답글 한 줄, 첫 답글이 있으면 곡선으로 연결 */
@Composable
private fun ReplyListItem(
    reply: Comment,
    postAuthorId: Int?,
    showTopDivider: Boolean,
    isVideoPlaying: Boolean,
    highlightProgress: (() -> Float)?,  // 알림으로 들어온 답글만
    onIntent: (CommentDetailIntent) -> Unit,
    onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit
) {
    val replyHighlightColor = MaterialTheme.colorScheme.primary
    Column(
        modifier = if (highlightProgress != null) {
            Modifier.drawBehind {
                val alpha = highlightProgress() * 0.08f
                if (alpha > 0f) drawRect(replyHighlightColor.copy(alpha = alpha))
            }
        } else {
            Modifier
        }
    ) {
        // 답글 사이 구분선
        if (showTopDivider) {
            HaloDivider()
        }

        if (reply.firstReply != null) {
            val threadLineColor =
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            val threadLineWidth = 1.5.dp
            val threadAvatarSize = 32.dp
            val threadReplyAvatarSize = 24.dp
            val threadParentLineX = 8.dp + threadAvatarSize / 2
            val threadCurveTopLead = 12.dp

            // 부모 답글
            CommentItem(
                postAuthorId = postAuthorId,
                comment = reply,
                onProfileClick = { userId, _ ->
                    onIntent(CommentDetailIntent.NavigateToUserProfile(userId))
                },
                onMentionClick = { onIntent(CommentDetailIntent.NavigateToUserProfile(it)) },
                onLikeClick = {
                    if (reply.isLiked) onIntent(CommentDetailIntent.UnlikeReply(it))
                    else onIntent(CommentDetailIntent.LikeReply(it))
                },
                onReplyClick = {
                    onIntent(CommentDetailIntent.NavigateToCommentDetail(it))
                },
                onCommentClick = {
                    onIntent(CommentDetailIntent.NavigateToCommentDetail(it))
                },
                onMoreClick = {
                    onIntent(CommentDetailIntent.ShowCommentOptions(reply))
                },
                modifier = Modifier.padding(top = 12.dp),
                showLine = true,
                lineBottomSpacing = 0.dp,
                onMediaClick = onShowMediaViewer,
                isVideoPlaying = isVideoPlaying
            )

            // 첫 답글
            ReplyCurveContainer(
                parentLineX = threadParentLineX,
                curveEndX = threadParentLineX + 18.dp,
                avatarCenterY = threadCurveTopLead + threadReplyAvatarSize / 2,
                topLead = threadCurveTopLead,
                lineColor = threadLineColor,
                lineWidth = threadLineWidth
            ) {
                CommentItem(
                    postAuthorId = postAuthorId,
                    comment = reply.firstReply,
                    onProfileClick = { userId, _ ->
                        onIntent(CommentDetailIntent.NavigateToUserProfile(userId))
                    },
                    onMentionClick = { onIntent(CommentDetailIntent.NavigateToUserProfile(it)) },
                    onLikeClick = {
                        if (reply.firstReply.isLiked) {
                            onIntent(CommentDetailIntent.UnlikeReply(it))
                        } else {
                            onIntent(CommentDetailIntent.LikeReply(it))
                        }
                    },
                    onReplyClick = {
                        onIntent(CommentDetailIntent.NavigateToCommentDetail(it))
                    },
                    onCommentClick = {
                        onIntent(CommentDetailIntent.NavigateToCommentDetail(it))
                    },
                    onMoreClick = {
                        onIntent(CommentDetailIntent.ShowCommentOptions(reply.firstReply))
                    },
                    indentStart = threadAvatarSize + 12.dp,
                    avatarSize = threadReplyAvatarSize,
                    onMediaClick = onShowMediaViewer,
                    isVideoPlaying = isVideoPlaying
                )
            }
        } else {
            CommentItem(
                postAuthorId = postAuthorId,
                comment = reply,
                onProfileClick = { userId, _ ->
                    onIntent(CommentDetailIntent.NavigateToUserProfile(userId))
                },
                onMentionClick = { onIntent(CommentDetailIntent.NavigateToUserProfile(it)) },
                onLikeClick = {
                    if (reply.isLiked) {
                        onIntent(CommentDetailIntent.UnlikeReply(it))
                    } else {
                        onIntent(CommentDetailIntent.LikeReply(it))
                    }
                },
                onReplyClick = {
                    onIntent(CommentDetailIntent.NavigateToCommentDetail(it))
                },
                onCommentClick = {
                    onIntent(CommentDetailIntent.NavigateToCommentDetail(it))
                },
                onMoreClick = {
                    onIntent(CommentDetailIntent.ShowCommentOptions(reply))
                },
                modifier = Modifier.padding(top = 12.dp),
                onMediaClick = onShowMediaViewer,
                isVideoPlaying = isVideoPlaying
            )
        }
    }
}

/** 댓글·포스트 옵션 시트와 차단 확인 */
@Composable
private fun CommentDetailSheets(
    state: CommentDetailState,
    onIntent: (CommentDetailIntent) -> Unit
) {
    if (state.showCommentOptionsSheet && state.selectedComment != null) {
        val reportRequester = LocalReportRequester.current
        CommentOptionBottomSheet(
            isOwnComment = state.selectedComment.author.id == state.myUserId,
            isBookmarked = state.selectedComment.isBookmarked,
            onDismiss = { onIntent(CommentDetailIntent.DismissCommentOptions) },
            onDelete = { onIntent(CommentDetailIntent.DeleteComment) },
            onBookmark = { onIntent(CommentDetailIntent.BookmarkComment) },
            onBlock = { onIntent(CommentDetailIntent.BlockCommentAuthor) },
            onReport = { reportRequester(ReportTargetType.COMMENT, state.selectedComment.id) }
        )
    }

    if (state.showPostOptionsSheet && state.post != null) {
        val reportRequester = LocalReportRequester.current
        PostOptionBottomSheet(
            isOwnPost = state.post.author.id == state.myUserId,
            isBookmarked = state.post.isBookmarked,
            copyLink = state.post.takeUnless { it.isSecret }?.let { DeepLinks.postLink(it.id) },
            onDismiss = { onIntent(CommentDetailIntent.DismissPostOptions) },
            onEdit = { onIntent(CommentDetailIntent.EditPost) },
            onDelete = { onIntent(CommentDetailIntent.DeletePost) },
            onBookmark = { onIntent(CommentDetailIntent.BookmarkPost) },
            onNotInterested = null,
            onBlock = { onIntent(CommentDetailIntent.BlockPostAuthor) },
            onReport = { reportRequester(ReportTargetType.POST, state.post.id) },
            canPin = state.post.author.id == state.myUserId && state.isCurrentUserCreator &&
                state.post.contextType == PostContextType.CREATOR_FEED,
            isPinned = state.post.isPinned,
            onPin = { onIntent(CommentDetailIntent.PinPost) }
        )
    }

    if (state.showBlockConfirmDialog && state.blockTargetUser != null) {
        ConfirmDialog(
            profileImageUrl = state.blockTargetUser.avatarUrl,
            title = "${state.blockTargetUser.displayName}님을 차단하시겠어요?",
            confirmText = "차단",
            dismissText = "취소",
            confirmTone = PillButtonTone.Destructive,
            onConfirm = { onIntent(CommentDetailIntent.ConfirmBlockUser) },
            onDismiss = { onIntent(CommentDetailIntent.DismissBlockConfirmDialog) }
        )
    }

    if (state.showBlockCompletedDialog && state.blockTargetUser != null) {
        AlertDialog(
            title = "${state.blockTargetUser.displayName}님이 차단되었습니다",
            onDismiss = { onIntent(CommentDetailIntent.DismissBlockCompletedDialog) }
        )
    }
}
