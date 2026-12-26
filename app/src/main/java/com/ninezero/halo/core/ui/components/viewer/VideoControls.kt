package com.ninezero.halo.core.ui.components.viewer

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.media.VideoMuteController
import com.ninezero.halo.core.ui.theme.OnSurface
import com.ninezero.halo.core.ui.theme.ViewerSeekBubble
import com.ninezero.halo.core.util.toVideoDuration
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val ControlHeight = 44.dp

private val SeekLensWidth = 42.dp
private val SeekLensHeight = 26.dp
private val SeekLensOverhang = 6.dp
private val SeekBarOutset = 6.dp  // 렌즈가 넘치는 만큼의 여유
private val SeekDot = 9.dp
private val SeekLabelGap = 7.dp
private const val SEEK_HOLD_MILLIS = 130L  // 이보다 짧으면 탭으로 처리
private val SeekNudge = 10.dp  // 렌즈가 가까워지면 시간이 비켜나는 거리

/** 재생 버튼·시간과 막대·소리 버튼 줄 */
@Composable
internal fun VideoControls(
    playback: VideoPlayback,
    hazeState: HazeState,
    seekBar: Rect,
    onSeekBarPlaced: (Rect) -> Unit,
    onToggleMute: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PlayButton(playback = playback, hazeState = hazeState, iconSize = 20.dp, size = ControlHeight)

        val timeStyle = LocalTextStyle.current.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp,
            fontFeatureSettings = "tnum"
        )
        // 시간이 바뀌어도 막대 폭 고정
        val timeWidth = rememberTimeLabelWidth(playback.duration, timeStyle)
        val seekLift by animateFloatAsState(if (playback.isSeeking) 1f else 0f, spring(0.67f, 800f), label = "seekLift")
        // 렌즈가 가까워지면 시간을 옆으로 밀어냄
        fun Modifier.nudge(atEnd: Boolean): Modifier = graphicsLayer {
            val travel = (seekBar.width / density - SeekLensWidth.value).coerceAtLeast(0f)
            val gap = SeekLabelGap.value + travel * (if (atEnd) 1f - playback.fraction else playback.fraction)
            val push = (SeekNudge.value - gap).coerceAtLeast(0f) * seekLift
            translationX = (if (atEnd) push else -push) * 0.55f * density
            alpha = 1f - 0.45f * push / SeekNudge.value
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .height(ControlHeight)
                .viewerGlass(hazeState, corner = ControlHeight / 2)
                .padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = playback.position.toVideoDuration(),
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.End,
                style = timeStyle,
                modifier = Modifier
                    .widthIn(min = timeWidth)
                    .nudge(atEnd = false)
            )
            Spacer(modifier = Modifier.width(SeekLabelGap))
            VideoSeekBar(
                progress = playback.fraction,
                bufferedProgress = playback.bufferedFraction,
                lift = { seekLift },
                onTap = playback::seekTo,
                onSeek = playback::drag,
                onSeekFinished = playback::finishDrag,
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { onSeekBarPlaced(it.boundsInWindow()) }
            )
            Spacer(modifier = Modifier.width(SeekLabelGap))
            Text(
                text = playback.duration.toVideoDuration(),
                color = Color.White.copy(alpha = 0.6f),
                style = timeStyle,
                modifier = Modifier
                    .widthIn(min = timeWidth)
                    .nudge(atEnd = true)
            )
        }

        MuteButton(hazeState = hazeState, iconSize = 22.dp, size = ControlHeight, onClick = onToggleMute)
    }
}

