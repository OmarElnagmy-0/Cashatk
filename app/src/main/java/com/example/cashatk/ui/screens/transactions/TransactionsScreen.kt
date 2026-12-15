package com.example.cashatk.ui.screens.transactions

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cashatk.data.Category
import com.example.cashatk.data.Transaction
import com.example.cashatk.ui.components.CategoryIconBadge
import com.example.cashatk.ui.components.LiquidCategoryPickerDialog
import com.example.cashatk.ui.components.LiquidGlassCard
import com.example.cashatk.ui.components.LiquidPrimaryButton
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.ExpenseTint
import com.example.cashatk.ui.theme.GlassBorder
import com.example.cashatk.ui.theme.GlassSurface
import com.example.cashatk.ui.theme.IncomeGreen
import com.example.cashatk.ui.theme.IncomeTint
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.LiquidPrimaryBrush
import com.example.cashatk.ui.theme.OutlineSubtle
import com.example.cashatk.ui.theme.PrimaryAccentTint
import com.example.cashatk.ui.theme.SurfaceSubtle
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary
import com.example.cashatk.utils.CategoryIconHelper
import com.example.cashatk.utils.extractGoalName
import com.example.cashatk.utils.formatCurrency
import com.example.cashatk.utils.formatDateAndTime
import com.example.cashatk.utils.formatFullDate
import com.example.cashatk.utils.isGoalTransaction
import com.example.cashatk.utils.money
import com.example.cashatk.utils.monthStart
import com.example.cashatk.utils.piastres
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun TransactionsTabContent(
    isArabic: Boolean,
    onEditTransaction: (Transaction) -> Unit,
    viewModel: TransactionsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = state.filter.query,
                onValueChange = viewModel::updateQuery,
                placeholder = {
                    Text(
                        text = if (isArabic) "ابحث بالفئة..." else "Search by category...",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = LiquidBlue,
                        modifier = Modifier.size(20.dp)
                    )
                },
                singleLine = true,
                maxLines = 1,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LiquidBlue,
                    unfocusedBorderColor = GlassBorder,
                    focusedContainerColor = GlassSurface,
                    unfocusedContainerColor = GlassSurface
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
            )
            Box(
                modifier = Modifier
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(LiquidPrimaryBrush)
                    .clickable { viewModel.setFilterSheetOpen(true) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    val count = state.filter.activeCount
                    Text(
                        text = if (count > 0) {
                            if (isArabic) "فلتر ($count)" else "Filters ($count)"
                        } else {
                            if (isArabic) "فلتر" else "Filters"
                        },
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val expSelected = state.filter.type == "expense"
            QuickFilterPill(
                label = if (isArabic) "مصروفات" else "Expenses",
                selected = expSelected,
                activeBg = ExpenseRed,
                inactiveBg = ExpenseTint,
                inactiveText = ExpenseRed,
                onClick = { viewModel.toggleType("expense") }
            )
            val incSelected = state.filter.type == "income"
            QuickFilterPill(
                label = if (isArabic) "الدخل" else "Income",
                selected = incSelected,
                activeBg = IncomeGreen,
                inactiveBg = IncomeTint,
                inactiveText = IncomeGreen,
                onClick = { viewModel.toggleType("income") }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (state.filteredTransactions.isEmpty()) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isArabic) "لا توجد معاملات مطابقة" else "No matching transactions",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 132.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.filteredTransactions, key = { it.id }) { tx ->
                    TransactionListCard(
                        transaction = tx,
                        category = state.categoriesById[tx.categoryId],
                        isArabic = isArabic,
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }
        }
    }

    if (state.filterSheetOpen) {
        FilterBottomSheet(
            initial = state.filter,
            categories = state.categories,
            isArabic = isArabic,
            onDismiss = { viewModel.setFilterSheetOpen(false) },
            onReset = viewModel::resetFilter,
            onApply = viewModel::applyFullFilter
        )
    }
}

