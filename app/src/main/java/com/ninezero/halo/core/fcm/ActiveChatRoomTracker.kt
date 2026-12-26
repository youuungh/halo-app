package com.ninezero.halo.core.fcm

object ActiveChatRoomTracker {
    @Volatile
    var activeRoomId: Int? = null
        private set

    fun enter(roomId: Int) {
        if (roomId > 0) activeRoomId = roomId
    }

    fun leave(roomId: Int) {
        // 이미 다른 방에 들어갔으면 유지
        if (activeRoomId == roomId) activeRoomId = null
    }
}
