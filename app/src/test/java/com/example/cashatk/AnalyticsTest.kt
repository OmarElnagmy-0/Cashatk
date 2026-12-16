package com.example.cashatk

import com.example.cashatk.data.Transaction
import com.example.cashatk.data.repository.PipDataSource
import com.example.cashatk.ui.screens.analytics.AnalyticsUiState
import com.example.cashatk.ui.screens.analytics.CategoryBreakdownItem
import com.example.cashatk.ui.screens.analytics.PeriodBucket
import com.example.cashatk.utils.formatIsoDay
import com.example.cashatk.utils.formatMonthKey
import com.example.cashatk.utils.piastres
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class AnalyticsTest {

    @Test
    fun periodBucketHoldsWeeklyRangeTotals() {
        val bucket = PeriodBucket(
            startMillis = 1000L,
            endMillis = 8000L,
            isMonthly = false,
            multiYear = false,
            incomePiastres = 1_800_000L,
            expensePiastres = 500_000L
        )
        assertEquals(1_800_000L, bucket.incomePiastres)
        assertEquals(500_000L, bucket.expensePiastres)
    }

    @Test
    fun categoryBreakdownItemRetainsSharePercentage() {
        val item = CategoryBreakdownItem(
            categoryId = 1,
            name = "Food & Dining",
            iconName = "ic_cat_food",
            amountPiastres = 250_000L,
            percentage = 0.5f
        )
        assertEquals(0.5f, item.percentage, 0.0001f)
        assertEquals("Food & Dining", item.name)
    }

    @Test
    fun analyticsUiStateDefaultsToValidNonInvertedRange() {
        val state = AnalyticsUiState()
        assertTrue(state.toDate >= state.fromDate)
    }

    @Test
    fun formatMonthKeyAndIsoDaySupportEnglishAndArabic() {
        assertEquals("December 2026", formatMonthKey("2026-12", isArabic = false))
        assertTrue(formatMonthKey("2026-12", isArabic = true).contains("ديسمبر"))
        assertEquals("23 Dec 2026", formatIsoDay("2026-12-23", isArabic = false))
    }

    @Test
    fun mockedDataSourceAggregatesRangeTotalsForAnalytics(): Unit = runBlocking {
        val dataSource = mock<PipDataSource>()
        whenever(dataSource.getTransactionsInRange(any(), any())).thenReturn(
            listOf(
                Transaction(categoryId = 1, amount = 1000.0, date = 10L, description = "Food", type = "expense"),
                Transaction(categoryId = 2, amount = 3000.0, date = 20L, description = "Mall", type = "expense"),
                Transaction(categoryId = 8, amount = 10000.0, date = 30L, description = "Salary", type = "income")
            )
        )

        val range = dataSource.getTransactionsInRange(0L, 100L)
        val totalExpense = range.filter { it.type == "expense" }.sumOf { it.piastres }
        val totalIncome = range.filter { it.type == "income" }.sumOf { it.piastres }

        assertEquals(400_000L, totalExpense)
        assertEquals(1_000_000L, totalIncome)
        verify(dataSource).getTransactionsInRange(0L, 100L)
        Unit
    }
}
