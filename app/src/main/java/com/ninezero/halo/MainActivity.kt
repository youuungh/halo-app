package com.ninezero.halo

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.os.BundleCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.ninezero.halo.core.datastore.ThemeMode
import com.ninezero.halo.core.deeplink.DeepLinks
import com.ninezero.halo.core.ui.components.snackbar.LocalSnackbarRelay
import com.ninezero.halo.core.ui.components.snackbar.SnackbarRelay
import com.ninezero.halo.core.ui.components.viewer.LocalViewerContentLayer
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.feature.feed.presentation.report.ReportHost
import com.ninezero.halo.feature.notification.domain.model.NotificationDestination
import com.ninezero.halo.feature.notification.domain.model.resolveNotificationDestination
import com.ninezero.halo.feature.notification.fcm.FcmNotificationHelper
import com.ninezero.halo.feature.notification.presentation.banner.NotificationBanner
import com.ninezero.halo.feature.notification.presentation.banner.NotificationBannerHost
import com.ninezero.halo.navigation.HaloNavGraph
import com.ninezero.halo.navigation.Screen
import com.ninezero.halo.navigation.navigateUnlessOnTop
import com.ninezero.halo.navigation.rememberViewerContentLayer
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import timber.log.Timber

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    companion object {
        private const val KEY_PENDING_DEEP_LINK = "pending_deep_link"
    }

    private val viewModel: MainActivityViewModel by viewModels()

    private var navController: NavHostController? = null

    // 화면이 준비되기 전에 온 알림·링크
    private var pendingNewIntent: Intent? = null

    // 미로그인 딥링크, 로그인 후 재개
    private var pendingDeepLink: Uri? = null

    // Android 13+ 알림 권한
    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private var notificationPermissionRequested = false  // 같은 프로세스에서 중복 요청 방지

    private var startDestination by mutableStateOf<Screen?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // 재생성돼도 로그인 대기 딥링크 유지
        savedInstanceState?.let {
            pendingDeepLink = BundleCompat.getParcelable(it, KEY_PENDING_DEEP_LINK, Uri::class.java)
        }

        splashScreen.setKeepOnScreenCondition { startDestination == null || viewModel.themeMode.value == null }

        lifecycleScope.launch {
            val loggedIn = viewModel.hasToken()
            if (!loggedIn) {
                // 콜드 스타트 딥링크는 data를 비워 자동 처리 차단
                intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data
                    ?.takeIf { DeepLinks.isContentUri(it) }
                    ?.also {
                        intent.data = null
                        pendingDeepLink = it
                    }
            }
            startDestination = if (loggedIn) Screen.Main else Screen.Welcome
        }

        enableEdgeToEdge()
        setContent {
            val themeMode = viewModel.themeMode.collectAsState().value ?: return@setContent

            val darkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                )
                onDispose {}
            }

            HaloTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val destination = startDestination
                    if (destination != null) {
                        val controller = rememberNavController()
                        navController = controller

                        LaunchedEffect(controller) {
                            // 복원된 액티비티면 원래 인텐트 무시
                            if (savedInstanceState == null) handleNotificationIntent(intent, controller)
                            pendingNewIntent?.let { pending ->
                                pendingNewIntent = null
                                handleNewIntent(pending, controller)
                            }
                        }

                        LaunchedEffect(controller) {
                            controller.currentBackStackEntryFlow.collect { entry ->
                                if (entry.destination.hasRoute<Screen.Main>()) {
                                    ensureNotificationPermission()
                                }
                            }
                        }

                        // 미로그인 딥링크 재개
                        LaunchedEffect(controller) {
                            controller.currentBackStackEntryFlow.collect { entry ->
                                if (entry.destination.hasRoute<Screen.Main>()) {
                                    pendingDeepLink?.let { uri ->
                                        pendingDeepLink = null
                                        navigateToContentLink(controller, uri)
                                    }
                                }
                            }
                        }

                        LaunchedEffect(controller) {
                            // 화면은 복원됐는데 로그아웃 상태면 첫 화면으로
                            val restoredMain = runCatching { controller.getBackStackEntry<Screen.Main>() }.isSuccess
                            if (savedInstanceState != null && restoredMain && !viewModel.hasToken()) {
                                controller.navigate(Screen.Welcome) { popUpTo(0) { inclusive = true } }
                            }
                            viewModel.sessionExpired.collect {
                                controller.navigate(Screen.Welcome) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }

                        // 전역 overscroll 제거
                        CompositionLocalProvider(
                            LocalOverscrollFactory provides null,
                            LocalSnackbarRelay provides remember { SnackbarRelay() },
                            LocalViewerContentLayer provides rememberViewerContentLayer(controller)
                        ) {
                            NotificationBannerHost(onOpen = { openBanner(it, controller) }) {
                                ReportHost {
                                    HaloNavGraph(
                                        navController = controller,
                                        startDestination = destination
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pendingDeepLink?.let { outState.putParcelable(KEY_PENDING_DEEP_LINK, it) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val controller = navController
        if (controller == null) {
            pendingNewIntent = intent
            return
        }
        handleNewIntent(intent, controller)
    }

    private fun handleNewIntent(intent: Intent, controller: NavHostController) {
        val contentUri = intent.takeIf { it.action == Intent.ACTION_VIEW }?.data
            ?.takeIf { DeepLinks.isContentUri(it) }
        if (contentUri != null) {
            lifecycleScope.launch {
                if (viewModel.hasToken()) {
                    navigateToContentLink(controller, contentUri)
                } else {
                    pendingDeepLink = contentUri
                }
            }
        } else {
            handleNotificationIntent(intent, controller)
        }
    }

    // 실행 중 딥링크는 현재 스택 위에 쌓음
    private fun navigateToContentLink(navController: NavHostController, uri: Uri) {
        try {
            navController.navigate(uri)
        } catch (e: IllegalArgumentException) {
            Timber.w(e, "처리되지 않은 딥링크: $uri")
        }
    }

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (notificationPermissionRequested) return
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionRequested = true
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun handleNotificationIntent(intent: Intent?, navController: NavHostController) {
        if (intent == null) return

        if (!viewModel.isLoggedIn) return  // 로그아웃 상태면 알림 탭 무시

        intent.getStringExtra(FcmNotificationHelper.EXTRA_SUMMARY_GROUP)?.let {
            intent.removeExtra(FcmNotificationHelper.EXTRA_SUMMARY_GROUP)
            runCatching { navController.navigate(Screen.Notifications) { launchSingleTop = true } }
                .onFailure { error -> Timber.e(error, "요약 알림 화면 이동 실패") }
            return
        }

        // 누른 알림은 읽음 처리
        val notificationType = intent.getStringExtra(FcmNotificationHelper.KEY_TYPE)
        val targetType = intent.getStringExtra(FcmNotificationHelper.KEY_TARGET_TYPE)
        val targetId = intent.getStringExtra(FcmNotificationHelper.KEY_TARGET_ID)?.toIntOrNull()
        val notificationId = intent.getStringExtra(FcmNotificationHelper.KEY_NOTIFICATION_ID)?.toIntOrNull()
        intent.removeExtra(FcmNotificationHelper.KEY_NOTIFICATION_ID)
        viewModel.markNotificationRead(notificationId, notificationType, targetId)
        val deepLink = intent.getStringExtra(FcmNotificationHelper.KEY_DEEP_LINK)

        Timber.d("FCM 딥링크: targetType=$targetType, targetId=$targetId")

        // 같은 알림 중복 처리 방지
        intent.removeExtra(FcmNotificationHelper.KEY_TYPE)
        intent.removeExtra(FcmNotificationHelper.KEY_TARGET_TYPE)
        intent.removeExtra(FcmNotificationHelper.KEY_TARGET_ID)
        intent.removeExtra(FcmNotificationHelper.KEY_DEEP_LINK)

        openNotificationTarget(navController, notificationType, targetType, targetId, deepLink)
    }

    private fun openBanner(banner: NotificationBanner, navController: NavHostController) {
        if (!viewModel.isLoggedIn) return
        viewModel.markNotificationRead(banner.notificationId, banner.type, banner.targetId)
        openNotificationTarget(navController, banner.type, banner.targetType, banner.targetId, banner.deepLink)
    }

    private fun openNotificationTarget(
        navController: NavHostController,
        notificationType: String?,
        targetType: String?,
        targetId: Int?,
        deepLink: String?
    ) {
        val destination = resolveNotificationDestination(
            targetType = targetType,
            targetId = targetId,
            deepLink = deepLink,
            notificationType = notificationType
        ) ?: return

        val route: Screen = when (destination) {
            is NotificationDestination.Post -> Screen.PostDetail(destination.postId, destination.highlightCommentId)
            is NotificationDestination.Comment -> Screen.CommentDetail(
                destination.commentId,
                highlightAnchor = destination.highlightReplyId == null,
                highlightReplyId = destination.highlightReplyId
            )
            is NotificationDestination.User -> Screen.UserProfile(destination.userId)
            is NotificationDestination.Order -> Screen.OrderDetail(destination.orderId)
            is NotificationDestination.ChatRoom -> Screen.ChatRoom(destination.roomId.toString())
            is NotificationDestination.Product -> Screen.ProductDetail(destination.productId)
            is NotificationDestination.Point -> Screen.Point
            is NotificationDestination.CreatorApplication -> Screen.CreatorApplication
            is NotificationDestination.MySubscriptions -> Screen.MySubscriptions
            is NotificationDestination.SalesManage -> Screen.SalesManage
            is NotificationDestination.ProductReviews ->
                Screen.ReviewList(destination.productId, highlightReviewId = destination.reviewId)
        }

        try {
            navController.navigateUnlessOnTop(route)
        } catch (e: Exception) {
            Timber.e(e, "알림 대상 화면 이동 실패")
        }
    }
}
