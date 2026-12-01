package com.example.cashatk.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "contributions",
    indices = [Index(value = ["goalId"])],
    foreignKeys = [ForeignKey(
        entity = Goal::class,
        parentColumns = ["id"],
        childColumns = ["goalId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class Contribution(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val goalId: Int,
    val amountPiastres: Long,
    val date: Long
)
