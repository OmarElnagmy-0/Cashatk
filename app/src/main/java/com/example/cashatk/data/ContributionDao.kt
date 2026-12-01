package com.example.cashatk.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface ContributionDao {
    @Query("SELECT * FROM contributions WHERE goalId = :goalId ORDER BY date DESC")
    suspend fun getContributionsForGoal(goalId: Int): List<Contribution>

    @Query("SELECT * FROM contributions ORDER BY date DESC")
    suspend fun getAllContributions(): List<Contribution>

    @Insert
    suspend fun insertContribution(contribution: Contribution)

    @Update
    suspend fun updateContribution(contribution: Contribution)

    @Delete
    suspend fun deleteContribution(contribution: Contribution)
}
