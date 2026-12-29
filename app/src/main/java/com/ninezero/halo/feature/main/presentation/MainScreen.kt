package com.ninezero.halo.feature.main.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ninezero.halo.core.ui.components.media.LocalAutoplayEnabled
import com.ninezero.halo.core.ui.components.modifiers.LocalActiveViewerMediaKey
import com.ninezero.halo.core.ui.components.modifiers.LocalMediaSharedTransitionScope
import com.ninezero.halo.core.ui.components.navigation.BottomBarDefaults
import com.ninezero.halo.core.ui.components.navigation.BottomBarSideButtonState
import com.ninezero.halo.core.ui.components.navigation.LocalBottomBarPadding
import com.ninezero.halo.core.ui.components.navigation.LocalBottomBarSideButton
import com.ninezero.halo.core.ui.components.snackbar.DefaultSnackbarHost
import com.ninezero.halo.core.ui.components.snackbar.LocalSnackbarRelay
import com.ninezero.halo.core.ui.components.snackbar.SnackbarHandler
import com.ninezero.halo.core.ui.components.snackbar.SnackbarRelay
import com.ninezero.halo.core.ui.components.viewer.LocalProfileImageOverlayVisible
import com.ninezero.halo.core.ui.components.viewer.LocalProfileImageTransitionScope
import com.ninezero.halo.core.ui.components.viewer.LocalViewerOverlayHostState
import com.ninezero.halo.core.ui.components.viewer.ProfileImageViewerOverlay
import com.ninezero.halo.core.ui.components.viewer.ProfileImageViewerState
import com.ninezero.halo.core.ui.components.viewer.ViewerOverlayHost
import com.ninezero.halo.core.ui.components.viewer.rememberViewerOverlayHostState
import com.ninezero.halo.feature.chat.presentation.chat_list.ChatListScreen
import com.ninezero.halo.feature.explore.presentation.ExploreContainer
import com.ninezero.halo.feature.feed.presentation.FeedScreen
import com.ninezero.halo.feature.main.presentation.components.BottomNavBar
import com.ninezero.halo.feature.profile.domain.model.SectionType
import com.ninezero.halo.feature.profile.presentation.my_profile.MyProfileScreen
import com.ninezero.halo.feature.update.presentation.AppUpdateIntent
import com.ninezero.halo.feature.update.presentation.AppUpdateSheetHost
import com.ninezero.halo.feature.update.presentation.AppUpdateViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun MainScreen(
    isCurrentScreen: Boolean,
    onNavigateToCreatePost: () -> Unit,
    onNavigateToPostDetail: (Int) -> Unit,
    onNavigateToCommentDetail: (Int) -> Unit,
    onNavigateToProfile: (Int) -> Unit,
    onNavigateToEditPost: (Int) -> Unit,
    onNavigateToChat: (Int) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToEditProfile: () -> Unit,
    onNavigateToProductDetail: (Int) -> Unit,
    onNavigateToSectionDetail: (SectionType, Int, Int?, String) -> Unit,
    onNavigateToCreateCommunityPost: (Int) -> Unit,
    onNavigateToFollowList: (
        userId: Int, displayName: String, initialTab: Int, followerCount: Int, followingCount: Int,
        subscriberCount: Int, showSubscribers: Boolean
    ) -> Unit,
    onNavigateToMembershipManage: () -> Unit,
    onNavigateToMySubscriptions: () -> Unit,
    onNavigateToPoint: () -> Unit,
    onNavigateToCoupon: () -> Unit,
    onNavigateToCouponManage: () -> Unit,
    onNavigateToMyReviews: () -> Unit,
    onNavigateToAddress: () -> Unit,
    onNavigateToWishlist: () -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToMyOrders: () -> Unit,
    onNavigateToMyProducts: () -> Unit,
    onNavigateToSalesManage: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    viewModel: MainViewModel = hiltViewModel(),
    updateViewModel: AppUpdateViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val myUserId = state.currentUserId
    val onTabProfileClick: (Int) -> Unit = { userId ->
        if (myUserId != null && userId == myUserId) {
            viewModel.onIntent(MainIntent.SelectTab(MainTab.PROFILE))
        } else {
            onNavigateToProfile(userId)
        }
    }

    // 같은 탭을 다시 누른 신호
    val tabReselectFlow = remember { MutableSharedFlow<MainTab>(extraBufferCapacity = 1) }

    var profileImageViewerState by remember { mutableStateOf(ProfileImageViewerState()) }
    val profileViewerHazeState = remember { HazeState() }

    val bottomBarHazeState = remember { HazeState() }
    val bottomBarReservePadding = BottomBarDefaults.reservedContentPadding()
    val bottomBarSideButton = remember { BottomBarSideButtonState() }

    val viewerHostState = rememberViewerOverlayHostState()

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is MainSideEffect.NavigateToCreatePost -> onNavigateToCreatePost()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.onIntent(MainIntent.RefreshUnreadCounts)
        updateViewModel.onIntent(AppUpdateIntent.CheckOnLaunch)
    }

    BackHandler(enabled = isCurrentScreen && (state.selectedTab != MainTab.FEED || !state.isExitReady)) {
        viewModel.onIntent(MainIntent.BackPressed)
    }

    AppUpdateSheetHost(viewModel = updateViewModel)

    SnackbarHandler(
        snackbarState = state.snackbarState,
        hostState = snackbarHostState,
        onDismiss = { viewModel.onIntent(MainIntent.SnackbarDismissed) }
    )

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalProfileImageTransitionScope provides this@SharedTransitionLayout,
            LocalProfileImageOverlayVisible provides profileImageViewerState.isVisible,
            LocalViewerOverlayHostState provides viewerHostState,
            LocalMediaSharedTransitionScope provides this@SharedTransitionLayout,
            LocalActiveViewerMediaKey provides viewerHostState.activeMediaKey,
            LocalBottomBarPadding provides bottomBarReservePadding,
            LocalBottomBarSideButton provides bottomBarSideButton
        ) {
            // 뷰어가 하단 바까지 덮도록 Scaffold 밖에 배치
            Box(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(profileViewerHazeState)) {
                    Scaffold(
                        snackbarHost = {
                            DefaultSnackbarHost(
                                hostState = snackbarHostState,
                                hazeState = bottomBarHazeState,
                                modifier = Modifier.padding(bottom = BottomBarDefaults.PillSpace)
                            )
                        },
                        contentWindowInsets = WindowInsets(0)
                    ) { paddingValues ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues)
                                // 하단 바가 블러 소스에 들어가지 않게 이 Box에만 적용
                                .hazeSource(bottomBarHazeState)
                        ) {
                            TabSlot(visible = state.selectedTab == MainTab.FEED) {
                                FeedTabContent(
                                    onNavigateToPostDetail = onNavigateToPostDetail,
                                    onNavigateToProfile = onTabProfileClick,
                                    onNavigateToEditPost = onNavigateToEditPost,
                                    onNavigateToNotifications = onNavigateToNotifications,
                                    onNavigateToChat = onNavigateToChat,
                                    hasUnreadNotification = state.hasUnreadNotification,
                                    tabReselectFlow = remember(tabReselectFlow) {
                                        tabReselectFlow.filter { it == MainTab.FEED }.map { }
                                    }
                                )
                            }
                            TabSlot(visible = state.selectedTab == MainTab.EXPLORE) {
                                ExploreTabContent(
                                    isVisible = state.selectedTab == MainTab.EXPLORE,
                                    onNavigateToPostDetail = onNavigateToPostDetail,
                                    onNavigateToProfile = onTabProfileClick,
                                    onNavigateToEditPost = onNavigateToEditPost,
                                    onNavigateToChat = onNavigateToChat,
                                    tabReselectFlow = remember(tabReselectFlow) {
                                        tabReselectFlow.filter { it == MainTab.EXPLORE }.map { }
                                    }
                                )
                            }
                            TabSlot(visible = state.selectedTab == MainTab.CHAT) {
                                ChatTabContent(
                                    onNavigateToChat = onNavigateToChat,
                                    tabReselectFlow = remember(tabReselectFlow) {
                                        tabReselectFlow.filter { it == MainTab.CHAT }.map { }
                                    }
                                )
                            }
                            TabSlot(visible = state.selectedTab == MainTab.PROFILE) {
                                ProfileTabContent(
                                    isVisible = state.selectedTab == MainTab.PROFILE,
                                    onNavigateToSettings = onNavigateToSettings,
                                    onNavigateToEditProfile = onNavigateToEditProfile,
                                    onNavigateToEditPost = onNavigateToEditPost,
                                    onNavigateToPostDetail = onNavigateToPostDetail,
                                    onNavigateToCommentDetail = onNavigateToCommentDetail,
                                    onNavigateToUserProfile = onNavigateToProfile,
                                    onNavigateToProductDetail = onNavigateToProductDetail,
                                    onNavigateToSectionDetail = onNavigateToSectionDetail,
                                    onNavigateToCreateCommunityPost = onNavigateToCreateCommunityPost,
                                    onNavigateToFollowList = onNavigateToFollowList,
                                    onNavigateToMembershipManage = onNavigateToMembershipManage,
                                    onNavigateToMySubscriptions = onNavigateToMySubscriptions,
                                    onNavigateToPoint = onNavigateToPoint,
                                    onNavigateToCoupon = onNavigateToCoupon,
                                    onNavigateToCouponManage = onNavigateToCouponManage,
                                    onNavigateToMyReviews = onNavigateToMyReviews,
                                    onNavigateToAddress = onNavigateToAddress,
                                    onNavigateToWishlist = onNavigateToWishlist,
                                    onNavigateToCart = onNavigateToCart,
                                    onNavigateToMyOrders = onNavigateToMyOrders,
                                    onNavigateToMyProducts = onNavigateToMyProducts,
                                    onNavigateToSalesManage = onNavigateToSalesManage,
                                    onNavigateToChat = onNavigateToChat,
                                    tabReselectFlow = remember(tabReselectFlow) {
                                        tabReselectFlow.filter { it == MainTab.PROFILE }.map { }
                                    },
                                    onShowProfileImageViewer = { url ->
                                        profileImageViewerState = ProfileImageViewerState(
                                            isVisible = true,
                                            imageUrl = url
                                        )
                                    }
                                )
                            }
                        }
                    }

                    BottomNavBar(
                        selectedTab = state.selectedTab,
                        hasUnreadMessage = state.hasUnreadMessage,
                        hazeState = bottomBarHazeState,
                        // 보이는 탭의 버튼만 표시
                        sideButton = bottomBarSideButton.sideButton.takeIf { state.selectedTab == MainTab.PROFILE },
                        modifier = Modifier.align(Alignment.BottomCenter),
                        onTabSelected = { tab ->
                            if (tab == state.selectedTab && tab != MainTab.CREATE) {
                                tabReselectFlow.tryEmit(tab)
                            } else {
                                viewModel.onIntent(MainIntent.SelectTab(tab))
                            }
                        }
                    )
                }

                ProfileImageViewerOverlay(
                    state = profileImageViewerState,
                    // 닫히는 애니메이션 동안 사진 유지
                    onDismiss = {
                        profileImageViewerState = profileImageViewerState.copy(isVisible = false)
                    },
                    hazeState = profileViewerHazeState,
                    sharedTransitionScope = this@SharedTransitionLayout
                )

                // 각 탭에서 여는 미디어 뷰어
                ViewerOverlayHost(
                    state = viewerHostState,
                    sharedTransitionScope = this@SharedTransitionLayout
                )
            }
        }
    }
}

