package com.example.cashatk.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface RecurringScheduleDao {
    @Query("SELECT * FROM recurring_schedules ORDER BY nextDay, id")
    suspend fun getAllSchedules(): List<RecurringSchedule>

    @Query("SELECT * FROM recurring_schedules WHERE active = 1 ORDER BY nextDay, id")
    suspend fun getActiveSchedules(): List<RecurringSchedule>

    @Query("SELECT * FROM recurring_schedules WHERE id = :id LIMIT 1")
    suspend fun getScheduleById(id: Int): RecurringSchedule?

    @Insert
    suspend fun insertSchedule(schedule: RecurringSchedule): Long

    @Update
    suspend fun updateSchedule(schedule: RecurringSchedule)

    @Delete
    suspend fun deleteSchedule(schedule: RecurringSchedule)
}
