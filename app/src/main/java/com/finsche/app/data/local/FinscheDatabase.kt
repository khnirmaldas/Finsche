package com.finsche.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProfileEntity::class,
        BankAccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        SavingEntity::class,
        TransferEntity::class,
        BudgetEntity::class,
        BudgetMemberEntity::class,
        GroupExpenseEntity::class,
        ExpenseSplitEntity::class,
        SettlementEntity::class,
        RecurringTransactionEntity::class,
        NotificationEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FinscheDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun bankAccountDao(): BankAccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun savingDao(): SavingDao
    abstract fun transferDao(): TransferDao
    abstract fun budgetDao(): BudgetDao
    abstract fun budgetMemberDao(): BudgetMemberDao
    abstract fun groupExpenseDao(): GroupExpenseDao
    abstract fun expenseSplitDao(): ExpenseSplitDao
    abstract fun settlementDao(): SettlementDao
    abstract fun recurringDao(): RecurringDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE budgets ADD COLUMN period TEXT NOT NULL DEFAULT 'MONTHLY'")
                db.execSQL("ALTER TABLE budgets ADD COLUMN repeatEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE budgets ADD COLUMN personalAllocated REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE budgets ADD COLUMN currencySymbol TEXT NOT NULL DEFAULT '₹'")
                db.execSQL("ALTER TABLE budgets ADD COLUMN eventCategory TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE budget_members ADD COLUMN plannedBudget REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE group_expenses ADD COLUMN expenseScope TEXT NOT NULL DEFAULT 'GROUP'")
            }
        }
    }
}
