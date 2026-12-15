package com.example.cashatk.ui.screens.add

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cashatk.data.Budget
import com.example.cashatk.data.Category
import com.example.cashatk.data.Contribution
import com.example.cashatk.data.Goal
import com.example.cashatk.data.RecurringEngine
import com.example.cashatk.data.RecurringSchedule
import com.example.cashatk.data.Transaction
import com.example.cashatk.data.parser.ImportRow
import com.example.cashatk.data.parser.parseAmount
import com.example.cashatk.data.parser.suggestCategory
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.utils.monthStart
import com.example.cashatk.utils.piastres
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AddFormsUiState(
    val categories: List<Category> = emptyList(),
    val editingTransaction: Transaction? = null,
    val editingSchedule: RecurringSchedule? = null,
    val editingBudget: Budget? = null,
    val editingGoal: Goal? = null,
    val editingGoalSavedPiastres: Long = 0L,
    val budgetOverByPiastres: Long? = null,
    val error: String? = null,
    val saving: Boolean = false
)

class AddFormsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CashatkRepository(application)
    private val _uiState = MutableStateFlow(AddFormsUiState())
    val uiState: StateFlow<AddFormsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val cats = repository.getAllCategories()
            _uiState.update { it.copy(categories = cats) }
        }
    }

    fun loadTransaction(transactionId: Int?) {
        if (transactionId == null || transactionId <= 0) {
            _uiState.update { it.copy(editingTransaction = null, editingSchedule = null, error = null) }
            return
        }
        viewModelScope.launch {
            val found = repository.getAllTransactions().firstOrNull { it.id == transactionId }
            val schedule = found?.scheduleId?.let { repository.getScheduleById(it) }
            _uiState.update { it.copy(editingTransaction = found, editingSchedule = schedule, error = null) }
        }
    }

    fun loadBudget(budgetId: Int?) {
        if (budgetId == null || budgetId <= 0) {
            _uiState.update { it.copy(editingBudget = null, error = null) }
            return
        }
        viewModelScope.launch {
            val found = repository.getAllBudgets().firstOrNull { it.id == budgetId }
            _uiState.update { it.copy(editingBudget = found, error = null) }
        }
    }

    fun loadGoal(goalId: Int?) {
        if (goalId == null || goalId <= 0) {
            _uiState.update { it.copy(editingGoal = null, editingGoalSavedPiastres = 0L, error = null) }
            return
        }
        viewModelScope.launch {
            val found = repository.getAllGoals().firstOrNull { it.id == goalId }
            val saved = if (found != null) {
                repository.getAllContributions().filter { it.goalId == found.id }.sumOf { it.amountPiastres }
            } else 0L
            _uiState.update { it.copy(editingGoal = found, editingGoalSavedPiastres = saved, error = null) }
        }
    }

    fun checkBudgetOverspend(
        type: String,
        categoryId: Int,
        amountText: String,
        timestamp: Long,
        editing: Transaction?
    ) {
        if (type != "expense" || categoryId <= 0) {
            _uiState.update { it.copy(budgetOverByPiastres = null) }
            return
        }
        val amount = parseAmount(amountText)
        if (amount == null || amount <= 0L) {
            _uiState.update { it.copy(budgetOverByPiastres = null) }
            return
        }
        viewModelScope.launch {
            val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(timestamp))
            val budget = repository.getBudgetsForMonth(monthKey).firstOrNull { it.categoryId == categoryId }
            if (budget == null) {
                _uiState.update { it.copy(budgetOverByPiastres = null) }
                return@launch
            }
            val start = monthStart(timestamp).timeInMillis
            val end = monthStart(timestamp, 1).timeInMillis
            val existingSpent = repository.getTransactionsInRange(start, end)
                .filter { it.type == "expense" && it.categoryId == categoryId && it.id != editing?.id }
                .sumOf { it.piastres }
            val projected = existingSpent + amount
            val overBy = if (projected > budget.limitPiastres) projected - budget.limitPiastres else null
            _uiState.update { it.copy(budgetOverByPiastres = overBy) }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun saveTransaction(
        editing: Transaction?,
        type: String,
        amountText: String,
        categoryId: Int,
        description: String,
        timestamp: Long,
        recurring: Boolean,
        interval: String,
        every: Int,
        endDay: String?,
        isArabic: Boolean,
        onSaved: () -> Unit
    ) {
        val piastres = parseAmount(amountText)
        if (piastres == null || piastres <= 0L) {
            _uiState.update { it.copy(error = if (isArabic) "أدخل مبلغاً صحيحاً" else "Enter a valid amount") }
            return
        }
        if (categoryId <= 0) {
            _uiState.update { it.copy(error = if (isArabic) "اختر الفئة" else "Select a category") }
            return
        }
        val safeEvery = every.coerceIn(1, 365)
        val startDay = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestamp))
        if (recurring && endDay != null && endDay < startDay) {
            _uiState.update {
                it.copy(error = if (isArabic) "تاريخ الانتهاء لا يمكن أن يكون قبل تاريخ البداية" else "End date cannot be before start date")
            }
            return
        }
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val cleanDesc = description.trim()
            var linkedScheduleId: Int? = editing?.scheduleId
            var linkedScheduledDay: String? = editing?.scheduledDay

            if (recurring) {
                val nextDue = RecurringEngine.next(startDay, interval, startDay, safeEvery)
                val existingSchedule = linkedScheduleId?.let { repository.getScheduleById(it) }
                if (existingSchedule != null) {
                    repository.updateSchedule(
                        existingSchedule.copy(
                            categoryId = categoryId,
                            amountPiastres = piastres,
                            name = cleanDesc,
                            type = type,
                            interval = interval,
                            every = safeEvery,
                            startDay = startDay,
                            nextDay = nextDue,
                            endDay = endDay
                        )
                    )
                    linkedScheduleId = existingSchedule.id
                    linkedScheduledDay = startDay
                } else {
                    val newId = repository.insertSchedule(
                        RecurringSchedule(
                            categoryId = categoryId,
                            amountPiastres = piastres,
                            name = cleanDesc,
                            type = type,
                            interval = interval,
                            every = safeEvery,
                            startDay = startDay,
                            nextDay = nextDue,
                            endDay = endDay,
                            active = true
                        )
                    ).toInt()
                    linkedScheduleId = newId
                    linkedScheduledDay = startDay
                }
            } else {
                val existingSchedule = linkedScheduleId?.let { repository.getScheduleById(it) }
                if (existingSchedule != null) {
                    repository.deleteSchedule(existingSchedule)
                }
                linkedScheduleId = null
                linkedScheduledDay = null
            }

            val tx = if (editing == null) {
                Transaction(
                    categoryId = categoryId,
                    amount = piastres / 100.0,
                    date = timestamp,
                    description = cleanDesc.ifEmpty { null },
                    type = type,
                    recurring = recurring,
                    scheduleId = linkedScheduleId,
                    scheduledDay = linkedScheduledDay
                )
            } else {
                editing.copy(
                    categoryId = categoryId,
                    amount = piastres / 100.0,
                    date = timestamp,
                    description = cleanDesc.ifEmpty { null },
                    type = type,
                    recurring = recurring,
                    scheduleId = linkedScheduleId,
                    scheduledDay = linkedScheduledDay
                )
            }
            if (editing == null) {
                repository.insertTransaction(tx)
            } else {
                repository.updateTransaction(tx)
            }
            _uiState.update { it.copy(saving = false) }
            onSaved()
        }
    }

    fun deleteTransaction(transaction: Transaction, onDeleted: () -> Unit) {
        _uiState.update { it.copy(saving = true) }
        viewModelScope.launch {
            transaction.scheduleId?.let { sId ->
                repository.getScheduleById(sId)?.let { repository.deleteSchedule(it) }
            }
            repository.deleteTransaction(transaction)
            _uiState.update { it.copy(saving = false) }
            onDeleted()
        }
    }

    fun saveBudget(
        editing: Budget?,
        categoryId: Int,
        limitText: String,
        month: String,
        isArabic: Boolean,
        onSaved: () -> Unit
    ) {
        val limit = parseAmount(limitText)
        if (categoryId <= 0) {
            _uiState.update { it.copy(error = if (isArabic) "اختر الفئة" else "Select a category") }
            return
        }
        if (limit == null || limit <= 0L) {
            _uiState.update { it.copy(error = if (isArabic) "أدخل حداً شهرياً صحيحاً" else "Enter a valid monthly limit") }
            return
        }
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val duplicate = repository.getBudgetsForMonth(month)
                .firstOrNull { it.categoryId == categoryId && it.id != editing?.id }
            if (duplicate != null) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        error = if (isArabic) "توجد ميزانية بالفعل لهذه الفئة في هذا الشهر" else "A budget for this category already exists for this month"
                    )
                }
                return@launch
            }
            if (editing == null) {
                repository.insertBudget(
                    Budget(categoryId = categoryId, month = month, limitPiastres = limit)
                )
            } else {
                repository.updateBudget(editing.copy(categoryId = categoryId, month = month, limitPiastres = limit))
            }
            _uiState.update { it.copy(saving = false) }
            onSaved()
        }
    }

    fun deleteBudget(budget: Budget, onDeleted: () -> Unit) {
        _uiState.update { it.copy(saving = true) }
        viewModelScope.launch {
            repository.deleteBudget(budget)
            _uiState.update { it.copy(saving = false) }
            onDeleted()
        }
    }

    fun saveGoal(
        editing: Goal?,
        name: String,
        targetText: String,
        initialSavedText: String,
        isArabic: Boolean,
        onSaved: () -> Unit
    ) {
        val trimmed = name.trim()
        val target = parseAmount(targetText)
        val initial = if (initialSavedText.isBlank()) 0L else parseAmount(initialSavedText)
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(error = if (isArabic) "أدخل اسم الهدف" else "Enter a goal name") }
            return
        }
        if (target == null || target <= 0L) {
            _uiState.update { it.copy(error = if (isArabic) "أدخل مبلغاً مستهدفاً صحيحاً" else "Enter a valid target amount") }
            return
        }
        if (editing == null) {
            if (initial == null || initial < 0L) {
                _uiState.update { it.copy(error = if (isArabic) "مبلغ المدخر المبدئي غير صحيح" else "Invalid initial savings amount") }
                return
            }
            if (initial > target) {
                _uiState.update { it.copy(error = if (isArabic) "المدخر المبدئي لا يمكن أن يتجاوز المبلغ المستهدف" else "Initial saved cannot exceed target amount") }
                return
            }
        } else {
            val savedSoFar = _uiState.value.editingGoalSavedPiastres
            if (target < savedSoFar) {
                _uiState.update { it.copy(error = if (isArabic) "المبلغ المستهدف لا يمكن أن يقل عن المدخر الحالي" else "Target cannot be less than already saved amount") }
                return
            }
        }
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            if (editing == null) {
                repository.insertGoal(Goal(name = trimmed, targetPiastres = target))
                if (initial != null && initial > 0L) {
                    val latest = repository.getAllGoals().lastOrNull { it.name == trimmed }
                    if (latest != null) {
                        repository.insertContribution(
                            Contribution(
                                goalId = latest.id,
                                amountPiastres = initial,
                                date = System.currentTimeMillis()
                            )
                        )
                        repository.insertGoalExpense(trimmed, initial)
                    }
                }
            } else {
                repository.updateGoal(editing.copy(name = trimmed, targetPiastres = target))
            }
            _uiState.update { it.copy(saving = false) }
            onSaved()
        }
    }

    fun deleteGoal(goal: Goal, onDeleted: () -> Unit) {
        _uiState.update { it.copy(saving = true) }
        viewModelScope.launch {
            repository.deleteGoal(goal)
            _uiState.update { it.copy(saving = false) }
            onDeleted()
        }
    }

    fun saveImportedRows(rows: List<ImportRow>, onSaved: () -> Unit) {
        if (rows.isEmpty()) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val cats = repository.getAllCategories()
            val catNames = cats.map { it.name }
            val fallbackId = cats.firstOrNull()?.id ?: 1
            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            rows.forEach { row ->
                val suggested = suggestCategory(row.description, catNames)
                val catId = cats.firstOrNull { it.name.equals(suggested, ignoreCase = true) }?.id ?: fallbackId
                val ts = runCatching { dateFmt.parse(row.date)?.time }.getOrNull() ?: System.currentTimeMillis()
                repository.insertTransaction(
                    Transaction(
                        categoryId = catId,
                        amount = row.amount / 100.0,
                        date = ts,
                        description = row.description.ifBlank { null },
                        type = row.type
                    )
                )
            }
            _uiState.update { it.copy(saving = false) }
            onSaved()
        }
    }
}
