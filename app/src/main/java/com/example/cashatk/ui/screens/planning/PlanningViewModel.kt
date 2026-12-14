package com.example.cashatk.ui.screens.planning

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cashatk.data.Budget
import com.example.cashatk.data.Category
import com.example.cashatk.data.Contribution
import com.example.cashatk.data.Goal
import com.example.cashatk.data.RecurringSchedule
import com.example.cashatk.data.Transaction
import com.example.cashatk.data.parser.parseAmount
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.utils.formatCurrency
import com.example.cashatk.utils.monthStart
import com.example.cashatk.utils.piastres
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GoalProgressItem(
    val goal: Goal,
    val savedPiastres: Long
) {
    val progress: Float
        get() = if (goal.targetPiastres <= 0L) 0f
        else (savedPiastres.toFloat() / goal.targetPiastres.toFloat()).coerceIn(0f, 1f)
    val remainingPiastres: Long
        get() = (goal.targetPiastres - savedPiastres).coerceAtLeast(0L)
}

data class BudgetProgressItem(
    val budget: Budget,
    val categoryName: String,
    val categoryIcon: String,
    val spentPiastres: Long
) {
    val progress: Float
        get() = if (budget.limitPiastres <= 0L) 0f
        else (spentPiastres.toFloat() / budget.limitPiastres.toFloat()).coerceIn(0f, 1f)
    val remainingPiastres: Long get() = budget.limitPiastres - spentPiastres
}

data class PlanningUiState(
    val selectedTab: Int = 0,
    val budgetMonthStart: Long = monthStart(System.currentTimeMillis()).timeInMillis,
    val goals: List<GoalProgressItem> = emptyList(),
    val budgets: List<BudgetProgressItem> = emptyList(),
    val schedules: List<RecurringSchedule> = emptyList(),
    val categoriesById: Map<Int, Category> = emptyMap()
)

class PlanningViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CashatkRepository(application)
    private val _uiState = MutableStateFlow(PlanningUiState())
    val uiState: StateFlow<PlanningUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeDatabaseChanges().collectLatest {
                loadAll()
            }
        }
        viewModelScope.launch {
            loadAll()
        }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun shiftBudgetMonth(offset: Int) {
        val next = monthStart(_uiState.value.budgetMonthStart, offset).timeInMillis
        _uiState.update { it.copy(budgetMonthStart = next) }
        viewModelScope.launch { loadAll() }
    }

    fun addContribution(
        goalItem: GoalProgressItem,
        amountText: String,
        isArabic: Boolean,
        onError: (String) -> Unit,
        onSaved: () -> Unit
    ) {
        val amount = parseAmount(amountText)
        if (amount == null || amount <= 0L) {
            onError(if (isArabic) "أدخل مبلغاً أكبر من 0" else "Enter an amount greater than 0")
            return
        }
        val remaining = goalItem.remainingPiastres
        if (amount > remaining) {
            val maxFormatted = formatCurrency(remaining, isArabic)
            onError(
                if (isArabic) "المبلغ يتجاوز الهدف. المتبقي: $maxFormatted"
                else "Amount exceeds target. Max remaining: $maxFormatted"
            )
            return
        }
        viewModelScope.launch {
            repository.insertContribution(
                Contribution(
                    goalId = goalItem.goal.id,
                    amountPiastres = amount,
                    date = System.currentTimeMillis()
                )
            )
            repository.insertGoalExpense(goalItem.goal.name, amount)
            loadAll()
            onSaved()
        }
    }

    fun toggleScheduleActive(schedule: RecurringSchedule, active: Boolean) {
        viewModelScope.launch {
            repository.updateSchedule(schedule.copy(active = active))
            loadAll()
        }
    }

    fun deleteSchedule(schedule: RecurringSchedule) {
        viewModelScope.launch {
            repository.deleteSchedule(schedule)
            loadAll()
        }
    }

    fun resolveTransactionForSchedule(schedule: RecurringSchedule, onResolved: (Transaction?) -> Unit) {
        viewModelScope.launch {
            val tx = repository.getLatestTransactionForSchedule(schedule.id)
            onResolved(tx)
        }
    }

    private suspend fun loadAll() {
        val categories = repository.getAllCategories().associateBy { it.id }
        val goals = repository.getAllGoals()
        val contributions = repository.getAllContributions()
        val goalItems = goals.map { goal ->
            val saved = contributions.filter { it.goalId == goal.id }.sumOf { it.amountPiastres }
            GoalProgressItem(goal = goal, savedPiastres = saved)
        }

        val start = _uiState.value.budgetMonthStart
        val end = monthStart(start, 1).timeInMillis
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(start))
        val budgets = repository.getBudgetsForMonth(monthKey)
        val monthTxns = repository.getTransactionsInRange(start, end)
        val spentByCategory = monthTxns
            .filter { it.type == "expense" }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.piastres } }

        val budgetItems = budgets.map { b ->
            val cat = categories[b.categoryId]
            BudgetProgressItem(
                budget = b,
                categoryName = cat?.name ?: "General / Other",
                categoryIcon = cat?.icon ?: "ic_cat_general",
                spentPiastres = spentByCategory[b.categoryId] ?: 0L
            )
        }

        val schedules = repository.getAllSchedules()

        _uiState.update {
            it.copy(
                categoriesById = categories,
                goals = goalItems,
                budgets = budgetItems,
                schedules = schedules
            )
        }
    }
}
