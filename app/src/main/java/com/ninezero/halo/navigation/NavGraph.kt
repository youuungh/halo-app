package com.ninezero.halo.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.dropUnlessStarted
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDeepLink
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.ninezero.halo.core.deeplink.DeepLinks
import com.ninezero.halo.core.ui.components.viewer.ViewerContentLayer
import com.ninezero.halo.feature.address.presentation.address_detail.AddressDetailScreen
import com.ninezero.halo.feature.address.presentation.address_manage.AddressManageScreen
import com.ninezero.halo.feature.auth.presentation.forgot_password.ForgotPasswordScreen
import com.ninezero.halo.feature.auth.presentation.login.LoginScreen
import com.ninezero.halo.feature.auth.presentation.register.RegisterScreen
import com.ninezero.halo.feature.auth.presentation.reset_code.ResetCodeScreen
import com.ninezero.halo.feature.auth.presentation.reset_password.ResetPasswordScreen
import com.ninezero.halo.feature.auth.presentation.social_username.SocialUsernameScreen
import com.ninezero.halo.feature.auth.presentation.verify_email.VerifyEmailScreen
import com.ninezero.halo.feature.auth.presentation.welcome.WelcomeScreen
import com.ninezero.halo.feature.chat.presentation.archived_chats.ArchivedChatsScreen
import com.ninezero.halo.feature.chat.presentation.chat_room.ChatRoomScreen
import com.ninezero.halo.feature.coupon.presentation.coupon_manage.CouponManageScreen
import com.ninezero.halo.feature.coupon.presentation.my_coupons.MyCouponsScreen
import com.ninezero.halo.feature.creator.presentation.CreatorApplicationScreen
import com.ninezero.halo.feature.feed.presentation.blocked_profiles.BlockedProfilesScreen
import com.ninezero.halo.feature.feed.presentation.comment_detail.CommentDetailScreen
import com.ninezero.halo.feature.feed.presentation.create_post.CreatePostScreen
import com.ninezero.halo.feature.feed.presentation.liked_posts.LikedPostsScreen
import com.ninezero.halo.feature.feed.presentation.post_detail.PostDetailScreen
import com.ninezero.halo.feature.feed.presentation.reply.ReplyScreen
import com.ninezero.halo.feature.feed.presentation.saved_posts.SavedPostsScreen
import com.ninezero.halo.feature.feed.presentation.viewer.FeedViewerLayer
import com.ninezero.halo.feature.feed.presentation.viewer.FeedViewerNavigation
import com.ninezero.halo.feature.main.presentation.MainScreen
import com.ninezero.halo.feature.notification.presentation.NotificationScreen
import com.ninezero.halo.feature.notification.presentation.creator_notifications.CreatorNotificationsScreen
import com.ninezero.halo.feature.notification.presentation.notification_settings.NotificationSettingsScreen
import com.ninezero.halo.feature.point.presentation.PointScreen
import com.ninezero.halo.feature.profile.domain.model.SectionType
import com.ninezero.halo.feature.profile.presentation.edit_profile.EditProfileScreen
import com.ninezero.halo.feature.profile.presentation.follow_list.FollowListScreen
import com.ninezero.halo.feature.profile.presentation.section_detail.SectionDetailScreen
import com.ninezero.halo.feature.profile.presentation.user_profile.UserProfileScreen
import com.ninezero.halo.feature.settings.presentation.SettingsScreen
import com.ninezero.halo.feature.settings.presentation.info.InfoScreen
import com.ninezero.halo.feature.settings.presentation.open_source_licenses.OpenSourceLicensesScreen
import com.ninezero.halo.feature.store.presentation.cart.CartScreen
import com.ninezero.halo.feature.store.presentation.checkout.CheckoutScreen
import com.ninezero.halo.feature.store.presentation.create_product.CreateProductScreen
import com.ninezero.halo.feature.store.presentation.create_review.CreateReviewScreen
import com.ninezero.halo.feature.store.presentation.my_products.MyProductsScreen
import com.ninezero.halo.feature.store.presentation.my_reviews.MyReviewsScreen
import com.ninezero.halo.feature.store.presentation.order_complete.OrderCompleteScreen
import com.ninezero.halo.feature.store.presentation.order_detail.OrderDetailScreen
import com.ninezero.halo.feature.store.presentation.order_list.OrderListScreen
import com.ninezero.halo.feature.store.presentation.payment_methods.PaymentMethodsScreen
import com.ninezero.halo.feature.store.presentation.product_detail.ProductDetailScreen
import com.ninezero.halo.feature.store.presentation.review_list.ReviewListScreen
import com.ninezero.halo.feature.store.presentation.sales_manage.SalesManageScreen
import com.ninezero.halo.feature.store.presentation.sales_stats.SalesStatsScreen
import com.ninezero.halo.feature.store.presentation.wishlist.WishlistScreen
import com.ninezero.halo.feature.subscription.presentation.membership_manage.MembershipManageScreen
import com.ninezero.halo.feature.subscription.presentation.my_subscriptions.MySubscriptionsScreen
import com.ninezero.halo.feature.subscription.presentation.subscription_sheet.SubscriptionSheetHost

