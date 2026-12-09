package com.example.cashatk

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cashatk.data.AppDatabase
import com.example.cashatk.data.Category
import com.example.cashatk.data.RecurringEngine
import com.example.cashatk.data.RecurringSchedule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecurringScheduleTest {
    @Test fun dueRecordingIsIdempotent() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val name = "Schedule test category"
        val category = db.categoryDao().getAllCategories().firstOrNull { it.name == name }
            ?: run {
                db.categoryDao().insertCategory(Category(name = name, icon = "ic_cat_general"))
                db.categoryDao().getAllCategories().first { it.name == name }
            }
        val scheduleId = db.recurringScheduleDao().insertSchedule(RecurringSchedule(
            categoryId = category.id, amountPiastres = 1250, name = "Test payment", type = "expense",
            interval = "monthly", startDay = "2026-01-01", nextDay = "2026-01-01", endDay = "2026-01-01"
        )).toInt()
        try {
            assertEquals(1, RecurringEngine.recordDue(db, "2026-01-01"))
            assertEquals(0, RecurringEngine.recordDue(db, "2026-01-01"))
            assertNotNull(db.transactionDao().getScheduledTransaction(scheduleId, "2026-01-01"))
        } finally {
            db.close()
        }
    }
}