/** 탭 화면 */
@Composable
private fun TabSlot(  // 한 번 연 탭은 숨기기만 하고 유지
    visible: Boolean,
    content: @Composable () -> Unit
) {
    var hasBeenVisible by remember { mutableStateOf(visible) }
    if (visible) hasBeenVisible = true

    // 보이는 탭에만 사진 확대 전환 적용
    val mediaSharedScope = LocalMediaSharedTransitionScope.current

    // 숨은 탭의 스낵바는 등록되지 않게
    val snackbarRelay = LocalSnackbarRelay.current
    val detachedSnackbarRelay = remember { SnackbarRelay() }

    if (hasBeenVisible) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(if (visible) 1f else 0f)
                .alpha(if (visible) 1f else 0f)
        ) {
            CompositionLocalProvider(
                LocalMediaSharedTransitionScope provides if (visible) mediaSharedScope else null,
                LocalSnackbarRelay provides if (visible) snackbarRelay else detachedSnackbarRelay,
                LocalAutoplayEnabled provides visible
            ) {
                content()
            }
        }
    }
}

@Composable
private fun FeedTabContent(
    onNavigateToPostDetail: (Int) -> Unit,
    onNavigateToProfile: (Int) -> Unit,
    onNavigateToEditPost: (Int) -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToChat: (Int) -> Unit,
    tabReselectFlow: Flow<Unit>,
    hasUnreadNotification: Boolean = false
) {
    FeedScreen(
        onNavigateToPostDetail = onNavigateToPostDetail,
        onNavigateToProfile = onNavigateToProfile,
        onNavigateToEditPost = onNavigateToEditPost,
        onNavigateToNotifications = onNavigateToNotifications,
        onNavigateToChatRoom = onNavigateToChat,
        hasUnreadNotification = hasUnreadNotification,
        tabReselectFlow = tabReselectFlow
    )
}

