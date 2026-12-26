package com.ninezero.halo.feature.store.presentation.cart.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.badge.MembershipBadge
import com.ninezero.halo.core.ui.components.toggle.HaloCheckbox
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.preview.previewUserSummary
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.core.ui.theme.LocalIsDarkTheme
import com.ninezero.halo.core.ui.theme.SoldOutBgDark
import com.ninezero.halo.core.ui.theme.SoldOutBgLight
import com.ninezero.halo.core.ui.theme.SoldOutTextDark
import com.ninezero.halo.core.ui.theme.SoldOutTextLight
import com.ninezero.halo.core.util.toFormattedPrice
import com.ninezero.halo.feature.store.domain.model.CartItem
import com.ninezero.halo.feature.store.domain.model.Product
import com.ninezero.halo.feature.store.domain.model.ProductStatus
import com.ninezero.halo.feature.store.presentation.components.ProductStatusImage
import com.ninezero.halo.feature.store.presentation.components.QuantitySelector
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionPlanTier

private val ItemImageSize = 64.dp
private val StepperButtonSize = 30.dp
private val StepperFieldWidth = 32.dp
private val StepperWidth = StepperButtonSize * 2 + StepperFieldWidth
private val PriceStepperGap = 14.dp

@Composable
fun CartItemRow(
    cartItem: CartItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleSelection: () -> Unit,
    onUpdateQuantity: (Int) -> Unit,
    onQuantityLimit: (Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    isMembershipCard: Boolean = false,
    bottomReservedSpace: Dp = 0.dp
) {
    val product = cartItem.product
    val price = product.price
    val discountRate = product.discountRate?.takeIf { it > 0 }
    val originalPrice = product.originalPrice?.takeIf { discountRate != null }
    val isDark = LocalIsDarkTheme.current
    val statusTag = when {
        product.canAccess == false -> StatusTag.MembershipOnly
        !product.isActive || product.status == ProductStatus.DISCONTINUED -> StatusTag.Discontinued
        product.stock == 0 || product.status == ProductStatus.SOLD_OUT -> StatusTag.SoldOut
        else -> null
    }
    val isUnavailable = statusTag != null

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        // 체크박스를 사진 위쪽에 맞춤
        if (isUnavailable) {
            DisabledCheckbox(modifier = Modifier.offset(y = (-14).dp))
        } else {
            HaloCheckbox(
                checked = isSelected,
                onClick = onToggleSelection,
                modifier = Modifier.offset(y = (-14).dp)
            )
        }

        ProductStatusImage(
            imageUrl = product.imageUrls.firstOrNull(),
            contentDescription = product.name,
            isMembersOnly = statusTag == StatusTag.MembershipOnly,
            isUnavailable = isUnavailable,
            size = ItemImageSize,
            lockIconSize = 20.dp,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onClick)
        )

        Spacer(modifier = Modifier.width(12.dp))

        // 이름은 위, 금액은 아래
        Column(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = ItemImageSize),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = if (isUnavailable) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                onClick = onClick
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                onClick = onRemove
                            ),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close_tight),
                            contentDescription = "삭제",
                            modifier = Modifier.size(10.5.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (statusTag == null && product.stock in 1..10) {
                    Text(
                        text = "재고 ${product.stock}개 남음",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (statusTag != null) {
                StatusTagLabel(
                    tag = statusTag,
                    isDark = isDark,
                    modifier = Modifier.padding(top = 6.dp)
                )
            } else {
                PriceStepperLayout(
                    discount = {
                        if (originalPrice != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${discountRate}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = (originalPrice * cartItem.quantity).toFormattedPrice(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                        }
                    },
                    price = {
                        Text(
                            text = (price * cartItem.quantity).toFormattedPrice(),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    },
                    stepper = {
                        QuantitySelector(
                            quantity = cartItem.quantity,
                            maxStock = minOf(product.stock, 99),
                            onQuantityChange = onUpdateQuantity,
                            onQuantityLimit = onQuantityLimit,
                            modifier = Modifier.width(StepperWidth),
                            showLabel = false,
                            bottomReservedSpace = bottomReservedSpace,
                            buttonShape = CircleShape,
                            buttonSize = StepperButtonSize,
                            fieldWidth = StepperFieldWidth,
                            // 멤버십 카드에서는 흰 버튼 사용
                            buttonColor = when {
                                !isMembershipCard -> MaterialTheme.colorScheme.surfaceVariant
                                isDark -> Color.White.copy(alpha = 0.2f)
                                else -> Color.White
                            },
                            textStyle = MaterialTheme.typography.bodyMedium
                        )
                    }
                )
            }
        }
    }
}

/** 금액과 수량, 좁으면 두 줄로 표시 */
@Composable
private fun PriceStepperLayout(
    discount: @Composable () -> Unit,
    price: @Composable () -> Unit,
    stepper: @Composable () -> Unit
) {
    Layout(
        contents = listOf(discount, price, stepper),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) { [discountMeasurables, priceMeasurables, stepperMeasurables], constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val discountPlaceable = discountMeasurables.firstOrNull()?.measure(loose)
        val discountHeight = discountPlaceable?.height ?: 0
        val pricePlaceable = priceMeasurables.first().measure(loose)
        val stepperPlaceable = stepperMeasurables.first().measure(loose)
        val gap = PriceStepperGap.roundToPx()
        val rowGap = 6.dp.roundToPx()
        val width = constraints.maxWidth
        val priceWidth = maxOf(pricePlaceable.width, discountPlaceable?.width ?: 0)
        val fitsOneLine = priceWidth + gap + stepperPlaceable.width <= width

        if (fitsOneLine) {
            val line = maxOf(pricePlaceable.height, stepperPlaceable.height)
            val priceTop = Alignment.CenterVertically.align(pricePlaceable.height, line)
            val lineTop = maxOf(0, discountHeight - priceTop)
            layout(width, lineTop + line) {
                discountPlaceable?.place(0, lineTop + priceTop - discountHeight)
                pricePlaceable.place(0, lineTop + priceTop)
                stepperPlaceable.place(
                    width - stepperPlaceable.width,
                    lineTop + Alignment.CenterVertically.align(stepperPlaceable.height, line)
                )
            }
        } else {
            val priceBottom = discountHeight + pricePlaceable.height
            layout(width, priceBottom + rowGap + stepperPlaceable.height) {
                discountPlaceable?.place(0, 0)
                pricePlaceable.place(0, discountHeight)
                stepperPlaceable.place(width - stepperPlaceable.width, priceBottom + rowGap)
            }
        }
    }
}

private enum class StatusTag(val label: String) {
    MembershipOnly("멤버십 전용"),
    SoldOut("품절"),
    Discontinued("판매종료")
}

@Composable
private fun StatusTagLabel(tag: StatusTag, isDark: Boolean, modifier: Modifier = Modifier) {
    if (tag == StatusTag.MembershipOnly) {
        MembershipBadge(modifier = modifier, text = tag.label)
        return
    }
    val [textColor, backgroundColor] = if (isDark) SoldOutTextDark to SoldOutBgDark else SoldOutTextLight to SoldOutBgLight
    Text(
        text = tag.label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color = textColor,
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/** 구매할 수 없는 상품의 체크박스 */
@Composable
private fun DisabledCheckbox(modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.extraSmall)
        )
    }
}

private fun previewCartItem(
    id: Int,
    name: String,
    quantity: Int,
    originalPrice: Long? = null,
    discountRate: Int? = null,
    stock: Int = 50,
    status: ProductStatus = ProductStatus.ACTIVE,
    canAccess: Boolean = true
) = CartItem(
    id = id,
    product = Product(
        id = id,
        name = name,
        description = "",
        price = 89000L,
        originalPrice = originalPrice,
        discountRate = discountRate,
        imageUrls = emptyList(),
        brandName = null,
        tags = emptyList(),
        stock = stock,
        status = status,
        isActive = true,
        viewCount = 0,
        likeCount = 0,
        salesCount = 0,
        creator = previewUserSummary(displayName = "크리에이터 샵"),
        requiredTier = SubscriptionPlanTier.FREE,
        canAccess = canAccess
    ),
    quantity = quantity
)

@HaloLightDarkPreview
@Composable
private fun CartItemRowPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                CartItemRow(
                    cartItem = previewCartItem(1, "프리미엄 무선 이어폰 Pro Max", 1, 129000L, 31),
                    isSelected = true,
                    onClick = {},
                    onToggleSelection = {},
                    onUpdateQuantity = {},
                    onQuantityLimit = {},
                    onRemove = {}
                )
                CartItemRow(
                    cartItem = previewCartItem(2, "재고 3개 남은 상품", 3, stock = 3),
                    isSelected = false,
                    onClick = {},
                    onToggleSelection = {},
                    onUpdateQuantity = {},
                    onQuantityLimit = {},
                    onRemove = {}
                )
                CartItemRow(
                    cartItem = previewCartItem(3, "멤버십 전용 상품", 1, canAccess = false),
                    isSelected = false,
                    onClick = {},
                    onToggleSelection = {},
                    onUpdateQuantity = {},
                    onQuantityLimit = {},
                    onRemove = {}
                )
                CartItemRow(
                    cartItem = previewCartItem(4, "품절된 상품", 1, stock = 0, status = ProductStatus.SOLD_OUT),
                    isSelected = false,
                    onClick = {},
                    onToggleSelection = {},
                    onUpdateQuantity = {},
                    onQuantityLimit = {},
                    onRemove = {}
                )
            }
        }
    }
}
