package com.example.cashatk.ui.screens.analytics

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cashatk.data.Category
import com.example.cashatk.data.Transaction
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.utils.monthStart
import com.example.cashatk.utils.piastres
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class PeriodBucket(
    val startMillis: Long,
    val endMillis: Long,
    val isMonthly: Boolean,
    val multiYear: Boolean,
    val incomePiastres: Long,
    val expensePiastres: Long
)

data class CategoryBreakdownItem(
    val categoryId: Int,
    val name: String,
    val iconName: String,
    val amountPiastres: Long,
    val percentage: Float
)

private fun endOfDay(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
}.timeInMillis

data class AnalyticsUiState(
    val fromDate: Long = monthStart(System.currentTimeMillis()).timeInMillis,
    val toDate: Long = endOfDay(System.currentTimeMillis()),
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val buckets: List<PeriodBucket> = emptyList(),
    val categoryBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val selectedBucketIndex: Int? = null,
    val selectedTrendIndex: Int? = null
)

class AnalyticsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CashatkRepository(application)
    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeDatabaseChanges().collectLatest {
                recalculate()
            }
        }
        viewModelScope.launch {
            recalculate()
        }
    }

    fun setFromDate(timestamp: Long) {
        val todayEnd = endOfDay(System.currentTimeMillis())
        val clampedFrom = timestamp.coerceAtMost(todayEnd)
        _uiState.update { current ->
            val adjustedTo = if (clampedFrom > current.toDate) {
                minOf(endOfDay(clampedFrom), todayEnd)
            } else {
                current.toDate
            }
            current.copy(
                fromDate = clampedFrom,
                toDate = adjustedTo,
                selectedBucketIndex = null,
                selectedTrendIndex = null
            )
        }
        viewModelScope.launch { recalculate() }
    }

    fun setToDate(timestamp: Long) {
        val todayEnd = endOfDay(System.currentTimeMillis())
        val clampedTo = endOfDay(timestamp).coerceAtMost(todayEnd)
        _uiState.update { current ->
            val validTo = clampedTo.coerceAtLeast(current.fromDate)
            current.copy(
                toDate = validTo,
                selectedBucketIndex = null,
                selectedTrendIndex = null
            )
        }
        viewModelScope.launch { recalculate() }
    }

    fun selectBucket(index: Int?) {
        _uiState.update { current ->
            current.copy(selectedBucketIndex = if (current.selectedBucketIndex == index) null else index)
        }
    }

    fun selectTrendPoint(index: Int?) {
        _uiState.update { current ->
            current.copy(selectedTrendIndex = if (current.selectedTrendIndex == index) null else index)
        }
    }

    private suspend fun recalculate() {
        val state = _uiState.value
        val categories = repository.getAllCategories().associateBy { it.id }
        val transactions = repository.getTransactionsInRange(state.fromDate, state.toDate + 1L)
        val totalIncome = transactions.filter { it.type == "income" }.sumOf { it.piastres }
        val expenses = transactions.filter { it.type == "expense" }
        val totalExpense = expenses.sumOf { it.piastres }

        val buckets = buildSmartBuckets(transactions, state.fromDate, state.toDate)
        val breakdown = buildBreakdown(expenses, totalExpense, categories)

        _uiState.update {
            it.copy(
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                buckets = buckets,
                categoryBreakdown = breakdown
            )
        }
    }

    private fun buildSmartBuckets(transactions: List<Transaction>, from: Long, to: Long): List<PeriodBucket> {
        val safeTo = to.coerceAtLeast(from)
        val daysSpan = ((safeTo - from) / 86_400_000L).toInt() + 1
        val startCal = Calendar.getInstance().apply { timeInMillis = from }
        val endCal = Calendar.getInstance().apply { timeInMillis = safeTo }
        val multiYear = startCal.get(Calendar.YEAR) != endCal.get(Calendar.YEAR)

        if (daysSpan > 90) {
            val result = mutableListOf<PeriodBucket>()
            val cursor = monthStart(from)
            while (cursor.timeInMillis <= safeTo) {
                val mStart = maxOf(cursor.timeInMillis, from)
                cursor.add(Calendar.MONTH, 1)
                val mEnd = minOf(cursor.timeInMillis - 1L, safeTo)
                val inBucket = transactions.filter { it.date in mStart..mEnd }
                result.add(
                    PeriodBucket(
                        startMillis = mStart,
                        endMillis = mEnd,
                        isMonthly = true,
                        multiYear = multiYear,
                        incomePiastres = inBucket.filter { it.type == "income" }.sumOf { it.piastres },
                        expensePiastres = inBucket.filter { it.type == "expense" }.sumOf { it.piastres }
                    )
                )
            }
            return result
        }

        val result = mutableListOf<PeriodBucket>()
        val cursor = Calendar.getInstance().apply {
            timeInMillis = from
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        while (cursor.timeInMillis <= safeTo) {
            val wStart = maxOf(cursor.timeInMillis, from)
            cursor.add(Calendar.DAY_OF_MONTH, 7)
            val wEnd = minOf(cursor.timeInMillis - 1L, safeTo)
            val inBucket = transactions.filter { it.date in wStart..wEnd }
            result.add(
                PeriodBucket(
                    startMillis = wStart,
                    endMillis = wEnd,
                    isMonthly = false,
                    multiYear = multiYear,
                    incomePiastres = inBucket.filter { it.type == "income" }.sumOf { it.piastres },
                    expensePiastres = inBucket.filter { it.type == "expense" }.sumOf { it.piastres }
                )
            )
        }
        return result
    }

    private fun buildBreakdown(
        expenses: List<Transaction>,
        totalExpense: Long,
        categories: Map<Int, Category>
    ): List<CategoryBreakdownItem> {
        if (totalExpense <= 0L) return emptyList()
        return expenses
            .groupBy { it.categoryId }
            .map { (catId, list) ->
                val sum = list.sumOf { it.piastres }
                val cat = categories[catId]
                CategoryBreakdownItem(
                    categoryId = catId,
                    name = cat?.name ?: "General / Other",
                    iconName = cat?.icon ?: "ic_cat_general",
                    amountPiastres = sum,
                    percentage = (sum.toFloat() / totalExpense.toFloat()).coerceIn(0f, 1f)
                )
            }
            .sortedByDescending { it.amountPiastres }
    }
}
