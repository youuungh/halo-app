package com.ninezero.halo.feature.notification.presentation.banner

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.modifiers.statusBarsPaddingIgnoringVisibility
import com.ninezero.halo.core.ui.components.snackbar.snackbarGlass
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.SnackbarColor
import com.ninezero.halo.feature.notification.domain.model.NotificationType
import com.ninezero.halo.feature.notification.presentation.components.NotificationTypeBadge
import com.ninezero.halo.feature.notification.presentation.components.getNotificationIconAndColor
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import kotlin.math.roundToInt

private val BannerShape = RoundedCornerShape(26.dp)
private val DismissDistance = 20.dp
private val DismissVelocity = 300.dp
private val SecondaryText = Color.White.copy(alpha = 0.78f)
private const val PRESSED_SCALE = 0.965f
private const val BANNER_MILLIS = 4_000L

/** 앱을 쓰는 중에 온 알림을 화면 위에 표시 */
@Composable
fun NotificationBannerHost(
    onOpen: (NotificationBanner) -> Unit,
    viewModel: NotificationBannerViewModel = hiltViewModel(),
    content: @Composable () -> Unit
) {
    val state by viewModel.collectAsState()
    val banner = state.banner
    val hazeState = remember { HazeState() }
    val motion = remember { NotificationBannerMotion() }

    // 사라지는 동안 보여 줄 내용
    var shown by remember { mutableStateOf<NotificationBanner?>(null) }
    LaunchedEffect(banner) {
        if (banner != null) {
            val isReplacing = shown != null
            shown = banner
            motion.show(isReplacing)
        } else if (shown != null) {
            motion.hide()
            shown = null
        }
    }

    val accessibilityManager = LocalAccessibilityManager.current
    LaunchedEffect(banner) {
        if (banner == null) return@LaunchedEffect
        delay(
            accessibilityManager?.calculateRecommendedTimeoutMillis(
                originalTimeoutMillis = BANNER_MILLIS,
                containsIcons = true,
                containsText = true,
                containsControls = true
            ) ?: BANNER_MILLIS
        )
        viewModel.onIntent(NotificationBannerIntent.Dismiss(banner))
    }

    viewModel.collectSideEffect { effect ->
        when (effect) {
            is NotificationBannerSideEffect.Open -> onOpen(effect.banner)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 배너가 떠 있을 때만 블러용 배경 기록
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (shown != null) Modifier.hazeSource(hazeState) else Modifier),
            propagateMinConstraints = true
        ) {
            content()
        }
        shown?.let {
            NotificationBannerCard(
                banner = it,
                motion = motion,
                hazeState = hazeState,
                onClick = { viewModel.onIntent(NotificationBannerIntent.Open(it)) },
                onDismiss = { viewModel.onIntent(NotificationBannerIntent.Dismiss(it)) }
            )
        }
    }
}

@Composable
private fun NotificationBannerCard(
    banner: NotificationBanner,
    motion: NotificationBannerMotion,
    hazeState: HazeState?,
    onClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (isPressed) PRESSED_SCALE else 1f, label = "bannerPress")

    Box(
        modifier = Modifier
            .slideFromTop(motion)
            .statusBarsPaddingIgnoringVisibility()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp)
            .fillMaxWidth()
            .semantics {
                liveRegion = LiveRegionMode.Polite
                dismiss {
                    onDismiss()
                    true
                }
            }
            .graphicsLayer {
                val scale = pressScale * motion.scale.value
                scaleX = scale
                scaleY = scale
            }
            .snackbarGlass(hazeState, BannerShape)
            .draggable(
                state = rememberDraggableState { delta -> scope.launch { motion.dragBy(delta) } },
                orientation = Orientation.Vertical,
                onDragStopped = { velocity ->
                    val isDismissed = with(density) {
                        motion.drag.value < -DismissDistance.toPx() || velocity < -DismissVelocity.toPx()
                    }
                    if (isDismissed) onDismiss() else motion.settle()
                }
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        AnimatedContent(
            targetState = banner,
            transitionSpec = {
                fadeIn(tween(durationMillis = 180, delayMillis = 100)) togetherWith fadeOut(tween(120)) using null
            },
            label = "bannerContent"
        ) {
            NotificationBannerContent(it)
        }
    }
}

@Composable
private fun NotificationBannerContent(banner: NotificationBanner) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .padding(start = 12.dp, top = 12.dp, end = 16.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (banner.isFromUser) SenderAvatar(banner) else TypeIcon(banner.type)

        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = banner.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "지금",
                    style = MaterialTheme.typography.labelMedium,
                    color = SecondaryText
                )
            }
            Text(
                text = banner.message,
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!banner.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = banner.imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp)),
                contentScale = ContentScale.Crop,
                error = ColorPainter(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}

@Composable
private fun SenderAvatar(banner: NotificationBanner) {
    Box {
        AsyncImage(
            model = banner.senderAvatarUrl,
            contentDescription = null,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop,
            placeholder = painterResource(R.drawable.ic_profile_placeholder),
            error = painterResource(R.drawable.ic_profile_placeholder),
            fallback = painterResource(R.drawable.ic_profile_placeholder)
        )
        if (banner.type != NotificationType.CHAT_MESSAGE) {
            NotificationTypeBadge(
                type = banner.type,
                ringColor = SnackbarColor,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 3.dp, y = 3.dp)
            )
        }
    }
}

@Composable
private fun TypeIcon(type: String) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(getNotificationIconAndColor(type).first),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = Color.White
        )
    }
}

@Stable
private class NotificationBannerMotion {
    val progress = Animatable(0f)  // 0이면 화면 위, 1이면 제자리
    val drag = Animatable(0f)
    val scale = Animatable(1f)

    suspend fun show(isReplacing: Boolean) = coroutineScope {
        if (!isReplacing) drag.snapTo(0f)
        launch { drag.animateTo(0f) }
        launch { progress.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 300f)) }
        if (isReplacing) {
            scale.animateTo(PRESSED_SCALE, tween(120))
            scale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 340f))
        }
    }

    suspend fun hide() {
        progress.animateTo(0f, tween(durationMillis = 260, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)))
        scale.snapTo(1f)
    }

    suspend fun dragBy(delta: Float) = drag.snapTo((drag.value + delta).coerceAtMost(0f))

    suspend fun settle() {
        drag.animateTo(0f, spring(dampingRatio = 0.74f, stiffness = 300f))
    }
}

/** 상태바까지 포함한 높이만큼 위에서 내려옴 */
private fun Modifier.slideFromTop(motion: NotificationBannerMotion): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) {
        placeable.place(0, (placeable.height * (motion.progress.value - 1f) + motion.drag.value).roundToInt())
    }
}

@HaloLightDarkPreview
@Composable
private fun NotificationBannerPreview() {
    HaloTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                NotificationBanner(1, NotificationType.CHAT_MESSAGE, "시온", "사진 3장을 보냈습니다", isFromUser = true),
                NotificationBanner(2, NotificationType.COMMENT, "mandu98", "댓글을 남겼습니다: 색감이 너무 예뻐요", isFromUser = true),
                NotificationBanner(3, NotificationType.SHIPPING_OUT_FOR_DELIVERY, "배송 출발", "Pip님이 보낸 상품이 곧 도착합니다", isFromUser = false)
            ).forEach { banner ->
                Box(modifier = Modifier.snackbarGlass(null, BannerShape)) { NotificationBannerContent(banner) }
            }
        }
    }
}
