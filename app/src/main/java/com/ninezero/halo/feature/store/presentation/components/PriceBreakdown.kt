package com.ninezero.halo.feature.store.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.theme.MembershipColors
import com.ninezero.halo.core.util.Constants
import com.ninezero.halo.core.util.toFormattedPrice
import com.ninezero.halo.feature.store.domain.model.OrderLine
import com.ninezero.halo.feature.store.domain.model.StorePricingSummary
import com.ninezero.halo.feature.store.domain.model.calcEarnPoints
import com.ninezero.halo.feature.store.domain.model.earnRatePercent
import com.ninezero.halo.feature.store.domain.model.isFreeShippingReached
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionPlanTier
import java.text.NumberFormat

enum class FreeShippingReason { MEMBERSHIP, AMOUNT, COUPON }

/** 크리에이터 묶음 하나의 실제 배송비와 적립 */
@Immutable
data class CreatorPriceLine(
    val creatorName: String,
    val shippingFee: Long,
    val freeShippingReason: FreeShippingReason?,
    val earnPoints: Long,
    val earnRatePercent: Int,
    val isMember: Boolean
)

/** 주문 상품을 크리에이터별로 묶어 배송비·적립 줄로 */
fun calcCreatorPriceLines(
    items: List<OrderLine>,
    pricing: StorePricingSummary,
    subscribedCreatorIds: Set<Int>,
    tierOf: (creatorId: Int) -> SubscriptionPlanTier?
): List<CreatorPriceLine> =
    items.groupBy { it.product.creator.id }.map { (creatorId, creatorItems) ->
        val creator = creatorItems.first().product.creator
        val subtotal = creatorItems.sumOf { it.subtotal }
        val shippingFee = pricing.shipping.finalShippingFeeByCreator[creatorId] ?: 0L
        val rate = earnRatePercent(tierOf(creatorId))
        CreatorPriceLine(
            creatorName = creator.displayName ?: creator.username,
            shippingFee = shippingFee,
            freeShippingReason = when {
                shippingFee > 0L -> null
                isFreeShippingReached(subtotal) -> FreeShippingReason.AMOUNT
                creatorId in pricing.shipping.membershipFreeShipIds -> FreeShippingReason.MEMBERSHIP
                else -> FreeShippingReason.COUPON
            },
            earnPoints = calcEarnPoints(subtotal, rate),
            earnRatePercent = rate,
            isMember = creatorId in subscribedCreatorIds
        )
    }

/** 배송비 아래 크리에이터별 실제 금액 */
@Composable
fun CreatorShippingLines(
    lines: List<CreatorPriceLine>,
    numberFormat: NumberFormat
) {
    if (lines.isEmpty()) return
    val membershipColor = MembershipColors.label
    val freeColor = MaterialTheme.colorScheme.primary
    val threshold = Constants.Commerce.FREE_SHIPPING_THRESHOLD.toFormattedPrice()
    PriceSubLines {
        lines.forEach { line ->
            when (line.freeShippingReason) {
                FreeShippingReason.MEMBERSHIP -> PriceSubLine(
                    label = "${line.creatorName} 멤버십 무료배송",
                    value = "무료",
                    color = membershipColor,
                    showSparkle = true
                )
                FreeShippingReason.AMOUNT -> PriceSubLine(
                    label = "${line.creatorName} $threshold 이상 무료배송",
                    value = "무료",
                    color = freeColor
                )
                FreeShippingReason.COUPON -> PriceSubLine(
                    label = "${line.creatorName} 무료배송 쿠폰",
                    value = "무료",
                    color = freeColor
                )
                null -> PriceSubLine(
                    label = line.creatorName,
                    value = "${numberFormat.format(line.shippingFee)}원",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** 적립 아래 크리에이터별 적립률과 포인트 */
@Composable
fun CreatorEarnLines(
    lines: List<CreatorPriceLine>,
    numberFormat: NumberFormat
) {
    if (lines.isEmpty()) return
    val membershipColor = MembershipColors.label
    PriceSubLines {
        lines.forEach { line ->
            if (line.isMember) {
                PriceSubLine(
                    label = "${line.creatorName} 멤버십 적립 ${line.earnRatePercent}%",
                    value = "${numberFormat.format(line.earnPoints)}P",
                    color = membershipColor,
                    showSparkle = true
                )
            } else {
                PriceSubLine(
                    label = "${line.creatorName} 기본 적립 ${line.earnRatePercent}%",
                    value = "${numberFormat.format(line.earnPoints)}P",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** 결제 금액 내역 한 줄 */
@Composable
fun PriceBreakdownRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    small: Boolean = false
) {
    val style = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = style, color = valueColor)
    }
}

/** 왼쪽 세로선으로 묶은 하위 줄 */
@Composable
fun PriceSubLines(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(start = 4.dp, top = 3.dp, bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), CircleShape)
        )
        Column(
            modifier = Modifier.padding(start = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            content()
        }
    }
}

@Composable
fun PriceSubLine(
    label: String,
    value: String,
    color: Color,
    showSparkle: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showSparkle) {
            Icon(
                painter = painterResource(R.drawable.ic_sparkle),
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = color
            )
            Spacer(modifier = Modifier.width(3.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = color,
            modifier = Modifier.weight(1f)
        )
        Text(text = value, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

/** 크리에이터 카드 아래 금액 정보 한 줄 */
@Composable
fun CardInfoRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    isHighlighted: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Normal,
            color = valueColor
        )
    }
}