@Composable
internal fun PlayButton(playback: VideoPlayback, hazeState: HazeState, iconSize: Dp, size: Dp) {
    ViewerRoundButton(
        hazeState = hazeState,
        icon = if (playback.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
        contentDescription = if (playback.isPlaying) "일시정지" else "재생",
        iconSize = iconSize,
        size = size,
        onClick = playback::togglePlay
    )
}

@Composable
internal fun MuteButton(hazeState: HazeState, iconSize: Dp, size: Dp, onClick: () -> Unit) {
    val muted = VideoMuteController.muted
    ViewerRoundButton(
        hazeState = hazeState,
        icon = if (muted) R.drawable.ic_speaker_x_mark_filled else R.drawable.ic_speaker_wave_filled,
        contentDescription = if (muted) "음소거 해제" else "음소거",
        iconSize = iconSize,
        size = size,
        onClick = onClick
    )
}

/** 재생 막대를 끌 때 따라다니는 시간 말풍선 */
@Composable
internal fun SeekTimeBubble(
    playback: VideoPlayback,
    visible: Boolean,
    seekBar: () -> Rect,
    maxWidth: () -> Int
) {
    var bubbleSize by remember { mutableStateOf(IntSize.Zero) }
    Box(
        modifier = Modifier
            .offset {
                val edge = 16.dp.roundToPx()
                val bar = seekBar()
                val x = (bar.left + seekLensCenter(bar.width, playback.fraction) - bubbleSize.width / 2f).roundToInt()
                    .coerceIn(edge, (maxWidth() - edge - bubbleSize.width).coerceAtLeast(edge))
                // 바 위 여백 10 + 말풍선 간격 10
                val y = bar.top.roundToInt() - 20.dp.roundToPx() - bubbleSize.height
                IntOffset(x, y)
            }
            .onSizeChanged { bubbleSize = it }
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .background(ViewerSeekBubble, RoundedCornerShape(15.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = playback.position.toVideoDuration(),
                    color = OnSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = LocalTextStyle.current.copy(
                        letterSpacing = 0.sp,
                        lineHeight = 15.sp,
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        ),
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

/** 잡으면 손잡이가 유리 렌즈로 뜨는 진행 막대 */
@Composable
private fun VideoSeekBar(
    progress: Float,
    bufferedProgress: Float,
    lift: () -> Float,
    onTap: (Float) -> Unit,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lensShader = remember { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) RuntimeShader(SEEK_LENS_SHADER) else null }
    // 누른 위치까지 남은 거리
    val glide = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val currentProgress by rememberUpdatedState(progress)
    val shown = { (currentProgress + glide.value).coerceIn(0f, 1f) }
    val glideTo: (Float) -> Unit = { fraction ->
        val distance = shown() - fraction
        scope.launch {
            glide.snapTo(distance)
            glide.animateTo(0f, spring(1f, 700f, 0.001f))
        }
    }
    Canvas(
        modifier = modifier
            .height(ControlHeight)
            .pointerInput(Unit) {
                val toFraction = { x: Float ->
                    val start = seekLensCenter(size.width.toFloat(), 0f)
                    ((x - start) / (size.width - start * 2f)).coerceIn(0f, 1f)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    var x = down.position.x
                    var isPressed = true
                    withTimeoutOrNull(SEEK_HOLD_MILLIS) {
                        while (isPressed && abs(x - down.position.x) < viewConfiguration.touchSlop) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            change?.consume()
                            x = change?.position?.x ?: x
                            isPressed = change?.pressed == true
                        }
                    }
                    if (!isPressed) {
                        val outset = SeekBarOutset.toPx()
                        val fraction = ((x - outset) / (size.width - outset * 2f)).coerceIn(0f, 1f)
                        glideTo(fraction)
                        onTap(fraction)
                        return@awaitEachGesture
                    }

                    glideTo(toFraction(x))
                    onSeek(toFraction(x))
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.pressed) {
                            onSeek(toFraction(change.position.x))
                            change.consume()
                        }
                    } while (change.pressed)
                    onSeekFinished()
                }
            }
            .graphicsLayer {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@graphicsLayer
                val shader = lensShader ?: return@graphicsLayer
                val q = lift()
                if (q < 0.001f) {
                    renderEffect = null
                    return@graphicsLayer
                }
                val center = lerp(
                    SeekBarOutset.toPx() + (size.width - SeekBarOutset.toPx() * 2f) * shown(),
                    seekLensCenter(size.width, shown()),
                    q
                )
                val lensX = lerp(SeekDot.toPx() / 2f, SeekLensWidth.toPx() / 2f, q)
                val lensY = lerp(SeekDot.toPx() / 2f, SeekLensHeight.toPx() / 2f, q)
                shader.setFloatUniform("lens", center, size.height / 2f, lensX, lensY)
                shader.setFloatUniform("lift", q)
                shader.setFloatUniform("unit", density)
                renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
            }
    ) {
        val q = lift()
        val outset = SeekBarOutset.toPx()
        val width = size.width - outset * 2f
        val trackHeight = lerp(4.dp.toPx(), 5.dp.toPx(), q)
        val radius = CornerRadius(trackHeight / 2f)
        val top = (size.height - trackHeight) / 2f
        val played = shown()
        val buffered = bufferedProgress.coerceIn(played, 1f)

        drawRoundRect(Color.White.copy(alpha = 0.3f), Offset(outset, top), Size(width, trackHeight), radius)
        drawRoundRect(Color.White.copy(alpha = 0.4f), Offset(outset, top), Size(width * buffered, trackHeight), radius)
        if (played > 0f) drawRoundRect(Color.White, Offset(outset, top), Size(width * played, trackHeight), radius)

        // 평소에는 작은 점, 잡으면 렌즈로 바뀜
        val dotAlpha = 1f - (q * 2.2f).coerceIn(0f, 1f)
        val center = Offset(outset + width * played, size.height / 2f)
        if (dotAlpha > 0f) drawCircle(Color.White, lerp(SeekDot.toPx() / 2f, 5.dp.toPx(), q), center, alpha = dotAlpha)
        if (lensShader == null && q > 0f) {
            // 셰이더가 없으면 반투명 칸으로 대체
            val lensSize = Size(SeekLensWidth.toPx() * q, SeekLensHeight.toPx() * q)
            val lensCenter = Offset(lerp(center.x, seekLensCenter(size.width, played), q), center.y)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.1f * q),
                topLeft = lensCenter - Offset(lensSize.width / 2f, lensSize.height / 2f),
                size = lensSize,
                cornerRadius = CornerRadius(lensSize.height / 2f)
            )
        }
    }
}

