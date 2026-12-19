package com.example.cashatk.ui.screens.analytics

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cashatk.ui.components.LiquidGlassCard
import com.example.cashatk.ui.theme.ExpenseRed
import com.example.cashatk.ui.theme.GlassBorder
import com.example.cashatk.ui.theme.GlassSurface
import com.example.cashatk.ui.theme.IncomeGreen
import com.example.cashatk.ui.theme.LiquidBlue
import com.example.cashatk.ui.theme.OutlineSubtle
import com.example.cashatk.ui.theme.TextPrimary
import com.example.cashatk.ui.theme.TextSecondary
import com.example.cashatk.utils.CategoryIconHelper
import com.example.cashatk.utils.formatCurrency
import com.example.cashatk.utils.formatFullDate
import java.util.Calendar
import kotlin.math.roundToInt

private val SHORT_MONTHS_EN = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)
private val SHORT_MONTHS_AR = arrayOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
)

private fun formatBucketLabel(bucket: PeriodBucket, isArabic: Boolean): String {
    val startCal = Calendar.getInstance().apply { timeInMillis = bucket.startMillis }
    val endCal = Calendar.getInstance().apply { timeInMillis = bucket.endMillis }
    if (bucket.isMonthly) {
        val monthName = if (isArabic) SHORT_MONTHS_AR[startCal.get(Calendar.MONTH)] else SHORT_MONTHS_EN[startCal.get(Calendar.MONTH)]
        return if (bucket.multiYear) {
            val yy = startCal.get(Calendar.YEAR) % 100
            "$monthName \u2066'$yy\u2069"
        } else {
            monthName
        }
    }
    val d1 = startCal.get(Calendar.DAY_OF_MONTH)
    val m1 = startCal.get(Calendar.MONTH) + 1
    val d2 = endCal.get(Calendar.DAY_OF_MONTH)
    val m2 = endCal.get(Calendar.MONTH) + 1
    return if (d1 == d2 && m1 == m2) {
        "\u2066$d1/$m1\u2069"
    } else {
        "\u2066$d1/$m1 - $d2/$m2\u2069"
    }
}

