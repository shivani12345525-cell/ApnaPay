package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallet_profile")
data class WalletProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String,
    val phoneNumber: String,
    val isPhoneVerified: Boolean,
    val upiId: String,
    val bankName: String,
    val balancePaise: Long,
    val upiPin: String,
    val cashbackEarnedPaise: Long,
    val isHindi: Boolean
)
