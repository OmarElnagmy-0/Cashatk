package com.example.cashatk.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface TransactionDao {

    @Insert
    suspend fun insertTransaction(transaction: Transaction): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertScheduledTransaction(transaction: Transaction): Long

    @Query("SELECT * FROM transactions WHERE scheduleId = :scheduleId AND scheduledDay = :day LIMIT 1")
    suspend fun getScheduledTransaction(scheduleId: Int, day: String): Transaction?

    @Query("SELECT * FROM transactions WHERE scheduleId = :scheduleId ORDER BY date DESC LIMIT 1")
    suspend fun getLatestForSchedule(scheduleId: Int): Transaction?

    @Query("UPDATE transactions SET recurring = 0, scheduleId = NULL, scheduledDay = NULL WHERE scheduleId = :scheduleId")
    suspend fun clearScheduleLink(scheduleId: Int)

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    suspend fun getAllTransactions(): List<Transaction>

    @Query("SELECT * FROM transactions WHERE date >= :startMillis AND date < :endMillis ORDER BY date DESC")
    suspend fun getTransactionsInRange(startMillis: Long, endMillis: Long): List<Transaction>

    @Query("SELECT * FROM transactions WHERE categoryId = :categoryId")
    suspend fun getTransactionsForCategory(categoryId: Int): List<Transaction>

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)
}
