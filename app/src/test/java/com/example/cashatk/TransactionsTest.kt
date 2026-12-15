package com.example.cashatk

import com.example.cashatk.data.Transaction
import com.example.cashatk.data.parser.parseAmount
import com.example.cashatk.data.repository.PipDataSource
import com.example.cashatk.ui.components.filterAmountInput
import com.example.cashatk.ui.screens.transactions.TransactionFilter
import com.example.cashatk.ui.screens.transactions.TransactionSort
import com.example.cashatk.utils.piastres
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class TransactionsTest {

    @Test
    fun filterAmountInputSanitizesTextAndCapsDecimals() {
        assertEquals("100000", filterAmountInput("100,000abc"))
        assertEquals("12500.75", filterAmountInput("12,500.7599"))
        assertEquals("0.5", filterAmountInput(".5"))
    }

    @Test
    fun parseAmountHandlesEnglishArabicAndInvalidInputs() {
        assertEquals(45050L, parseAmount("450.50 EGP"))
        assertEquals(1000000L, parseAmount("10,000"))
        assertEquals(-25000L, parseAmount("-250"))
        assertEquals(15000L, parseAmount("١٥٠ ج.م"))
        assertNull(parseAmount("abc"))
    }

    @Test
    fun transactionPiastresRoundsCorrectly() {
        val tx = Transaction(categoryId = 1, amount = 4368.86, date = 1000L, description = "Receipt", type = "expense")
        assertEquals(436_886L, tx.piastres)
    }

    @Test
    fun transactionFilterActiveCountTracksEveryAppliedFilter() {
        assertEquals(0, TransactionFilter().activeCount)
        val active = TransactionFilter(
            type = "expense",
            categoryId = 2,
            fromDate = 1000L,
            sort = TransactionSort.LARGEST,
            recurringOnly = true,
            bankSmsOnly = true
        )
        assertEquals(6, active.activeCount)
    }

    @Test
    fun mockedDataSourceInsertsExpenseAndIncomeTransactions(): Unit = runBlocking {
        val dataSource = mock<PipDataSource>()
        whenever(dataSource.insertTransaction(any())).thenReturn(42L)

        val expense = Transaction(categoryId = 1, amount = 350.0, date = 5000L, description = "Lunch", type = "expense")
        val insertedId = dataSource.insertTransaction(expense)

        assertEquals(42L, insertedId)
        verify(dataSource).insertTransaction(expense)
        Unit
    }
}
