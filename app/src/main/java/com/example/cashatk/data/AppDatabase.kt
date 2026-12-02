package com.example.cashatk.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.cashatk.utils.CategoryIconHelper

@Database(entities = [Category::class, Transaction::class, Budget::class, Goal::class, Contribution::class, RecurringSchedule::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun goalDao(): GoalDao
    abstract fun contributionDao(): ContributionDao
    abstract fun recurringScheduleDao(): RecurringScheduleDao

    companion object {
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN type TEXT NOT NULL DEFAULT 'expense'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN recurring INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE TABLE IF NOT EXISTS budgets (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, categoryId INTEGER NOT NULL, month TEXT NOT NULL, limitPiastres INTEGER NOT NULL, FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_budgets_categoryId_month ON budgets (categoryId, month)")
                db.execSQL("CREATE TABLE IF NOT EXISTS goals (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, targetPiastres INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS contributions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, goalId INTEGER NOT NULL, amountPiastres INTEGER NOT NULL, date INTEGER NOT NULL, FOREIGN KEY(goalId) REFERENCES goals(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_contributions_goalId ON contributions (goalId)")
            }
        }
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN scheduleId INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN scheduledDay TEXT")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_transactions_scheduleId_scheduledDay ON transactions (scheduleId, scheduledDay)")
                db.execSQL("CREATE TABLE IF NOT EXISTS recurring_schedules (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, categoryId INTEGER NOT NULL, amountPiastres INTEGER NOT NULL, name TEXT NOT NULL, type TEXT NOT NULL, interval TEXT NOT NULL, every INTEGER NOT NULL, startDay TEXT NOT NULL, nextDay TEXT NOT NULL, endDay TEXT, active INTEGER NOT NULL, FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recurring_schedules_categoryId ON recurring_schedules (categoryId)")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            if (INSTANCE == null) {
                synchronized(AppDatabase::class) {
                    if (INSTANCE == null) {
                        val appContext = context.applicationContext
                        INSTANCE = Room.databaseBuilder(
                            appContext,
                            AppDatabase::class.java,
                            "cashatk_db"
                        )
                            .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                            .addCallback(object : Callback() {
                                override fun onCreate(db: SupportSQLiteDatabase) {
                                    super.onCreate(db)
                                    CategoryIconHelper.PREDEFINED_CATEGORIES.forEach { item ->
                                        db.execSQL(
                                            "INSERT OR IGNORE INTO categories (name, icon) VALUES (?, ?)",
                                            arrayOf(item.defaultTitle, item.iconName)
                                        )
                                    }
                                }
                            })
                            .build()
                    }
                }
            }
            return INSTANCE!!
        }
    }
}
