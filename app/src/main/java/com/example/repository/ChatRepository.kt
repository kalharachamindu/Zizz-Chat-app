package com.example.repository

import android.net.Uri
import android.util.Log
import com.example.model.Chat
import com.example.model.MediaType
import com.example.model.Message
import com.example.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ChatRepository private constructor() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val storage: FirebaseStorage by lazy { FirebaseStorage.getInstance() }

    companion object {
        @Volatile
        private var INSTANCE: ChatRepository? = null

        fun getInstance(): ChatRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ChatRepository().also { INSTANCE = it }
            }
        }
    }

    val currentUserId: String?
        get() = auth.currentUser?.uid

    val currentUserEmail: String?
        get() = auth.currentUser?.email

    val isEmailVerified: Boolean
        get() = auth.currentUser?.isEmailVerified ?: true

    // --- Authentication Operations ---

    suspend fun login(email: String, pass: String): Result<User> {
        val trimmedEmail = email.trim().lowercase()
        return try {
            val authResult = auth.signInWithEmailAndPassword(trimmedEmail, pass.trim()).await()
            val uid = authResult.user?.uid ?: throw Exception("User ID null after authentication")
            updateOnlineStatus(uid, true)
            val user = getUserProfile(uid) ?: User(uid = uid, email = trimmedEmail, displayName = trimmedEmail.substringBefore("@"))
            Result.success(user)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Login error for email: $trimmedEmail", e)
            Result.failure(e)
        }
    }

    suspend fun signUp(email: String, pass: String, displayName: String): Result<User> {
        val trimmedEmail = email.trim().lowercase()
        return try {
            val authResult = auth.createUserWithEmailAndPassword(trimmedEmail, pass.trim()).await()
            val firebaseUser = authResult.user ?: throw Exception("Signup failed, firebaseUser is null")
            val uid = firebaseUser.uid

            try {
                firebaseUser.sendEmailVerification().await()
            } catch (e: Exception) {
                Log.w("ChatRepository", "Failed to send verification email during signup", e)
            }

            val newUser = User(
                uid = uid,
                displayName = displayName.trim().ifBlank { trimmedEmail.substringBefore("@") },
                email = trimmedEmail,
                isOnline = true,
                createdAt = System.currentTimeMillis()
            )

            try {
                firestore.collection("users").document(uid).set(newUser).await()
            } catch (e: Exception) {
                Log.w("ChatRepository", "Failed to save user in Firestore during signup", e)
            }
            Result.success(newUser)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Signup error for email: $trimmedEmail", e)
            Result.failure(e)
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error sending password reset to: $email", e)
            Result.failure(e)
        }
    }

    suspend fun sendEmailVerification(): Result<Unit> {
        return try {
            auth.currentUser?.sendEmailVerification()?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error sending email verification", e)
            Result.failure(e)
        }
    }

    fun logout() {
        val uid = currentUserId
        if (uid != null) {
            updateOnlineStatus(uid, false)
        }
        try {
            auth.signOut()
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error signing out", e)
        }
    }

    // --- User Profile Operations ---

    suspend fun getUserProfile(uid: String): User? {
        if (uid.isBlank()) return null
        return try {
            val doc = firestore.collection("users").document(uid).get().await()
            doc.toObject(User::class.java)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error fetching user profile for $uid", e)
            null
        }
    }

    fun getUserProfileFlow(uid: String): Flow<User?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            awaitClose {}
            return@callbackFlow
        }

        val listener = firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ChatRepository", "Error listening to user profile $uid", error)
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toObject(User::class.java))
            }
        awaitClose { listener.remove() }
    }

    fun getAllUsersFlow(): Flow<List<User>> = callbackFlow {
        val listener = firestore.collection("users")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ChatRepository", "Error listening to all users", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val users = snapshot?.documents?.mapNotNull { it.toObject(User::class.java) } ?: emptyList()
                trySend(users)
            }
        awaitClose { listener.remove() }
    }

    suspend fun findUserByEmail(email: String): Result<User> {
        return try {
            val targetEmail = email.trim().lowercase()
            val querySnapshot = firestore.collection("users")
                .whereEqualTo("email", targetEmail)
                .get().await()

            val user = querySnapshot.documents.firstOrNull()?.toObject(User::class.java)
            if (user != null) {
                Result.success(user)
            } else {
                Result.failure(Exception("No user registered with email '$targetEmail'"))
            }
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error finding user by email: $email", e)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(displayName: String, status: String, photoUrl: String): Result<Unit> {
        val uid = currentUserId ?: return Result.failure(Exception("User not authenticated"))

        return try {
            val updates = mapOf(
                "displayName" to displayName,
                "status" to status,
                "photoUrl" to photoUrl
            )
            firestore.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error updating profile for $uid", e)
            Result.failure(e)
        }
    }

    fun updateOnlineStatus(uid: String, isOnline: Boolean) {
        if (uid.isBlank()) return
        try {
            val updates = mapOf(
                "isOnline" to isOnline,
                "lastSeen" to System.currentTimeMillis()
            )
            firestore.collection("users").document(uid).update(updates)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Failed to update online status for $uid", e)
        }
    }

    suspend fun updateFcmToken(token: String) {
        val uid = currentUserId ?: return
        try {
            firestore.collection("users").document(uid).update("fcmToken", token).await()
        } catch (e: Exception) {
            Log.e("ChatRepository", "Failed to update FCM token for $uid", e)
        }
    }

    // --- Chat Operations ---

    fun getUserChatsFlow(userId: String): Flow<List<Chat>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }

        val listener = firestore.collection("chats")
            .whereArrayContains("members", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ChatRepository", "Error listening to chats for $userId", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val chats = snapshot?.documents
                    ?.mapNotNull { it.toObject(Chat::class.java) }
                    ?.sortedByDescending { it.lastMessageTimestamp }
                    ?: emptyList()
                trySend(chats)
            }
        awaitClose { listener.remove() }
    }

    suspend fun getOrCreatePrivateChat(currentUserId: String, otherUserId: String): Result<String> {
        if (currentUserId.isBlank() || otherUserId.isBlank()) {
            return Result.failure(Exception("Invalid user IDs for private chat"))
        }

        return try {
            val snapshot = firestore.collection("chats")
                .whereEqualTo("isGroup", false)
                .whereArrayContains("members", currentUserId)
                .get().await()

            val existingChat = snapshot.documents
                .mapNotNull { it.toObject(Chat::class.java) }
                .firstOrNull { it.members.contains(otherUserId) }

            if (existingChat != null) {
                return Result.success(existingChat.chatId)
            }

            val newChatId = UUID.randomUUID().toString()
            val newChat = Chat(
                chatId = newChatId,
                isGroup = false,
                createdBy = currentUserId,
                members = listOf(currentUserId, otherUserId),
                admins = listOf(currentUserId, otherUserId),
                lastMessage = "Chat started",
                lastMessageTimestamp = System.currentTimeMillis(),
                lastMessageSenderId = currentUserId,
                unreadCount = mapOf(currentUserId to 0, otherUserId to 0)
            )

            firestore.collection("chats").document(newChatId).set(newChat).await()
            Result.success(newChatId)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error starting private chat between $currentUserId and $otherUserId", e)
            Result.failure(e)
        }
    }

    suspend fun createGroupChat(
        groupName: String,
        members: List<String>,
        groupPhoto: String = ""
    ): Result<String> {
        val uid = currentUserId ?: return Result.failure(Exception("Not authenticated"))
        val allMembers = (members + uid).distinct()
        val newChatId = UUID.randomUUID().toString()
        val unreadMap = allMembers.associateWith { 0 }

        val groupChat = Chat(
            chatId = newChatId,
            isGroup = true,
            groupName = groupName,
            groupPhoto = groupPhoto,
            createdBy = uid,
            members = allMembers,
            admins = listOf(uid),
            lastMessage = "Group created: $groupName",
            lastMessageTimestamp = System.currentTimeMillis(),
            lastMessageSenderId = uid,
            unreadCount = unreadMap
        )

        return try {
            firestore.collection("chats").document(newChatId).set(groupChat).await()
            Result.success(newChatId)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error creating group chat $groupName", e)
            Result.failure(e)
        }
    }

    fun getChatFlow(chatId: String): Flow<Chat?> = callbackFlow {
        if (chatId.isBlank()) {
            trySend(null)
            awaitClose {}
            return@callbackFlow
        }

        val listener = firestore.collection("chats").document(chatId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ChatRepository", "Error listening to chat $chatId", error)
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toObject(Chat::class.java))
            }
        awaitClose { listener.remove() }
    }

    // --- Message Operations ---

    fun getMessagesFlow(chatId: String): Flow<List<Message>> = callbackFlow {
        if (chatId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }

        val listener = firestore.collection("chats").document(chatId)
            .collection("messages")
            .orderBy("timestamp")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ChatRepository", "Error listening to messages in chat $chatId", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val messages = snapshot?.documents?.mapNotNull { it.toObject(Message::class.java) } ?: emptyList()
                trySend(messages)
            }
        awaitClose { listener.remove() }
    }

    suspend fun sendMessage(
        chatId: String,
        senderId: String,
        senderName: String,
        senderPhotoUrl: String,
        text: String,
        mediaUrl: String = "",
        mediaType: MediaType = MediaType.TEXT,
        fileName: String = "",
        fileSize: Long = 0L,
        replyToMessageId: String = "",
        replyToSenderName: String = "",
        replyToText: String = ""
    ): Result<String> {
        val messageId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val newMessage = Message(
            messageId = messageId,
            chatId = chatId,
            senderId = senderId,
            senderName = senderName,
            senderPhotoUrl = senderPhotoUrl,
            text = text,
            mediaUrl = mediaUrl,
            mediaType = mediaType.name,
            fileName = fileName,
            fileSize = fileSize,
            timestamp = now,
            readBy = listOf(senderId),
            replyToMessageId = replyToMessageId,
            replyToSenderName = replyToSenderName,
            replyToText = replyToText
        )

        val displaySnippet = when (mediaType) {
            MediaType.IMAGE -> "📷 Photo"
            MediaType.FILE -> "📄 File: $fileName"
            MediaType.VOICE -> "🎤 Voice note"
            else -> text
        }

        return try {
            firestore.collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .set(newMessage).await()

            val chatDocRef = firestore.collection("chats").document(chatId)
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(chatDocRef)
                val chat = snapshot.toObject(Chat::class.java)
                if (chat != null) {
                    val updatedUnread = chat.unreadCount.toMutableMap()
                    chat.members.filter { it != senderId }.forEach { memberUid ->
                        updatedUnread[memberUid] = (updatedUnread[memberUid] ?: 0) + 1
                    }
                    transaction.update(
                        chatDocRef,
                        mapOf(
                            "lastMessage" to displaySnippet,
                            "lastMessageTimestamp" to now,
                            "lastMessageSenderId" to senderId,
                            "unreadCount" to updatedUnread
                        )
                    )
                }
            }.await()

            Result.success(messageId)
        } catch (e: Exception) {
            Log.e("ChatRepository", "sendMessage error in chat $chatId", e)
            Result.failure(e)
        }
    }

    suspend fun markMessagesAsRead(chatId: String, userId: String) {
        if (chatId.isBlank() || userId.isBlank()) return
        try {
            val chatRef = firestore.collection("chats").document(chatId)
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(chatRef)
                val chat = snapshot.toObject(Chat::class.java)
                if (chat != null) {
                    val updatedUnread = chat.unreadCount.toMutableMap()
                    updatedUnread[userId] = 0
                    transaction.update(chatRef, "unreadCount", updatedUnread)
                }
            }.await()
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error marking messages as read in chat $chatId", e)
        }
    }

    suspend fun updateTypingStatus(chatId: String, userId: String, isTyping: Boolean) {
        if (chatId.isBlank() || userId.isBlank()) return
        try {
            val key = "typingUsers.$userId"
            firestore.collection("chats").document(chatId).update(key, isTyping)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error updating typing status in $chatId for $userId", e)
        }
    }

    suspend fun editMessage(chatId: String, messageId: String, newText: String): Result<Unit> {
        return try {
            firestore.collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to newText,
                        "isEdited" to true
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error editing message $messageId in chat $chatId", e)
            Result.failure(e)
        }
    }

    suspend fun deleteMessageForMe(chatId: String, messageId: String, userId: String): Result<Unit> {
        return try {
            firestore.collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .update("deletedForUsers", FieldValue.arrayUnion(userId))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error deleting message $messageId for me in $chatId", e)
            Result.failure(e)
        }
    }

    suspend fun deleteMessageForEveryone(chatId: String, messageId: String): Result<Unit> {
        return try {
            firestore.collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "deletedForEveryone" to true,
                        "text" to "This message was deleted"
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error deleting message $messageId for everyone in $chatId", e)
            Result.failure(e)
        }
    }

    // --- File Storage Operations ---

    suspend fun uploadFile(uri: Uri, pathPrefix: String = "attachments"): Result<String> {
        return try {
            val filename = "${UUID.randomUUID()}_${uri.lastPathSegment ?: "file"}"
            val ref = storage.reference.child("$pathPrefix/$filename")
            ref.putFile(uri).await()
            val downloadUrl = ref.downloadUrl.await().toString()
            Result.success(downloadUrl)
        } catch (e: Exception) {
            Log.e("ChatRepository", "uploadFile error for URI: $uri", e)
            Result.failure(e)
        }
    }
}
