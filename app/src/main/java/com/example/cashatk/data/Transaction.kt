package com.example.cashatk.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["categoryId"]), Index(value = ["scheduleId", "scheduledDay"], unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val categoryId: Int,
    val amount: Double,
    val description: String? = null,
    val date: Long,
    @ColumnInfo(defaultValue = "'expense'") val type: String = "expense",
    @ColumnInfo(defaultValue = "0") val recurring: Boolean = false,
    val scheduleId: Int? = null,
    val scheduledDay: String? = null
)
