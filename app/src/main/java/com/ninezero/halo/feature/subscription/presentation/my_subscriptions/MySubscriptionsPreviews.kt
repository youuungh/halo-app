package com.ninezero.halo.feature.subscription.presentation.my_subscriptions

import androidx.compose.runtime.Composable
import com.ninezero.halo.core.ui.preview.HaloLightDarkPreview
import com.ninezero.halo.core.ui.preview.HaloScreenPreview
import com.ninezero.halo.feature.subscription.domain.model.Subscription
import com.ninezero.halo.feature.subscription.domain.model.SubscriptionStatus

internal fun previewMySubscriptionsState(): MySubscriptionsState {
    return MySubscriptionsState(
        isLoading = false,
        subscriptions = previewSubscriptions
    )
}

internal fun previewMySubscriptionsLoadingState(): MySubscriptionsState {
    return MySubscriptionsState(isLoading = true)
}

internal fun previewMySubscriptionsEmptyState(): MySubscriptionsState {
    return MySubscriptionsState(isLoading = false)
}

private val previewSubscriptions = listOf(
    previewSubscription(
        id = 1,
        creatorId = 2,
        creatorUsername = "크리에이터A",
        planName = "Premium",
        planPrice = 9900L,
        status = SubscriptionStatus.ACTIVE,
        expiresDaysFromNow = 10,
        autoRenew = true,
        daysRemaining = 10
    ),
    previewSubscription(
        id = 2,
        creatorId = 3,
        creatorUsername = "크리에이터B",
        planName = "Basic",
        planPrice = 4900L,
        status = SubscriptionStatus.ACTIVE,
        expiresDaysFromNow = 25,
        autoRenew = false,
        daysRemaining = 25
    ),
    previewSubscription(
        id = 3,
        creatorId = 4,
        creatorUsername = "크리에이터C",
        planName = "VIP",
        planPrice = 19900L,
        status = SubscriptionStatus.CANCELLED,
        expiresDaysFromNow = 5,
        autoRenew = false,
        daysRemaining = 5
    ),
    previewSubscription(
        id = 4,
        creatorId = 5,
        creatorUsername = "크리에이터D",
        planName = "Standard",
        planPrice = 7900L,
        status = SubscriptionStatus.ACTIVE,
        expiresDaysFromNow = 15,
        autoRenew = true,
        daysRemaining = 15
    ),
    previewSubscription(
        id = 5,
        creatorId = 6,
        creatorUsername = "크리에이터E",
        planName = "Supporter",
        planPrice = 2900L,
        status = SubscriptionStatus.EXPIRED,
        expiresDaysFromNow = -30,
        autoRenew = false,
        daysRemaining = 0
    )
)

private fun previewSubscription(
    id: Int,
    creatorId: Int,
    creatorUsername: String,
    planName: String,
    planPrice: Long,
    status: SubscriptionStatus,
    expiresDaysFromNow: Long,
    autoRenew: Boolean,
    daysRemaining: Int,
    now: Long = System.currentTimeMillis()
): Subscription {
    return Subscription(
        id = id,
        creatorId = creatorId,
        creatorUsername = creatorUsername,
        creatorRole = "CREATOR",
        planName = planName,
        planPrice = planPrice,
        status = status,
        expiresAt = now + expiresDaysFromNow * 86_400_000L,
        autoRenew = autoRenew,
        daysRemaining = daysRemaining
    )
}

@HaloLightDarkPreview
@Composable
private fun MySubscriptionsScreenPreview() {
    HaloScreenPreview {
        MySubscriptionsScreenContent(
            state = previewMySubscriptionsState(),
            onIntent = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun MySubscriptionsScreenLoadingPreview() {
    HaloScreenPreview {
        MySubscriptionsScreenContent(
            state = previewMySubscriptionsLoadingState(),
            onIntent = {}
        )
    }
}

@HaloLightDarkPreview
@Composable
private fun MySubscriptionsScreenEmptyPreview() {
    HaloScreenPreview {
        MySubscriptionsScreenContent(
            state = previewMySubscriptionsEmptyState(),
            onIntent = {}
        )
    }
}
