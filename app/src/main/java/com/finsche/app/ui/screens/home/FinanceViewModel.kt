package com.finsche.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsche.app.core.security.AppPreferences
import com.finsche.app.core.security.UserPreferences
import com.finsche.app.data.repository.FinscheRepository
import com.finsche.app.domain.model.AccountType
import com.finsche.app.domain.model.AppNotification
import com.finsche.app.domain.model.BankAccount
import com.finsche.app.domain.model.Budget
import com.finsche.app.domain.model.Category
import com.finsche.app.domain.model.CategoryBreakdown
import com.finsche.app.domain.model.CategoryType
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.LendCreditSummary
import com.finsche.app.domain.model.LendOweDashboard
import com.finsche.app.domain.model.LendOweItem
import com.finsche.app.domain.model.BudgetMember
import com.finsche.app.domain.model.PersonDebtSummary
import com.finsche.app.domain.model.PersonSplitPendingSummary
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.domain.model.RecurringTransaction
import com.finsche.app.domain.model.SplitExpenseShareItem
import com.finsche.app.domain.model.SplitInsightsDashboard
import com.finsche.app.domain.model.SplitMethod
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.domain.model.UnifiedWalletSummary
import com.finsche.app.domain.model.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class DashboardState(
    val userName: String = "Friend",
    val avatarUrl: String? = null,
    val currencySymbol: String = "₹",
    val selectedMonth: YearMonth = YearMonth.now(),
    val isBalanceVisible: Boolean = false, // ALWAYS hidden by default
    val totalBankBalance: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val monthlySavings: Double = 0.0,
    val totalBudgetAllocated: Double = 0.0,
    val totalBudgetSpent: Double = 0.0,
    val activeBudgetCount: Int = 0,
    val recentTransactions: List<FinscheTransaction> = emptyList(),
    val recentExpenses: List<FinscheTransaction> = emptyList(),
    val accounts: List<BankAccount> = emptyList(),
    val unreadNotifications: Int = 0,
    val darkThemeEnabled: Boolean = false,
    val showTotalBalance: Boolean = true,
    val showIncome: Boolean = true,
    val showSavings: Boolean = true,
    val showExpenses: Boolean = true,
    val showCashFlow: Boolean = true,
    val showBudgeting: Boolean = true,
    val currentMonthExpenseBreakdowns: List<CategoryBreakdown> = emptyList(),
    val selectedMonthExpenseBreakdowns: List<CategoryBreakdown> = emptyList(),
    val selectedMonthIncomeBreakdowns: List<CategoryBreakdown> = emptyList(),
    val selectedMonthSavingsBreakdowns: List<CategoryBreakdown> = emptyList(),
    val lendCreditSummary: LendCreditSummary = LendCreditSummary(),
    val splitInsightsSummary: SplitInsightsDashboard = SplitInsightsDashboard(),
    val prevMonthSavings: Double = 0.0
) {
    val allHomeWidgetsDisabled: Boolean
        get() = !showTotalBalance && !showIncome && !showSavings &&
            !showExpenses && !showCashFlow && !showBudgeting

    val netMonthlyCashFlow: Double get() = monthlyIncome - monthlyExpenses - monthlySavings
    val budgetUtilizationFraction: Float
        get() = if (totalBudgetAllocated > 0) (totalBudgetSpent / totalBudgetAllocated).toFloat().coerceIn(0f, 1f) else 0f
    val budgetUtilizationPercent: Int
        get() = if (totalBudgetAllocated > 0) ((totalBudgetSpent / totalBudgetAllocated) * 100).toInt() else 0

    // Privacy-first qualitative status indicators (no monetary amounts exposed on Home)
    val budgetStatusLabel: String
        get() = when {
            activeBudgetCount == 0 || totalBudgetAllocated <= 0.0 -> "On Track"
            budgetUtilizationPercent >= 100 -> "Over Budget"
            budgetUtilizationPercent >= 80 -> "Near Limit"
            else -> "On Track"
        }

    val savingsStatusLabel: String
        get() = when {
            monthlySavings > 0.0 && monthlySavings >= prevMonthSavings -> "Growing"
            monthlySavings > 0.0 -> "Declining"
            prevMonthSavings > 0.0 -> "Declining"
            else -> "Stable"
        }

    val hasAnyCashFlowActivity: Boolean
        get() = monthlyIncome > 0.0 || monthlyExpenses > 0.0 || monthlySavings > 0.0

    val cashFlowStatusLabel: String
        get() = when {
            !hasAnyCashFlowActivity -> "Neutral"
            netMonthlyCashFlow > 0.004 -> "Positive"
            netMonthlyCashFlow < -0.004 -> "Negative"
            else -> "Neutral"
        }

    val hasActiveLentBorrowedOrSplit: Boolean
        get() = lendCreditSummary.hasActiveItems || splitInsightsSummary.hasPending

    val lendOweStatusLabel: String
        get() = if (hasActiveLentBorrowedOrSplit) "Active" else "Settled"
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val repository: FinscheRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = userPreferences.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    private suspend fun requireUserId(): String = userPreferences.preferences.first().currentUserId

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    private val _isBalanceVisible = MutableStateFlow(false)
    val isBalanceVisible: StateFlow<Boolean> = _isBalanceVisible.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val userIdFlow = userPreferences.preferences
        .flatMapLatest { flowOf(it.currentUserId) }

    val profile: StateFlow<UserProfile?> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(null) else repository.observeProfile(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val accounts: StateFlow<List<BankAccount>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeAccounts(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeCategories(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<FinscheTransaction>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeTransactions(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<Budget>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeBudgets(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<AppNotification>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeNotifications(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lendCreditSummary: StateFlow<LendCreditSummary> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(LendCreditSummary()) else repository.observeLendCreditSummary(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LendCreditSummary())

    val frequentParticipants: StateFlow<List<String>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeFrequentParticipants(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unifiedWalletSummary: StateFlow<UnifiedWalletSummary> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(UnifiedWalletSummary()) else repository.observeUnifiedWalletSummary(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UnifiedWalletSummary())

    val personDebts: StateFlow<List<PersonDebtSummary>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observePersonDebts(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lendOweDashboard: StateFlow<LendOweDashboard> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(LendOweDashboard()) else repository.observeLendOweDashboard(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LendOweDashboard())

    val splitInsights: StateFlow<SplitInsightsDashboard> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(SplitInsightsDashboard()) else repository.observeSplitInsightsDashboard(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SplitInsightsDashboard())

    val recurringRules: StateFlow<List<RecurringTransaction>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeRecurring(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardState: StateFlow<DashboardState> = combine(
        combine(preferences, profile, _selectedMonth, _isBalanceVisible) { p, prof, m, vis ->
            listOf(p, prof, m, vis)
        },
        combine(accounts, transactions, budgets) { accts, txs, budgList ->
            Triple(accts, txs, budgList)
        },
        notifications,
        combine(lendCreditSummary, splitInsights) { lend, split -> lend to split }
    ) { meta, core, notifs, lendSplitPair ->
        val groupLend = lendSplitPair.first
        val splitDash = lendSplitPair.second
        val prefs = meta[0] as AppPreferences
        val prof = meta[1] as UserProfile?
        val month = meta[2] as YearMonth
        val visible = meta[3] as Boolean
        val accts = core.first
        val txs = core.second
        val budgList = core.third

        val monthTxs = txs.filter { YearMonth.from(it.date) == month }
        val prevMonthTxs = txs.filter { YearMonth.from(it.date) == month.minusMonths(1) }
        val income = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val expense = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val saving = monthTxs.filter { it.type == TransactionType.SAVING }.sumOf { it.amount }
        val prevSaving = prevMonthTxs.filter { it.type == TransactionType.SAVING }.sumOf { it.amount }

        val activeBudgets = budgList.filter { !it.endDate.isBefore(month.atDay(1)) }
        val totalAlloc = activeBudgets.sumOf { it.totalAllocated }
        val totalSpent = activeBudgets.sumOf { it.totalSpent }

        fun buildTypeBreakdowns(
            source: List<FinscheTransaction>,
            type: TransactionType,
            capAtFive: Boolean = false
        ): List<CategoryBreakdown> {
            val items = source.filter { it.type == type }
            val total = items.sumOf { it.amount }
            if (total <= 0.0) return emptyList()
            val sorted = items
                .groupBy { it.categoryName }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
                .entries
                .sortedByDescending { it.value }
            val merged = if (capAtFive && sorted.size > 5) {
                val topFour = sorted.take(4).map { it.key to it.value }
                val othersSum = sorted.drop(4).sumOf { it.value }
                val existingOthers = topFour.indexOfFirst {
                    it.first.equals("Others", ignoreCase = true) || it.first.equals("Other", ignoreCase = true)
                }
                if (existingOthers >= 0) {
                    topFour.mapIndexed { i, pair ->
                        if (i == existingOthers) pair.first to (pair.second + othersSum) else pair
                    }
                } else {
                    topFour + ("Others" to othersSum)
                }
            } else {
                sorted.map { it.key to it.value }
            }
            return merged
                .sortedByDescending { it.second }
                .map { (name, amt) ->
                    CategoryBreakdown(
                        categoryName = name,
                        amount = amt,
                        percentage = ((amt / total) * 100.0).toFloat()
                    )
                }
        }

        // Outstanding credit derived directly from personal credit/debt-flagged expense transactions
        val creditDebtTotal = txs
            .filter { it.isCreditDebt && it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val combinedLendCredit = groupLend.copy(
            outstandingCredit = creditDebtTotal
        )

        val currentMonth = YearMonth.now()
        val currentMonthBreakdowns = buildTypeBreakdowns(
            txs.filter { YearMonth.from(it.date) == currentMonth },
            TransactionType.EXPENSE
        )
        val selectedMonthExpenseBreakdowns = buildTypeBreakdowns(monthTxs, TransactionType.EXPENSE, capAtFive = true)
        val selectedMonthIncomeBreakdowns = buildTypeBreakdowns(monthTxs, TransactionType.INCOME, capAtFive = true)
        val selectedMonthSavingsBreakdowns = buildTypeBreakdowns(monthTxs, TransactionType.SAVING, capAtFive = true)
        val recentExpenses = txs.filter { it.type == TransactionType.EXPENSE }.take(4)

        DashboardState(
            userName = (prof?.fullName?.takeIf { it.isNotBlank() } ?: prefs.currentUserName.ifBlank { "Friend" })
                .substringBefore(" "),
            avatarUrl = prof?.avatarUrl,
            currencySymbol = prefs.currencySymbol,
            selectedMonth = month,
            isBalanceVisible = if (prefs.hideBalanceByDefault) visible else visible,
            totalBankBalance = accts.sumOf { it.currentBalance },
            monthlyIncome = income,
            monthlyExpenses = expense,
            monthlySavings = saving,
            totalBudgetAllocated = totalAlloc,
            totalBudgetSpent = totalSpent,
            activeBudgetCount = activeBudgets.size,
            recentTransactions = txs.take(6),
            recentExpenses = recentExpenses,
            accounts = accts,
            unreadNotifications = notifs.count { !it.isRead },
            darkThemeEnabled = prefs.darkThemeEnabled,
            showTotalBalance = prefs.showTotalBalance,
            showIncome = prefs.showIncome,
            showSavings = prefs.showSavings,
            showExpenses = prefs.showExpenses,
            showCashFlow = prefs.showCashFlow,
            showBudgeting = prefs.showBudgeting,
            currentMonthExpenseBreakdowns = currentMonthBreakdowns,
            selectedMonthExpenseBreakdowns = selectedMonthExpenseBreakdowns,
            selectedMonthIncomeBreakdowns = selectedMonthIncomeBreakdowns,
            selectedMonthSavingsBreakdowns = selectedMonthSavingsBreakdowns,
            lendCreditSummary = combinedLendCredit,
            splitInsightsSummary = splitDash,
            prevMonthSavings = prevSaving
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardState())

    init {
        viewModelScope.launch {
            repository.seedDefaultCategoriesIfNeeded()
        }
    }

    fun toggleBalanceVisibility() {
        _isBalanceVisible.value = !_isBalanceVisible.value
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            val current = userPreferences.preferences.first().darkThemeEnabled
            userPreferences.setDarkTheme(!current)
        }
    }

    fun selectMonth(month: YearMonth) {
        _selectedMonth.value = month
    }

    fun shiftMonth(delta: Long) {
        _selectedMonth.value = _selectedMonth.value.plusMonths(delta)
    }

    fun clearMessages() {
        _message.value = null
        _error.value = null
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            val uid = requireUserId()
            if (uid.isNotBlank()) repository.markAllNotificationsRead(uid)
        }
    }

    fun saveBankAccount(
        id: String? = null,
        bankName: String,
        accountHolder: String,
        accountType: AccountType,
        lastFourDigits: String,
        openingBalance: Double,
        isPrimary: Boolean,
        colorHex: String = "#25245F",
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val uid = requireUserId()
            repository.saveBankAccount(
                id = id,
                userId = uid,
                bankName = bankName,
                accountHolder = accountHolder,
                accountType = accountType,
                lastFourDigits = lastFourDigits,
                openingBalance = openingBalance,
                isPrimary = isPrimary,
                colorHex = colorHex
            ).onSuccess {
                _message.value = if (id == null) "Bank account added" else "Bank account updated"
                onSuccess()
            }.onFailure {
                _error.value = it.message ?: "Failed to save bank account"
            }
        }
    }

    fun setPrimaryAccount(accountId: String) {
        viewModelScope.launch {
            val uid = requireUserId()
            if (uid.isNotBlank()) {
                repository.setPrimaryAccount(uid, accountId)
                _message.value = "Primary account updated"
            }
        }
    }

    fun deleteBankAccount(accountId: String) {
        viewModelScope.launch {
            val uid = requireUserId()
            repository.deleteBankAccount(uid, accountId)
                .onSuccess { _message.value = "Bank account removed" }
                .onFailure { _error.value = it.message }
        }
    }

    fun saveCustomCategory(
        id: String? = null,
        name: String,
        type: CategoryType,
        parentId: String? = null,
        iconName: String? = null,
        colorHex: String? = null
    ) {
        viewModelScope.launch {
            val uid = requireUserId()
            repository.saveCustomCategory(id, uid, name, type, parentId, iconName, colorHex)
                .onSuccess { _message.value = "Category saved" }
                .onFailure { _error.value = it.message }
        }
    }

    fun createParentWithSubcategories(
        name: String,
        type: CategoryType,
        iconName: String,
        colorHex: String,
        subcategories: List<Triple<String, String, String>>
    ) {
        viewModelScope.launch {
            val uid = requireUserId()
            repository.createParentWithSubcategories(uid, name, type, iconName, colorHex, subcategories)
                .onSuccess { _message.value = "Parent category created" }
                .onFailure { _error.value = it.message }
        }
    }

    fun updateCategoryDetails(
        categoryId: String,
        newName: String,
        iconName: String,
        colorHex: String,
        parentId: String? = null
    ) {
        viewModelScope.launch {
            repository.updateCategoryDetails(categoryId, newName, iconName, colorHex, parentId)
                .onSuccess { _message.value = "Category updated" }
                .onFailure { _error.value = it.message }
        }
    }

    fun reorderCategories(orderedIds: List<String>) {
        viewModelScope.launch {
            repository.reorderCategories(orderedIds)
                .onFailure { _error.value = it.message }
        }
    }

    fun renameCategory(id: String, newName: String) {
        viewModelScope.launch {
            repository.renameCategory(id, newName)
                .onSuccess { _message.value = "Category renamed" }
                .onFailure { _error.value = it.message }
        }
    }

    fun deleteCustomCategory(id: String) {
        viewModelScope.launch {
            repository.deleteCategoryAndChildren(id)
                .onSuccess { _message.value = "Category deleted" }
                .onFailure { _error.value = it.message }
        }
    }

    fun setOpeningBalance(
        amount: Double,
        onDone: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            repository.setOpeningBalance(prefs.currentUserId, prefs.currentUserName, amount)
                .onSuccess {
                    _message.value = "Opening balance saved"
                    onDone()
                }
                .onFailure {
                    val msg = it.message ?: "Could not save opening balance"
                    _error.value = msg
                    onFailure(msg)
                }
        }
    }

    fun skipOpeningBalance(onDone: () -> Unit) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            repository.ensureUnifiedWalletId(prefs.currentUserId, prefs.currentUserName)
            userPreferences.setOpeningBalanceSet(true)
            onDone()
        }
    }

    fun adjustUnifiedBalance(
        targetNewBalance: Double,
        reason: String,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            repository.addBalanceAdjustment(prefs.currentUserId, prefs.currentUserName, targetNewBalance, reason)
                .onSuccess {
                    _message.value = "Balance adjusted"
                    onSuccess()
                }
                .onFailure {
                    val msg = it.message ?: "Could not adjust balance"
                    _error.value = msg
                    onFailure(msg)
                }
        }
    }

    fun recordLendOweRepayment(
        item: LendOweItem,
        participant: BudgetMember,
        amount: Double,
        maxAllowed: Double,
        notes: String = "",
        paymentDate: LocalDate = LocalDate.now(),
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            repository.recordLendOweRepayment(
                userId = prefs.currentUserId,
                ownerName = prefs.currentUserName,
                item = item,
                participant = participant,
                repaymentAmount = amount,
                maxAllowed = maxAllowed,
                notes = notes,
                paymentDate = paymentDate
            ).onSuccess {
                _message.value = "Repayment recorded"
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Could not record repayment"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun recordSplitExpensePayment(
        item: SplitExpenseShareItem,
        amount: Double,
        notes: String = "",
        paymentDate: LocalDate = LocalDate.now(),
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            repository.recordSplitExpensePayment(
                userId = prefs.currentUserId,
                ownerName = prefs.currentUserName,
                item = item,
                repaymentAmount = amount,
                notes = notes,
                paymentDate = paymentDate
            ).onSuccess {
                _message.value = "Split payment recorded"
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Could not record payment"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun recordPersonSplitPayment(
        person: PersonSplitPendingSummary,
        amount: Double,
        notes: String = "",
        paymentDate: LocalDate = LocalDate.now(),
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            repository.recordPersonSplitPayment(
                userId = prefs.currentUserId,
                ownerName = prefs.currentUserName,
                person = person,
                repaymentAmount = amount,
                notes = notes,
                paymentDate = paymentDate
            ).onSuccess {
                _message.value = "Split payment recorded"
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Could not record payment"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun deleteGroupExpense(groupExpenseId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteGroupExpense(groupExpenseId)
                .onSuccess {
                    _message.value = "Record deleted & balances updated"
                    onDone()
                }
                .onFailure { _error.value = it.message ?: "Could not delete record" }
        }
    }

    fun updateQuickSplitOrLendOwe(
        groupExpenseId: String,
        categoryId: String?,
        categoryName: String,
        amount: Double,
        date: LocalDate,
        description: String,
        isDirectLendOrOwe: Boolean,
        isLent: Boolean,
        friendNames: List<String>,
        splitMethod: SplitMethod = SplitMethod.EQUAL_SELECTED,
        customSharesByName: Map<String, Double> = emptyMap(),
        dueDate: LocalDate? = null,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            repository.updateQuickSplitOrLendOwe(
                userId = prefs.currentUserId,
                ownerName = prefs.currentUserName.ifBlank { "You" },
                groupExpenseId = groupExpenseId,
                categoryId = categoryId,
                categoryName = categoryName,
                amount = amount,
                date = date,
                description = description,
                isDirectLendOrOwe = isDirectLendOrOwe,
                isLent = isLent,
                friendNames = friendNames,
                splitMethod = splitMethod,
                customSharesByName = customSharesByName,
                dueDate = dueDate
            ).onSuccess {
                _message.value = "Record updated & balances synced"
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Could not update record"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun recordRepayment(
        debt: PersonDebtSummary,
        amount: Double,
        notes: String = "",
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            repository.recordPersonRepayment(prefs.currentUserId, prefs.currentUserName, debt, amount, notes)
                .onSuccess {
                    _message.value = "Repayment recorded"
                    onSuccess()
                }
                .onFailure {
                    val msg = it.message ?: "Could not record repayment"
                    _error.value = msg
                    onFailure(msg)
                }
        }
    }

    fun addExpense(
        bankAccountId: String?,
        categoryId: String?,
        categoryName: String,
        subcategoryName: String?,
        amount: Double,
        date: LocalDate,
        notes: String,
        isCreditDebt: Boolean,
        counterparty: String?,
        isRecurring: Boolean,
        frequency: RecurrenceFrequency,
        intervalDays: Int?,
        recurringEndDate: LocalDate? = null,
        recurrenceMeta: String? = null,
        budgetId: String? = null,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            val resolvedAccountId = bankAccountId?.takeIf { it.isNotBlank() }
                ?: repository.ensureUnifiedWalletId(prefs.currentUserId, prefs.currentUserName)
            repository.addExpense(
                userId = prefs.currentUserId,
                bankAccountId = resolvedAccountId,
                categoryId = categoryId,
                categoryName = categoryName,
                subcategoryName = subcategoryName,
                amount = amount,
                date = date,
                notes = notes,
                isCreditDebt = isCreditDebt,
                counterparty = counterparty,
                isRecurring = isRecurring,
                frequency = frequency,
                intervalDays = intervalDays,
                recurringEndDate = recurringEndDate,
                recurrenceMeta = recurrenceMeta,
                budgetId = budgetId
            ).onSuccess {
                _message.value = "Expense recorded"
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Failed to add expense"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun addLinkedEventExpense(
        budgetId: String,
        categoryName: String,
        amount: Double,
        date: LocalDate,
        description: String,
        isPersonalScope: Boolean,
        friendNames: List<String> = emptyList(),
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            val walletId = repository.ensureUnifiedWalletId(prefs.currentUserId, prefs.currentUserName)
            val members = repository.observeBudgetMembers(budgetId).first()
            val me = members.firstOrNull { it.isCurrentUser }
            if (me == null) {
                onFailure("Selected budget has no owner member")
                return@launch
            }
            val scope = if (isPersonalScope || friendNames.isEmpty()) {
                com.finsche.app.domain.model.ExpenseScope.PERSONAL
            } else {
                com.finsche.app.domain.model.ExpenseScope.GROUP
            }
            val selectedMembers = if (scope == com.finsche.app.domain.model.ExpenseScope.GROUP) {
                val matched = members.filter { m ->
                    m.isCurrentUser || friendNames.any { it.equals(m.displayName, ignoreCase = true) }
                }
                if (matched.size >= 2) matched else members
            } else {
                listOf(me)
            }
            repository.addGroupExpense(
                userId = prefs.currentUserId,
                budgetId = budgetId,
                paidByMember = me,
                bankAccountIdForUserPayer = walletId,
                categoryName = categoryName,
                description = description.ifBlank { categoryName },
                amount = amount,
                date = date,
                splitMethod = SplitMethod.EQUAL_SELECTED,
                selectedMembers = selectedMembers,
                expenseScope = scope
            ).onSuccess {
                _message.value = if (scope == com.finsche.app.domain.model.ExpenseScope.PERSONAL) {
                    "Personal event expense recorded"
                } else {
                    "Shared event expense recorded"
                }
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Could not save event expense"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun addQuickSplitExpense(
        bankAccountId: String?,
        categoryId: String?,
        categoryName: String,
        subcategoryName: String?,
        amount: Double,
        date: LocalDate,
        notes: String,
        friendNames: List<String>,
        splitMethod: SplitMethod = SplitMethod.EQUAL_SELECTED,
        customSharesByName: Map<String, Double> = emptyMap(),
        isRecurring: Boolean,
        frequency: RecurrenceFrequency,
        intervalDays: Int?,
        recurringEndDate: LocalDate? = null,
        recurrenceMeta: String? = null,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            repository.addQuickSplitExpense(
                userId = prefs.currentUserId,
                ownerName = prefs.currentUserName.ifBlank { "You" },
                bankAccountId = bankAccountId,
                categoryId = categoryId,
                categoryName = categoryName,
                subcategoryName = subcategoryName,
                amount = amount,
                date = date,
                notes = notes,
                friendNames = friendNames,
                splitMethod = splitMethod,
                customSharesByName = customSharesByName,
                isRecurring = isRecurring,
                frequency = frequency,
                intervalDays = intervalDays,
                recurringEndDate = recurringEndDate,
                recurrenceMeta = recurrenceMeta
            ).onSuccess {
                _message.value = if (friendNames.isEmpty()) "Expense recorded" else "Split expense saved"
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Failed to save split expense"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun addDirectLendOrOwe(
        bankAccountId: String?,
        personName: String,
        amount: Double,
        isLent: Boolean,
        date: LocalDate,
        notes: String,
        dueDate: LocalDate? = null,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            repository.addDirectLendOrOwe(
                userId = prefs.currentUserId,
                ownerName = prefs.currentUserName.ifBlank { "You" },
                bankAccountId = bankAccountId,
                personName = personName,
                amount = amount,
                isLent = isLent,
                date = date,
                notes = notes,
                dueDate = dueDate
            ).onSuccess {
                _message.value = if (isLent) "Lent record saved" else "Borrowed record saved"
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Failed to save Lent / Borrowed entry"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun addIncome(
        bankAccountId: String?,
        categoryId: String?,
        source: String,
        amount: Double,
        date: LocalDate,
        notes: String,
        isRecurring: Boolean,
        frequency: RecurrenceFrequency,
        intervalDays: Int?,
        recurringEndDate: LocalDate? = null,
        recurrenceMeta: String? = null,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            val resolvedAccountId = bankAccountId?.takeIf { it.isNotBlank() }
                ?: repository.ensureUnifiedWalletId(prefs.currentUserId, prefs.currentUserName)
            repository.addIncome(
                userId = prefs.currentUserId,
                bankAccountId = resolvedAccountId,
                categoryId = categoryId,
                source = source,
                amount = amount,
                date = date,
                notes = notes,
                isRecurring = isRecurring,
                frequency = frequency,
                intervalDays = intervalDays,
                recurringEndDate = recurringEndDate,
                recurrenceMeta = recurrenceMeta
            ).onSuccess {
                _message.value = "Income recorded"
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Failed to add income"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun addSaving(
        bankAccountId: String?,
        categoryId: String?,
        categoryName: String,
        amount: Double,
        date: LocalDate,
        notes: String,
        isRecurring: Boolean,
        frequency: RecurrenceFrequency,
        intervalDays: Int?,
        recurringEndDate: LocalDate? = null,
        recurrenceMeta: String? = null,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prefs = userPreferences.preferences.first()
            val resolvedAccountId = bankAccountId?.takeIf { it.isNotBlank() }
                ?: repository.ensureUnifiedWalletId(prefs.currentUserId, prefs.currentUserName)
            repository.addSaving(
                userId = prefs.currentUserId,
                bankAccountId = resolvedAccountId,
                categoryId = categoryId,
                categoryName = categoryName,
                amount = amount,
                date = date,
                notes = notes,
                isRecurring = isRecurring,
                frequency = frequency,
                intervalDays = intervalDays,
                recurringEndDate = recurringEndDate,
                recurrenceMeta = recurrenceMeta
            ).onSuccess {
                _message.value = "Saving recorded"
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Failed to add saving"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun addTransfer(
        sourceAccountId: String,
        destinationAccountId: String,
        amount: Double,
        date: LocalDate,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val uid = requireUserId()
            repository.addTransfer(
                userId = uid,
                sourceAccountId = sourceAccountId,
                destinationAccountId = destinationAccountId,
                amount = amount,
                date = date,
                notes = notes
            ).onSuccess {
                _message.value = "Transfer completed"
                onSuccess()
            }.onFailure {
                _error.value = it.message ?: "Failed to transfer funds"
            }
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            repository.deleteTransaction(txId)
                .onSuccess { _message.value = "Transaction deleted & balance updated" }
                .onFailure { _error.value = it.message ?: "Could not delete transaction" }
        }
    }

    suspend fun getTransferById(transferId: String) = repository.getTransferById(transferId)

    fun updateTransaction(
        transactionId: String,
        title: String,
        categoryId: String?,
        categoryName: String,
        bankAccountId: String,
        amount: Double,
        date: LocalDate,
        notes: String,
        isCreditDebt: Boolean = false,
        counterparty: String? = null,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateTransaction(
                transactionId = transactionId,
                title = title,
                categoryId = categoryId,
                categoryName = categoryName,
                bankAccountId = bankAccountId,
                amount = amount,
                date = date,
                notes = notes,
                isCreditDebt = isCreditDebt,
                counterparty = counterparty
            ).onSuccess {
                _message.value = "Transaction updated & balance synced"
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Could not update transaction"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun updateTransfer(
        transferId: String,
        sourceAccountId: String,
        destinationAccountId: String,
        amount: Double,
        date: LocalDate,
        notes: String,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateTransfer(
                transferId = transferId,
                sourceAccountId = sourceAccountId,
                destinationAccountId = destinationAccountId,
                amount = amount,
                date = date,
                notes = notes
            ).onSuccess {
                _message.value = "Transfer updated & balances synced"
                onSuccess()
            }.onFailure {
                val msg = it.message ?: "Could not update transfer"
                _error.value = msg
                onFailure(msg)
            }
        }
    }

    fun transactionsForAccount(accountId: String) =
        userIdFlow.flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList())
            else repository.observeAccountTransactions(uid, accountId)
        }
}
