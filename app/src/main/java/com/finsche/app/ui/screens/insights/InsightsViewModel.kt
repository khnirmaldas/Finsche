package com.finsche.app.ui.screens.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsche.app.core.security.AppPreferences
import com.finsche.app.core.security.UserPreferences
import com.finsche.app.data.repository.FinscheRepository
import com.finsche.app.domain.model.Budget
import com.finsche.app.domain.model.BudgetMember
import com.finsche.app.domain.model.CategoryBreakdown
import com.finsche.app.domain.model.ExpenseScope
import com.finsche.app.domain.model.FinancialObservation
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.GroupExpense
import com.finsche.app.domain.model.LendOweDashboard
import com.finsche.app.domain.model.LendOweItem
import com.finsche.app.domain.model.LendOweKind
import com.finsche.app.domain.model.LendOweStatus
import com.finsche.app.domain.model.PersonSplitPendingSummary
import com.finsche.app.domain.model.SplitExpenseShareItem
import com.finsche.app.domain.model.SplitInsightsDashboard
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.domain.model.TrendPoint
import com.finsche.app.domain.usecase.BudgetCalculator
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

enum class InsightsDateRange(val label: String) {
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    LAST_3_MONTHS("Last 3M"),
    THIS_YEAR("This Year"),
    CUSTOM("Custom")
}

data class PersonLedgerAggregate(
    val personName: String,
    val isOweToMe: Boolean,
    val originalAmount: Double,
    val repaidAmount: Double,
    val outstandingAmount: Double,
    val status: LendOweStatus,
    val items: List<LendOweItem>
)

data class PersonalBudgetPerfRow(
    val budget: Budget,
    val allocated: Double,
    val actual: Double,
    val difference: Double, // positive = overspent, negative = unspent/budget saved
    val statusLabel: String
)

