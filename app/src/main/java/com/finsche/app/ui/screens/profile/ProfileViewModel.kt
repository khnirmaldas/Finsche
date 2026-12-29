package com.finsche.app.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsche.app.core.security.AppPreferences
import com.finsche.app.core.security.UserPreferences
import com.finsche.app.data.repository.AuthRepository
import com.finsche.app.data.repository.FinscheRepository
import com.finsche.app.domain.model.BankAccount
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.domain.model.RecurringStatus
import com.finsche.app.domain.model.RecurringTransaction
import com.finsche.app.domain.model.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: FinscheRepository,
    private val authRepository: AuthRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = userPreferences.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    private suspend fun requireUserId(): String = userPreferences.preferences.first().currentUserId

    private val userIdFlow = userPreferences.preferences.flatMapLatest { flowOf(it.currentUserId) }

    val profile: StateFlow<UserProfile?> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(null) else repository.observeProfile(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val accounts: StateFlow<List<BankAccount>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeAccounts(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurring: StateFlow<List<RecurringTransaction>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeRecurring(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val isCloudConnected: Boolean get() = repository.isCloudConnected

    fun clearStatus() {
        _statusMessage.value = null
    }

    fun updateProfile(fullName: String, phone: String) {
        viewModelScope.launch {
            val uid = requireUserId()
            repository.updateProfile(uid, fullName, phone)
                .onSuccess { _statusMessage.value = "Profile updated" }
                .onFailure { _statusMessage.value = it.message ?: "Failed to update profile" }
        }
    }

    fun setPrimaryAccount(accountId: String) {
        viewModelScope.launch {
            val uid = requireUserId()
            if (uid.isNotBlank()) {
                repository.setPrimaryAccount(uid, accountId)
                _statusMessage.value = "Primary account updated"
            }
        }
    }

    fun updateRecurringStatus(id: String, status: RecurringStatus) {
        viewModelScope.launch {
            repository.updateRecurringStatus(id, status)
            _statusMessage.value = "Recurring status set to ${status.label}"
        }
    }

    fun updateRecurringDetails(
        id: String,
        title: String,
        amount: Double,
        frequency: RecurrenceFrequency,
        intervalDays: Int?,
        nextOccurrence: LocalDate,
        endDate: LocalDate?,
        notes: String
    ) {
        viewModelScope.launch {
            repository.updateRecurringDetails(id, title, amount, frequency, intervalDays, nextOccurrence, endDate, notes)
                .onSuccess { _statusMessage.value = "Recurring rule updated" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun processDueRecurringNow() {
        viewModelScope.launch {
            val count = repository.processDueRecurringLocal(requireUserId())
            _statusMessage.value = if (count == 0) "No recurring entries are due today" else "Processed $count due recurring entr${if (count == 1) "y" else "ies"}"
        }
    }

    fun triggerCloudSync() {
        viewModelScope.launch {
            repository.syncWithCloud()
                .onSuccess { _statusMessage.value = it }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun setHideBalanceDefault(hidden: Boolean) {
        viewModelScope.launch { userPreferences.setHideBalanceByDefault(hidden) }
    }

    fun setScreenshotProtection(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setScreenshotProtection(enabled) }
    }

    fun setAppLock(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setAppLock(enabled) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setDarkTheme(enabled) }
    }

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setNotificationsEnabled(enabled) }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch { userPreferences.setCurrencySymbol(symbol) }
    }

    fun setShowTotalBalance(show: Boolean) {
        viewModelScope.launch { userPreferences.setShowTotalBalance(show) }
    }

    fun setShowIncome(show: Boolean) {
        viewModelScope.launch { userPreferences.setShowIncome(show) }
    }

    fun setShowSavings(show: Boolean) {
        viewModelScope.launch { userPreferences.setShowSavings(show) }
    }

    fun setShowExpenses(show: Boolean) {
        viewModelScope.launch { userPreferences.setShowExpenses(show) }
    }

    fun setShowCashFlow(show: Boolean) {
        viewModelScope.launch { userPreferences.setShowCashFlow(show) }
    }

    fun setShowBudgeting(show: Boolean) {
        viewModelScope.launch { userPreferences.setShowBudgeting(show) }
    }

    fun resetHomeWidgetsToDefault() {
        viewModelScope.launch {
            userPreferences.resetHomeWidgetsToDefault()
            _statusMessage.value = "Home Screen reset to default"
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.signOut()
            onLoggedOut()
        }
    }
}
