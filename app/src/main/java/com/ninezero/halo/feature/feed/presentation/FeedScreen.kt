package com.ninezero.halo.feature.feed.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.R
import com.ninezero.halo.core.deeplink.DeepLinks
import com.ninezero.halo.core.model.ReportTargetType
import com.ninezero.halo.core.ui.components.bottomsheet.PostOptionBottomSheet
import com.ninezero.halo.core.ui.components.button.TopBarIconButton
import com.ninezero.halo.core.ui.components.list.HaloPullToRefreshBox
import com.ninezero.halo.core.ui.components.list.InfiniteScrollTrigger
import com.ninezero.halo.core.ui.components.list.ListErrorState
import com.ninezero.halo.core.ui.components.media.PrefetchUpcomingPostImages
import com.ninezero.halo.core.ui.components.media.PreloadNextVideos
import com.ninezero.halo.core.ui.components.media.rememberSettledVideoPostId
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.components.navigation.BottomBarDefaults
import com.ninezero.halo.core.ui.components.navigation.LocalBottomBarPadding
import com.ninezero.halo.core.ui.components.popup.ProfilePopupData
import com.ninezero.halo.core.ui.components.popup.ProfilePopupHost
import com.ninezero.halo.core.ui.components.popup.rememberProfilePopupHostState
import com.ninezero.halo.core.ui.components.post.LocalReportRequester
import com.ninezero.halo.core.ui.components.post.PostCard
import com.ninezero.halo.core.ui.components.post.PostCardSkeleton
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.ui.components.viewer.LocalViewerOverlayHostState
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.ui.components.viewer.ViewerOverlayHost
import com.ninezero.halo.core.ui.components.viewer.rememberViewerOverlayHostState
import com.ninezero.halo.core.ui.components.viewer.toViewerItems
import com.ninezero.halo.core.ui.theme.GodoRounded
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.feed.domain.model.PostContextType
import com.ninezero.halo.feature.feed.domain.model.videoUrlsById
import com.ninezero.halo.feature.feed.presentation.components.NewPostsPill
import com.ninezero.halo.feature.feed.presentation.components.RecommendedCreatorsSection
import com.ninezero.halo.feature.share.presentation.ShareIntent
import com.ninezero.halo.feature.share.presentation.ShareSheetHost
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun FeedScreen(
    onNavigateToPostDetail: (Int) -> Unit,
    onNavigateToProfile: (Int) -> Unit,
    onNavigateToEditPost: ((Int) -> Unit)? = null,
    onNavigateToChatRoom: ((Int) -> Unit)? = null,
    onNavigateToNotifications: (() -> Unit)? = null,
    hasUnreadNotification: Boolean = false,
    tabReselectFlow: Flow<Unit>? = null,
    viewModel: FeedViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val parentViewerHost = LocalViewerOverlayHostState.current
    val localViewerHost = rememberViewerOverlayHostState()
    val viewerHostState = parentViewerHost ?: localViewerHost

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is FeedSideEffect.NavigateToPostDetail -> onNavigateToPostDetail(sideEffect.postId)
            is FeedSideEffect.NavigateToUserProfile -> onNavigateToProfile(sideEffect.userId)
            is FeedSideEffect.NavigateToCreatorProfile -> onNavigateToProfile(sideEffect.creatorId)
            is FeedSideEffect.NavigateToEditPost -> onNavigateToEditPost?.invoke(sideEffect.postId)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        FeedScreenContent(
            state = state,
            onIntent = viewModel::onIntent,
            snackbarHostState = snackbarHostState,
            onNavigateToNotifications = onNavigateToNotifications,
            hasUnreadNotification = hasUnreadNotification,
            onShowMediaViewer = { items, index ->
                viewerHostState.showMediaViewer(items, index)
            },
            tabReselectFlow = tabReselectFlow
        )

        if (parentViewerHost == null) {
            ViewerOverlayHost(state = viewerHostState)
        }
    }

    ShareSheetHost(
        visible = state.showShareSheet && state.sharePostId != null,
        shareAction = { shareViewModel -> state.sharePostId?.let { shareViewModel.onIntent(ShareIntent.SharePost(it)) } },
        onDismiss = { viewModel.onIntent(FeedIntent.DismissShareSheet) },
        onShareSuccess = { roomIds, count -> viewModel.onIntent(FeedIntent.ShareCompleted(roomIds, count)) },
        externalLink = state.sharePostId?.let(DeepLinks::postLink)
    )

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onAction = {
            state.navigateRoomId?.let { roomId ->
                viewModel.onIntent(FeedIntent.SnackbarDismissed)
                onNavigateToChatRoom?.invoke(roomId)
            }
        },
        onDismiss = { viewModel.onIntent(FeedIntent.SnackbarDismissed) }
    )
}

