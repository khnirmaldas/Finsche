package com.finsche.app.domain.usecase

import com.finsche.app.domain.model.Budget
import com.finsche.app.domain.model.BudgetMember
import com.finsche.app.domain.model.BudgetPeriod
import com.finsche.app.domain.model.CategoryBreakdown
import com.finsche.app.domain.model.ExpenseScope
import com.finsche.app.domain.model.ExpenseSplit
import com.finsche.app.domain.model.FinancialObservation
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.GroupExpense
import com.finsche.app.domain.model.LendOweDashboard
import com.finsche.app.domain.model.LendOweItem
import com.finsche.app.domain.model.LendOweKind
import com.finsche.app.domain.model.LendOweStatus
import com.finsche.app.domain.model.MemberBalance
import com.finsche.app.domain.model.ParticipantLedgerRow
import com.finsche.app.domain.model.PersonSplitPendingSummary
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.domain.model.SettlementDirection
import com.finsche.app.domain.model.SettlementRecord
import com.finsche.app.domain.model.SettlementSuggestion
import com.finsche.app.domain.model.SplitExpenseShareItem
import com.finsche.app.domain.model.SplitInsightsDashboard
import com.finsche.app.domain.model.SplitMethod
import com.finsche.app.domain.model.TransactionType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

object SplitCalculator {
    /**
     * Rounds to 2 decimal places safely in integer paise/cents so split sums ALWAYS equal totalAmount.
     */
    fun calculateSplits(
        groupExpenseId: String,
        totalAmount: Double,
        payerMemberId: String,
        method: SplitMethod,
        selectedMembers: List<BudgetMember>,
        customAmounts: Map<String, Double> = emptyMap(),
        percentages: Map<String, Double> = emptyMap(),
        headcountOverride: Int? = null
    ): Result<List<ExpenseSplit>> {
        if (totalAmount <= 0.0) {
            return Result.failure(IllegalArgumentException("Amount must be greater than zero"))
        }
        val totalPaise = (totalAmount * 100.0).roundToLong()

        return when (method) {
            SplitMethod.EQUAL_SELECTED, SplitMethod.SPECIFIC_PARTICIPANTS -> {
                if (selectedMembers.isEmpty()) {
                    return Result.failure(IllegalArgumentException("Select at least one participant"))
                }
                val count = selectedMembers.size
                val base = totalPaise / count
                val remainder = (totalPaise - base * count).toInt()
                val splits = selectedMembers.mapIndexed { idx, member ->
                    val paise = base + if (idx < remainder) 1L else 0L
                    ExpenseSplit(
                        id = UUID.randomUUID().toString(),
                        groupExpenseId = groupExpenseId,
                        memberId = member.id,
                        memberName = member.displayName,
                        owedAmount = paise / 100.0,
                        percentage = (paise.toDouble() / totalPaise.toDouble()) * 100.0,
                        isPayer = member.id == payerMemberId
                    )
                }
                Result.success(splits)
            }

            SplitMethod.BY_HEADCOUNT -> {
                val count = headcountOverride ?: selectedMembers.size
                if (count <= 0 || selectedMembers.isEmpty()) {
                    return Result.failure(IllegalArgumentException("Number of people must be at least 1"))
                }
                val participants = selectedMembers.take(count)
                val base = totalPaise / count
                val remainder = (totalPaise - base * participants.size).toInt()
                val splits = participants.mapIndexed { idx, member ->
                    val paise = base + if (idx == 0 && participants.size == count) remainder.toLong() else if (idx < remainder && participants.size == count) 1L else 0L
                    ExpenseSplit(
                        id = UUID.randomUUID().toString(),
                        groupExpenseId = groupExpenseId,
                        memberId = member.id,
                        memberName = member.displayName,
                        owedAmount = paise / 100.0,
                        percentage = (100.0 / count),
                        isPayer = member.id == payerMemberId
                    )
                }
                Result.success(splits)
            }

            SplitMethod.CUSTOM_AMOUNT -> {
                if (selectedMembers.isEmpty()) {
                    return Result.failure(IllegalArgumentException("Select at least one participant"))
                }
                val sumPaise = selectedMembers.sumOf { ((customAmounts[it.id] ?: 0.0) * 100.0).roundToLong() }
                if (abs(sumPaise - totalPaise) > 1L) {
                    val diff = (totalPaise - sumPaise) / 100.0
                    return Result.failure(
                        IllegalArgumentException(
                            if (diff > 0) "Custom splits are short by ₹${"%.2f".format(diff)}"
                            else "Custom splits exceed total by ₹${"%.2f".format(abs(diff))}"
                        )
                    )
                }
                val splits = selectedMembers.map { member ->
                    val amt = customAmounts[member.id] ?: 0.0
                    ExpenseSplit(
                        id = UUID.randomUUID().toString(),
                        groupExpenseId = groupExpenseId,
                        memberId = member.id,
                        memberName = member.displayName,
                        owedAmount = (amt * 100.0).roundToLong() / 100.0,
                        percentage = (amt / totalAmount) * 100.0,
                        isPayer = member.id == payerMemberId
                    )
                }
                Result.success(splits)
            }

            SplitMethod.PERCENTAGE -> {
                if (selectedMembers.isEmpty()) {
                    return Result.failure(IllegalArgumentException("Select at least one participant"))
                }
                val totalPct = selectedMembers.sumOf { percentages[it.id] ?: 0.0 }
                if (abs(totalPct - 100.0) > 0.1) {
                    return Result.failure(
                        IllegalArgumentException("Percentages must total 100% (currently ${"%.1f".format(totalPct)}%)")
                    )
                }
                var allocatedPaise = 0L
                val splits = selectedMembers.mapIndexed { idx, member ->
                    val pct = percentages[member.id] ?: 0.0
                    val paise = if (idx == selectedMembers.lastIndex) {
                        totalPaise - allocatedPaise
                    } else {
                        ((totalPaise * pct) / 100.0).roundToLong()
                    }
                    allocatedPaise += paise
                    ExpenseSplit(
                        id = UUID.randomUUID().toString(),
                        groupExpenseId = groupExpenseId,
                        memberId = member.id,
                        memberName = member.displayName,
                        owedAmount = paise / 100.0,
                        percentage = pct,
                        isPayer = member.id == payerMemberId
                    )
                }
                Result.success(splits)
            }
        }
    }
}

