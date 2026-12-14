package com.example.cashatk.ui.screens.planning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cashatk.data.Budget
import com.example.cashatk.data.Category
import com.example.cashatk.data.Goal
import com.example.cashatk.data.RecurringSchedule
import com.example.cashatk.data.Transaction
import com.example.cashatk.ui.components.CategoryIconBadge
import com.example.cashatk.ui.components.LiquidConfirmDeleteDialog
import com.example.cashatk.ui.components.LiquidGlassCard
import com.example.cashatk.ui.components.LiquidPrimaryButton
import com.example.cashatk.ui.components.ThousandSeparatorVisualTransformation
import com.example.cashatk.ui.components.filterAmountInput
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.GlassBorder
import com.example.cashatk.ui.theme.GlassSurface
import com.example.cashatk.ui.theme.IncomeGreen
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.LiquidPrimaryBrush
import com.example.cashatk.ui.theme.OutlineSubtle
import com.example.cashatk.ui.theme.PrimaryAccentTint
import com.example.cashatk.ui.theme.SurfaceSubtle
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary
import com.example.cashatk.utils.CategoryIconHelper
import com.example.cashatk.utils.formatCurrency
import com.example.cashatk.utils.formatIsoDay
import com.example.cashatk.utils.formatMonthYear
import com.example.cashatk.utils.money
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PlanningTabContent(
    isArabic: Boolean,
    onEditGoal: (Goal) -> Unit,
    onEditBudget: (Budget) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    viewModel: PlanningViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var contributingGoal by remember { mutableStateOf<GoalProgressItem?>(null) }
    var deletingSchedule by remember { mutableStateOf<RecurringSchedule?>(null) }

    val tabs = if (isArabic) listOf("الأهداف", "الميزانيات", "المتكرر") else listOf("Goals", "Budgets", "Recurring")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = GlassSurface,
            border = BorderStroke(1.2.dp, GlassBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                tabs.forEachIndexed { index, label ->
                    val selected = state.selectedTab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .then(
                                if (selected) Modifier.background(LiquidPrimaryBrush)
                                else Modifier
                            )
                            .clickable { viewModel.selectTab(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (state.selectedTab) {
            0 -> GoalsTabList(
                goals = state.goals,
                isArabic = isArabic,
                onGoalClick = onEditGoal,
                onAddContribution = { contributingGoal = it }
            )
            1 -> BudgetsTabList(
                monthStartMillis = state.budgetMonthStart,
                budgets = state.budgets,
                isArabic = isArabic,
                onPrevMonth = { viewModel.shiftBudgetMonth(-1) },
                onNextMonth = { viewModel.shiftBudgetMonth(1) },
                onBudgetClick = onEditBudget
            )
            else -> RecurringTabList(
                schedules = state.schedules,
                categoriesById = state.categoriesById,
                isArabic = isArabic,
                onScheduleClick = { schedule ->
                    viewModel.resolveTransactionForSchedule(schedule) { tx ->
                        if (tx != null) onEditTransaction(tx)
                    }
                },
                onToggleActive = viewModel::toggleScheduleActive,
                onDeleteSchedule = { deletingSchedule = it }
            )
        }
    }

    contributingGoal?.let { item ->
        AddContributionDialog(
            goalItem = item,
            isArabic = isArabic,
            onDismiss = { contributingGoal = null },
            onSave = { amount, onError ->
                viewModel.addContribution(
                    goalItem = item,
                    amountText = amount,
                    isArabic = isArabic,
                    onError = onError,
                    onSaved = { contributingGoal = null }
                )
            }
        )
    }

    deletingSchedule?.let { schedule ->
        LiquidConfirmDeleteDialog(
            title = if (isArabic) "حذف التكرار" else "Delete Recurring",
            message = if (isArabic) "هل أنت متأكد من حذف هذا الجدول المتكرر؟" else "Are you sure you want to delete this recurring schedule?",
            isArabic = isArabic,
            onConfirm = {
                viewModel.deleteSchedule(schedule)
                deletingSchedule = null
            },
            onDismiss = { deletingSchedule = null }
        )
    }
}

@Composable
private fun GoalsTabList(
    goals: List<GoalProgressItem>,
    isArabic: Boolean,
    onGoalClick: (Goal) -> Unit,
    onAddContribution: (GoalProgressItem) -> Unit
) {
    if (goals.isEmpty()) {
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (isArabic) "لا توجد أهداف ادخار بعد" else "No savings goals yet",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isArabic) "اضغط على + لإضافة هدف جديد" else "Tap + to create a savings goal.",
                fontSize = 13.sp,
                color = TextSecondary
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(goals, key = { it.goal.id }) { item ->
            val completed = item.progress >= 1f
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(18.dp),
                onClick = { onGoalClick(item.goal) }
            ) {
                Text(
                    text = item.goal.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${formatCurrency(item.savedPiastres, isArabic)} / ${formatCurrency(item.goal.targetPiastres, isArabic)} · \u2066${(item.progress * 100).roundToInt()}%\u2069",
                    fontSize = 13.sp,
                    fontWeight = if (completed) FontWeight.Bold else FontWeight.Normal,
                    color = if (completed) IncomeGreen else TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(OutlineSubtle)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(item.progress.coerceAtLeast(0.02f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .then(
                                if (completed) Modifier.background(IncomeGreen)
                                else Modifier.background(LiquidPrimaryBrush)
                            )
                    )
                }
                if (!completed) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        onClick = { onAddContribution(item) },
                        shape = RoundedCornerShape(16.dp),
                        color = PrimaryAccentTint
                    ) {
                        Text(
                            text = if (isArabic) "+ إضافة مبلغ" else "+ Add Contribution",
                            color = LiquidBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetsTabList(
    monthStartMillis: Long,
    budgets: List<BudgetProgressItem>,
    isArabic: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onBudgetClick: (Budget) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onPrevMonth) {
                    Text("‹", fontSize = 22.sp, color = LiquidBlue, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = formatMonthYear(monthStartMillis, isArabic),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                TextButton(onClick = onNextMonth) {
                    Text("›", fontSize = 22.sp, color = LiquidBlue, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (budgets.isEmpty()) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isArabic) "لا توجد ميزانيات لهذا الشهر" else "No budgets for this month",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isArabic) "اضغط على + لإضافة ميزانية لفئة" else "Tap + to set a monthly category budget.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
            return
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(budgets, key = { it.budget.id }) { item ->
                val warning = item.progress >= 0.85f
                val barColor = if (warning) ExpenseRed else IncomeGreen
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { onBudgetClick(item.budget) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryIconBadge(icon = CategoryIconHelper.getVector(item.categoryIcon))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = CategoryIconHelper.localizedCategoryName(item.categoryName, isArabic),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            val statusText = if (item.remainingPiastres >= 0L) {
                                "${formatCurrency(item.remainingPiastres, isArabic)} ${if (isArabic) "متبقي" else "left"}"
                            } else {
                                "${formatCurrency(abs(item.remainingPiastres), isArabic)} ${if (isArabic) "تجاوز" else "over"}"
                            }
                            Text(
                                text = statusText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = barColor
                            )
                        }
                        Text(
                            text = "\u2066${money(item.spentPiastres)} / ${money(item.budget.limitPiastres)}\u2069",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(OutlineSubtle)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(item.progress.coerceAtLeast(0.02f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(5.dp))
                                .background(barColor)
                        )
                    }
                }
            }
        }
    }
}

private fun formatScheduleInterval(schedule: RecurringSchedule, isArabic: Boolean): String {
    if (schedule.every > 1) {
        val unit = when (schedule.interval) {
            "daily" -> if (isArabic) "أيام" else "days"
            "weekly" -> if (isArabic) "أسابيع" else "weeks"
            "monthly" -> if (isArabic) "شهور" else "months"
            else -> if (isArabic) "سنوات" else "years"
        }
        return if (isArabic) "مخصص · كل ${schedule.every} $unit" else "Custom · Every ${schedule.every} $unit"
    }
    return when (schedule.interval) {
        "daily" -> if (isArabic) "يومي" else "Daily"
        "weekly" -> if (isArabic) "أسبوعي" else "Weekly"
        "monthly" -> if (isArabic) "شهري" else "Monthly"
        else -> if (isArabic) "سنوي" else "Yearly"
    }
}

@Composable
private fun RecurringTabList(
    schedules: List<RecurringSchedule>,
    categoriesById: Map<Int, Category>,
    isArabic: Boolean,
    onScheduleClick: (RecurringSchedule) -> Unit,
    onToggleActive: (RecurringSchedule, Boolean) -> Unit,
    onDeleteSchedule: (RecurringSchedule) -> Unit
) {
    if (schedules.isEmpty()) {
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (isArabic) "لا توجد معاملات متكررة" else "No recurring schedules",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isArabic) "فعّل Repeat Schedule عند إضافة مصروف أو دخل" else "Enable Repeat Schedule when adding an expense or income.",
                fontSize = 13.sp,
                color = TextSecondary
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(schedules, key = { it.id }) { schedule ->
            val cat = categoriesById[schedule.categoryId]
            val isIncome = schedule.type == "income"
            val titleText = schedule.name.ifBlank {
                CategoryIconHelper.localizedCategoryName(cat?.name, isArabic)
            }
            val intervalText = formatScheduleInterval(schedule, isArabic)
            val nextFormatted = formatIsoDay(schedule.nextDay, isArabic)
            val pausedSuffix = if (!schedule.active) {
                if (isArabic) " · متوقف مؤقتاً" else " · Paused"
            } else ""

            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(16.dp),
                onClick = { onScheduleClick(schedule) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconBadge(icon = CategoryIconHelper.getVector(cat?.icon))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titleText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "$intervalText$pausedSuffix",
                            fontSize = 12.sp,
                            fontWeight = if (!schedule.active) FontWeight.Bold else FontWeight.Normal,
                            color = if (!schedule.active) ExpenseRed else TextSecondary
                        )
                        Text(
                            text = if (isArabic) "القادم: $nextFormatted" else "Next: $nextFormatted",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                        schedule.endDay?.let { end ->
                            val endFormatted = formatIsoDay(end, isArabic)
                            Text(
                                text = if (isArabic) "ينتهي: $endFormatted" else "Ends: $endFormatted",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatCurrency(schedule.amountPiastres, isArabic, if (isIncome) "+" else "-"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isIncome) IncomeGreen else ExpenseRed
                        )
                    }
                    Switch(
                        checked = schedule.active,
                        onCheckedChange = { onToggleActive(schedule, it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = LiquidBlue)
                    )
                    TextButton(onClick = { onDeleteSchedule(schedule) }) {
                        Text("✕", color = ExpenseRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddContributionDialog(
    goalItem: GoalProgressItem,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, (String) -> Unit) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var inlineError by remember { mutableStateOf<String?>(null) }
    val amountVisualTransformation = remember { ThousandSeparatorVisualTransformation() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFAFFFFFF),
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = if (isArabic) "إضافة لـ ${goalItem.goal.name}" else "Add to ${goalItem.goal.name}",
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isArabic) {
                        "المتبقي: ${formatCurrency(goalItem.remainingPiastres, true)}"
                    } else {
                        "Remaining: ${formatCurrency(goalItem.remainingPiastres, false)}"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = filterAmountInput(it)
                        inlineError = null
                    },
                    label = { Text(if (isArabic) "المبلغ (ج.م)" else "Amount (EGP)") },
                    visualTransformation = amountVisualTransformation,
                    isError = inlineError != null,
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
                inlineError?.let { err ->
                    Text(
                        text = err,
                        color = ExpenseRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            LiquidPrimaryButton(
                text = if (isArabic) "إضافة" else "Add",
                enabled = amount.isNotBlank(),
                onClick = { onSave(amount) { inlineError = it } },
                modifier = Modifier.height(44.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel", color = TextSecondary)
            }
        }
    )
}
