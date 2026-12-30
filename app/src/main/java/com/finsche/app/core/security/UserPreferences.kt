package com.finsche.app.core.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.finschePrefs: DataStore<Preferences> by preferencesDataStore(name = "finsche_secure_prefs")

data class AppPreferences(
    val onboardingCompleted: Boolean = false,
    val isLoggedIn: Boolean = false,
    val currentUserId: String = "",
    val currentUserName: String = "",
    val currentUserEmail: String = "",
    val hideBalanceByDefault: Boolean = true,
    val screenshotProtectionEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val darkThemeEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val currencySymbol: String = "₹",
    val authMode: String = "LOCAL", // "SUPABASE" or "LOCAL"
    val lastSyncedEpochMs: Long = 0L,
    val openingBalanceSet: Boolean = false,
    // Home Screen widget visibility preferences (all ON by default)
    val showTotalBalance: Boolean = true,
    val showIncome: Boolean = true,
    val showSavings: Boolean = true,
    val showExpenses: Boolean = true,
    val showCashFlow: Boolean = true,
    val showBudgeting: Boolean = true
) {
    val allHomeWidgetsDisabled: Boolean
        get() = !showTotalBalance && !showIncome && !showSavings &&
            !showExpenses && !showCashFlow && !showBudgeting

    val enabledHomeWidgetCount: Int
        get() = listOf(
            showTotalBalance,
            showIncome,
            showSavings,
            showExpenses,
            showCashFlow,
            showBudgeting
        ).count { it }
}

@Singleton
class UserPreferences @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val HIDE_BALANCE_DEFAULT = booleanPreferencesKey("hide_balance_default")
        val SCREENSHOT_PROTECTION = booleanPreferencesKey("screenshot_protection")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val AUTH_MODE = stringPreferencesKey("auth_mode")
        val LAST_SYNCED = longPreferencesKey("last_synced")
        val OPENING_BALANCE_SET = booleanPreferencesKey("opening_balance_set")
        val SHOW_TOTAL_BALANCE = booleanPreferencesKey("home_show_total_balance")
        val SHOW_INCOME = booleanPreferencesKey("home_show_income")
        val SHOW_SAVINGS = booleanPreferencesKey("home_show_savings")
        val SHOW_EXPENSES = booleanPreferencesKey("home_show_expenses")
        val SHOW_CASH_FLOW = booleanPreferencesKey("home_show_cash_flow")
        val SHOW_BUDGETING = booleanPreferencesKey("home_show_budgeting")
    }

    val preferences: Flow<AppPreferences> = context.finschePrefs.data.map { p ->
        AppPreferences(
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            isLoggedIn = p[Keys.IS_LOGGED_IN] ?: false,
            currentUserId = p[Keys.USER_ID] ?: "",
            currentUserName = p[Keys.USER_NAME] ?: "",
            currentUserEmail = p[Keys.USER_EMAIL] ?: "",
            hideBalanceByDefault = p[Keys.HIDE_BALANCE_DEFAULT] ?: true,
            screenshotProtectionEnabled = p[Keys.SCREENSHOT_PROTECTION] ?: true,
            appLockEnabled = p[Keys.APP_LOCK] ?: false,
            darkThemeEnabled = p[Keys.DARK_THEME] ?: false,
            notificationsEnabled = p[Keys.NOTIFICATIONS] ?: true,
            currencySymbol = p[Keys.CURRENCY_SYMBOL] ?: "₹",
            authMode = p[Keys.AUTH_MODE] ?: "LOCAL",
            lastSyncedEpochMs = p[Keys.LAST_SYNCED] ?: 0L,
            openingBalanceSet = p[Keys.OPENING_BALANCE_SET] ?: false,
            showTotalBalance = p[Keys.SHOW_TOTAL_BALANCE] ?: true,
            showIncome = p[Keys.SHOW_INCOME] ?: true,
            showSavings = p[Keys.SHOW_SAVINGS] ?: true,
            showExpenses = p[Keys.SHOW_EXPENSES] ?: true,
            showCashFlow = p[Keys.SHOW_CASH_FLOW] ?: true,
            showBudgeting = p[Keys.SHOW_BUDGETING] ?: true
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean = true) {
        context.finschePrefs.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun saveSession(userId: String, name: String, email: String, authMode: String) {
        context.finschePrefs.edit {
            it[Keys.IS_LOGGED_IN] = true
            it[Keys.USER_ID] = userId
            it[Keys.USER_NAME] = name
            it[Keys.USER_EMAIL] = email
            it[Keys.AUTH_MODE] = authMode
        }
    }

    suspend fun updateUserInfo(name: String, email: String) {
        context.finschePrefs.edit {
            it[Keys.USER_NAME] = name
            it[Keys.USER_EMAIL] = email
        }
    }

    suspend fun clearSession() {
        context.finschePrefs.edit {
            it[Keys.IS_LOGGED_IN] = false
            it[Keys.USER_ID] = ""
            it[Keys.USER_NAME] = ""
            it[Keys.USER_EMAIL] = ""
        }
    }

    suspend fun setHideBalanceByDefault(hidden: Boolean) {
        context.finschePrefs.edit { it[Keys.HIDE_BALANCE_DEFAULT] = hidden }
    }

    suspend fun setScreenshotProtection(enabled: Boolean) {
        context.finschePrefs.edit { it[Keys.SCREENSHOT_PROTECTION] = enabled }
    }

    suspend fun setAppLock(enabled: Boolean) {
        context.finschePrefs.edit { it[Keys.APP_LOCK] = enabled }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.finschePrefs.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.finschePrefs.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.finschePrefs.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    suspend fun updateLastSynced(epochMs: Long) {
        context.finschePrefs.edit { it[Keys.LAST_SYNCED] = epochMs }
    }

    suspend fun setShowTotalBalance(show: Boolean) {
        context.finschePrefs.edit { it[Keys.SHOW_TOTAL_BALANCE] = show }
    }

    suspend fun setShowIncome(show: Boolean) {
        context.finschePrefs.edit { it[Keys.SHOW_INCOME] = show }
    }

    suspend fun setShowSavings(show: Boolean) {
        context.finschePrefs.edit { it[Keys.SHOW_SAVINGS] = show }
    }

    suspend fun setShowExpenses(show: Boolean) {
        context.finschePrefs.edit { it[Keys.SHOW_EXPENSES] = show }
    }

    suspend fun setShowCashFlow(show: Boolean) {
        context.finschePrefs.edit { it[Keys.SHOW_CASH_FLOW] = show }
    }

    suspend fun setShowBudgeting(show: Boolean) {
        context.finschePrefs.edit { it[Keys.SHOW_BUDGETING] = show }
    }

    suspend fun setOpeningBalanceSet(done: Boolean = true) {
        context.finschePrefs.edit { it[Keys.OPENING_BALANCE_SET] = done }
    }

    suspend fun resetHomeWidgetsToDefault() {
        context.finschePrefs.edit {
            it[Keys.SHOW_TOTAL_BALANCE] = true
            it[Keys.SHOW_INCOME] = true
            it[Keys.SHOW_SAVINGS] = true
            it[Keys.SHOW_EXPENSES] = true
            it[Keys.SHOW_CASH_FLOW] = true
            it[Keys.SHOW_BUDGETING] = true
        }
    }
}
