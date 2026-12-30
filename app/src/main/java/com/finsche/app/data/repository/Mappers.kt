package com.finsche.app.data.repository

import com.finsche.app.core.util.DateUtils
import com.finsche.app.data.local.BankAccountEntity
import com.finsche.app.data.local.BudgetEntity
import com.finsche.app.data.local.BudgetMemberEntity
import com.finsche.app.data.local.CategoryEntity
import com.finsche.app.data.local.ExpenseSplitEntity
import com.finsche.app.data.local.GroupExpenseEntity
import com.finsche.app.data.local.GroupInvitationEntity
import com.finsche.app.data.local.NotificationEntity
import com.finsche.app.data.local.ProfileEntity
import com.finsche.app.data.local.RecurringTransactionEntity
import com.finsche.app.data.local.SavingEntity
import com.finsche.app.data.local.SettlementEntity
import com.finsche.app.data.local.TransactionEntity
import com.finsche.app.data.local.TransferEntity
import com.finsche.app.domain.model.AccountType
import com.finsche.app.domain.model.AppNotification
import com.finsche.app.domain.model.BankAccount
import com.finsche.app.domain.model.Budget
import com.finsche.app.domain.model.BudgetMember
import com.finsche.app.domain.model.BudgetPeriod
import com.finsche.app.domain.model.BudgetType
import com.finsche.app.domain.model.Category
import com.finsche.app.domain.model.CategoryType
import com.finsche.app.domain.model.ExpenseScope
import com.finsche.app.domain.model.ExpenseSplit
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.GroupExpense
import com.finsche.app.domain.model.GroupInvitation
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.domain.model.RecurringStatus
import com.finsche.app.domain.model.RecurringTransaction
import com.finsche.app.domain.model.SavingRecord
import com.finsche.app.domain.model.SettlementDirection
import com.finsche.app.domain.model.SettlementRecord
import com.finsche.app.domain.model.SplitMethod
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.domain.model.TransferRecord
import com.finsche.app.domain.model.UserProfile

fun ProfileEntity.toDomain() = UserProfile(
    id = id,
    fullName = fullName,
    email = email,
    phone = phone,
    avatarUrl = avatarUrl,
    currencySymbol = currencySymbol,
    hideBalanceDefault = hideBalanceDefault,
    createdAt = createdAt
)

fun BankAccountEntity.toDomain() = BankAccount(
    id = id,
    userId = userId,
    bankName = bankName,
    accountHolder = accountHolder,
    accountType = runCatching { AccountType.valueOf(accountType) }.getOrDefault(AccountType.SAVINGS),
    lastFourDigits = lastFourDigits,
    openingBalance = openingBalance,
    currentBalance = currentBalance,
    isPrimary = isPrimary,
    colorHex = colorHex
)

fun CategoryEntity.toDomain() = Category(
    id = id,
    userId = userId,
    parentId = parentId,
    name = name,
    type = runCatching { CategoryType.valueOf(type) }.getOrDefault(CategoryType.EXPENSE),
    iconName = iconName,
    colorHex = colorHex,
    isSystem = isSystem,
    sortOrder = sortOrder
)

fun TransactionEntity.toDomain(accountNames: Map<String, String>) = FinscheTransaction(
    id = id,
    userId = userId,
    bankAccountId = bankAccountId,
    bankAccountName = accountNames[bankAccountId] ?: "Bank Account",
    categoryId = categoryId,
    categoryName = categoryName,
    subcategoryName = subcategoryName,
    type = runCatching { TransactionType.valueOf(transactionType) }.getOrDefault(TransactionType.EXPENSE),
    title = title,
    amount = amount,
    counterparty = counterparty,
    notes = notes,
    date = DateUtils.fromIso(txDate),
    isCreditDebt = isCreditDebt,
    budgetId = budgetId,
    groupExpenseId = groupExpenseId,
    recurringId = recurringId,
    transferId = transferId,
    settlementId = settlementId
)

fun SavingEntity.toDomain() = SavingRecord(
    id = id,
    userId = userId,
    bankAccountId = bankAccountId,
    categoryId = categoryId,
    categoryName = categoryName,
    amount = amount,
    date = DateUtils.fromIso(savingDate),
    notes = notes,
    isRecurring = isRecurring,
    recurringId = recurringId,
    transactionId = transactionId
)

fun TransferEntity.toDomain() = TransferRecord(
    id = id,
    userId = userId,
    sourceAccountId = sourceAccountId,
    destinationAccountId = destinationAccountId,
    amount = amount,
    date = DateUtils.fromIso(transferDate),
    notes = notes
)

