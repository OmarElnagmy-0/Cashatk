package com.example.cashatk.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recurring_schedules",
    indices = [Index(value = ["categoryId"])],
    foreignKeys = [ForeignKey(entity = Category::class, parentColumns = ["id"],
        childColumns = ["categoryId"], onDelete = ForeignKey.CASCADE)]
)
data class RecurringSchedule(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val categoryId: Int,
    val amountPiastres: Long,
    val name: String,
    val type: String,
    val interval: String,
    val every: Int = 1,
    val startDay: String,
    val nextDay: String,
    val endDay: String? = null,
    val active: Boolean = true
)
