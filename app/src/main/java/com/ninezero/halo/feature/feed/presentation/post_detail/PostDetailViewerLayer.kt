package com.ninezero.halo.feature.feed.presentation.post_detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.button.FollowButton
import com.ninezero.halo.core.ui.components.button.OutlinedCircleIconButton
import com.ninezero.halo.core.ui.components.list.InfiniteScrollTrigger
import com.ninezero.halo.core.ui.components.media.Avatar
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.overlay.CenterToast
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.ui.components.viewer.ViewerCountPill
import com.ninezero.halo.core.ui.theme.Like
import com.ninezero.halo.feature.feed.presentation.viewer.FeedViewerNavigation
import com.ninezero.halo.feature.feed.presentation.viewer.ViewerSheetHandleArea
import com.ninezero.halo.feature.feed.presentation.viewer.viewerViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

private val HeaderTopPadding = 16.dp  // 드래그 핸들과 작성자 사이 여백

/** 포스트 하트·댓글·공유 알약 */
@Composable
internal fun PostViewerActions(postId: Int, hazeState: HazeState, onCommentClick: () -> Unit) {
    val viewModel = viewerViewModel<PostDetailViewModel>("viewer_post_$postId", "postId" to postId)
    val state by viewModel.collectAsState()
    val post = state.post ?: return
    if (post.isRestricted) return
    val actionsEnabled = !post.isBlinded

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ViewerCountPill(
            hazeState = hazeState,
            icon = painterResource(if (post.isLiked) R.drawable.ic_post_heart_filled else R.drawable.ic_post_heart),
            contentDescription = "좋아요",
            count = post.likeCount,
            onClick = if (actionsEnabled) {
                { viewModel.onIntent(if (post.isLiked) PostDetailIntent.UnlikePost else PostDetailIntent.LikePost) }
            } else {
                null
            },
            tint = if (post.isLiked && actionsEnabled) Like else Color.White
        )
        ViewerCountPill(
            hazeState = hazeState,
            icon = painterResource(R.drawable.ic_post_comment),
            contentDescription = "댓글",
            count = post.commentCount,
            onClick = onCommentClick
        )
        // 비밀글은 공유 숨김
        if (!post.isSecret) {
            ViewerCountPill(
                hazeState = hazeState,
                icon = painterResource(R.drawable.ic_post_send),
                contentDescription = "공유",
                count = post.shareCount,
                onClick = if (actionsEnabled) {
                    { viewModel.onIntent(PostDetailIntent.SharePost) }
                } else {
                    null
                }
            )
        }
    }
}

/** 포스트 상세 시트 */
@Composable
internal fun PostViewerSheetContent(
    postId: Int,
    nestedScrollConnection: NestedScrollConnection,
    onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit,
    navigation: FeedViewerNavigation
) {
    val viewModel = viewerViewModel<PostDetailViewModel>("viewer_post_$postId", "postId" to postId)
    val state by viewModel.collectAsState()
    PostDetailSheetContent(
        state = state,
        nestedScrollConnection = nestedScrollConnection,
        onIntent = viewModel::onIntent,
        onNavigateToReply = navigation.onNavigateToReply,
        onShowMediaViewer = onShowMediaViewer
    )
}

/** 포스트 이동·옵션 시트·스낵바 */
@Composable
internal fun PostViewerEffects(
    postId: Int,
    isSheetOpen: Boolean,
    snackbarBottomPadding: Dp,
    navigation: FeedViewerNavigation,
    onDismissViewer: () -> Unit
) {
    val viewModel = viewerViewModel<PostDetailViewModel>("viewer_post_$postId", "postId" to postId)
    val state by viewModel.collectAsState()
    var centerToastVisible by remember { mutableStateOf(false) }
    var centerToastMessage by remember { mutableStateOf("") }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            // 지워진·볼 수 없는 글은 뷰어를 닫음
            is PostDetailSideEffect.NavigateBack,
            is PostDetailSideEffect.PostDeleted -> onDismissViewer()
            is PostDetailSideEffect.NavigateToUserProfile -> navigation.onNavigateToUserProfile(sideEffect.userId)
            is PostDetailSideEffect.NavigateToCommentDetail -> navigation.onNavigateToCommentDetail(sideEffect.commentId)
            is PostDetailSideEffect.NavigateToEditPost -> navigation.onNavigateToEditPost(sideEffect.postId)
            is PostDetailSideEffect.NavigateToChatRoom -> navigation.onNavigateToChatRoom(sideEffect.roomId)
            is PostDetailSideEffect.ShowCenterToast -> {
                centerToastMessage = sideEffect.message
                centerToastVisible = true
            }
        }
    }

    // 시트가 열려 있으면 시트 안 입력창 위에 띄움
    if (!isSheetOpen) {
        val snackbarHostState = remember { SnackbarHostState() }
        PostDetailSnackbar(state = state, hostState = snackbarHostState, onIntent = viewModel::onIntent)
        Box(modifier = Modifier.fillMaxSize()) {
            DefaultSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = snackbarBottomPadding)
            )
        }
    }

    CenterToast(
        visible = centerToastVisible,
        message = centerToastMessage,
        onDismiss = { centerToastVisible = false }
    )

    PostDetailSheets(state = state, onIntent = viewModel::onIntent)
}