@Composable
internal fun FeedScreenContent(
    state: FeedState,
    onIntent: (FeedIntent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onNavigateToNotifications: (() -> Unit)? = null,
    hasUnreadNotification: Boolean = false,
    onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit = { _, _ -> },
    tabReselectFlow: Flow<Unit>? = null
) {
    val listState = rememberLazyListState()

    LaunchedEffect(tabReselectFlow, listState) {
        tabReselectFlow?.collect {
            val atTop = listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
            if (atTop) {
                onIntent(FeedIntent.RefreshFeed)
            } else {
                listState.animateScrollToItem(0)
            }
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val newPostAuthors = remember(state.newPosts, state.posts) { state.newPostAuthors }
    val hasNewPosts = state.newPosts != null
    var animatePlacement by remember { mutableStateOf(true) }
    LaunchedEffect(hasNewPosts, listState) {
        if (!hasNewPosts) {
            animatePlacement = true
            return@LaunchedEffect
        }
        snapshotFlow { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
            .first { it }
        animatePlacement = false
        onIntent(FeedIntent.ShowNewPosts)
    }

    val videoPostIds = remember(state.posts) {
        state.posts
            .filter { post -> post.mediaAttachments.any { it.type == MediaType.VIDEO } }
            .mapTo(HashSet()) { it.id }
    }
    // 가운데 동영상 하나만, 스크롤이 멈춘 뒤 확정
    val visiblePostId by rememberSettledVideoPostId(listState, videoPostIds) {
        (it as? String)?.removePrefix("post_")?.toIntOrNull()
    }
    PreloadNextVideos(visiblePostId, remember(state.posts) { state.posts.videoUrlsById() })
    PrefetchUpcomingPostImages(listState = listState, posts = state.posts) {
        (it as? String)?.removePrefix("post_")?.toIntOrNull()
    }
    val hazeState = remember { HazeState() }
    val topBarBlurColor = MaterialTheme.colorScheme.background

    val profilePopupState = rememberProfilePopupHostState()
    // 필요한 값만 꺼내 불필요한 재구성 방지
    val currentUserId = state.currentUserId

    InfiniteScrollTrigger(
        listState = listState,
        isLoading = state.isLoading,
        hasMore = state.hasMore,
        onLoadMore = { onIntent(FeedIntent.LoadMorePosts) }
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = {
                DefaultSnackbarHost(
                    hostState = snackbarHostState,
                    hazeState = hazeState,
                    modifier = Modifier.padding(bottom = BottomBarDefaults.PillSpace)
                )
            },
            contentWindowInsets = WindowInsets(0),
            topBar = {
            TopAppBar(
                windowInsets = WindowInsets.statusBarsIgnoringVisibility,
                title = {
                    Text(
                        text = "Halo",
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = GodoRounded,
                        fontWeight = FontWeight.Normal
                    )
                },
                actions = {
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        TopBarIconButton(
                            onClick = { onNavigateToNotifications?.invoke() },
                            icon = R.drawable.ic_notification,
                            contentDescription = "알림"
                        )
                        if (hasUnreadNotification) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 9.dp, end = 9.dp)
                                    .size(8.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.error,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                modifier = Modifier
                    .blockTouches()
                    .haloBlur(hazeState, HaloBlurs.fadeDown(topBarBlurColor))
            )
        }
    ) { paddingValues ->
        val topPadding = paddingValues.calculateTopPadding()

        HaloPullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onIntent(FeedIntent.RefreshFeed) },
            snackbarHostState = snackbarHostState,
            hazeState = hazeState,
            modifier = Modifier.fillMaxSize(),
            indicatorPadding = PaddingValues(top = topPadding)
        ) {
            when {
                state.isLoading && state.posts.isEmpty() && state.recommendedCreators.isEmpty() -> {
                    if (topPadding > 0.dp) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(hazeState),
                            contentPadding = PaddingValues(top = topPadding, bottom = LocalBottomBarPadding.current)
                        ) {
                            items(10) {
                                PostCardSkeleton()
                            }
                        }
                    }
                }

                state.error != null && state.posts.isEmpty() -> {
                    // 헤더와 하단 바 사이 가운데
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState)
                            .padding(top = topPadding, bottom = LocalBottomBarPadding.current),
                        contentAlignment = Alignment.Center
                    ) {
                        ListErrorState(
                            title = "포스트를 불러오지 못했습니다",
                            reason = state.error,
                            onRetry = { onIntent(FeedIntent.LoadFeed) }
                        )
                    }
                }

                else -> {
                    val allPosts = remember(state.pendingPosts, state.posts) {
                        state.pendingPosts + state.posts
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(hazeState),
                        contentPadding = PaddingValues(top = topPadding, bottom = LocalBottomBarPadding.current)
                    ) {
                        item(key = "creators_section") {
                            RecommendedCreatorsSection(
                                creators = state.recommendedCreators,
                                isLoading = state.isCreatorsLoading,
                                isRefreshing = state.isRefreshing,
                                onCreatorClick = { creatorId ->
                                    onIntent(FeedIntent.NavigateToCreatorProfile(creatorId))
                                }
                            )
                        }

                        itemsIndexed(
                            items = allPosts,
                            key = { _, post -> post.pendingId?.let { "pending_$it" } ?: "post_${post.id}" }
                        ) { index, post ->
                            Column(
                                modifier = if (animatePlacement) Modifier.animateItem() else Modifier.animateItem(placementSpec = null)
                            ) {
                                if (index == 0) {
                                    HorizontalDivider(
                                        thickness = 0.25.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                                PostCard(
                                    post = post,
                                    isUploading = post.isUploading,
                                    isVideoPlaying = visiblePostId == post.id,
                                    onPostClick = {
                                        if (!post.isUploading) {
                                            onIntent(FeedIntent.NavigateToPostDetail(post.id))
                                        }
                                    },
                                    onProfileClick = { offset ->
                                        if (!post.isUploading) {
                                            if (currentUserId == post.author.id) {
                                                onIntent(FeedIntent.NavigateToUserProfile(post.author.id))
                                            } else {
                                                profilePopupState.show(post.author.id, offset)
                                            }
                                        }
                                    },
                                    onLikeClick = {
                                        if (!post.isUploading) {
                                            if (post.isLiked) {
                                                onIntent(FeedIntent.UnlikePost(post.id))
                                            } else {
                                                onIntent(FeedIntent.LikePost(post.id))
                                            }
                                        }
                                    },
                                    onCommentClick = {
                                        if (!post.isUploading) {
                                            onIntent(FeedIntent.NavigateToPostDetail(post.id))
                                        }
                                    },
                                    onShareClick = {
                                        if (!post.isUploading) {
                                            onIntent(FeedIntent.SharePost(post.id))
                                        }
                                    },
                                    onMoreClick = {
                                        if (!post.isUploading) {
                                            onIntent(FeedIntent.ShowPostOptions(post))
                                        }
                                    },
                                    onMediaClick = { index ->
                                        if (!post.isUploading) {
                                            onShowMediaViewer(post.toViewerItems(), index)
                                        }
                                    }
                                )
                                HorizontalDivider(
                                    thickness = 0.25.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }

                        if (state.isLoading && state.posts.isNotEmpty()) {
                            items(3) { _ ->
                                PostCardSkeleton()
                            }
                        }
                    }

                    // 글이 없으면 남은 공간 가운데에 안내
                    if (state.posts.isEmpty() && state.pendingPosts.isEmpty() && !state.isLoading) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topPadding, bottom = LocalBottomBarPadding.current),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_no_data),
                                contentDescription = null,
                                modifier = Modifier.size(120.dp),
                                tint = Color.Unspecified
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "아직 포스트가 없어요",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            NewPostsPill(
                authors = newPostAuthors.take(3),
                hazeState = hazeState,
                onClick = { coroutineScope.launch { listState.animateScrollToItem(0) } },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topPadding)
            )
        }
        }
    }

    ProfilePopupHost(
        state = profilePopupState,
        hazeState = hazeState,
        resolveAuthor = { authorId ->
            state.posts.find { it.author.id == authorId }?.author?.let { ProfilePopupData(it.id, it.isFollowing) }
        },
        onNavigateToProfile = { onIntent(FeedIntent.NavigateToUserProfile(it)) },
        onFollow = { onIntent(FeedIntent.FollowUser(it)) },
        onUnfollow = { onIntent(FeedIntent.UnfollowUser(it)) }
    )

    if (state.showPostOptionsSheet && state.selectedPost != null) {
        val isOwnPost = state.currentUserId == state.selectedPost.author.id
        val reportRequester = LocalReportRequester.current
        PostOptionBottomSheet(
            isOwnPost = isOwnPost,
            isBookmarked = state.selectedPost.isBookmarked,
            copyLink = state.selectedPost.takeUnless { it.isSecret }?.let { DeepLinks.postLink(it.id) },
            onDismiss = { onIntent(FeedIntent.DismissPostOptions) },
            onEdit = { onIntent(FeedIntent.EditPost) },
            onDelete = { onIntent(FeedIntent.DeletePost) },
            onBookmark = { onIntent(FeedIntent.BookmarkPost(state.selectedPost.id)) },
            onNotInterested = { onIntent(FeedIntent.HidePost(state.selectedPost.id)) },
            onBlock = { onIntent(FeedIntent.BlockUser(state.selectedPost.author.id)) },
            onReport = { reportRequester(ReportTargetType.POST, state.selectedPost.id) },
            canPin = isOwnPost && state.isCurrentUserCreator &&
                state.selectedPost.contextType == PostContextType.CREATOR_FEED,
            isPinned = state.selectedPost.isPinned,
            onPin = { onIntent(FeedIntent.PinPost) }
        )
    }
}
