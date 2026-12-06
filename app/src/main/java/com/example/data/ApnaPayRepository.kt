package com.example.data

import kotlinx.coroutines.flow.Flow
import java.text.NumberFormat
import java.util.Locale
import kotlin.random.Random

sealed class PaymentOutcome {
    data class Success(
        val transaction: TransactionEntity,
        val cashbackPaise: Long
    ) : PaymentOutcome()

    data class Failure(val reason: String) : PaymentOutcome()
}

class ApnaPayRepository(private val dao: ApnaPayDao) {

    companion object {
        const val DEMO_OTP = "123456"
    }

    val profileFlow: Flow<WalletProfileEntity?> = dao.observeProfile()
    val contactsFlow: Flow<List<ContactEntity>> = dao.observeContacts()
    val transactionsFlow: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val bankAccountsFlow: Flow<List<BankAccountEntity>> = dao.observeBankAccounts()
    val upiHandlesFlow: Flow<List<UpiHandleEntity>> = dao.observeUpiHandles()

    suspend fun ensureSeeded() {
        if (dao.getProfileOnce() == null) {
            dao.resetAll(
                profile = defaultProfile(isVerified = false),
                contacts = starterContacts(),
                transactions = starterTransactions(),
                banks = starterBanks(),
                upiHandles = starterUpiHandles()
            )
        }
    }

    suspend fun verifyMobileOtp(
        displayName: String,
        mobileDigits: String,
        otp: String
    ): Result<Unit> {
        val digitsOnly = mobileDigits.filter { it.isDigit() }.takeLast(10)
        if (digitsOnly.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit mobile number."))
        }
        if (otp.trim() != DEMO_OTP) {
            return Result.failure(IllegalArgumentException("Incorrect Demo OTP. Use $DEMO_OTP."))
        }
        val current = dao.getProfileOnce() ?: defaultProfile(isVerified = true)
        val formattedPhone = "+91 ${digitsOnly.substring(0, 5)} ${digitsOnly.substring(5)}"
        val cleanName = displayName.trim().ifBlank { current.displayName }
        dao.upsertProfile(
            current.copy(
                displayName = cleanName,
                phoneNumber = formattedPhone,
                isPhoneVerified = true
            )
        )
        return Result.success(Unit)
    }

    suspend fun signOutVerification() {
        val current = dao.getProfileOnce() ?: return
        dao.upsertProfile(current.copy(isPhoneVerified = false))
    }

    suspend fun addBankAccount(
        bankName: String,
        accountLast4: String,
        ifscCode: String,
        makePrimary: Boolean = true
    ): Result<Unit> {
        val cleanBank = bankName.trim()
        val cleanLast4 = accountLast4.filter { it.isDigit() }
        val cleanIfsc = ifscCode.trim().uppercase()
        if (cleanBank.length < 3) {
            return Result.failure(IllegalArgumentException("Enter a valid bank name."))
        }
        if (cleanLast4.length != 4) {
            return Result.failure(IllegalArgumentException("Enter the last 4 digits of account."))
        }
        if (cleanIfsc.length < 6) {
            return Result.failure(IllegalArgumentException("Enter a valid IFSC code (e.g. HDFC0001234)."))
        }

        val id = dao.insertBankAccount(
            BankAccountEntity(
                bankName = cleanBank,
                accountLast4 = cleanLast4,
                ifscCode = cleanIfsc,
                isPrimary = false
            )
        )
        if (makePrimary) {
            dao.setPrimaryBankAndSyncProfile(id)
        }
        return Result.success(Unit)
    }

    suspend fun setPrimaryBankAccount(bankId: Long) {
        dao.setPrimaryBankAndSyncProfile(bankId)
    }

