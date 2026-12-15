package com.example.cashatk.ui.screens.transactions

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cashatk.data.Category
import com.example.cashatk.data.Transaction
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.utils.CategoryIconHelper
import com.example.cashatk.utils.piastres
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TransactionSort {
    NEWEST,
    LARGEST,
    SMALLEST
}

data class TransactionFilter(
    val query: String = "",
    val type: String? = null,
    val categoryId: Int? = null,
    val fromDate: Long? = null,
    val toDate: Long? = null,
    val sort: TransactionSort = TransactionSort.NEWEST,
    val recurringOnly: Boolean = false,
    val bankSmsOnly: Boolean = false
) {
    val activeCount: Int
        get() {
            var count = 0
            if (type != null) count++
            if (categoryId != null) count++
            if (fromDate != null || toDate != null) count++
            if (sort != TransactionSort.NEWEST) count++
            if (recurringOnly) count++
            if (bankSmsOnly) count++
            return count
        }
}

data class TransactionsUiState(
    val filter: TransactionFilter = TransactionFilter(),
    val allTransactions: List<Transaction> = emptyList(),
    val filteredTransactions: List<Transaction> = emptyList(),
    val categories: List<Category> = emptyList(),
    val categoriesById: Map<Int, Category> = emptyMap(),
    val filterSheetOpen: Boolean = false
)

class TransactionsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CashatkRepository(application)
    private val _uiState = MutableStateFlow(TransactionsUiState())
    val uiState: StateFlow<TransactionsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeDatabaseChanges().collectLatest {
                loadData()
            }
        }
        viewModelScope.launch {
            loadData()
        }
    }

    private suspend fun loadData() {
        val categories = repository.getAllCategories()
        val transactions = repository.getAllTransactions()
        _uiState.update { current ->
            val updated = current.copy(
                categories = categories,
                categoriesById = categories.associateBy { it.id },
                allTransactions = transactions
            )
            updated.copy(filteredTransactions = applyFilter(transactions, updated.filter, updated.categoriesById))
        }
    }

    fun updateQuery(query: String) {
        updateFilter { it.copy(query = query) }
    }

    fun toggleType(type: String) {
        updateFilter { current ->
            current.copy(type = if (current.type == type) null else type)
        }
    }

    fun selectCategory(categoryId: Int?) {
        updateFilter { it.copy(categoryId = categoryId) }
    }

    fun setDateRange(from: Long?, to: Long?) {
        updateFilter { it.copy(fromDate = from, toDate = to) }
    }

    fun applyFullFilter(filter: TransactionFilter) {
        _uiState.update { current ->
            current.copy(
                filter = filter,
                filterSheetOpen = false,
                filteredTransactions = applyFilter(current.allTransactions, filter, current.categoriesById)
            )
        }
    }

    fun resetFilter() {
        applyFullFilter(TransactionFilter(query = _uiState.value.filter.query))
    }

    fun setFilterSheetOpen(open: Boolean) {
        _uiState.update { it.copy(filterSheetOpen = open) }
    }

    private fun updateFilter(transform: (TransactionFilter) -> TransactionFilter) {
        _uiState.update { current ->
            val next = transform(current.filter)
            current.copy(
                filter = next,
                filteredTransactions = applyFilter(current.allTransactions, next, current.categoriesById)
            )
        }
    }

    private fun applyFilter(
        list: List<Transaction>,
        filter: TransactionFilter,
        categoriesById: Map<Int, Category>
    ): List<Transaction> {
        val q = filter.query.trim().lowercase()
        val filtered = list.filter { tx ->
            if (filter.type != null && tx.type != filter.type) return@filter false
            if (filter.categoryId != null && tx.categoryId != filter.categoryId) return@filter false
            if (filter.fromDate != null && tx.date < filter.fromDate) return@filter false
            if (filter.toDate != null && tx.date > filter.toDate) return@filter false
            if (filter.recurringOnly && !tx.recurring) return@filter false
            if (filter.bankSmsOnly) {
                val desc = tx.description.orEmpty().lowercase()
                if (!desc.contains("sms") && !desc.contains("bank")) return@filter false
            }
            if (q.isNotEmpty()) {
                val rawCat = categoriesById[tx.categoryId]?.name.orEmpty()
                val enCat = rawCat.lowercase()
                val arCat = CategoryIconHelper.localizedCategoryName(rawCat, true).lowercase()
                if (!enCat.contains(q) && !arCat.contains(q)) return@filter false
            }
            true
        }
        return when (filter.sort) {
            TransactionSort.NEWEST -> filtered.sortedByDescending { it.date }
            TransactionSort.LARGEST -> filtered.sortedByDescending { it.piastres }
            TransactionSort.SMALLEST -> filtered.sortedBy { it.piastres }
        }
    }
}