@Composable
private fun QuickFilterPill(
    label: String,
    selected: Boolean,
    activeBg: Color,
    inactiveBg: Color,
    inactiveText: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) activeBg else inactiveBg,
        border = if (!selected) BorderStroke(1.dp, GlassBorder) else null
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else inactiveText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TransactionListCard(
    transaction: Transaction,
    category: Category?,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val isIncome = transaction.type == "income"
    val isGoal = isGoalTransaction(transaction.description)
    val catTitle = if (isGoal) {
        val gName = extractGoalName(transaction.description)
        if (isArabic) "هدف · $gName" else "Goal · $gName"
    } else {
        CategoryIconHelper.localizedCategoryName(category?.name, isArabic)
    }
    val dateText = formatDateAndTime(transaction.date, isArabic)
    val desc = if (isGoal) "" else transaction.description?.trim().orEmpty()
    val suffix = if (transaction.recurring) {
        if (isArabic) " · متكرر" else " · Recurring"
    } else ""
    val subtitle = if (desc.isNotEmpty()) "$desc · $dateText$suffix" else "$dateText$suffix"

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(
                icon = if (isGoal) Icons.Rounded.Flag else CategoryIconHelper.getVector(category?.icon),
                size = 40.dp,
                iconSize = 20.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = catTitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatCurrency(transaction.piastres, isArabic, if (isIncome) "+" else "-"),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (isIncome) IncomeGreen else ExpenseRed
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterBottomSheet(
    initial: TransactionFilter,
    categories: List<Category>,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onApply: (TransactionFilter) -> Unit
) {
    var draft by remember { mutableStateOf(initial) }
    var catMenuOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xF7FFFFFF),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "فلترة المعاملات" else "Filter Transactions",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onReset) {
                    Text(
                        text = if (isArabic) "إعادة ضبط" else "Reset",
                        color = LiquidBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isArabic) "النوع" else "TYPE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickFilterPill(
                        label = if (isArabic) "الكل" else "All",
                        selected = draft.type == null,
                        activeBg = LiquidBlue,
                        inactiveBg = SurfaceSubtle,
                        inactiveText = TextPrimary,
                        onClick = { draft = draft.copy(type = null) }
                    )
                    QuickFilterPill(
                        label = if (isArabic) "مصروف" else "Expense",
                        selected = draft.type == "expense",
                        activeBg = ExpenseRed,
                        inactiveBg = ExpenseTint,
                        inactiveText = ExpenseRed,
                        onClick = { draft = draft.copy(type = "expense") }
                    )
                    QuickFilterPill(
                        label = if (isArabic) "دخل" else "Income",
                        selected = draft.type == "income",
                        activeBg = IncomeGreen,
                        inactiveBg = IncomeTint,
                        inactiveText = IncomeGreen,
                        onClick = { draft = draft.copy(type = "income") }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isArabic) "الفترة الزمنية" else "DATE RANGE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = {
                            val cal = Calendar.getInstance().apply {
                                draft.fromDate?.let { timeInMillis = it }
                            }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val ts = Calendar.getInstance().apply {
                                        set(y, m, d, 0, 0, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }.timeInMillis
                                    val adjustedTo = draft.toDate?.let { if (it < ts) ts else it }
                                    draft = draft.copy(fromDate = ts, toDate = adjustedTo)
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
                        val fromPrefix = if (isArabic) "من: " else "From: "
                        val anyLabel = if (isArabic) "الكل" else "Any"
                        Text(
                            text = draft.fromDate?.let { "$fromPrefix${formatFullDate(it, isArabic)}" } ?: "$fromPrefix$anyLabel",
                            fontSize = 12.sp,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Surface(
                        onClick = {
                            val cal = Calendar.getInstance().apply {
                                draft.toDate?.let { timeInMillis = it }
                            }
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val ts = Calendar.getInstance().apply {
                                        set(y, m, d, 23, 59, 59)
                                        set(Calendar.MILLISECOND, 999)
                                    }.timeInMillis
                                    draft = draft.copy(toDate = ts)
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).apply {
                                datePicker.maxDate = System.currentTimeMillis()
                                draft.fromDate?.let { datePicker.minDate = it }
                            }.show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, OutlineSubtle)
                    ) {
                        val toPrefix = if (isArabic) "إلى: " else "To: "
                        val anyLabel = if (isArabic) "الكل" else "Any"
                        Text(
                            text = draft.toDate?.let { "$toPrefix${formatFullDate(it, isArabic)}" } ?: "$toPrefix$anyLabel",
                            fontSize = 12.sp,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isArabic) "الفئة" else "CATEGORY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                val selectedCat = categories.firstOrNull { it.id == draft.categoryId }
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
                        if (selectedCat != null) {
                            CategoryIconBadge(
                                icon = CategoryIconHelper.getVector(selectedCat.icon),
                                size = 32.dp,
                                iconSize = 16.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Text(
                            text = selectedCat?.let { CategoryIconHelper.localizedCategoryName(it.name, isArabic) }
                                ?: if (isArabic) "كل الفئات" else "All Categories",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text("▾", color = TextSecondary)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isArabic) "الترتيب" else "SORT BY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickFilterPill(
                        label = if (isArabic) "الأحدث" else "Newest",
                        selected = draft.sort == TransactionSort.NEWEST,
                        activeBg = LiquidBlue,
                        inactiveBg = SurfaceSubtle,
                        inactiveText = TextPrimary,
                        onClick = { draft = draft.copy(sort = TransactionSort.NEWEST) }
                    )
                    QuickFilterPill(
                        label = if (isArabic) "الأكبر" else "Largest",
                        selected = draft.sort == TransactionSort.LARGEST,
                        activeBg = LiquidBlue,
                        inactiveBg = SurfaceSubtle,
                        inactiveText = TextPrimary,
                        onClick = { draft = draft.copy(sort = TransactionSort.LARGEST) }
                    )
                    QuickFilterPill(
                        label = if (isArabic) "الأصغر" else "Smallest",
                        selected = draft.sort == TransactionSort.SMALLEST,
                        activeBg = LiquidBlue,
                        inactiveBg = SurfaceSubtle,
                        inactiveText = TextPrimary,
                        onClick = { draft = draft.copy(sort = TransactionSort.SMALLEST) }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "المتكررة فقط" else "Recurring only",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = draft.recurringOnly,
                        onCheckedChange = { draft = draft.copy(recurringOnly = it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = LiquidBlue)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "رسائل البنك فقط" else "Bank SMS only",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = draft.bankSmsOnly,
                        onCheckedChange = { draft = draft.copy(bankSmsOnly = it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = LiquidBlue)
                    )
                }
            }

            LiquidPrimaryButton(
                text = if (isArabic) "تطبيق الفلاتر" else "Apply Filters",
                onClick = { onApply(draft) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (catMenuOpen) {
        LiquidCategoryPickerDialog(
            categories = categories,
            selectedCategoryId = draft.categoryId,
            isArabic = isArabic,
            showAllOption = true,
            onSelect = { draft = draft.copy(categoryId = it) },
            onDismiss = { catMenuOpen = false }
        )
    }
}
