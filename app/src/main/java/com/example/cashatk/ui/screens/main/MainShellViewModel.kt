package com.example.cashatk.ui.screens.main

import android.app.Application
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cashatk.data.Category
import com.example.cashatk.data.Transaction
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.sms.BankSmsStore
import com.example.cashatk.utils.piastres
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class MainShellUiState(
    val selectedTab: Int = 0,
    val isArabic: Boolean = false,
    val userName: String = "",
    val userInitials: String = "CA",
    val avatarBitmap: ImageBitmap? = null,
    val totalIncomePiastres: Long = 0L,
    val totalExpensePiastres: Long = 0L,
    val recentTransactions: List<Transaction> = emptyList(),
    val categoriesById: Map<Int, Category> = emptyMap(),
    val addMenuOpen: Boolean = false,
    val hasPendingSmsAlert: Boolean = false
) {
    val netCashPiastres: Long get() = totalIncomePiastres - totalExpensePiastres
}

class MainShellViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CashatkRepository(application)
    private val smsStore = BankSmsStore(application)
    private val _uiState = MutableStateFlow(MainShellUiState(isArabic = repository.isArabic()))
    val uiState: StateFlow<MainShellUiState> = _uiState.asStateFlow()

    init {
        refreshUserMeta()
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch {
            repository.observeDatabaseChanges().collectLatest {
                loadSummary()
            }
        }
        viewModelScope.launch {
            loadSummary()
        }
    }

    fun refreshUserMeta() {
        val name = repository.getUserName().ifBlank { "Cashatk" }
        val initials = name.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1) }
            .uppercase()
            .ifBlank { "CA" }
        _uiState.update {
            it.copy(
                userName = name,
                userInitials = initials,
                isArabic = repository.isArabic(),
                hasPendingSmsAlert = smsStore.hasPending()
            )
        }
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                val file = File(getApplication<Application>().filesDir, "profile-photo.jpg")
                if (file.exists()) BitmapFactory.decodeFile(file.path)?.asImageBitmap() else null
            }
            _uiState.update { it.copy(avatarBitmap = bitmap) }
        }
    }

    private suspend fun loadSummary() {
        val categories = repository.getAllCategories().associateBy { it.id }
        val allTransactions = repository.getAllTransactions()
        val income = allTransactions.filter { it.type == "income" }.sumOf { it.piastres }
        val expense = allTransactions.filter { it.type == "expense" }.sumOf { it.piastres }
        _uiState.update {
            it.copy(
                categoriesById = categories,
                totalIncomePiastres = income,
                totalExpensePiastres = expense,
                recentTransactions = allTransactions.take(6)
            )
        }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun toggleLanguage() {
        val next = !_uiState.value.isArabic
        repository.setArabic(next)
        _uiState.update { it.copy(isArabic = next) }
    }

    fun setAddMenuOpen(open: Boolean) {
        _uiState.update { it.copy(addMenuOpen = open) }
    }
}
