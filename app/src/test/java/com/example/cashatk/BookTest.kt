package com.example.cashatk

import com.example.cashatk.data.*
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class BookTest {
    @Test fun februaryCashFlowAndSavingsAreSeparate() {
        val feb = Calendar.getInstance().apply { clear(); set(2024, 1, 1) }.timeInMillis
        val march = monthStart(feb, 1).timeInMillis
        val goal = Goal(1, "Trip", 30000)
        val rows = listOf(
            Transaction(categoryId = 1, amount = 100.0, date = feb, type = "income"),
            Transaction(categoryId = 1, amount = 12.30, date = march - 1, recurring = true),
            Transaction(categoryId = 1, amount = 0.99, date = march - 1)
        )
        val book = Book(feb, "2024-02", listOf(Category(1,"Food","food")), rows,
            0, emptyList(), listOf(goal), listOf(
                Contribution(1,1,1000, feb - 1),
                Contribution(2,1,2000, march - 1),
                Contribution(3,1,4000, march)
            ))
        assertEquals(29, book.daily.size)
        assertEquals(-1329L, book.daily.last())
        assertEquals(8671L, book.daily.sum())
        assertEquals(1230L, book.recurring)
        assertEquals(3000L, book.saved(goal))
        assertEquals("86.71", money(book.income - book.spent))
        assertEquals(3, book.mood(-1))
    }
}
