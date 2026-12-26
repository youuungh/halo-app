package com.ninezero.halo.core.ui.components.snackbar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val NoticeHeight = 34.dp
private val NoticeTopGap = 8.dp
private val IndicatorSize = 40.dp
private const val NOTICE_MILLIS = 3_000L

// 한 줄이면 알약, 두 줄이면 크게 둥근 사각형
private val NoticeShape = RoundedCornerShape(20.dp)

/** 새로고침 실패 같은 시스템 안내인지 여부 */
internal val SnackbarData.isSystem: Boolean
    get() = (visuals as? CustomSnackbarVisuals)?.isSystem == true

/** 새로고침 동그라미가 펼쳐지는 톱바 아래 안내 */
@Composable
internal fun SystemNotice(
    hostState: SnackbarHostState,
    hazeState: HazeState,
    pullState: PullToRefreshState,
    isRefreshing: Boolean,
    motion: SystemNoticeMotion,
    modifier: Modifier = Modifier
) {
    // 이 안내가 있으면 스낵바는 시스템 안내를 표시하지 않음
    val relay = LocalSnackbarRelay.current
    DisposableEffect(relay, hostState) {
        relay.registerNotice(hostState)
        onDispose { relay.unregisterNotice(hostState) }
    }

    val current = hostState.currentSnackbarData?.takeIf { it.isSystem }
    // 사라지는 동안 보여 줄 내용
    var shown by remember { mutableStateOf<SnackbarData?>(null) }
    LaunchedEffect(current) {
        if (current != null) {
            motion.prepare(isReplacing = shown != null, pullFraction = pullState.distanceFraction)
            shown = current
            motion.show()
        } else if (shown != null) {
            motion.hide()
            shown = null
        }
    }

    val accessibilityManager = LocalAccessibilityManager.current
    LaunchedEffect(current) {
        if (current == null) return@LaunchedEffect
        delay(
            accessibilityManager?.calculateRecommendedTimeoutMillis(NOTICE_MILLIS, containsText = true) ?: NOTICE_MILLIS
        )
        current.dismiss()
    }

    // 다시 당기면 안내 닫기
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            motion.hidesIndicator = false
            hostState.currentSnackbarData?.takeIf { it.isSystem }?.dismiss()
        }
    }
    LaunchedEffect(motion.hidesIndicator) {
        if (motion.hidesIndicator) {
            snapshotFlow { pullState.distanceFraction }.first { it <= 0f }
            motion.hidesIndicator = false
        }
    }

    val data = shown ?: return
    val circleColor = MaterialTheme.colorScheme.surface
    val arcColor = MaterialTheme.colorScheme.onSurface
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            modifier = Modifier
                .noticePosition(motion)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .graphicsLayer { alpha = motion.alpha.value }
                .snackbarGlass(hazeState, NoticeShape)
                .drawWithContent {
                    drawContent()
                    drawIndicator(circleColor, arcColor, alpha = 1f - motion.tone.value)
                }
                .noticeSize(motion)
        ) {
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .graphicsLayer { alpha = motion.contentAlpha.value }
                    .heightIn(min = NoticeHeight)
                    .padding(horizontal = 17.dp, vertical = 9.dp)
            )
        }
    }
}

/** 동그라미에서 알약으로 바뀌는 애니메이션, 단위 dp */
@Stable
internal class SystemNoticeMotion {
    val ball = Animatable(0f)  // 펼쳐지기 전 동그라미 지름
    val expand = Animatable(0f)
    val settle = Animatable(0f)  // 시작 위치에서 최종 위치까지
    val tone = Animatable(1f)  // 0이면 새로고침 동그라미, 1이면 안내 유리
    val contentAlpha = Animatable(0f)
    val alpha = Animatable(0f)

    var startCenter = 0f
        private set
    var fullHeight = 0

    /** 안내가 뜨는 동안 원래 동그라미를 숨길지 여부 */
    var hidesIndicator by mutableStateOf(false)

