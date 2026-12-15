package com.example.cashatk.ui.screens.add

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cashatk.ui.components.CategoryIconBadge
import com.example.cashatk.ui.components.LiquidBackground
import com.example.cashatk.ui.components.LiquidCategoryPickerDialog
import com.example.cashatk.ui.components.LiquidConfirmDeleteDialog
import com.example.cashatk.ui.components.LiquidGlassCard
import com.example.cashatk.ui.components.LiquidMonthYearPickerDialog
import com.example.cashatk.ui.components.LiquidPrimaryButton
import com.example.cashatk.ui.components.LiquidSubScreenTopBar
import com.example.cashatk.ui.components.LiquidTopBanner
import com.example.cashatk.ui.components.ThousandSeparatorVisualTransformation
import com.example.cashatk.ui.components.filterAmountInput
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.OutlineSubtle
import com.example.cashatk.ui.theme.SurfaceSubtle
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary
import com.example.cashatk.utils.CategoryIconHelper
import com.example.cashatk.utils.formatMonthKey
import com.example.cashatk.utils.money
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AddBudgetScreen(
    budgetId: Int? = null,
    isArabic: Boolean,
    onBack: () -> Unit,
    viewModel: AddFormsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var selectedCategoryId by remember { mutableIntStateOf(0) }
    var limitText by remember { mutableStateOf("") }
    var monthKey by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM", Locale.US).format(Date()))
    }
    var catMenuOpen by remember { mutableStateOf(false) }
    var monthPickerOpen by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }
    val amountVisualTransformation = remember { ThousandSeparatorVisualTransformation() }

    LaunchedEffect(budgetId) {
        initialized = false
        viewModel.loadBudget(budgetId)
    }

    LaunchedEffect(state.editingBudget, state.categories) {
        if (!initialized && state.categories.isNotEmpty()) {
            val editing = state.editingBudget
            if (editing != null) {
                selectedCategoryId = editing.categoryId
                limitText = money(editing.limitPiastres).replace(",", "")
                monthKey = editing.month
                initialized = true
            } else if (budgetId == null || budgetId <= 0) {
                selectedCategoryId = state.categories.first().id
                initialized = true
            }
        }
    }

    val selectedCategory = state.categories.firstOrNull { it.id == selectedCategoryId }
    val screenTitle = if (state.editingBudget != null) {
        if (isArabic) "تعديل الميزانية" else "Edit Budget"
    } else {
        if (isArabic) "إضافة ميزانية" else "Add Budget"
    }

    LiquidBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                LiquidSubScreenTopBar(
                    title = screenTitle,
                    onBack = onBack,
                    trailing = {
                        if (state.editingBudget != null) {
                            TextButton(
                                onClick = { showDeleteConfirm = true },
                                enabled = !state.saving
                            ) {
                                Text(
                                    text = if (isArabic) "حذف" else "Delete",
                                    color = ExpenseRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 26.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Text(
                            text = if (isArabic) "الفئة" else "CATEGORY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            onClick = { catMenuOpen = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceSubtle,
                            border = BorderStroke(1.dp, OutlineSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(
                                    icon = CategoryIconHelper.getVector(selectedCategory?.icon),
                                    size = 34.dp,
                                    iconSize = 18.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = selectedCategory?.let { CategoryIconHelper.localizedCategoryName(it.name, isArabic) }
                                        ?: if (isArabic) "اختر الفئة" else "Select category",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("▾", color = TextSecondary)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isArabic) "الحد الشهري (ج.م)" else "MONTHLY LIMIT (EGP)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = limitText,
                            onValueChange = {
                                limitText = filterAmountInput(it)
                                viewModel.clearError()
                            },
                            placeholder = { Text(if (isArabic) "\u20662,500\u2069 ج.م" else "2,500 EGP") },
                            textStyle = TextStyle(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            ),
                            visualTransformation = amountVisualTransformation,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LiquidBlue,
                                unfocusedBorderColor = OutlineSubtle,
                                focusedContainerColor = SurfaceSubtle,
                                unfocusedContainerColor = SurfaceSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isArabic) "الشهر" else "MONTH",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            onClick = { monthPickerOpen = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceSubtle,
                            border = BorderStroke(1.dp, OutlineSubtle)
                        ) {
                            Text(
                                text = "${formatMonthKey(monthKey, isArabic)} ▾",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                LiquidPrimaryButton(
                    text = if (isArabic) "حفظ الميزانية" else "Save Budget",
                    enabled = !state.saving,
                    onClick = {
                        viewModel.saveBudget(
                            editing = state.editingBudget,
                            categoryId = selectedCategoryId,
                            limitText = limitText,
                            month = monthKey,
                            isArabic = isArabic,
                            onSaved = onBack
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                )
            }

            LiquidTopBanner(
                message = state.error,
                onDismiss = viewModel::clearError,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }

    if (catMenuOpen) {
        LiquidCategoryPickerDialog(
            categories = state.categories,
            selectedCategoryId = selectedCategoryId,
            isArabic = isArabic,
            onSelect = { id -> if (id != null) selectedCategoryId = id },
            onDismiss = { catMenuOpen = false }
        )
    }

    if (monthPickerOpen) {
        LiquidMonthYearPickerDialog(
            initialMonthKey = monthKey,
            isArabic = isArabic,
            onSelect = { monthKey = it },
            onDismiss = { monthPickerOpen = false }
        )
    }

    val editingBudget = state.editingBudget
    if (showDeleteConfirm && editingBudget != null) {
        LiquidConfirmDeleteDialog(
            title = if (isArabic) "حذف الميزانية" else "Delete Budget",
            message = if (isArabic) "هل أنت متأكد من حذف هذه الميزانية؟" else "Are you sure you want to delete this budget?",
            isArabic = isArabic,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteBudget(editingBudget, onBack)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
fun AddGoalScreen(
    goalId: Int? = null,
    isArabic: Boolean,
    onBack: () -> Unit,
    viewModel: AddFormsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var goalName by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var initialText by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }
    val amountVisualTransformation = remember { ThousandSeparatorVisualTransformation() }

    LaunchedEffect(goalId) {
        initialized = false
        viewModel.loadGoal(goalId)
    }

    LaunchedEffect(state.editingGoal) {
        if (!initialized) {
            val editing = state.editingGoal
            if (editing != null) {
                goalName = editing.name
                targetText = money(editing.targetPiastres).replace(",", "")
                initialized = true
            } else if (goalId == null || goalId <= 0) {
                initialized = true
            }
        }
    }

    val isEditing = state.editingGoal != null
    val screenTitle = if (isEditing) {
        if (isArabic) "تعديل هدف الادخار" else "Edit Savings Goal"
    } else {
        if (isArabic) "إضافة هدف ادخار" else "Add Savings Goal"
    }

    LiquidBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                LiquidSubScreenTopBar(
                    title = screenTitle,
                    onBack = onBack,
                    trailing = {
                        if (isEditing) {
                            TextButton(
                                onClick = { showDeleteConfirm = true },
                                enabled = !state.saving
                            ) {
                                Text(
                                    text = if (isArabic) "حذف" else "Delete",
                                    color = ExpenseRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 26.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Text(
                            text = if (isArabic) "اسم الهدف" else "GOAL NAME",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = goalName,
                            onValueChange = {
                                goalName = it
                                viewModel.clearError()
                            },
                            placeholder = { Text(if (isArabic) "مثال: رحلة دهب، لابتوب جديد..." else "e.g. Dahab Trip, New Laptop...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LiquidBlue,
                                unfocusedBorderColor = OutlineSubtle,
                                focusedContainerColor = SurfaceSubtle,
                                unfocusedContainerColor = SurfaceSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isArabic) "المبلغ المستهدف (ج.م)" else "TARGET AMOUNT (EGP)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = targetText,
                            onValueChange = {
                                targetText = filterAmountInput(it)
                                viewModel.clearError()
                            },
                            placeholder = { Text(if (isArabic) "\u20668,000\u2069 ج.م" else "8,000 EGP") },
                            textStyle = TextStyle(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            ),
                            visualTransformation = amountVisualTransformation,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LiquidBlue,
                                unfocusedBorderColor = OutlineSubtle,
                                focusedContainerColor = SurfaceSubtle,
                                unfocusedContainerColor = SurfaceSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!isEditing) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (isArabic) "مدخر مبدئي (اختياري)" else "INITIAL SAVED (OPTIONAL)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = initialText,
                                onValueChange = {
                                    initialText = filterAmountInput(it)
                                    viewModel.clearError()
                                },
                                placeholder = { Text(if (isArabic) "\u20660\u2069 ج.م" else "0 EGP") },
                                visualTransformation = amountVisualTransformation,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = LiquidBlue,
                                    unfocusedBorderColor = OutlineSubtle,
                                    focusedContainerColor = SurfaceSubtle,
                                    unfocusedContainerColor = SurfaceSubtle
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                LiquidPrimaryButton(
                    text = if (isArabic) "حفظ الهدف" else "Save Goal",
                    enabled = !state.saving,
                    onClick = {
                        viewModel.saveGoal(
                            editing = state.editingGoal,
                            name = goalName,
                            targetText = targetText,
                            initialSavedText = initialText,
                            isArabic = isArabic,
                            onSaved = onBack
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                )
            }

            LiquidTopBanner(
                message = state.error,
                onDismiss = viewModel::clearError,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }

    val editingGoal = state.editingGoal
    if (showDeleteConfirm && editingGoal != null) {
        LiquidConfirmDeleteDialog(
            title = if (isArabic) "حذف الهدف" else "Delete Goal",
            message = if (isArabic) "هل أنت متأكد من حذف هدف \"${editingGoal.name}\"؟" else "Are you sure you want to delete \"${editingGoal.name}\"?",
            isArabic = isArabic,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteGoal(editingGoal, onBack)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
