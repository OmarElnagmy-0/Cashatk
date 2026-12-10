package com.example.cashatk

import com.example.cashatk.data.Transaction
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AnalyticsTest {
    private fun date(year: Int, month: Int, day: Int, hour: Int = 0): Long = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day, hour, 0)
    }.timeInMillis

    private fun book(start: Long) = Book(start, "2024-03", emptyList(), emptyList(), 0,
        emptyList(), emptyList(), emptyList())

    private inline fun berlin(block: () -> Unit) {
        val old = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
            block()
        } finally {
            TimeZone.setDefault(old)
        }
    }

    @Test fun monthComparisonUsesCalendarMonthsAndLeapDay() = berlin {
        val march = date(2024, 3, 1)
        val range = span(book(march), Window.MONTH, 0, march, march, march, false)
        assertEquals(date(2024, 2, 1), range.previousStart)
        assertEquals(date(2024, 3, 1), range.previousEnd)
        assertEquals(date(2024, 4, 1), range.end)
        assertEquals(31, range.count)
        val rows = listOf(
            Transaction(categoryId = 1, amount = 12.34, date = date(2024, 2, 29)),
            Transaction(categoryId = 1, amount = 5.01, date = date(2024, 2, 1), type = "income")
        )
        assertEquals(1234L, trend(rows, range.previousStart, range.previousEnd, Window.MONTH, range.count)[28])
        assertEquals(501L, trend(rows, range.previousStart, range.previousEnd, Window.MONTH, range.count, true)[0])
    }

    @Test fun customComparisonKeepsLocalMidnightsAcrossDst() = berlin {
        val start = date(2024, 3, 31)
        val end = date(2024, 4, 1)
        val range = span(book(date(2024, 3, 1)), Window.CUSTOM, 0, start, start, end, false)
        assertEquals(date(2024, 3, 29), range.previousStart)
        assertEquals(date(2024, 3, 31), range.previousEnd)
        assertEquals(date(2024, 4, 2), range.end)
        assertEquals(2, range.count)
    }

    @Test fun weekStartsMondayAndDayTrendSeparatesIncome() = berlin {
        val start = date(2024, 3, 1)
        val week = span(book(start), Window.WEEK, 0, date(2024, 3, 6), start, start, false)
        assertEquals(date(2024, 3, 4), week.start)
        assertEquals(date(2024, 3, 11), week.end)
        assertEquals(date(2024, 2, 26), week.previousStart)
        val dayStart = date(2024, 3, 6)
        val entries = listOf(
            Transaction(categoryId = 1, amount = 8.25, date = date(2024, 3, 6, 10)),
            Transaction(categoryId = 1, amount = 20.0, date = date(2024, 3, 6, 11), type = "income")
        )
        assertEquals(825L, trend(entries, dayStart, date(2024, 3, 7), Window.DAY, 24)[10])
        assertEquals(2000L, trend(entries, dayStart, date(2024, 3, 7), Window.DAY, 24, true)[11])
    }
}
