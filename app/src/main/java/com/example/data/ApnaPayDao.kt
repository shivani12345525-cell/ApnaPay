package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ApnaPayDao {

    @Query("SELECT * FROM wallet_profile WHERE id = 1")
    fun observeProfile(): Flow<WalletProfileEntity?>

    @Query("SELECT * FROM wallet_profile WHERE id = 1")
    suspend fun getProfileOnce(): WalletProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: WalletProfileEntity)

    @Query("SELECT * FROM contacts ORDER BY isFavorite DESC, name ASC")
    fun observeContacts(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts")
    suspend fun getContactsOnce(): List<ContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: ContactEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<ContactEntity>)

    @Query("DELETE FROM contacts")
    suspend fun clearAllContacts()

    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<TransactionEntity>)

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    // Bank Accounts
    @Query("SELECT * FROM bank_accounts ORDER BY isPrimary DESC, id ASC")
    fun observeBankAccounts(): Flow<List<BankAccountEntity>>

    @Query("SELECT * FROM bank_accounts WHERE id = :id")
    suspend fun getBankAccountById(id: Long): BankAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBankAccount(account: BankAccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBankAccounts(accounts: List<BankAccountEntity>)

    @Query("UPDATE bank_accounts SET isPrimary = 0")
    suspend fun clearPrimaryBankFlag()

    @Query("UPDATE bank_accounts SET isPrimary = 1 WHERE id = :id")
    suspend fun markBankPrimary(id: Long)

    @Query("DELETE FROM bank_accounts")
    suspend fun clearAllBankAccounts()

    // UPI Handles
    @Query("SELECT * FROM upi_handles ORDER BY isPrimary DESC, id ASC")
    fun observeUpiHandles(): Flow<List<UpiHandleEntity>>

    @Query("SELECT * FROM upi_handles WHERE upiHandle = :handle LIMIT 1")
    suspend fun findUpiHandle(handle: String): UpiHandleEntity?

    @Query("SELECT * FROM upi_handles WHERE id = :id")
    suspend fun getUpiHandleById(id: Long): UpiHandleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpiHandle(handle: UpiHandleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpiHandles(handles: List<UpiHandleEntity>)

    @Query("UPDATE upi_handles SET isPrimary = 0")
    suspend fun clearPrimaryUpiFlag()

    @Query("UPDATE upi_handles SET isPrimary = 1 WHERE id = :id")
    suspend fun markUpiPrimary(id: Long)

    @Query("DELETE FROM upi_handles")
    suspend fun clearAllUpiHandles()

    @Transaction
    suspend fun setPrimaryBankAndSyncProfile(bankId: Long) {
        val bank = getBankAccountById(bankId) ?: return
        val profile = getProfileOnce() ?: return
        clearPrimaryBankFlag()
        markBankPrimary(bankId)
        upsertProfile(profile.copy(bankName = bank.displayLabel))
    }

    @Transaction
    suspend fun setPrimaryUpiAndSyncProfile(handleId: Long) {
        val handle = getUpiHandleById(handleId) ?: return
        val profile = getProfileOnce() ?: return
        clearPrimaryUpiFlag()
        markUpiPrimary(handleId)
        upsertProfile(profile.copy(upiId = handle.upiHandle))
    }

    @Transaction
    suspend fun performAtomicDebit(
        updatedProfile: WalletProfileEntity,
        debitTx: TransactionEntity,
        cashbackTx: TransactionEntity?
    ): Long {
        upsertProfile(updatedProfile)
        val mainId = insertTransaction(debitTx)
        if (cashbackTx != null) {
            insertTransaction(cashbackTx)
        }
        return mainId
    }

    @Transaction
    suspend fun performAtomicCredit(
        updatedProfile: WalletProfileEntity,
        creditTx: TransactionEntity
    ): Long {
        upsertProfile(updatedProfile)
        return insertTransaction(creditTx)
    }

    @Transaction
    suspend fun resetAll(
        profile: WalletProfileEntity,
        contacts: List<ContactEntity>,
        transactions: List<TransactionEntity>,
        banks: List<BankAccountEntity>,
        upiHandles: List<UpiHandleEntity>
    ) {
        clearAllContacts()
        clearAllTransactions()
        clearAllBankAccounts()
        clearAllUpiHandles()
        upsertProfile(profile)
        insertContacts(contacts)
        insertTransactions(transactions)
        insertBankAccounts(banks)
        insertUpiHandles(upiHandles)
    }
}
