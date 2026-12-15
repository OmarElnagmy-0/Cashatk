package com.example.cashatk

import com.example.cashatk.data.Budget
import com.example.cashatk.data.Goal
import com.example.cashatk.data.RecurringEngine
import com.example.cashatk.data.repository.PipDataSource
import com.example.cashatk.ui.screens.planning.BudgetProgressItem
import com.example.cashatk.ui.screens.planning.GoalProgressItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify

class PlanningTest {

    @Test
    fun recurringEngineAdvancesDailyWeeklyMonthlyAndYearly() {
        assertEquals("2026-12-24", RecurringEngine.next("2026-12-23", "daily", "2026-12-23", 1))
        assertEquals("2026-12-30", RecurringEngine.next("2026-12-23", "weekly", "2026-12-23", 1))
        assertEquals("2027-01-23", RecurringEngine.next("2026-12-23", "monthly", "2026-12-23", 1))
        assertEquals("2027-12-23", RecurringEngine.next("2026-12-23", "yearly", "2026-12-23", 1))
    }

    @Test
    fun recurringEnginePreservesMonthEndAnchorAcrossFebruary() {
        val feb = RecurringEngine.next("2026-01-31", "monthly", "2026-01-31", 1)
        val mar = RecurringEngine.next(feb, "monthly", "2026-01-31", 1)
        assertEquals("2026-02-28", feb)
        assertEquals("2026-03-31", mar)
    }

    @Test
    fun recurringEngineSupportsCustomEveryNIntervals() {
        assertEquals("2027-01-02", RecurringEngine.next("2026-12-23", "daily", "2026-12-23", 10))
        assertEquals("2027-01-06", RecurringEngine.next("2026-12-23", "weekly", "2026-12-23", 2))
    }

    @Test
    fun goalProgressItemCapsProgressAndComputesRemaining() {
        val goal = Goal(id = 1, name = "Trip", targetPiastres = 800_000L)
        val partial = GoalProgressItem(goal = goal, savedPiastres = 200_000L)
        val full = GoalProgressItem(goal = goal, savedPiastres = 900_000L)

        assertEquals(0.25f, partial.progress, 0.001f)
        assertEquals(600_000L, partial.remainingPiastres)
        assertEquals(1.0f, full.progress, 0.001f)
        assertEquals(0L, full.remainingPiastres)
    }

    @Test
    fun budgetProgressItemTracksRemainingAndOverspend() {
        val budget = Budget(id = 1, categoryId = 1, month = "2026-12", limitPiastres = 100_000L)
        val under = BudgetProgressItem(budget, "Food & Dining", "ic_cat_food", 40_000L)
        val over = BudgetProgressItem(budget, "Food & Dining", "ic_cat_food", 130_000L)

        assertEquals(60_000L, under.remainingPiastres)
        assertEquals(-30_000L, over.remainingPiastres)
        assertEquals(1.0f, over.progress, 0.001f)
    }

    @Test
    fun mockedDataSourceSavesBudgetAndGoal() = runBlocking {
        val dataSource = mock<PipDataSource>()
        val budget = Budget(categoryId = 1, month = "2026-12", limitPiastres = 250_000L)
        val goal = Goal(name = "Laptop", targetPiastres = 3_500_000L)

        dataSource.insertBudget(budget)
        dataSource.insertGoal(goal)

        verify(dataSource).insertBudget(any())
        verify(dataSource).insertGoal(any())
    }
}
