package com.finsche.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    fun observeProfile(id: String): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getProfile(id: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)
}

@Dao
interface BankAccountDao {
    @Query("SELECT * FROM bank_accounts WHERE userId = :userId AND isArchived = 0 ORDER BY isPrimary DESC, bankName ASC")
    fun observeAccounts(userId: String): Flow<List<BankAccountEntity>>

    @Query("SELECT * FROM bank_accounts WHERE userId = :userId AND isArchived = 0 ORDER BY isPrimary DESC, bankName ASC")
    suspend fun getAccounts(userId: String): List<BankAccountEntity>

    @Query("SELECT * FROM bank_accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BankAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: BankAccountEntity)

    @Query("UPDATE bank_accounts SET isPrimary = 0 WHERE userId = :userId")
    suspend fun clearPrimary(userId: String)

    @Query("UPDATE bank_accounts SET isPrimary = 1 WHERE id = :accountId AND userId = :userId")
    suspend fun setPrimary(accountId: String, userId: String)

    @Query("UPDATE bank_accounts SET currentBalance = currentBalance + :delta WHERE id = :accountId")
    suspend fun adjustBalance(accountId: String, delta: Double)

    @Query("UPDATE bank_accounts SET isArchived = 1, isPrimary = 0 WHERE id = :accountId")
    suspend fun archive(accountId: String)

    @Query("DELETE FROM bank_accounts WHERE id = :accountId")
    suspend fun deleteById(accountId: String)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE isSystem = 1 OR userId = :userId ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(userId: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE type = :type AND (isSystem = 1 OR userId = :userId) ORDER BY sortOrder ASC, name ASC")
    fun observeByType(userId: String, type: String): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    @Query("UPDATE categories SET name = :newName, iconName = :iconName, colorHex = :colorHex WHERE id = :id")
    suspend fun updateMeta(id: String, newName: String, iconName: String, colorHex: String)

    @Query("UPDATE categories SET name = :newName, iconName = :iconName, colorHex = :colorHex, parentId = :parentId WHERE id = :id")
    suspend fun updateDetails(id: String, newName: String, iconName: String, colorHex: String, parentId: String?)

    @Query("UPDATE categories SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: String, sortOrder: Int)

    @Query("SELECT * FROM categories WHERE parentId = :parentId ORDER BY sortOrder ASC, name ASC")
    suspend fun getChildren(parentId: String): List<CategoryEntity>

    @Query("SELECT MAX(sortOrder) FROM categories WHERE type = :type AND COALESCE(parentId, '') = COALESCE(:parentId, '')")
    suspend fun getMaxSortOrder(type: String, parentId: String?): Int?

    @Query("DELETE FROM categories WHERE id = :id AND isSystem = 0")
    suspend fun deleteCustom(id: String)

    @Query("DELETE FROM categories WHERE id = :id OR parentId = :id")
    suspend fun deleteByIdAndChildren(id: String)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY txDate DESC, createdAtMs DESC")
    fun observeAll(userId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE userId = :userId AND bankAccountId = :accountId ORDER BY txDate DESC, createdAtMs DESC")
    fun observeForAccount(userId: String, accountId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY txDate DESC, createdAtMs DESC LIMIT :limit")
    fun observeRecent(userId: String, limit: Int): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE transferId = :transferId")
    suspend fun getByTransferId(transferId: String): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions WHERE bankAccountId = :accountId")
    suspend fun countForAccount(accountId: String): Int

    @Query("SELECT * FROM transactions WHERE idempotencyKey = :key LIMIT 1")
    suspend fun getByIdempotencyKey(key: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM transactions WHERE transferId = :transferId")
    suspend fun deleteByTransferId(transferId: String)

    @Query("DELETE FROM transactions WHERE groupExpenseId = :groupExpenseId")
    suspend fun deleteByGroupExpenseId(groupExpenseId: String)
}

@Dao
interface SavingDao {
    @Query("SELECT * FROM savings WHERE userId = :userId ORDER BY savingDate DESC")
    fun observeAll(userId: String): Flow<List<SavingEntity>>

    @Query("SELECT * FROM savings WHERE transactionId = :txId LIMIT 1")
    suspend fun getByTransactionId(txId: String): SavingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavingEntity)

    @Query("DELETE FROM savings WHERE transactionId = :txId")
    suspend fun deleteByTransactionId(txId: String)
}

@Dao
interface TransferDao {
    @Query("SELECT * FROM transfers WHERE userId = :userId ORDER BY transferDate DESC")
    fun observeAll(userId: String): Flow<List<TransferEntity>>

    @Query("SELECT * FROM transfers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransferEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransferEntity)

    @Query("DELETE FROM transfers WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE ownerId = :userId AND isArchived = 0 ORDER BY createdAtMs DESC")
    fun observeBudgets(userId: String): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE ownerId = :userId ORDER BY isArchived ASC, createdAtMs DESC")
    fun observeAllBudgetsIncludingArchived(userId: String): Flow<List<BudgetEntity>>

    @Query("UPDATE budgets SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    fun observeBudget(id: String): Flow<BudgetEntity?>

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BudgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface BudgetMemberDao {
    @Query("SELECT * FROM budget_members WHERE budgetId = :budgetId ORDER BY isCurrentUser DESC, displayName ASC")
    fun observeMembers(budgetId: String): Flow<List<BudgetMemberEntity>>

    @Query("SELECT * FROM budget_members")
    fun observeAllMembers(): Flow<List<BudgetMemberEntity>>

    @Query("SELECT * FROM budget_members WHERE budgetId = :budgetId")
    suspend fun getMembers(budgetId: String): List<BudgetMemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(member: BudgetMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(members: List<BudgetMemberEntity>)

    @Query("SELECT * FROM budget_members WHERE id = :memberId LIMIT 1")
    suspend fun getById(memberId: String): BudgetMemberEntity?

    @Query("UPDATE budget_members SET plannedBudget = :plannedBudget WHERE id = :memberId")
    suspend fun updatePlannedBudget(memberId: String, plannedBudget: Double)

    @Query("UPDATE budget_members SET displayName = :displayName, plannedBudget = :plannedBudget WHERE id = :memberId")
    suspend fun updateDetails(memberId: String, displayName: String, plannedBudget: Double)

    @Query("UPDATE budget_members SET role = :role WHERE id = :memberId")
    suspend fun updateRole(memberId: String, role: String)

    @Query("DELETE FROM budget_members WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface GroupExpenseDao {
    @Query("SELECT * FROM group_expenses WHERE budgetId = :budgetId ORDER BY expenseDate DESC, createdAtMs DESC")
    fun observeExpenses(budgetId: String): Flow<List<GroupExpenseEntity>>

    @Query("SELECT * FROM group_expenses")
    fun observeAllExpenses(): Flow<List<GroupExpenseEntity>>

    @Query("SELECT * FROM group_expenses WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GroupExpenseEntity?

    @Query("SELECT * FROM group_expenses WHERE budgetId = :budgetId")
    suspend fun getExpensesForBudget(budgetId: String): List<GroupExpenseEntity>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM group_expenses WHERE budgetId = :budgetId")
    suspend fun getTotalSpentForBudget(budgetId: String): Double

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(expense: GroupExpenseEntity)

    @Query("DELETE FROM group_expenses WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ExpenseSplitDao {
    @Query("SELECT * FROM expense_splits WHERE groupExpenseId = :expenseId")
    suspend fun getSplitsForExpense(expenseId: String): List<ExpenseSplitEntity>

    @Query("SELECT * FROM expense_splits")
    fun observeAllSplits(): Flow<List<ExpenseSplitEntity>>

    @Query("SELECT * FROM expense_splits WHERE memberId = :memberId")
    suspend fun getSplitsForMember(memberId: String): List<ExpenseSplitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(splits: List<ExpenseSplitEntity>)

    @Query("DELETE FROM expense_splits WHERE groupExpenseId = :expenseId")
    suspend fun deleteForExpense(expenseId: String)
}

@Dao
interface SettlementDao {
    @Query("SELECT * FROM settlements WHERE budgetId = :budgetId ORDER BY createdAtMs DESC")
    fun observeForBudget(budgetId: String): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements WHERE budgetId = :budgetId")
    suspend fun getForBudget(budgetId: String): List<SettlementEntity>

    @Query("SELECT * FROM settlements ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements WHERE idempotencyKey = :key LIMIT 1")
    suspend fun getByIdempotencyKey(key: String): SettlementEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: SettlementEntity): Long
}

@Dao
interface GroupInvitationDao {
    @Query("SELECT * FROM group_invitations WHERE budgetId = :budgetId ORDER BY createdAtMs DESC")
    fun observeForBudget(budgetId: String): Flow<List<GroupInvitationEntity>>

    @Query("SELECT * FROM group_invitations WHERE budgetId = :budgetId AND isRevoked = 0 ORDER BY createdAtMs DESC LIMIT 1")
    suspend fun getLatestActiveForBudget(budgetId: String): GroupInvitationEntity?

    @Query("SELECT * FROM group_invitations WHERE token = :token LIMIT 1")
    suspend fun getByToken(token: String): GroupInvitationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(invitation: GroupInvitationEntity)

    @Query("UPDATE group_invitations SET isRevoked = 1 WHERE id = :id")
    suspend fun revoke(id: String)

    @Query("UPDATE group_invitations SET acceptedCount = acceptedCount + 1 WHERE id = :id")
    suspend fun incrementAccepted(id: String)
}

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring_transactions WHERE userId = :userId ORDER BY nextOccurrence ASC")
    fun observeAll(userId: String): Flow<List<RecurringTransactionEntity>>

    @Query("SELECT * FROM recurring_transactions WHERE userId = :userId AND status = 'ACTIVE' AND nextOccurrence <= :today")
    suspend fun getDue(userId: String, today: String): List<RecurringTransactionEntity>

    @Query("SELECT * FROM recurring_transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecurringTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecurringTransactionEntity)

    @Update
    suspend fun update(entity: RecurringTransactionEntity)

    @Query("DELETE FROM recurring_transactions WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllRead(userId: String)

    @Query("SELECT * FROM notifications WHERE userId = :userId AND title = :title AND message = :message LIMIT 1")
    suspend fun findExact(userId: String, title: String, message: String): NotificationEntity?

    @Query("DELETE FROM notifications WHERE userId = :userId")
    suspend fun clearAll(userId: String)
}