    suspend fun createUpiHandle(prefix: String, domain: String): Result<String> {
        val cleanPrefix = prefix.trim().lowercase().replace(" ", "")
        if (!cleanPrefix.matches(Regex("^[a-z0-9._-]{3,20}$"))) {
            return Result.failure(
                IllegalArgumentException("UPI prefix must be 3-20 letters, numbers, dots, or underscores.")
            )
        }
        val cleanDomain = domain.trim().lowercase().removePrefix("@")
        val fullHandle = "$cleanPrefix@$cleanDomain"
        if (dao.findUpiHandle(fullHandle) != null) {
            return Result.failure(IllegalArgumentException("$fullHandle already exists in your profile."))
        }
        val profile = dao.getProfileOnce()
        val id = dao.insertUpiHandle(
            UpiHandleEntity(
                upiHandle = fullHandle,
                linkedBankLabel = profile?.bankName ?: "Apna Bank •••• 4821",
                isPrimary = false
            )
        )
        dao.setPrimaryUpiAndSyncProfile(id)
        return Result.success(fullHandle)
    }

    suspend fun setPrimaryUpiHandle(handleId: Long) {
        dao.setPrimaryUpiAndSyncProfile(handleId)
    }

    suspend fun resolveRecipientInput(rawInput: String): Pair<String, String> {
        val trimmed = rawInput.trim()
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length == 10 && !trimmed.contains("@")) {
            val matched = dao.getContactsOnce().firstOrNull {
                it.phone.filter(Char::isDigit).endsWith(digits)
            }
            return if (matched != null) {
                matched.name to matched.upiId
            } else {
                "Mobile +91 $digits" to "$digits@apnapay"
            }
        }
        return trimmed.substringBefore("@").replaceFirstChar { it.uppercase() } to trimmed.lowercase()
    }

    suspend fun sendPayment(
        recipientName: String,
        recipientUpi: String,
        amountPaise: Long,
        category: String,
        note: String,
        enteredPin: String
    ): PaymentOutcome {
        val profile = dao.getProfileOnce()
            ?: return PaymentOutcome.Failure("Wallet not initialized.")

        if (enteredPin != profile.upiPin) {
            return PaymentOutcome.Failure("Incorrect UPI PIN. Please try again.")
        }
        if (amountPaise <= 0L) {
            return PaymentOutcome.Failure("Enter a valid amount greater than ₹0.")
        }
        if (amountPaise > profile.balancePaise) {
            return PaymentOutcome.Failure("Insufficient wallet balance. Add funds first.")
        }

        val now = System.currentTimeMillis()
        val isBill = category in setOf("Mobile", "Electricity", "DTH", "Broadband")
        val cashbackPaise = if (amountPaise >= 10_000L) {
            ((amountPaise / 100L) * 2L).coerceIn(200L, 2500L)
        } else {
            0L
        }

        val newBalance = profile.balancePaise - amountPaise + cashbackPaise
        val updatedProfile = profile.copy(
            balancePaise = newBalance,
            cashbackEarnedPaise = profile.cashbackEarnedPaise + cashbackPaise
        )

        val mainTx = TransactionEntity(
            utrReference = generateUtr(),
            counterpartyName = recipientName.trim().ifBlank { recipientUpi.substringBefore("@") },
            counterpartyUpi = recipientUpi.trim(),
            amountPaise = amountPaise,
            type = if (isBill) "BILL" else "DEBIT",
            category = category,
            note = note.trim().ifBlank { if (isBill) "$category Bill Payment" else "UPI Transfer" },
            status = "SUCCESS",
            timestampMillis = now
        )

        val cashbackTx = if (cashbackPaise > 0L) {
            TransactionEntity(
                utrReference = generateUtr(),
                counterpartyName = "ApnaPay Cashback",
                counterpartyUpi = "rewards@apnapay",
                amountPaise = cashbackPaise,
                type = "CREDIT",
                category = "Cashback",
                note = "Instant reward on ${mainTx.counterpartyName}",
                status = "SUCCESS",
                timestampMillis = now + 10L
            )
        } else {
            null
        }

        val insertedId = dao.performAtomicDebit(updatedProfile, mainTx, cashbackTx)
        return PaymentOutcome.Success(
            transaction = mainTx.copy(id = insertedId),
            cashbackPaise = cashbackPaise
        )
    }

    suspend fun addFunds(amountPaise: Long, sourceLabel: String): PaymentOutcome {
        val profile = dao.getProfileOnce()
            ?: return PaymentOutcome.Failure("Wallet not initialized.")

        if (amountPaise <= 0L) {
            return PaymentOutcome.Failure("Enter a valid top-up amount.")
        }
        if (amountPaise > 10_000_000L) {
            return PaymentOutcome.Failure("Maximum single demo top-up is ₹1,00,000.")
        }

        val updatedProfile = profile.copy(
            balancePaise = profile.balancePaise + amountPaise
        )
        val topUpTx = TransactionEntity(
            utrReference = generateUtr(),
            counterpartyName = "Wallet Top-up",
            counterpartyUpi = sourceLabel.ifBlank { profile.bankName },
            amountPaise = amountPaise,
            type = "TOPUP",
            category = "Add Money",
            note = "Added from linked demo bank",
            status = "SUCCESS",
            timestampMillis = System.currentTimeMillis()
        )
        val id = dao.performAtomicCredit(updatedProfile, topUpTx)
        return PaymentOutcome.Success(topUpTx.copy(id = id), 0L)
    }

    suspend fun addContact(name: String, upiId: String, phone: String): Result<Unit> {
        val cleanName = name.trim()
        val cleanUpi = upiId.trim().lowercase()
        val cleanDigits = phone.filter { it.isDigit() }
        val resolvedUpi = when {
            cleanUpi.contains("@") -> cleanUpi
            cleanDigits.length == 10 -> "$cleanDigits@apnapay"
            else -> ""
        }
        if (cleanName.isBlank() || resolvedUpi.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Enter name and either a valid UPI ID or 10-digit mobile number.")
            )
        }
        dao.insertContact(
            ContactEntity(
                name = cleanName,
                upiId = resolvedUpi,
                phone = phone.trim().ifBlank { "+91 98XXX XXXXX" },
                colorIndex = (cleanName.hashCode() and 0x7FFFFFFF) % 6,
                isFavorite = false
            )
        )
        return Result.success(Unit)
    }

    suspend fun updateProfile(displayName: String, upiId: String) {
        val current = dao.getProfileOnce() ?: return
        val cleanName = displayName.trim().ifBlank { current.displayName }
        val cleanUpi = upiId.trim().lowercase().let {
            if (it.contains("@")) it else "$it@apnapay"
        }
        dao.upsertProfile(current.copy(displayName = cleanName, upiId = cleanUpi))
    }

    suspend fun updateUpiPin(oldPin: String, newPin: String): Result<Unit> {
        val current = dao.getProfileOnce()
            ?: return Result.failure(IllegalStateException("Profile unavailable"))
        if (oldPin != current.upiPin) {
            return Result.failure(IllegalArgumentException("Current PIN is incorrect."))
        }
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("PIN must be exactly 4 digits."))
        }
        dao.upsertProfile(current.copy(upiPin = newPin))
        return Result.success(Unit)
    }

    suspend fun toggleLanguage() {
        val current = dao.getProfileOnce() ?: return
        dao.upsertProfile(current.copy(isHindi = !current.isHindi))
    }

    suspend fun resetDemoWallet() {
        val currentVerified = dao.getProfileOnce()?.isPhoneVerified ?: true
        dao.resetAll(
            profile = defaultProfile(isVerified = currentVerified),
            contacts = starterContacts(),
            transactions = starterTransactions(),
            banks = starterBanks(),
            upiHandles = starterUpiHandles()
        )
    }

    private fun generateUtr(): String {
        val suffix = Random.nextInt(100000, 999999)
        return "APNA${System.currentTimeMillis() % 1000000}$suffix"
    }

    private fun defaultProfile(isVerified: Boolean) = WalletProfileEntity(
        id = 1,
        displayName = "Aarav Sharma",
        phoneNumber = "+91 98765 43210",
        isPhoneVerified = isVerified,
        upiId = "aarav@apnapay",
        bankName = "Apna Bank •••• 4821",
        balancePaise = 12_500_00L,
        upiPin = "1234",
        cashbackEarnedPaise = 145_00L,
        isHindi = false
    )

    private fun starterBanks() = listOf(
        BankAccountEntity(
            bankName = "Apna Bank",
            accountLast4 = "4821",
            ifscCode = "APNA0001042",
            isPrimary = true
        ),
        BankAccountEntity(
            bankName = "State Demo Bank",
            accountLast4 = "7390",
            ifscCode = "SBIN0004120",
            isPrimary = false
        )
    )

    private fun starterUpiHandles() = listOf(
        UpiHandleEntity(
            upiHandle = "aarav@apnapay",
            linkedBankLabel = "Apna Bank •••• 4821",
            isPrimary = true
        ),
        UpiHandleEntity(
            upiHandle = "aarav.sharma@okapna",
            linkedBankLabel = "State Demo Bank •••• 7390",
            isPrimary = false
        )
    )

    private fun starterContacts() = listOf(
        ContactEntity(name = "Priya Verma", upiId = "priya@apnapay", phone = "+91 98201 44120", colorIndex = 0, isFavorite = true),
        ContactEntity(name = "Rohan Mehta", upiId = "rohan.m@okaxis", phone = "+91 98112 77341", colorIndex = 1, isFavorite = true),
        ContactEntity(name = "Ananya Kirana Store", upiId = "ananyakirana@apnapay", phone = "+91 97654 22019", colorIndex = 2, isFavorite = true),
        ContactEntity(name = "Vikram Chai Point", upiId = "vikramchai@ybl", phone = "+91 99104 88123", colorIndex = 3, isFavorite = false),
        ContactEntity(name = "Neha Kulkarni", upiId = "neha.k@apnapay", phone = "+91 98902 55310", colorIndex = 4, isFavorite = false),
        ContactEntity(name = "Metro Fresh Mart", upiId = "metrofresh@icici", phone = "+91 97001 33490", colorIndex = 5, isFavorite = false)
    )

    private fun starterTransactions(): List<TransactionEntity> {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        return listOf(
            TransactionEntity(
                utrReference = "APNA9041827710",
                counterpartyName = "Ananya Kirana Store",
                counterpartyUpi = "ananyakirana@apnapay",
                amountPaise = 340_00L,
                type = "DEBIT",
                category = "QR Pay",
                note = "Weekly groceries",
                status = "SUCCESS",
                timestampMillis = now - 2 * hour
            ),
            TransactionEntity(
                utrReference = "APNA9041826652",
                counterpartyName = "Priya Verma",
                counterpartyUpi = "priya@apnapay",
                amountPaise = 1_500_00L,
                type = "CREDIT",
                category = "Transfer",
                note = "Dinner split settle",
                status = "SUCCESS",
                timestampMillis = now - 14 * hour
            ),
            TransactionEntity(
                utrReference = "APNA9041821120",
                counterpartyName = "Jio Prepaid Recharge",
                counterpartyUpi = "jio.recharge@apnapay",
                amountPaise = 299_00L,
                type = "BILL",
                category = "Mobile",
                note = "28 Days Unlimited 5G Plan",
                status = "SUCCESS",
                timestampMillis = now - 28 * hour
            ),
            TransactionEntity(
                utrReference = "APNA9041819004",
                counterpartyName = "Wallet Top-up",
                counterpartyUpi = "Apna Bank •••• 4821",
                amountPaise = 5_000_00L,
                type = "TOPUP",
                category = "Add Money",
                note = "Added from linked demo bank",
                status = "SUCCESS",
                timestampMillis = now - 52 * hour
            ),
            TransactionEntity(
                utrReference = "APNA9041814091",
                counterpartyName = "Vikram Chai Point",
                counterpartyUpi = "vikramchai@ybl",
                amountPaise = 60_00L,
                type = "DEBIT",
                category = "QR Pay",
                note = "Evening masala chai",
                status = "SUCCESS",
                timestampMillis = now - 74 * hour
            )
        )
    }
}

fun formatRupees(paise: Long, includeDecimals: Boolean = true): String {
    val rupees = paise / 100.0
    val format = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        minimumFractionDigits = if (includeDecimals) 2 else 0
        maximumFractionDigits = if (includeDecimals) 2 else 0
    }
    return "₹${format.format(rupees)}"
}
