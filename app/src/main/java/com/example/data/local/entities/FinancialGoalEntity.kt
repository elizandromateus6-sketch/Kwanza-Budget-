package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "financial_goals")
data class FinancialGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val targetCents: Long,
    val currentCents: Long = 0L,
    val deadlineMillis: Long? = null,
    val colorIndex: Int = 0,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)
