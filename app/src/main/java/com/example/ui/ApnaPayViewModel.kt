package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ApnaPayRepository
import com.example.data.BankAccountEntity
import com.example.data.ContactEntity
import com.example.data.PaymentOutcome
import com.example.data.TransactionEntity
import com.example.data.UpiHandleEntity
import com.example.data.WalletProfileEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface WalletUiState {
    data object Loading : WalletUiState
    data class Ready(
        val profile: WalletProfileEntity,
        val contacts: List<ContactEntity>,
        val transactions: List<TransactionEntity>,
        val bankAccounts: List<BankAccountEntity>,
        val upiHandles: List<UpiHandleEntity>,
        val totalSpentPaise: Long,
        val totalAddedPaise: Long
    ) : WalletUiState
}

enum class HistoryFilter {
    ALL, SENT, RECEIVED, BILLS
}

data class PaymentDraft(
    val recipientName: String,
    val recipientUpi: String,
    val category: String,
    val defaultNote: String = "",
    val suggestedAmountRupees: String = "",
    val isBillFlow: Boolean = false
)

data class PendingPinPayment(
    val recipientName: String,
    val recipientUpi: String,
    val amountPaise: Long,
    val category: String,
    val note: String
)

data class CompletedReceipt(
    val transaction: TransactionEntity,
    val cashbackPaise: Long
)

