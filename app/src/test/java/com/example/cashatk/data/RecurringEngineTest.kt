package com.example.cashatk.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RecurringEngineTest {
    @Test fun monthlyKeepsOriginalDayAcrossShortMonths() {
        assertEquals("2027-02-28", RecurringEngine.next("2027-01-31", "monthly", "2027-01-31"))
        assertEquals("2027-03-31", RecurringEngine.next("2027-02-28", "monthly", "2027-01-31"))
    }

    @Test fun yearlyLeapDayReturnsOnLeapYear() {
        assertEquals("2025-02-28", RecurringEngine.next("2024-02-29", "yearly", "2024-02-29"))
        assertEquals("2028-02-29", RecurringEngine.next("2027-02-28", "yearly", "2024-02-29"))
    }

    @Test fun weeklyCrossesMonthBoundary() {
        assertEquals("2027-01-03", RecurringEngine.next("2026-12-27", "weekly", "2026-12-27"))
        assertEquals("2027-01-10", RecurringEngine.next("2026-12-27", "weekly", "2026-12-27", 2))
    }

    @Test fun customIntervalsAdvanceCorrectly() {
        assertEquals("2027-04-30", RecurringEngine.next("2027-01-31", "monthly", "2027-01-31", 3))
        assertEquals("2038-02-28", RecurringEngine.next("2026-02-28", "yearly", "2026-02-28", 12))
        assertEquals("2027-01-03", RecurringEngine.next("2026-12-31", "daily", "2026-12-31", 3))
    }

    @Test fun invalidRepeatCountIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            RecurringEngine.next("2027-01-01", "daily", "2027-01-01", 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            RecurringEngine.next("2027-01-01", "weekly", "2027-01-01", 366)
        }
    }
}
