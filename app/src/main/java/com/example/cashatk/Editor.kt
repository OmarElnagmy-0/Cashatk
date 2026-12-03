package com.example.cashatk

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import com.example.cashatk.data.AppDatabase
import com.example.cashatk.data.Budget
import com.example.cashatk.data.Category
import com.example.cashatk.data.Contribution
import com.example.cashatk.data.Goal
import com.example.cashatk.data.Transaction
import com.example.cashatk.data.RecurringSchedule
import com.example.cashatk.data.RecurringEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale

private fun editDay(time: Long) = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(time))
private fun parseDay(value: String): Long = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
    isLenient = false
}.parse(value)?.time ?: throw IllegalArgumentException("Enter a valid date (YYYY-MM-DD)")
private fun parseMoney(value: String): Long {
    val result = parseAmount(value) ?: throw IllegalArgumentException("Enter a valid amount with up to two decimal places")
    require(result in 1..9_999_999_999L) { "Amount must be positive and below EGP 100 million" }
    return result
}
private fun moneyText(piastres: Long) = BigDecimal(piastres).movePointLeft(2).stripTrailingZeros().toPlainString()

/** Local editor for the four ledger record types. */
@Composable
fun Editor(book: Book, item: Any, ar: Boolean, close: () -> Unit, saved: () -> Unit,
           importFile: (() -> Unit)? = null) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    fun label(en: String, arabic: String) = if (ar) arabic else en
    val title = when (item) {
        is Transaction -> if (item.type == "income") "Income" else "Expense"
        is Budget -> "Budget"
        is Goal -> "Savings goal"
        is Contribution -> "Contribution"
        is RecurringSchedule -> "Recurring schedule"
        else -> return
    }
    var name by remember(item) { mutableStateOf(when (item) {
        is Transaction -> item.description.orEmpty()
        is Goal -> item.name
        is RecurringSchedule -> item.name
        else -> ""
    }) }
    var amount by remember(item) { mutableStateOf(when (item) {
        is Transaction -> if (item.amount > 0) BigDecimal.valueOf(item.amount).stripTrailingZeros().toPlainString() else ""
        is Budget -> if (item.limitPiastres > 0) moneyText(item.limitPiastres) else ""
        is Goal -> if (item.targetPiastres > 0) moneyText(item.targetPiastres) else ""
        is Contribution -> if (item.amountPiastres > 0) moneyText(item.amountPiastres) else ""
        is RecurringSchedule -> if (item.amountPiastres > 0) moneyText(item.amountPiastres) else ""
        else -> ""
    }) }
    var category by remember(item) { mutableStateOf(book.categories.firstOrNull { c ->
        c.id == when (item) { is Transaction -> item.categoryId; is Budget -> item.categoryId;
            is RecurringSchedule -> item.categoryId; else -> -1 }
    }?.name.orEmpty()) }
    var date by remember(item) { mutableStateOf(when (item) {
        is Transaction -> editDay(item.date)
        is Contribution -> editDay(item.date)
        is Budget -> item.month + "-01"
        is RecurringSchedule -> item.startDay
        is Goal -> if (item.id == 0) book.month + "-01" else context.getSharedPreferences("CashatkGoalDates", Context.MODE_PRIVATE)
            .getString(item.id.toString(), "2000-01-01") ?: "2000-01-01"
        else -> editDay(System.currentTimeMillis())
    }) }
    var recurring by remember(item, book.schedules) {
        val transaction = item as? Transaction
        val linked = book.schedules.firstOrNull { it.id == transaction?.scheduleId }
        mutableStateOf(linked?.active ?: (transaction?.recurring == true))
    }
    var interval by remember(item) { mutableStateOf((item as? RecurringSchedule)?.interval ?: "monthly") }
    var intervalCount by remember(item) { mutableStateOf(((item as? RecurringSchedule)?.every ?: 1).toString()) }
    var intervalOpen by remember { mutableStateOf(false) }
    var endDay by remember(item) { mutableStateOf((item as? RecurringSchedule)?.endDay.orEmpty()) }
    var active by remember(item) { mutableStateOf((item as? RecurringSchedule)?.active ?: true) }
    var scheduleType by remember(item) { mutableStateOf((item as? RecurringSchedule)?.type ?: "expense") }
    var typeOpen by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    fun submit(remove: Boolean) {
        if (busy) return
        busy = true
        error = ""
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val db = AppDatabase.getInstance(context)
                    val goalDates = context.getSharedPreferences("CashatkGoalDates", Context.MODE_PRIVATE)
                    db.withTransaction {
                        val cents = if (remove) 0 else parseMoney(amount)
                        val millis = if (remove) 0 else parseDay(date)
                        suspend fun categoryId(): Int {
                            val label = category.trim()
                            require(label.isNotBlank() && label.length <= 32) { "Choose a category" }
                            val dao = db.categoryDao()
                            val existing = dao.getAllCategories().firstOrNull { it.name.equals(label, true) }
                            if (existing != null) return existing.id
                            dao.insertCategory(Category(name = label, icon = "ic_cat_general"))
                            return dao.getAllCategories().first { it.name.equals(label, true) }.id
                        }
                        when (item) {
                            is Transaction -> {
                                if (remove) db.transactionDao().deleteTransaction(item)
                                else {
                                    require(name.length <= 2000) { "Description is too long" }
                                    val schedules = db.recurringScheduleDao()
                                    val linkedRule = item.scheduleId?.let { id ->
                                        schedules.getAllSchedules().firstOrNull { it.id == id }
                                    }
                                    var scheduleId = linkedRule?.id
                                    var scheduledDay = if (linkedRule == null) null else item.scheduledDay
                                    if (recurring && linkedRule == null) {
                                        val every = intervalCount.toIntOrNull()
                                            ?: throw IllegalArgumentException("Enter a repeat count")
                                        require(every in 1..365) { "Repeat count must be between 1 and 365" }
                                        val end = endDay.trim().ifEmpty { null }
                                        require(end == null || (end.length == 10 && parseDay(end) >= millis)) { "Invalid end date" }
                                        val occurrenceDay = item.scheduledDay ?: date
                                        val schedule = RecurringSchedule(endDay=end, categoryId = categoryId(), amountPiastres = cents,
                                            name = name.trim().ifEmpty { category.trim() }, type = item.type,
                                            interval = interval, every = every, startDay = occurrenceDay,
                                            nextDay = RecurringEngine.next(occurrenceDay, interval, occurrenceDay, every))
                                        scheduleId = schedules.insertSchedule(schedule).toInt()
                                        scheduledDay = occurrenceDay
                                    }
                                    if (linkedRule != null && linkedRule.active != recurring) {
                                        schedules.updateSchedule(linkedRule.copy(active = recurring))
                                    }
                                    val value = item.copy(categoryId = categoryId(), amount = cents / 100.0,
                                        description = name.trim().ifEmpty { null }, date = millis,
                                        recurring = recurring, scheduleId = scheduleId, scheduledDay = scheduledDay)
                                    if (item.id == 0) db.transactionDao().insertTransaction(value)
                                    else db.transactionDao().updateTransaction(value)
                                }
                            }
                            is Budget -> {
                                if (remove) db.budgetDao().deleteBudget(item)
                                else {
                                    val month = date.take(7)
                                    val cat = categoryId()
                                    require(book.budgets.none { it.id != item.id && it.month == month && it.categoryId == cat }) {
                                        "This category already has a budget for this month"
                                    }
                                    val value = item.copy(categoryId = cat, month = month, limitPiastres = cents)
                                    if (item.id == 0) db.budgetDao().insertBudget(value) else db.budgetDao().updateBudget(value)
                                }
                            }
                            is Goal -> {
                                if (remove) {
                                    db.goalDao().deleteGoal(item)
                                    goalDates.edit().remove(item.id.toString()).apply()
                                } else {
                                    require(name.trim().isNotEmpty() && name.length <= 64) { "Enter a goal name" }
                                    if (item.id > 0) {
                                        val history = db.contributionDao().getContributionsForGoal(item.id)
                                        require(history.sumOf { it.amountPiastres } <= cents) { "Target is below amount saved" }
                                        require(history.all { it.date >= millis }) { "Start date is after a contribution" }
                                    }
                                    val value = item.copy(name = name.trim(), targetPiastres = cents)
                                    if (item.id == 0) {
                                        db.goalDao().insertGoal(value)
                                        val newId = db.goalDao().getAllGoals().maxOf { it.id }
                                        goalDates.edit().putString(newId.toString(), date).apply()
                                    } else {
                                        db.goalDao().updateGoal(value)
                                        goalDates.edit().putString(item.id.toString(), date).apply()
                                    }
                                }
                            }
                            is Contribution -> {
                                if (remove) db.contributionDao().deleteContribution(item)
                                else {
                                    val goal = book.goals.firstOrNull { it.id == item.goalId }
                                        ?: throw IllegalArgumentException("Choose a goal")
                                    val start = goalDates.getString(goal.id.toString(), "2000-01-01") ?: "2000-01-01"
                                    require(date >= start) { "Date is before goal start" }
                                    val prior = db.contributionDao().getContributionsForGoal(goal.id)
                                        .filter { it.id != item.id }.sumOf { it.amountPiastres }
                                    require(prior + cents <= goal.targetPiastres) { "Contribution exceeds remaining target" }
                                    val value = item.copy(amountPiastres = cents, date = millis)
                                    if (item.id == 0) db.contributionDao().insertContribution(value)
                                    else db.contributionDao().updateContribution(value)
                                }
                            }
                            is RecurringSchedule -> {
                                if (remove) db.recurringScheduleDao().deleteSchedule(item)
                                else {
                                    require(name.trim().isNotEmpty() && name.length <= 64) { "Enter a schedule name" }
                                    require(scheduleType == "expense" || scheduleType == "income") { "Choose a type" }
                                    val every = intervalCount.toIntOrNull()
                                        ?: throw IllegalArgumentException("Enter a repeat count")
                                    require(every in 1..365) { "Repeat count must be between 1 and 365" }
                                    if (endDay.isNotBlank()) {
                                        parseDay(endDay)
                                        require(endDay >= date) { "End date is before start date" }
                                    }
                                    val next = if (item.id == 0 || item.startDay != date || item.interval != interval || item.every != every)
                                        date else item.nextDay
                                    val value = item.copy(categoryId = categoryId(), amountPiastres = cents,
                                        name = name.trim(), type = scheduleType, interval = interval, every = every,
                                        startDay = date, nextDay = next, endDay = endDay.ifBlank { null }, active = active)
                                    if (item.id == 0) db.recurringScheduleDao().insertSchedule(value)
                                    else db.recurringScheduleDao().updateSchedule(value)
                                }
                            }
                        }
                    }
                }
                RecurringEngine.start(context)
                saved()
            } catch (e: Exception) {
                error = e.message ?: "Could not save"
                busy = false
                deleting = false
            }
        }
    }

    val itemId = when (item) {
        is Transaction -> item.id
        is Budget -> item.id
        is Goal -> item.id
        is Contribution -> item.id
        is RecurringSchedule -> item.id
        else -> 0
    }
    val localizedTitle = if (ar) when (item) {
        is Transaction -> if (item.type == "income") "دخل" else "مصروف"
        is Budget -> "ميزانية"
        is Goal -> "هدف ادخار"
        is RecurringSchedule -> "جدول متكرر"
        else -> "مساهمة"
    } else title
    val dialogTitle = (if (itemId == 0) label("Add ", "إضافة ") else label("Edit ", "تعديل ")) + localizedTitle
    fun pickDate() {
        val selected = Calendar.getInstance().apply {
            timeInMillis = runCatching { parseDay(date) }.getOrDefault(System.currentTimeMillis())
        }
        DatePickerDialog(context, { _, year, month, day ->
            date = "%04d-%02d-%02d".format(Locale.US, year, month + 1, day)
        }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH)).show()
    }
    fun pickEndDate() {
        val selected = Calendar.getInstance().apply {
            timeInMillis = runCatching { parseDay(endDay.ifBlank { date }) }.getOrDefault(System.currentTimeMillis())
        }
        DatePickerDialog(context, { _, year, month, day ->
            endDay = "%04d-%02d-%02d".format(Locale.US, year, month + 1, day)
        }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH)).show()
    }
    fun periodLabel(period: String) = if (!ar) period else when (period) {
        "daily" -> "يومي"
        "weekly" -> "أسبوعي"
        "monthly" -> "شهري"
        "yearly" -> "سنوي"
        else -> period
    }
    val unit = when (interval) { "daily" -> "day"; "weekly" -> "week"; "monthly" -> "month"; else -> "year" }
    val needsRule = item is Transaction && recurring &&
        book.schedules.none { schedule -> schedule.id == item.scheduleId }

    AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(dialogTitle) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (item is Goal || item is Transaction || item is RecurringSchedule) OutlinedTextField(
                    value = name, onValueChange = { name = it }, label = { Text(if (item is Goal) label("Name", "الاسم") else label("Description", "الوصف")) },
                    singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amount, onValueChange = { amount = it },
                    label = { Text(label("Amount (EGP)", "المبلغ (جنيه)")) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth())
                if (item is Transaction || item is Budget || item is RecurringSchedule) {
                    var choosing by remember { mutableStateOf(false) }
                    FilledTonalButton(onClick={ focusManager.clearFocus(); choosing=!choosing }) {
                        Text(label("Category","الفئة")+" · "+category.ifBlank { label("Choose","اختر") }+" ▾")
                    }
                    AnimatedVisibility(choosing, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        CategoryGrid(book.categories, category, ar) { category = it; choosing=false }
                    }
                }
                FilledTonalButton(onClick = { focusManager.clearFocus(); pickDate() }) {
                    Text(label("Date: ", "التاريخ: ") + date + " ▾")
                }
                if (item is Transaction) TextButton(onClick = { recurring = !recurring; focusManager.clearFocus() }) {
                    Text(if (recurring) label("✓ Repeats automatically", "✓ مصروف متكرر") else label("Set repeat schedule", "○ تحديد كمتكرر"))
                }
                AnimatedVisibility(item is RecurringSchedule || needsRule,
                    enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(label("Repeat schedule", "جدول التكرار"), style = androidx.compose.material3.MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { intervalOpen = true }) {
                        Text(label("Repeat: ", "التكرار: ") + periodLabel(interval) + " ▾")
                    }
                    DropdownMenu(expanded = intervalOpen, onDismissRequest = { intervalOpen = false }) {
                        listOf("daily", "weekly", "monthly", "yearly").forEach { choice ->
                            DropdownMenuItem(text = { Text(periodLabel(choice)) }, onClick = { interval = choice; intervalOpen = false })
                        }
                    }
                    OutlinedTextField(value = intervalCount, onValueChange = { intervalCount = it },
                        label = { Text(label("Every N $unit(s) (1–365)", "كل (١–٣٦٥)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    FilledTonalButton(onClick = { focusManager.clearFocus(); pickEndDate() }) {
                        Text(label("Ends: ", "ينتهي: ") + endDay.ifBlank { label("Never", "بدون تاريخ") } + " ▾")
                    }
                    if (endDay.isNotBlank()) TextButton(onClick = { endDay = "" }) {
                        Text(label("No end date", "إزالة تاريخ الانتهاء"))
                    }
                  }
                }
                if (item is RecurringSchedule) {
                    TextButton(onClick = { typeOpen = true }) { Text(label("Type: ", "النوع: ") + scheduleType + " ▾") }
                    DropdownMenu(expanded = typeOpen, onDismissRequest = { typeOpen = false }) {
                        listOf("expense", "income").forEach { choice ->
                            DropdownMenuItem(text = { Text(choice) }, onClick = { scheduleType = choice; typeOpen = false })
                        }
                    }
                    TextButton(onClick = { active = !active }) {
                        Text(if (active) label("✓ Active — tap to pause", "✓ نشط — إيقاف مؤقت")
                            else label("○ Paused — tap to resume", "○ متوقف — استئناف"))
                    }
                }
                if (item is Transaction && item.id == 0 && item.type == "expense" && importFile != null) {
                    TextButton(onClick = importFile) { Text(label("Scan receipt / Import", "مسح إيصال / استيراد")) }
                }
                if (error.isNotEmpty()) Text(error, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { Button(enabled = !busy, onClick = { focusManager.clearFocus(); submit(deleting) }) {
            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else Text(if (deleting) label("Confirm delete", "تأكيد الحذف") else label("Save", "حفظ"))
        } },
        dismissButton = {
            if (itemId > 0 && !deleting)
                TextButton(enabled = !busy, onClick = { deleting = true }) {
                    Text(label("Delete", "حذف"), color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
            TextButton(enabled = !busy, onClick = { if (deleting) deleting = false else close() }) {
                Text(if (deleting) label("Back", "رجوع") else label("Cancel", "إلغاء"))
            }
        }
    )
}
