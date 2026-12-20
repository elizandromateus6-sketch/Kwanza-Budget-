package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entities.SavingsPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsPlanDao {
    @Query("SELECT * FROM savings_plans ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<SavingsPlanEntity>>

    @Insert
    suspend fun insert(plan: SavingsPlanEntity): Long

    @Update
    suspend fun update(plan: SavingsPlanEntity)

    @Delete
    suspend fun delete(plan: SavingsPlanEntity)
}
