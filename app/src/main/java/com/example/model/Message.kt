package com.example.model

import com.google.firebase.firestore.IgnoreExtraProperties

enum class MediaType {
    TEXT, IMAGE, FILE, VOICE
}

@IgnoreExtraProperties
data class Message(
    val messageId: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderPhotoUrl: String = "",
    val text: String = "",
    val mediaUrl: String = "",
    val mediaType: String = MediaType.TEXT.name,
    val fileName: String = "",
    val fileSize: Long = 0L,
    val timestamp: Long = System.currentTimeMillis(),
    val readBy: List<String> = emptyList(),
    val isEdited: Boolean = false,
    val replyToMessageId: String = "",
    val replyToSenderName: String = "",
    val replyToText: String = "",
    val deletedForEveryone: Boolean = false,
    val deletedForUsers: List<String> = emptyList()
) {
    fun isReadBy(userId: String): Boolean = readBy.contains(userId)
    fun isDeletedFor(userId: String): Boolean = deletedForEveryone || deletedForUsers.contains(userId)
}
