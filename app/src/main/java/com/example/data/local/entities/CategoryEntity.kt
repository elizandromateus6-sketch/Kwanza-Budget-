package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // INCOME or EXPENSE
    val colorIndex: Int = 0,
    val iconKey: String = "category",
    val isSystemDefault: Boolean = false,
)