@Composable
fun AnalyticsTabContent(
    isArabic: Boolean,
    viewModel: AnalyticsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DateRangePill(
                label = if (isArabic) "من" else "FROM",
                value = formatFullDate(state.fromDate, isArabic),
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = state.fromDate }
                    DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            val ts = Calendar.getInstance().apply {
                                set(y, m, d, 0, 0, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis
                            viewModel.setFromDate(ts)
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).apply {
                        datePicker.maxDate = System.currentTimeMillis()
                    }.show()
                },
                modifier = Modifier.weight(1f)
            )
            DateRangePill(
                label = if (isArabic) "إلى" else "TO",
                value = formatFullDate(state.toDate, isArabic),
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = state.toDate }
                    DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            val ts = Calendar.getInstance().apply {
                                set(y, m, d, 23, 59, 59)
                                set(Calendar.MILLISECOND, 999)
                            }.timeInMillis
                            viewModel.setToDate(ts)
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).apply {
                        datePicker.maxDate = System.currentTimeMillis()
                        datePicker.minDate = state.fromDate
                    }.show()
                },
                modifier = Modifier.weight(1f)
            )
        }

        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(
                text = if (isArabic) "الدخل مقابل المصروفات" else "Income vs Expenses",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(label = if (isArabic) "الدخل" else "Income", color = IncomeGreen)
                LegendDot(label = if (isArabic) "المصروفات" else "Expenses", color = ExpenseRed)
            }
            val selectedBucket = state.selectedBucketIndex?.let { state.buckets.getOrNull(it) }
            if (selectedBucket != null) {
                Spacer(modifier = Modifier.height(10.dp))
                TooltipPill(
                    text = "${formatBucketLabel(selectedBucket, isArabic)} · ${formatCurrency(selectedBucket.incomePiastres, isArabic, "+")} / ${formatCurrency(selectedBucket.expensePiastres, isArabic, "-")}"
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            val maxBar = state.buckets.maxOfOrNull { maxOf(it.incomePiastres, it.expensePiastres) } ?: 0L
            if (maxBar <= 0L) {
                Text(
                    text = if (isArabic) "لا توجد بيانات في هذه الفترة" else "No entries in this date range",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .height(165.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    state.buckets.forEachIndexed { idx, bucket ->
                        val isSelected = state.selectedBucketIndex == idx
                        val incFrac = (bucket.incomePiastres.toFloat() / maxBar.toFloat()).coerceIn(0.05f, 1f)
                        val expFrac = (bucket.expensePiastres.toFloat() / maxBar.toFloat()).coerceIn(0.05f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .widthIn(min = 74.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) LiquidBlue.copy(alpha = 0.08f) else Color.Transparent)
                                .clickable { viewModel.selectBucket(idx) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .fillMaxHeight(if (bucket.incomePiastres > 0L) incFrac else 0.04f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(IncomeGreen)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .fillMaxHeight(if (bucket.expensePiastres > 0L) expFrac else 0.04f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ExpenseRed)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatBucketLabel(bucket, isArabic),
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) LiquidBlue else TextSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(
                text = if (isArabic) "الإنفاق حسب الفئة" else "Spending by Category",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (state.categoryBreakdown.isEmpty()) {
                Text(
                    text = if (isArabic) "لا توجد مصروفات في هذه الفترة" else "No expenses in this period",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.categoryBreakdown.forEach { item ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = CategoryIconHelper.localizedCategoryName(item.name, isArabic),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${formatCurrency(item.amountPiastres, isArabic)} (\u2066${(item.percentage * 100).roundToInt()}%\u2069)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ExpenseRed
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(OutlineSubtle)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(item.percentage.coerceAtLeast(0.03f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(ExpenseRed)
                                )
                            }
                        }
                    }
                }
            }
        }

        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(
                text = if (isArabic) "اتجاه الدخل والمصروفات" else "Income & Expense Trend",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            val activeTrend = state.selectedTrendIndex?.let { state.buckets.getOrNull(it) }
            if (activeTrend != null) {
                Spacer(modifier = Modifier.height(8.dp))
                TooltipPill(
                    text = "${formatBucketLabel(activeTrend, isArabic)} · ${formatCurrency(activeTrend.incomePiastres, isArabic, "+")} / ${formatCurrency(activeTrend.expensePiastres, isArabic, "-")}"
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            val hasTrendData = state.buckets.any { it.incomePiastres > 0L || it.expensePiastres > 0L }
            if (!hasTrendData) {
                Text(
                    text = if (isArabic) "لا توجد بيانات في هذه الفترة" else "No entries in this date range",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            } else {
                InteractiveTrendChart(
                    buckets = state.buckets,
                    isArabic = isArabic,
                    selectedIndex = state.selectedTrendIndex,
                    onSelectIndex = viewModel::selectTrendPoint
                )
            }
        }
    }
}

@Composable
private fun DateRangePill(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = GlassSurface,
        border = BorderStroke(1.2.dp, GlassBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$value ▾",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
private fun TooltipPill(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = TextPrimary
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun InteractiveTrendChart(
    buckets: List<PeriodBucket>,
    isArabic: Boolean,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit
) {
    val maxVal = buckets.maxOfOrNull { maxOf(it.incomePiastres, it.expensePiastres) }?.coerceAtLeast(1L) ?: 1L
    val slotWidth = 76.dp
    val totalWidth = (slotWidth * buckets.size).coerceAtLeast(280.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Canvas(
            modifier = Modifier
                .width(totalWidth)
                .height(140.dp)
                .pointerInput(buckets) {
                    detectTapGestures { offset ->
                        if (buckets.size == 1) {
                            onSelectIndex(0)
                        } else {
                            val slotPx = size.width / buckets.size.toFloat()
                            val idx = (offset.x / slotPx).toInt().coerceIn(0, buckets.lastIndex)
                            onSelectIndex(idx)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val padY = 14.dp.toPx()
            val usableH = (h - padY * 2).coerceAtLeast(1f)
            val slotPx = w / buckets.size.coerceAtLeast(1).toFloat()

            fun pointX(index: Int): Float = slotPx * index + slotPx / 2f

            fun pointY(value: Long): Float =
                padY + usableH * (1f - (value.toFloat() / maxVal.toFloat()))

            val incPath = Path()
            val expPath = Path()
            buckets.forEachIndexed { i, pt ->
                val x = pointX(i)
                val yInc = pointY(pt.incomePiastres)
                val yExp = pointY(pt.expensePiastres)
                if (i == 0) {
                    incPath.moveTo(x, yInc)
                    expPath.moveTo(x, yExp)
                } else {
                    incPath.lineTo(x, yInc)
                    expPath.lineTo(x, yExp)
                }
            }

            if (buckets.size > 1) {
                drawPath(
                    path = incPath,
                    color = IncomeGreen,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = expPath,
                    color = ExpenseRed,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            buckets.forEachIndexed { i, pt ->
                val x = pointX(i)
                val yInc = pointY(pt.incomePiastres)
                val yExp = pointY(pt.expensePiastres)
                val selected = selectedIndex == i
                if (selected) {
                    drawLine(
                        color = LiquidBlue.copy(alpha = 0.28f),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
                val r = if (selected) 6.dp.toPx() else 3.5.dp.toPx()
                drawCircle(color = IncomeGreen, radius = r, center = Offset(x, yInc))
                drawCircle(color = ExpenseRed, radius = r, center = Offset(x, yExp))
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(modifier = Modifier.width(totalWidth)) {
            buckets.forEachIndexed { idx, bucket ->
                val isSelected = selectedIndex == idx
                Text(
                    text = formatBucketLabel(bucket, isArabic),
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) LiquidBlue else TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectIndex(idx) }
                )
            }
        }
    }
}