private inline fun <reified T : Screen> contentDeepLinks(path: String) = listOf(
    navDeepLink<T>(basePath = "${DeepLinks.SCHEME}://$path"),
    navDeepLink<T>(basePath = "${DeepLinks.WEB_BASE}/$path")
)

@Composable
fun HaloNavGraph(
    navController: NavHostController,
    startDestination: Screen = Screen.Welcome
) {
    SubscriptionSheetHost(
        onNavigateToMySubscriptions = { navController.navigateUnlessOnTop(Screen.MySubscriptions) }
    ) {
        // 뒤로가기를 연타해도 빈 화면이 되지 않게 dropUnlessStarted 사용
        NavHost(
            navController = navController,
            startDestination = startDestination,
            // 모달 화면은 예측형 뒤로가기 대신 기존 전환 사용
            predictivePopEnterTransition = {
                if (initialState.isModalDestination()) pushPopEnter() else EnterTransition.None
            },
            predictivePopExitTransition = {
                if (initialState.isModalDestination()) slideOutRight() else predictiveBackHold()
            }
        ) {
            // 인증
            screen<Screen.Welcome>(
                enterTransition = null,
                popExitTransition = pushExit
            ) {
                WelcomeScreen(
                    onNavigateToHome = {
                        navController.navigate(Screen.Main) {
                            popUpTo<Screen.Welcome> { inclusive = true }
                        }
                    },
                    onNavigateToUsernameOnboarding = { signupToken, suggestedUsername ->
                        navController.navigateUnlessOnTop(
                            Screen.SocialUsername(
                                signupToken = signupToken,
                                suggestedUsername = suggestedUsername
                            )
                        )
                    },
                    onNavigateToRegister = { navController.navigateUnlessOnTop(Screen.Register) },
                    onNavigateToLogin = { navController.navigateUnlessOnTop(Screen.Login) }
                )
            }

            screen<Screen.Login> {
                LoginScreen(
                    onNavigateToHome = {
                        navController.navigate(Screen.Main) {
                            popUpTo<Screen.Welcome> { inclusive = true }
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate(Screen.Register) {
                            popUpTo<Screen.Welcome>()
                        }
                    },
                    onNavigateToForgotPassword = { navController.navigateUnlessOnTop(Screen.ForgotPassword) },
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            screen<Screen.Register> {
                RegisterScreen(
                    onNavigateToLogin = {
                        navController.navigate(Screen.Login) {
                            popUpTo<Screen.Welcome>()
                        }
                    },
                    onNavigateToVerifyEmail = { email ->
                        navController.navigateUnlessOnTop(Screen.VerifyEmail(email))
                    },
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            screen<Screen.VerifyEmail> {
                VerifyEmailScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToHome = {
                        // 인증하면 바로 로그인되므로 인증 화면 제거
                        navController.navigate(Screen.Main) {
                            popUpTo<Screen.Welcome> { inclusive = true }
                        }
                    }
                )
            }

            screen<Screen.ForgotPassword> {
                ForgotPasswordScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToResetCode = { email ->
                        navController.navigateUnlessOnTop(Screen.ResetCode(email))
                    }
                )
            }

            screen<Screen.ResetCode> {
                ResetCodeScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToResetPassword = { resetToken ->
                        // 코드 입력 화면으로 돌아가지 않게
                        navController.navigate(Screen.ResetPassword(resetToken)) {
                            popUpTo<Screen.Login>()
                        }
                    }
                )
            }

            screen<Screen.ResetPassword> {
                ResetPasswordScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToLogin = {
                        // 비밀번호 재설정 화면을 모두 닫고 로그인으로
                        navController.popBackStack(Screen.Login, inclusive = false)
                    }
                )
            }

            screen<Screen.SocialUsername> {
                SocialUsernameScreen(
                    onNavigateToHome = {
                        navController.navigate(Screen.Main) {
                            popUpTo<Screen.Welcome> { inclusive = true }
                        }
                    },
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            // 메인
            screen<Screen.Main>(
                enterTransition = null,
                popExitTransition = pushExit
            ) {
                val currentEntry by navController.currentBackStackEntryAsState()

                MainScreen(
                    isCurrentScreen = currentEntry?.destination?.hasRoute<Screen.Main>() == true,
                    onNavigateToCreatePost = {
                        navController.navigateUnlessOnTop(Screen.CreatePost)
                    },
                    onNavigateToPostDetail = { postId ->
                        navController.navigateUnlessOnTop(Screen.PostDetail(postId))
                    },
                    onNavigateToCommentDetail = { commentId ->
                        navController.navigateUnlessOnTop(Screen.CommentDetail(commentId))
                    },
                    onNavigateToProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    },
                    onNavigateToEditPost = { postId ->
                        navController.navigateUnlessOnTop(Screen.EditPost(postId))
                    },
                    onNavigateToChat = { roomId ->
                        navController.navigateUnlessOnTop(Screen.ChatRoom(roomId.toString()))
                    },
                    onNavigateToSettings = {
                        navController.navigateUnlessOnTop(Screen.Settings)
                    },
                    onNavigateToEditProfile = {
                        navController.navigateUnlessOnTop(Screen.EditProfile)
                    },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    },
                    onNavigateToSectionDetail = { sectionType, creatorId, tagId, title ->
                        navController.navigateUnlessOnTop(
                            Screen.SectionDetail(
                                sectionType = sectionType.name,
                                creatorId = creatorId,
                                tagId = tagId,
                                title = title
                            )
                        )
                    },
                    onNavigateToCreateCommunityPost = { creatorId ->
                        navController.navigateUnlessOnTop(Screen.CreateCommunityPost(creatorId))
                    },
                    onNavigateToFollowList = { userId, displayName, initialTab, followerCount, followingCount,
                                               subscriberCount, showSubscribers ->
                        navController.navigateUnlessOnTop(
                            Screen.FollowList(
                                userId = userId,
                                displayName = displayName,
                                initialTab = initialTab,
                                followerCount = followerCount,
                                followingCount = followingCount,
                                subscriberCount = subscriberCount,
                                showSubscribers = showSubscribers,
                                isMyProfile = true
                            )
                        )
                    },
                    onNavigateToMembershipManage = {
                        navController.navigateUnlessOnTop(Screen.MembershipManage)
                    },
                    onNavigateToMySubscriptions = {
                        navController.navigateUnlessOnTop(Screen.MySubscriptions)
                    },
                    onNavigateToPoint = {
                        navController.navigateUnlessOnTop(Screen.Point)
                    },
                    onNavigateToCoupon = {
                        navController.navigateUnlessOnTop(Screen.MyCoupons)
                    },
                    onNavigateToCouponManage = {
                        navController.navigateUnlessOnTop(Screen.CouponManage)
                    },
                    onNavigateToMyReviews = {
                        navController.navigateUnlessOnTop(Screen.MyReviews)
                    },
                    onNavigateToAddress = {
                        navController.navigateUnlessOnTop(Screen.AddressManage)
                    },
                    onNavigateToWishlist = {
                        navController.navigateUnlessOnTop(Screen.Wishlist)
                    },
                    onNavigateToCart = {
                        navController.navigateUnlessOnTop(Screen.Cart)
                    },
                    onNavigateToMyOrders = {
                        navController.navigateUnlessOnTop(Screen.MyOrders)
                    },
                    onNavigateToMyProducts = {
                        navController.navigateUnlessOnTop(Screen.MyProducts)
                    },
                    onNavigateToSalesManage = {
                        navController.navigateUnlessOnTop(Screen.SalesManage)
                    },
                    onNavigateToNotifications = {
                        navController.navigateUnlessOnTop(Screen.Notifications)
                    }
                )
            }

            screen<Screen.Notifications> {
                NotificationScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToPostDetail = { postId, highlightCommentId ->
                        navController.navigateUnlessOnTop(Screen.PostDetail(postId, highlightCommentId))
                    },
                    onNavigateToCommentDetail = { commentId, highlightReplyId ->
                        navController.navigateUnlessOnTop(
                            Screen.CommentDetail(
                                commentId,
                                highlightAnchor = highlightReplyId == null,
                                highlightReplyId = highlightReplyId
                            )
                        )
                    },
                    onNavigateToProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    },
                    onNavigateToOrderDetail = { orderId ->
                        navController.navigateUnlessOnTop(Screen.OrderDetail(orderId))
                    },
                    onNavigateToChatRoom = { roomId ->
                        navController.navigateUnlessOnTop(Screen.ChatRoom(roomId.toString()))
                    },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    },
                    onNavigateToPoint = {
                        navController.navigateUnlessOnTop(Screen.Point)
                    },
                    onNavigateToCreatorApplication = {
                        navController.navigateUnlessOnTop(Screen.CreatorApplication)
                    },
                    onNavigateToMySubscriptions = {
                        navController.navigateUnlessOnTop(Screen.MySubscriptions)
                    },
                    onNavigateToSalesManage = {
                        navController.navigateUnlessOnTop(Screen.SalesManage)
                    },
                    onNavigateToReviewList = { productId, reviewId ->
                        navController.navigateUnlessOnTop(
                            Screen.ReviewList(
                                productId,
                                highlightReviewId = reviewId
                            )
                        )
                    }
                )
            }

            // 피드
            screen<Screen.PostDetail>(
                deepLinks = contentDeepLinks<Screen.PostDetail>(DeepLinks.PATH_POST)
            ) {
                PostDetailScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToUserProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    },
                    onNavigateToCommentDetail = { commentId ->
                        navController.navigateUnlessOnTop(Screen.CommentDetail(commentId))
                    },
                    onNavigateToEditPost = { postId ->
                        navController.navigateUnlessOnTop(Screen.EditPost(postId))
                    },
                    onNavigateToReply = { postId, parentCommentId ->
                        navController.navigateUnlessOnTop(Screen.Reply(postId, parentCommentId))
                    },
                    onNavigateToChatRoom = { roomId ->
                        navController.navigateUnlessOnTop(Screen.ChatRoom(roomId.toString()))
                    }
                )
            }

            screen<Screen.CommentDetail> {
                CommentDetailScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToUserProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    },
                    onNavigateToCommentDetail = { commentId ->
                        navController.navigateUnlessOnTop(Screen.CommentDetail(commentId))
                    },
                    onNavigateToPost = { postId ->
                        navController.navigateUnlessOnTop(Screen.PostDetail(postId))
                    },
                    onNavigateToEditPost = { postId ->
                        navController.navigateUnlessOnTop(Screen.EditPost(postId))
                    },
                    onNavigateToReply = { postId, parentCommentId ->
                        navController.navigateUnlessOnTop(Screen.Reply(postId, parentCommentId))
                    }
                )
            }

            modalScreen<Screen.CreatePost> {
                CreatePostScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            modalScreen<Screen.EditPost> {
                CreatePostScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            modalScreen<Screen.CreateCommunityPost> {
                CreatePostScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            modalScreen<Screen.Reply> {
                ReplyScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    }
                )
            }

            // 프로필
            screen<Screen.UserProfile>(
                deepLinks = contentDeepLinks<Screen.UserProfile>(DeepLinks.PATH_PROFILE)
            ) {
                UserProfileScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToPostDetail = { postId ->
                        navController.navigateUnlessOnTop(Screen.PostDetail(postId))
                    },
                    onNavigateToEditPost = { postId ->
                        navController.navigateUnlessOnTop(Screen.EditPost(postId))
                    },
                    onNavigateToCommentDetail = { commentId ->
                        navController.navigateUnlessOnTop(Screen.CommentDetail(commentId))
                    },
                    onNavigateToUserProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    },
                    onNavigateToMessage = { roomId ->
                        navController.navigateUnlessOnTop(Screen.ChatRoom(roomId = roomId.toString()))
                    },
                    onNavigateToNewChat = { targetUserId, username, displayName, avatarUrl, role, isBlockedByMe, isBlockedByOther ->
                        navController.navigateUnlessOnTop(
                            Screen.ChatRoom(
                                roomId = "0",
                                targetUserId = targetUserId,
                                targetUsername = username,
                                targetDisplayName = displayName,
                                targetAvatarUrl = avatarUrl,
                                targetRole = role,
                                targetBlockedByMe = isBlockedByMe,
                                targetBlockedByOther = isBlockedByOther
                            )
                        )
                    },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    },
                    onNavigateToSectionDetail = { sectionType, creatorId, tagId, title ->
                        navController.navigateUnlessOnTop(
                            Screen.SectionDetail(
                                sectionType = sectionType.name,
                                creatorId = creatorId,
                                tagId = tagId,
                                title = title
                            )
                        )
                    },
                    onNavigateToCreateCommunityPost = { creatorId ->
                        navController.navigateUnlessOnTop(Screen.CreateCommunityPost(creatorId))
                    },
                    onNavigateToFollowList = { userId, displayName, initialTab, followerCount, followingCount,
                                               subscriberCount, showSubscribers ->
                        navController.navigateUnlessOnTop(
                            Screen.FollowList(
                                userId = userId,
                                displayName = displayName,
                                initialTab = initialTab,
                                followerCount = followerCount,
                                followingCount = followingCount,
                                subscriberCount = subscriberCount,
                                showSubscribers = showSubscribers,
                                isMyProfile = showSubscribers  // 구독자 탭은 내 프로필에만 있음
                            )
                        )
                    },
                    onNavigateToEditProfile = {
                        navController.navigateUnlessOnTop(Screen.EditProfile)
                    }
                )
            }

            screen<Screen.FollowList> {
                FollowListScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToUserProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    },
                    onNavigateToNewChat = { targetUserId, username, displayName, avatarUrl, role ->
                        navController.navigateUnlessOnTop(
                            Screen.ChatRoom(
                                roomId = "0",
                                targetUserId = targetUserId,
                                targetUsername = username,
                                targetDisplayName = displayName,
                                targetAvatarUrl = avatarUrl,
                                targetRole = role
                            )
                        )
                    }
                )
            }

            screen<Screen.SectionDetail> { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.SectionDetail>()
                SectionDetailScreen(
                    sectionType = SectionType.valueOf(route.sectionType),
                    creatorId = route.creatorId,
                    tagId = route.tagId,
                    title = route.title,
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToPostDetail = { postId ->
                        navController.navigateUnlessOnTop(Screen.PostDetail(postId))
                    },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    }
                )
            }

            screen<Screen.EditProfile>(
                enterTransition = null,
                popExitTransition = pushExit
            ) {
                EditProfileScreen(onNavigateBack = dropUnlessStarted { navController.popBackStack() })
            }

            // 채팅
            screen<Screen.ChatRoom> {
                ChatRoomScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToUserProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    },
                    onNavigateToPostDetail = { postId ->
                        navController.navigateUnlessOnTop(Screen.PostDetail(postId))
                    },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    }
                )
            }

            screen<Screen.ArchivedChats> {
                ArchivedChatsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToChatRoom = { roomId ->
                        navController.navigateUnlessOnTop(Screen.ChatRoom(roomId.toString()))
                    }
                )
            }

            // 상품
            screen<Screen.ProductDetail>(
                deepLinks = contentDeepLinks<Screen.ProductDetail>(DeepLinks.PATH_PRODUCT)
            ) {
                ProductDetailScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToCart = {
                        navController.navigateUnlessOnTop(Screen.Cart)
                    },
                    onNavigateToDirectCheckout = { productId, quantity ->
                        navController.navigateUnlessOnTop(Screen.Checkout(directProductId = productId, directQuantity = quantity))
                    },
                    onNavigateToReviewList = { productId ->
                        navController.navigateUnlessOnTop(Screen.ReviewList(productId))
                    },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    },
                    onNavigateToUserProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    },
                    onNavigateToChatRoom = { roomId ->
                        navController.navigateUnlessOnTop(Screen.ChatRoom(roomId.toString()))
                    }
                )
            }

            screen<Screen.Wishlist> {
                WishlistScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToCart = {
                        navController.navigateUnlessOnTop(Screen.Cart)
                    },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    }
                )
            }

            // 장바구니·주문
            screen<Screen.Cart> {
                CartScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToCheckout = { selectedItemIds ->
                        navController.navigateUnlessOnTop(Screen.Checkout(selectedItemIds))
                    },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    },
                    onNavigateToUserProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    }
                )
            }

            screen<Screen.Checkout> { backStackEntry ->
                val isDirect = backStackEntry.toRoute<Screen.Checkout>().directProductId != null
                CheckoutScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToAddressManage = {
                        navController.navigateUnlessOnTop(Screen.AddressManage)
                    },
                    onNavigateToOrderComplete = { orderId, orderNumber ->
                        // 결제한 화면으로 돌아가지 않게
                        navController.navigate(Screen.OrderComplete(orderId, orderNumber)) {
                            if (isDirect) {
                                popUpTo<Screen.Checkout> { inclusive = true }
                            } else {
                                popUpTo<Screen.Cart> { inclusive = true }
                            }
                        }
                    }
                )
            }

            screen<Screen.OrderComplete> { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.OrderComplete>()
                OrderCompleteScreen(
                    orderId = route.orderId,
                    orderNumber = route.orderNumber,
                    onNavigateToOrderDetail = { id ->
                        navController.navigate(Screen.OrderDetail(id)) {
                            popUpTo<Screen.OrderComplete> { inclusive = true }
                        }
                    },
                    onNavigateToHome = {
                        navController.navigate(Screen.Main) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                )
            }

            screen<Screen.OrderDetail> {
                OrderDetailScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    },
                    onNavigateToCart = {
                        navController.navigateUnlessOnTop(Screen.Cart)
                    },
                    onNavigateToCreateReview = { productId, orderId, productName, productImageUrl ->
                        navController.navigateUnlessOnTop(
                            Screen.CreateReview(
                                productId = productId,
                                orderId = orderId,
                                productName = productName,
                                productImageUrl = productImageUrl ?: ""
                            )
                        )
                    }
                )
            }

            screen<Screen.MyOrders> {
                OrderListScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToOrderDetail = { orderId ->
                        navController.navigateUnlessOnTop(Screen.OrderDetail(orderId))
                    },
                    onNavigateToCart = {
                        navController.navigateUnlessOnTop(Screen.Cart)
                    },
                    onNavigateToCreateReview = { productId, orderId, productName, productImageUrl ->
                        navController.navigateUnlessOnTop(
                            Screen.CreateReview(
                                productId = productId,
                                orderId = orderId,
                                productName = productName,
                                productImageUrl = productImageUrl ?: ""
                            )
                        )
                    }
                )
            }

            // 리뷰
            screen<Screen.ReviewList> {
                ReviewListScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToEditReview = { productId, orderId, productName, productImageUrl, reviewId, rating, content ->
                        navController.navigateUnlessOnTop(
                            Screen.CreateReview(
                                productId = productId,
                                orderId = orderId,
                                productName = productName,
                                productImageUrl = productImageUrl ?: "",
                                reviewId = reviewId,
                                rating = rating,
                                content = content
                            )
                        )
                    }
                )
            }

            screen<Screen.MyReviews> {
                MyReviewsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    },
                    onNavigateToEditReview = { productId, orderId, productName, productImageUrl, reviewId, rating, content ->
                        navController.navigateUnlessOnTop(
                            Screen.CreateReview(
                                productId = productId,
                                orderId = orderId,
                                productName = productName,
                                productImageUrl = productImageUrl ?: "",
                                reviewId = reviewId,
                                rating = rating,
                                content = content
                            )
                        )
                    }
                )
            }

            modalScreen<Screen.CreateReview> {
                CreateReviewScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onReviewSaved = { navController.popBackStack() }
                )
            }

            // 멤버십·구독
            screen<Screen.MembershipManage> {
                MembershipManageScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            screen<Screen.MySubscriptions> {
                MySubscriptionsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToCreatorProfile = { creatorId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(creatorId))
                    }
                )
            }

            // 포인트·쿠폰
            screen<Screen.Point> {
                PointScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            screen<Screen.MyCoupons> {
                MyCouponsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            // 주소
            screen<Screen.AddressManage> {
                AddressManageScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToCreate = { zipCode, address ->
                        navController.navigateUnlessOnTop(
                            Screen.AddressDetail(
                                zipCode = zipCode,
                                address = address
                            )
                        )
                    },
                    onNavigateToEdit = { addressId ->
                        navController.navigateUnlessOnTop(Screen.AddressDetail(addressId = addressId))
                    }
                )
            }

            screen<Screen.AddressDetail> {
                AddressDetailScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onSaveSuccess = { navController.popBackStack() }
                )
            }

            // 크리에이터
            screen<Screen.CreatorApplication> {
                CreatorApplicationScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            screen<Screen.MyProducts> {
                MyProductsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToCreateProduct = {
                        navController.navigateUnlessOnTop(Screen.CreateProduct())
                    },
                    onNavigateToEditProduct = { productId ->
                        navController.navigateUnlessOnTop(Screen.CreateProduct(productId))
                    },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    }
                )
            }

            modalScreen<Screen.CreateProduct> {
                CreateProductScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onSaveSuccess = { navController.popBackStack() }
                )
            }

            screen<Screen.SalesManage> {
                SalesManageScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToSalesStats = { navController.navigateUnlessOnTop(Screen.SalesStats) }
                )
            }

            screen<Screen.SalesStats> {
                SalesStatsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToProductDetail = { productId ->
                        navController.navigateUnlessOnTop(Screen.ProductDetail(productId))
                    }
                )
            }

            screen<Screen.CouponManage> {
                CouponManageScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            // 설정
            screen<Screen.Settings> {
                SettingsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToNotificationSettings = {
                        navController.navigateUnlessOnTop(Screen.NotificationSettings)
                    },
                    onNavigateToSavedPosts = {
                        navController.navigateUnlessOnTop(Screen.SavedPosts)
                    },
                    onNavigateToLikedPosts = {
                        navController.navigateUnlessOnTop(Screen.LikedPosts)
                    },
                    onNavigateToArchivedChats = {
                        navController.navigateUnlessOnTop(Screen.ArchivedChats)
                    },
                    onNavigateToBlockedProfiles = {
                        navController.navigateUnlessOnTop(Screen.BlockedProfiles)
                    },
                    onNavigateToPaymentMethods = {
                        navController.navigateUnlessOnTop(Screen.PaymentMethods)
                    },
                    onNavigateToInfo = {
                        navController.navigateUnlessOnTop(Screen.Info)
                    },
                    onNavigateToLogin = {
                        navController.navigate(Screen.Welcome) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                )
            }

            screen<Screen.NotificationSettings> {
                NotificationSettingsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToCreatorNotifications = { navController.navigateUnlessOnTop(Screen.CreatorNotifications) }
                )
            }

            screen<Screen.CreatorNotifications> {
                CreatorNotificationsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            screen<Screen.SavedPosts> {
                SavedPostsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToPostDetail = { postId ->
                        navController.navigateUnlessOnTop(Screen.PostDetail(postId))
                    },
                    onNavigateToCommentDetail = { commentId ->
                        navController.navigateUnlessOnTop(Screen.CommentDetail(commentId))
                    },
                    onNavigateToUserProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    },
                    onNavigateToEditPost = { postId ->
                        navController.navigateUnlessOnTop(Screen.EditPost(postId))
                    },
                    onNavigateToChatRoom = { roomId ->
                        navController.navigateUnlessOnTop(Screen.ChatRoom(roomId.toString()))
                    }
                )
            }

            screen<Screen.LikedPosts> {
                LikedPostsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToPostDetail = { postId ->
                        navController.navigateUnlessOnTop(Screen.PostDetail(postId))
                    },
                    onNavigateToCommentDetail = { commentId ->
                        navController.navigateUnlessOnTop(Screen.CommentDetail(commentId))
                    },
                    onNavigateToUserProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    },
                    onNavigateToEditPost = { postId ->
                        navController.navigateUnlessOnTop(Screen.EditPost(postId))
                    },
                    onNavigateToChatRoom = { roomId ->
                        navController.navigateUnlessOnTop(Screen.ChatRoom(roomId.toString()))
                    }
                )
            }

            screen<Screen.BlockedProfiles> {
                BlockedProfilesScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToUserProfile = { userId ->
                        navController.navigateUnlessOnTop(Screen.UserProfile(userId))
                    }
                )
            }

            screen<Screen.PaymentMethods> {
                PaymentMethodsScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }

            screen<Screen.Info> {
                InfoScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() },
                    onNavigateToOpenSourceLicenses = {
                        navController.navigateUnlessOnTop(Screen.OpenSourceLicenses)
                    }
                )
            }

            screen<Screen.OpenSourceLicenses> {
                OpenSourceLicensesScreen(
                    onNavigateBack = dropUnlessStarted { navController.popBackStack() }
                )
            }
        }
    }
}

