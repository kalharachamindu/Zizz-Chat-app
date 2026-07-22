package com.example.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.User
import com.example.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    object Idle : AuthUiState
    object Loading : AuthUiState
    data class Authenticated(val user: User) : AuthUiState
    data class Error(val message: String) : AuthUiState
    data class Message(val message: String) : AuthUiState
}

class AuthViewModel(
    private val repository: ChatRepository = ChatRepository.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        val currentUid = repository.currentUserId
        if (currentUid != null) {
            checkUserSession(currentUid)
        }
    }

    fun checkUserSession(uid: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val user = repository.getUserProfile(uid)
            if (user != null) {
                _uiState.value = AuthUiState.Authenticated(user)
            } else {
                _uiState.value = AuthUiState.Authenticated(
                    User(uid = uid, email = repository.currentUserEmail ?: "")
                )
            }
        }
    }

    fun login(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _uiState.value = AuthUiState.Error("Please fill in both email and password.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = repository.login(email.trim(), pass.trim())
            result.onSuccess { user ->
                _uiState.value = AuthUiState.Authenticated(user)
            }.onFailure { ex ->
                _uiState.value = AuthUiState.Error(ex.localizedMessage ?: "Login failed. Check your credentials.")
            }
        }
    }

    fun signUp(email: String, pass: String, displayName: String) {
        if (email.isBlank() || pass.isBlank() || displayName.isBlank()) {
            _uiState.value = AuthUiState.Error("Please enter your name, email, and password.")
            return
        }
        if (pass.length < 6) {
            _uiState.value = AuthUiState.Error("Password must be at least 6 characters.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = repository.signUp(email.trim(), pass.trim(), displayName.trim())
            result.onSuccess { user ->
                _uiState.value = AuthUiState.Authenticated(user)
            }.onFailure { ex ->
                _uiState.value = AuthUiState.Error(ex.localizedMessage ?: "Sign up failed. Try again.")
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _uiState.value = AuthUiState.Error("Please enter your email to reset password.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = repository.sendPasswordReset(email.trim())
            result.onSuccess {
                _uiState.value = AuthUiState.Message("Password reset email sent! Check your inbox.")
            }.onFailure { ex ->
                _uiState.value = AuthUiState.Error(ex.localizedMessage ?: "Failed to send reset email.")
            }
        }
    }

    fun sendEmailVerification() {
        viewModelScope.launch {
            val result = repository.sendEmailVerification()
            result.onSuccess {
                _uiState.value = AuthUiState.Message("Verification email sent! Please check your inbox.")
            }.onFailure { ex ->
                _uiState.value = AuthUiState.Error(ex.localizedMessage ?: "Failed to send verification email.")
            }
        }
    }

    fun clearState() {
        _uiState.value = AuthUiState.Idle
    }

    fun logout() {
        repository.logout()
        _uiState.value = AuthUiState.Idle
    }
}
