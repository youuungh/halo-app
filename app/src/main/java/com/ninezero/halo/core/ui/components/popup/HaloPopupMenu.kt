package com.ninezero.halo.core.ui.components.popup

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val MenuMinWidth = 168.dp
private val MenuRowHeight = 44.dp
private val MenuIconSize = 20.dp
private val MenuTextSize = 15.sp

// 메뉴 위아래 여백
private val MenuEdgePadding = 4.dp

// 그림자가 잘리지 않게 두는 여유
private val MenuWindowMargin = 48.dp

// 메뉴가 버튼보다 튀어나오는 폭
private val CoverOutset = 4.dp
private val AboveGap = 8.dp

private val GlowSpec: AnimationSpec<Float> = spring(1f, 1300f, 0.001f)
private val DimSpec: AnimationSpec<Float> = spring(1f, 230f, 0.001f)

// 라이트에서 누른 줄의 글자가 옅어지는 정도
private const val ROW_FADE = 0.4f
private val RowFadeBlend = 12.dp
private const val PICK_DELAY_MILLIS = 40L  // 누른 표시가 잠깐 보인 뒤 닫힘

// 메뉴 닫기 동작
private val LocalMenuClose = compositionLocalOf { {} }

/** 누른 버튼에서 펼쳐지는 유리 메뉴 */
@Composable
fun HaloPopupMenu(
    hazeState: HazeState,
    onDismiss: () -> Unit,
    alignment: Alignment = Alignment.TopStart,
    trigger: IntRect? = null,  // 메뉴가 나오는 버튼의 창 좌표, null이면 부모 레이아웃
    focusable: Boolean = true,  // false면 키보드와 글 선택 유지
    above: Boolean = false,  // 버튼 위쪽에 띄움
    onClosing: () -> Unit = {},  // 닫히기 시작할 때, onDismiss는 다 닫힌 뒤
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val margin = with(density) { MenuWindowMargin.roundToPx() }
    val outset = with(density) { CoverOutset.roundToPx() }
    val rowHeight = with(density) { MenuRowHeight.roundToPx() }
    val gap = if (above) with(density) { AboveGap.roundToPx() } else null
    val motion = remember { MenuMotion() }
    val scope = rememberCoroutineScope()
    val press = remember { MenuPress(scope) }
    val fadesRow = !LocalIsDarkTheme.current
    val positionProvider = remember(alignment, trigger, margin, outset, rowHeight, gap) {
        CoverPositionProvider(alignment, trigger, margin, outset, rowHeight, gap, motion)
    }
    val close: () -> Unit = remember(motion, scope) {
        {
            if (!motion.closing) {
                onClosing()
                scope.launch {
                    motion.close()
                    onDismiss()
                }
            }
        }
    }

    // 버튼 위치를 알게 되면 펼치기 시작
    LaunchedEffect(motion.trigger != null) {
        if (motion.trigger != null) motion.open()
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = close,
        properties = PopupProperties(focusable = focusable, clippingEnabled = false)
    ) {
        Box(modifier = Modifier.pointerInput(Unit) { menuGestures(motion, press, scope, margin.toFloat(), close) }) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .menuGlass(hazeState, motion, press, MenuWindowMargin, MaterialTheme.colorScheme.background)
            )
            MenuRows(
                motion = motion,
                press = press,
                fadesRow = fadesRow,
                modifier = Modifier.menuText(motion, MenuWindowMargin)
            ) {
                CompositionLocalProvider(LocalMenuClose provides close, content = content)
            }
        }
    }
}

/** 팝업 메뉴 한 줄, 누르면 동작 뒤 닫힘 */
@Composable
fun HaloPopupMenuItem(
    text: String,
    @DrawableRes icon: Int?,
    onClick: () -> Unit,
    destructive: Boolean = false,
    selected: Boolean = false,
    textStyle: TextStyle? = null,
    leading: (@Composable () -> Unit)? = null
) {
    val close = LocalMenuClose.current
    val color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .layoutId(MenuRowId(onClick))
            .fillMaxWidth()
            .heightIn(min = MenuRowHeight)
            // 터치는 메뉴에서 처리, 여기는 접근성 동작만
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick {
                    onClick()
                    close()
                    true
                }
            }
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = textStyle ?: MaterialTheme.typography.bodyMedium.copy(fontSize = MenuTextSize),
            fontWeight = if (textStyle != null) null else if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = color
        )
        Spacer(modifier = Modifier.width(12.dp))
        Spacer(modifier = Modifier.weight(1f))
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(MenuIconSize),
                tint = if (selected && !destructive) MaterialTheme.colorScheme.primary else color
            )
        }
    }
}

/** 색 선택처럼 메뉴 줄이 아닌 곳에서 닫기 */
@Composable
fun rememberHaloPopupMenuClose(): () -> Unit = LocalMenuClose.current

private class MenuRowId(val onClick: () -> Unit)

internal class MenuRow(val top: Float, val height: Float, val onClick: () -> Unit)

/** 메뉴를 누르는 손가락 위치와 빛 */
internal class MenuPress(private val scope: CoroutineScope) {
    private val brightness = Animatable(0f)
    val glow: Float get() = brightness.value

    /** 누른 위치, 메뉴 왼쪽 위 기준 */
    var finger by mutableStateOf(Offset.Zero)
        private set
    var rows: List<MenuRow> = emptyList()
    private var isLit = false

