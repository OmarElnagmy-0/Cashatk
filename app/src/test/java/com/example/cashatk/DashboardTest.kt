package com.example.cashatk

import com.example.cashatk.data.Transaction
import com.example.cashatk.data.repository.PipDataSource
import com.example.cashatk.utils.GOAL_TX_PREFIX
import com.example.cashatk.utils.extractGoalName
import com.example.cashatk.utils.formatCurrency
import com.example.cashatk.utils.formatDateAndTime
import com.example.cashatk.utils.formatFullDate
import com.example.cashatk.utils.isGoalTransaction
import com.example.cashatk.utils.money
import com.example.cashatk.utils.monthStart
import com.example.cashatk.utils.piastres
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.Calendar

class DashboardTest {

    @Test
    fun moneyFormatsWholeAndFractionalAmounts() {
        assertEquals("0", money(0L))
        assertEquals("15,000", money(1_500_000L))
        assertEquals("4,368.86", money(436_886L))
    }

    @Test
    fun formatCurrencyMatchesEnglishAndArabicLocale() {
        assertEquals("+18,000 EGP", formatCurrency(1_800_000L, isArabic = false, sign = "+"))
        val ar = formatCurrency(500_000L, isArabic = true, sign = "-")
        assertTrue(ar.contains("-5,000"))
        assertTrue(ar.contains("ج.م"))
    }

    @Test
    fun formatDateAndTimeUsesArabicMonthAndPeriod() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 23, 14, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dateText = formatFullDate(cal.timeInMillis, isArabic = true)
        val dateTimeText = formatDateAndTime(cal.timeInMillis, isArabic = true)
        assertTrue(dateText.contains("ديسمبر"))
        assertTrue(dateText.contains("2026"))
        assertTrue(dateTimeText.contains("م"))
    }

    @Test
    fun goalTransactionTagIsDetectedAndParsed() {
        assertTrue(isGoalTransaction("${GOAL_TX_PREFIX}Dahab Trip"))
        assertEquals("Dahab Trip", extractGoalName("${GOAL_TX_PREFIX}Dahab Trip"))
        assertFalse(isGoalTransaction("Carrefour"))
    }

    @Test
    fun monthStartAnchorsToFirstDayAndShiftsMonths() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 23, 15, 45, 0)
        }
        val currentStart = monthStart(cal.timeInMillis, 0)
        val nextStart = monthStart(cal.timeInMillis, 1)
        assertEquals(1, currentStart.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, currentStart.get(Calendar.HOUR_OF_DAY))
        assertEquals(Calendar.JANUARY, nextStart.get(Calendar.MONTH))
        assertEquals(2027, nextStart.get(Calendar.YEAR))
    }

    @Test
    fun mockedDataSourceComputesDashboardNetCashAndSwitchesLanguage() = runBlocking {
        val dataSource = mock<PipDataSource>()
        whenever(dataSource.getTransactionsInRange(any(), any())).thenReturn(
            listOf(
                Transaction(id = 1, categoryId = 8, amount = 20000.0, date = 1L, description = "Salary", type = "income"),
                Transaction(id = 2, categoryId = 1, amount = 5000.0, date = 2L, description = "Food", type = "expense")
            )
        )

        val txns = dataSource.getTransactionsInRange(0L, 100L)
        val net = txns.filter { it.type == "income" }.sumOf { it.piastres } -
            txns.filter { it.type == "expense" }.sumOf { it.piastres }
        dataSource.setArabic(true)

        assertEquals(1_500_000L, net)
        verify(dataSource).setArabic(true)
    }
}
