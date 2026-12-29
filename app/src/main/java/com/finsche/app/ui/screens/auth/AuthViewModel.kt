package com.finsche.app.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsche.app.core.security.AppPreferences
import com.finsche.app.core.security.UserPreferences
import com.finsche.app.data.repository.AuthRepository
import com.finsche.app.data.repository.FinscheRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val infoMessage: String? = null,
    val isSuccess: Boolean = false
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val finscheRepository: FinscheRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = userPreferences.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val isSupabaseConfigured: Boolean get() = authRepository.isSupabaseConfigured
    val isGoogleOAuthAvailable: Boolean get() = authRepository.isGoogleOAuthAvailable

    suspend fun resolveStartDestination(): String {
        val prefs = userPreferences.preferences.first()
        if (!prefs.onboardingCompleted) return "onboarding"
        if (!prefs.isLoggedIn || prefs.currentUserId.isBlank()) return "auth"
        // Quietly process any due local recurring rules on launch (idempotent)
        runCatching { finscheRepository.processDueRecurringLocal(prefs.currentUserId) }
        return "home"
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            userPreferences.setOnboardingCompleted(true)
        }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.signInWithEmail(email, password)
                .onSuccess {
                    userPreferences.setOnboardingCompleted(true)
                    _uiState.value = AuthUiState(isSuccess = true)
                }
                .onFailure {
                    _uiState.value = AuthUiState(error = it.message ?: "Sign-in failed")
                }
        }
    }

    fun signUpWithEmail(fullName: String, email: String, password: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.signUpWithEmail(fullName, email, password)
                .onSuccess {
                    userPreferences.setOnboardingCompleted(true)
                    _uiState.value = AuthUiState(isSuccess = true)
                }
                .onFailure {
                    _uiState.value = AuthUiState(error = it.message ?: "Account creation failed")
                }
        }
    }

    fun signInWithGoogleToken(idToken: String, displayName: String?, email: String?) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.signInWithGoogleIdToken(idToken, displayName, email)
                .onSuccess {
                    userPreferences.setOnboardingCompleted(true)
                    _uiState.value = AuthUiState(isSuccess = true)
                }
                .onFailure {
                    _uiState.value = AuthUiState(error = it.message ?: "Google sign-in failed")
                }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.sendPasswordReset(email)
                .onSuccess {
                    _uiState.value = AuthUiState(infoMessage = "Password reset link sent to $email")
                }
                .onFailure {
                    _uiState.value = AuthUiState(error = it.message ?: "Unable to send reset link")
                }
        }
    }

    fun showError(message: String) {
        _uiState.value = AuthUiState(error = message)
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, infoMessage = null)
    }
}
