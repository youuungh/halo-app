package com.ninezero.halo.feature.store.presentation.create_product.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ninezero.halo.R
import com.ninezero.halo.core.ui.components.loading.LoadingIndicator
import com.ninezero.halo.core.ui.components.loading.LoadingIndicatorSize
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.theme.HaloTheme
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionPlanTier

@Composable
fun TierSelector(
    selectedTier: SubscriptionPlanTier,
    planTiers: Set<SubscriptionPlanTier>,
    loadFailed: Boolean,
    isRetrying: Boolean,
    onTierSelected: (SubscriptionPlanTier) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 전체 공개와 플랜이 있는 등급만, 이미 고른 등급은 유지
    val tiers = listOf(
        SubscriptionPlanTier.FREE to "전체 공개",
        SubscriptionPlanTier.TIER1 to SubscriptionPlanTier.TIER1.label,
        SubscriptionPlanTier.TIER2 to SubscriptionPlanTier.TIER2.label
    ).filter { [tier, _] ->
        tier == SubscriptionPlanTier.FREE || tier == selectedTier || tier in planTiers
    }

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Text(
                text = "구매 가능 등급",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (loadFailed) {
                RetryButton(
                    isRetrying = isRetrying,
                    onClick = onRetry,
                    // 제목 줄 높이에 영향을 주지 않고 오른쪽 끝에 맞춤
                    modifier = Modifier
                        .matchParentSize()
                        .wrapContentSize(Alignment.CenterEnd, unbounded = true)
                        .offset(x = 10.dp)
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tiers.forEach { [tier, label] ->
                FilterChip(
                    selected = selectedTier == tier,
                    onClick = { onTierSelected(tier) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedTier == tier,
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        borderWidth = 0.5.dp,
                        selectedBorderColor = Color.Transparent
                    )
                )
            }
        }
    }
}

/** 다시 불러오기 버튼, 누르면 로딩 표시 */
@Composable
private fun RetryButton(
    isRetrying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .clickable(enabled = !isRetrying, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isRetrying) {
            LoadingIndicator(modifier = Modifier.size(14.dp), size = LoadingIndicatorSize.Small)
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_rotate_cw),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "다시 불러오기",
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun TierSelectorPreview() {
    HaloTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.padding(16.dp)) {
                TierSelector(
                    selectedTier = SubscriptionPlanTier.TIER2,
                    planTiers = setOf(SubscriptionPlanTier.TIER1, SubscriptionPlanTier.TIER2),
                    loadFailed = false,
                    isRetrying = false,
                    onTierSelected = {},
                    onRetry = {}
                )
                listOf(false, true).forEach { isRetrying ->
                    TierSelector(
                        selectedTier = SubscriptionPlanTier.FREE,
                        planTiers = emptySet(),
                        loadFailed = true,
                        isRetrying = isRetrying,
                        onTierSelected = {},
                        onRetry = {}
                    )
                }
            }
        }
    }
}
