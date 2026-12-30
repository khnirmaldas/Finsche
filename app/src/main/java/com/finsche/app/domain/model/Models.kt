package com.finsche.app.domain.model

import java.time.LocalDate

enum class AccountType(val label: String) {
    SAVINGS("Savings"),
    CURRENT("Current"),
    CREDIT("Credit Card"),
    WALLET("Digital Wallet"),
    CASH("Cash"),
    OTHER("Other")
}

enum class CategoryType {
    EXPENSE, INCOME, SAVING, GROUP
}

enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    SAVING("Saving"),
    TRANSFER_OUT("Transfer Out"),
    TRANSFER_IN("Transfer In"),
    SETTLEMENT_IN("Settlement Received"),
    SETTLEMENT_OUT("Settlement Paid")
}

enum class BudgetType(val label: String) {
    PERSONAL("Personal"),
    TRAVEL("Travel"),
    EVENT("Event"),
    GROUP("Group"),
    CUSTOM("Custom")
}

enum class BudgetPeriod(val label: String) {
    MONTHLY("Monthly"),
    WEEKLY("Weekly"),
    CUSTOM("Custom")
}

enum class EventCategory(val label: String) {
    TRIP("Trip"),
    CELEBRATION("Celebration"),
    SHOPPING("Shopping"),
    GATHERING("Gathering"),
    WEDDING("Wedding"),
    CUSTOM("Custom")
}

enum class ExpenseScope(val label: String) {
    GROUP("Group / Shared"),
    PERSONAL("Personal")
}

enum class BudgetHealthLevel {
    OK,        // < 75% (Green)
    WARNING,   // 75%..99% (Orange)
    EXCEEDED   // >= 100% (Red)
}

enum class SplitMethod(val label: String, val subtitle: String) {
    EQUAL_SELECTED("Equal split", "Divide equally among selected people"),
    CUSTOM_AMOUNT("Custom amounts", "Enter exact ₹ amount per person"),
    PERCENTAGE("Percentage", "Split by % share totalling 100%"),
    BY_HEADCOUNT("By headcount", "Divide total by number of people"),
    SPECIFIC_PARTICIPANTS("Select specific", "Only chosen members share cost")
}

enum class RecurrenceFrequency(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM("Custom interval")
}

enum class RecurringStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    STOPPED("Stopped")
}

enum class SettlementDirection {
    RECEIVE, PAY
}

enum class TimeFilter(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM("Custom")
}

data class UserProfile(
    val id: String,
    val fullName: String,
    val email: String,
    val phone: String = "",
    val avatarUrl: String? = null,
    val currencySymbol: String = "₹",
    val hideBalanceDefault: Boolean = true,
    val createdAt: String = ""
)

data class BankAccount(
    val id: String,
    val userId: String,
    val bankName: String,
    val accountHolder: String,
    val accountType: AccountType,
    val lastFourDigits: String,
    val openingBalance: Double,
    val currentBalance: Double,
    val isPrimary: Boolean,
    val colorHex: String = "#25245F"
) {
    val displaySubtitle: String
        get() = if (lastFourDigits.isNotBlank()) "A/c •••• $lastFourDigits" else accountType.label
}

data class Category(
    val id: String,
    val userId: String? = null,
    val parentId: String? = null,
    val name: String,
    val type: CategoryType,
    val iconName: String = "category",
    val colorHex: String = "#5585C1",
    val isSystem: Boolean = false,
    val sortOrder: Int = 0
)

data class FinscheTransaction(
    val id: String,
    val userId: String,
    val bankAccountId: String,
    val bankAccountName: String = "",
    val categoryId: String? = null,
    val categoryName: String,
    val subcategoryName: String? = null,
    val type: TransactionType,
    val title: String,
    val amount: Double,
    val counterparty: String? = null,
    val notes: String = "",
    val date: LocalDate,
    val isCreditDebt: Boolean = false,
    val budgetId: String? = null,
    val groupExpenseId: String? = null,
    val recurringId: String? = null,
    val transferId: String? = null,
    val settlementId: String? = null
)

