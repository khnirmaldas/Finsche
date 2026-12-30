package com.finsche.app.ui.screens.auth

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsche.app.BuildConfig
import com.finsche.app.core.security.AppPreferences
import com.finsche.app.core.security.AuthAction
import com.finsche.app.core.security.AuthErrorMapper
import com.finsche.app.core.security.AuthThrottle
import com.finsche.app.core.security.UserPreferences
import com.finsche.app.data.repository.AuthRepository
import com.finsche.app.data.repository.FinscheRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val AUTH_VM_TAG = "FinscheAuthVM"

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val infoMessage: String? = null,
    val isSuccess: Boolean = false,
    val cooldownSecondsRemaining: Int = 0
) {
    val isCooldownActive: Boolean get() = cooldownSecondsRemaining > 0
}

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

    private val throttle = AuthThrottle()
    private var cooldownJob: Job? = null

    val isSupabaseConfigured: Boolean get() = authRepository.isSupabaseConfigured
    val isGoogleOAuthAvailable: Boolean get() = authRepository.isGoogleOAuthAvailable

    private fun startCooldownTicker() {
        cooldownJob?.cancel()
        val initial = throttle.remainingCooldownAnySeconds()
        if (initial <= 0) {
            _uiState.value = _uiState.value.copy(cooldownSecondsRemaining = 0)
            return
        }
        cooldownJob = viewModelScope.launch {
            while (true) {
                val rem = throttle.remainingCooldownAnySeconds()
                _uiState.value = _uiState.value.copy(cooldownSecondsRemaining = rem)
                if (rem <= 0) break
                delay(1000L)
            }
        }
    }

    private fun rejectIfThrottled(action: AuthAction): Boolean {
        val rem = throttle.remainingCooldownSeconds(action)
        if (rem > 0) {
            _uiState.value = AuthUiState(
                error = "Too many attempts. Please wait ${rem}s before trying again.",
                cooldownSecondsRemaining = rem
            )
            startCooldownTicker()
            return true
        }
        return false
    }

    suspend fun resolveStartDestination(): String {
        val prefs = userPreferences.preferences.first()
        if (!prefs.onboardingCompleted) return "onboarding"
        if (!prefs.isLoggedIn || prefs.currentUserId.isBlank()) return "auth"
        // In release builds, reject any previously saved insecure LOCAL session.
        if (!BuildConfig.DEBUG && prefs.authMode.equals("LOCAL", ignoreCase = true)) {
            userPreferences.clearSession()
            return "auth"
        }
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
        if (rejectIfThrottled(AuthAction.LOGIN)) return
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.signInWithEmail(email, password)
                .onSuccess {
                    throttle.recordSuccess(AuthAction.LOGIN)
                    userPreferences.setOnboardingCompleted(true)
                    _uiState.value = AuthUiState(isSuccess = true)
                }
                .onFailure { err ->
                    if (BuildConfig.DEBUG) {
                        Log.w(AUTH_VM_TAG, "signInWithEmail failed type=${err::class.java.simpleName}")
                    }
                    val cd = throttle.recordFailure(AuthAction.LOGIN, AuthErrorMapper.isRateLimitError(err))
                    _uiState.value = AuthUiState(
                        error = AuthErrorMapper.toUserMessage(err),
                        cooldownSecondsRemaining = cd
                    )
                    if (cd > 0) startCooldownTicker()
                }
        }
    }

    fun signUpWithEmail(fullName: String, email: String, password: String) {
        if (rejectIfThrottled(AuthAction.SIGNUP)) return
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.signUpWithEmail(fullName, email, password)
                .onSuccess {
                    throttle.recordSuccess(AuthAction.SIGNUP)
                    userPreferences.setOnboardingCompleted(true)
                    _uiState.value = AuthUiState(isSuccess = true)
                }
                .onFailure { err ->
                    if (BuildConfig.DEBUG) {
                        Log.w(AUTH_VM_TAG, "signUpWithEmail failed type=${err::class.java.simpleName}")
                    }
                    val cd = throttle.recordFailure(AuthAction.SIGNUP, AuthErrorMapper.isRateLimitError(err))
                    _uiState.value = AuthUiState(
                        error = AuthErrorMapper.toUserMessage(err),
                        cooldownSecondsRemaining = cd
                    )
                    if (cd > 0) startCooldownTicker()
                }
        }
    }

    fun signInWithGoogleToken(idToken: String, displayName: String?, email: String?) {
        if (rejectIfThrottled(AuthAction.GOOGLE)) return
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.signInWithGoogleIdToken(idToken, displayName, email)
                .onSuccess {
                    throttle.recordSuccess(AuthAction.GOOGLE)
                    userPreferences.setOnboardingCompleted(true)
                    _uiState.value = AuthUiState(isSuccess = true)
                }
                .onFailure { err ->
                    if (BuildConfig.DEBUG) {
                        Log.w(AUTH_VM_TAG, "signInWithGoogleToken failed type=${err::class.java.simpleName}")
                    }
                    val cd = throttle.recordFailure(AuthAction.GOOGLE, AuthErrorMapper.isRateLimitError(err))
                    _uiState.value = AuthUiState(
                        error = AuthErrorMapper.toUserMessage(err),
                        cooldownSecondsRemaining = cd
                    )
                    if (cd > 0) startCooldownTicker()
                }
        }
    }

    fun sendPasswordReset(email: String) {
        if (rejectIfThrottled(AuthAction.PASSWORD_RESET)) return
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.sendPasswordReset(email)
                .onSuccess {
                    throttle.recordSuccess(AuthAction.PASSWORD_RESET)
                    _uiState.value = AuthUiState(
                        infoMessage = "If an account exists for that email, a password reset link has been sent.",
                        cooldownSecondsRemaining = throttle.remainingCooldownSeconds(AuthAction.PASSWORD_RESET)
                    )
                    startCooldownTicker()
                }
                .onFailure { err ->
                    if (BuildConfig.DEBUG) {
                        Log.w(AUTH_VM_TAG, "sendPasswordReset failed type=${err::class.java.simpleName}")
                    }
                    val cd = throttle.recordFailure(AuthAction.PASSWORD_RESET, AuthErrorMapper.isRateLimitError(err))
                    _uiState.value = AuthUiState(
                        error = AuthErrorMapper.toUserMessage(err),
                        cooldownSecondsRemaining = cd
                    )
                    if (cd > 0) startCooldownTicker()
                }
        }
    }

    fun showError(message: String) {
        _uiState.value = _uiState.value.copy(error = message, isLoading = false)
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, infoMessage = null)
    }
}
