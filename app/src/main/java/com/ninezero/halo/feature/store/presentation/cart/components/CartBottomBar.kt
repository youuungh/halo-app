package com.ninezero.halo.feature.store.presentation.cart.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.button.GlassActionButton
import com.ninezero.halo.core.ui.components.glass.FIELD_WHITENESS
import com.ninezero.halo.core.ui.components.glass.GlassFill
import com.ninezero.halo.core.ui.components.glass.GlassPress
import com.ninezero.halo.core.ui.components.glass.meltInGlow
import com.ninezero.halo.core.ui.components.glass.pressGlass
import com.ninezero.halo.core.ui.components.modifiers.blockTouches
import com.ninezero.halo.core.ui.components.modifiers.floatAboveNavigationBar
import com.ninezero.halo.core.ui.components.section.HaloDivider
import com.ninezero.halo.core.ui.components.text.AnimatedCounter
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import com.ninezero.halo.core.util.toFormattedNumber
import com.ninezero.halo.core.util.toFormattedPrice
import com.ninezero.halo.feature.store.presentation.components.CreatorEarnLines
import com.ninezero.halo.feature.store.presentation.components.CreatorPriceLine
import com.ninezero.halo.feature.store.presentation.components.CreatorShippingLines
import com.ninezero.halo.feature.store.presentation.components.FreeShippingReason
import com.ninezero.halo.feature.store.presentation.components.PriceBreakdownRow
import dev.chrisbanes.haze.HazeState
import kotlin.math.pow
import kotlin.math.roundToInt

private val PanelCorner = 32.dp
private val ButtonGap = 8.dp
// 펼친 카드 안에서 주문 버튼 둘레 여백
private val ButtonInset = 12.dp
private val LightPanelFill = Color(0xFFFCFCFD)
private val DarkPanelFill = Color(0xFF2C2C2F)

/** 하단 바 가격 내역 */
@Immutable
data class CartBarSummary(
    val itemCount: Int = 0,
    // 정가 합계
    val productAmount: Long = 0L,
    val productDiscount: Long = 0L,
    val shippingFee: Long = 0L,
    val orderTotal: Long = 0L,
    val creatorLines: List<CreatorPriceLine> = emptyList()
)

/** 결제 금액과 주문 버튼, 펼치면 가격 내역 표시 */
@Composable
fun CartBottomBar(
    summary: CartBarSummary,
    hazeState: HazeState,
    backgroundColor: Color,
    isExpanded: Boolean,
    expandProgress: () -> Float,
    onExpandedChange: (Boolean) -> Unit,
    isCollapsed: Boolean,  // 접히는 중에는 false
    onCheckout: () -> Unit,
    onBottomBarHeightChanged: (Dp) -> Unit,
    onContentHeightChanged: (Dp) -> Unit,
    onVisibleHeightChanged: (Dp) -> Unit,  // 펼치고 접는 중에도 호출
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val countStyle = MaterialTheme.typography.bodySmall.copy(lineHeight = 14.sp)
    val amountStyle = MaterialTheme.typography.titleMedium.copy(lineHeight = 20.sp, fontWeight = FontWeight.Bold)
    val buttonStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
    // 글자 크기를 키워도 금액과 버튼 글자가 잘리지 않게
    val barHeight = with(density) {
        maxOf(48.dp, countStyle.lineHeight.toDp() + amountStyle.lineHeight.toDp() + 12.dp)
    }
    val buttonWidth = with(density) { maxOf(138.dp, buttonStyle.fontSize.toDp() * 4 + 44.dp) }
    val isDark = LocalIsDarkTheme.current
    val press = remember { GlassPress() }
    val amountSource = remember { MutableInteractionSource() }
    press.Follow(amountSource)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coordinates ->
                if (isCollapsed) {
                    onBottomBarHeightChanged(with(density) { coordinates.size.height.toDp() })
                }
            }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .imePadding()
                .floatAboveNavigationBar()
                // 흐려지는 영역
                .padding(top = 12.dp)
                // 내비게이션 바와 흐려지는 영역 제외
                .onGloballyPositioned { coordinates ->
                    val height = with(density) { coordinates.size.height.toDp() }
                    onVisibleHeightChanged(height)
                    if (isCollapsed) {
                        onContentHeightChanged(height)
                    }
                }
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .blockTouches(),
            contentAlignment = Alignment.BottomEnd
        ) {
            val expandedWidth = maxWidth

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .layout { measurable, constraints ->
                        // 버튼이 카드 밖으로 나가지 않게 폭이 먼저 커짐
                        val widthProgress = 1f - (1f - expandProgress()).pow(4)
                        val reserved = lerp(buttonWidth + ButtonGap, 0.dp, widthProgress).roundToPx()
                        val width = constraints.maxWidth - reserved
                        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    }
                    .pressGlass(
                        state = hazeState,
                        press = press,
                        backdrop = backgroundColor,
                        whiteness = FIELD_WHITENESS,
                        // 펼칠수록 배경을 진하게
                        fill = GlassFill(if (isDark) DarkPanelFill else LightPanelFill),
                        fillAmount = { (if (isDark) 0.62f else 0.82f) * expandProgress() },
                        corner = PanelCorner,
                        growth = { 1f - expandProgress() }
                    )
            ) {
                if (isExpanded || !isCollapsed) {
                    PriceBreakdown(
                        summary = summary,
                        onCollapse = { onExpandedChange(false) },
                        modifier = Modifier
                            // 폭은 고정, 높이만 아래부터 펼쳐짐
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(
                                    Constraints.fixedWidth(expandedWidth.roundToPx())
                                )
                                val visibleHeight = (placeable.height * expandProgress()).roundToInt()
                                layout(constraints.maxWidth, visibleHeight) {
                                    placeable.place(0, visibleHeight - placeable.height)
                                }
                            }
                            .graphicsLayer { alpha = ((expandProgress() - 0.3f) / 0.7f).coerceAtLeast(0f) }
                    )
                }
                TotalAmount(
                    summary = summary,
                    isExpanded = isExpanded,
                    expandProgress = expandProgress,
                    countStyle = countStyle,
                    amountStyle = amountStyle,
                    interactionSource = amountSource,
                    onClick = { onExpandedChange(!isExpanded) },
                    modifier = Modifier.layout { measurable, constraints ->
                        val height = lerp(barHeight, barHeight + ButtonInset * 2, expandProgress()).roundToPx()
                        // 화살표는 버튼 왼쪽에 고정
                        val width = (expandedWidth - buttonWidth - ButtonGap).roundToPx()
                        val placeable = measurable.measure(Constraints.fixed(width, height))
                        layout(constraints.maxWidth, height) { placeable.place(0, 0) }
                    }.meltInGlow(press, isDark)
                )
            }

            GlassActionButton(
                onClick = onCheckout,
                hazeState = hazeState,
                height = barHeight,
                enabled = summary.itemCount > 0,
                modifier = Modifier.layout { measurable, _ ->
                    val margin = lerp(0.dp, ButtonInset, expandProgress()).roundToPx()
                    val placeable = measurable.measure(
                        Constraints.fixed(buttonWidth.roundToPx(), barHeight.roundToPx())
                    )
                    layout(placeable.width + margin, placeable.height + margin) { placeable.place(0, 0) }
                }
            ) {
                Text(text = "주문하기", style = buttonStyle, maxLines = 1)
            }
        }
    }
}

