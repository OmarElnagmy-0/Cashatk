package com.example.cashatk

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cashatk.data.Goal
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/** Native monthly overview for the local ledger. All amounts are integer piastres. */
@Composable
fun Overview(book: Book, ar: Boolean, reports: Boolean) {
    val palette = MaterialTheme.colorScheme
    val net = book.income - book.spent
    val mood = book.mood()
    val categorySpend = book.spending.entries.sortedByDescending { it.value }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri == null) {
            saving = false
        } else {
            scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out -> writeReport(book, ar, out) }
                        ?: error("Could not open the selected file")
                }
                Toast.makeText(context, if (ar) "تم حفظ التقرير" else "Report saved", Toast.LENGTH_SHORT).show()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Toast.makeText(context, if (ar) "تعذر حفظ التقرير" else "Could not save report", Toast.LENGTH_SHORT).show()
            } finally {
                saving = false
            }
            }
        }
    }
    var simulator by remember { mutableStateOf(false) }
    var daily by remember { mutableStateOf(false) }
    val moodLabel = when (mood) {
        0 -> if (ar) "قوي" else "Strong"
        1 -> if (ar) "على المسار" else "On track"
        2 -> if (ar) "المتبقي قليل" else "Running low"
        else -> if (ar) "عجز" else "Shortfall"
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = palette.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.linearGradient(listOf(palette.primaryContainer, palette.secondaryContainer, palette.surface)))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (ar) "صافي التدفق النقدي" else "NET CASH FLOW", style = MaterialTheme.typography.labelLarge,
                            color = palette.onPrimaryContainer)
                        FitAmount(money(net), modifier = Modifier.fillMaxWidth(), size = 34,
                            color = if (net < 0) palette.error else palette.onPrimaryContainer)
                        Text("EGP · " + book.month, style = MaterialTheme.typography.bodySmall, color = palette.onPrimaryContainer)
                        Spacer(Modifier.height(9.dp))
                        Text(moodLabel, modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (mood == 3) palette.errorContainer else palette.surface.copy(alpha = .8f))
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                            color = if (mood == 3) palette.onErrorContainer else palette.onSurface,
                            style = MaterialTheme.typography.labelMedium)
                    }
                    Box(modifier = Modifier.size(92.dp).clip(CircleShape)
                        .background(palette.primary.copy(alpha = .10f))
                        .clickable { simulator = true },
                        contentAlignment = Alignment.Center) { Pip(mood, 78) }
                }
                HorizontalDivider(color = palette.onPrimaryContainer.copy(alpha = .16f))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Metric(if (ar) "الدخل" else "Income", book.income, Modifier.weight(1f))
                    Metric(if (ar) "المصروفات" else "Expenses", book.spent, Modifier.weight(1f))
                }
                OutlinedButton(onClick = { simulator = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (ar) "جرّب إنفاقًا افتراضيًا مع بيب" else "Preview spending with Pip")
                }
            }
        }

        if (!reports) {
            OverviewCard(if (ar) "حركة المال اليومية" else "Cash flow") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChartToggle(if (ar) "تراكمي" else "Running", !daily) { daily = false }
                    ChartToggle(if (ar) "يومي" else "Daily", daily) { daily = true }
                }
                Spacer(Modifier.height(12.dp))
                CashChart(if (book.transactions.isEmpty()) emptyList() else book.daily, daily, ar)
            }
        }

        OverviewCard(if (ar) "الإنفاق حسب الفئة" else "Spending by category") {
            if (categorySpend.isEmpty()) {
                EmptyOverview(if (ar) "لا توجد مصروفات هذا الشهر. أضف مصروفًا لترى توزيع الإنفاق." else
                    "No expenses this month. Add an expense to see the breakdown.")
            } else {
                categorySpend.forEach { (name, amount) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        FitAmount(money(amount), modifier = Modifier.widthIn(min = 70.dp, max = 140.dp), size = 16)
                    }
                    LinearProgressIndicator(
                        progress = { if (book.spent == 0L) 0f else (amount.toFloat() / book.spent).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)),
                        color = palette.primary,
                        trackColor = palette.surfaceVariant
                    )
                    Spacer(Modifier.height(7.dp))
                }
            }
        }

        OverviewCard(if (ar) "حالة الميزانيات" else "Budget status") {
            if (book.limits.isEmpty()) {
                EmptyOverview(if (ar) "حدّد ميزانية لفئة لتظهر هنا." else "Set a category budget to see its progress here.")
            } else {
                book.limits.toList().sortedBy { it.first }.forEach { (name, limit) ->
                    val spent = book.spending[name] ?: 0L
                    val left = limit - spent
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        FitAmount("${money(abs(left))} ${if (left < 0) if (ar) "زيادة" else "over" else if (ar) "متبقي" else "left"}",
                            modifier = Modifier.widthIn(min = 82.dp, max = 145.dp), size = 14,
                            color = if (left < 0) palette.error else palette.onSurfaceVariant,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { if (limit <= 0L) 0f else (spent.toFloat() / limit).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)),
                        color = if (left < 0) palette.error else palette.primary,
                        trackColor = palette.surfaceVariant
                    )
                    Spacer(Modifier.height(9.dp))
                }
            }
        }

        OverviewCard(if (ar) "أهداف الادخار" else "Savings goals") {
            if (book.goals.isEmpty()) {
                EmptyOverview(if (ar) "أنشئ هدف ادخار لتتابع تقدمك." else "Create a savings goal to track progress.")
            } else {
                book.goals.forEach { goal ->
                    val saved = book.saved(goal)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(goal.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${min(100, if (goal.targetPiastres > 0) (saved * 100 / goal.targetPiastres).toInt() else 0)}%",
                            fontWeight = FontWeight.SemiBold)
                    }
                    LinearProgressIndicator(
                        progress = { if (goal.targetPiastres <= 0) 0f else (saved.toFloat() / goal.targetPiastres).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)),
                        color = palette.primary,
                        trackColor = palette.surfaceVariant
                    )
                    FitAmount("${money(saved)} / ${money(goal.targetPiastres)}",
                        modifier = Modifier.fillMaxWidth(), size = 14, color = palette.onSurfaceVariant)
                    Spacer(Modifier.height(7.dp))
                }
            }
        }

        if (reports) {
            OverviewCard(if (ar) "مقارنة الأشهر" else "Month comparison") {
                ReportRow(if (ar) "مصروفات الشهر السابق" else "Previous spending", money(book.previousSpent))
                ReportRow(if (ar) "التغير" else "Change", money(book.spent - book.previousSpent))
                ReportRow(if (ar) "مصروفات متكررة" else "Recurring expenses", money(book.recurring))
                ReportRow(if (ar) "حدود الميزانية" else "Planned limits", money(book.limits.values.sum()))
                ReportRow(if (ar) "المدخرات" else "Saved toward goals", money(book.goals.sumOf { book.saved(it) }))
            }
            Button(onClick = {
                saving = true
                try { pdf.launch("Cashatk-${book.month}.pdf") }
                catch (_: Exception) { saving = false }
            }, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                Text(if (saving) if (ar) "جارٍ حفظ التقرير…" else "Saving report…" else
                    if (ar) "حفظ تقرير PDF" else "Save PDF report")
            }
        }
    }

    if (simulator) {
        val ceiling = max(1_000f, max(book.income, book.spent).toFloat() / 100f)
        var amount by remember(book.month) { mutableFloatStateOf(0f) }
        val hypothetical = (amount * 100).roundToLong()
        val after = net - hypothetical
        AlertDialog(
            onDismissRequest = { simulator = false },
            title = { Text(if (ar) "جرّب الإنفاق مع بيب" else "Preview spending with Pip") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (ar) "هذا تقدير فقط، ولن يُحفظ." else "Try an amount. This preview will not be saved.")
                    Pip(book.mood(after), 76)
                    Slider(value = amount, onValueChange = { amount = it }, valueRange = 0f..ceiling)
                    ReportRow(if (ar) "إنفاق افتراضي" else "Hypothetical expense", money(hypothetical))
                    ReportRow(if (ar) "الصافي بعد الإنفاق" else "Net after spending", money(after))
                }
            },
            confirmButton = { Button(onClick = { simulator = false }) { Text(if (ar) "تم" else "Done") } }
        )
    }
}