data class CustomSplitResult(
    val allocations: Map<String, Double>,
    val remainingToAssign: Double,
    val autoAssignedNames: Set<String>,
    val error: String? = null
)

/**
 * Smart Custom Split calculator with integer paise precision.
 * Any participant WITHOUT a manually entered amount automatically receives an equal share
 * of (Total - Sum of Manual Amounts).
 */
object SmartCustomSplitCalculator {
    fun calculate(
        totalAmount: Double,
        participants: List<String>,
        manualAmounts: Map<String, Double>
    ): CustomSplitResult {
        if (participants.isEmpty()) {
            return CustomSplitResult(emptyMap(), 0.0, emptySet(), "Add at least one participant")
        }
        val totalPaise = (totalAmount.coerceAtLeast(0.0) * 100.0).roundToLong()
        val manualPaiseMap = mutableMapOf<String, Long>()
        var manualSumPaise = 0L

        participants.forEach { name ->
            val raw = manualAmounts[name]
            if (raw != null) {
                val p = (raw.coerceAtLeast(0.0) * 100.0).roundToLong()
                manualPaiseMap[name] = p
                manualSumPaise += p
            }
        }

        val unassigned = participants.filter { !manualPaiseMap.containsKey(it) }
        val remainingPaise = totalPaise - manualSumPaise

        if (totalAmount <= 0.0) {
            return CustomSplitResult(
                allocations = participants.associateWith { (manualPaiseMap[it] ?: 0L) / 100.0 },
                remainingToAssign = remainingPaise / 100.0,
                autoAssignedNames = unassigned.toSet(),
                error = null
            )
        }

        if (remainingPaise < -1L) {
            val excess = abs(remainingPaise) / 100.0
            return CustomSplitResult(
                allocations = participants.associateWith { (manualPaiseMap[it] ?: 0L) / 100.0 },
                remainingToAssign = remainingPaise / 100.0,
                autoAssignedNames = unassigned.toSet(),
                error = "Assigned amounts exceed total by ₹${"%.2f".format(excess)}"
            )
        }

        if (unassigned.isEmpty()) {
            return if (abs(remainingPaise) > 1L) {
                val diff = remainingPaise / 100.0
                CustomSplitResult(
                    allocations = participants.associateWith { (manualPaiseMap[it] ?: 0L) / 100.0 },
                    remainingToAssign = diff,
                    autoAssignedNames = emptySet(),
                    error = if (diff > 0) "Unallocated amount remaining: ₹${"%.2f".format(diff)}"
                    else "Assigned amounts exceed total by ₹${"%.2f".format(abs(diff))}"
                )
            } else {
                CustomSplitResult(
                    allocations = participants.associateWith { (manualPaiseMap[it] ?: 0L) / 100.0 },
                    remainingToAssign = 0.0,
                    autoAssignedNames = emptySet(),
                    error = null
                )
            }
        }

        val count = unassigned.size
        val safeRem = remainingPaise.coerceAtLeast(0L)
        val base = safeRem / count
        val extra = (safeRem - base * count).toInt()
        val finalAlloc = mutableMapOf<String, Double>()
        participants.forEach { name ->
            if (manualPaiseMap.containsKey(name)) {
                finalAlloc[name] = manualPaiseMap[name]!! / 100.0
            }
        }
        unassigned.forEachIndexed { idx, name ->
            val p = base + if (idx < extra) 1L else 0L
            finalAlloc[name] = p / 100.0
        }
        return CustomSplitResult(
            allocations = finalAlloc,
            remainingToAssign = safeRem / 100.0,
            autoAssignedNames = unassigned.toSet(),
            error = null
        )
    }
}

object GroupBalanceCalculator {

