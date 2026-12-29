package com.finsche.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val phone: String = "",
    val avatarUrl: String? = null,
    val currencySymbol: String = "₹",
    val hideBalanceDefault: Boolean = true,
    val createdAt: String = ""
)

@Entity(
    tableName = "bank_accounts",
    indices = [Index("userId")]
)
data class BankAccountEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val bankName: String,
    val accountHolder: String,
    val accountType: String,
    val lastFourDigits: String,
    val openingBalance: Double,
    val currentBalance: Double,
    val isPrimary: Boolean,
    val isArchived: Boolean = false,
    val colorHex: String = "#25245F"
)

@Entity(
    tableName = "categories",
    indices = [Index("type"), Index("parentId")]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val userId: String? = null,
    val parentId: String? = null,
    val name: String,
    val type: String,
    val iconName: String,
    val colorHex: String,
    val isSystem: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "transactions",
    indices = [
        Index("userId"),
        Index("bankAccountId"),
        Index("budgetId"),
        Index("txDate"),
        Index(value = ["recurringId", "txDate"], unique = true)
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val bankAccountId: String,
    val categoryId: String? = null,
    val categoryName: String,
    val subcategoryName: String? = null,
    val transactionType: String,
    val title: String,
    val amount: Double,
    val counterparty: String? = null,
    val notes: String = "",
    val txDate: String, // ISO yyyy-MM-dd
    val isCreditDebt: Boolean = false,
    val budgetId: String? = null,
    val groupExpenseId: String? = null,
    val recurringId: String? = null,
    val transferId: String? = null,
    val settlementId: String? = null,
    val idempotencyKey: String? = null,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "savings",
    indices = [Index("userId"), Index("savingDate")]
)
data class SavingEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val bankAccountId: String,
    val categoryId: String? = null,
    val categoryName: String,
    val amount: Double,
    val savingDate: String,
    val notes: String = "",
    val isRecurring: Boolean = false,
    val recurringId: String? = null,
    val transactionId: String? = null
)

@Entity(
    tableName = "transfers",
    indices = [Index("userId")]
)
data class TransferEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val sourceAccountId: String,
    val destinationAccountId: String,
    val amount: Double,
    val transferDate: String,
    val notes: String = "",
    val outTransactionId: String? = null,
    val inTransactionId: String? = null
)

@Entity(
    tableName = "budgets",
    indices = [Index("ownerId")]
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val name: String,
    val description: String = "",
    val budgetType: String,
    val totalAllocated: Double,
    val startDate: String,
    val endDate: String,
    val isShared: Boolean = false,
    val categoryNamesCsv: String = "",
    val isArchived: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val period: String = "MONTHLY",
    val repeatEnabled: Boolean = true,
    val personalAllocated: Double = 0.0,
    val currencySymbol: String = "₹",
    val eventCategory: String = ""
)

@Entity(
    tableName = "budget_members",
    indices = [Index("budgetId")]
)
data class BudgetMemberEntity(
    @PrimaryKey val id: String,
    val budgetId: String,
    val userId: String? = null,
    val displayName: String,
    val email: String? = null,
    val phone: String? = null,
    val role: String = "MEMBER",
    val isExternal: Boolean = false,
    val isCurrentUser: Boolean = false,
    val plannedBudget: Double = 0.0
)

@Entity(
    tableName = "group_expenses",
    indices = [Index("budgetId"), Index("expenseDate")]
)
data class GroupExpenseEntity(
    @PrimaryKey val id: String,
    val budgetId: String,
    val paidByMemberId: String,
    val paidByName: String,
    val categoryName: String,
    val description: String,
    val amount: Double,
    val expenseDate: String,
    val splitMethod: String,
    val linkedTransactionId: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val expenseScope: String = "GROUP",
    val isLendBorrow: Boolean = false,
    val dueDate: String? = null
)

@Entity(
    tableName = "expense_splits",
    indices = [Index("groupExpenseId"), Index("memberId")]
)
data class ExpenseSplitEntity(
    @PrimaryKey val id: String,
    val groupExpenseId: String,
    val memberId: String,
    val memberName: String,
    val owedAmount: Double,
    val percentage: Double? = null,
    val isPayer: Boolean = false
)

@Entity(
    tableName = "settlements",
    indices = [
        Index("budgetId"),
        Index(value = ["idempotencyKey"], unique = true)
    ]
)
data class SettlementEntity(
    @PrimaryKey val id: String,
    val budgetId: String,
    val fromMemberId: String,
    val fromMemberName: String,
    val toMemberId: String,
    val toMemberName: String,
    val amount: Double,
    val direction: String,
    val bankAccountId: String? = null,
    val linkedTransactionId: String? = null,
    val settlementDate: String,
    val notes: String = "",
    val status: String = "CONFIRMED",
    val idempotencyKey: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recurring_transactions",
    indices = [Index("userId"), Index("status")]
)
data class RecurringTransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val bankAccountId: String,
    val categoryId: String? = null,
    val transactionType: String,
    val title: String,
    val amount: Double,
    val counterparty: String? = null,
    val notes: String = "",
    val frequency: String,
    val intervalDays: Int? = null,
    val startDate: String,
    val endDate: String? = null,
    val nextOccurrence: String,
    val lastProcessedDate: String? = null,
    val status: String = "ACTIVE"
)

@Entity(
    tableName = "group_invitations",
    indices = [
        Index("budgetId"),
        Index(value = ["token"], unique = true)
    ]
)
data class GroupInvitationEntity(
    @PrimaryKey val id: String,
    val budgetId: String,
    val token: String,
    val createdByUserId: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val expiresAtMs: Long,
    val isRevoked: Boolean = false,
    val acceptedCount: Int = 0
)

@Entity(
    tableName = "notifications",
    indices = [Index("userId")]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val message: String,
    val notificationType: String,
    val isRead: Boolean = false,
    val createdAt: String
)
