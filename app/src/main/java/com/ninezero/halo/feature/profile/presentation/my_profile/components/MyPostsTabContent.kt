package com.ninezero.halo.feature.profile.presentation.my_profile.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.media.PrefetchUpcomingPostImages
import com.ninezero.halo.core.ui.components.media.PreloadNextVideos
import com.ninezero.halo.core.ui.components.media.rememberSettledVideoPostId
import com.ninezero.halo.core.ui.components.navigation.LocalBottomBarPadding
import com.ninezero.halo.core.ui.components.post.PostCard
import com.ninezero.halo.core.ui.components.post.PostCardSkeleton
import com.ninezero.halo.core.ui.components.viewer.ViewerMediaItem
import com.ninezero.halo.core.ui.components.viewer.toViewerItems
import com.ninezero.halo.feature.feed.domain.model.MediaType
import com.ninezero.halo.feature.feed.domain.model.videoUrlsById
import com.ninezero.halo.feature.profile.presentation.components.ProfileFilterChipsRow
import com.ninezero.halo.feature.profile.presentation.components.ProfileTabRowHeight
import com.ninezero.halo.feature.profile.presentation.my_profile.MyProfileIntent
import com.ninezero.halo.feature.profile.presentation.my_profile.MyProfileState

@Composable
fun MyPostsTabContent(
    state: MyProfileState,
    topPadding: Dp,
    listState: LazyListState,
    onShowMediaViewer: (List<ViewerMediaItem>, Int) -> Unit,
    onIntent: (MyProfileIntent) -> Unit
) {
    val allPosts = state.pendingPosts + state.myPosts
    val videoPostIds = remember(state.myPosts) {
        state.myPosts
            .filter { post -> post.mediaAttachments.any { it.type == MediaType.VIDEO } }
            .mapTo(HashSet()) { it.id }
    }
    // 가운데 동영상 하나만, 업로드 중인 글은 제외
    val visiblePostId by rememberSettledVideoPostId(listState, videoPostIds) {
        (it as? String)?.removePrefix("post_")?.toIntOrNull()
    }
    PreloadNextVideos(visiblePostId, remember(state.myPosts) { state.myPosts.videoUrlsById() })
    PrefetchUpcomingPostImages(listState = listState, posts = state.myPosts) {
        (it as? String)?.takeIf { k -> k.startsWith("post_") }?.removePrefix("post_")?.toIntOrNull()
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topPadding + ProfileTabRowHeight, bottom = LocalBottomBarPadding.current)
    ) {
        // 필터 칩
        item(key = "posts_filter_chips") {
            ProfileFilterChipsRow(
                selectedContextType = state.postsContextType,
                selectedSortType = state.postsSortType,
                onContextTypeChange = { onIntent(MyProfileIntent.ChangePostsContextType(it)) },
                onSortTypeChange = { onIntent(MyProfileIntent.ChangePostsSortType(it)) }
            )
        }

        when {
            state.isPostsLoading && allPosts.isEmpty() -> {
                items(5) {
                    PostCardSkeleton()
                }
            }

            allPosts.isEmpty() -> {
                item(key = "empty_posts") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "아직 포스트가 없어요",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            else -> {
                itemsIndexed(
                    items = allPosts,
                    key = { _, post -> post.pendingId?.let { "pending_$it" } ?: "post_${post.id}" }
                ) { index, post ->
                    Column {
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
                                onIntent(MyProfileIntent.NavigateToPostDetail(post.id))
                            }
                        },
                        onProfileClick = {},
                        onLikeClick = {
                            if (!post.isUploading) {
                                if (post.isLiked) {
                                    onIntent(MyProfileIntent.UnlikePost(post.id))
                                } else {
                                    onIntent(MyProfileIntent.LikePost(post.id))
                                }
                            }
                        },
                        onCommentClick = {
                            if (!post.isUploading) {
                                onIntent(MyProfileIntent.NavigateToPostDetail(post.id))
                            }
                        },
                        onShareClick = {
                            if (!post.isUploading) {
                                onIntent(MyProfileIntent.SharePost(post.id))
                            }
                        },
                        onMoreClick = {
                            if (!post.isUploading) {
                                onIntent(MyProfileIntent.ShowPostOptions(post))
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

                if (state.isPostsLoading && state.myPosts.isNotEmpty()) {
                    items(3) {
                        PostCardSkeleton()
                    }
                }
            }
        }
    }
}
