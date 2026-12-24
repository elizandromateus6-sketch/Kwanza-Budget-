package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // CASH, BANK, DIGITAL_WALLET, SAVINGS
    val initialBalanceCents: Long = 0L,
    val colorIndex: Int = 0,
    val iconKey: String = "wallet",
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val bankName: String = "",
    val cardTitle: String = "",
    val cardStartHex: String = "",
    val cardEndHex: String = "",
    val cardAccentHex: String = "",
    val cardTextDark: Boolean = false,
    val isCustomVisual: Boolean = false,
)