/** 가장 넓은 숫자로 계산한 시간 표시 폭 */
@Composable
private fun rememberTimeLabelWidth(duration: Long, style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(duration, style, density) {
        val widest = ('0'..'9').maxBy { measurer.measure(it.toString(), style).size.width }
        val template = duration.toVideoDuration().replace(Regex("\\d"), widest.toString())
        with(density) { measurer.measure(template, style).size.width.toDp() }
    }
}

/** 렌즈 가운데 위치 */
private fun Density.seekLensCenter(width: Float, fraction: Float): Float {
    val start = SeekBarOutset.toPx() + SeekLensWidth.toPx() / 2f - SeekLensOverhang.toPx()
    return start + (width - start * 2f) * fraction
}

private const val SEEK_LENS_SHADER = """
uniform shader content;
uniform float4 lens;
uniform float lift;
uniform float unit;

float rr(float2 q, float2 h, float r) {
    q = abs(q) - h + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float sdLens(float2 p) {
    return rr(p - lens.xy, lens.zw, min(lens.z, lens.w)) / unit;
}

half4 main(float2 coord) {
    half4 base = content.eval(coord);
    float sd = sdLens(coord);
    float coverage = clamp(0.5 - sd * unit, 0.0, 1.0);
    float under = 0.18 * lift * (1.0 - smoothstep(-6.0, 7.0, sdLens(coord - float2(0.0, 4.0 * unit))));
    half4 shaded = half4(base.rgb * (1.0 - under), base.a * (1.0 - under) + under);
    if (coverage <= 0.0) {
        return shaded;
    }
    float2 h = float2(0.5 * unit, 0.0);
    float2 n = normalize(float2(sdLens(coord + h.xy) - sdLens(coord - h.xy), sdLens(coord + h.yx) - sdLens(coord - h.yx)) + float2(1e-5));
    float2 f = (coord - lens.xy) / unit;
    float2 half_ = lens.zw / unit;
    float depth = max(-sd, 0.0);
    float y = f.y / half_.y;
    float z = clamp(1.0 - depth / 2.6, 0.0, 1.0);
    float2 q = coord;
    q.y = lens.y + (coord.y - lens.y) / (1.0 + 0.6 * z * z * abs(n.x) * lift);
    half4 c = content.eval(q);
    float upper = mix(0.055, 0.026, smoothstep(-1.0, -0.2, y));
    float lower = 0.07 + 0.03 * smoothstep(0.45, 1.0, y);
    float pool = 1.0 - smoothstep(-2.5, 2.5, rr(f - float2(0.0, half_.y * 0.55), float2(half_.x * 0.86, half_.y * 0.68), half_.y * 0.5));
    float add = mix(upper, lower, max(pool, smoothstep(0.35, 0.75, y)));
    float rim = (depth - 0.75) / 0.45;
    add += exp(-rim * rim) * mix(0.045, mix(0.12, 0.15, step(0.0, y)), smoothstep(0.35, 1.0, abs(n.y)));
    // 흰빛을 판 위에 얹고 옆 끝은 살짝 어둡게
    float white = clamp(add * 1.2 * lift, 0.0, 1.0);
    half4 lit = c + half4(white) * (1.0 - c.a);
    float dark = lift * 0.22 * (1.0 - smoothstep(0.1, 0.7, depth)) * abs(n.x);
    lit = half4(lit.rgb * (1.0 - dark), lit.a * (1.0 - dark) + dark);
    return mix(shaded, lit, coverage);
}
"""