data class SavingRecord(
    val id: String,
    val userId: String,
    val bankAccountId: String,
    val categoryId: String? = null,
    val categoryName: String,
    val amount: Double,
    val date: LocalDate,
    val notes: String = "",
    val isRecurring: Boolean = false,
    val recurringId: String? = null,
    val transactionId: String? = null
)

data class TransferRecord(
    val id: String,
    val userId: String,
    val sourceAccountId: String,
    val destinationAccountId: String,
    val amount: Double,
    val date: LocalDate,
    val notes: String = ""
)

data class Budget(
    val id: String,
    val ownerId: String,
    val name: String,
    val description: String = "",
    val type: BudgetType,
    val totalAllocated: Double,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val isShared: Boolean = false,
    val totalSpent: Double = 0.0,
    val memberCount: Int = 1,
    val categoryNames: List<String> = emptyList(),
    val isArchived: Boolean = false,
    val period: BudgetPeriod = BudgetPeriod.MONTHLY,
    val repeatEnabled: Boolean = true,
    val personalAllocated: Double = 0.0,
    val currencySymbol: String = "₹",
    val eventCategory: String = "",
    val myPersonalSpent: Double = 0.0,
    val sharedGroupSpent: Double = 0.0
) {
    val isPersonalBudget: Boolean get() = type == BudgetType.PERSONAL && !isShared
    val isGroupOrEventBudget: Boolean get() = !isPersonalBudget
    val remaining: Double get() = totalAllocated - totalSpent
    val myPersonalRemaining: Double get() = personalAllocated - myPersonalSpent
    val utilizationFraction: Float
        get() = if (totalAllocated > 0) (totalSpent / totalAllocated).toFloat().coerceIn(0f, 1.5f) else 0f
    val utilizationPercent: Int
        get() = if (totalAllocated > 0) ((totalSpent / totalAllocated) * 100.0).toInt() else 0
    val personalUtilizationFraction: Float
        get() = if (personalAllocated > 0) (myPersonalSpent / personalAllocated).toFloat().coerceIn(0f, 1.5f) else 0f
    val personalUtilizationPercent: Int
        get() = if (personalAllocated > 0) ((myPersonalSpent / personalAllocated) * 100.0).toInt() else 0
    val healthLevel: BudgetHealthLevel
        get() = when {
            totalAllocated <= 0 -> BudgetHealthLevel.OK
            utilizationPercent >= 100 -> BudgetHealthLevel.EXCEEDED
            utilizationPercent >= 75 -> BudgetHealthLevel.WARNING
            else -> BudgetHealthLevel.OK
        }
}

data class BudgetMember(
    val id: String,
    val budgetId: String,
    val userId: String? = null,
    val displayName: String,
    val email: String? = null,
    val phone: String? = null,
    val role: String = "MEMBER",
    val isExternal: Boolean = false,
    val isCurrentUser: Boolean = false,
    val plannedBudget: Double = 0.0
) {
    val isOwner: Boolean get() = role.equals("OWNER", ignoreCase = true)
    val isRemoved: Boolean get() = role.equals("REMOVED", ignoreCase = true)
}

data class GroupInvitation(
    val id: String,
    val budgetId: String,
    val token: String,
    val createdByUserId: String,
    val createdAtMs: Long,
    val expiresAtMs: Long,
    val isRevoked: Boolean = false,
    val acceptedCount: Int = 0
) {
    val isExpired: Boolean get() = System.currentTimeMillis() > expiresAtMs
    val isActive: Boolean get() = !isRevoked && !isExpired
    val shareUrl: String get() = "https://finsche.app/join/$token"
}

data class ParticipantRemovalCheck(
    val expenseCount: Int,
    val settlementCount: Int,
    val netBalance: Double
) {
    val hasHistory: Boolean get() = expenseCount > 0 || settlementCount > 0
    val hasOutstandingBalance: Boolean get() = kotlin.math.abs(netBalance) >= 0.01
}