fun BudgetEntity.toDomain(
    spent: Double,
    memberCount: Int,
    myPersonalSpent: Double = 0.0,
    sharedGroupSpent: Double = 0.0
) = Budget(
    id = id,
    ownerId = ownerId,
    name = name,
    description = description,
    type = runCatching { BudgetType.valueOf(budgetType) }.getOrDefault(BudgetType.PERSONAL),
    totalAllocated = totalAllocated,
    startDate = DateUtils.fromIso(startDate),
    endDate = DateUtils.fromIso(endDate),
    isShared = isShared,
    totalSpent = spent,
    memberCount = memberCount,
    categoryNames = categoryNamesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    isArchived = isArchived,
    period = runCatching { BudgetPeriod.valueOf(period) }.getOrDefault(BudgetPeriod.MONTHLY),
    repeatEnabled = repeatEnabled,
    personalAllocated = personalAllocated,
    currencySymbol = currencySymbol.ifBlank { "₹" },
    eventCategory = eventCategory,
    myPersonalSpent = myPersonalSpent,
    sharedGroupSpent = sharedGroupSpent
)

fun BudgetMemberEntity.toDomain() = BudgetMember(
    id = id,
    budgetId = budgetId,
    userId = userId,
    displayName = displayName,
    email = email,
    phone = phone,
    role = role,
    isExternal = isExternal,
    isCurrentUser = isCurrentUser,
    plannedBudget = plannedBudget
)

fun ExpenseSplitEntity.toDomain() = ExpenseSplit(
    id = id,
    groupExpenseId = groupExpenseId,
    memberId = memberId,
    memberName = memberName,
    owedAmount = owedAmount,
    percentage = percentage,
    isPayer = isPayer
)

fun GroupExpenseEntity.toDomain(splits: List<ExpenseSplit>) = GroupExpense(
    id = id,
    budgetId = budgetId,
    paidByMemberId = paidByMemberId,
    paidByName = paidByName,
    categoryName = categoryName,
    description = description,
    amount = amount,
    date = DateUtils.fromIso(expenseDate),
    splitMethod = runCatching { SplitMethod.valueOf(splitMethod) }.getOrDefault(SplitMethod.EQUAL_SELECTED),
    splits = splits,
    linkedTransactionId = linkedTransactionId,
    scope = runCatching { ExpenseScope.valueOf(expenseScope) }.getOrDefault(ExpenseScope.GROUP),
    isLendBorrow = isLendBorrow,
    dueDate = dueDate?.takeIf { it.isNotBlank() }?.let { runCatching { DateUtils.fromIso(it) }.getOrNull() }
)

fun SettlementEntity.toDomain() = SettlementRecord(
    id = id,
    budgetId = budgetId,
    fromMemberId = fromMemberId,
    fromMemberName = fromMemberName,
    toMemberId = toMemberId,
    toMemberName = toMemberName,
    amount = amount,
    direction = runCatching { SettlementDirection.valueOf(direction) }.getOrDefault(SettlementDirection.PAY),
    bankAccountId = bankAccountId,
    date = DateUtils.fromIso(settlementDate),
    notes = notes,
    status = status,
    idempotencyKey = idempotencyKey
)

fun RecurringTransactionEntity.toDomain(accountNames: Map<String, String>) = RecurringTransaction(
    id = id,
    userId = userId,
    bankAccountId = bankAccountId,
    bankAccountName = accountNames[bankAccountId] ?: "Bank Account",
    categoryId = categoryId,
    type = runCatching { TransactionType.valueOf(transactionType) }.getOrDefault(TransactionType.EXPENSE),
    title = title,
    amount = amount,
    counterparty = counterparty,
    notes = notes,
    frequency = runCatching { RecurrenceFrequency.valueOf(frequency) }.getOrDefault(RecurrenceFrequency.MONTHLY),
    intervalDays = intervalDays,
    startDate = DateUtils.fromIso(startDate),
    endDate = endDate?.let { DateUtils.fromIso(it) },
    nextOccurrence = DateUtils.fromIso(nextOccurrence),
    lastProcessedDate = lastProcessedDate?.let { DateUtils.fromIso(it) },
    status = runCatching { RecurringStatus.valueOf(status) }.getOrDefault(RecurringStatus.ACTIVE)
)

fun NotificationEntity.toDomain() = AppNotification(
    id = id,
    title = title,
    message = message,
    type = notificationType,
    isRead = isRead,
    createdAt = createdAt
)

fun GroupInvitationEntity.toDomain() = GroupInvitation(
    id = id,
    budgetId = budgetId,
    token = token,
    createdByUserId = createdByUserId,
    createdAtMs = createdAtMs,
    expiresAtMs = expiresAtMs,
    isRevoked = isRevoked,
    acceptedCount = acceptedCount
)
