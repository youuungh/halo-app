package com.ninezero.halo.feature.notification.presentation.banner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ninezero.halo.core.fcm.ActiveChatRoomTracker
import com.ninezero.halo.feature.chat.domain.model.ChatEvent
import com.ninezero.halo.feature.chat.domain.model.Message
import com.ninezero.halo.feature.chat.domain.model.previewText
import com.ninezero.halo.feature.chat.domain.repository.ChatEventRepository
import com.ninezero.halo.feature.chat.domain.repository.ChatRepository
import com.ninezero.halo.feature.notification.domain.model.Notification
import com.ninezero.halo.feature.notification.domain.model.NotificationEvent
import com.ninezero.halo.feature.notification.domain.model.NotificationType
import com.ninezero.halo.feature.notification.domain.repository.NotificationEventRepository
import com.ninezero.halo.feature.notification.domain.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

private val CommentTypes = setOf(NotificationType.COMMENT, NotificationType.REPLY, NotificationType.MENTION)

private val BannerTypes = CommentTypes + setOf(
    NotificationType.ORDER_RECEIVED,
    NotificationType.ORDER_CANCELLED,
    NotificationType.SHIPPING_OUT_FOR_DELIVERY,
    NotificationType.SHIPPING_DELIVERED,
    NotificationType.SUBSCRIPTION_RENEWAL_FAILED
)

@HiltViewModel
class NotificationBannerViewModel @Inject constructor(
    private val notificationEventRepository: NotificationEventRepository,
    private val chatEventRepository: ChatEventRepository,
    private val chatRepository: ChatRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel(), OrbitContainerHost<NotificationBannerState, NotificationBannerState, NotificationBannerSideEffect> {

    override val container: OrbitContainer<NotificationBannerState, NotificationBannerState, NotificationBannerSideEffect> =
        orbitContainer(NotificationBannerState())

    private var lastId = 0L

    init {
        observeNotifications()
        observeMessages()
    }

    private fun observeNotifications() {
        notificationEventRepository.events
            .onEach { event ->
                when (event) {
                    is NotificationEvent.NewNotification ->
                        if (event.notification.type in BannerTypes) show(event.notification.toBanner())
                    is NotificationEvent.Connected -> notificationRepository.getPreferences()
                    is NotificationEvent.RefreshRequired -> Unit
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeMessages() {
        chatEventRepository.events
            .onEach { event ->
                val message = (event as? ChatEvent.MessageReceived)?.message ?: return@onEach
                if (message.isFromMe || message.roomId == ActiveChatRoomTracker.activeRoomId) return@onEach
                // 채팅은 알림을 꺼도 도착하므로 직접 확인
                if (notificationRepository.isChatEnabled() && !chatRepository.isMuted(message.roomId)) show(message.toBanner())
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: NotificationBannerIntent) {
        when (intent) {
            is NotificationBannerIntent.Open -> open(intent.banner)
            is NotificationBannerIntent.Dismiss -> dismiss(intent.banner)
        }
    }

    private fun show(banner: NotificationBanner) = intent {
        reduce { state.copy(banner = banner) }
    }

    private fun open(banner: NotificationBanner) = intent {
        reduce { state.copy(banner = null) }
        postSideEffect(NotificationBannerSideEffect.Open(banner))
    }

    private fun dismiss(banner: NotificationBanner) = intent {
        reduce { if (state.banner?.id == banner.id) state.copy(banner = null) else state }
    }

    private fun Notification.toBanner(): NotificationBanner {
        val sender = senderUsername?.takeIf { type in CommentTypes }
        return NotificationBanner(
            id = ++lastId,
            type = type,
            title = sender ?: title,
            message = when {
                sender != null -> message.removePrefix("${sender}님이 ")
                type == NotificationType.SUBSCRIPTION_RENEWAL_FAILED -> "결제 정보를 확인해주세요"
                else -> message
            },
            isFromUser = sender != null,
            senderAvatarUrl = senderAvatarUrl,
            imageUrl = imageUrl,
            notificationId = id,
            targetType = targetType,
            targetId = targetId,
            deepLink = deepLink
        )
    }

    private fun Message.toBanner() = NotificationBanner(
        id = ++lastId,
        type = NotificationType.CHAT_MESSAGE,
        title = sender.name,
        message = previewText(),
        isFromUser = true,
        senderAvatarUrl = sender.smallAvatarUrl,
        targetType = "CHAT",
        targetId = roomId
    )
}