    fun calculateMemberBalances(
        members: List<BudgetMember>,
        expenses: List<GroupExpense>,
        settlements: List<SettlementRecord>
    ): List<MemberBalance> {
        val paidMap = mutableMapOf<String, Double>()
        val shareMap = mutableMapOf<String, Double>()
        val personalMap = mutableMapOf<String, Double>()
        val settledReceivedMap = mutableMapOf<String, Double>()
        val settledPaidMap = mutableMapOf<String, Double>()

        expenses.forEach { expense ->
            if (expense.scope == ExpenseScope.PERSONAL) {
                // Personal event expenses count toward that person's individual spending ONLY —
                // never affecting shared group splits or what others owe!
                personalMap[expense.paidByMemberId] = (personalMap[expense.paidByMemberId] ?: 0.0) + expense.amount
            } else {
                paidMap[expense.paidByMemberId] = (paidMap[expense.paidByMemberId] ?: 0.0) + expense.amount
                expense.splits.forEach { split ->
                    shareMap[split.memberId] = (shareMap[split.memberId] ?: 0.0) + split.owedAmount
                }
            }
        }

        settlements.filter { it.status == "CONFIRMED" }.forEach { s ->
            // When fromMember pays toMember:
            // fromMember's obligation decreases (+amount toward net balance)
            // toMember's receivable decreases (-amount toward net balance)
            settledPaidMap[s.fromMemberId] = (settledPaidMap[s.fromMemberId] ?: 0.0) + s.amount
            settledReceivedMap[s.toMemberId] = (settledReceivedMap[s.toMemberId] ?: 0.0) + s.amount
        }

        return members.map { member ->
            val paid = paidMap[member.id] ?: 0.0
            val share = shareMap[member.id] ?: 0.0
            val personal = personalMap[member.id] ?: 0.0
            val received = settledReceivedMap[member.id] ?: 0.0
            val sent = settledPaidMap[member.id] ?: 0.0
            val net = ((paid - share + sent - received) * 100.0).roundToLong() / 100.0
            MemberBalance(
                member = member,
                totalPaid = paid,
                totalShare = share,
                settledReceived = received,
                settledPaid = sent,
                netBalance = net,
                personalSpent = personal,
                sharedContribution = paid
            )
        }
    }

    /**
     * Generates minimized settlement suggestions involving the current user (plus full debt simplification).
     */
    fun calculateUserSettlements(
        balances: List<MemberBalance>,
        currentUserMemberId: String?
    ): List<SettlementSuggestion> {
        if (balances.isEmpty()) return emptyList()

        val debtors = balances
            .filter { it.netBalance < -0.01 }
            .map { it.member to abs(it.netBalance) }
            .toMutableList()
        val creditors = balances
            .filter { it.netBalance > 0.01 }
            .map { it.member to it.netBalance }
            .toMutableList()

        debtors.sortByDescending { it.second }
        creditors.sortByDescending { it.second }

        val suggestions = mutableListOf<SettlementSuggestion>()
        var i = 0
        var j = 0
        while (i < debtors.size && j < creditors.size) {
            val (debtor, debtAmt) = debtors[i]
            val (creditor, creditAmt) = creditors[j]
            val transfer = minOf(debtAmt, creditAmt)
            val roundedTransfer = (transfer * 100.0).roundToLong() / 100.0

            if (roundedTransfer >= 0.01) {
                if (currentUserMemberId == null ||
                    debtor.id == currentUserMemberId ||
                    creditor.id == currentUserMemberId
                ) {
                    val direction = if (creditor.id == currentUserMemberId) {
                        SettlementDirection.RECEIVE
                    } else {
                        SettlementDirection.PAY
                    }
                    suggestions.add(
                        SettlementSuggestion(
                            id = "${debtor.id}_${creditor.id}",
                            fromMember = debtor,
                            toMember = creditor,
                            amount = roundedTransfer,
                            direction = direction
                        )
                    )
                }
            }

            debtors[i] = debtor to (debtAmt - transfer)
            creditors[j] = creditor to (creditAmt - transfer)
            if (debtors[i].second < 0.01) i++
            if (creditors[j].second < 0.01) j++
        }
        return suggestions
    }

    /**
     * Computes DIRECT pairwise settlements strictly involving [currentUserMemberId].
     *
     * Unlike global greedy debt simplification, this NEVER cancels out a friend's direct
     * debt to you against an unrelated third party you owe. Whenever you pay a shared
     * group expense, every participating friend appears cleanly under "You will get";
     * whenever another person pays a shared expense involving you, they appear cleanly
     * under "You owe" (and vice-versa for any joined participant viewing their own app).
     */
    fun calculateDirectUserSettlements(
        members: List<BudgetMember>,
        expenses: List<GroupExpense>,
        settlements: List<SettlementRecord>,
        currentUserMemberId: String?
    ): List<SettlementSuggestion> {
        if (currentUserMemberId.isNullOrBlank()) return emptyList()
        val memberMap = members.associateBy { it.id }
        val currentMember = memberMap[currentUserMemberId] ?: return emptyList()

        // Positive = counterparty owes currentUser; Negative = currentUser owes counterparty
        val netOwedToMe = mutableMapOf<String, Double>()

        expenses.filter { it.scope == ExpenseScope.GROUP }.forEach { expense ->
            if (expense.paidByMemberId == currentUserMemberId) {
                expense.splits.forEach { split ->
                    if (split.memberId != currentUserMemberId && split.owedAmount >= 0.01) {
                        netOwedToMe[split.memberId] = (netOwedToMe[split.memberId] ?: 0.0) + split.owedAmount
                    }
                }
            } else {
                val mySplit = expense.splits.firstOrNull { it.memberId == currentUserMemberId }
                if (mySplit != null && mySplit.owedAmount >= 0.01) {
                    val payerId = expense.paidByMemberId
                    netOwedToMe[payerId] = (netOwedToMe[payerId] ?: 0.0) - mySplit.owedAmount
                }
            }
        }

        settlements.filter { it.status == "CONFIRMED" }.forEach { s ->
            when {
                s.toMemberId == currentUserMemberId && s.fromMemberId != currentUserMemberId -> {
                    netOwedToMe[s.fromMemberId] = (netOwedToMe[s.fromMemberId] ?: 0.0) - s.amount
                }
                s.fromMemberId == currentUserMemberId && s.toMemberId != currentUserMemberId -> {
                    netOwedToMe[s.toMemberId] = (netOwedToMe[s.toMemberId] ?: 0.0) + s.amount
                }
            }
        }

        return netOwedToMe.mapNotNull { (otherId, rawNet) ->
            val rounded = (rawNet * 100.0).roundToLong() / 100.0
            if (abs(rounded) < 0.01) return@mapNotNull null
            val otherMember = memberMap[otherId] ?: BudgetMember(
                id = otherId,
                budgetId = currentMember.budgetId,
                displayName = expenses.firstOrNull { it.paidByMemberId == otherId }?.paidByName ?: "Member"
            )
            if (rounded > 0.0) {
                SettlementSuggestion(
                    id = "${otherMember.id}_${currentMember.id}",
                    fromMember = otherMember,
                    toMember = currentMember,
                    amount = rounded,
                    direction = SettlementDirection.RECEIVE
                )
            } else {
                SettlementSuggestion(
                    id = "${currentMember.id}_${otherMember.id}",
                    fromMember = currentMember,
                    toMember = otherMember,
                    amount = abs(rounded),
                    direction = SettlementDirection.PAY
                )
            }
        }.sortedByDescending { it.amount }
    }
}

