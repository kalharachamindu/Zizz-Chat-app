package com.example.ui.chat

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.Chat
import com.example.model.MediaType
import com.example.model.Message
import com.example.model.User
import com.example.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatDetailViewModel(
    val chatId: String,
    private val repository: ChatRepository = ChatRepository.getInstance()
) : ViewModel() {

    private val _messageInput = MutableStateFlow("")
    val messageInput: StateFlow<String> = _messageInput.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _replyingToMessage = MutableStateFlow<Message?>(null)
    val replyingToMessage: StateFlow<Message?> = _replyingToMessage.asStateFlow()

    private val _editingMessage = MutableStateFlow<Message?>(null)
    val editingMessage: StateFlow<Message?> = _editingMessage.asStateFlow()

    private val _selectedAttachmentUri = MutableStateFlow<Uri?>(null)
    val selectedAttachmentUri: StateFlow<Uri?> = _selectedAttachmentUri.asStateFlow()

    private val _selectedMediaType = MutableStateFlow(MediaType.TEXT)
    val selectedMediaType: StateFlow<MediaType> = _selectedMediaType.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val currentUserId: String = repository.currentUserId ?: ""

    val chat: StateFlow<Chat?> = repository.getChatFlow(chatId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentUserProfile: StateFlow<User?> = repository.getUserProfileFlow(currentUserId)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val rawMessages: StateFlow<List<Message>> = repository.getMessagesFlow(chatId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Map of member userId -> User profile
    private val _memberUsers = MutableStateFlow<Map<String, User>>(emptyMap())
    val memberUsers: StateFlow<Map<String, User>> = _memberUsers.asStateFlow()

    // Filtered & Searchable messages
    val messages: StateFlow<List<Message>> = combine(rawMessages, _searchQuery) { list, query ->
        val visibleList = list.filter { !it.isDeletedFor(currentUserId) }
        if (query.isBlank()) {
            visibleList
        } else {
            visibleList.filter { it.text.contains(query, ignoreCase = true) || it.senderName.contains(query, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Mark messages as read when opening chat
        markAsRead()

        // Fetch profiles of chat members
        viewModelScope.launch {
            chat.collect { currentChat ->
                if (currentChat != null) {
                    val map = _memberUsers.value.toMutableMap()
                    currentChat.members.forEach { uid ->
                        if (!map.containsKey(uid)) {
                            val user = repository.getUserProfile(uid)
                            if (user != null) {
                                map[uid] = user
                            }
                        }
                    }
                    _memberUsers.value = map
                }
            }
        }
    }

    fun markAsRead() {
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                repository.markMessagesAsRead(chatId, currentUserId)
            }
        }
    }

    fun onMessageInputChange(text: String) {
        _messageInput.value = text
        // Update typing indicator in real time
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                repository.updateTypingStatus(chatId, currentUserId, text.isNotBlank())
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setReplyingTo(message: Message?) {
        _replyingToMessage.value = message
        _editingMessage.value = null
    }

    fun setEditingMessage(message: Message?) {
        _editingMessage.value = message
        _replyingToMessage.value = null
        _messageInput.value = message?.text ?: ""
    }

    fun setAttachment(uri: Uri?, mediaType: MediaType) {
        _selectedAttachmentUri.value = uri
        _selectedMediaType.value = mediaType
    }

    fun clearAttachment() {
        _selectedAttachmentUri.value = null
        _selectedMediaType.value = MediaType.TEXT
    }

    fun sendMessage() {
        val text = _messageInput.value.trim()
        val attachmentUri = _selectedAttachmentUri.value
        val mediaType = _selectedMediaType.value
        val editing = _editingMessage.value
        val replying = _replyingToMessage.value

        if (editing != null) {
            // Editing existing message
            if (text.isBlank()) return
            viewModelScope.launch {
                val result = repository.editMessage(chatId, editing.messageId, text)
                result.onSuccess {
                    _editingMessage.value = null
                    _messageInput.value = ""
                }.onFailure { ex ->
                    _errorMessage.value = "Failed to edit message: ${ex.localizedMessage}"
                }
            }
            return
        }

        if (text.isBlank() && attachmentUri == null) return

        val user = currentUserProfile.value
        val senderName = user?.displayName?.ifBlank { user.email.substringBefore("@") } ?: "User"
        val senderPhotoUrl = user?.photoUrl ?: ""

        viewModelScope.launch {
            _isUploading.value = true
            var mediaUrl = ""
            var fileName = ""
            var fileSize = 0L

            if (attachmentUri != null) {
                fileName = attachmentUri.lastPathSegment ?: "file"
                val uploadResult = repository.uploadFile(attachmentUri)
                uploadResult.onSuccess { url ->
                    mediaUrl = url
                }.onFailure {
                    _errorMessage.value = "File upload failed, sending local reference."
                    mediaUrl = attachmentUri.toString()
                }
            }

            val sendResult = repository.sendMessage(
                chatId = chatId,
                senderId = currentUserId,
                senderName = senderName,
                senderPhotoUrl = senderPhotoUrl,
                text = text,
                mediaUrl = mediaUrl,
                mediaType = mediaType,
                fileName = fileName,
                fileSize = fileSize,
                replyToMessageId = replying?.messageId ?: "",
                replyToSenderName = replying?.senderName ?: "",
                replyToText = replying?.text ?: ""
            )

            sendResult.onSuccess {
                _messageInput.value = ""
                clearAttachment()
                _replyingToMessage.value = null
                repository.updateTypingStatus(chatId, currentUserId, false)
            }.onFailure { ex ->
                _errorMessage.value = "Failed to send message: ${ex.localizedMessage}"
            }

            _isUploading.value = false
        }
    }

    fun deleteMessageForMe(message: Message) {
        viewModelScope.launch {
            repository.deleteMessageForMe(chatId, message.messageId, currentUserId)
        }
    }

    fun deleteMessageForEveryone(message: Message) {
        viewModelScope.launch {
            repository.deleteMessageForEveryone(chatId, message.messageId)
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        // Reset typing indicator on exit
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                repository.updateTypingStatus(chatId, currentUserId, false)
            }
        }
    }
}
