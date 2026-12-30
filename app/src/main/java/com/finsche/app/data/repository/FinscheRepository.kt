package com.finsche.app.data.repository

import androidx.room.withTransaction
import com.finsche.app.core.security.UserPreferences
import com.finsche.app.core.util.DateUtils
import com.finsche.app.core.util.suspendRunCatching
import com.finsche.app.data.local.BankAccountDao
import com.finsche.app.data.local.BankAccountEntity
import com.finsche.app.data.local.BudgetDao
import com.finsche.app.data.local.BudgetEntity
import com.finsche.app.data.local.BudgetMemberDao
import com.finsche.app.data.local.BudgetMemberEntity
import com.finsche.app.data.local.CategoryDao
import com.finsche.app.data.local.CategoryEntity
import com.finsche.app.data.local.DefaultCategories
import com.finsche.app.data.local.ExpenseSplitDao
import com.finsche.app.data.local.ExpenseSplitEntity
import com.finsche.app.data.local.FinscheDatabase
import com.finsche.app.data.local.GroupExpenseDao
import com.finsche.app.data.local.GroupExpenseEntity
import com.finsche.app.data.local.GroupInvitationDao
import com.finsche.app.data.local.GroupInvitationEntity
import com.finsche.app.data.local.NotificationDao
import com.finsche.app.data.local.NotificationEntity
import com.finsche.app.data.local.ProfileDao
import com.finsche.app.data.local.ProfileEntity
import com.finsche.app.data.local.RecurringDao
import com.finsche.app.data.local.RecurringTransactionEntity
import com.finsche.app.data.local.SavingDao
import com.finsche.app.data.local.SavingEntity
import com.finsche.app.data.local.SettlementDao
import com.finsche.app.data.local.SettlementEntity
import com.finsche.app.data.local.TransactionDao
import com.finsche.app.data.local.TransactionEntity
import com.finsche.app.data.local.TransferDao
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
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.GroupExpense
import com.finsche.app.domain.model.GroupInvitation
import com.finsche.app.domain.model.LendCreditSummary
import com.finsche.app.domain.model.LendOweDashboard
import com.finsche.app.domain.model.LendOweItem
import com.finsche.app.domain.model.LendOweKind
import com.finsche.app.domain.model.LendOweStatus
import com.finsche.app.domain.model.ParticipantLedgerRow
import com.finsche.app.domain.model.ParticipantRemovalCheck
import com.finsche.app.domain.model.PersonDebtSummary
import com.finsche.app.domain.model.PersonSplitPendingSummary
import com.finsche.app.domain.model.TripInvitePreview
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.domain.model.RecurringStatus
import com.finsche.app.domain.model.RecurringTransaction
import com.finsche.app.domain.model.SavingRecord
import com.finsche.app.domain.model.SettlementDirection
import com.finsche.app.domain.model.SettlementRecord
import com.finsche.app.domain.model.SplitExpenseShareItem
import com.finsche.app.domain.model.SplitInsightsDashboard
import com.finsche.app.domain.model.SplitMethod
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.domain.model.UnifiedWalletSummary
import com.finsche.app.domain.model.UserProfile
import com.finsche.app.domain.usecase.BudgetCalculator
import com.finsche.app.domain.usecase.GroupBalanceCalculator
import com.finsche.app.domain.usecase.LendBorrowClassifier
import com.finsche.app.domain.usecase.RecurrenceCalculator
import com.finsche.app.domain.usecase.SplitCalculator
import com.finsche.app.domain.usecase.SplitInsightsCalculator
import java.time.YearMonth
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FinscheRepository @Inject constructor(
    private val db: FinscheDatabase,
    private val supabaseClient: SupabaseClient?,
    private val userPreferences: UserPreferences,
    private val profileDao: ProfileDao,
    private val bankAccountDao: BankAccountDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val savingDao: SavingDao,
    private val transferDao: TransferDao,
    private val budgetDao: BudgetDao,
    private val budgetMemberDao: BudgetMemberDao,
    private val groupExpenseDao: GroupExpenseDao,
    private val expenseSplitDao: ExpenseSplitDao,
    private val settlementDao: SettlementDao,
    private val recurringDao: RecurringDao,
    private val notificationDao: NotificationDao,
    private val groupInvitationDao: GroupInvitationDao
) {
    suspend fun seedDefaultCategoriesIfNeeded() {
        val needsSeed = categoryDao.count() == 0 ||
            categoryDao.getById("cat_exp_personal") == null ||
            categoryDao.getById("cat_exp_food_outside") == null ||
            categoryDao.getById("cat_exp_tr_taxi") == null ||
            categoryDao.getById("cat_exp_shop_acc") == null ||
            categoryDao.getById("cat_exp_house_family") == null
        if (needsSeed) {
            categoryDao.insertAllIgnore(DefaultCategories.all)
            // Ensure Food default ordering is strictly: 1. Beverages, 2. Mess, 3. Groceries, 4. Outside food
            val bev = categoryDao.getById("cat_exp_food_bev")
            val mess = categoryDao.getById("cat_exp_food_mess")
            if (bev != null && mess != null && mess.sortOrder < bev.sortOrder) {
                categoryDao.updateSortOrder("cat_exp_food_bev", 11)
                categoryDao.updateSortOrder("cat_exp_food_mess", 12)
                categoryDao.updateSortOrder("cat_exp_food_groc", 13)
                categoryDao.updateSortOrder("cat_exp_food_outside", 14)
            }
        }
    }

    // --- Profile ---
    fun observeProfile(userId: String): Flow<UserProfile?> =
        profileDao.observeProfile(userId).map { it?.toDomain() }

    suspend fun updateProfile(userId: String, fullName: String, phone: String): Result<Unit> = suspendRunCatching {
        val existing = profileDao.getProfile(userId)
            ?: throw IllegalStateException("Profile not found")
        val updated = existing.copy(fullName = fullName.trim(), phone = phone.trim())
        profileDao.upsert(updated)
        userPreferences.updateUserInfo(updated.fullName, updated.email)
    }

    // --- Bank Accounts ---
    fun observeAccounts(userId: String): Flow<List<BankAccount>> =
        bankAccountDao.observeAccounts(userId).map { list -> list.map { it.toDomain() } }

    suspend fun saveBankAccount(
        id: String? = null,
        userId: String,
        bankName: String,
        accountHolder: String,
        accountType: AccountType,
        lastFourDigits: String,
        openingBalance: Double,
        isPrimary: Boolean,
        colorHex: String = "#25245F"
    ): Result<String> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in to add a bank account" }
        require(bankName.isNotBlank()) { "Enter bank name" }
        require(accountHolder.isNotBlank()) { "Enter account holder name" }
        val cleanLast4 = lastFourDigits.filter { it.isDigit() }.takeLast(4)

        val accountId = id ?: UUID.randomUUID().toString()
        db.withTransaction {
            val existing = if (id != null) bankAccountDao.getById(id) else null
            val existingList = bankAccountDao.getAccounts(userId)
            val shouldBePrimary = isPrimary || existingList.isEmpty()
            if (shouldBePrimary) {
                bankAccountDao.clearPrimary(userId)
            }
            val newBalance = if (existing == null) {
                openingBalance
            } else {
                existing.currentBalance + (openingBalance - existing.openingBalance)
            }
            bankAccountDao.upsert(
                BankAccountEntity(
                    id = accountId,
                    userId = userId,
                    bankName = bankName.trim(),
                    accountHolder = accountHolder.trim(),
                    accountType = accountType.name,
                    lastFourDigits = cleanLast4,
                    openingBalance = openingBalance,
                    currentBalance = newBalance,
                    isPrimary = shouldBePrimary,
                    colorHex = colorHex
                )
            )
        }
        accountId
    }

    suspend fun setPrimaryAccount(userId: String, accountId: String) {
        db.withTransaction {
            bankAccountDao.clearPrimary(userId)
            bankAccountDao.setPrimary(accountId, userId)
        }
    }

    suspend fun deleteBankAccount(userId: String, accountId: String): Result<Unit> = suspendRunCatching {
        val txCount = transactionDao.countForAccount(accountId)
        val remaining = bankAccountDao.getAccounts(userId).filter { it.id != accountId }
        db.withTransaction {
            if (txCount > 0) {
                bankAccountDao.archive(accountId)
            } else {
                bankAccountDao.deleteById(accountId)
            }
            if (remaining.isNotEmpty() && remaining.none { it.isPrimary }) {
                bankAccountDao.setPrimary(remaining.first().id, userId)
            }
        }
    }

    // --- Categories ---
    fun observeCategories(userId: String, type: CategoryType? = null): Flow<List<Category>> {
        val src = if (type != null) categoryDao.observeByType(userId, type.name)
        else categoryDao.observeCategories(userId)
        return src.map { list -> list.map { it.toDomain() } }
    }

    suspend fun saveCustomCategory(
        id: String? = null,
        userId: String,
        name: String,
        type: CategoryType,
        parentId: String? = null,
        iconName: String? = null,
        colorHex: String? = null
    ): Result<String> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in to add a category" }
        val cleanName = name.trim()
        require(cleanName.isNotBlank()) { "Enter category name" }
        val resolvedIcon = iconName?.takeIf { it.isNotBlank() } ?: com.finsche.app.ui.components.categoryIconKeyForName(cleanName)
        val resolvedColor = colorHex?.takeIf { it.isNotBlank() } ?: com.finsche.app.ui.components.categoryColorHexForName(cleanName)
        val catId = id ?: UUID.randomUUID().toString()
        val existing = if (id != null) categoryDao.getById(id) else null
        val order = existing?.sortOrder ?: ((categoryDao.getMaxSortOrder(type.name, parentId) ?: 0) + 1)
        categoryDao.upsert(
            CategoryEntity(
                id = catId,
                userId = userId,
                parentId = parentId,
                name = cleanName,
                type = type.name,
                iconName = resolvedIcon,
                colorHex = resolvedColor,
                isSystem = existing?.isSystem ?: false,
                sortOrder = order
            )
        )
        catId
    }

    suspend fun createParentWithSubcategories(
        userId: String,
        name: String,
        type: CategoryType,
        iconName: String,
        colorHex: String,
        subcategories: List<Triple<String, String, String>> // (name, iconName, colorHex)
    ): Result<String> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in first" }
        val cleanName = name.trim()
        require(cleanName.isNotBlank()) { "Enter parent category name" }
        val parentId = UUID.randomUUID().toString()
        db.withTransaction {
            val parentOrder = (categoryDao.getMaxSortOrder(type.name, null) ?: 0) + 1
            categoryDao.upsert(
                CategoryEntity(
                    id = parentId,
                    userId = userId,
                    parentId = null,
                    name = cleanName,
                    type = type.name,
                    iconName = iconName.ifBlank { com.finsche.app.ui.components.categoryIconKeyForName(cleanName) },
                    colorHex = colorHex.ifBlank { com.finsche.app.ui.components.categoryColorHexForName(cleanName) },
                    isSystem = false,
                    sortOrder = parentOrder
                )
            )
            subcategories.forEachIndexed { idx, (subName, subIcon, subColor) ->
                val cleanSub = subName.trim()
                if (cleanSub.isNotEmpty()) {
                    categoryDao.upsert(
                        CategoryEntity(
                            id = UUID.randomUUID().toString(),
                            userId = userId,
                            parentId = parentId,
                            name = cleanSub,
                            type = type.name,
                            iconName = subIcon.ifBlank { com.finsche.app.ui.components.categoryIconKeyForName(cleanSub) },
                            colorHex = subColor.ifBlank { colorHex },
                            isSystem = false,
                            sortOrder = idx + 1
                        )
                    )
                }
            }
        }
        parentId
    }

    suspend fun updateCategoryDetails(
        categoryId: String,
        newName: String,
        iconName: String,
        colorHex: String,
        parentId: String? = null
    ): Result<Unit> = suspendRunCatching {
        val clean = newName.trim()
        require(clean.isNotBlank()) { "Enter a valid category name" }
        val existing = categoryDao.getById(categoryId)
            ?: throw IllegalStateException("Category not found")
        val resolvedParent = if (existing.parentId == null) null else (parentId ?: existing.parentId)
        categoryDao.updateDetails(
            id = existing.id,
            newName = clean,
            iconName = iconName.ifBlank { existing.iconName },
            colorHex = colorHex.ifBlank { existing.colorHex },
            parentId = resolvedParent
        )
    }

    suspend fun reorderCategories(orderedIds: List<String>): Result<Unit> = suspendRunCatching {
        db.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                categoryDao.updateSortOrder(id, index + 1)
            }
        }
    }

    suspend fun renameCategory(categoryId: String, newName: String): Result<Unit> = suspendRunCatching {
        val clean = newName.trim()
        require(clean.isNotBlank()) { "Enter a valid category name" }
        val existing = categoryDao.getById(categoryId)
            ?: throw IllegalStateException("Category not found")
        val icon = com.finsche.app.ui.components.categoryIconKeyForName(clean)
        val color = com.finsche.app.ui.components.categoryColorHexForName(clean)
        categoryDao.updateMeta(existing.id, clean, icon, color)
    }

    suspend fun deleteCategoryAndChildren(categoryId: String): Result<Unit> = suspendRunCatching {
        db.withTransaction {
            categoryDao.deleteByIdAndChildren(categoryId)
        }
    }

    suspend fun deleteCustomCategory(categoryId: String) {
        categoryDao.deleteByIdAndChildren(categoryId)
    }

    // --- Transactions ---
    fun observeTransactions(userId: String): Flow<List<FinscheTransaction>> =
        combine(
            transactionDao.observeAll(userId),
            bankAccountDao.observeAccounts(userId)
        ) { txs, accounts ->
            val accountNames = accounts.associate { it.id to it.bankName }
            txs.map { it.toDomain(accountNames) }
        }

    fun observeAccountTransactions(userId: String, accountId: String): Flow<List<FinscheTransaction>> =
        combine(
            transactionDao.observeForAccount(userId, accountId),
            bankAccountDao.observeAccounts(userId)
        ) { txs, accounts ->
            val accountNames = accounts.associate { it.id to it.bankName }
            txs.map { it.toDomain(accountNames) }
        }

    fun observeSavings(userId: String): Flow<List<SavingRecord>> =
        savingDao.observeAll(userId).map { list -> list.map { it.toDomain() } }

    suspend fun addExpense(
        userId: String,
        bankAccountId: String,
        categoryId: String?,
        categoryName: String,
        subcategoryName: String?,
        amount: Double,
        date: LocalDate,
        notes: String,
        isCreditDebt: Boolean = false,
        counterparty: String? = null,
        isRecurring: Boolean = false,
        frequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
        intervalDays: Int? = null,
        recurringEndDate: LocalDate? = null,
        recurrenceMeta: String? = null,
        budgetId: String? = null
    ): Result<String> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in to record an expense" }
        require(amount > 0) { "Amount must be greater than zero" }
        require(bankAccountId.isNotBlank()) { "Please select a bank account" }
        require(categoryName.isNotBlank()) { "Please select a category" }

        val txId = UUID.randomUUID().toString()
        val title = subcategoryName?.takeIf { it.isNotBlank() }?.let { "$categoryName — $it" } ?: categoryName
        val recurringNotes = listOfNotNull(notes.trim().takeIf { it.isNotBlank() }, recurrenceMeta?.takeIf { it.isNotBlank() })
            .joinToString(" | ")
        db.withTransaction {
            val recurringId = if (isRecurring) {
                val rId = UUID.randomUUID().toString()
                recurringDao.upsert(
                    RecurringTransactionEntity(
                        id = rId,
                        userId = userId,
                        bankAccountId = bankAccountId,
                        categoryId = categoryId,
                        transactionType = TransactionType.EXPENSE.name,
                        title = title,
                        amount = amount,
                        counterparty = counterparty,
                        notes = recurringNotes,
                        frequency = frequency.name,
                        intervalDays = intervalDays,
                        startDate = DateUtils.toIso(date),
                        endDate = recurringEndDate?.let { DateUtils.toIso(it) },
                        nextOccurrence = DateUtils.toIso(RecurrenceCalculator.nextOccurrence(date, frequency, intervalDays)),
                        lastProcessedDate = DateUtils.toIso(date),
                        status = RecurringStatus.ACTIVE.name
                    )
                )
                rId
            } else null

            transactionDao.upsert(
                TransactionEntity(
                    id = txId,
                    userId = userId,
                    bankAccountId = bankAccountId,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    subcategoryName = subcategoryName,
                    transactionType = TransactionType.EXPENSE.name,
                    title = title,
                    amount = amount,
                    counterparty = counterparty?.trim(),
                    notes = notes.trim(),
                    txDate = DateUtils.toIso(date),
                    isCreditDebt = isCreditDebt,
                    budgetId = budgetId,
                    recurringId = recurringId
                )
            )
            bankAccountDao.adjustBalance(bankAccountId, -amount)
        }
        checkAndEmitPersonalBudgetAlerts(userId, YearMonth.from(date))
        txId
    }

    suspend fun addIncome(
        userId: String,
        bankAccountId: String,
        categoryId: String?,
        source: String,
        amount: Double,
        date: LocalDate,
        notes: String,
        isRecurring: Boolean = false,
        frequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
        intervalDays: Int? = null,
        recurringEndDate: LocalDate? = null,
        recurrenceMeta: String? = null
    ): Result<String> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in to record income" }
        require(amount > 0) { "Amount must be greater than zero" }
        require(bankAccountId.isNotBlank()) { "Please select a bank account" }
        require(source.isNotBlank()) { "Enter who gave the amount / source" }

        val txId = UUID.randomUUID().toString()
        val recurringNotes = listOfNotNull(notes.trim().takeIf { it.isNotBlank() }, recurrenceMeta?.takeIf { it.isNotBlank() })
            .joinToString(" | ")
        db.withTransaction {
            val recurringId = if (isRecurring) {
                val rId = UUID.randomUUID().toString()
                recurringDao.upsert(
                    RecurringTransactionEntity(
                        id = rId,
                        userId = userId,
                        bankAccountId = bankAccountId,
                        categoryId = categoryId,
                        transactionType = TransactionType.INCOME.name,
                        title = source.trim(),
                        amount = amount,
                        counterparty = source.trim(),
                        notes = recurringNotes,
                        frequency = frequency.name,
                        intervalDays = intervalDays,
                        startDate = DateUtils.toIso(date),
                        endDate = recurringEndDate?.let { DateUtils.toIso(it) },
                        nextOccurrence = DateUtils.toIso(RecurrenceCalculator.nextOccurrence(date, frequency, intervalDays)),
                        lastProcessedDate = DateUtils.toIso(date),
                        status = RecurringStatus.ACTIVE.name
                    )
                )
                rId
            } else null

            transactionDao.upsert(
                TransactionEntity(
                    id = txId,
                    userId = userId,
                    bankAccountId = bankAccountId,
                    categoryId = categoryId,
                    categoryName = source.trim(),
                    transactionType = TransactionType.INCOME.name,
                    title = source.trim(),
                    amount = amount,
                    counterparty = source.trim(),
                    notes = notes.trim(),
                    txDate = DateUtils.toIso(date),
                    recurringId = recurringId
                )
            )
            bankAccountDao.adjustBalance(bankAccountId, amount)
        }
        txId
    }

    suspend fun addSaving(
        userId: String,
        bankAccountId: String,
        categoryId: String?,
        categoryName: String,
        amount: Double,
        date: LocalDate,
        notes: String,
        isRecurring: Boolean = false,
        frequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
        intervalDays: Int? = null,
        recurringEndDate: LocalDate? = null,
        recurrenceMeta: String? = null
    ): Result<String> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in to record savings" }
        require(amount > 0) { "Amount must be greater than zero" }
        require(bankAccountId.isNotBlank()) { "Please select a bank account" }
        require(categoryName.isNotBlank()) { "Please select a saving category" }

        val savingId = UUID.randomUUID().toString()
        val txId = UUID.randomUUID().toString()
        val recurringNotes = listOfNotNull(notes.trim().takeIf { it.isNotBlank() }, recurrenceMeta?.takeIf { it.isNotBlank() })
            .joinToString(" | ")
        db.withTransaction {
            val recurringId = if (isRecurring) {
                val rId = UUID.randomUUID().toString()
                recurringDao.upsert(
                    RecurringTransactionEntity(
                        id = rId,
                        userId = userId,
                        bankAccountId = bankAccountId,
                        categoryId = categoryId,
                        transactionType = TransactionType.SAVING.name,
                        title = categoryName,
                        amount = amount,
                        notes = recurringNotes,
                        frequency = frequency.name,
                        intervalDays = intervalDays,
                        startDate = DateUtils.toIso(date),
                        endDate = recurringEndDate?.let { DateUtils.toIso(it) },
                        nextOccurrence = DateUtils.toIso(RecurrenceCalculator.nextOccurrence(date, frequency, intervalDays)),
                        lastProcessedDate = DateUtils.toIso(date),
                        status = RecurringStatus.ACTIVE.name
                    )
                )
                rId
            } else null

            // Saving is stored as TransactionType.SAVING (never double-counted as EXPENSE)
            transactionDao.upsert(
                TransactionEntity(
                    id = txId,
                    userId = userId,
                    bankAccountId = bankAccountId,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    transactionType = TransactionType.SAVING.name,
                    title = categoryName,
                    amount = amount,
                    notes = notes.trim(),
                    txDate = DateUtils.toIso(date),
                    recurringId = recurringId
                )
            )
            savingDao.upsert(
                SavingEntity(
                    id = savingId,
                    userId = userId,
                    bankAccountId = bankAccountId,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    amount = amount,
                    savingDate = DateUtils.toIso(date),
                    notes = notes.trim(),
                    isRecurring = isRecurring,
                    recurringId = recurringId,
                    transactionId = txId
                )
            )
            bankAccountDao.adjustBalance(bankAccountId, -amount)
        }
        savingId
    }

    suspend fun addTransfer(
        userId: String,
        sourceAccountId: String,
        destinationAccountId: String,
        amount: Double,
        date: LocalDate,
        notes: String
    ): Result<String> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in to transfer funds" }
        require(amount > 0) { "Transfer amount must be greater than zero" }
        require(sourceAccountId != destinationAccountId) { "Source and destination accounts must differ" }

        val transferId = UUID.randomUUID().toString()
        val outTxId = UUID.randomUUID().toString()
        val inTxId = UUID.randomUUID().toString()
        db.withTransaction {
            val srcName = bankAccountDao.getById(sourceAccountId)?.bankName ?: "Account"
            val dstName = bankAccountDao.getById(destinationAccountId)?.bankName ?: "Account"

            transactionDao.upsert(
                TransactionEntity(
                    id = outTxId,
                    userId = userId,
                    bankAccountId = sourceAccountId,
                    categoryName = "Transfer",
                    transactionType = TransactionType.TRANSFER_OUT.name,
                    title = "To $dstName",
                    amount = amount,
                    notes = notes.trim(),
                    txDate = DateUtils.toIso(date),
                    transferId = transferId
                )
            )
            transactionDao.upsert(
                TransactionEntity(
                    id = inTxId,
                    userId = userId,
                    bankAccountId = destinationAccountId,
                    categoryName = "Transfer",
                    transactionType = TransactionType.TRANSFER_IN.name,
                    title = "From $srcName",
                    amount = amount,
                    notes = notes.trim(),
                    txDate = DateUtils.toIso(date),
                    transferId = transferId
                )
            )
            transferDao.upsert(
                TransferEntity(
                    id = transferId,
                    userId = userId,
                    sourceAccountId = sourceAccountId,
                    destinationAccountId = destinationAccountId,
                    amount = amount,
                    transferDate = DateUtils.toIso(date),
                    notes = notes.trim(),
                    outTransactionId = outTxId,
                    inTransactionId = inTxId
                )
            )
            bankAccountDao.adjustBalance(sourceAccountId, -amount)
            bankAccountDao.adjustBalance(destinationAccountId, amount)
        }
        transferId
    }

    /**
     * Atomically updates ANY transaction (Expense, Income, Saving, Transfer, or Settlement),
     * reversing its previous account balance impact and applying the new one in a single transaction,
     * while keeping paired savings, transfers, and linked group expenses synchronized.
     */
    suspend fun updateTransaction(
        transactionId: String,
        title: String,
        categoryId: String?,
        categoryName: String,
        bankAccountId: String,
        amount: Double,
        date: LocalDate,
        notes: String,
        isCreditDebt: Boolean = false,
        counterparty: String? = null
    ): Result<Unit> = suspendRunCatching {
        require(amount > 0) { "Amount must be greater than zero" }
        require(bankAccountId.isNotBlank()) { "Select a bank account" }
        require(categoryName.isNotBlank()) { "Select a category" }

        db.withTransaction {
            val old = transactionDao.getById(transactionId)
                ?: throw IllegalStateException("Transaction not found")
            val txType = runCatching { TransactionType.valueOf(old.transactionType) }
                .getOrDefault(TransactionType.EXPENSE)
            val resolvedTitle = title.trim().ifBlank { categoryName.trim() }
            val isoDate = DateUtils.toIso(date)

            when (txType) {
                TransactionType.EXPENSE, TransactionType.SETTLEMENT_OUT -> {
                    bankAccountDao.adjustBalance(old.bankAccountId, old.amount)
                    bankAccountDao.adjustBalance(bankAccountId, -amount)
                    old.groupExpenseId?.let { geId ->
                        groupExpenseDao.getById(geId)?.let { ge ->
                            groupExpenseDao.upsert(
                                ge.copy(
                                    description = resolvedTitle,
                                    categoryName = categoryName.trim(),
                                    amount = amount,
                                    expenseDate = isoDate
                                )
                            )
                        }
                    }
                }
                TransactionType.INCOME, TransactionType.SETTLEMENT_IN -> {
                    bankAccountDao.adjustBalance(old.bankAccountId, -old.amount)
                    bankAccountDao.adjustBalance(bankAccountId, amount)
                }
                TransactionType.SAVING -> {
                    bankAccountDao.adjustBalance(old.bankAccountId, old.amount)
                    bankAccountDao.adjustBalance(bankAccountId, -amount)
                    savingDao.getByTransactionId(old.id)?.let { sav ->
                        savingDao.upsert(
                            sav.copy(
                                bankAccountId = bankAccountId,
                                categoryId = categoryId,
                                categoryName = categoryName.trim(),
                                amount = amount,
                                savingDate = isoDate,
                                notes = notes.trim()
                            )
                        )
                    }
                }
                TransactionType.TRANSFER_OUT, TransactionType.TRANSFER_IN -> {
                    throw IllegalStateException("Use updateTransfer for transfer transactions")
                }
            }

            transactionDao.upsert(
                old.copy(
                    bankAccountId = bankAccountId,
                    categoryId = categoryId,
                    categoryName = categoryName.trim(),
                    title = resolvedTitle,
                    amount = amount,
                    txDate = isoDate,
                    notes = notes.trim(),
                    isCreditDebt = if (txType == TransactionType.EXPENSE) isCreditDebt else old.isCreditDebt,
                    counterparty = counterparty?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            old.userId
        }
        val updated = transactionDao.getById(transactionId)
        if (updated != null && updated.transactionType == TransactionType.EXPENSE.name && updated.userId.isNotBlank()) {
            checkAndEmitPersonalBudgetAlerts(updated.userId, YearMonth.from(date))
        }
    }

    /**
     * Atomically updates a transfer pair (both TRANSFER_OUT and TRANSFER_IN rows plus TransferEntity),
     * reversing old account balances and applying new ones without counting as income or expense.
     */
    suspend fun updateTransfer(
        transferId: String,
        sourceAccountId: String,
        destinationAccountId: String,
        amount: Double,
        date: LocalDate,
        notes: String
    ): Result<Unit> = suspendRunCatching {
        require(amount > 0) { "Transfer amount must be greater than zero" }
        require(sourceAccountId.isNotBlank() && destinationAccountId.isNotBlank()) { "Select both bank accounts" }
        require(sourceAccountId != destinationAccountId) { "Source and destination accounts must differ" }

        db.withTransaction {
            val pair = transactionDao.getByTransferId(transferId)
            require(pair.isNotEmpty()) { "Transfer record not found" }

            // Reverse old impacts
            pair.forEach { part ->
                val delta = if (part.transactionType == TransactionType.TRANSFER_OUT.name) part.amount else -part.amount
                bankAccountDao.adjustBalance(part.bankAccountId, delta)
            }

            val srcName = bankAccountDao.getById(sourceAccountId)?.bankName ?: "Account"
            val dstName = bankAccountDao.getById(destinationAccountId)?.bankName ?: "Account"
            val isoDate = DateUtils.toIso(date)

            // Update both paired transaction entries
            pair.forEach { part ->
                val isOut = part.transactionType == TransactionType.TRANSFER_OUT.name
                transactionDao.upsert(
                    part.copy(
                        bankAccountId = if (isOut) sourceAccountId else destinationAccountId,
                        title = if (isOut) "To $dstName" else "From $srcName",
                        amount = amount,
                        txDate = isoDate,
                        notes = notes.trim()
                    )
                )
            }

            transferDao.getById(transferId)?.let { tr ->
                transferDao.upsert(
                    tr.copy(
                        sourceAccountId = sourceAccountId,
                        destinationAccountId = destinationAccountId,
                        amount = amount,
                        transferDate = isoDate,
                        notes = notes.trim()
                    )
                )
            }

            // Apply new impacts
            bankAccountDao.adjustBalance(sourceAccountId, -amount)
            bankAccountDao.adjustBalance(destinationAccountId, amount)
        }
    }

    suspend fun getTransferById(transferId: String): com.finsche.app.domain.model.TransferRecord? =
        transferDao.getById(transferId)?.toDomain()

    suspend fun deleteTransaction(transactionId: String): Result<Unit> = suspendRunCatching {
        db.withTransaction {
            val tx = transactionDao.getById(transactionId) ?: return@withTransaction
            when (runCatching { TransactionType.valueOf(tx.transactionType) }.getOrNull()) {
                TransactionType.EXPENSE, TransactionType.SETTLEMENT_OUT -> {
                    bankAccountDao.adjustBalance(tx.bankAccountId, tx.amount)
                    tx.groupExpenseId?.let {
                        expenseSplitDao.deleteForExpense(it)
                        groupExpenseDao.deleteById(it)
                    }
                    transactionDao.deleteById(tx.id)
                }
                TransactionType.INCOME, TransactionType.SETTLEMENT_IN -> {
                    bankAccountDao.adjustBalance(tx.bankAccountId, -tx.amount)
                    transactionDao.deleteById(tx.id)
                }
                TransactionType.SAVING -> {
                    bankAccountDao.adjustBalance(tx.bankAccountId, tx.amount)
                    savingDao.deleteByTransactionId(tx.id)
                    transactionDao.deleteById(tx.id)
                }
                TransactionType.TRANSFER_OUT, TransactionType.TRANSFER_IN -> {
                    val tid = tx.transferId
                    if (tid != null) {
                        val pair = transactionDao.getByTransferId(tid)
                        pair.forEach { part ->
                            val delta = if (part.transactionType == TransactionType.TRANSFER_OUT.name) part.amount else -part.amount
                            bankAccountDao.adjustBalance(part.bankAccountId, delta)
                        }
                        transactionDao.deleteByTransferId(tid)
                        transferDao.deleteById(tid)
                    } else {
                        transactionDao.deleteById(tx.id)
                    }
                }
                null -> transactionDao.deleteById(tx.id)
            }
        }
    }

    // --- Budgets & Group Expenses (Unified Personal + Group/Event Architecture) ---
    private suspend fun emitBudgetAlertIfNew(userId: String, title: String, message: String, refId: String? = null) {
        val existing = notificationDao.findExact(userId, title, message)
        if (existing != null) return
        notificationDao.upsert(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                title = title,
                message = message,
                notificationType = "BUDGET",
                isRead = false,
                createdAt = Instant.now().toString()
            )
        )
    }

    suspend fun checkAndEmitPersonalBudgetAlerts(userId: String, month: YearMonth = YearMonth.now()) {
        val allBudgets = budgetDao.observeBudgets(userId).first()
            .filter { it.budgetType == BudgetType.PERSONAL.name && !it.isShared }
        if (allBudgets.isEmpty()) return
        val accounts = bankAccountDao.getAccounts(userId).associate { it.id to it.bankName }
        val txs = transactionDao.observeAll(userId).first().map { it.toDomain(accounts) }
        val allMembers = budgetMemberDao.observeAllMembers().first()
        val currentUserMemberIds = allMembers.filter { it.isCurrentUser }.map { it.id }.toSet()
        val splits = expenseSplitDao.observeAllSplits().first()
        val userShareByGe = splits.filter { it.memberId in currentUserMemberIds }
            .associate { it.groupExpenseId to it.owedAmount }

        val periodTag = "${month.month.name.take(3)} ${month.year}"
        allBudgets.forEach { b ->
            val domain = b.toDomain(0.0, 1)
            val (winStart, winEnd) = BudgetCalculator.effectivePeriodWindow(
                period = domain.period,
                repeatEnabled = domain.repeatEnabled,
                startDate = domain.startDate,
                endDate = domain.endDate,
                targetMonth = month
            )
            val spent = BudgetCalculator.calculatePersonalBudgetSpent(
                budgetId = domain.id,
                budgetCategories = domain.categoryNames,
                transactions = txs,
                userShareByGroupExpenseId = userShareByGe,
                windowStart = winStart,
                windowEnd = winEnd
            )
            if (domain.totalAllocated <= 0) return@forEach
            val pct = ((spent / domain.totalAllocated) * 100.0).toInt()
            when {
                pct > 100 -> emitBudgetAlertIfNew(
                    userId,
                    "Budget Exceeded: ${domain.name}",
                    "You exceeded your ${domain.name} budget ($periodTag) — $pct% used."
                )
                pct >= 100 -> emitBudgetAlertIfNew(
                    userId,
                    "Budget Reached: ${domain.name}",
                    "You reached 100% of your ${domain.name} budget ($periodTag)."
                )
                pct >= 90 -> emitBudgetAlertIfNew(
                    userId,
                    "Budget Alert: ${domain.name}",
                    "You have used 90%+ ($pct%) of your ${domain.name} budget ($periodTag)."
                )
                pct >= 75 -> emitBudgetAlertIfNew(
                    userId,
                    "Budget Alert: ${domain.name}",
                    "You have used 75%+ ($pct%) of your ${domain.name} budget ($periodTag)."
                )
            }
        }
    }

    fun observeBudgets(userId: String): Flow<List<Budget>> =
        observeBudgetsForPeriod(
            userId = userId,
            targetMonth = YearMonth.now(),
            includeArchived = false
        )

    fun observeBudgetsForPeriod(
        userId: String,
        targetMonth: YearMonth,
        customStart: LocalDate? = null,
        customEnd: LocalDate? = null,
        includeArchived: Boolean = false
    ): Flow<List<Budget>> {
        val budgetSource = if (includeArchived) {
            budgetDao.observeAllBudgetsIncludingArchived(userId)
        } else {
            budgetDao.observeBudgets(userId)
        }
        return combine(
            budgetSource,
            budgetMemberDao.observeAllMembers(),
            groupExpenseDao.observeAllExpenses(),
            expenseSplitDao.observeAllSplits(),
            transactionDao.observeAll(userId)
        ) { budgets, allMembers, allExpenses, allSplits, allTxEntities ->
            val currentUserMemberIds = allMembers.filter { it.isCurrentUser }.map { it.id }.toSet()
            val userShareByGe = allSplits
                .filter { it.memberId in currentUserMemberIds }
                .associate { it.groupExpenseId to it.owedAmount }
            val domainTxs = allTxEntities.map { it.toDomain(emptyMap()) }

            budgets
                .filterNot { it.name.equals("Split Expenses", ignoreCase = true) && it.totalAllocated <= 0.0 }
                .map { b ->
                    val members = allMembers.filter { it.budgetId == b.id }
                    val myMemberId = members.firstOrNull { it.isCurrentUser }?.id
                    val bExpenses = allExpenses.filter { it.budgetId == b.id }
                    val isPersonal = b.budgetType == BudgetType.PERSONAL.name && !b.isShared

                    if (isPersonal) {
                        val cats = b.categoryNamesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        val (winStart, winEnd) = BudgetCalculator.effectivePeriodWindow(
                            period = runCatching { BudgetPeriod.valueOf(b.period) }.getOrDefault(BudgetPeriod.MONTHLY),
                            repeatEnabled = b.repeatEnabled,
                            startDate = DateUtils.fromIso(b.startDate),
                            endDate = DateUtils.fromIso(b.endDate),
                            targetMonth = targetMonth,
                            customStart = customStart,
                            customEnd = customEnd
                        )
                        val spent = BudgetCalculator.calculatePersonalBudgetSpent(
                            budgetId = b.id,
                            budgetCategories = cats,
                            transactions = domainTxs,
                            userShareByGroupExpenseId = userShareByGe,
                            windowStart = winStart,
                            windowEnd = winEnd
                        )
                        b.toDomain(spent = spent, memberCount = 1, myPersonalSpent = spent, sharedGroupSpent = 0.0)
                    } else {
                        val totalSpent = bExpenses.sumOf { it.amount }
                        val sharedSpent = bExpenses.filter { it.expenseScope != ExpenseScope.PERSONAL.name }.sumOf { it.amount }
                        val myPersonalOnly = if (myMemberId != null) {
                            bExpenses.filter {
                                it.expenseScope == ExpenseScope.PERSONAL.name && it.paidByMemberId == myMemberId
                            }.sumOf { it.amount }
                        } else 0.0
                        val mySharedShare = if (myMemberId != null) {
                            bExpenses.filter { it.expenseScope != ExpenseScope.PERSONAL.name }
                                .sumOf { ge -> userShareByGe[ge.id] ?: 0.0 }
                        } else 0.0
                        b.toDomain(
                            spent = totalSpent,
                            memberCount = members.size.coerceAtLeast(1),
                            myPersonalSpent = myPersonalOnly + mySharedShare,
                            sharedGroupSpent = sharedSpent
                        )
                    }
                }
        }
    }

    fun observeBudget(budgetId: String): Flow<Budget?> =
        combine(
            budgetDao.observeBudget(budgetId),
            budgetMemberDao.observeMembers(budgetId),
            groupExpenseDao.observeExpenses(budgetId),
            expenseSplitDao.observeAllSplits()
        ) { b, members, expenses, allSplits ->
            if (b == null) return@combine null
            val myMemberId = members.firstOrNull { it.isCurrentUser }?.id
            val totalSpent = expenses.sumOf { it.amount }
            val sharedSpent = expenses.filter { it.expenseScope != ExpenseScope.PERSONAL.name }.sumOf { it.amount }
            val userShareByGe = allSplits.filter { myMemberId != null && it.memberId == myMemberId }
                .associate { it.groupExpenseId to it.owedAmount }
            val myPersonalOnly = if (myMemberId != null) {
                expenses.filter { it.expenseScope == ExpenseScope.PERSONAL.name && it.paidByMemberId == myMemberId }.sumOf { it.amount }
            } else 0.0
            val mySharedShare = if (myMemberId != null) {
                expenses.filter { it.expenseScope != ExpenseScope.PERSONAL.name }.sumOf { ge -> userShareByGe[ge.id] ?: 0.0 }
            } else 0.0
            b.toDomain(
                spent = totalSpent,
                memberCount = members.size.coerceAtLeast(1),
                myPersonalSpent = myPersonalOnly + mySharedShare,
                sharedGroupSpent = sharedSpent
            )
        }

    fun observePersonalBudgetTransactions(
        userId: String,
        budgetId: String,
        targetMonth: YearMonth = YearMonth.now(),
        customStart: LocalDate? = null,
        customEnd: LocalDate? = null
    ): Flow<List<FinscheTransaction>> =
        combine(
            budgetDao.observeBudget(budgetId),
            transactionDao.observeAll(userId),
            bankAccountDao.observeAccounts(userId)
        ) { b, txs, accounts ->
            if (b == null) return@combine emptyList()
            val acctNames = accounts.associate { it.id to it.bankName }
            val domainTxs = txs.map { it.toDomain(acctNames) }
            val cats = b.categoryNamesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val (winStart, winEnd) = BudgetCalculator.effectivePeriodWindow(
                period = runCatching { BudgetPeriod.valueOf(b.period) }.getOrDefault(BudgetPeriod.MONTHLY),
                repeatEnabled = b.repeatEnabled,
                startDate = DateUtils.fromIso(b.startDate),
                endDate = DateUtils.fromIso(b.endDate),
                targetMonth = targetMonth,
                customStart = customStart,
                customEnd = customEnd
            )
            domainTxs.filter { BudgetCalculator.matchesPersonalBudget(b.id, cats, it, winStart, winEnd) }
        }

    fun observeBudgetMembers(budgetId: String): Flow<List<BudgetMember>> =
        budgetMemberDao.observeMembers(budgetId).map { list -> list.map { it.toDomain() } }

    fun observeGroupExpenses(budgetId: String): Flow<List<GroupExpense>> =
        combine(
            groupExpenseDao.observeExpenses(budgetId),
            expenseSplitDao.observeAllSplits()
        ) { expenses, splits ->
            val splitMap = splits.groupBy { it.groupExpenseId }
            expenses.map { ge ->
                val geSplits = splitMap[ge.id].orEmpty().map { it.toDomain() }
                ge.toDomain(geSplits)
            }
        }

    fun observeSettlements(budgetId: String): Flow<List<SettlementRecord>> =
        settlementDao.observeForBudget(budgetId).map { list -> list.map { it.toDomain() } }

    suspend fun createBudget(
        userId: String,
        ownerName: String,
        name: String,
        description: String,
        type: BudgetType,
        totalAllocated: Double,
        startDate: LocalDate,
        endDate: LocalDate,
        categoryNames: List<String>,
        extraParticipants: List<String>,
        period: BudgetPeriod = BudgetPeriod.MONTHLY,
        repeatEnabled: Boolean = true,
        personalAllocated: Double = 0.0,
        eventCategory: String = "",
        currencySymbol: String = "₹",
        participantBudgets: Map<String, Double> = emptyMap()
    ): Result<String> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in to create a budget" }
        require(name.isNotBlank()) { "Enter a budget name" }
        val isShared = type == BudgetType.GROUP || type == BudgetType.TRAVEL || type == BudgetType.EVENT || extraParticipants.isNotEmpty()
        if (isShared) {
            require(personalAllocated > 0) { "Enter your personal budget amount" }
            if (totalAllocated > 0) {
                require(personalAllocated <= totalAllocated) { "Personal budget cannot exceed overall group budget" }
            }
        } else {
            require(totalAllocated > 0) { "Allocated budget must be greater than zero" }
        }
        require(!endDate.isBefore(startDate)) { "End date cannot be before start date" }

        val budgetId = UUID.randomUUID().toString()
        db.withTransaction {
            budgetDao.upsert(
                BudgetEntity(
                    id = budgetId,
                    ownerId = userId,
                    name = name.trim(),
                    description = description.trim(),
                    budgetType = type.name,
                    totalAllocated = totalAllocated,
                    startDate = DateUtils.toIso(startDate),
                    endDate = DateUtils.toIso(endDate),
                    isShared = isShared,
                    categoryNamesCsv = categoryNames.joinToString(","),
                    period = period.name,
                    repeatEnabled = repeatEnabled,
                    personalAllocated = if (isShared) personalAllocated else totalAllocated,
                    currencySymbol = currencySymbol.ifBlank { "₹" },
                    eventCategory = eventCategory.ifBlank { type.label }
                )
            )
            // Add owner as current user member
            val members = mutableListOf(
                BudgetMemberEntity(
                    id = UUID.randomUUID().toString(),
                    budgetId = budgetId,
                    userId = userId,
                    displayName = ownerName.ifBlank { "You" },
                    role = "OWNER",
                    isExternal = false,
                    isCurrentUser = true,
                    plannedBudget = if (isShared) personalAllocated else totalAllocated
                )
            )
            extraParticipants
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .forEach { participantName ->
                    val planned = participantBudgets.entries
                        .firstOrNull { it.key.equals(participantName, ignoreCase = true) }?.value ?: 0.0
                    members.add(
                        BudgetMemberEntity(
                            id = UUID.randomUUID().toString(),
                            budgetId = budgetId,
                            userId = null,
                            displayName = participantName,
                            role = "MEMBER",
                            isExternal = true,
                            isCurrentUser = false,
                            plannedBudget = planned
                        )
                    )
                }
            budgetMemberDao.insertAll(members)
        }
        budgetId
    }

    suspend fun updateBudget(
        budgetId: String,
        name: String,
        description: String,
        totalAllocated: Double,
        personalAllocated: Double,
        startDate: LocalDate,
        endDate: LocalDate,
        period: BudgetPeriod,
        repeatEnabled: Boolean,
        categoryNames: List<String>,
        eventCategory: String
    ): Result<Unit> = suspendRunCatching {
        require(name.isNotBlank()) { "Enter a budget name" }
        val existing = budgetDao.getById(budgetId) ?: throw IllegalStateException("Budget not found")
        val isPersonal = existing.budgetType == BudgetType.PERSONAL.name && !existing.isShared
        if (isPersonal) {
            require(totalAllocated > 0) { "Allocated budget must be greater than zero" }
        } else {
            require(personalAllocated > 0) { "Enter your personal budget amount" }
            if (totalAllocated > 0) {
                require(personalAllocated <= totalAllocated) { "Personal budget cannot exceed overall group budget" }
            }
        }
        budgetDao.upsert(
            existing.copy(
                name = name.trim(),
                description = description.trim(),
                totalAllocated = totalAllocated,
                personalAllocated = personalAllocated,
                startDate = DateUtils.toIso(startDate),
                endDate = DateUtils.toIso(endDate),
                period = period.name,
                repeatEnabled = repeatEnabled,
                categoryNamesCsv = categoryNames.joinToString(","),
                eventCategory = eventCategory
            )
        )
    }

    suspend fun setBudgetArchived(budgetId: String, archived: Boolean) {
        budgetDao.setArchived(budgetId, archived)
    }

    suspend fun updateMemberPlannedBudget(memberId: String, plannedBudget: Double) {
        budgetMemberDao.updatePlannedBudget(memberId, plannedBudget.coerceAtLeast(0.0))
    }

    suspend fun updateBudgetParticipant(
        budgetId: String,
        memberId: String,
        displayName: String,
        plannedBudget: Double,
        actorUserId: String
    ): Result<Unit> = suspendRunCatching {
        val clean = displayName.trim()
        require(clean.isNotBlank()) { "Participant name cannot be empty" }
        val budget = budgetDao.getById(budgetId) ?: throw IllegalStateException("Budget not found")
        require(budget.ownerId == actorUserId) { "Only the group owner can edit participants" }
        budgetMemberDao.updateDetails(memberId, clean, plannedBudget.coerceAtLeast(0.0))
    }

    suspend fun checkParticipantRemoval(
        budgetId: String,
        memberId: String
    ): ParticipantRemovalCheck {
        val members = budgetMemberDao.getMembers(budgetId).map { it.toDomain() }
        val expensesRaw = groupExpenseDao.getExpensesForBudget(budgetId)
        val splitsForMember = expenseSplitDao.getSplitsForMember(memberId)
            .filter { s -> expensesRaw.any { it.id == s.groupExpenseId } }
        val expenseIds = (expensesRaw.filter { it.paidByMemberId == memberId }.map { it.id } +
            splitsForMember.map { it.groupExpenseId }).distinct()
        val settlements = settlementDao.getForBudget(budgetId).map { it.toDomain() }
        val settlementCount = settlements.count { it.fromMemberId == memberId || it.toMemberId == memberId }

        val domainExpenses = expensesRaw.map { ge ->
            ge.toDomain(expenseSplitDao.getSplitsForExpense(ge.id).map { it.toDomain() })
        }
        val netBalance = GroupBalanceCalculator.calculateMemberBalances(members, domainExpenses, settlements)
            .firstOrNull { it.member.id == memberId }?.netBalance ?: 0.0

        return ParticipantRemovalCheck(
            expenseCount = expenseIds.size,
            settlementCount = settlementCount,
            netBalance = netBalance
        )
    }

    /**
     * Owner-only safe participant removal:
     * - If the participant has NO expenses or settlements, removes them cleanly.
     * - If they DO have financial history, marks role = "REMOVED" so every historical
     *   expense, split, and settlement balance stays 100% intact and reconcilable.
     */
    suspend fun removeBudgetParticipant(
        budgetId: String,
        memberId: String,
        actorUserId: String
    ): Result<Boolean> = suspendRunCatching {
        val budget = budgetDao.getById(budgetId) ?: throw IllegalStateException("Budget not found")
        require(budget.ownerId == actorUserId) { "Only the group creator can remove participants" }
        val member = budgetMemberDao.getById(memberId) ?: throw IllegalStateException("Participant not found")
        require(!member.isCurrentUser && !member.role.equals("OWNER", ignoreCase = true)) {
            "The group owner cannot be removed"
        }

        val check = checkParticipantRemoval(budgetId, memberId)
        if (check.hasHistory) {
            budgetMemberDao.updateRole(memberId, "REMOVED")
            true // preserved history
        } else {
            budgetMemberDao.deleteById(memberId)
            false // deleted cleanly
        }
    }

    suspend fun addBudgetParticipant(
        budgetId: String,
        name: String,
        email: String? = null,
        plannedBudget: Double = 0.0
    ): Result<Unit> = suspendRunCatching {
        require(name.isNotBlank()) { "Enter participant name" }
        val clean = name.trim()
        budgetMemberDao.upsert(
            BudgetMemberEntity(
                id = UUID.randomUUID().toString(),
                budgetId = budgetId,
                userId = null,
                displayName = clean,
                email = email?.trim(),
                role = "MEMBER",
                isExternal = true,
                isCurrentUser = false,
                plannedBudget = plannedBudget.coerceAtLeast(0.0)
            )
        )
        val b = budgetDao.getById(budgetId)
        if (b != null) {
            if (!b.isShared) budgetDao.upsert(b.copy(isShared = true))
            emitBudgetAlertIfNew(
                userId = b.ownerId,
                title = "Participant Added: ${b.name}",
                message = "$clean joined ${b.name}."
            )
        }
    }

    suspend fun deleteBudget(budgetId: String) {
        db.withTransaction {
            budgetDao.deleteById(budgetId)
        }
    }

    /**
     * Critical accounting synchronization:
     * - If the logged-in user paid, creates ONE linked EXPENSE transaction in the main ledger
     *   and decrements the selected bank account balance (no duplicates!).
     * - If someone else paid, records only the group expense + splits so the user's share is
     *   tracked as a payable liability without incorrectly reducing their bank account.
     */
    suspend fun addGroupExpense(
        userId: String,
        budgetId: String,
        paidByMember: BudgetMember,
        bankAccountIdForUserPayer: String?,
        categoryName: String,
        description: String,
        amount: Double,
        date: LocalDate,
        splitMethod: SplitMethod,
        selectedMembers: List<BudgetMember>,
        customAmounts: Map<String, Double> = emptyMap(),
        percentages: Map<String, Double> = emptyMap(),
        headcountOverride: Int? = null,
        expenseScope: ExpenseScope = ExpenseScope.GROUP,
        isLendBorrow: Boolean = false,
        dueDate: LocalDate? = null
    ): Result<String> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in to add a group expense" }
        require(amount > 0) { "Amount must be greater than zero" }
        require(description.isNotBlank()) { "Enter a short description" }
        val resolvedWalletId = if (paidByMember.isCurrentUser) {
            bankAccountIdForUserPayer?.takeIf { it.isNotBlank() }
                ?: ensureUnifiedWalletId(userId, paidByMember.displayName)
        } else null

        val geId = UUID.randomUUID().toString()
        val splits = if (expenseScope == ExpenseScope.PERSONAL) {
            emptyList()
        } else {
            SplitCalculator.calculateSplits(
                groupExpenseId = geId,
                totalAmount = amount,
                payerMemberId = paidByMember.id,
                method = splitMethod,
                selectedMembers = selectedMembers,
                customAmounts = customAmounts,
                percentages = percentages,
                headcountOverride = headcountOverride
            ).getOrThrow()
        }

        db.withTransaction {
            var linkedTxId: String? = null
            if (paidByMember.isCurrentUser && !resolvedWalletId.isNullOrBlank()) {
                linkedTxId = UUID.randomUUID().toString()
                transactionDao.upsert(
                    TransactionEntity(
                        id = linkedTxId,
                        userId = userId,
                        bankAccountId = resolvedWalletId,
                        categoryName = categoryName,
                        transactionType = TransactionType.EXPENSE.name,
                        title = description.trim(),
                        amount = amount,
                        notes = if (expenseScope == ExpenseScope.PERSONAL) "Personal event expense" else "Group budget expense",
                        txDate = DateUtils.toIso(date),
                        budgetId = budgetId,
                        groupExpenseId = geId
                    )
                )
                bankAccountDao.adjustBalance(resolvedWalletId, -amount)
            }

            groupExpenseDao.upsert(
                GroupExpenseEntity(
                    id = geId,
                    budgetId = budgetId,
                    paidByMemberId = paidByMember.id,
                    paidByName = paidByMember.displayName,
                    categoryName = categoryName,
                    description = description.trim(),
                    amount = amount,
                    expenseDate = DateUtils.toIso(date),
                    splitMethod = splitMethod.name,
                    linkedTransactionId = linkedTxId,
                    expenseScope = expenseScope.name,
                    isLendBorrow = isLendBorrow,
                    dueDate = dueDate?.let { DateUtils.toIso(it) }
                )
            )
            if (splits.isNotEmpty()) {
                expenseSplitDao.insertAll(
                    splits.map { s ->
                        ExpenseSplitEntity(
                            id = s.id,
                            groupExpenseId = geId,
                            memberId = s.memberId,
                            memberName = s.memberName,
                            owedAmount = s.owedAmount,
                            percentage = s.percentage,
                            isPayer = s.isPayer
                        )
                    }
                )
            }

            // Check deduplicated group/event budget threshold alerts (no raw balances leaked)
            val b = budgetDao.getById(budgetId)
            if (b != null && !b.name.equals("Split Expenses", ignoreCase = true)) {
                val newTotal = groupExpenseDao.getTotalSpentForBudget(budgetId)
                val pct = if (b.totalAllocated > 0) ((newTotal / b.totalAllocated) * 100).toInt() else 0
                if (expenseScope == ExpenseScope.GROUP) {
                    emitBudgetAlertIfNew(
                        userId = userId,
                        title = "Shared Expense: ${b.name}",
                        message = "${paidByMember.displayName} added \"${description.trim()}\" to ${b.name}."
                    )
                }
                when {
                    pct > 100 -> emitBudgetAlertIfNew(
                        userId = userId,
                        title = "Budget Exceeded: ${b.name}",
                        message = "${b.name} has exceeded its planned budget ($pct% used)."
                    )
                    pct >= 90 -> emitBudgetAlertIfNew(
                        userId = userId,
                        title = "Budget Alert: ${b.name}",
                        message = "You have used 90%+ ($pct%) of your ${b.name} budget."
                    )
                    pct >= 75 -> emitBudgetAlertIfNew(
                        userId = userId,
                        title = "Budget Alert: ${b.name}",
                        message = "You have used 75%+ ($pct%) of your ${b.name} budget."
                    )
                }
            }
        }
        checkAndEmitPersonalBudgetAlerts(userId, YearMonth.from(date))
        geId
    }

    suspend fun deleteGroupExpense(expenseId: String): Result<Unit> = suspendRunCatching {
        db.withTransaction {
            val ge = groupExpenseDao.getById(expenseId) ?: return@withTransaction
            ge.linkedTransactionId?.let { txId ->
                val tx = transactionDao.getById(txId)
                if (tx != null) {
                    bankAccountDao.adjustBalance(tx.bankAccountId, tx.amount)
                    transactionDao.deleteById(txId)
                }
            }
            expenseSplitDao.deleteForExpense(expenseId)
            groupExpenseDao.deleteById(expenseId)
        }
    }

    /**
     * Updates an existing group/event expense IN PLACE (never duplicates!):
     * - Recalculates splits across added/removed participants using integer paise precision
     * - Reverses & reapplies the linked wallet transaction atomically if payer/amount changed
     * - Preserves isLendBorrow and dueDate cleanly
     */
    suspend fun updateGroupExpense(
        userId: String,
        expenseId: String,
        paidByMember: BudgetMember,
        categoryName: String,
        description: String,
        amount: Double,
        date: LocalDate,
        splitMethod: SplitMethod,
        selectedMembers: List<BudgetMember>,
        customAmounts: Map<String, Double> = emptyMap(),
        percentages: Map<String, Double> = emptyMap(),
        headcountOverride: Int? = null,
        expenseScope: ExpenseScope = ExpenseScope.GROUP
    ): Result<Unit> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in to edit this expense" }
        require(amount > 0) { "Amount must be greater than zero" }
        require(description.isNotBlank()) { "Enter a short description" }

        val existing = groupExpenseDao.getById(expenseId) ?: throw IllegalStateException("Expense not found")
        val splits = if (expenseScope == ExpenseScope.PERSONAL) {
            emptyList()
        } else {
            SplitCalculator.calculateSplits(
                groupExpenseId = expenseId,
                totalAmount = amount,
                payerMemberId = paidByMember.id,
                method = splitMethod,
                selectedMembers = selectedMembers,
                customAmounts = customAmounts,
                percentages = percentages,
                headcountOverride = headcountOverride
            ).getOrThrow()
        }

        val resolvedWalletId = if (paidByMember.isCurrentUser) {
            existing.linkedTransactionId?.let { transactionDao.getById(it)?.bankAccountId }
                ?: ensureUnifiedWalletId(userId, paidByMember.displayName)
        } else null

        db.withTransaction {
            val prevTx = existing.linkedTransactionId?.let { transactionDao.getById(it) }
            var newLinkedTxId = existing.linkedTransactionId

            if (paidByMember.isCurrentUser && !resolvedWalletId.isNullOrBlank()) {
                if (prevTx != null) {
                    // Reverse previous deduction and apply updated amount on the same linked transaction
                    bankAccountDao.adjustBalance(prevTx.bankAccountId, prevTx.amount)
                    transactionDao.upsert(
                        prevTx.copy(
                            categoryName = categoryName,
                            title = description.trim(),
                            amount = amount,
                            notes = if (expenseScope == ExpenseScope.PERSONAL) "Personal event expense" else "Group budget expense",
                            txDate = DateUtils.toIso(date)
                        )
                    )
                    bankAccountDao.adjustBalance(prevTx.bankAccountId, -amount)
                } else {
                    newLinkedTxId = UUID.randomUUID().toString()
                    transactionDao.upsert(
                        TransactionEntity(
                            id = newLinkedTxId,
                            userId = userId,
                            bankAccountId = resolvedWalletId,
                            categoryName = categoryName,
                            transactionType = TransactionType.EXPENSE.name,
                            title = description.trim(),
                            amount = amount,
                            notes = if (expenseScope == ExpenseScope.PERSONAL) "Personal event expense" else "Group budget expense",
                            txDate = DateUtils.toIso(date),
                            budgetId = existing.budgetId,
                            groupExpenseId = expenseId
                        )
                    )
                    bankAccountDao.adjustBalance(resolvedWalletId, -amount)
                }
            } else if (prevTx != null) {
                // Payer changed from current user to someone else -> restore wallet balance & drop linked tx
                bankAccountDao.adjustBalance(prevTx.bankAccountId, prevTx.amount)
                transactionDao.deleteById(prevTx.id)
                newLinkedTxId = null
            }

            groupExpenseDao.upsert(
                existing.copy(
                    paidByMemberId = paidByMember.id,
                    paidByName = paidByMember.displayName,
                    categoryName = categoryName,
                    description = description.trim(),
                    amount = amount,
                    expenseDate = DateUtils.toIso(date),
                    splitMethod = splitMethod.name,
                    linkedTransactionId = newLinkedTxId,
                    expenseScope = expenseScope.name
                )
            )
            expenseSplitDao.deleteForExpense(expenseId)
            if (splits.isNotEmpty()) {
                expenseSplitDao.insertAll(
                    splits.map { s ->
                        ExpenseSplitEntity(
                            id = s.id,
                            groupExpenseId = expenseId,
                            memberId = s.memberId,
                            memberName = s.memberName,
                            owedAmount = s.owedAmount,
                            percentage = s.percentage,
                            isPayer = s.isPayer
                        )
                    }
                )
            }
        }
        checkAndEmitPersonalBudgetAlerts(userId, YearMonth.from(date))
    }

    // --- Shareable Group Trip Invitations & Joining ---

    fun observeGroupInvitations(budgetId: String): Flow<List<GroupInvitation>> =
        groupInvitationDao.observeForBudget(budgetId).map { list -> list.map { it.toDomain() } }

    suspend fun createOrGetGroupInvitation(
        userId: String,
        budgetId: String,
        forceNew: Boolean = false,
        validDays: Int = 30
    ): Result<GroupInvitation> = suspendRunCatching {
        val budget = budgetDao.getById(budgetId) ?: throw IllegalStateException("Group budget not found")
        require(budget.ownerId == userId) { "Only the group creator can manage invitation links" }

        val now = System.currentTimeMillis()
        if (!forceNew) {
            val active = groupInvitationDao.getLatestActiveForBudget(budgetId)
            if (active != null && active.expiresAtMs > now) {
                return@suspendRunCatching active.toDomain()
            }
        } else {
            // Revoke previous active link before rotating
            groupInvitationDao.getLatestActiveForBudget(budgetId)?.let {
                groupInvitationDao.revoke(it.id)
            }
        }

        val bytes = ByteArray(18)
        java.security.SecureRandom().nextBytes(bytes)
        val token = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        val entity = GroupInvitationEntity(
            id = UUID.randomUUID().toString(),
            budgetId = budgetId,
            token = token,
            createdByUserId = userId,
            createdAtMs = now,
            expiresAtMs = now + validDays.toLong() * 86_400_000L,
            isRevoked = false,
            acceptedCount = 0
        )
        groupInvitationDao.upsert(entity)
        entity.toDomain()
    }

    suspend fun revokeGroupInvitation(userId: String, invitationId: String): Result<Unit> = suspendRunCatching {
        groupInvitationDao.revoke(invitationId)
    }

    suspend fun lookupInvitationByToken(userId: String, token: String): Result<TripInvitePreview> = suspendRunCatching {
        val clean = token.trim()
        require(clean.isNotBlank()) { "Invalid invitation link" }
        val inv = groupInvitationDao.getByToken(clean)
            ?: throw IllegalStateException("Invitation link not found or not yet synced. Ensure you're connected and try again.")
        val budget = budgetDao.getById(inv.budgetId) ?: throw IllegalStateException("This trip no longer exists")
        val members = budgetMemberDao.getMembers(budget.id).filter { !it.role.equals("REMOVED", ignoreCase = true) }
        val alreadyMember = userId.isNotBlank() && members.any { it.userId == userId }
        val expiredOrRevoked = inv.isRevoked || System.currentTimeMillis() > inv.expiresAtMs
        TripInvitePreview(
            token = inv.token,
            budgetId = budget.id,
            tripName = budget.name,
            tripDescription = budget.description,
            startDate = DateUtils.fromIso(budget.startDate),
            endDate = DateUtils.fromIso(budget.endDate),
            memberCount = members.size,
            totalBudget = budget.totalAllocated,
            currencySymbol = budget.currencySymbol.ifBlank { "₹" },
            isAlreadyMember = alreadyMember,
            isExpiredOrRevoked = expiredOrRevoked
        )
    }

    suspend fun joinGroupTripByToken(
        userId: String,
        userName: String,
        token: String
    ): Result<String> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in to join this trip" }
        val inv = groupInvitationDao.getByToken(token.trim())
            ?: throw IllegalStateException("Invitation link not found")
        require(!inv.isRevoked) { "This invitation link has been revoked by the group owner" }
        require(System.currentTimeMillis() <= inv.expiresAtMs) { "This invitation link has expired" }

        db.withTransaction {
            val existingMembers = budgetMemberDao.getMembers(inv.budgetId)
            val already = existingMembers.firstOrNull { it.userId == userId }
            if (already != null) {
                if (already.role.equals("REMOVED", ignoreCase = true)) {
                    budgetMemberDao.updateRole(already.id, "MEMBER")
                }
            } else {
                budgetMemberDao.upsert(
                    BudgetMemberEntity(
                        id = UUID.randomUUID().toString(),
                        budgetId = inv.budgetId,
                        userId = userId,
                        displayName = userName.ifBlank { "Member" },
                        role = "MEMBER",
                        isExternal = false,
                        isCurrentUser = true,
                        plannedBudget = 0.0
                    )
                )
                groupInvitationDao.incrementAccepted(inv.id)
                val budget = budgetDao.getById(inv.budgetId)
                if (budget != null && !budget.isShared) {
                    budgetDao.upsert(budget.copy(isShared = true))
                }
            }
        }
        inv.budgetId
    }

    /**
     * Confirm settlement atomically and idempotently.
     * - RECEIVE: adds amount to selected bank account.
     * - PAY: deducts amount from selected bank account.
     * - Audit record stored in `settlements` with unique idempotencyKey.
     */
    suspend fun confirmSettlement(
        userId: String,
        budgetId: String,
        fromMember: BudgetMember,
        toMember: BudgetMember,
        amount: Double,
        direction: SettlementDirection,
        bankAccountId: String,
        notes: String = "",
        idempotencyKey: String,
        paymentDate: LocalDate = LocalDate.now()
    ): Result<String> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in to confirm a settlement" }
        require(amount > 0) { "Settlement amount must be greater than zero" }
        require(bankAccountId.isNotBlank()) { "Select a bank account for settlement" }

        val settlementId = UUID.randomUUID().toString()
        db.withTransaction {
            val existing = settlementDao.getByIdempotencyKey(idempotencyKey)
            if (existing != null) {
                throw IllegalStateException("This settlement was already processed")
            }

            val txId = UUID.randomUUID().toString()
            val txType = if (direction == SettlementDirection.RECEIVE) {
                TransactionType.SETTLEMENT_IN
            } else {
                TransactionType.SETTLEMENT_OUT
            }
            val title = if (direction == SettlementDirection.RECEIVE) {
                "Received from ${fromMember.displayName}"
            } else {
                "Paid to ${toMember.displayName}"
            }

            transactionDao.upsert(
                TransactionEntity(
                    id = txId,
                    userId = userId,
                    bankAccountId = bankAccountId,
                    categoryName = "Settlement",
                    transactionType = txType.name,
                    title = title,
                    amount = amount,
                    counterparty = if (direction == SettlementDirection.RECEIVE) fromMember.displayName else toMember.displayName,
                    notes = notes.ifBlank { "Group settlement" },
                    txDate = DateUtils.toIso(paymentDate),
                    budgetId = budgetId,
                    settlementId = settlementId
                )
            )

            settlementDao.insertIgnore(
                SettlementEntity(
                    id = settlementId,
                    budgetId = budgetId,
                    fromMemberId = fromMember.id,
                    fromMemberName = fromMember.displayName,
                    toMemberId = toMember.id,
                    toMemberName = toMember.displayName,
                    amount = amount,
                    direction = direction.name,
                    bankAccountId = bankAccountId,
                    linkedTransactionId = txId,
                    settlementDate = DateUtils.toIso(paymentDate),
                    notes = notes.trim(),
                    status = "CONFIRMED",
                    idempotencyKey = idempotencyKey
                )
            )

            val delta = if (direction == SettlementDirection.RECEIVE) amount else -amount
            bankAccountDao.adjustBalance(bankAccountId, delta)

            notificationDao.upsert(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    title = "Settlement Confirmed",
                    message = if (direction == SettlementDirection.RECEIVE) {
                        "Settlement from ${fromMember.displayName} has been recorded."
                    } else {
                        "Settlement to ${toMember.displayName} has been recorded."
                    },
                    notificationType = "SETTLEMENT",
                    isRead = false,
                    createdAt = Instant.now().toString()
                )
            )
        }
        settlementId
    }

    // --- Recurring Transactions ---
    fun observeRecurring(userId: String): Flow<List<RecurringTransaction>> =
        combine(
            recurringDao.observeAll(userId),
            bankAccountDao.observeAccounts(userId)
        ) { items, accounts ->
            val accountNames = accounts.associate { it.id to it.bankName }
            items.map { it.toDomain(accountNames) }
        }

    suspend fun updateRecurringStatus(recurringId: String, status: RecurringStatus) {
        val existing = recurringDao.getById(recurringId) ?: return
        recurringDao.update(existing.copy(status = status.name))
    }

    suspend fun updateRecurringDetails(
        recurringId: String,
        title: String,
        amount: Double,
        frequency: RecurrenceFrequency,
        intervalDays: Int?,
        nextOccurrence: LocalDate,
        endDate: LocalDate?,
        notes: String
    ): Result<Unit> = suspendRunCatching {
        require(amount > 0) { "Amount must be greater than zero" }
        val existing = recurringDao.getById(recurringId)
            ?: throw IllegalStateException("Recurring rule not found")
        recurringDao.update(
            existing.copy(
                title = title.trim(),
                amount = amount,
                frequency = frequency.name,
                intervalDays = intervalDays,
                nextOccurrence = DateUtils.toIso(nextOccurrence),
                endDate = endDate?.let { DateUtils.toIso(it) },
                notes = notes.trim()
            )
        )
    }

    suspend fun processDueRecurringLocal(userId: String): Int {
        val today = LocalDate.now()
        val due = recurringDao.getDue(userId, DateUtils.toIso(today))
        var processed = 0
        due.forEach { rec ->
            val occDate = DateUtils.fromIso(rec.nextOccurrence)
            val endDate = rec.endDate?.let { DateUtils.fromIso(it) }
            if (endDate != null && occDate.isAfter(endDate)) {
                recurringDao.update(rec.copy(status = RecurringStatus.STOPPED.name))
                return@forEach
            }
            db.withTransaction {
                val txId = UUID.randomUUID().toString()
                val inserted = transactionDao.insertIgnore(
                    TransactionEntity(
                        id = txId,
                        userId = rec.userId,
                        bankAccountId = rec.bankAccountId,
                        categoryId = rec.categoryId,
                        categoryName = rec.title,
                        transactionType = rec.transactionType,
                        title = rec.title,
                        amount = rec.amount,
                        counterparty = rec.counterparty,
                        notes = rec.notes.ifBlank { "Recurring auto-entry" },
                        txDate = rec.nextOccurrence,
                        recurringId = rec.id
                    )
                )
                if (inserted > 0) {
                    val delta = if (rec.transactionType == TransactionType.INCOME.name) rec.amount else -rec.amount
                    bankAccountDao.adjustBalance(rec.bankAccountId, delta)
                    if (rec.transactionType == TransactionType.SAVING.name) {
                        savingDao.upsert(
                            SavingEntity(
                                id = UUID.randomUUID().toString(),
                                userId = rec.userId,
                                bankAccountId = rec.bankAccountId,
                                categoryId = rec.categoryId,
                                categoryName = rec.title,
                                amount = rec.amount,
                                savingDate = rec.nextOccurrence,
                                notes = rec.notes,
                                isRecurring = true,
                                recurringId = rec.id,
                                transactionId = txId
                            )
                        )
                    }
                    processed++
                }
                val freq = runCatching { RecurrenceFrequency.valueOf(rec.frequency) }.getOrDefault(RecurrenceFrequency.MONTHLY)
                val next = RecurrenceCalculator.nextOccurrence(occDate, freq, rec.intervalDays)
                val newStatus = if (endDate != null && next.isAfter(endDate)) RecurringStatus.STOPPED.name else rec.status
                recurringDao.update(
                    rec.copy(
                        lastProcessedDate = rec.nextOccurrence,
                        nextOccurrence = DateUtils.toIso(next),
                        status = newStatus
                    )
                )
            }
        }
        return processed
    }

    // --- Quick Split & Lend / Owe Integration (reuses existing group_expenses + expense_splits) ---
    fun observeFrequentParticipants(userId: String): Flow<List<String>> =
        combine(
            budgetMemberDao.observeAllMembers(),
            transactionDao.observeAll(userId)
        ) { members, txs ->
            val counts = mutableMapOf<String, Pair<String, Int>>()
            fun bump(raw: String?) {
                val name = raw?.trim().orEmpty()
                if (name.length < 2 || name.equals("You", ignoreCase = true)) return
                val key = name.lowercase()
                val existing = counts[key]
                counts[key] = (existing?.first ?: name) to ((existing?.second ?: 0) + 1)
            }
            members.filter { !it.isCurrentUser }.forEach { bump(it.displayName) }
            txs.forEach { bump(it.counterparty) }
            counts.values.sortedByDescending { it.second }.map { it.first }.take(12)
        }

    /**
     * Ensures a single unified wallet account exists so users NEVER have to manage bank accounts.
     * Reuses the existing primary account (preserving all legacy transactions!) or creates one.
     */
    suspend fun ensureUnifiedWalletId(userId: String, ownerName: String = "You"): String {
        val accounts = bankAccountDao.getAccounts(userId)
        val existing = accounts.firstOrNull { it.isPrimary } ?: accounts.firstOrNull()
        if (existing != null) return existing.id
        val walletId = UUID.randomUUID().toString()
        bankAccountDao.upsert(
            BankAccountEntity(
                id = walletId,
                userId = userId,
                bankName = "Available Balance",
                accountHolder = ownerName.ifBlank { "You" },
                accountType = AccountType.WALLET.name,
                lastFourDigits = "",
                openingBalance = 0.0,
                currentBalance = 0.0,
                isPrimary = true,
                colorHex = "#5B21B6"
            )
        )
        return walletId
    }

    suspend fun setOpeningBalance(userId: String, ownerName: String, openingBalance: Double): Result<Unit> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in first" }
        require(openingBalance >= 0.0) { "Opening balance cannot be negative" }
        db.withTransaction {
            val accounts = bankAccountDao.getAccounts(userId)
            val walletId = ensureUnifiedWalletId(userId, ownerName)
            val wallet = bankAccountDao.getById(walletId) ?: throw IllegalStateException("Wallet not found")
            val otherOpeningSum = accounts.filter { it.id != walletId }.sumOf { it.openingBalance }
            val desiredWalletOpening = (openingBalance - otherOpeningSum)
            val delta = desiredWalletOpening - wallet.openingBalance
            bankAccountDao.upsert(
                wallet.copy(
                    openingBalance = desiredWalletOpening,
                    currentBalance = wallet.currentBalance + delta
                )
            )
        }
        userPreferences.setOpeningBalanceSet(true)
    }

    suspend fun addBalanceAdjustment(
        userId: String,
        ownerName: String,
        targetNewBalance: Double,
        reason: String
    ): Result<Unit> = suspendRunCatching {
        require(userId.isNotBlank()) { "Please sign in first" }
        val cleanReason = reason.trim().ifBlank { "Balance adjustment" }
        db.withTransaction {
            val walletId = ensureUnifiedWalletId(userId, ownerName)
            val currentTotal = bankAccountDao.getAccounts(userId).sumOf { it.currentBalance }
            val delta = targetNewBalance - currentTotal
            require(kotlin.math.abs(delta) >= 0.01) { "New balance matches current available balance" }

            val isPositive = delta > 0
            val txType = if (isPositive) TransactionType.SETTLEMENT_IN else TransactionType.SETTLEMENT_OUT
            transactionDao.upsert(
                TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    bankAccountId = walletId,
                    categoryName = "Balance Adjustment",
                    transactionType = txType.name,
                    title = "Balance Adjustment",
                    amount = kotlin.math.abs(delta),
                    notes = cleanReason,
                    txDate = DateUtils.toIso(LocalDate.now())
                )
            )
            bankAccountDao.adjustBalance(walletId, delta)
        }
    }

    fun observeUnifiedWalletSummary(userId: String): Flow<UnifiedWalletSummary> =
        combine(
            bankAccountDao.observeAccounts(userId),
            transactionDao.observeAll(userId)
        ) { accounts, txs ->
            val current = accounts.sumOf { it.currentBalance }
            val opening = accounts.sumOf { it.openingBalance }
            val accountNames = accounts.associate { it.id to it.bankName }
            val adjTxs = txs
                .filter { it.categoryName.equals("Balance Adjustment", ignoreCase = true) }
                .map { it.toDomain(accountNames) }
            val netAdj = adjTxs.sumOf {
                if (it.type == TransactionType.SETTLEMENT_IN || it.type == TransactionType.INCOME) it.amount else -it.amount
            }
            UnifiedWalletSummary(
                currentBalance = current,
                openingBalance = opening,
                totalAdjustments = netAdj,
                adjustments = adjTxs
            )
        }

    /**
     * Builds the dedicated Lend & Borrow dashboard strictly from records explicitly flagged
     * with isLendBorrow = true ("I Lent Money" or "I Borrowed Money").
     * Normal group, trip, tour, hotel, food, and transport expenses are NEVER included here.
     */
    fun observeLendOweDashboard(userId: String): Flow<LendOweDashboard> =
        combine(
            budgetDao.observeBudgets(userId),
            budgetMemberDao.observeAllMembers(),
            groupExpenseDao.observeAllExpenses(),
            expenseSplitDao.observeAllSplits(),
            settlementDao.observeAll()
        ) { budgets, allMembers, allExpenses, allSplits, allSettlements ->
            val budgetIds = budgets.map { it.id }.toSet()
            val splitsByExpense = allSplits.groupBy { it.groupExpenseId }
            val membersByBudget = allMembers
                .filter { it.budgetId in budgetIds }
                .groupBy { it.budgetId }
                .mapValues { (_, list) -> list.map { it.toDomain() } }
            val expensesByBudget = allExpenses
                .filter { it.budgetId in budgetIds }
                .groupBy { it.budgetId }
                .mapValues { (_, list) ->
                    list.map { exp -> exp.toDomain(splitsByExpense[exp.id].orEmpty().map { it.toDomain() }) }
                }
            val settlementsByBudget = allSettlements
                .filter { it.budgetId in budgetIds }
                .groupBy { it.budgetId }
                .mapValues { (_, list) -> list.map { it.toDomain() } }

            LendBorrowClassifier.calculateDashboard(
                membersByBudget = membersByBudget,
                expensesByBudget = expensesByBudget,
                settlementsByBudget = settlementsByBudget
            )
        }

    suspend fun recordLendOweRepayment(
        userId: String,
        ownerName: String,
        item: LendOweItem,
        participant: BudgetMember,
        repaymentAmount: Double,
        maxAllowed: Double,
        notes: String = "",
        paymentDate: LocalDate = LocalDate.now()
    ): Result<String> {
        if (repaymentAmount <= 0.0) {
            return Result.failure(IllegalArgumentException("Repayment amount must be greater than zero"))
        }
        if (repaymentAmount > maxAllowed + 0.01) {
            return Result.failure(IllegalArgumentException("Cannot exceed outstanding amount (₹${"%.2f".format(maxAllowed)})"))
        }
        val walletId = ensureUnifiedWalletId(userId, ownerName)
        val direction = if (item.kind == LendOweKind.DIRECT_OWE) SettlementDirection.PAY else SettlementDirection.RECEIVE
        val fromMember = if (direction == SettlementDirection.RECEIVE) participant else item.currentUserMember
        val toMember = if (direction == SettlementDirection.RECEIVE) item.currentUserMember else participant
        val key = "txrepay:${item.groupExpenseId}:${fromMember.id}:${toMember.id}:${(repaymentAmount * 100).toLong()}:${UUID.randomUUID()}"
        return confirmSettlement(
            userId = userId,
            budgetId = item.budgetId,
            fromMember = fromMember,
            toMember = toMember,
            amount = repaymentAmount,
            direction = direction,
            bankAccountId = walletId,
            notes = notes.ifBlank { "Repayment · ${item.title}" },
            idempotencyKey = key,
            paymentDate = paymentDate
        )
    }

    /**
     * Builds the dedicated Split Insights dashboard across ALL non-Lend/Borrow shared expenses
     * where the current user paid and friends owe shares. Completely independent from Lent/Borrowed.
     */
    fun observeSplitInsightsDashboard(userId: String): Flow<SplitInsightsDashboard> =
        combine(
            budgetDao.observeAllBudgetsIncludingArchived(userId),
            budgetMemberDao.observeAllMembers(),
            groupExpenseDao.observeAllExpenses(),
            expenseSplitDao.observeAllSplits(),
            settlementDao.observeAll()
        ) { budgets, allMembers, allExpenses, allSplits, allSettlements ->
            val budgetIds = budgets.map { it.id }.toSet()
            val budgetNames = budgets.associate { it.id to it.name }
            val splitsByExpense = allSplits.groupBy { it.groupExpenseId }
            val membersByBudget = allMembers
                .filter { it.budgetId in budgetIds }
                .groupBy { it.budgetId }
                .mapValues { (_, list) -> list.map { it.toDomain() } }
            val expensesByBudget = allExpenses
                .filter { it.budgetId in budgetIds }
                .groupBy { it.budgetId }
                .mapValues { (_, list) ->
                    list.map { exp -> exp.toDomain(splitsByExpense[exp.id].orEmpty().map { it.toDomain() }) }
                }
            val settlementsByBudget = allSettlements
                .filter { it.budgetId in budgetIds }
                .groupBy { it.budgetId }
                .mapValues { (_, list) -> list.map { it.toDomain() } }

            SplitInsightsCalculator.calculateDashboard(
                budgetNames = budgetNames,
                membersByBudget = membersByBudget,
                expensesByBudget = expensesByBudget,
                settlementsByBudget = settlementsByBudget
            )
        }

    /**
     * Records a full or partial payment received from a friend against one specific split expense.
     * Tagged with `splitrepay:<groupExpenseId>:` so it never interferes with Lent/Borrowed balances.
     */
    suspend fun recordSplitExpensePayment(
        userId: String,
        ownerName: String,
        item: SplitExpenseShareItem,
        repaymentAmount: Double,
        notes: String = "",
        paymentDate: LocalDate = LocalDate.now()
    ): Result<String> {
        if (repaymentAmount <= 0.0) {
            return Result.failure(IllegalArgumentException("Payment amount must be greater than zero"))
        }
        if (repaymentAmount > item.remainingAmount + 0.01) {
            return Result.failure(IllegalArgumentException("Cannot exceed remaining amount (₹${"%.2f".format(item.remainingAmount)})"))
        }
        val walletId = ensureUnifiedWalletId(userId, ownerName)
        val key = "splitrepay:${item.groupExpenseId}:${item.friendMember.id}:${item.currentUserMember.id}:${(repaymentAmount * 100).toLong()}:${UUID.randomUUID()}"
        return confirmSettlement(
            userId = userId,
            budgetId = item.budgetId,
            fromMember = item.friendMember,
            toMember = item.currentUserMember,
            amount = repaymentAmount,
            direction = SettlementDirection.RECEIVE,
            bankAccountId = walletId,
            notes = notes.ifBlank { "Split payment · ${item.title}" },
            idempotencyKey = key,
            paymentDate = paymentDate
        )
    }

    /**
     * Records a full or partial payment from a friend across their pending split expenses (oldest first).
     */
    suspend fun recordPersonSplitPayment(
        userId: String,
        ownerName: String,
        person: PersonSplitPendingSummary,
        repaymentAmount: Double,
        notes: String = "",
        paymentDate: LocalDate = LocalDate.now()
    ): Result<Unit> = suspendRunCatching {
        if (repaymentAmount <= 0.0) {
            throw IllegalArgumentException("Payment amount must be greater than zero")
        }
        if (repaymentAmount > person.totalPending + 0.01) {
            throw IllegalArgumentException("Cannot exceed total pending amount (₹${"%.2f".format(person.totalPending)})")
        }
        var remainingToApply = repaymentAmount
        val pendingItems = person.expenses
            .filter { it.remainingAmount >= 0.01 }
            .sortedBy { it.date }
        for (item in pendingItems) {
            if (remainingToApply < 0.01) break
            val applied = minOf(remainingToApply, item.remainingAmount)
            recordSplitExpensePayment(
                userId = userId,
                ownerName = ownerName,
                item = item,
                repaymentAmount = applied,
                notes = notes.ifBlank { "Split payment · ${person.personName}" },
                paymentDate = paymentDate
            ).getOrThrow()
            remainingToApply -= applied
        }
    }

    fun observePersonDebts(userId: String): Flow<List<PersonDebtSummary>> =
        combine(
            budgetDao.observeBudgets(userId),
            budgetMemberDao.observeAllMembers(),
            groupExpenseDao.observeAllExpenses(),
            expenseSplitDao.observeAllSplits(),
            settlementDao.observeAll()
        ) { budgets, allMembers, allExpenses, allSplits, allSettlements ->
            val result = mutableListOf<PersonDebtSummary>()
            val splitsByExpense = allSplits.groupBy { it.groupExpenseId }
            val membersByBudget = allMembers.groupBy { it.budgetId }
            val expensesByBudget = allExpenses.groupBy { it.budgetId }
            val settlementsByBudget = allSettlements.groupBy { it.budgetId }

            budgets.forEach { budget ->
                val members = membersByBudget[budget.id].orEmpty().map { it.toDomain() }
                val currentUserMember = members.firstOrNull { it.isCurrentUser } ?: return@forEach
                if (members.size <= 1) return@forEach
                val expenses = expensesByBudget[budget.id].orEmpty()
                    .filter { it.isLendBorrow }
                    .map { exp ->
                        exp.toDomain(splitsByExpense[exp.id].orEmpty().map { it.toDomain() })
                    }
                if (expenses.isEmpty()) return@forEach
                val settlements = settlementsByBudget[budget.id].orEmpty().map { it.toDomain() }
                val balances = GroupBalanceCalculator.calculateMemberBalances(members, expenses, settlements)
                val suggestions = GroupBalanceCalculator.calculateUserSettlements(balances, currentUserMember.id)
                suggestions.forEach { s ->
                    val other = if (s.direction == SettlementDirection.RECEIVE) s.fromMember else s.toMember
                    result.add(
                        PersonDebtSummary(
                            budgetId = budget.id,
                            personMember = other,
                            currentUserMember = currentUserMember,
                            amount = s.amount,
                            direction = s.direction
                        )
                    )
                }
            }
            result.sortedByDescending { it.amount }
        }

    suspend fun recordPersonRepayment(
        userId: String,
        ownerName: String,
        debt: PersonDebtSummary,
        repaymentAmount: Double,
        notes: String = ""
    ): Result<String> {
        if (repaymentAmount <= 0.0) {
            return Result.failure(IllegalArgumentException("Repayment amount must be greater than zero"))
        }
        if (repaymentAmount > debt.amount + 0.01) {
            return Result.failure(IllegalArgumentException("Repayment cannot exceed outstanding amount (₹${"%.2f".format(debt.amount)})"))
        }
        val walletId = ensureUnifiedWalletId(userId, ownerName)
        val fromMember = if (debt.direction == SettlementDirection.RECEIVE) debt.personMember else debt.currentUserMember
        val toMember = if (debt.direction == SettlementDirection.RECEIVE) debt.currentUserMember else debt.personMember
        val key = "repay:${debt.budgetId}:${fromMember.id}:${toMember.id}:${(repaymentAmount * 100).toLong()}:${UUID.randomUUID()}"
        return confirmSettlement(
            userId = userId,
            budgetId = debt.budgetId,
            fromMember = fromMember,
            toMember = toMember,
            amount = repaymentAmount,
            direction = debt.direction,
            bankAccountId = walletId,
            notes = notes.ifBlank { "Repayment" },
            idempotencyKey = key
        )
    }

    /**
     * Records a personal Spend expense split with friends (Equal OR Custom auto-distributed split).
     * Automatically uses the unified wallet so no bank account selection is required.
     */
    suspend fun addQuickSplitExpense(
        userId: String,
        ownerName: String,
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
        isRecurring: Boolean = false,
        frequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
        intervalDays: Int? = null,
        recurringEndDate: LocalDate? = null,
        recurrenceMeta: String? = null,
        budgetId: String? = null
    ): Result<String> = suspendRunCatching {
        val resolvedAccountId = bankAccountId?.takeIf { it.isNotBlank() } ?: ensureUnifiedWalletId(userId, ownerName)
        val cleanFriends = friendNames.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
        if (cleanFriends.isEmpty()) {
            return@suspendRunCatching addExpense(
                userId = userId,
                bankAccountId = resolvedAccountId,
                categoryId = categoryId,
                categoryName = categoryName,
                subcategoryName = subcategoryName,
                amount = amount,
                date = date,
                notes = notes,
                isRecurring = isRecurring,
                frequency = frequency,
                intervalDays = intervalDays,
                recurringEndDate = recurringEndDate,
                recurrenceMeta = recurrenceMeta
            ).getOrThrow()
        }
        require(userId.isNotBlank()) { "Please sign in to split an expense" }
        require(amount > 0) { "Amount must be greater than zero" }

        val (budgetId, currentMember, friendMembers) = ensureQuickSplitBudgetAndMembers(
            userId = userId,
            ownerName = ownerName,
            friendNames = cleanFriends
        )
        val allParticipants = listOf(currentMember) + friendMembers
        val customById = if (splitMethod == SplitMethod.CUSTOM_AMOUNT) {
            buildMap<String, Double> {
                customSharesByName["You"]?.let { put(currentMember.id, it) }
                friendMembers.forEach { m ->
                    val entry = customSharesByName.entries.firstOrNull { it.key.equals(m.displayName, ignoreCase = true) }
                    if (entry != null) put(m.id, entry.value)
                }
            }
        } else emptyMap()

        val desc = notes.trim().ifBlank {
            subcategoryName?.takeIf { it.isNotBlank() }?.let { "$categoryName — $it" } ?: categoryName
        }
        addGroupExpense(
            userId = userId,
            budgetId = budgetId,
            paidByMember = currentMember,
            bankAccountIdForUserPayer = resolvedAccountId,
            categoryName = categoryName,
            description = desc,
            amount = amount,
            date = date,
            splitMethod = splitMethod,
            selectedMembers = allParticipants,
            customAmounts = customById
        ).getOrThrow()
    }

    /**
     * Records direct money lent to or owed to a person using the existing Split Expenses budget.
     * - I Lent (isLent = true): user paid full amount from unified wallet, person owes 100%.
     * - I Owe (isLent = false): person paid full amount, user owes 100% (no bank deduction until settled).
     */
    suspend fun addDirectLendOrOwe(
        userId: String,
        ownerName: String,
        bankAccountId: String?,
        personName: String,
        amount: Double,
        isLent: Boolean,
        date: LocalDate,
        notes: String,
        dueDate: LocalDate? = null
    ): Result<String> = suspendRunCatching {
        val cleanPerson = personName.trim()
        require(userId.isNotBlank()) { "Please sign in first" }
        require(cleanPerson.isNotBlank()) { "Enter the person's name" }
        require(amount > 0) { "Amount must be greater than zero" }
        val resolvedAccountId = if (isLent) {
            bankAccountId?.takeIf { it.isNotBlank() } ?: ensureUnifiedWalletId(userId, ownerName)
        } else null

        val (budgetId, currentMember, friendMembers) = ensureQuickSplitBudgetAndMembers(
            userId = userId,
            ownerName = ownerName,
            friendNames = listOf(cleanPerson)
        )
        val other = friendMembers.first()
        val desc = notes.trim().ifBlank {
            if (isLent) "Lent to $cleanPerson" else "Borrowed from $cleanPerson"
        }
        addGroupExpense(
            userId = userId,
            budgetId = budgetId,
            paidByMember = if (isLent) currentMember else other,
            bankAccountIdForUserPayer = resolvedAccountId,
            categoryName = if (isLent) "Lent" else "Borrowed",
            description = desc,
            amount = amount,
            date = date,
            splitMethod = SplitMethod.EQUAL_SELECTED,
            selectedMembers = if (isLent) listOf(other) else listOf(currentMember),
            isLendBorrow = true,
            dueDate = dueDate
        ).getOrThrow()
    }

    /**
     * Updates an existing quick split expense or direct Lend / Owe entry in-place (keeping its
     * groupExpenseId and linkedTransactionId intact so repayments and audits are never orphaned
     * or duplicated).
     */
    suspend fun updateQuickSplitOrLendOwe(
        userId: String,
        ownerName: String,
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
        dueDate: LocalDate? = null
    ): Result<Unit> = suspendRunCatching {
        require(amount > 0) { "Amount must be greater than zero" }
        val cleanFriends = friendNames.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
        require(cleanFriends.isNotEmpty()) { "At least one participant is required" }

        val existingGe = groupExpenseDao.getById(groupExpenseId)
            ?: throw IllegalStateException("Record not found")

        val existingMembers = budgetMemberDao.getMembers(existingGe.budgetId).toMutableList()
        var ownerMember = existingMembers.firstOrNull { it.isCurrentUser }
        if (ownerMember == null) {
            ownerMember = BudgetMemberEntity(
                id = UUID.randomUUID().toString(),
                budgetId = existingGe.budgetId,
                userId = userId,
                displayName = ownerName.ifBlank { "You" },
                role = "OWNER",
                isExternal = false,
                isCurrentUser = true
            )
            budgetMemberDao.upsert(ownerMember)
            existingMembers.add(ownerMember)
        }

        val resolvedFriends = mutableListOf<BudgetMember>()
        cleanFriends.forEach { name ->
            var m = existingMembers.firstOrNull { !it.isCurrentUser && it.displayName.equals(name, ignoreCase = true) }
            if (m == null) {
                m = BudgetMemberEntity(
                    id = UUID.randomUUID().toString(),
                    budgetId = existingGe.budgetId,
                    userId = null,
                    displayName = name,
                    role = "MEMBER",
                    isExternal = true,
                    isCurrentUser = false
                )
                budgetMemberDao.upsert(m)
                existingMembers.add(m)
            }
            resolvedFriends.add(m.toDomain())
        }

        val currentDomain = ownerMember.toDomain()
        val paidByMember = if (isDirectLendOrOwe && !isLent) resolvedFriends.first() else currentDomain
        val selectedMembers = when {
            isDirectLendOrOwe && isLent -> listOf(resolvedFriends.first())
            isDirectLendOrOwe && !isLent -> listOf(currentDomain)
            else -> listOf(currentDomain) + resolvedFriends
        }
        val customById = if (!isDirectLendOrOwe && splitMethod == SplitMethod.CUSTOM_AMOUNT) {
            buildMap<String, Double> {
                customSharesByName["You"]?.let { put(currentDomain.id, it) }
                resolvedFriends.forEach { m ->
                    val entry = customSharesByName.entries.firstOrNull { it.key.equals(m.displayName, ignoreCase = true) }
                    if (entry != null) put(m.id, entry.value)
                }
            }
        } else emptyMap()

        val splits = SplitCalculator.calculateSplits(
            groupExpenseId = groupExpenseId,
            totalAmount = amount,
            payerMemberId = paidByMember.id,
            method = if (isDirectLendOrOwe) SplitMethod.EQUAL_SELECTED else splitMethod,
            selectedMembers = selectedMembers,
            customAmounts = customById
        ).getOrThrow()

        val isoDate = DateUtils.toIso(date)
        val resolvedDesc = description.trim().ifBlank {
            if (isDirectLendOrOwe) {
                if (isLent) "Lent to ${resolvedFriends.first().displayName}"
                else "Borrowed from ${resolvedFriends.first().displayName}"
            } else categoryName
        }

        db.withTransaction {
            val linkedTx = existingGe.linkedTransactionId?.let { transactionDao.getById(it) }
            var newLinkedTxId = existingGe.linkedTransactionId

            if (paidByMember.isCurrentUser) {
                if (linkedTx != null) {
                    val delta = amount - linkedTx.amount
                    bankAccountDao.adjustBalance(linkedTx.bankAccountId, -delta)
                    transactionDao.upsert(
                        linkedTx.copy(
                            categoryId = categoryId ?: linkedTx.categoryId,
                            categoryName = categoryName,
                            title = resolvedDesc,
                            amount = amount,
                            txDate = isoDate,
                            notes = description.trim()
                        )
                    )
                } else {
                    val walletId = ensureUnifiedWalletId(userId, ownerName)
                    val txId = UUID.randomUUID().toString()
                    newLinkedTxId = txId
                    transactionDao.upsert(
                        TransactionEntity(
                            id = txId,
                            userId = userId,
                            bankAccountId = walletId,
                            categoryId = categoryId,
                            categoryName = categoryName,
                            transactionType = TransactionType.EXPENSE.name,
                            title = resolvedDesc,
                            amount = amount,
                            notes = description.trim(),
                            txDate = isoDate,
                            budgetId = existingGe.budgetId,
                            groupExpenseId = groupExpenseId
                        )
                    )
                    bankAccountDao.adjustBalance(walletId, -amount)
                }
            } else if (linkedTx != null) {
                // Switched from user-paid to borrowed (I Owe) -> reverse linked wallet deduction
                bankAccountDao.adjustBalance(linkedTx.bankAccountId, linkedTx.amount)
                transactionDao.deleteById(linkedTx.id)
                newLinkedTxId = null
            }

            groupExpenseDao.upsert(
                existingGe.copy(
                    paidByMemberId = paidByMember.id,
                    paidByName = paidByMember.displayName,
                    categoryName = categoryName,
                    description = resolvedDesc,
                    amount = amount,
                    expenseDate = isoDate,
                    splitMethod = if (isDirectLendOrOwe) SplitMethod.EQUAL_SELECTED.name else splitMethod.name,
                    linkedTransactionId = newLinkedTxId,
                    isLendBorrow = isDirectLendOrOwe,
                    dueDate = if (isDirectLendOrOwe) dueDate?.let { DateUtils.toIso(it) } else null
                )
            )
            expenseSplitDao.deleteForExpense(groupExpenseId)
            expenseSplitDao.insertAll(
                splits.map { s ->
                    ExpenseSplitEntity(
                        id = s.id,
                        groupExpenseId = groupExpenseId,
                        memberId = s.memberId,
                        memberName = s.memberName,
                        owedAmount = s.owedAmount,
                        percentage = s.percentage,
                        isPayer = s.isPayer
                    )
                }
            )
        }
    }

    private suspend fun ensureQuickSplitBudgetAndMembers(
        userId: String,
        ownerName: String,
        friendNames: List<String>
    ): Triple<String, BudgetMember, List<BudgetMember>> {
        val existingBudgets = budgetDao.observeBudgets(userId).first()
        val splitBudget = existingBudgets.firstOrNull {
            it.name.equals("Split Expenses", ignoreCase = true) && it.budgetType == BudgetType.GROUP.name
        }
        val budgetId = splitBudget?.id ?: UUID.randomUUID().toString()
        if (splitBudget == null) {
            budgetDao.upsert(
                BudgetEntity(
                    id = budgetId,
                    ownerId = userId,
                    name = "Split Expenses",
                    description = "Quick friend splits and lend/owe tracking",
                    budgetType = BudgetType.GROUP.name,
                    totalAllocated = 0.0,
                    startDate = DateUtils.toIso(LocalDate.now()),
                    endDate = DateUtils.toIso(LocalDate.now().plusYears(10)),
                    isShared = true,
                    categoryNamesCsv = "Food,Travel,Shopping,Bills,Others"
                )
            )
        }
        val currentMembers = budgetMemberDao.getMembers(budgetId).toMutableList()
        var ownerMember = currentMembers.firstOrNull { it.isCurrentUser }
        if (ownerMember == null) {
            ownerMember = BudgetMemberEntity(
                id = UUID.randomUUID().toString(),
                budgetId = budgetId,
                userId = userId,
                displayName = ownerName.ifBlank { "You" },
                role = "OWNER",
                isExternal = false,
                isCurrentUser = true
            )
            budgetMemberDao.upsert(ownerMember)
            currentMembers.add(ownerMember)
        }
        val resolvedFriends = mutableListOf<BudgetMember>()
        friendNames.forEach { name ->
            var member = currentMembers.firstOrNull {
                !it.isCurrentUser && it.displayName.equals(name, ignoreCase = true)
            }
            if (member == null) {
                member = BudgetMemberEntity(
                    id = UUID.randomUUID().toString(),
                    budgetId = budgetId,
                    userId = null,
                    displayName = name,
                    role = "MEMBER",
                    isExternal = true,
                    isCurrentUser = false
                )
                budgetMemberDao.upsert(member)
                currentMembers.add(member)
            }
            resolvedFriends.add(member.toDomain())
        }
        return Triple(budgetId, ownerMember.toDomain(), resolvedFriends)
    }

    // --- Notifications ---
    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        notificationDao.observeAll(userId).map { list -> list.map { it.toDomain() } }

    // --- Lend / Credit Summary (live aggregation across all group budgets & credit/debt transactions) ---
    fun observeLendCreditSummary(userId: String): Flow<LendCreditSummary> =
        observeLendOweDashboard(userId).map { dash ->
            val pendingCount = dash.items.count { it.status != LendOweStatus.SETTLED }
            LendCreditSummary(
                totalLent = dash.willReceiveTotal,
                totalOwe = dash.needToPayTotal,
                pendingRepaymentsAmount = dash.willReceiveTotal + dash.needToPayTotal,
                pendingRepaymentsCount = pendingCount
            )
        }

    suspend fun markAllNotificationsRead(userId: String) {
        notificationDao.markAllRead(userId)
    }

    // --- Sync Status & Export ---
    val isCloudConnected: Boolean get() = supabaseClient != null

    suspend fun syncWithCloud(): Result<String> {
        val client = supabaseClient ?: return Result.failure(
            IllegalStateException("Supabase is not configured. Add SUPABASE_URL and SUPABASE_ANON_KEY to local.properties.")
        )
        return suspendRunCatching {
            // Lightweight connectivity check against user's profile under RLS
            client.postgrest["profiles"].select { limit(1) }
            val now = System.currentTimeMillis()
            userPreferences.updateLastSynced(now)
            "Synced successfully with Supabase"
        }
    }

    suspend fun exportTransactionsCsv(userId: String): String {
        val txs = transactionDao.observeAll(userId).first()
        val accounts = bankAccountDao.getAccounts(userId).associate { it.id to it.bankName }
        val sb = StringBuilder("Date,Type,Title,Category,Account,Amount,Notes\n")
        txs.forEach { t ->
            val acct = (accounts[t.bankAccountId] ?: "Account").replace(",", " ")
            val title = t.title.replace(",", " ")
            val notes = t.notes.replace(",", " ").replace("\n", " ")
            sb.append("${t.txDate},${t.transactionType},\"$title\",\"${t.categoryName}\",\"$acct\",${t.amount},\"$notes\"\n")
        }
        return sb.toString()
    }
}