    suspend fun prepare(isReplacing: Boolean, pullFraction: Float) {
        contentAlpha.snapTo(0f)
        if (isReplacing) {
            expand.snapTo(0f)
            return
        }
        // 새로고침 표시가 내려온 위치에서 시작
        val maxDistance = PullToRefreshDefaults.IndicatorMaxDistance.value
        val takesIndicator = pullFraction * maxDistance >= IndicatorSize.value / 2f
        hidesIndicator = takesIndicator
        startCenter = if (takesIndicator) {
            pullFraction * maxDistance - IndicatorSize.value / 2f
        } else {
            NoticeTopGap.value + NoticeHeight.value / 2f
        }
        ball.snapTo(if (takesIndicator) IndicatorSize.value else 0f)
        tone.snapTo(if (takesIndicator) 0f else 1f)
        expand.snapTo(0f)
        settle.snapTo(0f)
        alpha.snapTo(1f)
    }

    suspend fun show() = coroutineScope {
        launch { alpha.animateTo(1f, tween(100)) }
        launch { tone.animateTo(1f, tween(140)) }
        launch { settle.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 324f)) }
        launch { ball.animateTo(NoticeHeight.value, spring(dampingRatio = 0.7f, stiffness = 1156f)) }
        // 살짝 작아졌다가 옆으로 펼쳐짐
        launch {
            delay(if (tone.value < 1f) 100 else 170)
            launch { expand.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 256f)) }
            contentAlpha.animateTo(1f, tween(durationMillis = 140, delayMillis = 110))
        }
    }

    suspend fun hide() = coroutineScope {
        startCenter = NoticeTopGap.value
        launch { contentAlpha.animateTo(0f, tween(70)) }
        launch { expand.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = 529f)) }
        // 동그라미로 돌아간 뒤 작아지며 올라감
        launch {
            delay(200)
            launch { settle.animateTo(0f, spring(dampingRatio = 1f, stiffness = 324f)) }
            launch { ball.animateTo(0f, tween(180)) }
            alpha.animateTo(0f, tween(durationMillis = 80, delayMillis = 100))
        }
    }
}

/** 시작 위치에서 최종 위치로 이동, 높이는 0 */
private fun Modifier.noticePosition(motion: SystemNoticeMotion): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, 0) {
        val rest = NoticeTopGap.toPx() + motion.fullHeight / 2f
        val center = lerp(motion.startCenter.dp.toPx(), rest, motion.settle.value)
        placeable.place(0, (center - placeable.height / 2f).roundToInt())
    }
}

/** 내용 크기는 그대로, 바깥 크기만 늘림 */
private fun Modifier.noticeSize(motion: SystemNoticeMotion): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(
        constraints.copy(minWidth = 0, minHeight = 0, maxWidth = (constraints.maxWidth - 32.dp.roundToPx()).coerceAtLeast(0))
    )
    motion.fullHeight = placeable.height
    val ball = motion.ball.value.dp.toPx()
    val expand = motion.expand.value
    val width = lerp(ball, placeable.width.toFloat(), expand).roundToInt().coerceAtLeast(0)
    // 빠르게 펼쳐질 때 얇아짐
    val squeeze = (motion.expand.velocity * 0.02f).coerceIn(-0.1f, 0.2f)
    val height = (lerp(ball, placeable.height.toFloat(), expand.coerceIn(0f, 1f)) * (1f - squeeze)).roundToInt().coerceAtLeast(0)
    layout(width, height) { placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2) }
}

/** 안내 유리로 바뀌기 전 새로고침 동그라미 */
private fun DrawScope.drawIndicator(circle: Color, arc: Color, alpha: Float) {
    if (alpha <= 0f) return
    drawRoundRect(circle, cornerRadius = CornerRadius(size.minDimension / 2f), alpha = alpha)
    val radius = 6.75.dp.toPx()
    drawArc(
        color = arc,
        startAngle = -90f,
        sweepAngle = 260f,
        useCenter = false,
        topLeft = center - Offset(radius, radius),
        size = Size(radius * 2f, radius * 2f),
        alpha = alpha,
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
    )
}