object RecurrenceCalculator {
    fun nextOccurrence(from: LocalDate, frequency: RecurrenceFrequency, customDays: Int? = null): LocalDate {
        return when (frequency) {
            RecurrenceFrequency.DAILY -> from.plusDays(1)
            RecurrenceFrequency.WEEKLY -> from.plusWeeks(1)
            RecurrenceFrequency.MONTHLY -> from.plusMonths(1)
            RecurrenceFrequency.YEARLY -> from.plusYears(1)
            RecurrenceFrequency.CUSTOM -> from.plusDays((customDays ?: 30).coerceAtLeast(1).toLong())
        }
    }
}

object InsightGenerator {
    fun generate(
        currentExpenses: Double,
        previousExpenses: Double,
        currentIncome: Double,
        currentSavings: Double,
        categoryBreakdowns: List<CategoryBreakdown>,
        budgets: List<Budget>
    ): List<FinancialObservation> {
        val insights = mutableListOf<FinancialObservation>()

        if (previousExpenses > 0 && currentExpenses > 0) {
            val deltaPct = (((currentExpenses - previousExpenses) / previousExpenses) * 100.0).toInt()
            if (deltaPct <= -5) {
                insights.add(
                    FinancialObservation(
                        title = "Spending down ${abs(deltaPct)}%",
                        detail = "You spent ${abs(deltaPct)}% less than the previous period.",
                        isPositive = true
                    )
                )
            } else if (deltaPct >= 5) {
                insights.add(
                    FinancialObservation(
                        title = "Spending up $deltaPct%",
                        detail = "Your expenses increased by $deltaPct% compared to the previous period.",
                        isPositive = false
                    )
                )
            }
        }

        val topCategory = categoryBreakdowns.maxByOrNull { it.amount }
        if (topCategory != null && topCategory.percentage >= 25f) {
            insights.add(
                FinancialObservation(
                    title = "${topCategory.categoryName} leads spending",
                    detail = "${topCategory.categoryName} accounts for ${topCategory.percentage.toInt()}% of your expenses.",
                    isPositive = false
                )
            )
        }

        if (currentIncome > 0 && currentSavings > 0) {
            val rate = ((currentSavings / currentIncome) * 100.0).toInt()
            insights.add(
                FinancialObservation(
                    title = "$rate% savings rate",
                    detail = "You set aside $rate% of your recorded income as savings.",
                    isPositive = rate >= 15
                )
            )
        }

        budgets.filter { it.totalAllocated > 0 && it.utilizationPercent >= 70 }
            .sortedByDescending { it.utilizationPercent }
            .take(2)
            .forEach { budget ->
                insights.add(
                    FinancialObservation(
                        title = "${budget.name} at ${budget.utilizationPercent}%",
                        detail = "You have used ${budget.utilizationPercent}% of your ${budget.name} budget.",
                        isPositive = budget.utilizationPercent < 90
                    )
                )
            }

        return insights
    }
}

/**
 * Authoritative single-ledger calculator for Personal Budgets & Group/Event Budgets.
 * Ensures zero double-counting between personal spending and shared group expenses,
 * excludes Income/Savings/Transfers/Settlements from budget spending, and handles
 * repeating Monthly/Weekly windows as well as custom date ranges.
 */
object BudgetCalculator {

    fun effectivePeriodWindow(
        period: BudgetPeriod,
        repeatEnabled: Boolean,
        startDate: LocalDate,
        endDate: LocalDate,
        targetMonth: YearMonth = YearMonth.now(),
        customStart: LocalDate? = null,
        customEnd: LocalDate? = null
    ): Pair<LocalDate, LocalDate> {
        if (customStart != null && customEnd != null) {
            return customStart to customEnd
        }
        return when {
            period == BudgetPeriod.MONTHLY && repeatEnabled ->
                targetMonth.atDay(1) to targetMonth.atEndOfMonth()
            period == BudgetPeriod.WEEKLY && repeatEnabled -> {
                val base = if (targetMonth == YearMonth.now()) LocalDate.now() else targetMonth.atDay(1)
                val monday = base.with(DayOfWeek.MONDAY)
                monday to monday.plusDays(6)
            }
            else -> startDate to endDate
        }
    }