@Composable
private fun EmptyOverview(message: String) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .45f))
        .padding(18.dp), contentAlignment = Alignment.CenterStart) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Metric(label: String, value: Long, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        FitAmount(money(value), modifier = Modifier.fillMaxWidth(), size = 19,
            color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun OverviewCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun ChartToggle(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) Button(onClick = onClick) { Text(label) }
    else OutlinedButton(onClick = onClick) { Text(label) }
}

@Composable
private fun ReportRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium)
        FitAmount(value, modifier = Modifier.widthIn(min = 70.dp, max = 150.dp), size = 14)
    }
}

@Composable
private fun CashChart(changes: List<Long>, bars: Boolean, ar: Boolean) {
    if (changes.isEmpty()) {
        Text(if (ar) "أضف حركة مالية لعرض الرسم." else "Add a transaction to see the chart.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val values = if (bars) changes else changes.runningFold(0L) { total, n -> total + n }.drop(1)
    val maxAbs = max(1L, values.maxOf { abs(it) }).toFloat()
    val chartSummary = changes.mapIndexed { index, value ->
        "${index + 1}: ${money(value)}"
    }.joinToString(", ")
    var entered by remember(values, bars) { mutableStateOf(false) }
    LaunchedEffect(values, bars) { entered = true }
    val reveal by animateFloatAsState(if (entered) 1f else 0f, tween(650), label = "cash chart")
    val color = MaterialTheme.colorScheme.primary
    val axis = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = Modifier.fillMaxWidth().height(154.dp)
        .semantics { contentDescription =
            (if (ar) "التدفق النقدي اليومي، " else "Daily cash flow, ") + chartSummary }) {
        val mid = size.height / 2f
        drawLine(axis, Offset(0f, mid), Offset(size.width, mid), strokeWidth = 2.dp.toPx())
        if (bars) {
            val step = size.width / values.size
            values.forEachIndexed { index, value ->
                val x = step * (index + .5f)
                val y = mid - value / maxAbs * (mid - 10.dp.toPx()) * reveal
                drawLine(if (value < 0) Color(0xFFC55742) else color, Offset(x, mid), Offset(x, y),
                    strokeWidth = max(3.dp.toPx(), step * .55f))
            }
        } else {
            val path = Path()
            values.forEachIndexed { index, value ->
                val x = if (values.size == 1) size.width / 2 else size.width * index / (values.size - 1)
                val y = mid - value / maxAbs * (mid - 10.dp.toPx()) * reveal
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = Stroke(width = 3.dp.toPx()))
        }
    }
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text("1", style = MaterialTheme.typography.labelSmall)
        Text(if (ar) "اليوم" else "Day", style = MaterialTheme.typography.labelSmall)
        Text(changes.size.toString(), style = MaterialTheme.typography.labelSmall)
    }
}

