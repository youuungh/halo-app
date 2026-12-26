package com.ninezero.halo.core.ui.components.selector

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.modifiers.HaloBlurs
import com.ninezero.halo.core.ui.components.modifiers.haloBlur
import com.ninezero.halo.core.ui.theme.BlurFieldTint
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import androidx.compose.ui.graphics.shadow.Shadow as DropShadow

private val ChipInset = 3.dp
private val LightChip = Color.White.copy(alpha = 0.8f)
private val DarkChip = Color(0xFF5F5F61).copy(alpha = 0.8f)

/** 선택된 탭 배경색 */
internal val TabChipColor: Color
    @Composable @ReadOnlyComposable get() = if (LocalIsDarkTheme.current) DarkChip else LightChip
internal val ChipShadow = DropShadow(radius = 3.dp, color = Color.Black.copy(alpha = 0.08f), offset = DpOffset(0.dp, 1.dp))

// 이만큼 벗어나서 떼면 선택 취소
private val CancelDistance = 24.dp

/** 선택 배경이 [fraction]번째 탭으로 움직이는 캡슐 */
@Composable
fun Modifier.capsuleTabSurface(
    hazeState: HazeState,
    backdrop: Color,
    count: Int,
    fraction: () -> Float,
    chipAlpha: () -> Float = { 1f }
): Modifier {
    val isDark = LocalIsDarkTheme.current
    val barColor = BlurFieldTint
    val chipColor = TabChipColor
    val shadowContext = LocalGraphicsContext.current.shadowContext
    val shadow = remember(shadowContext) { shadowContext.createDropShadowPainter(CircleShape, ChipShadow) }
    val chipPath = remember { Path() }
    return clip(CircleShape)
        .haloBlur(hazeState, HaloBlurs.field(backdrop, tint = Color.Transparent))
        .drawBehind {
            val visible = chipAlpha()
            if (visible <= 0f) {
                drawRect(barColor)
                return@drawBehind
            }
            val inset = ChipInset.toPx()
            val tabWidth = size.width / count
            val chip = Rect(tabWidth * fraction() + inset, inset, tabWidth * (fraction() + 1f) - inset, size.height - inset)
            chipPath.rewind()
            chipPath.addRoundRect(RoundRect(chip, CornerRadius(chip.height / 2f)))
            // 선택 표시 자리에는 바 색을 칠하지 않아야 블러가 보임
            clipPath(chipPath, ClipOp.Difference) {
                drawRect(barColor)
                if (!isDark) {
                    translate(chip.left, chip.top) {
                        with(shadow) { draw(Size(chip.width, chip.height), alpha = visible) }
                    }
                }
            }
            drawPath(chipPath, lerp(barColor, chipColor, visible))
        }
}

/** 누르거나 옆으로 끌어 탭 선택 */
@Composable
fun Modifier.capsuleTabPress(count: Int, onPick: (Int) -> Unit): Modifier {
    val latestOnPick by rememberUpdatedState(onPick)
    return pointerInput(count) {
        awaitEachGesture {
            val down = awaitFirstDown()
            var picked: Int? = null
            var isSliding = false
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (change == null || change.isConsumed) break
                val moved = change.position - down.position
                if (!isSliding) {
                    // 세로로 밀면 화면 스크롤로 넘김
                    if (abs(moved.y) > viewConfiguration.touchSlop && abs(moved.y) >= abs(moved.x)) break
                    isSliding = abs(moved.x) > viewConfiguration.touchSlop
                }
                if (isSliding) change.consume()
                if (!change.pressed) {
                    val slack = CancelDistance.toPx()
                    if (change.position.y in -slack..size.height + slack) {
                        picked = (change.position.x / size.width * count).toInt().coerceIn(0, count - 1)
                    }
                    break
                }
            }
            picked?.let { latestOnPick(it) }
        }
    }
}

/** 탭 글자 칸의 접근성 정보 */
fun Modifier.capsuleTabItem(isSelected: Boolean, onPick: () -> Unit): Modifier = semantics(mergeDescendants = true) {
    role = Role.Tab
    selected = isSelected
    onClick {
        onPick()
        true
    }
}