/** 뷰어 상세 시트 본문, 상세 화면 목록에서 미디어만 뺌 */
@Composable
private fun PostDetailSheetContent(
    state: PostDetailState,
    nestedScrollConnection: NestedScrollConnection,
    onIntent: (PostDetailIntent) -> Unit,
    onNavigateToReply: (Int, Int?) -> Unit,
    onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit
) {
    val hazeState = remember { HazeState() }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }
    var inputBarHeight by remember { mutableStateOf(0.dp) }
    var authorSectionBottom by remember { mutableIntStateOf(0) }
    val allComments = remember(state.pendingComments, state.comments) {
        state.pendingComments + state.comments
    }
    // 작성자 줄이 위로 지나가면 위쪽 줄
    val showHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > authorSectionBottom
        }
    }

    PostDetailSnackbar(state = state, hostState = snackbarHostState, onIntent = onIntent)

    // 뷰어는 내비게이션 바를 두므로 입력창은 그 위
    Box(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection)
                .hazeSource(hazeState),
            contentPadding = PaddingValues(top = ViewerSheetHandleArea)
        ) {
            // 영상은 위 뷰어가 재생 중이라 댓글 영상 자동재생 끔
            postDetailItems(
                state = state,
                allComments = allComments,
                activeVideoItemKey = null,
                hazeState = hazeState,
                commentHighlight = { 0f },
                onAuthorSectionPositioned = { authorSectionBottom = it },
                onIntent = onIntent,
                onNavigateToReply = onNavigateToReply,
                onShowMediaViewer = onShowMediaViewer,
                inViewerSheet = true
            )

            // 하단 여백
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }

        InfiniteScrollTrigger(
            listState = listState,
            isLoading = state.isCommentsLoading,
            hasMore = state.hasMoreComments,
            onLoadMore = { onIntent(PostDetailIntent.LoadMoreComments) }
        )

        AnimatedVisibility(
            visible = showHeader && state.post != null,
            enter = slideInVertically(tween(220)) { -it },
            exit = slideOutVertically(tween(220)) { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            PostDetailSheetHeader(state = state, hazeState = hazeState, onIntent = onIntent)
        }

        PostDetailCommentInput(
            state = state,
            hazeState = hazeState,
            onIntent = onIntent,
            onNavigateToReply = onNavigateToReply,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onGloballyPositioned { coordinates ->
                    inputBarHeight = with(density) { coordinates.size.height.toDp() }
                }
        )

        DefaultSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = inputBarHeight),
            applyWindowInsets = inputBarHeight <= 0.dp
        )
    }
}

/** 시트 위쪽 줄: 작성자·팔로우·더보기, 고른 흐림 + 쿠폰 시트처럼 아래 경계선 */
@Composable
private fun PostDetailSheetHeader(
    state: PostDetailState,
    hazeState: HazeState,
    onIntent: (PostDetailIntent) -> Unit
) {
    val post = state.post ?: return
    val isOwnPost = post.author.id == state.myUserId
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .haloBlur(hazeState, HaloBlurs.floatingHeader(MaterialTheme.colorScheme.background))
            .pointerInput(Unit) {
                detectTapGestures { /* 터치 이벤트 소비 */ }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = HeaderTopPadding)
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(
                model = post.author.avatarThumbUrl ?: post.author.avatarUrl,
                size = 28.dp,
                contentDescription = "프로필",
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !post.author.isDeleted,
                    onClick = { onIntent(PostDetailIntent.NavigateToUserProfile(post.author.id)) }
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = post.author.displayName ?: post.author.username,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!isOwnPost && (!state.isFollowing || state.showFollowingButton)) {
                FollowButton(
                    isFollowing = state.isFollowing,
                    onClick = {
                        onIntent(
                            if (state.isFollowing) PostDetailIntent.UnfollowAuthor else PostDetailIntent.FollowAuthor
                        )
                    }
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            OutlinedCircleIconButton(
                icon = painterResource(R.drawable.ic_ellipsis_horizontal),
                contentDescription = "더보기",
                onClick = { onIntent(PostDetailIntent.ShowPostOptions) }
            )
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    }
}
