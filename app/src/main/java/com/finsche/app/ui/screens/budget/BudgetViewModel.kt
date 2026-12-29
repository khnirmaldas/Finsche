package com.finsche.app.ui.screens.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsche.app.core.security.AppPreferences
import com.finsche.app.core.security.UserPreferences
import com.finsche.app.data.repository.FinscheRepository
import com.finsche.app.domain.model.BankAccount
import com.finsche.app.domain.model.Budget
import com.finsche.app.domain.model.BudgetMember
import com.finsche.app.domain.model.BudgetPeriod
import com.finsche.app.domain.model.BudgetType
import com.finsche.app.domain.model.Category
import com.finsche.app.domain.model.CategoryBreakdown
import com.finsche.app.domain.model.CategoryType
import com.finsche.app.domain.model.ExpenseScope
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.GroupExpense
import com.finsche.app.domain.model.GroupInvitation
import com.finsche.app.domain.model.MemberBalance
import com.finsche.app.domain.model.ParticipantRemovalCheck
import com.finsche.app.domain.model.SettlementDirection
import com.finsche.app.domain.model.SettlementRecord
import com.finsche.app.domain.model.SettlementSuggestion
import com.finsche.app.domain.model.SplitMethod
import com.finsche.app.domain.model.TripInvitePreview
import com.finsche.app.domain.usecase.BudgetCalculator
import com.finsche.app.domain.usecase.GroupBalanceCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

data class BudgetDetailUiState(
    val budget: Budget? = null,
    val members: List<BudgetMember> = emptyList(),
    val expenses: List<GroupExpense> = emptyList(),
    val personalTransactions: List<FinscheTransaction> = emptyList(),
    val categoryBreakdowns: List<CategoryBreakdown> = emptyList(),
    val settlements: List<SettlementRecord> = emptyList(),
    val memberBalances: List<MemberBalance> = emptyList(),
    val suggestions: List<SettlementSuggestion> = emptyList(),
    val youWillGetTotal: Double = 0.0,
    val youOweTotal: Double = 0.0,
    val myPersonalEventSpent: Double = 0.0,
    val sharedGroupTotal: Double = 0.0,
    val invitations: List<GroupInvitation> = emptyList(),
    val isCurrentUserOwner: Boolean = true
)