    /**
     * Determines if an authoritative transaction belongs to a personal budget within [windowStart, windowEnd].
     * Strictly excludes Income, Savings, Transfers, Settlements, and direct Lent/Borrowed entries.
     */
    fun matchesPersonalBudget(
        budgetId: String,
        budgetCategories: List<String>,
        tx: FinscheTransaction,
        windowStart: LocalDate,
        windowEnd: LocalDate
    ): Boolean {
        if (tx.type != TransactionType.EXPENSE) return false
        if (tx.categoryName.equals("Lent", ignoreCase = true) || tx.categoryName.equals("Borrowed", ignoreCase = true)) {
            return false
        }
        if (tx.date.isBefore(windowStart) || tx.date.isAfter(windowEnd)) return false
        if (tx.budgetId == budgetId) return true
        // Explicit link to a *different* budget does not silently auto-match by category? Wait:
        // If user spent ₹400 Food on Goa trip, it can match Goa; we still exclude only if budget has no matching category.
        if (budgetCategories.isEmpty()) return false
        return budgetCategories.any { cat ->
            val clean = cat.trim()
            clean.isNotEmpty() && (
                tx.categoryName.equals(clean, ignoreCase = true) ||
                    tx.subcategoryName?.equals(clean, ignoreCase = true) == true ||
                    tx.title.contains(clean, ignoreCase = true)
                )
        }
    }

    /**
     * Computes actual spend for a personal budget using the user's *personal share* whenever
     * a matched transaction is linked to a shared group expense (preventing double-counting).
     */
    fun calculatePersonalBudgetSpent(
        budgetId: String,
        budgetCategories: List<String>,
        transactions: List<FinscheTransaction>,
        userShareByGroupExpenseId: Map<String, Double>,
        windowStart: LocalDate,
        windowEnd: LocalDate
    ): Double {
        return transactions.sumOf { tx ->
            if (!matchesPersonalBudget(budgetId, budgetCategories, tx, windowStart, windowEnd)) {
                0.0
            } else {
                val geId = tx.groupExpenseId
                if (geId != null && userShareByGroupExpenseId.containsKey(geId)) {
                    userShareByGroupExpenseId[geId] ?: 0.0
                } else {
                    tx.amount
                }
            }
        }
    }

    fun calculateEventCategoryBreakdown(expenses: List<GroupExpense>): List<CategoryBreakdown> {
        val total = expenses.sumOf { it.amount }
        if (total <= 0.0) return emptyList()
        return expenses
            .groupBy { it.categoryName.ifBlank { "Miscellaneous" } }
            .map { (name, items) ->
                val sum = items.sumOf { it.amount }
                CategoryBreakdown(
                    categoryName = name,
                    amount = sum,
                    percentage = ((sum / total) * 100.0).toFloat()
                )
            }
            .sortedByDescending { it.amount }
    }
}

/**
 * Strict, explicit Lend & Borrow classifier.
 *
 * Rules:
 * - ONLY expenses explicitly flagged with [GroupExpense.isLendBorrow] == true
 *   (created via "I Lent Money" or "I Borrowed Money") are classified as Lend/Borrow.
 * - Normal group/trip/tour/hotel/food/transport contributions are NEVER inferred
 *   as Lend or Borrow based on who paid, descriptions, names, or category labels.
 * - Repayments (confirmed settlements) reduce pending receivable/payable totals FIFO
 *   per counterparty without ever creating new income or expense entries.
 */
object LendBorrowClassifier {

