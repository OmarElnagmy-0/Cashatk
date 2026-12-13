package com.example.cashatk.data.repository

import android.content.Context
import com.example.cashatk.data.AppDatabase
import com.example.cashatk.data.Budget
import com.example.cashatk.data.Category
import com.example.cashatk.data.Contribution
import com.example.cashatk.data.Goal
import com.example.cashatk.data.PreferenceHelper
import com.example.cashatk.data.RecurringSchedule
import com.example.cashatk.data.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

interface PipDataSource {
    fun setArabic(ar: Boolean)
    suspend fun getAllCategories(): List<Category>
    suspend fun getTransactionsInRange(start: Long, end: Long): List<Transaction>
    suspend fun insertTransaction(transaction: Transaction): Long
    suspend fun getBudgetsForMonth(month: String): List<Budget>
    suspend fun insertBudget(budget: Budget)
    suspend fun updateBudget(budget: Budget)
    suspend fun insertGoal(goal: Goal)
}

class CashatkRepository(context: Context) : PipDataSource {

    private val appContext = context.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val prefs = PreferenceHelper(appContext)
    private val appearancePrefs = appContext.getSharedPreferences("appearance", Context.MODE_PRIVATE)

    fun observeDatabaseChanges(): Flow<Unit> {
        return db.invalidationTracker.createFlow(
            "transactions",
            "categories",
            "budgets",
            "goals",
            "contributions",
            "recurring_schedules"
        ).map { }
    }

    fun isOnboardingCompleted(): Boolean = prefs.isOnboardingCompleted()

    fun setOnboardingCompleted(completed: Boolean) = prefs.setOnboardingCompleted(completed)

    fun saveUserName(firstName: String, lastName: String) = prefs.saveUserName(firstName, lastName)

    fun getUserName(): String = prefs.getUserName()

    fun isAppLockEnabled(): Boolean = prefs.isAppLockEnabled()

    fun setAppLockEnabled(enabled: Boolean) = prefs.setAppLockEnabled(enabled)

    fun isArabic(): Boolean = appearancePrefs.getBoolean("ar", false)

    override fun setArabic(ar: Boolean) {
        appearancePrefs.edit().putBoolean("ar", ar).apply()
    }

    suspend fun getAllTransactions(): List<Transaction> = withContext(Dispatchers.IO) {
        db.transactionDao().getAllTransactions()
    }

    override suspend fun getTransactionsInRange(start: Long, end: Long): List<Transaction> = withContext(Dispatchers.IO) {
        db.transactionDao().getTransactionsInRange(start, end)
    }

    override suspend fun insertTransaction(transaction: Transaction): Long = withContext(Dispatchers.IO) {
        db.transactionDao().insertTransaction(transaction)
    }

    suspend fun updateTransaction(transaction: Transaction) = withContext(Dispatchers.IO) {
        db.transactionDao().updateTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: Transaction) = withContext(Dispatchers.IO) {
        db.transactionDao().deleteTransaction(transaction)
    }

    override suspend fun getAllCategories(): List<Category> = withContext(Dispatchers.IO) {
        db.categoryDao().getAllCategories()
    }

    suspend fun insertCategory(category: Category) = withContext(Dispatchers.IO) {
        db.categoryDao().insertCategory(category)
    }

    suspend fun updateCategory(category: Category) = withContext(Dispatchers.IO) {
        db.categoryDao().updateCategory(category)
    }

    suspend fun deleteCategory(category: Category) = withContext(Dispatchers.IO) {
        db.categoryDao().deleteCategory(category)
    }

    override suspend fun getBudgetsForMonth(month: String): List<Budget> = withContext(Dispatchers.IO) {
        db.budgetDao().getBudgetsForMonth(month)
    }

    override suspend fun insertBudget(budget: Budget) = withContext(Dispatchers.IO) {
        db.budgetDao().insertBudget(budget)
    }

    override suspend fun updateBudget(budget: Budget) = withContext(Dispatchers.IO) {
        db.budgetDao().updateBudget(budget)
    }

    suspend fun deleteBudget(budget: Budget) = withContext(Dispatchers.IO) {
        db.budgetDao().deleteBudget(budget)
    }

    suspend fun getAllGoals(): List<Goal> = withContext(Dispatchers.IO) {
        db.goalDao().getAllGoals()
    }

    override suspend fun insertGoal(goal: Goal) = withContext(Dispatchers.IO) {
        db.goalDao().insertGoal(goal)
    }

    suspend fun updateGoal(goal: Goal) = withContext(Dispatchers.IO) {
        db.goalDao().updateGoal(goal)
    }

    suspend fun deleteGoal(goal: Goal) = withContext(Dispatchers.IO) {
        db.goalDao().deleteGoal(goal)
    }

    suspend fun getAllContributions(): List<Contribution> = withContext(Dispatchers.IO) {
        db.contributionDao().getAllContributions()
    }

    suspend fun insertContribution(contribution: Contribution) = withContext(Dispatchers.IO) {
        db.contributionDao().insertContribution(contribution)
    }

    suspend fun getAllSchedules(): List<RecurringSchedule> = withContext(Dispatchers.IO) {
        db.recurringScheduleDao().getAllSchedules()
    }

    suspend fun getScheduleById(id: Int): RecurringSchedule? = withContext(Dispatchers.IO) {
        db.recurringScheduleDao().getScheduleById(id)
    }

    suspend fun getLatestTransactionForSchedule(scheduleId: Int): Transaction? = withContext(Dispatchers.IO) {
        db.transactionDao().getLatestForSchedule(scheduleId)
    }

    suspend fun insertSchedule(schedule: RecurringSchedule): Long = withContext(Dispatchers.IO) {
        db.recurringScheduleDao().insertSchedule(schedule)
    }

    suspend fun updateSchedule(schedule: RecurringSchedule) = withContext(Dispatchers.IO) {
        db.recurringScheduleDao().updateSchedule(schedule)
    }

    suspend fun deleteSchedule(schedule: RecurringSchedule) = withContext(Dispatchers.IO) {
        db.transactionDao().clearScheduleLink(schedule.id)
        db.recurringScheduleDao().deleteSchedule(schedule)
    }

    suspend fun getAllBudgets(): List<Budget> = withContext(Dispatchers.IO) {
        db.budgetDao().getAllBudgets()
    }

    suspend fun insertGoalExpense(goalName: String, amountPiastres: Long) = withContext(Dispatchers.IO) {
        if (amountPiastres <= 0L) return@withContext
        val categories = db.categoryDao().getAllCategories()
        val fallbackId = categories.firstOrNull { it.icon == "ic_cat_general" }?.id
            ?: categories.firstOrNull()?.id
            ?: 1
        db.transactionDao().insertTransaction(
            Transaction(
                categoryId = fallbackId,
                amount = amountPiastres / 100.0,
                date = System.currentTimeMillis(),
                description = "GOAL_TX::$goalName",
                type = "expense",
                recurring = false
            )
        )
    }
}