@Composable
private fun ExploreTabContent(
    isVisible: Boolean,
    onNavigateToPostDetail: (Int) -> Unit,
    onNavigateToProfile: (Int) -> Unit,
    onNavigateToEditPost: (Int) -> Unit,
    onNavigateToChat: (Int) -> Unit,
    tabReselectFlow: Flow<Unit>
) {
    ExploreContainer(
        isVisible = isVisible,
        onNavigateToPostDetail = onNavigateToPostDetail,
        onNavigateToProfile = onNavigateToProfile,
        onNavigateToEditPost = onNavigateToEditPost,
        onNavigateToChatRoom = onNavigateToChat,
        tabReselectFlow = tabReselectFlow
    )
}

@Composable
private fun ChatTabContent(
    onNavigateToChat: (Int) -> Unit,
    tabReselectFlow: Flow<Unit>
) {
    ChatListScreen(
        onNavigateToChatRoom = onNavigateToChat,
        tabReselectFlow = tabReselectFlow
    )
}

@Composable
private fun ProfileTabContent(
    isVisible: Boolean,
    onNavigateToSettings: () -> Unit,
    onNavigateToEditProfile: () -> Unit,
    onNavigateToEditPost: (Int) -> Unit,
    onNavigateToPostDetail: (Int) -> Unit,
    onNavigateToCommentDetail: (Int) -> Unit,
    onNavigateToUserProfile: (Int) -> Unit,
    onNavigateToProductDetail: (Int) -> Unit,
    onNavigateToSectionDetail: (SectionType, Int, Int?, String) -> Unit,
    onNavigateToCreateCommunityPost: (Int) -> Unit,
    onNavigateToFollowList: (
        userId: Int, displayName: String, initialTab: Int, followerCount: Int, followingCount: Int,
        subscriberCount: Int, showSubscribers: Boolean
    ) -> Unit,
    tabReselectFlow: Flow<Unit>,
    onNavigateToMembershipManage: () -> Unit,
    onNavigateToMySubscriptions: () -> Unit,
    onNavigateToPoint: () -> Unit,
    onNavigateToCoupon: () -> Unit,
    onNavigateToCouponManage: () -> Unit,
    onNavigateToMyReviews: () -> Unit,
    onNavigateToAddress: () -> Unit,
    onNavigateToWishlist: () -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToMyOrders: () -> Unit,
    onNavigateToMyProducts: () -> Unit,
    onNavigateToSalesManage: () -> Unit,
    onNavigateToChat: (Int) -> Unit,
    onShowProfileImageViewer: ((String?) -> Unit)? = null
) {
    MyProfileScreen(
        isVisible = isVisible,
        onNavigateToEditProfile = onNavigateToEditProfile,
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToPostDetail = onNavigateToPostDetail,
        onNavigateToCommentDetail = onNavigateToCommentDetail,
        onNavigateToUserProfile = onNavigateToUserProfile,
        onNavigateToEditPost = onNavigateToEditPost,
        onNavigateToProductDetail = onNavigateToProductDetail,
        onNavigateToSectionDetail = onNavigateToSectionDetail,
        onNavigateToCreateCommunityPost = onNavigateToCreateCommunityPost,
        onNavigateToFollowList = onNavigateToFollowList,
        onNavigateToMembershipManage = onNavigateToMembershipManage,
        onNavigateToMySubscriptions = onNavigateToMySubscriptions,
        onNavigateToPoint = onNavigateToPoint,
        onNavigateToCoupon = onNavigateToCoupon,
        onNavigateToCouponManage = onNavigateToCouponManage,
        onNavigateToMyReviews = onNavigateToMyReviews,
        onNavigateToAddress = onNavigateToAddress,
        onNavigateToWishlist = onNavigateToWishlist,
        onNavigateToCart = onNavigateToCart,
        onNavigateToMyOrders = onNavigateToMyOrders,
        onNavigateToMyProducts = onNavigateToMyProducts,
        onNavigateToSalesManage = onNavigateToSalesManage,
        onNavigateToChatRoom = onNavigateToChat,
        tabReselectFlow = tabReselectFlow,
        onShowProfileImageViewer = onShowProfileImageViewer
    )
}
