package com.example.cashatk

import android.app.DatePickerDialog
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cashatk.data.AppDatabase
import com.example.cashatk.data.Transaction
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal enum class Window { DAY, WEEK, MONTH, YEAR, CUSTOM }

internal data class Span(
    val start: Long, val end: Long, val previousStart: Long, val previousEnd: Long,
    val title: String, val previousTitle: String, val count: Int
)

private data class AnalyticsData(
    val span: Span,
    val income: Long,
    val spent: Long,
    val previousIncome: Long,
    val previousSpent: Long,
    val incomeTrend: List<Long>,
    val lastIncomeTrend: List<Long>,
    val currentTrend: List<Long>,
    val previousTrend: List<Long>,
    val categories: List<Pair<String, Long>>
)

private fun cal(time: Long) = Calendar.getInstance().apply { timeInMillis = time }
private fun midnight(time: Long) = cal(time).apply {
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun label(time: Long, pattern: String, ar: Boolean): String =
    SimpleDateFormat(pattern, if (ar) Locale.forLanguageTag("ar") else Locale.ENGLISH).format(Date(time))

internal fun span(book: Book, window: Window, offset: Int, anchor: Long, customStart: Long, customEnd: Long, ar: Boolean): Span {
    val base = cal(anchor)
    var start: Long
    var end: Long
    var previousStart: Long
    var previousEnd: Long
    val title: String
    val previousTitle: String
    val count: Int
    when (window) {
        Window.DAY -> {
            base.add(Calendar.DAY_OF_MONTH, offset)
            start = midnight(base.timeInMillis)
            end = cal(start).apply { add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
            previousStart = cal(start).apply { add(Calendar.DAY_OF_MONTH, -1) }.timeInMillis
            previousEnd = start
            title = label(start, "EEE d MMM yyyy", ar)
            previousTitle = label(previousStart, "EEE d MMM yyyy", ar)
            count = 24
        }
        Window.WEEK -> {
            base.add(Calendar.WEEK_OF_YEAR, offset)
            while (base.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) base.add(Calendar.DAY_OF_MONTH, -1)
            start = midnight(base.timeInMillis)
            end = cal(start).apply { add(Calendar.DAY_OF_MONTH, 7) }.timeInMillis
            previousStart = cal(start).apply { add(Calendar.DAY_OF_MONTH, -7) }.timeInMillis
            previousEnd = start
            title = "${label(start, "d MMM", ar)} – ${label(cal(end).apply { add(Calendar.DAY_OF_MONTH, -1) }.timeInMillis, "d MMM", ar)}"
            previousTitle = "${label(previousStart, "d MMM", ar)} – ${label(cal(start).apply { add(Calendar.DAY_OF_MONTH, -1) }.timeInMillis, "d MMM", ar)}"
            count = 7
        }
        Window.MONTH -> {
            base.timeInMillis = book.start
            base.add(Calendar.MONTH, offset)
            start = monthStart(base.timeInMillis).timeInMillis
            end = monthStart(start, 1).timeInMillis
            previousStart = monthStart(start, -1).timeInMillis
            previousEnd = start
            title = label(start, "MMMM yyyy", ar)
            previousTitle = label(previousStart, "MMMM yyyy", ar)
            count = max(cal(start).getActualMaximum(Calendar.DAY_OF_MONTH), cal(previousStart).getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        Window.YEAR -> {
            base.timeInMillis = book.start
            base.set(Calendar.MONTH, Calendar.JANUARY)
            base.set(Calendar.DAY_OF_MONTH, 1)
            base.add(Calendar.YEAR, offset)
            start = midnight(base.timeInMillis)
            end = cal(start).apply { add(Calendar.YEAR, 1) }.timeInMillis
            previousStart = cal(start).apply { add(Calendar.YEAR, -1) }.timeInMillis
            previousEnd = start
            title = label(start, "yyyy", ar)
            previousTitle = label(previousStart, "yyyy", ar)
            count = 12
        }
        Window.CUSTOM -> {
            start = midnight(min(customStart, customEnd))
            end = cal(midnight(max(customStart, customEnd))).apply { add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
            val utc = java.util.TimeZone.getTimeZone("UTC")
            fun civilDay(time: Long): Long {
                val local = cal(time)
                return Calendar.getInstance(utc).apply {
                    clear()
                    set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
                }.timeInMillis / 86_400_000L
            }
            val days = (civilDay(end) - civilDay(start)).toInt().coerceAtLeast(1)
            previousStart = cal(start).apply { add(Calendar.DAY_OF_MONTH, -days) }.timeInMillis
            previousEnd = start
            title = "${label(start, "d MMM yyyy", ar)} – ${label(end - 1, "d MMM yyyy", ar)}"
            previousTitle = "${label(previousStart, "d MMM yyyy", ar)} – ${label(previousEnd - 1, "d MMM yyyy", ar)}"
            count = min(30, days)
        }
    }
    return Span(start, end, previousStart, previousEnd, title, previousTitle, count)
}

internal fun trend(rows: List<Transaction>, start: Long, end: Long, window: Window, count: Int, income:Boolean=false): List<Long> {
    val values = MutableList(count) { 0L }
    rows.filter { (it.type == "income") == income }.forEach { row ->
        val index = when (window) {
            Window.DAY -> cal(row.date).get(Calendar.HOUR_OF_DAY)
            Window.WEEK -> {
                val d = cal(start)
                var day = 0
                while (day < 6 && row.date >= cal(d.timeInMillis).apply { add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis) {
                    d.add(Calendar.DAY_OF_MONTH, 1); day++
                }
                day
            }
            Window.MONTH -> cal(row.date).get(Calendar.DAY_OF_MONTH) - 1
            Window.YEAR -> cal(row.date).get(Calendar.MONTH)
            Window.CUSTOM -> ((row.date - start).toDouble() / (end - start) * count).toInt()
        }.coerceIn(0, count - 1)
        values[index] += row.piastres
    }
    return values
}

@Composable
fun Analytics(book: Book, ar: Boolean) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var window by remember { mutableStateOf(Window.MONTH) }
    var offset by remember(book.month, window) { mutableIntStateOf(0) }
    val today = System.currentTimeMillis()
    var anchor by remember(book.month) {
        mutableLongStateOf(if (monthStart(today).timeInMillis == book.start) today else book.start)
    }
    var customStart by remember(book.month) { mutableLongStateOf(book.start) }
    var customEnd by remember(book.month) { mutableLongStateOf(cal(book.start).apply { add(Calendar.MONTH, 1); add(Calendar.DAY_OF_MONTH, -1) }.timeInMillis) }
    val selectedSpan = remember(book, ar, window, offset, anchor, customStart, customEnd) {
        span(book, window, offset, anchor, customStart, customEnd, ar)
    }
    var queryError by remember(book, selectedSpan) { mutableStateOf(false) }
    val data by produceState<AnalyticsData?>(null, book, window, selectedSpan, retry) {
        try {
            value = withContext(Dispatchers.IO) {
                val dao = AppDatabase.getInstance(context).transactionDao()
                val current = dao.getTransactionsInRange(selectedSpan.start, selectedSpan.end)
                val previous = dao.getTransactionsInRange(selectedSpan.previousStart, selectedSpan.previousEnd)
                val names = book.categories.associate { it.id to it.name }
                fun totals(rows: List<Transaction>) = rows.filter { it.type == "income" }.sumOf { it.piastres } to
                    rows.filter { it.type != "income" }.sumOf { it.piastres }
                val (income, spent) = totals(current)
                val (previousIncome, previousSpent) = totals(previous)
                AnalyticsData(selectedSpan, income, spent, previousIncome, previousSpent,
                    trend(current, selectedSpan.start, selectedSpan.end, window, selectedSpan.count,true),
                    trend(previous, selectedSpan.previousStart, selectedSpan.previousEnd, window, selectedSpan.count,true),
                    trend(current, selectedSpan.start, selectedSpan.end, window, selectedSpan.count),
                    trend(previous, selectedSpan.previousStart, selectedSpan.previousEnd, window, selectedSpan.count),
                    current.filter { it.type != "income" }.groupBy { names[it.categoryId] ?: "Other" }
                        .mapValues { (_, rows) -> rows.sumOf { it.piastres } }
                        .toList().sortedByDescending { it.second })
            }
            queryError = false
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            value = null
            queryError = true
        }
    }
    val report = data?.takeIf { it.span == selectedSpan }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val snapshot = report
        if (uri == null || snapshot == null) {
            saving = false
        } else {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { writeAnalyticsPdf(snapshot, ar, it) }
                            ?: error("Could not open file")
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

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Window.entries.forEach { option ->
                val caption = when (option) {
                    Window.DAY -> if (ar) "يوم" else "Day"
                    Window.WEEK -> if (ar) "أسبوع" else "Week"
                    Window.MONTH -> if (ar) "شهر" else "Month"
                    Window.YEAR -> if (ar) "سنة" else "Year"
                    Window.CUSTOM -> if (ar) "مخصص" else "Custom"
                }
                FilterChip(selected = window == option, onClick = { window = option }, label = { Text(caption) })
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = { offset-- }, enabled = window != Window.CUSTOM) { Text(if (ar) "›" else "‹", fontSize = 21.sp) }
            Text(selectedSpan.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
                maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            OutlinedButton(onClick = { offset++ }, enabled = window != Window.CUSTOM) { Text(if (ar) "‹" else "›", fontSize = 21.sp) }
        }
        if (window == Window.DAY || window == Window.WEEK || window == Window.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (window == Window.CUSTOM) {
                    OutlinedButton(onClick = {
                        val c = cal(customStart)
                        DatePickerDialog(context, { _, y, m, d ->
                            customStart = cal(customStart).apply { set(y, m, d) }.timeInMillis
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.weight(1f)) { Text(if (ar) "من" else "From") }
                    OutlinedButton(onClick = {
                        val c = cal(customEnd)
                        DatePickerDialog(context, { _, y, m, d ->
                            customEnd = cal(customEnd).apply { set(y, m, d) }.timeInMillis
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.weight(1f)) { Text(if (ar) "إلى" else "To") }
                } else {
                    OutlinedButton(onClick = {
                        val c = cal(anchor)
                        DatePickerDialog(context, { _, y, m, d ->
                            anchor = cal(anchor).apply { set(y, m, d) }.timeInMillis
                            offset = 0
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (ar) "اختر التاريخ" else "Choose date") }
                }
            }
        }
        if (report == null) {
            if (queryError) {
                Card(colors = CardDefaults.cardColors(containerColor = colors.errorContainer),
                    modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (ar) "تعذر تحميل التحليلات. تحقق من بيانات التطبيق وحاول مرة أخرى."
                            else "Could not load analytics. Please try again.", color = colors.onErrorContainer)
                        OutlinedButton(onClick = { queryError = false; retry++ }) {
                            Text(if (ar) "إعادة المحاولة" else "Retry")
                        }
                    }
                }
            } else androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
        } else {
            SummaryCard(report, ar)
            Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    var income by remember { mutableStateOf(false) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(!income,{income=false},{ Text(if(ar) "المصروفات" else "Expenses") })
                        FilterChip(income,{income=true},{ Text(if(ar) "الدخل" else "Income") })
                    }
                    Text(if (ar) "اضغط على الرسم لرؤية القيم" else "Tap the chart for period values",
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    if (report.income == 0L && report.spent == 0L &&
                        report.previousIncome == 0L && report.previousSpent == 0L) {
                        Text(if (ar) "لا توجد حركات مالية في هذه الفترة أو الفترة السابقة. اختر فترة أخرى أو أضف حركة مالية."
                            else "No entries in either period. Choose another period or add a transaction.",
                            modifier = Modifier.padding(vertical = 18.dp), color = colors.onSurfaceVariant)
                    } else TrendChart(report, ar, income, window)
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = colors.surface), shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (ar) "توزيع الإنفاق" else "Spending mix", style = MaterialTheme.typography.titleLarge)
                    DonutChart(report.categories, report.spent, ar)
                }
            }
            Button(onClick = {
                saving = true
                try { pdf.launch("Cashatk-analytics-${book.month}.pdf") }
                catch (_: Exception) { saving = false }
            }, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                Text(if (saving) if (ar) "جارٍ حفظ التقرير…" else "Saving report…" else
                    if (ar) "حفظ تقرير PDF" else "Save PDF report")
            }
        }
    }
}

@Composable
private fun SummaryCard(data: AnalyticsData, ar: Boolean) {
    val palette = MaterialTheme.colorScheme
    val change = data.spent - data.previousSpent
    var entered by remember(data.span) { mutableStateOf(false) }
    LaunchedEffect(data.span) { entered = true }
    val reveal by animateFloatAsState(if (entered) 1f else 0f, tween(650), label = "comparison bars")
    Card(colors = CardDefaults.cardColors(containerColor = palette.primaryContainer),
        shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (ar) "صافي التدفق النقدي" else "NET CASH FLOW", style = MaterialTheme.typography.labelLarge)
            FitAmount(money(data.income - data.spent), size = 34, color = palette.onPrimaryContainer)
            Text("EGP · ${data.span.title}", style = MaterialTheme.typography.bodySmall)
            androidx.compose.material3.HorizontalDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) { Text(if (ar) "الدخل" else "Income", style = MaterialTheme.typography.labelMedium); FitAmount(money(data.income), size = 19) }
                Column(Modifier.weight(1f)) { Text(if (ar) "المصروفات" else "Expenses", style = MaterialTheme.typography.labelMedium); FitAmount(money(data.spent), size = 19) }
            }
            val maxAmount = max(1L,max(data.income,data.spent))
            Canvas(Modifier.fillMaxWidth().height(20.dp)) {
                drawRect(Color(0xff3f8773),size=Size(size.width*(data.income.toFloat()/maxAmount)*reveal, size.height*.4f))
                drawRect(palette.primary,Offset(0f,size.height*.6f),Size(size.width*(data.spent.toFloat()/maxAmount)*reveal,size.height*.4f))
            }
            Text((if(ar) "الدخل السابق" else "Previous income")+" · EGP "+money(data.previousIncome),
                style=MaterialTheme.typography.bodySmall)
            Text(if (ar) "الإنفاق السابق: ${money(data.previousSpent)} EGP" else "Previous spending: EGP ${money(data.previousSpent)}",
                style = MaterialTheme.typography.bodySmall)
            Text(if (ar) "التغير في الإنفاق: ${money(change)} EGP" else "Spending change: EGP ${money(change)}",
                color = if (change > 0) palette.error else palette.primary,
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TrendChart(data: AnalyticsData, ar: Boolean, income:Boolean, window:Window) {
    val current = if(income) data.incomeTrend else data.currentTrend
    val previous = if(income) data.lastIncomeTrend else data.previousTrend
    val palette = MaterialTheme.colorScheme
    var chosen by remember(data.span) { mutableIntStateOf(current.size - 1) }
    var entered by remember(data.span, income) { mutableStateOf(false) }
    LaunchedEffect(data.span, income) { entered = true }
    val reveal by animateFloatAsState(if (entered) 1f else 0f, tween(650), label = "spending trend")
    val high = max(1L, max(current.maxOrNull() ?: 0L, previous.maxOrNull() ?: 0L)).toFloat()
    val primary = palette.primary
    val secondary = palette.tertiary.takeIf { it != Color.Unspecified } ?: palette.secondary
    Canvas(Modifier.fillMaxWidth().height(170.dp)
        .semantics {
            contentDescription = if (ar) "اتجاه الفترة الحالية مقارنة بالسابقة، النقطة ${chosen + 1}"
                else "Current versus previous trend, point ${chosen + 1}"
            onClick(label = if (ar) "النقطة التالية" else "Next point") {
                chosen = (chosen + 1) % current.size
                true
            }
        }
        .pointerInput(data.span, current, previous) {
        detectTapGestures { point ->
            chosen = (point.x / size.width * current.size).toInt().coerceIn(0, current.size - 1)
        }
    }) {
        val h = size.height - 18.dp.toPx()
        val w = size.width
        val count = current.size
        for (i in 0..4) {
            val y = h * i / 4f
            drawLine(palette.outlineVariant, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
        }
        fun path(values: List<Long>): Path = Path().apply {
            values.forEachIndexed { index, value ->
                val x = if (count == 1) w / 2 else w * index / (count - 1)
                val y = h - value / high * h * reveal
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(path(previous), secondary.copy(alpha = .55f), style = Stroke(width = 2.dp.toPx()))
        drawPath(path(current), primary, style = Stroke(width = 3.dp.toPx()))
        val x = if (count == 1) w / 2 else w * chosen / (count - 1)
        drawLine(primary.copy(alpha = .45f), Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
        drawCircle(primary, 5.dp.toPx(), Offset(x, h - current[chosen] / high * h * reveal))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(if (ar) "الحالية" else "Current", color = primary, style = MaterialTheme.typography.labelSmall)
        Text(if (ar) "السابقة" else "Previous", color = secondary, style = MaterialTheme.typography.labelSmall)
    }
    val mark = when(window) {
        Window.DAY -> "%02d:00".format(chosen)
        Window.YEAR -> label(cal(data.span.start).apply { add(Calendar.MONTH, chosen) }.timeInMillis,"MMM",ar)
        Window.CUSTOM -> label(data.span.start+(data.span.end-data.span.start)*chosen/current.size,"d MMM",ar)
        else -> label(cal(data.span.start).apply { add(Calendar.DAY_OF_MONTH,chosen) }.timeInMillis,"d MMM",ar)
    }
    Text("$mark · ${if (ar) "الحالية" else "Current"}: ${money(current[chosen])} · ${if (ar) "السابقة" else "Previous"}: ${money(previous[chosen])}",
        style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun DonutChart(categories: List<Pair<String, Long>>, spent: Long, ar: Boolean) {
    val palette = MaterialTheme.colorScheme
    if (spent <= 0L || categories.isEmpty()) {
        Text(if (ar) "لا توجد مصروفات في هذه الفترة." else "No expenses in this period.", color = palette.onSurfaceVariant)
        return
    }
    val colors = listOf(palette.primary, palette.secondary, Color(0xFF3F8773), Color(0xFFD19A31),
        Color(0xFF9462A8), Color(0xFFBA6A65), Color(0xFF4F78B5))
    var selected by remember(categories) { mutableIntStateOf(0) }
    var entered by remember(categories) { mutableStateOf(false) }
    LaunchedEffect(categories) { entered = true }
    val reveal by animateFloatAsState(if (entered) 1f else 0f, tween(650), label = "spending mix")
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(196.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(196.dp)
                .semantics {
                    contentDescription = "${categories[selected].first}: ${money(categories[selected].second)} EGP"
                    onClick(label = if (ar) "الفئة التالية" else "Next category") {
                        selected = (selected + 1) % categories.size
                        true
                    }
                }
                .pointerInput(categories) {
                detectTapGestures { point ->
                    val dx = point.x - size.width / 2f
                    val dy = point.y - size.height / 2f
                    val angle = ((atan2(dy, dx) * 180 / PI + 450) % 360).toFloat()
                    var cursor = 0f
                    var hit = categories.lastIndex
                    categories.forEachIndexed { index, (_, value) ->
                        cursor += value.toFloat() / spent * 360f
                        if (hit == categories.lastIndex && angle <= cursor) hit = index
                    }
                    selected = hit
                }
            }) {
                val stroke = 24.dp.toPx()
                var start = -90f
                categories.forEachIndexed { index, (_, value) ->
                    val sweep = value.toFloat() / spent * 360f * reveal
                    drawArc(colors[index % colors.size], start, sweep, false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke))
                    start += sweep
                }
            }
            AnimatedContent(targetState = selected, modifier = Modifier.size(136.dp),
                label = "selected category") { index ->
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                    Text(categories[index].first, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium)
                    FitAmount(money(categories[index].second), size = 21)
                    Text("${(categories[index].second * 100.0 / spent).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    categories.forEachIndexed { index, (name, value) ->
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { selected = index }
            .padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Canvas(Modifier.size(11.dp)) { drawCircle(colors[index % colors.size]) }
            Text(name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            FitAmount("${money(value)} · ${(value * 100.0 / spent).roundToInt()}%",
                modifier = Modifier.widthIn(min = 90.dp, max = 155.dp), size = 13)
        }
    }
}

private fun writeAnalyticsPdf(data: AnalyticsData, ar: Boolean, out: OutputStream) {
    val document = PdfDocument()
    try {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(36, 40, 32)
            textSize = 12f
            if (ar) textAlign = Paint.Align.RIGHT
        }
        val header = Paint(paint).apply { textSize = 20f; isFakeBoldText = true }
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var y = 55f
        fun line(text: String, title: Boolean = false) {
            if (page == null || y > 785f) {
                page?.let(document::finishPage)
                page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pageNumber).create())
                y = 55f
            }
            page!!.canvas.drawText(text.take(88), if (ar) 555f else 40f, y, if (title) header else paint)
            y += if (title) 36f else 23f
        }
        line("Cashatk Analytics · ${data.span.title}", true)
        line(if (ar) "جميع المبالغ بالجنيه المصري (EGP)" else "All amounts in EGP")
        line("${if (ar) "الدخل" else "Income"}: ${money(data.income)}")
        line("${if (ar) "المصروفات" else "Expenses"}: ${money(data.spent)}")
        line("${if (ar) "الصافي" else "Net"}: ${money(data.income - data.spent)}")
        y += 14f
        line("${if (ar) "الفترة السابقة" else "Previous period"}: ${data.span.previousTitle}", true)
        line("${if (ar) "الدخل" else "Income"}: ${money(data.previousIncome)}")
        line("${if (ar) "المصروفات" else "Expenses"}: ${money(data.previousSpent)}")
        y += 14f
        line(if (ar) "الإنفاق حسب الفئة" else "Spending by category", true)
        data.categories.forEach { (name, amount) -> line("$name · ${money(amount)}") }
        y += 14f
        line(if (ar) "اتجاه الإنفاق: الحالية / السابقة" else "Spending trend: current / previous", true)
        data.currentTrend.indices.forEach { index ->
            line("${index + 1}. ${money(data.currentTrend[index])} / ${money(data.previousTrend[index])}")
        }
        page?.let(document::finishPage)
        document.writeTo(out)
    } finally { document.close() }
}
