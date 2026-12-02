package com.example.cashatk

import android.content.Context
import com.example.cashatk.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToLong

fun money(value: Long): String = String.format(Locale.US, "%,.2f", BigDecimal.valueOf(value, 2)).removeSuffix(".00")
val Transaction.piastres get() = (amount * 100).roundToLong()

fun monthStart(time: Long, offset: Int = 0) = Calendar.getInstance().apply {
    timeInMillis = time
    set(Calendar.DAY_OF_MONTH, 1)
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    add(Calendar.MONTH, offset)
}

class Book(
    val start: Long,
    val month: String,
    val categories: List<Category>,
    val transactions: List<Transaction>,
    val previousSpent: Long,
    val budgets: List<Budget>,
    val goals: List<Goal>,
    val contributions: List<Contribution>,
    val schedules: List<RecurringSchedule> = emptyList()
) {
    private val end = monthStart(start, 1).timeInMillis
    private val names = categories.associate { it.id to it.name }
    fun category(id: Int) = names[id] ?: "Other"
    val expenses = transactions.filter { it.type == "expense" }
    val income = transactions.filter { it.type == "income" }.sumOf { it.piastres }
    val spent = expenses.sumOf { it.piastres }
    val recurring = expenses.filter { it.recurring }.sumOf { it.piastres }
    val spending = expenses.groupBy { category(it.categoryId) }
        .mapValues { (_, rows) -> rows.sumOf { it.piastres } }
        .toList().sortedByDescending { it.second }.toMap()
    val limits = budgets.associate { category(it.categoryId) to it.limitPiastres }
    val daily = monthStart(start).let { calendar ->
        val changes = MutableList(calendar.getActualMaximum(Calendar.DAY_OF_MONTH)) { 0L }
        for (row in transactions) {
            calendar.timeInMillis = row.date
            changes[calendar.get(Calendar.DAY_OF_MONTH) - 1] +=
                if (row.type == "income") row.piastres else -row.piastres
        }
        changes
    }
    fun mood(net: Long = income - spent): Int = when {
        net < 0 -> 3
        income == 0L -> 1
        net * 5 < income -> 2
        net * 2 < income -> 1
        else -> 0
    }

    fun history(goal: Goal) = contributions.filter { it.goalId == goal.id && it.date < end }
    fun saved(goal: Goal) = history(goal).sumOf { it.amountPiastres }
}

suspend fun loadBook(context: Context, start: Long): Book = withContext(Dispatchers.IO) {
    val db = AppDatabase.getInstance(context)
    val month = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(start))
    val dates = context.getSharedPreferences("CashatkGoalDates", Context.MODE_PRIVATE)
    val dao = db.transactionDao()
    val previous = dao.getTransactionsInRange(monthStart(start, -1).timeInMillis, start)
    Book(
        start, month, db.categoryDao().getAllCategories(),
        dao.getTransactionsInRange(start, monthStart(start, 1).timeInMillis),
        previous.filter { it.type == "expense" }.sumOf { it.piastres },
        db.budgetDao().getBudgetsForMonth(month),
        db.goalDao().getAllGoals().filter {
            dates.getString(it.id.toString(), "").orEmpty().take(7) <= month
        },
        db.contributionDao().getAllContributions(),
        db.recurringScheduleDao().getAllSchedules()
    )
}
