package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "savings_plans")
data class SavingsPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val allocationPercent: Float = 0f,
    val allocatedCents: Long = 0L,
    val colorIndex: Int = 0,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)
