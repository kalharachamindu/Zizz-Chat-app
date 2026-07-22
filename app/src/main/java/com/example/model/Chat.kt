package com.example.model

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Chat(
    val chatId: String = "",
    val isGroup: Boolean = false,
    val groupName: String = "",
    val groupPhoto: String = "",
    val createdBy: String = "",
    val members: List<String> = emptyList(),
    val admins: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastMessageTimestamp: Long = System.currentTimeMillis(),
    val lastMessageSenderId: String = "",
    val typingUsers: Map<String, Boolean> = emptyMap(),
    val unreadCount: Map<String, Int> = emptyMap()
) {
    fun getOtherUserId(currentUserId: String): String {
        return members.firstOrNull { it != currentUserId } ?: ""
    }

    fun getUnreadForUser(currentUserId: String): Int {
        return unreadCount[currentUserId] ?: 0
    }

    fun isUserTyping(userId: String): Boolean {
        return typingUsers[userId] == true
    }
}