data class ApnaPayModalState(
    val balanceVisible: Boolean = true,
    val paymentDraft: PaymentDraft? = null,
    val pendingPinPayment: PendingPinPayment? = null,
    val completedReceipt: CompletedReceipt? = null,
    val selectedTransactionDetail: TransactionEntity? = null,
    val showAddFundsSheet: Boolean = false,
    val showScanQrSheet: Boolean = false,
    val showMyQrSheet: Boolean = false,
    val showAddContactDialog: Boolean = false,
    val showBankManagerDialog: Boolean = false,
    val showUpiManagerDialog: Boolean = false,
    val isProcessing: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class ApnaPayViewModel(
    private val repository: ApnaPayRepository
) : ViewModel() {

    val uiState: StateFlow<WalletUiState> = combine(
        repository.profileFlow,
        repository.contactsFlow,
        repository.transactionsFlow,
        repository.bankAccountsFlow,
        repository.upiHandlesFlow
    ) { profile, contacts, transactions, banks, handles ->
        if (profile == null) {
            WalletUiState.Loading
        } else {
            val spent = transactions
                .filter { it.type == "DEBIT" || it.type == "BILL" }
                .sumOf { it.amountPaise }
            val added = transactions
                .filter { it.type == "CREDIT" || it.type == "TOPUP" }
                .sumOf { it.amountPaise }
            WalletUiState.Ready(
                profile = profile,
                contacts = contacts,
                transactions = transactions,
                bankAccounts = banks,
                upiHandles = handles,
                totalSpentPaise = spent,
                totalAddedPaise = added
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WalletUiState.Loading
    )

    private val _modalState = MutableStateFlow(ApnaPayModalState())
    val modalState: StateFlow<ApnaPayModalState> = _modalState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun verifyMobileOtp(displayName: String, mobileDigits: String, otp: String) {
        viewModelScope.launch {
            _modalState.update { it.copy(isProcessing = true, errorMessage = null) }
            val result = repository.verifyMobileOtp(displayName, mobileDigits, otp)
            result.onSuccess {
                _modalState.update {
                    it.copy(
                        isProcessing = false,
                        errorMessage = null,
                        statusMessage = "Mobile number verified (Demo)"
                    )
                }
            }.onFailure { err ->
                _modalState.update {
                    it.copy(
                        isProcessing = false,
                        errorMessage = err.message ?: "Verification failed"
                    )
                }
            }
        }
    }

    fun signOutVerification() {
        viewModelScope.launch {
            repository.signOutVerification()
        }
    }

    fun toggleBalanceVisibility() {
        _modalState.update { it.copy(balanceVisible = !it.balanceVisible) }
    }

    fun openPaymentDraft(draft: PaymentDraft) {
        _modalState.update {
            it.copy(
                paymentDraft = draft,
                showScanQrSheet = false,
                errorMessage = null
            )
        }
    }

    fun dismissPaymentDraft() {
        _modalState.update { it.copy(paymentDraft = null, errorMessage = null) }
    }

    fun requestPinForPayment(
        recipientName: String,
        recipientInput: String,
        amountRupeesText: String,
        category: String,
        note: String
    ) {
        val parsed = amountRupeesText.trim().toDoubleOrNull()
        if (parsed == null || parsed <= 0.0) {
            _modalState.update { it.copy(errorMessage = "Enter a valid amount in ₹.") }
            return
        }
        val cleanInput = recipientInput.trim()
        val digitsOnly = cleanInput.filter { it.isDigit() }
        val isPhone = digitsOnly.length == 10 && !cleanInput.contains("@")
        val isUpi = cleanInput.contains("@") && cleanInput.length >= 4

        if (!isPhone && !isUpi) {
            _modalState.update {
                it.copy(errorMessage = "Enter a valid UPI ID (name@apnapay) or 10-digit mobile number.")
            }
            return
        }

        val paise = kotlin.math.round(parsed * 100.0).toLong()
        viewModelScope.launch {
            val (resolvedName, resolvedUpi) = if (isPhone) {
                repository.resolveRecipientInput(cleanInput)
            } else {
                val finalName = recipientName.trim().ifBlank { cleanInput.substringBefore("@") }
                finalName to cleanInput.lowercase()
            }
            _modalState.update {
                it.copy(
                    paymentDraft = null,
                    pendingPinPayment = PendingPinPayment(
                        recipientName = if (recipientName.isNotBlank() && !isPhone) recipientName.trim() else resolvedName,
                        recipientUpi = resolvedUpi,
                        amountPaise = paise,
                        category = category,
                        note = note.trim()
                    ),
                    errorMessage = null
                )
            }
        }
    }

    fun dismissPinPrompt() {
        _modalState.update { it.copy(pendingPinPayment = null, errorMessage = null) }
    }

    fun submitPinAndPay(pin: String) {
        val pending = _modalState.value.pendingPinPayment ?: return
        viewModelScope.launch {
            _modalState.update { it.copy(isProcessing = true, errorMessage = null) }
            val outcome = repository.sendPayment(
                recipientName = pending.recipientName,
                recipientUpi = pending.recipientUpi,
                amountPaise = pending.amountPaise,
                category = pending.category,
                note = pending.note,
                enteredPin = pin
            )
            when (outcome) {
                is PaymentOutcome.Success -> {
                    _modalState.update {
                        it.copy(
                            isProcessing = false,
                            pendingPinPayment = null,
                            completedReceipt = CompletedReceipt(
                                transaction = outcome.transaction,
                                cashbackPaise = outcome.cashbackPaise
                            ),
                            errorMessage = null
                        )
                    }
                }
                is PaymentOutcome.Failure -> {
                    _modalState.update {
                        it.copy(
                            isProcessing = false,
                            errorMessage = outcome.reason
                        )
                    }
                }
            }
        }
    }

    fun dismissCompletedReceipt() {
        _modalState.update { it.copy(completedReceipt = null) }
    }

    fun openAddFunds() {
        _modalState.update { it.copy(showAddFundsSheet = true, errorMessage = null) }
    }

    fun dismissAddFunds() {
        _modalState.update { it.copy(showAddFundsSheet = false, errorMessage = null) }
    }

    fun addFunds(amountRupeesText: String, sourceLabel: String) {
        val parsed = amountRupeesText.trim().toDoubleOrNull()
        if (parsed == null || parsed <= 0.0) {
            _modalState.update { it.copy(errorMessage = "Enter a valid top-up amount.") }
            return
        }
        val paise = kotlin.math.round(parsed * 100.0).toLong()
        viewModelScope.launch {
            _modalState.update { it.copy(isProcessing = true, errorMessage = null) }
            when (val outcome = repository.addFunds(paise, sourceLabel)) {
                is PaymentOutcome.Success -> {
                    _modalState.update {
                        it.copy(
                            isProcessing = false,
                            showAddFundsSheet = false,
                            completedReceipt = CompletedReceipt(outcome.transaction, 0L)
                        )
                    }
                }
                is PaymentOutcome.Failure -> {
                    _modalState.update {
                        it.copy(isProcessing = false, errorMessage = outcome.reason)
                    }
                }
            }
        }
    }

    fun openScanQr() {
        _modalState.update { it.copy(showScanQrSheet = true, errorMessage = null) }
    }

    fun dismissScanQr() {
        _modalState.update { it.copy(showScanQrSheet = false) }
    }

    fun handleQrPayload(rawPayload: String) {
        val trimmed = rawPayload.trim()
        if (trimmed.isBlank()) {
            _modalState.update { it.copy(errorMessage = "Enter or scan a valid UPI QR payload.") }
            return
        }
        val upiId: String
        val merchantName: String
        val presetAmount: String
        if (trimmed.startsWith("upi://", ignoreCase = true)) {
            val params = trimmed.substringAfter("?", "").split("&")
                .mapNotNull {
                    val parts = it.split("=", limit = 2)
                    if (parts.size == 2) parts[0].lowercase() to java.net.URLDecoder.decode(parts[1], "UTF-8") else null
                }.toMap()
            upiId = params["pa"].orEmpty()
            merchantName = params["pn"].orEmpty().ifBlank { upiId.substringBefore("@") }
            presetAmount = params["am"].orEmpty()
        } else {
            upiId = trimmed
            merchantName = ""
            presetAmount = ""
        }
        if (!upiId.contains("@") && upiId.filter(Char::isDigit).length != 10) {
            _modalState.update { it.copy(errorMessage = "Invalid UPI QR code or ID.") }
            return
        }
        openPaymentDraft(
            PaymentDraft(
                recipientName = merchantName,
                recipientUpi = upiId,
                category = "QR Pay",
                defaultNote = "QR Payment",
                suggestedAmountRupees = presetAmount
            )
        )
    }

    fun openMyQr() {
        _modalState.update { it.copy(showMyQrSheet = true) }
    }

    fun dismissMyQr() {
        _modalState.update { it.copy(showMyQrSheet = false) }
    }

    fun openAddContact() {
        _modalState.update { it.copy(showAddContactDialog = true, errorMessage = null) }
    }

    fun dismissAddContact() {
        _modalState.update { it.copy(showAddContactDialog = false, errorMessage = null) }
    }

    fun saveContact(name: String, upiId: String, phone: String) {
        viewModelScope.launch {
            val result = repository.addContact(name, upiId, phone)
            result.onSuccess {
                _modalState.update {
                    it.copy(
                        showAddContactDialog = false,
                        statusMessage = "Contact saved to ApnaPay"
                    )
                }
            }.onFailure { err ->
                _modalState.update {
                    it.copy(errorMessage = err.message ?: "Could not save contact")
                }
            }
        }
    }

    fun openBankManager() {
        _modalState.update { it.copy(showBankManagerDialog = true, errorMessage = null) }
    }

    fun dismissBankManager() {
        _modalState.update { it.copy(showBankManagerDialog = false, errorMessage = null) }
    }

    fun addBankAccount(bankName: String, last4: String, ifsc: String) {
        viewModelScope.launch {
            val result = repository.addBankAccount(bankName, last4, ifsc, makePrimary = true)
            result.onSuccess {
                _modalState.update {
                    it.copy(
                        errorMessage = null,
                        statusMessage = "$bankName •••• $last4 linked as primary"
                    )
                }
            }.onFailure { err ->
                _modalState.update {
                    it.copy(errorMessage = err.message ?: "Could not link bank account")
                }
            }
        }
    }

    fun selectPrimaryBank(bankId: Long) {
        viewModelScope.launch {
            repository.setPrimaryBankAccount(bankId)
            _modalState.update { it.copy(statusMessage = "Primary bank updated") }
        }
    }

    fun openUpiManager() {
        _modalState.update { it.copy(showUpiManagerDialog = true, errorMessage = null) }
    }

    fun dismissUpiManager() {
        _modalState.update { it.copy(showUpiManagerDialog = false, errorMessage = null) }
    }

    fun createUpiHandle(prefix: String, domain: String) {
        viewModelScope.launch {
            val result = repository.createUpiHandle(prefix, domain)
            result.onSuccess { created ->
                _modalState.update {
                    it.copy(
                        errorMessage = null,
                        statusMessage = "Created & activated $created"
                    )
                }
            }.onFailure { err ->
                _modalState.update {
                    it.copy(errorMessage = err.message ?: "Could not create UPI ID")
                }
            }
        }
    }

    fun selectPrimaryUpi(handleId: Long) {
        viewModelScope.launch {
            repository.setPrimaryUpiHandle(handleId)
            _modalState.update { it.copy(statusMessage = "Primary UPI ID switched") }
        }
    }

    fun selectTransactionDetail(tx: TransactionEntity?) {
        _modalState.update { it.copy(selectedTransactionDetail = tx) }
    }

    fun updateProfile(displayName: String, upiId: String) {
        viewModelScope.launch {
            repository.updateProfile(displayName, upiId)
            _modalState.update { it.copy(statusMessage = "Profile updated") }
        }
    }

    fun changeUpiPin(oldPin: String, newPin: String, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = repository.updateUpiPin(oldPin, newPin)
            result.onSuccess {
                onDone(true, "UPI PIN updated successfully")
            }.onFailure { err ->
                onDone(false, err.message ?: "Unable to update PIN")
            }
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            repository.toggleLanguage()
        }
    }

    fun resetDemoWallet() {
        viewModelScope.launch {
            repository.resetDemoWallet()
            _modalState.update { it.copy(statusMessage = "Demo wallet reset to ₹12,500.00") }
        }
    }

    fun clearStatusMessage() {
        _modalState.update { it.copy(statusMessage = null) }
    }

    fun clearError() {
        _modalState.update { it.copy(errorMessage = null) }
    }

    companion object {
        fun provideFactory(repository: ApnaPayRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ApnaPayViewModel(repository) as T
                }
            }
        }
    }
}