@Composable
private fun TotalAmount(
    summary: CartBarSummary,
    isExpanded: Boolean,
    expandProgress: () -> Float,
    countStyle: TextStyle,
    amountStyle: TextStyle,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasSelectedItems = summary.itemCount > 0

    Row(
        modifier = modifier
            .clickable(
                enabled = hasSelectedItems,
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = if (isExpanded) "가격 내역 접기" else "가격 내역 펼치기",
                onClick = onClick
            )
            .padding(start = 20.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "총 ${summary.itemCount}건",
                style = countStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AnimatedCounter(
                count = summary.orderTotal.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                style = amountStyle,
                color = MaterialTheme.colorScheme.onSurface,
                suffix = "원"
            )
        }
        if (hasSelectedItems) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_up),
                contentDescription = null,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = 180f * expandProgress() },
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PriceBreakdown(
    summary: CartBarSummary,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {

    Column(modifier = modifier.padding(horizontal = 20.dp)) {
        // 접기 손잡이
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = onCollapse
                )
                .padding(top = 12.dp, bottom = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
        }

        PriceBreakdownRow("상품 금액", summary.productAmount.toFormattedPrice())
        if (summary.productDiscount > 0L) {
            PriceBreakdownRow(
                label = "상품 할인",
                value = "-${summary.productDiscount.toFormattedPrice()}",
                valueColor = MaterialTheme.colorScheme.error
            )
        }
        PriceBreakdownRow("배송비", summary.shippingFee.toFormattedPrice())
        CreatorShippingLines(lines = summary.creatorLines)

        HaloDivider(modifier = Modifier.padding(vertical = 8.dp))

        PriceBreakdownRow(
            label = "구매 시 적립",
            value = "${summary.creatorLines.sumOf { it.earnPoints }.toFormattedNumber()}P"
        )
        CreatorEarnLines(lines = summary.creatorLines)

        HaloDivider(modifier = Modifier.padding(top = 12.dp))
    }
}

private val previewSummary = CartBarSummary(
    itemCount = 5,
    productAmount = 89_000L,
    productDiscount = 6_000L,
    shippingFee = 6_000L,
    orderTotal = 89_000L,
    creatorLines = listOf(
        CreatorPriceLine(
            creatorName = "오닉스",
            shippingFee = 0L,
            freeShippingReason = FreeShippingReason.MEMBERSHIP,
            earnPoints = 2_250L,
            earnRatePercent = 5,
            isMember = true
        ),
        CreatorPriceLine(
            creatorName = "린",
            shippingFee = 3_000L,
            freeShippingReason = null,
            earnPoints = 50L,
            earnRatePercent = 1,
            isMember = false
        ),
        CreatorPriceLine(
            creatorName = "미르",
            shippingFee = 3_000L,
            freeShippingReason = null,
            earnPoints = 270L,
            earnRatePercent = 1,
            isMember = false
        )
    )
)

@HaloLightDarkPreview
@Composable
private fun CartBottomBarPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                CartBottomBar(
                    summary = previewSummary,
                    hazeState = remember { HazeState() },
                    backgroundColor = MaterialTheme.colorScheme.background,
                    isExpanded = false,
                    expandProgress = { 0f },
                    onExpandedChange = {},
                    isCollapsed = true,
                    onCheckout = {},
                    onBottomBarHeightChanged = {},
                    onContentHeightChanged = {},
                    onVisibleHeightChanged = {}
                )
                CartBottomBar(
                    summary = CartBarSummary(),
                    hazeState = remember { HazeState() },
                    backgroundColor = MaterialTheme.colorScheme.background,
                    isExpanded = false,
                    expandProgress = { 0f },
                    onExpandedChange = {},
                    isCollapsed = true,
                    onCheckout = {},
                    onBottomBarHeightChanged = {},
                    onContentHeightChanged = {},
                    onVisibleHeightChanged = {}
                )
            }
        }
    }
}
