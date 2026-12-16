package com.example.cashatk.ui.screens.categories

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cashatk.data.AppDatabase
import com.example.cashatk.data.Category
import com.example.cashatk.data.repository.CashatkRepository
import com.example.cashatk.utils.CategoryIconHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CategoriesUiState(
    val categories: List<Category> = emptyList(),
    val bannerMessage: String? = null
)

class CategoriesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CashatkRepository(application)
    private val db = AppDatabase.getInstance(application)
    private val _uiState = MutableStateFlow(CategoriesUiState())
    val uiState: StateFlow<CategoriesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeDatabaseChanges().collectLatest {
                loadCategories()
            }
        }
        viewModelScope.launch {
            loadCategories()
        }
    }

    private suspend fun loadCategories() {
        val list = repository.getAllCategories()
        _uiState.update { it.copy(categories = list) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun saveCategory(
        editing: Category?,
        rawName: String,
        iconName: String,
        isArabic: Boolean,
        onError: (String) -> Unit,
        onSaved: () -> Unit
    ) {
        val name = rawName.trim()
        if (name.isEmpty()) {
            onError(if (isArabic) "أدخل اسم الفئة" else "Enter a category name")
            return
        }
        val duplicate = _uiState.value.categories.any { existing ->
            existing.id != editing?.id && (
                existing.name.equals(name, ignoreCase = true) ||
                    CategoryIconHelper.localizedCategoryName(existing.name, true).equals(name, ignoreCase = true)
                )
        }
        if (duplicate) {
            onError(if (isArabic) "هذه الفئة موجودة بالفعل" else "Category already exists")
            return
        }
        viewModelScope.launch {
            if (editing == null) {
                repository.insertCategory(Category(name = name, icon = iconName))
            } else {
                repository.updateCategory(editing.copy(name = name, icon = iconName))
            }
            loadCategories()
            onSaved()
        }
    }

    fun deleteCategory(category: Category, isArabic: Boolean) {
        viewModelScope.launch {
            val inUse = withContext(Dispatchers.IO) {
                db.categoryDao().inUse(category.id)
            }
            if (inUse) {
                _uiState.update {
                    it.copy(
                        bannerMessage = if (isArabic) {
                            "لا يمكن حذف الفئة لأنها مستخدمة في معاملات أو ميزانيات"
                        } else {
                            "Category is used by transactions or budgets"
                        }
                    )
                }
            } else {
                repository.deleteCategory(category)
                loadCategories()
            }
        }
    }
}
