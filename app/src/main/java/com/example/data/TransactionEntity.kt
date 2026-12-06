package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val utrReference: String,
    val counterpartyName: String,
    val counterpartyUpi: String,
    val amountPaise: Long,
    val type: String, // DEBIT, CREDIT, BILL, TOPUP
    val category: String, // Transfer, QR Pay, Mobile, Electricity, DTH, Broadband, Add Money, Cashback
    val note: String,
    val status: String, // SUCCESS
    val timestampMillis: Long
)
