package com.example.cashatk.ui.screens.add

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.cashatk.ui.components.LiquidPrimaryButton
import com.example.cashatk.ui.components.LiquidSubScreenTopBar
import com.example.cashatk.ui.components.LiquidTopBanner
import com.example.cashatk.ui.components.ThousandSeparatorVisualTransformation
import com.example.cashatk.ui.components.filterAmountInput
import com.example.cashatk.ui.theme.ExpenseBorder
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.ExpenseTint
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.OutlineSubtle
import com.example.cashatk.ui.theme.SurfaceSubtle
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary
import com.example.cashatk.utils.CategoryIconHelper
import com.example.cashatk.utils.formatCurrency
import com.example.cashatk.utils.formatFullDate
import com.example.cashatk.utils.formatIsoDay
import com.example.cashatk.utils.formatTime
import com.example.cashatk.utils.money
import com.example.cashatk.utils.piastres
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AddTransactionScreen(
    type: String,
    transactionId: Int? = null,
    isArabic: Boolean,
    onBack: () -> Unit,
    viewModel: AddFormsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isIncome = type == "income"
    val amountVisualTransformation = remember { ThousandSeparatorVisualTransformation() }

    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableIntStateOf(0) }
    var timestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var recurring by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf("monthly") }
    var customEveryText by remember { mutableStateOf("10") }
    var customUnit by remember { mutableStateOf("daily") }
    var endDay by remember { mutableStateOf<String?>(null) }
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(transactionId) {
        initialized = false
        viewModel.loadTransaction(transactionId)
    }

    LaunchedEffect(state.editingTransaction, state.editingSchedule, state.categories) {
        if (!initialized && state.categories.isNotEmpty()) {
            val editing = state.editingTransaction
            if (editing != null) {
                amountText = money(editing.piastres).replace(",", "")
                description = editing.description.orEmpty()
                selectedCategoryId = editing.categoryId
                timestamp = editing.date
                recurring = editing.recurring
                val sched = state.editingSchedule
                if (sched != null) {
                    if (sched.every > 1) {
                        repeatMode = "custom"
                        customEveryText = sched.every.toString()
                        customUnit = sched.interval
                    } else {
                        repeatMode = sched.interval
                    }
                    endDay = sched.endDay
                }
                initialized = true
            } else if (transactionId == null || transactionId <= 0) {
                val defaultCat = if (isIncome) {
                    state.categories.firstOrNull { it.name.contains("salary", true) || it.name.contains("income", true) }
                        ?: state.categories.first()
                } else {
                    state.categories.first()
                }
                selectedCategoryId = defaultCat.id
                initialized = true
            }
        }
    }

    LaunchedEffect(type, selectedCategoryId, amountText, timestamp, state.editingTransaction) {
        viewModel.checkBudgetOverspend(
            type = type,
            categoryId = selectedCategoryId,
            amountText = amountText,
            timestamp = timestamp,
            editing = state.editingTransaction
        )
    }

    val selectedCategory = state.categories.firstOrNull { it.id == selectedCategoryId }

    val screenTitle = when {
        state.editingTransaction != null && isIncome -> if (isArabic) "تعديل دخل" else "Edit Income"
        state.editingTransaction != null -> if (isArabic) "تعديل مصروف" else "Edit Expense"
        isIncome -> if (isArabic) "إضافة دخل" else "Add Income"
        else -> if (isArabic) "إضافة مصروف" else "Add Expense"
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
                        val editing = state.editingTransaction
                        if (editing != null) {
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
                            text = if (isArabic) "المبلغ (ج.م)" else "AMOUNT (EGP)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = {
                                amountText = filterAmountInput(it)
                                viewModel.clearError()
                            },
                            placeholder = { Text(if (isArabic) "\u20660.00\u2069 ج.م" else "0.00 EGP") },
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
                            text = if (isArabic) "الفئة" else "CATEGORY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            onClick = { categoryMenuOpen = true },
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
                            text = if (isArabic) "الوصف" else "DESCRIPTION",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            placeholder = { Text(if (isArabic) "مثال: كارفور، مرتب..." else "e.g. Carrefour, Salary...") },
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
                            text = if (isArabic) "التاريخ والوقت" else "DATE & TIME",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = {
                                    val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d ->
                                            cal.set(Calendar.YEAR, y)
                                            cal.set(Calendar.MONTH, m)
                                            cal.set(Calendar.DAY_OF_MONTH, d)
                                            timestamp = cal.timeInMillis
                                        },
                                        cal.get(Calendar.YEAR),
                                        cal.get(Calendar.MONTH),
                                        cal.get(Calendar.DAY_OF_MONTH)
                                    ).apply {
                                        datePicker.maxDate = System.currentTimeMillis()
                                    }.show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceSubtle,
                                border = BorderStroke(1.dp, OutlineSubtle)
                            ) {
                                Text(
                                    text = "${formatFullDate(timestamp, isArabic)} ▾",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            cal.set(Calendar.HOUR_OF_DAY, hour)
                                            cal.set(Calendar.MINUTE, minute)
                                            timestamp = cal.timeInMillis
                                        },
                                        cal.get(Calendar.HOUR_OF_DAY),
                                        cal.get(Calendar.MINUTE),
                                        false
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceSubtle,
                                border = BorderStroke(1.dp, OutlineSubtle)
                            ) {
                                Text(
                                    text = "${formatTime(timestamp, isArabic)} ▾",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "تكرار تلقائي (Recurring)" else "Repeat Schedule (Recurring)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = recurring,
                                onCheckedChange = { recurring = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = LiquidBlue)
                            )
                        }

                        if (recurring) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val row1 = listOf(
                                "daily" to if (isArabic) "يومي" else "Daily",
                                "weekly" to if (isArabic) "أسبوعي" else "Weekly",
                                "monthly" to if (isArabic) "شهري" else "Monthly"
                            )
                            val row2 = listOf(
                                "yearly" to if (isArabic) "سنوي" else "Yearly",
                                "custom" to if (isArabic) "مخصص" else "Custom"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row1.forEach { (key, label) ->
                                    val selected = repeatMode == key
                                    Surface(
                                        onClick = { repeatMode = key },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) LiquidBlue else SurfaceSubtle,
                                        border = if (!selected) BorderStroke(1.dp, OutlineSubtle) else null
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) Color.White else TextSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row2.forEach { (key, label) ->
                                    val selected = repeatMode == key
                                    Surface(
                                        onClick = { repeatMode = key },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) LiquidBlue else SurfaceSubtle,
                                        border = if (!selected) BorderStroke(1.dp, OutlineSubtle) else null
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) Color.White else TextSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            if (repeatMode == "custom") {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (isArabic) "التكرار كل" else "REPEAT EVERY",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = customEveryText,
                                        onValueChange = { raw ->
                                            customEveryText = raw.filter { it.isDigit() }.take(3)
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = LiquidBlue,
                                            unfocusedBorderColor = OutlineSubtle,
                                            focusedContainerColor = SurfaceSubtle,
                                            unfocusedContainerColor = SurfaceSubtle
                                        ),
                                        modifier = Modifier.width(76.dp)
                                    )
                                    val units = listOf(
                                        "daily" to if (isArabic) "أيام" else "Days",
                                        "weekly" to if (isArabic) "أسابيع" else "Weeks",
                                        "monthly" to if (isArabic) "شهور" else "Months"
                                    )
                                    units.forEach { (unitKey, unitLabel) ->
                                        val selected = customUnit == unitKey
                                        Surface(
                                            onClick = { customUnit = unitKey },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) LiquidBlue else SurfaceSubtle,
                                            border = if (!selected) BorderStroke(1.dp, OutlineSubtle) else null
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(vertical = 12.dp)
                                            ) {
                                                Text(
                                                    text = unitLabel,
                                                    color = if (selected) Color.White else TextSecondary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (isArabic) "تاريخ الانتهاء (اختياري)" else "END DATE (OPTIONAL)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        val cal = Calendar.getInstance().apply {
                                            val parsed = endDay?.let {
                                                runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(it)?.time }.getOrNull()
                                            }
                                            timeInMillis = parsed ?: (timestamp + 30L * 86_400_000L)
                                        }
                                        DatePickerDialog(
                                            context,
                                            { _, y, m, d ->
                                                endDay = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                                            },
                                            cal.get(Calendar.YEAR),
                                            cal.get(Calendar.MONTH),
                                            cal.get(Calendar.DAY_OF_MONTH)
                                        ).apply {
                                            datePicker.minDate = timestamp
                                        }.show()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = SurfaceSubtle,
                                    border = BorderStroke(1.dp, OutlineSubtle)
                                ) {
                                    val label = endDay?.let { formatIsoDay(it, isArabic) }
                                        ?: if (isArabic) "بدون تاريخ انتهاء" else "No end date"
                                    Text(
                                        text = "$label ▾",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (endDay != null) TextPrimary else TextSecondary,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                                if (endDay != null) {
                                    TextButton(onClick = { endDay = null }) {
                                        Text(
                                            text = if (isArabic) "مسح" else "Clear",
                                            color = ExpenseRed,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        state.budgetOverByPiastres?.let { overBy ->
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = ExpenseTint,
                                border = BorderStroke(1.dp, ExpenseBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = ExpenseRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val catDisplay = CategoryIconHelper.localizedCategoryName(selectedCategory?.name, isArabic)
                                    val overFmt = formatCurrency(overBy, isArabic)
                                    Text(
                                        text = if (isArabic) {
                                            "تنبيه: هذا المبلغ يتجاوز ميزانية \"$catDisplay\" بمقدار $overFmt"
                                        } else {
                                            "Warning: This exceeds your \"$catDisplay\" budget by $overFmt"
                                        },
                                        color = ExpenseRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                LiquidPrimaryButton(
                    text = if (isIncome) {
                        if (isArabic) "حفظ الدخل" else "Save Income"
                    } else {
                        if (isArabic) "حفظ المصروف" else "Save Expense"
                    },
                    enabled = !state.saving,
                    onClick = {
                        val resolvedInterval = if (repeatMode == "custom") customUnit else repeatMode
                        val resolvedEvery = if (repeatMode == "custom") (customEveryText.toIntOrNull() ?: 1).coerceIn(1, 365) else 1
                        viewModel.saveTransaction(
                            editing = state.editingTransaction,
                            type = type,
                            amountText = amountText,
                            categoryId = selectedCategoryId,
                            description = description,
                            timestamp = timestamp,
                            recurring = recurring,
                            interval = resolvedInterval,
                            every = resolvedEvery,
                            endDay = if (recurring) endDay else null,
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

    if (categoryMenuOpen) {
        LiquidCategoryPickerDialog(
            categories = state.categories,
            selectedCategoryId = selectedCategoryId,
            isArabic = isArabic,
            onSelect = { id -> if (id != null) selectedCategoryId = id },
            onDismiss = { categoryMenuOpen = false }
        )
    }

    val editingTx = state.editingTransaction
    if (showDeleteConfirm && editingTx != null) {
        LiquidConfirmDeleteDialog(
            title = if (isArabic) "حذف المعاملة" else "Delete Transaction",
            message = if (isArabic) "هل أنت متأكد من حذف هذه المعاملة؟" else "Are you sure you want to delete this transaction?",
            isArabic = isArabic,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteTransaction(editingTx, onBack)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
