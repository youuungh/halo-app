package com.ninezero.halo.feature.store.presentation.checkout.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ninezero.halo.core.ui.components.text.rememberKoreanNumberFormat
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.feature.store.presentation.components.CreatorEarnLines
import com.ninezero.halo.feature.store.presentation.components.CreatorPriceLine
import com.ninezero.halo.feature.store.presentation.components.CreatorShippingLines
import com.ninezero.halo.feature.store.presentation.components.FreeShippingReason
import com.ninezero.halo.feature.store.presentation.components.PriceBreakdownRow
import java.text.NumberFormat

/** 결제 금액 내역 */
@Composable
fun PaymentAmountSection(
    productAmount: Long,
    productDiscount: Long,
    couponDiscount: Long,
    shippingFee: Long,
    creatorLines: List<CreatorPriceLine>,
    usedPoints: Int,
    paymentAmount: Long,
    numberFormat: NumberFormat
) {
    val discountColor = MaterialTheme.colorScheme.error

    CheckoutCard {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            PriceBreakdownRow("상품 금액", "${numberFormat.format(productAmount)}원")
            if (productDiscount > 0L) {
                PriceBreakdownRow("상품 할인", "-${numberFormat.format(productDiscount)}원", discountColor)
            }
            if (couponDiscount > 0L) {
                PriceBreakdownRow("쿠폰 할인", "-${numberFormat.format(couponDiscount)}원", discountColor)
            }
            PriceBreakdownRow("배송비", "${numberFormat.format(shippingFee)}원")
            CreatorShippingLines(lines = creatorLines, numberFormat = numberFormat)
            if (usedPoints > 0) {
                PriceBreakdownRow("포인트 사용", "-${numberFormat.format(usedPoints)}원", discountColor)
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 10.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "최종 결제 금액",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${numberFormat.format(paymentAmount.coerceAtLeast(0L))}원",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            PriceBreakdownRow(
                label = "구매 시 적립",
                value = "${numberFormat.format(creatorLines.sumOf { it.earnPoints })}P",
                small = true
            )
            CreatorEarnLines(lines = creatorLines, numberFormat = numberFormat)
        }
    }
}

@HaloLightDarkPreview
@Composable
private fun PaymentAmountSectionPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                PaymentAmountSection(
                    productAmount = 83_000L,
                    productDiscount = 6_000L,
                    couponDiscount = 3_000L,
                    shippingFee = 6_000L,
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
                    ),
                    usedPoints = 0,
                    paymentAmount = 80_000L,
                    numberFormat = rememberKoreanNumberFormat()
                )
            }
        }
    }
}
