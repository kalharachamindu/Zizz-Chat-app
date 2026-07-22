package com.example.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.Chat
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

enum class MainTab {
    CHATS, CONTACTS, PROFILE
}

class MainViewModel(
    private val repository: ChatRepository = ChatRepository.getInstance()
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(MainTab.CHATS)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _chatSearchQuery = MutableStateFlow("")
    val chatSearchQuery: StateFlow<String> = _chatSearchQuery.asStateFlow()

    private val _contactSearchQuery = MutableStateFlow("")
    val contactSearchQuery: StateFlow<String> = _contactSearchQuery.asStateFlow()

    private val _createdChatId = MutableStateFlow<String?>(null)
    val createdChatId: StateFlow<String?> = _createdChatId.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val currentUserId: String?
        get() = repository.currentUserId

    val currentUser: StateFlow<User?> = (currentUserId?.let { uid ->
        repository.getUserProfileFlow(uid)
    } ?: flowOf(null)).stateIn(viewModelScope, SharingStarted.Lazily, null)

    val allUsers: StateFlow<List<User>> = repository.getAllUsersFlow().combine(_contactSearchQuery) { users, query ->
        val uid = currentUserId ?: ""
        val filtered = users.filter { it.uid != uid }
        if (query.isBlank()) {
            filtered
        } else {
            filtered.filter {
                it.displayName.contains(query, ignoreCase = true) ||
                        it.email.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userChats: StateFlow<List<Chat>> = (currentUserId?.let { uid ->
        repository.getUserChatsFlow(uid)
    } ?: flowOf(emptyList())).combine(_chatSearchQuery) { chats, query ->
        if (query.isBlank()) {
            chats
        } else {
            chats.filter { chat ->
                chat.groupName.contains(query, ignoreCase = true) ||
                        chat.lastMessage.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    fun setChatSearchQuery(query: String) {
        _chatSearchQuery.value = query
    }

    fun setContactSearchQuery(query: String) {
        _contactSearchQuery.value = query
    }

    fun addFriendByEmail(email: String, onUserFound: (User) -> Unit) {
        if (email.isBlank()) {
            _statusMessage.value = "Please enter an email address."
            return
        }
        viewModelScope.launch {
            val result = repository.findUserByEmail(email.trim())
            result.onSuccess { user ->
                if (user.uid == currentUserId) {
                    _statusMessage.value = "You cannot add yourself as a friend."
                } else {
                    _statusMessage.value = "User found: ${user.displayName.ifBlank { user.email }}"
                    onUserFound(user)
                }
            }.onFailure { ex ->
                _statusMessage.value = ex.localizedMessage ?: "No user found with email '$email'"
            }
        }
    }

    fun startPrivateChat(otherUser: User, onChatReady: (String) -> Unit) {
        val myUid = currentUserId ?: return
        viewModelScope.launch {
            val result = repository.getOrCreatePrivateChat(myUid, otherUser.uid)
            result.onSuccess { chatId ->
                onChatReady(chatId)
            }.onFailure { ex ->
                _statusMessage.value = "Error starting chat: ${ex.localizedMessage}"
            }
        }
    }

    fun createGroupChat(groupName: String, selectedUserIds: List<String>, onGroupCreated: (String) -> Unit) {
        if (groupName.isBlank()) {
            _statusMessage.value = "Please enter a group name."
            return
        }
        if (selectedUserIds.isEmpty()) {
            _statusMessage.value = "Please select at least 1 member."
            return
        }
        viewModelScope.launch {
            val result = repository.createGroupChat(groupName.trim(), selectedUserIds)
            result.onSuccess { chatId ->
                onGroupCreated(chatId)
            }.onFailure { ex ->
                _statusMessage.value = "Error creating group: ${ex.localizedMessage}"
            }
        }
    }

    fun updateProfile(displayName: String, status: String, photoUrl: String) {
        viewModelScope.launch {
            val result = repository.updateProfile(displayName, status, photoUrl)
            result.onSuccess {
                _statusMessage.value = "Profile updated successfully!"
            }.onFailure { ex ->
                _statusMessage.value = "Failed to update profile: ${ex.localizedMessage}"
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun logout() {
        repository.logout()
    }
}