    fun rowAt(y: Float): Int = rows.indexOfFirst { y >= it.top && y < it.top + it.height }

    fun light(position: Offset) {
        finger = position
        if (isLit) return
        isLit = true
        scope.launch { brightness.animateTo(1f, GlowSpec) }
    }

    fun dim() {
        if (!isLit) return
        isLit = false
        scope.launch { brightness.animateTo(0f, DimSpec) }
    }

    /** 이 줄의 빛 세기, 위아래 [blend]만큼은 섞임 */
    fun glowOn(top: Int, height: Int, blend: Float): Float {
        val distance = abs(finger.y - top - height / 2f)
        return glow * ((height / 2f + blend / 2f - distance) / blend).coerceIn(0f, 1f)
    }
}

// 밖을 누르면 닫고, 손을 뗀 줄을 선택
private suspend fun PointerInputScope.menuGestures(
    motion: MenuMotion,
    press: MenuPress,
    scope: CoroutineScope,
    margin: Float,
    close: () -> Unit
) = awaitEachGesture {
    // 색 선택처럼 메뉴 줄이 아닌 곳은 터치를 직접 처리
    val down = awaitFirstDown()
    val menu = Rect(Offset(margin, margin), motion.size)
    if (!menu.contains(down.position)) {
        close()
        return@awaitEachGesture
    }
    val origin = Offset(margin, margin)
    var index = press.rowAt(down.position.y - margin)
    if (index < 0 || motion.closing) return@awaitEachGesture
    press.light(down.position - origin)
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
        if (change == null || change.isConsumed) {
            index = -1
            break
        }
        val position = change.position
        val outside = Offset(
            position.x - position.x.coerceIn(menu.left, menu.right),
            position.y - position.y.coerceIn(menu.top, menu.bottom)
        )
        index = if (outside == Offset.Zero) press.rowAt(position.y - margin) else -1
        if (index >= 0) press.light(position - origin) else press.dim()
        scope.launch { motion.pullTo(outside, this@menuGestures) }
        change.consume()
        if (!change.pressed) break
    }
    scope.launch { motion.pullTo(Offset.Zero, this@menuGestures) }
    val picked = press.rows.getOrNull(index)
    if (picked == null) {
        press.dim()
    } else {
        scope.launch {
            delay(PICK_DELAY_MILLIS)
            press.dim()
            picked.onClick()
            close()
        }
    }
}

// 창 크기는 그대로, 줄 위치만 그리기 단계에서 이동
@Composable
private fun MenuRows(
    motion: MenuMotion,
    press: MenuPress,
    fadesRow: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val width = max(MenuMinWidth.roundToPx(), measurables.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) })
            .coerceAtMost(constraints.maxWidth)
        val placeables = measurables.map { it.measure(Constraints.fixedWidth(width)) }
        val edge = if (measurables.any { it.layoutId is MenuRowId }) MenuEdgePadding.roundToPx() else 0
        val height = placeables.sumOf { it.height } + edge * 2
        val margin = MenuWindowMargin.roundToPx()

        var y = edge
        val tops = placeables.map { placeable -> y.also { y += placeable.height } }
        motion.size = Size(width.toFloat(), height.toFloat())
        press.rows = measurables.mapIndexedNotNull { i, measurable ->
            (measurable.layoutId as? MenuRowId)?.let { MenuRow(tops[i].toFloat(), placeables[i].height.toFloat(), it.onClick) }
        }

        layout(width + margin * 2, height + margin * 2) {
            placeables.forEachIndexed { i, placeable ->
                placeable.placeWithLayer(margin, margin + tops[i]) {
                    val bounds = motion.frame(this)?.bounds ?: return@placeWithLayer
                    val shift = bounds.center - motion.size.center
                    // 늘어날 때 글자 크기는 유지하고 줄 간격만 벌림
                    val stretch = max(1f, bounds.height / height) - 1f
                    if (fadesRow) alpha = 1f - ROW_FADE * press.glowOn(tops[i], placeable.height, RowFadeBlend.toPx())
                    translationX = shift.x
                    translationY = shift.y + (tops[i] + placeable.height / 2f - height / 2f) * stretch
                }
            }
        }
    }
}

// 버튼을 덮는 위치
private class CoverPositionProvider(
    private val alignment: Alignment,
    private val trigger: IntRect?,
    private val margin: Int,
    private val outset: Int,
    private val rowHeight: Int,
    private val aboveGap: Int?,  // 버튼 위로 띄울 간격
    private val motion: MenuMotion
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val button = trigger ?: anchorBounds
        val menu = IntSize(popupContentSize.width - margin * 2, popupContentSize.height - margin * 2)
        val alignEnd = alignment.align(IntSize.Zero, IntSize(2, 2), layoutDirection).x > 0
        val x = if (alignEnd) button.right + outset - menu.width else button.left - outset
        val left = x.coerceIn(0, maxOf(0, windowSize.width - menu.width))
        val cover = min(button.top - outset, button.center.y - rowHeight / 2)
        val top = (if (aboveGap != null) button.top - aboveGap - menu.height else cover)
            .coerceIn(0, maxOf(0, windowSize.height - menu.height))
        val relative = Rect(
            (button.left - left).toFloat(),
            (button.top - top).toFloat(),
            (button.right - left).toFloat(),
            (button.bottom - top).toFloat()
        )
        if (motion.trigger != relative) motion.trigger = relative
        return IntOffset(left - margin, top - margin)
    }
}