data class TripInvitePreview(
    val token: String,
    val budgetId: String,
    val tripName: String,
    val tripDescription: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val memberCount: Int,
    val totalBudget: Double,
    val currencySymbol: String,
    val isAlreadyMember: Boolean,
    val isExpiredOrRevoked: Boolean
)

data class ExpenseSplit(
    val id: String,
    val groupExpenseId: String,
    val memberId: String,
    val memberName: String = "",
    val owedAmount: Double,
    val percentage: Double? = null,
    val isPayer: Boolean = false
)

data class GroupExpense(
    val id: String,
    val budgetId: String,
    val paidByMemberId: String,
    val paidByName: String,
    val categoryName: String,
    val description: String,
    val amount: Double,
    val date: LocalDate,
    val splitMethod: SplitMethod,
    val splits: List<ExpenseSplit> = emptyList(),
    val linkedTransactionId: String? = null,
    val scope: ExpenseScope = ExpenseScope.GROUP,
    val isLendBorrow: Boolean = false,
    val dueDate: LocalDate? = null
)

data class MemberBalance(
    val member: BudgetMember,
    val totalPaid: Double,
    val totalShare: Double,
    val settledReceived: Double,
    val settledPaid: Double,
    val netBalance: Double, // positive = others owe them, negative = they owe others
    val personalSpent: Double = 0.0,
    val sharedContribution: Double = 0.0
) {
    val actualTotalSpent: Double get() = personalSpent + totalShare
    val remainingPersonalBudget: Double get() = member.plannedBudget - actualTotalSpent
}

data class SettlementSuggestion(
    val id: String,
    val fromMember: BudgetMember,
    val toMember: BudgetMember,
    val amount: Double,
    val direction: SettlementDirection // relative to current user
)

data class SettlementRecord(
    val id: String,
    val budgetId: String,
    val fromMemberId: String,
    val fromMemberName: String,
    val toMemberId: String,
    val toMemberName: String,
    val amount: Double,
    val direction: SettlementDirection,
    val bankAccountId: String?,
    val date: LocalDate,
    val notes: String = "",
    val status: String = "CONFIRMED",
    val idempotencyKey: String = ""
)

data class RecurringTransaction(
    val id: String,
    val userId: String,
    val bankAccountId: String,
    val bankAccountName: String = "",
    val categoryId: String? = null,
    val type: TransactionType,
    val title: String,
    val amount: Double,
    val counterparty: String? = null,
    val notes: String = "",
    val frequency: RecurrenceFrequency,
    val intervalDays: Int? = null,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val nextOccurrence: LocalDate,
    val lastProcessedDate: LocalDate? = null,
    val status: RecurringStatus
)

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val type: String,
    val isRead: Boolean,
    val createdAt: String
)

data class CategoryBreakdown(
    val categoryName: String,
    val amount: Double,
    val percentage: Float,
    val colorHex: String? = null
)

data class LendCreditSummary(
    val totalLent: Double = 0.0,
    val totalOwe: Double = 0.0,
    val pendingRepaymentsAmount: Double = 0.0,
    val pendingRepaymentsCount: Int = 0,
    val outstandingCredit: Double = 0.0
) {
    val hasActiveItems: Boolean
        get() = totalLent > 0.004 || totalOwe > 0.004 || outstandingCredit > 0.004
    val lentRatio: Float
        get() {
            val total = totalLent + totalOwe
            return if (total > 0.004) (totalLent / total).toFloat().coerceIn(0f, 1f) else 0f
        }
}

data class UnifiedWalletSummary(
    val currentBalance: Double = 0.0,
    val openingBalance: Double = 0.0,
    val totalAdjustments: Double = 0.0,
    val adjustments: List<FinscheTransaction> = emptyList()
)

data class PersonDebtSummary(
    val budgetId: String,
    val personMember: BudgetMember,
    val currentUserMember: BudgetMember,
    val amount: Double,
    val direction: SettlementDirection // RECEIVE = they owe you, PAY = you owe them
)

