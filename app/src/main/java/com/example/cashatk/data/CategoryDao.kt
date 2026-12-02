package com.example.cashatk.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface CategoryDao {

    @Query("""SELECT EXISTS(SELECT 1 FROM transactions WHERE categoryId=:id)
        OR EXISTS(SELECT 1 FROM budgets WHERE categoryId=:id)
        OR EXISTS(SELECT 1 FROM recurring_schedules WHERE categoryId=:id)""")
    suspend fun inUse(id:Int): Boolean

    @Insert
    suspend fun insertCategory(category: Category)

    @Query("SELECT * FROM categories")
    suspend fun getAllCategories(): List<Category>

    @Update
    suspend fun updateCategory(category: Category)

    @Delete
    suspend fun deleteCategory(category: Category)

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Int): Category?
}