private fun writeReport(book: Book, ar: Boolean, out: OutputStream) {
    val pdf = PdfDocument()
    try {
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(36, 40, 32)
            textSize = 12f
            if (ar) textAlign = Paint.Align.RIGHT
        }
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(168, 53, 24)
            textSize = 20f
            isFakeBoldText = true
            if (ar) textAlign = Paint.Align.RIGHT
        }
        var y = 55f
        fun nextPage() {
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
            y = 55f
        }
        fun line(text: String, heading: Boolean = false) {
            if (y > 785f) nextPage()
            page.canvas.drawText(text.take(90), if (ar) 555f else 40f, y, if (heading) accent else ink)
            y += if (heading) 38f else 23f
        }
        line("Cashatk  /  ${book.month}", true)
        line(if (ar) "جميع المبالغ بالجنيه المصري (EGP)" else "All amounts in EGP")
        line("${if (ar) "الدخل" else "Income"}: ${money(book.income)}")
        line("${if (ar) "المصروفات" else "Expenses"}: ${money(book.spent)}")
        line("${if (ar) "صافي التدفق النقدي" else "Net cash flow"}: ${money(book.income - book.spent)}")
        line("${if (ar) "مصروفات الشهر السابق" else "Previous month expenses"}: ${money(book.previousSpent)}")
        line("${if (ar) "المصروفات المتكررة" else "Recurring expenses"}: ${money(book.recurring)}")
        y += 14f
        line(if (ar) "الإنفاق حسب الفئة" else "Spending by category", true)
        book.spending.toList().sortedByDescending { it.second }.forEach { (name, amount) ->
            line("$name  -  ${money(amount)}")
        }
        y += 14f
        line(if (ar) "حدود الميزانية الشهرية" else "Monthly limits", true)
        book.limits.forEach { (name, limit) ->
            line("$name  -  ${money(limit)} limit / ${money(book.spending[name] ?: 0)} spent")
        }
        y += 14f
        line(if (ar) "أهداف الادخار" else "Savings goals", true)
        book.goals.forEach { goal ->
            line("${goal.name}  -  ${money(book.saved(goal))} / ${money(goal.targetPiastres)}")
        }
        pdf.finishPage(page)
        pdf.writeTo(out)
    } finally {
        pdf.close()
    }
}
