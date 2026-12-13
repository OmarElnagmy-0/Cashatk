package com.example.cashatk.utils

import com.example.cashatk.data.Transaction
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

private const val LRI = "\u2066"
private const val PDI = "\u2069"

private val ARABIC_MONTHS = arrayOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
)

fun money(value: Long): String =
    String.format(Locale.US, "%,.2f", BigDecimal.valueOf(value, 2)).removeSuffix(".00")

fun formatCurrency(value: Long, isArabic: Boolean, sign: String = ""): String {
    val formatted = money(value)
    return if (isArabic) {
        "$LRI$sign$formatted$PDI ج.م"
    } else {
        "$sign$formatted EGP"
    }
}

fun formatShortDate(millis: Long, isArabic: Boolean): String {
    if (!isArabic) {
        return SimpleDateFormat("dd MMM", Locale.ENGLISH).format(Date(millis))
    }
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val month = ARABIC_MONTHS[cal.get(Calendar.MONTH)]
    return "$LRI$day$PDI $month"
}

fun formatFullDate(millis: Long, isArabic: Boolean): String {
    if (!isArabic) {
        return SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(millis))
    }
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val month = ARABIC_MONTHS[cal.get(Calendar.MONTH)]
    val year = cal.get(Calendar.YEAR)
    return "$LRI$day$PDI $month $LRI$year$PDI"
}

fun formatTime(millis: Long, isArabic: Boolean): String {
    if (!isArabic) {
        return SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date(millis))
    }
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val hour24 = cal.get(Calendar.HOUR_OF_DAY)
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val minute = cal.get(Calendar.MINUTE)
    val amPm = if (hour24 < 12) "ص" else "م"
    val clock = String.format(Locale.US, "%02d:%02d", hour12, minute)
    return "$LRI$clock$PDI $amPm"
}

fun formatDateAndTime(millis: Long, isArabic: Boolean): String =
    "${formatShortDate(millis, isArabic)} · ${formatTime(millis, isArabic)}"

fun formatMonthYear(millis: Long, isArabic: Boolean): String {
    if (!isArabic) {
        return SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(Date(millis))
    }
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val month = ARABIC_MONTHS[cal.get(Calendar.MONTH)]
    val year = cal.get(Calendar.YEAR)
    return "$month $LRI$year$PDI"
}

fun formatMonthKey(monthKey: String, isArabic: Boolean): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val year = parts[0].toIntOrNull() ?: return monthKey
    val monthIdx = (parts[1].toIntOrNull() ?: return monthKey) - 1
    if (monthIdx !in 0..11) return monthKey
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthIdx)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return formatMonthYear(cal.timeInMillis, isArabic)
}

fun formatIsoDay(isoDay: String, isArabic: Boolean): String {
    val parsed = runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDay)?.time
    }.getOrNull() ?: return isoDay
    return formatFullDate(parsed, isArabic)
}

const val GOAL_TX_PREFIX = "GOAL_TX::"

fun isGoalTransaction(description: String?): Boolean =
    description?.startsWith(GOAL_TX_PREFIX) == true

fun extractGoalName(description: String?): String =
    description?.removePrefix(GOAL_TX_PREFIX)?.trim().orEmpty()

val Transaction.piastres: Long
    get() = (amount * 100).roundToLong()

fun monthStart(time: Long, offset: Int = 0): Calendar = Calendar.getInstance().apply {
    timeInMillis = time
    set(Calendar.DAY_OF_MONTH, 1)
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    add(Calendar.MONTH, offset)
}
