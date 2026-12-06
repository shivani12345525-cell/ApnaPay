package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WalletProfileEntity::class,
        ContactEntity::class,
        TransactionEntity::class,
        BankAccountEntity::class,
        UpiHandleEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ApnaPayDatabase : RoomDatabase() {
    abstract fun apnaPayDao(): ApnaPayDao

    companion object {
        @Volatile
        private var INSTANCE: ApnaPayDatabase? = null

        fun getInstance(context: Context): ApnaPayDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ApnaPayDatabase::class.java,
                    "apnapay_wallet.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
