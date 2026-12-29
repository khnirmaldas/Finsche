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
        NotificationEntity::class,
        GroupInvitationEntity::class
    ],
    version = 4,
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
    abstract fun groupInvitationDao(): GroupInvitationDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE group_expenses ADD COLUMN isLendBorrow INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE group_expenses ADD COLUMN dueDate TEXT")
                // Backfill ONLY records that were explicitly saved via I Lent / I Borrowed
                // inside the internal 'Split Expenses' container. Group, tour, trip, hotel,
                // food, and transport expenses strictly remain isLendBorrow = 0.
                db.execSQL(
                    """
                    UPDATE group_expenses
                    SET isLendBorrow = 1
                    WHERE categoryName IN ('Lent', 'Borrowed')
                      AND budgetId IN (
                          SELECT id FROM budgets
                          WHERE LOWER(name) = 'split expenses' AND budgetType = 'GROUP'
                      )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `group_invitations` (
                        `id` TEXT NOT NULL,
                        `budgetId` TEXT NOT NULL,
                        `token` TEXT NOT NULL,
                        `createdByUserId` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `expiresAtMs` INTEGER NOT NULL,
                        `isRevoked` INTEGER NOT NULL,
                        `acceptedCount` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_group_invitations_budgetId` ON `group_invitations` (`budgetId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_group_invitations_token` ON `group_invitations` (`token`)")
            }
        }
    }
}
