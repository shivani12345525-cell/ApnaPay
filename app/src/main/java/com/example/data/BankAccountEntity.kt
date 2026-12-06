package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bank_accounts")
data class BankAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bankName: String,
    val accountLast4: String,
    val ifscCode: String,
    val isPrimary: Boolean = false
) {
    val displayLabel: String get() = "$bankName •••• $accountLast4"
}