enum class BudgetHistoryFilter(val label: String) {
    CURRENT_MONTH("This Month"),
    PREVIOUS_MONTH("Last Month"),
    CUSTOM("Custom"),
    ARCHIVED("Completed")
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BudgetViewModel @Inject constructor(
    private val repository: FinscheRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = userPreferences.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    private suspend fun requirePrefs(): AppPreferences = userPreferences.preferences.first()

    private val userIdFlow = userPreferences.preferences.flatMapLatest { flowOf(it.currentUserId) }

    private val _historyFilter = MutableStateFlow(BudgetHistoryFilter.CURRENT_MONTH)
    val historyFilter: StateFlow<BudgetHistoryFilter> = _historyFilter.asStateFlow()

    private val _customRange = MutableStateFlow<Pair<LocalDate, LocalDate>?>(null)
    val customRange: StateFlow<Pair<LocalDate, LocalDate>?> = _customRange.asStateFlow()

    val selectedMonth: StateFlow<YearMonth> = _historyFilter
        .map { if (it == BudgetHistoryFilter.PREVIOUS_MONTH) YearMonth.now().minusMonths(1) else YearMonth.now() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, YearMonth.now())

    val budgets: StateFlow<List<Budget>> = combine(
        userIdFlow,
        _historyFilter,
        _customRange
    ) { uid, filter, range -> Triple(uid, filter, range) }
        .flatMapLatest { (uid, filter, range) ->
            if (uid.isBlank()) {
                flowOf(emptyList())
            } else {
                val month = if (filter == BudgetHistoryFilter.PREVIOUS_MONTH) YearMonth.now().minusMonths(1) else YearMonth.now()
                val customStart = if (filter == BudgetHistoryFilter.CUSTOM) range?.first else null
                val customEnd = if (filter == BudgetHistoryFilter.CUSTOM) range?.second else null
                val includeArchived = filter == BudgetHistoryFilter.ARCHIVED
                repository.observeBudgetsForPeriod(
                    userId = uid,
                    targetMonth = month,
                    customStart = customStart,
                    customEnd = customEnd,
                    includeArchived = includeArchived
                ).map { list ->
                    if (includeArchived) list.filter { it.isArchived } else list.filter { !it.isArchived }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<BankAccount>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeAccounts(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenseCategories: StateFlow<List<Category>> = userIdFlow
        .flatMapLatest { uid -> if (uid.isBlank()) flowOf(emptyList()) else repository.observeCategories(uid, CategoryType.EXPENSE) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun setHistoryFilter(filter: BudgetHistoryFilter) {
        _historyFilter.value = filter
    }

    fun setCustomDateRange(start: LocalDate, end: LocalDate) {
        _customRange.value = if (end.isBefore(start)) end to start else start to end
        _historyFilter.value = BudgetHistoryFilter.CUSTOM
    }

    fun observeBudgetDetail(budgetId: String): Flow<BudgetDetailUiState> =
        combine(userIdFlow, _historyFilter, _customRange) { uid, filter, range -> Triple(uid, filter, range) }
            .flatMapLatest { (uid, filter, range) ->
                val month = if (filter == BudgetHistoryFilter.PREVIOUS_MONTH) YearMonth.now().minusMonths(1) else YearMonth.now()
                val cStart = if (filter == BudgetHistoryFilter.CUSTOM) range?.first else null
                val cEnd = if (filter == BudgetHistoryFilter.CUSTOM) range?.second else null
                combine(
                    repository.observeBudget(budgetId),
                    repository.observeBudgetMembers(budgetId),
                    repository.observeGroupExpenses(budgetId),
                    repository.observeSettlements(budgetId),
                    if (uid.isBlank()) flowOf(emptyList())
                    else repository.observePersonalBudgetTransactions(uid, budgetId, month, cStart, cEnd)
                ) { rawBudget, members, expenses, settlements, personalTxs ->
                    val balances = GroupBalanceCalculator.calculateMemberBalances(members, expenses, settlements)
                    // Match logged-in user by userId FIRST so joined participants see their own
                    // personal settlements instead of defaulting to the group creator.
                    val currentMember = members.firstOrNull { uid.isNotBlank() && it.userId == uid }
                        ?: members.firstOrNull { it.isCurrentUser }
                    val currentMemberBalance = balances.firstOrNull { it.member.id == currentMember?.id }
                    val suggestions = GroupBalanceCalculator.calculateDirectUserSettlements(
                        members = members,
                        expenses = expenses,
                        settlements = settlements,
                        currentUserMemberId = currentMember?.id
                    )
                    val getSum = suggestions.filter { it.direction == SettlementDirection.RECEIVE }.sumOf { it.amount }
                    val oweSum = suggestions.filter { it.direction == SettlementDirection.PAY }.sumOf { it.amount }
                    val sharedTotal = expenses.filter { it.scope == ExpenseScope.GROUP }.sumOf { it.amount }
                    val myPersonalTotal = currentMemberBalance?.actualTotalSpent ?: 0.0

                    // Privacy rule: personal event expenses stay strictly private to the user who created them.
                    // Never expose another participant's personal expenditure in this user's Expenses or Summary views.
                    val visibleExpenses = expenses.filter { exp ->
                        exp.scope == ExpenseScope.GROUP || exp.paidByMemberId == currentMember?.id
                    }

                    val resolvedBudget = if (rawBudget?.isPersonalBudget == true) {
                        val personalSpent = personalTxs.sumOf { it.amount }
                        rawBudget.copy(totalSpent = personalSpent, myPersonalSpent = personalSpent)
                    } else {
                        rawBudget?.copy(
                            totalSpent = sharedTotal,
                            myPersonalSpent = myPersonalTotal,
                            sharedGroupSpent = sharedTotal
                        )
                    }

                    val breakdowns = if (resolvedBudget?.isPersonalBudget == true) {
                        val total = personalTxs.sumOf { it.amount }
                        if (total <= 0.0) emptyList()
                        else personalTxs.groupBy { it.categoryName }.map { (k, list) ->
                            val sum = list.sumOf { it.amount }
                            CategoryBreakdown(k, sum, ((sum / total) * 100.0).toFloat())
                        }.sortedByDescending { it.amount }
                    } else {
                        BudgetCalculator.calculateEventCategoryBreakdown(visibleExpenses)
                    }

                    val ownerFlag = resolvedBudget?.let { it.ownerId == uid } ?: true

                    BudgetDetailUiState(
                        budget = resolvedBudget,
                        members = members,
                        expenses = visibleExpenses,
                        personalTransactions = personalTxs,
                        categoryBreakdowns = breakdowns,
                        settlements = settlements,
                        memberBalances = balances,
                        suggestions = suggestions,
                        youWillGetTotal = getSum,
                        youOweTotal = oweSum,
                        myPersonalEventSpent = myPersonalTotal,
                        sharedGroupTotal = sharedTotal,
                        isCurrentUserOwner = ownerFlag
                    )
                }
            }

    fun clearMessages() {
        _message.value = null
        _error.value = null
    }

    fun createBudget(
        name: String,
        description: String,
        type: BudgetType,
        totalAllocated: Double,
        startDate: LocalDate,
        endDate: LocalDate,
        categories: List<String>,
        participants: List<String>,
        period: BudgetPeriod = BudgetPeriod.MONTHLY,
        repeatEnabled: Boolean = true,
        personalAllocated: Double = 0.0,
        eventCategory: String = "",
        participantBudgets: Map<String, Double> = emptyMap(),
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            val prefs = requirePrefs()
            repository.createBudget(
                userId = prefs.currentUserId,
                ownerName = prefs.currentUserName.ifBlank { "You" },
                name = name,
                description = description,
                type = type,
                totalAllocated = totalAllocated,
                startDate = startDate,
                endDate = endDate,
                categoryNames = categories,
                extraParticipants = participants,
                period = period,
                repeatEnabled = repeatEnabled,
                personalAllocated = personalAllocated,
                eventCategory = eventCategory,
                currencySymbol = prefs.currencySymbol,
                participantBudgets = participantBudgets
            ).onSuccess { id ->
                _message.value = "Budget created"
                onSuccess(id)
            }.onFailure {
                _error.value = it.message ?: "Failed to create budget"
            }
        }
    }

    fun updateBudget(
        budgetId: String,
        name: String,
        description: String,
        totalAllocated: Double,
        personalAllocated: Double,
        startDate: LocalDate,
        endDate: LocalDate,
        period: BudgetPeriod,
        repeatEnabled: Boolean,
        categories: List<String>,
        eventCategory: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateBudget(
                budgetId = budgetId,
                name = name,
                description = description,
                totalAllocated = totalAllocated,
                personalAllocated = personalAllocated,
                startDate = startDate,
                endDate = endDate,
                period = period,
                repeatEnabled = repeatEnabled,
                categoryNames = categories,
                eventCategory = eventCategory
            ).onSuccess {
                _message.value = "Budget updated"
                onSuccess()
            }.onFailure {
                _error.value = it.message ?: "Failed to update budget"
            }
        }
    }

    fun setBudgetArchived(budgetId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setBudgetArchived(budgetId, archived)
            _message.value = if (archived) "Moved to completed history" else "Budget restored"
        }
    }

    fun updateMemberPlannedBudget(memberId: String, plannedBudget: Double) {
        viewModelScope.launch {
            repository.updateMemberPlannedBudget(memberId, plannedBudget)
            _message.value = "Participant budget updated"
        }
    }

    fun addParticipant(budgetId: String, name: String, plannedBudget: Double = 0.0) {
        viewModelScope.launch {
            repository.addBudgetParticipant(budgetId, name, plannedBudget = plannedBudget)
                .onSuccess { _message.value = "$name added to budget" }
                .onFailure { _error.value = it.message }
        }
    }

    fun updateParticipant(budgetId: String, memberId: String, displayName: String, plannedBudget: Double) {
        viewModelScope.launch {
            val prefs = requirePrefs()
            repository.updateBudgetParticipant(budgetId, memberId, displayName, plannedBudget, prefs.currentUserId)
                .onSuccess { _message.value = "Participant updated" }
                .onFailure { _error.value = it.message }
        }
    }

    suspend fun checkParticipantRemoval(budgetId: String, memberId: String): ParticipantRemovalCheck =
        repository.checkParticipantRemoval(budgetId, memberId)

    fun removeParticipant(budgetId: String, memberId: String, memberName: String) {
        viewModelScope.launch {
            val prefs = requirePrefs()
            repository.removeBudgetParticipant(budgetId, memberId, prefs.currentUserId)
                .onSuccess { preserved ->
                    _message.value = if (preserved) {
                        "$memberName removed from new splits (history preserved)"
                    } else {
                        "$memberName removed from budget"
                    }
                }
                .onFailure { _error.value = it.message }
        }
    }

    fun updateGroupExpense(
        expenseId: String,
        paidByMember: BudgetMember,
        categoryName: String,
        description: String,
        amount: Double,
        date: LocalDate,
        splitMethod: SplitMethod,
        selectedMembers: List<BudgetMember>,
        customAmounts: Map<String, Double>,
        percentages: Map<String, Double>,
        headcountOverride: Int?,
        expenseScope: ExpenseScope = ExpenseScope.GROUP,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val prefs = requirePrefs()
            repository.updateGroupExpense(
                userId = prefs.currentUserId,
                expenseId = expenseId,
                paidByMember = paidByMember,
                categoryName = categoryName,
                description = description,
                amount = amount,
                date = date,
                splitMethod = splitMethod,
                selectedMembers = selectedMembers,
                customAmounts = customAmounts,
                percentages = percentages,
                headcountOverride = headcountOverride,
                expenseScope = expenseScope
            ).onSuccess {
                _message.value = "Expense updated & settlements recalculated"
                onSuccess()
            }.onFailure {
                _error.value = it.message ?: "Could not update expense"
            }
        }
    }

    fun observeGroupInvitations(budgetId: String): Flow<List<GroupInvitation>> =
        repository.observeGroupInvitations(budgetId)

    fun createOrGetInvitation(budgetId: String, forceNew: Boolean = false, onReady: (GroupInvitation) -> Unit) {
        viewModelScope.launch {
            val prefs = requirePrefs()
            repository.createOrGetGroupInvitation(prefs.currentUserId, budgetId, forceNew)
                .onSuccess { onReady(it) }
                .onFailure { _error.value = it.message }
        }
    }

    fun revokeInvitation(invitationId: String) {
        viewModelScope.launch {
            val prefs = requirePrefs()
            repository.revokeGroupInvitation(prefs.currentUserId, invitationId)
                .onSuccess { _message.value = "Invitation link revoked" }
                .onFailure { _error.value = it.message }
        }
    }

    suspend fun lookupInvitePreview(token: String): Result<TripInvitePreview> {
        val prefs = requirePrefs()
        return repository.lookupInvitationByToken(prefs.currentUserId, token)
    }

    fun joinTrip(token: String, onJoined: (String) -> Unit, onFailure: (String) -> Unit) {
        viewModelScope.launch {
            val prefs = requirePrefs()
            repository.joinGroupTripByToken(
                userId = prefs.currentUserId,
                userName = prefs.currentUserName.ifBlank { "Member" },
                token = token
            ).onSuccess { budgetId ->
                _message.value = "Joined trip successfully!"
                onJoined(budgetId)
            }.onFailure {
                onFailure(it.message ?: "Could not join trip")
            }
        }
    }

    fun deleteBudget(budgetId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteBudget(budgetId)
            onDeleted()
        }
    }

    fun addGroupExpense(
        budgetId: String,
        paidByMember: BudgetMember,
        bankAccountIdForUserPayer: String?,
        categoryName: String,
        description: String,
        amount: Double,
        date: LocalDate,
        splitMethod: SplitMethod,
        selectedMembers: List<BudgetMember>,
        customAmounts: Map<String, Double>,
        percentages: Map<String, Double>,
        headcountOverride: Int?,
        expenseScope: ExpenseScope = ExpenseScope.GROUP,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val prefs = requirePrefs()
            val resolvedAcct = if (paidByMember.isCurrentUser) {
                bankAccountIdForUserPayer?.takeIf { it.isNotBlank() }
                    ?: repository.ensureUnifiedWalletId(prefs.currentUserId, prefs.currentUserName)
            } else null

            repository.addGroupExpense(
                userId = prefs.currentUserId,
                budgetId = budgetId,
                paidByMember = paidByMember,
                bankAccountIdForUserPayer = resolvedAcct,
                categoryName = categoryName,
                description = description,
                amount = amount,
                date = date,
                splitMethod = splitMethod,
                selectedMembers = selectedMembers,
                customAmounts = customAmounts,
                percentages = percentages,
                headcountOverride = headcountOverride,
                expenseScope = expenseScope
            ).onSuccess {
                _message.value = when {
                    expenseScope == ExpenseScope.PERSONAL -> "Personal event expense saved"
                    paidByMember.isCurrentUser -> "Shared expense added & synced to tracker"
                    else -> "Shared expense added (share tracked as liability)"
                }
                onSuccess()
            }.onFailure {
                _error.value = it.message ?: "Could not add expense"
            }
        }
    }

