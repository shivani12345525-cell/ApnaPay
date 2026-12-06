package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "upi_handles")
data class UpiHandleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val upiHandle: String,
    val linkedBankLabel: String,
    val isPrimary: Boolean = false
)
