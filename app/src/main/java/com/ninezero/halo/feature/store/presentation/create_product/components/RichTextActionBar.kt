package com.ninezero.halo.feature.store.presentation.create_product.components

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.meltInGlow
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.components.popup.HaloPopupMenu
import com.ninezero.halo.core.ui.components.popup.HaloPopupMenuItem
import com.ninezero.halo.core.ui.components.popup.rememberHaloPopupMenuClose
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import com.ninezero.halo.feature.store.domain.model.RichTextAlignment
import com.ninezero.halo.feature.store.domain.model.RichTextBlockStyle
import com.ninezero.halo.feature.store.presentation.components.richTextColorOrNull
import com.ninezero.halo.feature.store.presentation.create_product.CharFormat
import com.ninezero.halo.feature.store.presentation.create_product.EditorBlock
import dev.chrisbanes.haze.HazeState

private val RichTextBarHeight = 36.dp  // 하단 바 버튼과 같은 높이
private val RichTextColors = listOf("#111111", "#D14343", "#1D4ED8", "#15803D", "#C2410C", "#7C3AED")

/** 서식 버튼 옆으로 펼쳐지는 서식 메뉴 */
@Composable
fun RichTextActionBar(
    block: EditorBlock,
    selection: TextRange,
    typingFormat: CharFormat?,
    hazeState: HazeState,
    backgroundColor: Color,
    progress: () -> Float,
    onToggleBold: (TextRange) -> Unit,
    onToggleItalic: (TextRange) -> Unit,
    onToggleUnderline: (TextRange) -> Unit,
    onToggleStrikethrough: (TextRange) -> Unit,
    onSetTextColor: (String?) -> Unit,
    onUpdateTextStyle: (RichTextBlockStyle) -> Unit,
    onUpdateTextAlignment: (RichTextAlignment) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeFormat = activeInlineFormat(block, selection, typingFormat)
    val selectedColor = activeFormat.textColor
    var openMenu by remember(block.id) { mutableStateOf<RichTextMenu?>(null) }
    // 메뉴를 닫은 버튼 탭이 다시 열지 않게
    var lastDismissed by remember { mutableStateOf<Pair<RichTextMenu, Long>?>(null) }
    val toggleMenu: (RichTextMenu) -> Unit = { menu ->
        val justDismissed = lastDismissed?.let { [m, at] -> m == menu && SystemClock.uptimeMillis() - at < 300 } == true
        openMenu = if (openMenu == menu || justDismissed) null else menu
        lastDismissed = null
    }
    val dismissMenu: () -> Unit = {
        openMenu?.let { lastDismissed = it to SystemClock.uptimeMillis() }
        openMenu = null
    }

    val press = remember { GlassPress() }
    Row(
        modifier = modifier
            .layout { measurable, constraints ->
                val startWidth = constraints.maxHeight.coerceAtMost(constraints.maxWidth / 4)
                val width = lerp(startWidth, constraints.maxWidth, progress().coerceIn(0f, 1f))
                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(constraints.maxWidth, placeable.height) { placeable.place(0, 0) }
            }
            .height(RichTextBarHeight)
            .pressGlass(hazeState, press, backgroundColor)
            .clip(CircleShape)
            // 어느 정도 펼쳐진 뒤 나타남
            .graphicsLayer { alpha = ((progress() - 0.35f) * 1.7f).coerceIn(0f, 1f) }
            .horizontalScroll(rememberScrollState())
            // 둥근 끝에 아이콘이 잘리지 않게
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 문단 스타일
        Box {
            Row(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .barPress(press) { toggleMenu(RichTextMenu.STYLE) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = block.textStyle.menuLabel(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (openMenu == RichTextMenu.STYLE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_down_small),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (openMenu == RichTextMenu.STYLE) {
                HaloPopupMenu(hazeState = hazeState, onDismiss = dismissMenu, focusable = false, above = true) {
                    RichTextBlockStyle.entries.forEach { style ->
                        val selected = block.textStyle == style
                        HaloPopupMenuItem(
                            text = style.menuPreviewLabel(),
                            icon = if (selected) R.drawable.ic_check else null,
                            onClick = { onUpdateTextStyle(style) },
                            selected = selected,
                            textStyle = style.menuPreviewStyle(),
                            // 인용은 앞에 세로선 표시
                            leading = if (style == RichTextBlockStyle.QUOTE) {
                                { QuoteBar() }
                            } else null
                        )
                    }
                }
            }
        }
        BarDivider()
        BarIcon(press, activeFormat.bold, R.drawable.ic_format_bold, "굵게") { onToggleBold(selection) }
        BarIcon(press, activeFormat.italic, R.drawable.ic_format_italic, "기울임") { onToggleItalic(selection) }
        BarIcon(press, activeFormat.underline, R.drawable.ic_format_underlined, "밑줄") { onToggleUnderline(selection) }
        BarIcon(press, activeFormat.strikethrough, R.drawable.ic_strikethrough_s, "취소선") { onToggleStrikethrough(selection) }
        BarDivider()
        // 글자색
        Box {
            BarButton(
                press = press,
                selected = openMenu == RichTextMenu.COLOR,
                onClick = { toggleMenu(RichTextMenu.COLOR) }
            ) { tint ->
                Text(
                    text = "A",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = richTextColorOrNull(selectedColor) ?: tint,
                    textDecoration = TextDecoration.Underline
                )
            }
            if (openMenu == RichTextMenu.COLOR) {
                HaloPopupMenu(
                    hazeState = hazeState,
                    onDismiss = dismissMenu,
                    alignment = Alignment.TopEnd,
                    focusable = false,
                    above = true
                ) {
                    val close = rememberHaloPopupMenuClose()
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (listOf<String?>(null) + RichTextColors).forEach { hex ->
                            MenuCell(
                                selected = selectedColor == hex,
                                onClick = {
                                    onSetTextColor(hex)
                                    close()
                                }
                            ) {
                                ColorDot(hex)
                            }
                        }
                    }
                }
            }
        }
        // 정렬
        Box {
            BarButton(
                press = press,
                selected = openMenu == RichTextMenu.ALIGN,
                onClick = { toggleMenu(RichTextMenu.ALIGN) }
            ) { tint ->
                Icon(
                    painter = painterResource(block.textAlignment.iconRes()),
                    contentDescription = "정렬",
                    modifier = Modifier.size(18.dp),
                    tint = tint
                )
            }
            if (openMenu == RichTextMenu.ALIGN) {
                HaloPopupMenu(
                    hazeState = hazeState,
                    onDismiss = dismissMenu,
                    alignment = Alignment.TopEnd,
                    focusable = false,
                    above = true
                ) {
                    val close = rememberHaloPopupMenuClose()
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                    ) {
                        RichTextAlignment.entries.forEach { alignment ->
                            val selected = block.textAlignment == alignment
                            MenuCell(
                                selected = selected,
                                width = 44.dp,
                                onClick = {
                                    onUpdateTextAlignment(alignment)
                                    close()
                                }
                            ) {
                                Icon(
                                    painter = painterResource(alignment.iconRes()),
                                    contentDescription = alignment.label(),
                                    modifier = Modifier.size(20.dp),
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class RichTextMenu { STYLE, COLOR, ALIGN }

private fun RichTextBlockStyle.menuLabel(): String = when (this) {
    RichTextBlockStyle.PARAGRAPH -> "기본"
    RichTextBlockStyle.HEADING1 -> "제목 1"
    RichTextBlockStyle.HEADING2 -> "제목 2"
    RichTextBlockStyle.QUOTE -> "인용"
    RichTextBlockStyle.BULLET -> "글머리표"
    RichTextBlockStyle.NUMBERED -> "번호"
}

private fun RichTextAlignment.iconRes(): Int = when (this) {
    RichTextAlignment.START -> R.drawable.ic_format_align_left
    RichTextAlignment.CENTER -> R.drawable.ic_format_align_center
    RichTextAlignment.END -> R.drawable.ic_format_align_right
}

private fun RichTextAlignment.label(): String = when (this) {
    RichTextAlignment.START -> "왼쪽 정렬"
    RichTextAlignment.CENTER -> "가운데 정렬"
    RichTextAlignment.END -> "오른쪽 정렬"
}

@Composable
private fun BarDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .height(16.dp)
            .width(0.5.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

/** 누른 위치에서 빛나고 누른 버튼만 옅어짐 */
@Composable
private fun Modifier.barPress(press: GlassPress, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val ownPress = remember { GlassPress() }
    press.Follow(source)
    ownPress.Follow(source)
    return clickable(interactionSource = source, indication = null, onClick = onClick)
        .meltInGlow(ownPress, LocalIsDarkTheme.current)
}

@Composable
private fun BarButton(
    press: GlassPress,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
            .barPress(press, onClick),
        contentAlignment = Alignment.Center
    ) {
        content(tint)
    }
}

@Composable
private fun BarIcon(press: GlassPress, selected: Boolean, iconRes: Int, description: String, onClick: () -> Unit) {
    BarButton(press = press, selected = selected, onClick = onClick) { tint ->
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            modifier = Modifier.size(18.dp),
            tint = tint
        )
    }
}

/** 문단 스타일 미리보기 */
private fun RichTextBlockStyle.menuPreviewLabel(): String = when (this) {
    RichTextBlockStyle.BULLET -> "•  ${menuLabel()}"
    RichTextBlockStyle.NUMBERED -> "1.  ${menuLabel()}"
    else -> menuLabel()
}

@Composable
private fun RichTextBlockStyle.menuPreviewStyle(): TextStyle {
    val base = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp)
    return when (this) {
        RichTextBlockStyle.HEADING1 -> base.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold)
        RichTextBlockStyle.HEADING2 -> base.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold)
        else -> base
    }
}

@Composable
private fun QuoteBar() {
    Box(
        modifier = Modifier
            .size(width = 2.dp, height = 16.dp)
            .background(MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(1.dp))
    )
}

/** 색·정렬 메뉴 항목 */
@Composable
private fun MenuCell(selected: Boolean, onClick: () -> Unit, width: Dp = 34.dp, content: @Composable () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val chip = MaterialTheme.colorScheme.onSurface.copy(alpha = if (LocalIsDarkTheme.current) 0.16f else 0.08f)
    Box(
        modifier = Modifier
            .size(width, 34.dp)
            .clip(CircleShape)
            .background(if (selected) chip else Color.Transparent)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .graphicsLayer { alpha = if (pressed) 0.65f else 1f },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/** 기본 글자색은 테두리 원 안의 A */
@Composable
private fun ColorDot(colorHex: String?) {
    val ink = MaterialTheme.colorScheme.onSurface
    if (colorHex == null) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(1.5.dp, ink, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "A", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ink)
        }
    } else {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(richTextColorOrNull(colorHex) ?: ink)
        )
    }
}

private fun isFormatEnabled(
    block: EditorBlock,
    selection: TextRange,
    predicate: (CharFormat) -> Boolean
): Boolean {
    return (selection.start until selection.end).all { index ->
        index < block.formats.size && predicate(block.formats[index])
    }
}

private fun activeInlineFormat(
    block: EditorBlock,
    selection: TextRange,
    typingFormat: CharFormat?
): CharFormat {
    if (selection.start == selection.end) {
        return typingFormat ?: currentInlineFormatAt(block, selection.start)
    }

    val colors = (selection.start until selection.end)
        .map { index -> block.formats.getOrElse(index) { CharFormat() }.textColor }
        .distinct()
    val color = colors.singleOrNull()

    return CharFormat(
        bold = isFormatEnabled(block, selection) { it.bold },
        italic = isFormatEnabled(block, selection) { it.italic },
        underline = isFormatEnabled(block, selection) { it.underline },
        strikethrough = isFormatEnabled(block, selection) { it.strikethrough },
        textColor = color
    )
}

private fun currentInlineFormatAt(block: EditorBlock, cursorPosition: Int): CharFormat {
    if (block.formats.isEmpty()) return CharFormat()
    // 글 끝에서는 앞 글자의 서식 사용
    val index = when {
        cursorPosition in block.formats.indices -> cursorPosition
        cursorPosition - 1 in block.formats.indices -> cursorPosition - 1
        else -> block.formats.lastIndex
    }
    return block.formats.getOrElse(index) { CharFormat() }
}
