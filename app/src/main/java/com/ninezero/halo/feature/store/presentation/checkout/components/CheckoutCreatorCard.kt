package com.ninezero.halo.feature.store.presentation.checkout.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.model.UserSummary
import com.ninezero.halo.core.ui.components.badge.MembershipBadge
import com.ninezero.halo.core.ui.components.badge.VerifiedBadge
import com.ninezero.halo.core.ui.components.media.Avatar
import com.ninezero.halo.core.ui.components.modifiers.bounceClick
import com.ninezero.halo.core.ui.components.modifiers.cardBorder
import com.ninezero.halo.core.ui.components.section.HaloDivider
import com.ninezero.halo.core.ui.theme.CardShape
import com.ninezero.halo.core.ui.theme.MembershipColors
import com.ninezero.halo.core.util.toFormattedNumber
import com.ninezero.halo.core.util.toFormattedPrice
import com.ninezero.halo.feature.store.domain.model.OrderItem
import com.ninezero.halo.feature.store.domain.model.OrderLine
import com.ninezero.halo.feature.store.domain.model.calcEarnPoints
import com.ninezero.halo.feature.store.presentation.components.CardInfoRow
import com.ninezero.halo.feature.store.presentation.components.OrderDetailItemRow

/** 크리에이터별 쿠폰 상태 */
@Immutable
sealed interface CouponBoxState {
    data object Loading : CouponBoxState
    data object Failed : CouponBoxState
    data object None : CouponBoxState
    data class Available(val count: Int) : CouponBoxState
    data class Applied(val couponName: String, val amount: Long) : CouponBoxState
}

@Composable
fun CheckoutCreatorCard(
    creator: UserSummary,
    items: List<OrderLine>,
    isSubscribed: Boolean,
    earnRatePercent: Int,
    shippingFee: Long,
    couponDiscount: Long,
    couponState: CouponBoxState,
    onCouponClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subtotal = items.sumOf { it.subtotal }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .then(
                if (isSubscribed) {
                    Modifier
                        .background(MembershipColors.groupCardBrush, CardShape)
                        .border(0.5.dp, MembershipColors.groupCardBorder, CardShape)
                } else {
                    Modifier.cardBorder(CardShape)
                }
            )
            .clip(CardShape)
            .padding(bottom = 16.dp)
    ) {
        CreatorHeader(creator = creator, isSubscribed = isSubscribed)
        HaloDivider(modifier = Modifier.padding(horizontal = 16.dp))

        items.forEach { line ->
            OrderDetailItemRow(
                item = OrderItem(
                    id = line.product.id,
                    productId = line.product.id,
                    productName = line.product.name,
                    productImageUrl = line.product.imageUrls.firstOrNull(),
                    price = line.product.price,
                    originalPrice = line.product.originalPrice,
                    quantity = line.quantity,
                    subtotal = line.subtotal
                ),
                showPrice = false,
                showLineTotal = true
            )
        }

        CouponBox(
            state = couponState,
            isSubscribed = isSubscribed,
            onClick = onCouponClick,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        HaloDivider(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp))

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CardInfoRow(label = "상품금액", value = subtotal.toFormattedPrice())
            CardInfoRow(
                label = "배송비",
                value = if (shippingFee == 0L) "무료배송" else shippingFee.toFormattedPrice(),
                valueColor = when {
                    isSubscribed -> MembershipColors.label
                    shippingFee == 0L -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                isHighlighted = shippingFee == 0L
            )
            CardInfoRow(
                label = "적립 예정",
                value = "${calcEarnPoints(subtotal, earnRatePercent).toFormattedNumber()}P (${earnRatePercent}%)",
                valueColor = if (isSubscribed) MembershipColors.label else MaterialTheme.colorScheme.onSurfaceVariant,
                isHighlighted = isSubscribed
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "예상 결제금액",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = (subtotal + shippingFee - couponDiscount).coerceAtLeast(0L).toFormattedPrice(),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun CreatorHeader(creator: UserSummary, isSubscribed: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(
            model = creator.smallAvatarUrl,
            size = 24.dp,
            contentDescription = "${creator.name} 프로필"
        )
        Spacer(modifier = Modifier.width(8.dp))
        // 멤버십 표시를 오른쪽 끝에 붙임
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = creator.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            VerifiedBadge(role = creator.role, size = 14.dp)
        }
        if (isSubscribed) {
            Spacer(modifier = Modifier.width(8.dp))
            MembershipBadge()
        }
    }
}

@Composable
private fun CouponBox(
    state: CouponBoxState,
    isSubscribed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = MaterialTheme.shapes.medium
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant
    val [text, color] = when (state) {
        is CouponBoxState.Loading -> "불러오는 중" to subColor
        is CouponBoxState.Failed -> "쿠폰을 불러오지 못했습니다" to subColor
        is CouponBoxState.None -> "사용 가능한 쿠폰 없음" to subColor
        is CouponBoxState.Available ->
            "사용 가능 ${state.count}장" to if (isSubscribed) MembershipColors.label else MaterialTheme.colorScheme.primary
        is CouponBoxState.Applied -> "-${state.amount.toFormattedPrice()}" to MaterialTheme.colorScheme.error
    }

    Row(
        modifier = modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .bounceClick()  // 배경까지 함께 작아지도록 먼저 적용
            .background(if (isSubscribed) MembershipColors.boxColor else MaterialTheme.colorScheme.surfaceVariant, shape)
            .clip(shape)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            )
            .padding(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_coupon),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (isSubscribed) MembershipColors.label else subColor
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (state is CouponBoxState.Applied) state.couponName else "쿠폰",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (state is CouponBoxState.Applied) FontWeight.SemiBold else FontWeight.Normal,
            color = color,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
