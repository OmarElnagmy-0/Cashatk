package com.example.cashatk

import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import com.example.cashatk.data.*
import java.text.DateFormat
import java.util.Date

@Composable
fun Ledger(book: Book, page: Int, ar: Boolean, date: Long, edit: (Any) -> Unit) {
    val format = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    when (page) {
        3 -> {
            val total = book.limits.values.sum()
            Text(if (ar) "الحدود المخططة  ${money(total)}" else "Planned limits  ${money(total)} EGP")
            if (book.budgets.isEmpty() && book.spending.isEmpty()) Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp)) {
                    Text(if (ar) "ضع خطة لهذا الشهر" else "Plan this month", style = MaterialTheme.typography.titleMedium)
                    Text(if (ar) "أضف حدًا لفئة حتى ترى ما تبقى منها" else "Set a category limit to track what remains", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (total > book.income) Text(if (ar) "تتجاوز الحدود الدخل" else "Planned limits exceed income",
                color = MaterialTheme.colorScheme.error)
            for (budget in book.budgets) {
                val name = book.category(budget.categoryId)
                val spent = book.spending[name] ?: 0L
                val left = budget.limitPiastres - spent
                val status = when {
                    left < 0 -> if (ar) "تجاوز" else "over"
                    else -> if (ar) "متبقٍ" else "left"
                }
                EntryRow(name, "${money(spent)} / ${money(budget.limitPiastres)}",
                    "${money(kotlin.math.abs(left))} $status", left < 0) { edit(budget) }
                LinearProgressIndicator(progress = {
                    if (budget.limitPiastres <= 0L) 0f else
                        (spent.toFloat() / budget.limitPiastres).coerceIn(0f, 1f)
                }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                    color = if (left < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
            book.spending.filterKeys { it !in book.limits }.forEach { (name, amount) ->
                val category = book.categories.firstOrNull { it.name == name }
                if (category != null) EntryRow(name, money(amount), if (ar) "+ حد" else "+ Limit") {
                    edit(Budget(categoryId = category.id, month = book.month, limitPiastres = 0))
                }
            }
        }
        4 -> {
            if (book.goals.isEmpty()) Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp)) {
                    Text(if (ar) "ابدأ هدف ادخار" else "Start a savings goal", style = MaterialTheme.typography.titleMedium)
                    Text(if (ar) "حدد مبلغًا مستهدفًا وأضف مساهماتك" else "Set a target and add contributions as you save", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            for (goal in book.goals) {
                var expanded by remember(goal.id) { mutableStateOf(false) }
                var historyCount by remember(goal.id) { mutableIntStateOf(20) }
                val saved = book.saved(goal)
                val percent = if (goal.targetPiastres <= 0) 0L else
                    (saved * 100 / goal.targetPiastres).coerceIn(0, 100)
                EntryRow(goal.name, "${money(saved)} / ${money(goal.targetPiastres)}", "$percent%") { edit(goal) }
                LinearProgressIndicator(progress = { percent / 100f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)))
                Row {
                    TextButton({ edit(Contribution(goalId = goal.id, amountPiastres = 0, date = date)) },
                        enabled = saved < goal.targetPiastres) { Text(if (ar) "+ مساهمة" else "+ Contribute") }
                    TextButton({ expanded = !expanded }) { Text(if (ar) "السجل" else "History") }
                }
                AnimatedVisibility(expanded) {
                    Column {
                        val history = book.history(goal)
                        history.take(historyCount).forEach { row ->
                            EntryRow(format.format(Date(row.date)), goal.name, money(row.amountPiastres)) { edit(row) }
                        }
                        if (history.size > historyCount) TextButton(onClick = { historyCount += 20 }) {
                            Text(if (ar) "المزيد من المساهمات" else "More contributions")
                        }
                    }
                }
                HorizontalDivider()
            }
        }
        else -> {
            var query by remember { mutableStateOf("") }
            var byAmount by remember { mutableStateOf(false) }
            var recurring by remember { mutableStateOf(false) }
            var visibleCount by remember { mutableIntStateOf(30) }
            LaunchedEffect(query, byAmount, recurring, page, book.month) { visibleCount = 30 }
            if (page == 0) Text(if (ar) "أحدث المعاملات" else "Recent transactions",
                style = MaterialTheme.typography.titleLarge)
            else {
                val total = if (page == 1) book.spent else book.income
                FitAmount("EGP ${money(total)}", Modifier.fillMaxWidth(), 30)
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(if (ar) "ابحث بالاسم أو الفئة" else "Search description or category") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(byAmount, { byAmount = !byAmount }, { Text(if (ar) "الأعلى" else "Largest first") })
                    if (page == 1) FilterChip(recurring, { recurring = !recurring }, {
                        Text(if (ar) "متكرر" else "Recurring")
                    })
                }
            }
            val rows = book.transactions.filter {
                (page == 0 || it.type == (if (page == 1) "expense" else "income")) &&
                    (!recurring || it.recurring) &&
                    (it.description.orEmpty() + " " + book.category(it.categoryId)).contains(query, true)
            }
            val shown = when {
                page == 0 -> rows.take(6)
                byAmount -> rows.sortedByDescending { it.amount }
                else -> rows
            }
            if (page != 0) Text(if (ar) "${shown.size} معاملة" else "${shown.size} entries", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (shown.isEmpty()) Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (ar) "لا توجد معاملات مطابقة" else "No matching entries", style = MaterialTheme.typography.titleMedium)
                    Text(if (query.isNotBlank()) if (ar) "جرّب بحثًا آخر أو أزل الفلاتر" else "Try another search or clear the filters" else if (ar) "أضف أول معاملة لهذا الشهر" else "Add your first entry for this month", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            shown.take(if (page == 0) 6 else visibleCount).forEach { row ->
                val category = book.category(row.categoryId)
                val expense = row.type == "expense"
                val detail = format.format(Date(row.date)) + (if (row.recurring) "  ↻" else "")
                Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                book.categories.find { it.id==row.categoryId }?.let { CategoryMark(it) }
                Spacer(Modifier.width(8.dp))
                EntryRow(row.description ?: category, if (row.description == null) detail else "$category · $detail",
                    (if (expense) "−" else "+") + money(row.piastres), expense,
                    positive = !expense, modifier = Modifier.weight(1f)) { edit(row) }
                }
            }
            if (page != 0 && shown.size > visibleCount) TextButton(onClick = { visibleCount += 30 }, modifier = Modifier.fillMaxWidth()) {
                Text(if (ar) "عرض المزيد · ${shown.size - visibleCount}" else "Load more · ${shown.size - visibleCount} remaining")
            }
        }
    }
}

@Composable
private fun EntryRow(title: String, detail: String, amount: String, warning: Boolean = false,
                     positive: Boolean = false, modifier: Modifier = Modifier, click: () -> Unit) {
    Row(modifier.fillMaxWidth().animateContentSize().clickable(role = Role.Button, onClick = click)
        .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis)
            Text(detail, style = MaterialTheme.typography.bodySmall, maxLines = 2,
                overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(6.dp))
        FitAmount(amount, Modifier.widthIn(min = 70.dp, max = 128.dp), 16,
            when { warning -> MaterialTheme.colorScheme.error; positive -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.onSurface })
    }
}
