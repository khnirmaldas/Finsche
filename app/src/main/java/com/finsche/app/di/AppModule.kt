package com.finsche.app.di

import android.content.Context
import androidx.room.Room
import com.finsche.app.core.supabase.SupabaseConfig
import com.finsche.app.data.local.BankAccountDao
import com.finsche.app.data.local.BudgetDao
import com.finsche.app.data.local.BudgetMemberDao
import com.finsche.app.data.local.CategoryDao
import com.finsche.app.data.local.ExpenseSplitDao
import com.finsche.app.data.local.FinscheDatabase
import com.finsche.app.data.local.GroupExpenseDao
import com.finsche.app.data.local.GroupInvitationDao
import com.finsche.app.data.local.NotificationDao
import com.finsche.app.data.local.ProfileDao
import com.finsche.app.data.local.RecurringDao
import com.finsche.app.data.local.SavingDao
import com.finsche.app.data.local.SettlementDao
import com.finsche.app.data.local.TransactionDao
import com.finsche.app.data.local.TransferDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSupabaseClient(): SupabaseClient? = SupabaseConfig.createClientIfConfigured()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FinscheDatabase {
        return Room.databaseBuilder(
            context,
            FinscheDatabase::class.java,
            "finsche_local.db"
        ).addMigrations(
            FinscheDatabase.MIGRATION_1_2,
            FinscheDatabase.MIGRATION_2_3,
            FinscheDatabase.MIGRATION_3_4
        )
            .fallbackToDestructiveMigration(false)
            .build()
    }

    @Provides fun provideProfileDao(db: FinscheDatabase): ProfileDao = db.profileDao()
    @Provides fun provideBankAccountDao(db: FinscheDatabase): BankAccountDao = db.bankAccountDao()
    @Provides fun provideCategoryDao(db: FinscheDatabase): CategoryDao = db.categoryDao()
    @Provides fun provideTransactionDao(db: FinscheDatabase): TransactionDao = db.transactionDao()
    @Provides fun provideSavingDao(db: FinscheDatabase): SavingDao = db.savingDao()
    @Provides fun provideTransferDao(db: FinscheDatabase): TransferDao = db.transferDao()
    @Provides fun provideBudgetDao(db: FinscheDatabase): BudgetDao = db.budgetDao()
    @Provides fun provideBudgetMemberDao(db: FinscheDatabase): BudgetMemberDao = db.budgetMemberDao()
    @Provides fun provideGroupExpenseDao(db: FinscheDatabase): GroupExpenseDao = db.groupExpenseDao()
    @Provides fun provideExpenseSplitDao(db: FinscheDatabase): ExpenseSplitDao = db.expenseSplitDao()
    @Provides fun provideSettlementDao(db: FinscheDatabase): SettlementDao = db.settlementDao()
    @Provides fun provideRecurringDao(db: FinscheDatabase): RecurringDao = db.recurringDao()
    @Provides fun provideNotificationDao(db: FinscheDatabase): NotificationDao = db.notificationDao()
    @Provides fun provideGroupInvitationDao(db: FinscheDatabase): GroupInvitationDao = db.groupInvitationDao()
}