/** 뷰어의 반응 버튼과 상세 시트 */
@Composable
fun rememberViewerContentLayer(navController: NavHostController): ViewerContentLayer = remember(navController) {
    FeedViewerLayer(
        FeedViewerNavigation(
            onNavigateToUserProfile = { userId -> navController.navigateUnlessOnTop(Screen.UserProfile(userId)) },
            onNavigateToCommentDetail = { commentId -> navController.navigateUnlessOnTop(Screen.CommentDetail(commentId)) },
            onNavigateToPost = { postId -> navController.navigateUnlessOnTop(Screen.PostDetail(postId)) },
            onNavigateToEditPost = { postId -> navController.navigateUnlessOnTop(Screen.EditPost(postId)) },
            onNavigateToReply = { postId, parentCommentId -> navController.navigateUnlessOnTop(Screen.Reply(postId, parentCommentId)) },
            onNavigateToChatRoom = { roomId -> navController.navigateUnlessOnTop(Screen.ChatRoom(roomId.toString())) }
        )
    )
}

/** 예측형 뒤로가기가 되는 일반 화면 */
private inline fun <reified T : Any> NavGraphBuilder.screen(
    deepLinks: List<NavDeepLink> = emptyList(),
    noinline enterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition?)? = { slideInLeft() },
    noinline exitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition?)? = pushExit,
    noinline popEnterTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition?)? = pushPopEnter,
    noinline popExitTransition: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition?)? = { slideOutRight() },
    noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) = composable<T>(
    deepLinks = deepLinks,
    enterTransition = enterTransition,
    exitTransition = exitTransition,
    popEnterTransition = popEnterTransition,
    popExitTransition = popExitTransition
) { entry ->
    PredictiveBackLayer(entry) { content(entry) }
}

/** 아래에서 올라오는 모달 화면 */
private inline fun <reified T : Any> NavGraphBuilder.modalScreen(
    noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) = screen<T>(
    enterTransition = { slideInUp() },
    exitTransition = { slideOutUp() },
    popEnterTransition = { slideInDown() },
    popExitTransition = { slideOutDown() },
    content = content
)

/** 같은 화면이 연달아 열리지 않게 */
fun NavHostController.navigateUnlessOnTop(route: Screen) {
    val top = currentBackStackEntry
    val isSameOnTop = top != null &&
        top.destination.hasRoute(route::class) &&
        runCatching { top.toRoute<Screen>(route::class) }.getOrNull() == route
    if (!isSameOnTop) navigate(route)
}