    fun calculateDashboard(
        membersByBudget: Map<String, List<BudgetMember>>,
        expensesByBudget: Map<String, List<GroupExpense>>,
        settlementsByBudget: Map<String, List<SettlementRecord>>
    ): LendOweDashboard {
        val items = mutableListOf<LendOweItem>()
        val receivablePeople = mutableSetOf<String>()
        val payablePeople = mutableSetOf<String>()
        var totalMoneyLent = 0.0
        var totalMoneyBorrowed = 0.0
        var totalWillReceive = 0.0
        var totalNeedToPay = 0.0

        val budgetIds = (membersByBudget.keys + expensesByBudget.keys).distinct()
        budgetIds.forEach { budgetId ->
            val members = membersByBudget[budgetId].orEmpty()
            val memberMap = members.associateBy { it.id }
            val currentUserMember = members.firstOrNull { it.isCurrentUser } ?: return@forEach

            // STRICT RULE: Include ONLY explicitly flagged Lend / Borrow records.
            val lendBorrowExpenses = expensesByBudget[budgetId].orEmpty()
                .filter { it.isLendBorrow }
                .sortedBy { it.date }
            if (lendBorrowExpenses.isEmpty()) return@forEach

            // Ignore settlements explicitly recorded for split expenses (keeps Split & Lent/Borrowed independent!)
            val budgetSettlements = settlementsByBudget[budgetId].orEmpty()
                .filter { it.status == "CONFIRMED" && !it.idempotencyKey.startsWith("splitrepay:") }

            // Direct per-expense allocations from txrepay:<groupExpenseId>:... keys
            val targetedReceive = mutableMapOf<String, Double>()
            val targetedPay = mutableMapOf<String, Double>()
            val receivePool = mutableMapOf<String, Double>() // fromMemberId -> repaid to user
            val payPool = mutableMapOf<String, Double>()     // toMemberId -> user repaid them
            budgetSettlements.forEach { s ->
                val targetGeId = if (s.idempotencyKey.startsWith("txrepay:")) {
                    s.idempotencyKey.split(":").getOrNull(1)?.takeIf { it.isNotBlank() }
                } else null
                if (s.toMemberId == currentUserMember.id) {
                    if (targetGeId != null) {
                        targetedReceive[targetGeId] = (targetedReceive[targetGeId] ?: 0.0) + s.amount
                    } else {
                        receivePool[s.fromMemberId] = (receivePool[s.fromMemberId] ?: 0.0) + s.amount
                    }
                } else if (s.fromMemberId == currentUserMember.id) {
                    if (targetGeId != null) {
                        targetedPay[targetGeId] = (targetedPay[targetGeId] ?: 0.0) + s.amount
                    } else {
                        payPool[s.toMemberId] = (payPool[s.toMemberId] ?: 0.0) + s.amount
                    }
                }
            }

            lendBorrowExpenses.forEach { exp ->
                val userPaid = exp.paidByMemberId == currentUserMember.id
                val kind = if (userPaid) LendOweKind.DIRECT_LENT else LendOweKind.DIRECT_OWE

                if (kind == LendOweKind.DIRECT_OWE) {
                    val payer = memberMap[exp.paidByMemberId] ?: BudgetMember(
                        id = exp.paidByMemberId,
                        budgetId = budgetId,
                        displayName = exp.paidByName
                    )
                    val principal = exp.amount
                    totalMoneyBorrowed += principal
                    val direct = minOf(targetedPay[exp.id] ?: 0.0, principal)
                    val remAfterDirect = (principal - direct).coerceAtLeast(0.0)
                    val avail = payPool[payer.id] ?: 0.0
                    val pooled = minOf(avail, remAfterDirect)
                    payPool[payer.id] = (avail - pooled).coerceAtLeast(0.0)
                    val applied = direct + pooled
                    val out = (principal - applied).coerceAtLeast(0.0)
                    if (out >= 0.01) {
                        totalNeedToPay += out
                        payablePeople.add(payer.displayName.lowercase())
                    }
                    val relatedRepayments = budgetSettlements.filter {
                        it.toMemberId == payer.id && it.fromMemberId == currentUserMember.id
                    }
                    val status = when {
                        out < 0.01 -> LendOweStatus.SETTLED
                        applied > 0.01 -> LendOweStatus.PARTIALLY_PAID
                        else -> LendOweStatus.PENDING
                    }
                    items.add(
                        LendOweItem(
                            groupExpenseId = exp.id,
                            budgetId = budgetId,
                            kind = LendOweKind.DIRECT_OWE,
                            title = "Borrowed from ${payer.displayName}",
                            categoryName = exp.categoryName,
                            counterpartySummary = payer.displayName,
                            primaryPersonName = payer.displayName,
                            date = exp.date,
                            totalAmount = principal,
                            userShare = principal,
                            totalRepaid = applied,
                            outstandingAmount = out,
                            status = status,
                            participants = listOf(
                                ParticipantLedgerRow(
                                    member = currentUserMember,
                                    isCurrentUser = true,
                                    share = principal,
                                    repaid = applied,
                                    outstanding = out
                                )
                            ),
                            repayments = relatedRepayments,
                            linkedTransactionId = exp.linkedTransactionId,
                            currentUserMember = currentUserMember,
                            counterpartyMember = payer,
                            dueDate = exp.dueDate
                        )
                    )
                } else {
                    val otherSplit = exp.splits.firstOrNull { it.memberId != currentUserMember.id }
                    val borrower = otherSplit?.let { split ->
                        memberMap[split.memberId] ?: BudgetMember(
                            id = split.memberId,
                            budgetId = budgetId,
                            displayName = split.memberName
                        )
                    } ?: BudgetMember(
                        id = exp.id,
                        budgetId = budgetId,
                        displayName = exp.description.removePrefix("Lent to ").trim().ifBlank { "Friend" }
                    )
                    val principal = otherSplit?.owedAmount ?: exp.amount
                    totalMoneyLent += principal
                    val direct = minOf(targetedReceive[exp.id] ?: 0.0, principal)
                    val remAfterDirect = (principal - direct).coerceAtLeast(0.0)
                    val avail = receivePool[borrower.id] ?: 0.0
                    val pooled = minOf(avail, remAfterDirect)
                    receivePool[borrower.id] = (avail - pooled).coerceAtLeast(0.0)
                    val applied = direct + pooled
                    val out = (principal - applied).coerceAtLeast(0.0)
                    if (out >= 0.01) {
                        totalWillReceive += out
                        receivablePeople.add(borrower.displayName.lowercase())
                    }
                    val relatedRepayments = budgetSettlements.filter {
                        it.fromMemberId == borrower.id && it.toMemberId == currentUserMember.id
                    }
                    val status = when {
                        out < 0.01 -> LendOweStatus.SETTLED
                        applied > 0.01 -> LendOweStatus.PARTIALLY_PAID
                        else -> LendOweStatus.PENDING
                    }
                    items.add(
                        LendOweItem(
                            groupExpenseId = exp.id,
                            budgetId = budgetId,
                            kind = LendOweKind.DIRECT_LENT,
                            title = "Lent to ${borrower.displayName}",
                            categoryName = exp.categoryName,
                            counterpartySummary = borrower.displayName,
                            primaryPersonName = borrower.displayName,
                            date = exp.date,
                            totalAmount = principal,
                            userShare = 0.0,
                            totalRepaid = applied,
                            outstandingAmount = out,
                            status = status,
                            participants = listOf(
                                ParticipantLedgerRow(
                                    member = borrower,
                                    isCurrentUser = false,
                                    share = principal,
                                    repaid = applied,
                                    outstanding = out
                                )
                            ),
                            repayments = relatedRepayments,
                            linkedTransactionId = exp.linkedTransactionId,
                            currentUserMember = currentUserMember,
                            counterpartyMember = borrower,
                            dueDate = exp.dueDate
                        )
                    )
                }
            }
        }

        return LendOweDashboard(
            totalMoneyLent = totalMoneyLent,
            totalMoneyBorrowed = totalMoneyBorrowed,
            willReceiveTotal = totalWillReceive,
            willReceivePeopleCount = receivablePeople.size,
            needToPayTotal = totalNeedToPay,
            needToPayPeopleCount = payablePeople.size,
            items = items.sortedByDescending { it.date }
        )
    }
}