    fun deleteGroupExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteGroupExpense(expenseId)
                .onSuccess { _message.value = "Expense deleted & budgets updated" }
                .onFailure { _error.value = it.message }
        }
    }

    fun confirmSettlements(
        budgetId: String,
        suggestions: List<SettlementSuggestion>,
        bankAccountId: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val prefs = requirePrefs()
            val walletId = bankAccountId?.takeIf { it.isNotBlank() }
                ?: repository.ensureUnifiedWalletId(prefs.currentUserId, prefs.currentUserName)
            var okCount = 0
            suggestions.forEach { s ->
                val idempotencyKey = "settle:${budgetId}:${s.fromMember.id}:${s.toMember.id}:${(s.amount * 100).toLong()}:${UUID.randomUUID()}"
                repository.confirmSettlement(
                    userId = prefs.currentUserId,
                    budgetId = budgetId,
                    fromMember = s.fromMember,
                    toMember = s.toMember,
                    amount = s.amount,
                    direction = s.direction,
                    bankAccountId = walletId,
                    idempotencyKey = idempotencyKey
                ).onSuccess { okCount++ }
                    .onFailure { _error.value = it.message }
            }
            if (okCount > 0) {
                _message.value = "$okCount settlement${if (okCount > 1) "s" else ""} confirmed & balance updated"
                onDone()
            }
        }
    }
}