data class ComprehensiveInsightsState(
    val startDate: LocalDate = LocalDate.now().withDayOfMonth(1),
    val endDate: LocalDate = LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth()),
    val totalIncome: Double = 0.0,
    val prevIncome: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val prevExpenses: Double = 0.0,
    val dailyAvgExpense: Double = 0.0,
    val weeklyExpenseEstimate: Double = 0.0,
    val highestExpenseCategory: String? = null,
    val primaryIncomeSource: String? = null,
    val totalSavingsPeriod: Double = 0.0,
    val prevSavingsPeriod: Double = 0.0,
    val totalSavingsAllTime: Double = 0.0,
    val savingsRatePercent: Int = 0,
    val netCashFlow: Double = 0.0,
    val expenseBreakdowns: List<CategoryBreakdown> = emptyList(),
    val incomeBreakdowns: List<CategoryBreakdown> = emptyList(),
    val savingsBreakdowns: List<CategoryBreakdown> = emptyList(),
    val trendPoints: List<TrendPoint> = emptyList(),
    val expenseTransactions: List<FinscheTransaction> = emptyList(),
    val incomeTransactions: List<FinscheTransaction> = emptyList(),
    val savingsTransactions: List<FinscheTransaction> = emptyList(),
    val lendOweDashboard: LendOweDashboard = LendOweDashboard(),
    val splitDashboard: SplitInsightsDashboard = SplitInsightsDashboard(),
    val totalOriginalLent: Double = 0.0,
    val totalRepaidToMe: Double = 0.0,
    val totalOriginalBorrowed: Double = 0.0,
    val totalRepaidByMe: Double = 0.0,
    val personAggregates: List<PersonLedgerAggregate> = emptyList(),
    val personalBudgetRows: List<PersonalBudgetPerfRow> = emptyList(),
    val personalBudgetAllocated: Double = 0.0,
    val personalBudgetActual: Double = 0.0,
    val personalBudgetOverspent: Double = 0.0,
    val personalBudgetSaved: Double = 0.0,
    val eventBudgets: List<Budget> = emptyList(),
    val totalTravelAndEventSpending: Double = 0.0,
    val observations: List<FinancialObservation> = emptyList(),
    val hasData: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val repository: FinscheRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = userPreferences.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    private val _dateRange = MutableStateFlow(InsightsDateRange.THIS_MONTH)
    val dateRange: StateFlow<InsightsDateRange> = _dateRange.asStateFlow()

    private val _customStart = MutableStateFlow(LocalDate.now().minusDays(30))
    val customStart: StateFlow<LocalDate> = _customStart.asStateFlow()

    private val _customEnd = MutableStateFlow(LocalDate.now())
    val customEnd: StateFlow<LocalDate> = _customEnd.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val userIdFlow = userPreferences.preferences.flatMapLatest { flowOf(it.currentUserId) }

    private val transactionsFlow = userIdFlow.flatMapLatest { uid ->
        if (uid.isBlank()) flowOf(emptyList()) else repository.observeTransactions(uid)
    }

    private val lendOweFlow = userIdFlow.flatMapLatest { uid ->
        if (uid.isBlank()) flowOf(LendOweDashboard()) else repository.observeLendOweDashboard(uid)
    }

    private val splitDashboardFlow = userIdFlow.flatMapLatest { uid ->
        if (uid.isBlank()) flowOf(SplitInsightsDashboard()) else repository.observeSplitInsightsDashboard(uid)
    }

    private val allBudgetsFlow = combine(userIdFlow, _dateRange, _customStart, _customEnd) { uid, range, cs, ce ->
        listOf(uid, range, cs, ce)
    }.flatMapLatest { args ->
        val uid = args[0] as String
        val range = args[1] as InsightsDateRange
        val cs = args[2] as LocalDate
        val ce = args[3] as LocalDate
        if (uid.isBlank()) flowOf(emptyList())
        else {
            val month = if (range == InsightsDateRange.LAST_MONTH) YearMonth.now().minusMonths(1) else YearMonth.now()
            val cStart = if (range == InsightsDateRange.CUSTOM) cs else null
            val cEnd = if (range == InsightsDateRange.CUSTOM) ce else null
            repository.observeBudgetsForPeriod(
                userId = uid,
                targetMonth = month,
                customStart = cStart,
                customEnd = cEnd,
                includeArchived = true
            )
        }
    }

    val state: StateFlow<ComprehensiveInsightsState> = combine(
        transactionsFlow,
        allBudgetsFlow,
        combine(lendOweFlow, splitDashboardFlow) { l, s -> l to s },
        _dateRange,
        combine(_customStart, _customEnd) { s, e -> s to e }
    ) { txs, budgets, lendAndSplit, range, customPair ->
        val lendOwe = lendAndSplit.first
        val splitDash = lendAndSplit.second
        val today = LocalDate.now()
        val (startDate, endDate, prevStart, prevEnd) = when (range) {
            InsightsDateRange.THIS_MONTH -> {
                val ym = YearMonth.from(today)
                val prev = ym.minusMonths(1)
                listOf(ym.atDay(1), ym.atEndOfMonth(), prev.atDay(1), prev.atEndOfMonth())
            }
            InsightsDateRange.LAST_MONTH -> {
                val ym = YearMonth.from(today).minusMonths(1)
                val prev = ym.minusMonths(1)
                listOf(ym.atDay(1), ym.atEndOfMonth(), prev.atDay(1), prev.atEndOfMonth())
            }
            InsightsDateRange.LAST_3_MONTHS -> {
                val s = today.minusMonths(3).withDayOfMonth(1)
                val e = today
                listOf(s, e, s.minusMonths(3), s.minusDays(1))
            }
            InsightsDateRange.THIS_YEAR -> {
                val s = LocalDate.of(today.year, 1, 1)
                val e = LocalDate.of(today.year, 12, 31)
                listOf(s, e, LocalDate.of(today.year - 1, 1, 1), LocalDate.of(today.year - 1, 12, 31))
            }
            InsightsDateRange.CUSTOM -> {
                val days = ChronoUnit.DAYS.between(customPair.first, customPair.second).coerceAtLeast(1)
                listOf(customPair.first, customPair.second, customPair.first.minusDays(days), customPair.first.minusDays(1))
            }
        }

        // Map user's personal share per shared expense so personal analytics never double-count!
        val userShareByGeId = buildMap<String, Double> {
            putAll(splitDash.userShareByGroupExpenseId)
            lendOwe.items.forEach { put(it.groupExpenseId, it.userShare) }
        }

        fun effectiveExpenseAmount(tx: FinscheTransaction): Double {
            if (tx.categoryName.equals("Lent", ignoreCase = true) || tx.categoryName.equals("Borrowed", ignoreCase = true)) {
                return 0.0
            }
            val geId = tx.groupExpenseId
            return if (geId != null && userShareByGeId.containsKey(geId)) {
                userShareByGeId[geId] ?: 0.0
            } else {
                tx.amount
            }
        }

        val currentTxs = txs.filter { !it.date.isBefore(startDate) && !it.date.isAfter(endDate) }
        val prevTxs = txs.filter { !it.date.isBefore(prevStart) && !it.date.isAfter(prevEnd) }

        val curIncomeTxs = currentTxs.filter { it.type == TransactionType.INCOME }
        val curExpenseTxs = currentTxs.filter {
            it.type == TransactionType.EXPENSE &&
                !it.categoryName.equals("Lent", ignoreCase = true) &&
                !it.categoryName.equals("Borrowed", ignoreCase = true)
        }
        val curSavingsTxs = currentTxs.filter { it.type == TransactionType.SAVING }

        val totalIncome = curIncomeTxs.sumOf { it.amount }
        val prevIncome = prevTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }

        val totalExpenses = curExpenseTxs.sumOf { effectiveExpenseAmount(it) }
        val prevExpenses = prevTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { effectiveExpenseAmount(it) }

        val totalSavingsPeriod = curSavingsTxs.sumOf { it.amount }
        val prevSavingsPeriod = prevTxs.filter { it.type == TransactionType.SAVING }.sumOf { it.amount }
        val totalSavingsAllTime = txs.filter { it.type == TransactionType.SAVING }.sumOf { it.amount }
        val savingsRate = if (totalIncome > 0) ((totalSavingsPeriod / totalIncome) * 100.0).toInt() else 0

        val periodDays = (ChronoUnit.DAYS.between(startDate, minOf(endDate, today)) + 1).coerceAtLeast(1)
        val dailyAvgExpense = totalExpenses / periodDays
        val weeklyEstimate = dailyAvgExpense * 7.0

        val expenseBreakdowns = curExpenseTxs
            .groupBy { it.categoryName.ifBlank { "Others" } }
            .map { (cat, list) ->
                val sum = list.sumOf { effectiveExpenseAmount(it) }
                CategoryBreakdown(cat, sum, if (totalExpenses > 0) ((sum / totalExpenses) * 100.0).toFloat() else 0f)
            }
            .filter { it.amount > 0.004 }
            .sortedByDescending { it.amount }

        val incomeBreakdowns = curIncomeTxs
            .groupBy { it.categoryName.ifBlank { it.counterparty ?: "Other" } }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                CategoryBreakdown(cat, sum, if (totalIncome > 0) ((sum / totalIncome) * 100.0).toFloat() else 0f)
            }
            .sortedByDescending { it.amount }

        val savingsBreakdowns = curSavingsTxs
            .groupBy { it.categoryName.ifBlank { "Other Savings" } }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                CategoryBreakdown(cat, sum, if (totalSavingsPeriod > 0) ((sum / totalSavingsPeriod) * 100.0).toFloat() else 0f)
            }
            .sortedByDescending { it.amount }

        // 6-month trend
        val fmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
        val anchorMonth = YearMonth.from(minOf(endDate, today))
        val trendPoints = (5 downTo 0).map { offset ->
            val ym = anchorMonth.minusMonths(offset.toLong())
            val mTxs = txs.filter { YearMonth.from(it.date) == ym }
            TrendPoint(
                label = ym.format(fmt),
                income = mTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                expense = mTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { effectiveExpenseAmount(it) },
                saving = mTxs.filter { it.type == TransactionType.SAVING }.sumOf { it.amount }
            )
        }

        // Lend & Borrow aggregates (strictly explicit Lent/Borrowed records; repayments never counted as income/expense!)
        val lentItems = lendOwe.items.filter { it.kind == LendOweKind.DIRECT_LENT }
        val oweItems = lendOwe.items.filter { it.kind == LendOweKind.DIRECT_OWE }
        val totalOrigLent = lendOwe.totalMoneyLent
        val totalRepaidToMe = lentItems.sumOf { it.totalRepaid }
        val totalOrigBorrowed = lendOwe.totalMoneyBorrowed
        val totalRepaidByMe = oweItems.sumOf { it.totalRepaid }

        // Person-wise breakdown across all Lend/Owe items
        val personBuckets = mutableMapOf<String, MutableList<LendOweItem>>()
        lendOwe.items.forEach { item ->
            item.participants.filter { !it.isCurrentUser }.forEach { row ->
                personBuckets.getOrPut(row.member.displayName) { mutableListOf() }.add(item)
            }
            if (item.kind == LendOweKind.DIRECT_OWE) {
                personBuckets.getOrPut(item.primaryPersonName) { mutableListOf() }.add(item)
            }
        }
        val personAggregates = personBuckets.map { (person, list) ->
            val unique = list.distinctBy { it.groupExpenseId }
            val isOweMe = unique.any { it.kind != LendOweKind.DIRECT_OWE }
            val orig = unique.sumOf { it.participants.firstOrNull { r -> r.member.displayName.equals(person, true) }?.share ?: it.totalAmount }
            val rep = unique.sumOf { it.participants.firstOrNull { r -> r.member.displayName.equals(person, true) }?.repaid ?: it.totalRepaid }
            val out = unique.sumOf { it.participants.firstOrNull { r -> r.member.displayName.equals(person, true) }?.outstanding ?: it.outstandingAmount }
            val status = when {
                out < 0.01 -> LendOweStatus.SETTLED
                rep > 0.01 -> LendOweStatus.PARTIALLY_PAID
                else -> LendOweStatus.PENDING
            }
            PersonLedgerAggregate(person, isOweMe, orig, rep, out, status, unique)
        }.sortedByDescending { it.outstandingAmount }

        // Personal Budget performance (distinguish "Overspent" vs "Budget saved")
        val personalBudgets = budgets.filter { it.isPersonalBudget && !it.isArchived }
        val personalRows = personalBudgets.map { b ->
            val diff = b.totalSpent - b.totalAllocated
            val status = when {
                diff > 0.01 -> "Overspent"
                b.utilizationPercent >= 85 -> "Approaching limit"
                diff < -0.01 -> "Under budget"
                else -> "Within budget"
            }
            PersonalBudgetPerfRow(b, b.totalAllocated, b.totalSpent, diff, status)
        }
        val pbAlloc = personalRows.sumOf { it.allocated }
        val pbActual = personalRows.sumOf { it.actual }
        val pbOverspent = personalRows.filter { it.difference > 0.01 }.sumOf { it.difference }
        val pbSaved = personalRows.filter { it.difference < -0.01 }.sumOf { -it.difference }

        // Group, Travel & Event Budgets (active + completed)
        val eventBudgets = budgets.filter { it.isGroupOrEventBudget }
        val totalEventSpending = eventBudgets.sumOf { it.totalSpent }

        // Honest, data-backed Financial Performance observations ONLY
        val observations = mutableListOf<FinancialObservation>()
        if (prevExpenses > 0 && totalExpenses > 0) {
            val delta = (((totalExpenses - prevExpenses) / prevExpenses) * 100.0).toInt()
            if (delta <= -5) {
                observations.add(FinancialObservation("Spending down ${abs(delta)}%", "You spent ${abs(delta)}% less than the previous period.", true))
            } else if (delta >= 5) {
                observations.add(FinancialObservation("Spending up $delta%", "Your expenses increased by $delta% compared with the previous period.", false))
            }
        }
        if (prevSavingsPeriod > 0 && totalSavingsPeriod > prevSavingsPeriod) {
            observations.add(FinancialObservation("Savings increased", "Your savings rose compared with the previous period.", true))
        }
        personalRows.filter { it.difference > 0.01 }.take(2).forEach { r ->
            observations.add(FinancialObservation("${r.budget.name} overspent", "You exceeded ${r.budget.name} by ₹${"%.0f".format(r.difference)}.", false))
        }
        personalRows.filter { it.difference < -0.01 && it.actual > 0 }.take(1).forEach { r ->
            observations.add(FinancialObservation("Within ${r.budget.name} budget", "You stayed within ${r.budget.name} with ₹${"%.0f".format(-r.difference)} unspent.", true))
        }
        eventBudgets.filter { it.totalAllocated > 0 && it.totalSpent > it.totalAllocated }.take(1).forEach { e ->
            observations.add(FinancialObservation("${e.name} over budget", "${e.name} exceeded its planned budget by ₹${"%.0f".format(e.totalSpent - e.totalAllocated)}.", false))
        }
        if (lendOwe.willReceiveTotal >= 1.0) {
            observations.add(FinancialObservation("Outstanding receivables", "You have ₹${"%.0f".format(lendOwe.willReceiveTotal)} to receive from ${lendOwe.willReceivePeopleCount} ${if (lendOwe.willReceivePeopleCount == 1) "person" else "people"}.", true))
        }
        if (splitDash.totalPending >= 1.0) {
            observations.add(FinancialObservation("Pending split payments", "Friends owe you ₹${"%.0f".format(splitDash.totalPending)} across ${splitDash.pendingExpensesCount} split ${if (splitDash.pendingExpensesCount == 1) "expense" else "expenses"}.", true))
        }

        ComprehensiveInsightsState(
            startDate = startDate,
            endDate = endDate,
            totalIncome = totalIncome,
            prevIncome = prevIncome,
            totalExpenses = totalExpenses,
            prevExpenses = prevExpenses,
            dailyAvgExpense = dailyAvgExpense,
            weeklyExpenseEstimate = weeklyEstimate,
            highestExpenseCategory = expenseBreakdowns.firstOrNull()?.categoryName,
            primaryIncomeSource = incomeBreakdowns.firstOrNull()?.categoryName,
            totalSavingsPeriod = totalSavingsPeriod,
            prevSavingsPeriod = prevSavingsPeriod,
            totalSavingsAllTime = totalSavingsAllTime,
            savingsRatePercent = savingsRate,
            netCashFlow = totalIncome - totalExpenses - totalSavingsPeriod,
            expenseBreakdowns = expenseBreakdowns,
            incomeBreakdowns = incomeBreakdowns,
            savingsBreakdowns = savingsBreakdowns,
            trendPoints = trendPoints,
            expenseTransactions = curExpenseTxs,
            incomeTransactions = curIncomeTxs,
            savingsTransactions = curSavingsTxs,
            lendOweDashboard = lendOwe,
            splitDashboard = splitDash,
            totalOriginalLent = totalOrigLent,
            totalRepaidToMe = totalRepaidToMe,
            totalOriginalBorrowed = totalOrigBorrowed,
            totalRepaidByMe = totalRepaidByMe,
            personAggregates = personAggregates,
            personalBudgetRows = personalRows,
            personalBudgetAllocated = pbAlloc,
            personalBudgetActual = pbActual,
            personalBudgetOverspent = pbOverspent,
            personalBudgetSaved = pbSaved,
            eventBudgets = eventBudgets,
            totalTravelAndEventSpending = totalEventSpending,
            observations = observations,
            hasData = currentTxs.isNotEmpty() || lendOwe.items.isNotEmpty() || splitDash.hasAnySplits || budgets.isNotEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ComprehensiveInsightsState())

    fun observeEventExpenses(budgetId: String): Flow<List<GroupExpense>> =
        repository.observeGroupExpenses(budgetId)

    fun observeEventBudget(budgetId: String): Flow<Budget?> =
        repository.observeBudget(budgetId)

    fun setDateRange(range: InsightsDateRange) {
        _dateRange.value = range
    }

    fun setCustomRange(start: LocalDate, end: LocalDate) {
        if (!end.isBefore(start)) {
            _customStart.value = start
            _customEnd.value = end
            _dateRange.value = InsightsDateRange.CUSTOM
        }
    }

    fun recordRepaymentOrSettle(
        item: LendOweItem,
        participant: BudgetMember,
        amount: Double,
        maxAllowed: Double,
        notes: String = "",
        paymentDate: LocalDate = LocalDate.now(),
        onDone: () -> Unit = {},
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
                _message.value = "Settlement recorded"
                onDone()
            }.onFailure {
                val msg = it.message ?: "Could not record settlement"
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
        onDone: () -> Unit = {},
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
                onDone()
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
        onDone: () -> Unit = {},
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
                onDone()
            }.onFailure {
                val msg = it.message ?: "Could not record payment"
                _error.value = msg
                onFailure(msg)
            }
        }
    }
}
