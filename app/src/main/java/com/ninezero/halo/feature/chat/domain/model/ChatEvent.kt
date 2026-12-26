package com.ninezero.halo.feature.chat.domain.model

sealed interface ChatEvent {
    data object Connected : ChatEvent
    data class MessageReceived(val message: Message) : ChatEvent
    data class MessagesRead(val roomId: Int, val messageIds: List<Int>, val readerId: Int) : ChatEvent
    data class MessageDeleted(val roomId: Int, val messageId: Int) : ChatEvent
    data class RoomRead(val roomId: Int) : ChatEvent
    data class RoomArchived(val roomId: Int, val archived: Boolean) : ChatEvent
    data class RoomMuted(val roomId: Int, val muted: Boolean) : ChatEvent
    data class RoomCleared(val roomId: Int) : ChatEvent
    data class Error(val error: String) : ChatEvent
}
