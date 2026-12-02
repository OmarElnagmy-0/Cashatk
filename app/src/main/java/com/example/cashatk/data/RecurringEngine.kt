package com.example.cashatk.data

import android.content.Context
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object RecurringEngine {
    private fun formatter() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    private fun parse(day: String): Calendar = Calendar.getInstance().apply {
        time = formatter().parse(day) ?: throw IllegalArgumentException("Invalid schedule date")
        set(Calendar.HOUR_OF_DAY, 12)
    }
    private fun format(day: Calendar): String = formatter().format(day.time)

    /** Keeps month end schedules anchored to their original day (Jan 31 → Feb 28 → Mar 31). */
    fun next(day: String, interval: String, startDay: String, every: Int = 1): String {
        require(every in 1..365) { "Repeat count must be between 1 and 365" }
        val date = parse(day)
        when (interval) {
            "daily" -> date.add(Calendar.DAY_OF_MONTH, every)
            "weekly" -> date.add(Calendar.DAY_OF_MONTH, 7 * every)
            "monthly", "yearly" -> {
                date.set(Calendar.DAY_OF_MONTH, 1)
                date.add(Calendar.MONTH, if (interval == "monthly") every else 12 * every)
                val anchor = parse(startDay).get(Calendar.DAY_OF_MONTH)
                date.set(Calendar.DAY_OF_MONTH, minOf(anchor, date.getActualMaximum(Calendar.DAY_OF_MONTH)))
            }
            else -> throw IllegalArgumentException("Invalid interval")
        }
        return format(date)
    }

    suspend fun recordDue(db: AppDatabase, today: String = formatter().format(Date())): Int {
        var inserted = 0
        db.withTransaction {
            for (schedule in db.recurringScheduleDao().getActiveSchedules()) {
                var due = schedule.nextDay
                var count = 0
                while (due <= today && (schedule.endDay == null || due <= schedule.endDay) && count < 2000) {
                    val row = Transaction(categoryId = schedule.categoryId,
                        amount = schedule.amountPiastres / 100.0,
                        description = schedule.name, date = parse(due).timeInMillis,
                        type = schedule.type, recurring = true,
                        scheduleId = schedule.id, scheduledDay = due)
                    if (db.transactionDao().insertScheduledTransaction(row) != -1L) inserted++
                    due = next(due, schedule.interval, schedule.startDay, schedule.every)
                    count++
                }
                if (due != schedule.nextDay) {
                    val complete = schedule.endDay != null && due > schedule.endDay
                    db.recurringScheduleDao().updateSchedule(schedule.copy(nextDay = due, active = !complete))
                } else if (schedule.endDay != null && due > schedule.endDay) {
                    db.recurringScheduleDao().updateSchedule(schedule.copy(active = false))
                }
            }
        }
        return inserted
    }

    fun start(context: Context) {
        val app = context.applicationContext
        val request = PeriodicWorkRequestBuilder<RecurringWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(app).enqueueUniquePeriodicWork(
            "cashatk-recurring", ExistingPeriodicWorkPolicy.KEEP, request)
    }
}

class RecurringWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        RecurringEngine.recordDue(AppDatabase.getInstance(applicationContext))
        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }
}
