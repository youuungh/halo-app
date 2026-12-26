package com.ninezero.halo.feature.explore.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.list.ListErrorState
import com.ninezero.halo.core.ui.components.media.PrefetchUpcomingPostImages
import com.ninezero.halo.core.ui.components.media.PreloadNextVideos
import com.ninezero.halo.core.ui.components.media.rememberSettledVideoPostId
import com.ninezero.halo.core.ui.components.navigation.LocalBottomBarPadding
import com.ninezero.halo.core.ui.components.post.PostCard
import com.ninezero.halo.core.ui.components.post.PostCardSkeleton
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.ui.components.viewer.toViewerItems
import com.ninezero.halo.feature.explore.presentation.ExploreIntent
import com.ninezero.halo.feature.explore.presentation.ExploreState
import com.ninezero.halo.feature.feed.domain.model.Author
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.feed.domain.model.videoUrlsById

@Composable
fun PopularPostsContent(
    state: ExploreState,
    topPadding: Dp,
    listState: LazyListState,
    onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit,
    onProfileClick: (Author, IntRect) -> Unit,
    onIntent: (ExploreIntent) -> Unit
) {
    val videoPostIds = remember(state.popularPosts) {
        state.popularPosts
            .filter { post -> post.mediaAttachments.any { it.type == MediaType.VIDEO } }
            .mapTo(HashSet()) { it.id }
    }
    // 가운데 동영상 하나만, 스크롤이 멈춘 뒤 확정
    val visiblePostId by rememberSettledVideoPostId(listState, videoPostIds) {
        (it as? String)?.removePrefix("popular_")?.toIntOrNull()
    }
    PreloadNextVideos(visiblePostId, remember(state.popularPosts) { state.popularPosts.videoUrlsById() })
    PrefetchUpcomingPostImages(listState = listState, posts = state.popularPosts) {
        (it as? String)?.removePrefix("popular_")?.toIntOrNull()
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topPadding + ExploreTabRowHeight, bottom = LocalBottomBarPadding.current)
    ) {
        // 다시 시도하는 동안 오류 화면이 유지되도록 error부터 확인
        val isInitialLoading = state.isPopularLoading && state.popularPosts.isEmpty() && state.popularError == null

        when {
            // 오류 상태
            state.popularError != null && state.popularPosts.isEmpty() -> {
                item(key = "error") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ListErrorState(
                            title = "인기 포스트를 불러오지 못했습니다",
                            reason = state.popularError,
                            onRetry = { onIntent(ExploreIntent.LoadPopularPosts) }
                        )
                    }
                }
            }

            // 초기 로딩 스켈레톤
            isInitialLoading -> {
                items(5) {
                    PostCardSkeleton()
                }
            }

            // 빈 상태
            state.popularPosts.isEmpty() -> {
                item(key = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "아직 포스트가 없어요",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 본문
            else -> {
                itemsIndexed(
                    items = state.popularPosts,
                    key = { _, post -> "popular_${post.id}" }
                ) { index, post ->
                    if (index == 0) {
                        HorizontalDivider(
                            thickness = 0.25.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                    PostCard(
                        post = post,
                        isVideoPlaying = visiblePostId == post.id,
                        onPostClick = { onIntent(ExploreIntent.NavigateToPostDetail(post.id)) },
                        onProfileClick = { offset -> onProfileClick(post.author, offset) },
                        onLikeClick = {
                            if (post.isLiked) {
                                onIntent(ExploreIntent.UnlikePost(post.id))
                            } else {
                                onIntent(ExploreIntent.LikePost(post.id))
                            }
                        },
                        onCommentClick = { onIntent(ExploreIntent.NavigateToPostDetail(post.id)) },
                        onShareClick = { onIntent(ExploreIntent.SharePost(post.id)) },
                        onMoreClick = { onIntent(ExploreIntent.ShowPostOptions(post)) },
                        onMediaClick = { index ->
                            onShowMediaViewer(post.toViewerItems(), index)
                        }
                    )
                    HorizontalDivider(
                        thickness = 0.25.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                // 추가 로딩 스켈레톤
                if (state.isPopularLoading) {
                    items(3) {
                        PostCardSkeleton()
                    }
                }
            }
        }
    }
}
