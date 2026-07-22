package com.example.model

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class User(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val status: String = "Hey there! I am using Zizz Chat.",
    @field:JunctionProperty
    val isOnline: Boolean = false,
    val lastSeen: Long = System.currentTimeMillis(),
    val fcmToken: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    // Helper to get initials if photo is empty
    fun getInitials(): String {
        if (displayName.isBlank()) return "U"
        val parts = displayName.trim().split(" ")
        return if (parts.size >= 2) {
            "${parts[0].firstOrNull()?.uppercaseChar() ?: ""}${parts[1].firstOrNull()?.uppercaseChar() ?: ""}"
        } else {
            displayName.take(2).uppercase()
        }
    }
}

annotation class JunctionProperty