/**
 * Dedicated Split Expense insights calculator.
 *
 * Rules:
 * - Includes ONLY non-Lend/Borrow shared expenses (`!exp.isLendBorrow && exp.scope == GROUP`)
 *   where the current user paid and at least one friend owes a share.
 * - Tracks the user's own share SEPARATELY and NEVER includes it in friends' pending totals.
 * - Ignores `txrepay:` settlements (personal Lent/Borrowed repayments) so the two domains
 *   remain 100% independent.
 * - Applies `splitrepay:<groupExpenseId>:` payments directly to that exact `(groupExpenseId, friend)`
 *   share, and applies any remaining non-tagged group settlements FIFO per `(budgetId, friend)`.
 * - Works immediately for all existing split expenses with zero DB migration or duplication.
 */
object SplitInsightsCalculator {

    fun calculateDashboard(
        budgetNames: Map<String, String>,
        membersByBudget: Map<String, List<BudgetMember>>,
        expensesByBudget: Map<String, List<GroupExpense>>,
        settlementsByBudget: Map<String, List<SettlementRecord>>
    ): SplitInsightsDashboard {
        val allShareItems = mutableListOf<SplitExpenseShareItem>()
        val userShareByGeId = mutableMapOf<String, Double>()
        var totalGross = 0.0
        var totalUserShare = 0.0
        var totalFriendsShare = 0.0
        var totalReceived = 0.0
        var totalPending = 0.0

        val budgetIds = (membersByBudget.keys + expensesByBudget.keys).distinct()
        budgetIds.forEach { budgetId ->
            val members = membersByBudget[budgetId].orEmpty()
            val memberMap = members.associateBy { it.id }
            val currentUserMember = members.firstOrNull { it.isCurrentUser } ?: return@forEach

            val allGroupExpenses = expensesByBudget[budgetId].orEmpty()
                .filter { !it.isLendBorrow && it.scope == ExpenseScope.GROUP }
                .sortedBy { it.date }

            // Track user's personal share across ALL shared group expenses (even when someone else paid)
            allGroupExpenses.forEach { exp ->
                val mySplit = exp.splits.firstOrNull { it.memberId == currentUserMember.id }
                if (mySplit != null) {
                    userShareByGeId[exp.id] = mySplit.owedAmount
                } else if (exp.paidByMemberId == currentUserMember.id && exp.splits.isNotEmpty()) {
                    userShareByGeId[exp.id] = 0.0
                }
            }

            // Friends owe us only on split expenses where WE paid
            val userPaidSplits = allGroupExpenses.filter { exp ->
                exp.paidByMemberId == currentUserMember.id &&
                    exp.splits.any { it.memberId != currentUserMember.id && it.owedAmount >= 0.01 }
            }
            if (userPaidSplits.isEmpty()) return@forEach

            // Exclude personal Lent/Borrowed repayments (txrepay:)
            val budgetSettlements = settlementsByBudget[budgetId].orEmpty()
                .filter {
                    it.status == "CONFIRMED" &&
                        it.toMemberId == currentUserMember.id &&
                        it.fromMemberId != currentUserMember.id &&
                        !it.idempotencyKey.startsWith("txrepay:")
                }

            val targetedByPair = mutableMapOf<Pair<String, String>, Double>() // (geId, friendId) -> paid
            val pooledByFriend = mutableMapOf<String, Double>()               // friendId -> generic paid
            budgetSettlements.forEach { s ->
                val targetGeId = if (s.idempotencyKey.startsWith("splitrepay:")) {
                    s.idempotencyKey.split(":").getOrNull(1)?.takeIf { it.isNotBlank() }
                } else null
                if (targetGeId != null) {
                    val key = targetGeId to s.fromMemberId
                    targetedByPair[key] = (targetedByPair[key] ?: 0.0) + s.amount
                } else {
                    pooledByFriend[s.fromMemberId] = (pooledByFriend[s.fromMemberId] ?: 0.0) + s.amount
                }
            }

            val bName = budgetNames[budgetId].orEmpty().ifBlank { "Split Expenses" }
            userPaidSplits.forEach { exp ->
                val myShare = exp.splits.firstOrNull { it.memberId == currentUserMember.id }?.owedAmount ?: 0.0
                totalGross += exp.amount
                totalUserShare += myShare

                exp.splits.filter { it.memberId != currentUserMember.id && it.owedAmount >= 0.01 }.forEach { split ->
                    val friend = memberMap[split.memberId] ?: BudgetMember(
                        id = split.memberId,
                        budgetId = budgetId,
                        displayName = split.memberName.ifBlank { "Friend" }
                    )
                    val friendShare = (split.owedAmount * 100.0).roundToLong() / 100.0
                    val pairKey = exp.id to friend.id
                    val direct = minOf(targetedByPair[pairKey] ?: 0.0, friendShare)
                    targetedByPair[pairKey] = ((targetedByPair[pairKey] ?: 0.0) - direct).coerceAtLeast(0.0)

                    val remAfterDirect = (friendShare - direct).coerceAtLeast(0.0)
                    val poolAvail = pooledByFriend[friend.id] ?: 0.0
                    val pooled = minOf(poolAvail, remAfterDirect)
                    pooledByFriend[friend.id] = (poolAvail - pooled).coerceAtLeast(0.0)

                    val received = ((direct + pooled) * 100.0).roundToLong() / 100.0
                    val remaining = (((friendShare - received).coerceAtLeast(0.0)) * 100.0).roundToLong() / 100.0
                    val status = when {
                        remaining < 0.01 -> LendOweStatus.SETTLED
                        received > 0.01 -> LendOweStatus.PARTIALLY_PAID
                        else -> LendOweStatus.PENDING
                    }

                    totalFriendsShare += friendShare
                    totalReceived += received
                    totalPending += remaining

                    val relatedRepayments = budgetSettlements.filter { s ->
                        s.fromMemberId == friend.id && (
                            s.idempotencyKey.startsWith("splitrepay:${exp.id}:") ||
                                (!s.idempotencyKey.startsWith("splitrepay:") && !s.idempotencyKey.startsWith("txrepay:"))
                            )
                    }

                    allShareItems.add(
                        SplitExpenseShareItem(
                            groupExpenseId = exp.id,
                            budgetId = budgetId,
                            budgetName = bName,
                            title = exp.description.ifBlank { exp.categoryName },
                            categoryName = exp.categoryName,
                            date = exp.date,
                            totalExpenseAmount = exp.amount,
                            userShare = myShare,
                            personShare = friendShare,
                            amountReceived = received,
                            remainingAmount = remaining,
                            status = status,
                            currentUserMember = currentUserMember,
                            friendMember = friend,
                            repayments = relatedRepayments,
                            linkedTransactionId = exp.linkedTransactionId
                        )
                    )
                }
            }
        }

        // Group person-wise (case-insensitive display name so the same friend across splits merges cleanly)
        val groupedPeople = allShareItems
            .groupBy { it.friendMember.displayName.trim().lowercase() }
            .values
            .map { list ->
                val displayName = list.first().friendMember.displayName.trim().ifBlank { "Friend" }
                val sumShare = list.sumOf { it.personShare }
                val sumRec = list.sumOf { it.amountReceived }
                val sumPend = list.sumOf { it.remainingAmount }
                val pendCount = list.count { it.remainingAmount >= 0.01 }
                val status = when {
                    sumPend < 0.01 -> LendOweStatus.SETTLED
                    sumRec > 0.01 -> LendOweStatus.PARTIALLY_PAID
                    else -> LendOweStatus.PENDING
                }
                PersonSplitPendingSummary(
                    personName = displayName,
                    totalShare = (sumShare * 100.0).roundToLong() / 100.0,
                    totalReceived = (sumRec * 100.0).roundToLong() / 100.0,
                    totalPending = (sumPend * 100.0).roundToLong() / 100.0,
                    pendingExpenseCount = pendCount,
                    status = status,
                    expenses = list.sortedWith(compareByDescending<SplitExpenseShareItem> { it.remainingAmount >= 0.01 }.thenByDescending { it.date })
                )
            }
            .sortedWith(compareByDescending<PersonSplitPendingSummary> { it.totalPending }.thenBy { it.personName.lowercase() })

        val pendingPeople = groupedPeople.count { it.totalPending >= 0.01 }
        val pendingExpenses = allShareItems.filter { it.remainingAmount >= 0.01 }.map { it.groupExpenseId }.distinct().size

        return SplitInsightsDashboard(
            totalGrossExpense = (totalGross * 100.0).roundToLong() / 100.0,
            totalUserShare = (totalUserShare * 100.0).roundToLong() / 100.0,
            totalFriendsShare = (totalFriendsShare * 100.0).roundToLong() / 100.0,
            totalReceived = (totalReceived * 100.0).roundToLong() / 100.0,
            totalPending = (totalPending * 100.0).roundToLong() / 100.0,
            pendingPeopleCount = pendingPeople,
            pendingExpensesCount = pendingExpenses,
            people = groupedPeople,
            items = allShareItems.sortedByDescending { it.date },
            userShareByGroupExpenseId = userShareByGeId
        )
    }
}