enum class LendOweStatus(val label: String) {
    PENDING("Pending"),
    PARTIALLY_PAID("Partially Paid"),
    SETTLED("Settled")
}

enum class LendOweKind {
    DIRECT_LENT,
    DIRECT_OWE,
    SHARED_EXPENSE
}

data class ParticipantLedgerRow(
    val member: BudgetMember,
    val isCurrentUser: Boolean,
    val share: Double,
    val repaid: Double,
    val outstanding: Double
)

data class LendOweItem(
    val groupExpenseId: String,
    val budgetId: String,
    val kind: LendOweKind,
    val title: String,
    val categoryName: String,
    val counterpartySummary: String,
    val primaryPersonName: String,
    val date: LocalDate,
    val totalAmount: Double,
    val userShare: Double,
    val totalRepaid: Double,
    val outstandingAmount: Double,
    val status: LendOweStatus,
    val participants: List<ParticipantLedgerRow>,
    val repayments: List<SettlementRecord>,
    val linkedTransactionId: String?,
    val currentUserMember: BudgetMember,
    val counterpartyMember: BudgetMember? = null,
    val dueDate: LocalDate? = null
)

data class LendOweDashboard(
    val totalMoneyLent: Double = 0.0,
    val totalMoneyBorrowed: Double = 0.0,
    val willReceiveTotal: Double = 0.0,
    val willReceivePeopleCount: Int = 0,
    val needToPayTotal: Double = 0.0,
    val needToPayPeopleCount: Int = 0,
    val items: List<LendOweItem> = emptyList()
)

data class SplitExpenseShareItem(
    val groupExpenseId: String,
    val budgetId: String,
    val budgetName: String,
    val title: String,
    val categoryName: String,
    val date: LocalDate,
    val totalExpenseAmount: Double,
    val userShare: Double,
    val personShare: Double,
    val amountReceived: Double,
    val remainingAmount: Double,
    val status: LendOweStatus,
    val currentUserMember: BudgetMember,
    val friendMember: BudgetMember,
    val repayments: List<SettlementRecord> = emptyList(),
    val linkedTransactionId: String? = null
)

data class PersonSplitPendingSummary(
    val personName: String,
    val totalShare: Double,
    val totalReceived: Double,
    val totalPending: Double,
    val pendingExpenseCount: Int,
    val status: LendOweStatus,
    val expenses: List<SplitExpenseShareItem>
)

data class SplitInsightsDashboard(
    val totalGrossExpense: Double = 0.0,
    val totalUserShare: Double = 0.0,
    val totalFriendsShare: Double = 0.0,
    val totalReceived: Double = 0.0,
    val totalPending: Double = 0.0,
    val pendingPeopleCount: Int = 0,
    val pendingExpensesCount: Int = 0,
    val people: List<PersonSplitPendingSummary> = emptyList(),
    val items: List<SplitExpenseShareItem> = emptyList(),
    val userShareByGroupExpenseId: Map<String, Double> = emptyMap()
) {
    val hasAnySplits: Boolean get() = totalFriendsShare > 0.004 || items.isNotEmpty()
    val hasPending: Boolean get() = totalPending >= 0.01
    val collectionProgress: Float
        get() = if (totalFriendsShare > 0.004) (totalReceived / totalFriendsShare).toFloat().coerceIn(0f, 1f) else 0f
}

data class TrendPoint(
    val label: String,
    val income: Double = 0.0,
    val expense: Double = 0.0,
    val saving: Double = 0.0
)

data class FinancialObservation(
    val title: String,
    val detail: String,
    val isPositive: Boolean
)

data class AnalyticsSummary(
    val totalIncome: Double,
    val totalExpenses: Double,
    val totalSavings: Double,
    val netCashFlow: Double,
    val categoryBreakdowns: List<CategoryBreakdown>,
    val trendPoints: List<TrendPoint>,
    val budgetPerformances: List<Budget>,
    val observations: List<FinancialObservation>,
    val hasSufficientData: Boolean
)
