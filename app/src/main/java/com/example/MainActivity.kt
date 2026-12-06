package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ApnaPayDatabase
import com.example.data.ApnaPayRepository
import com.example.ui.ApnaPayViewModel
import com.example.ui.AppStrings
import com.example.ui.PaymentDraft
import com.example.ui.WalletUiState
import com.example.ui.components.AddContactDialog
import com.example.ui.components.AddFundsSheet
import com.example.ui.components.BankAccountsDialog
import com.example.ui.components.MyQrDialog
import com.example.ui.components.PaymentCheckoutSheet
import com.example.ui.components.PaymentSuccessDialog
import com.example.ui.components.ScanQrSheet
import com.example.ui.components.TransactionDetailDialog
import com.example.ui.components.UpiHandlesDialog
import com.example.ui.components.UpiPinDialog
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MobileVerificationScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TransferScreen
import com.example.ui.theme.ApnaPayTheme
import kotlinx.coroutines.launch

private enum class ApnaPayRoute(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    PAY("pay", Icons.Rounded.Payments, Icons.Outlined.Payments),
    HISTORY("history", Icons.Rounded.History, Icons.Outlined.History),
    PROFILE("profile", Icons.Rounded.Person, Icons.Outlined.Person);

    fun label(strings: AppStrings): String = when (this) {
        HOME -> strings.home
        PAY -> strings.pay
        HISTORY -> strings.history
        PROFILE -> strings.profile
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = ApnaPayDatabase.getInstance(applicationContext)
        val repository = ApnaPayRepository(database.apnaPayDao())

        setContent {
            ApnaPayTheme {
                val viewModel: ApnaPayViewModel = viewModel(
                    factory = ApnaPayViewModel.provideFactory(repository)
                )
                ApnaPayApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun ApnaPayApp(viewModel: ApnaPayViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val modalState by viewModel.modalState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(modalState.statusMessage) {
        modalState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    when (val readyState = uiState) {
        WalletUiState.Loading -> {
            Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        is WalletUiState.Ready -> {
            val strings = remember(readyState.profile.isHindi) {
                AppStrings(isHindi = readyState.profile.isHindi)
            }

            if (!readyState.profile.isPhoneVerified) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { innerPadding ->
                    MobileVerificationScreen(
                        profile = readyState.profile,
                        strings = strings,
                        isProcessing = modalState.isProcessing,
                        errorMessage = modalState.errorMessage,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onVerifyOtp = viewModel::verifyMobileOtp,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
                return
            }

            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            fun navigateToTab(route: String) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar {
                                ApnaPayRoute.entries.forEach { tab ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.route == tab.route
                                    } == true
                                    val label = tab.label(strings)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail {
                                ApnaPayRoute.entries.forEach { tab ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.route == tab.route
                                    } == true
                                    val label = tab.label(strings)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("rail_${tab.route}")
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = ApnaPayRoute.HOME.route,
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxSize()
                            ) {
                                composable(ApnaPayRoute.HOME.route) {
                                    HomeScreen(
                                        state = readyState,
                                        balanceVisible = modalState.balanceVisible,
                                        strings = strings,
                                        onToggleBalance = viewModel::toggleBalanceVisibility,
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onAddFunds = viewModel::openAddFunds,
                                        onOpenScanQr = viewModel::openScanQr,
                                        onOpenMyQr = viewModel::openMyQr,
                                        onNavigateToContacts = { navigateToTab(ApnaPayRoute.PAY.route) },
                                        onNavigateToHistory = { navigateToTab(ApnaPayRoute.HISTORY.route) },
                                        onStartPaymentDraft = viewModel::openPaymentDraft,
                                        onSelectTransaction = viewModel::selectTransactionDetail,
                                        onUpiCopied = {
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Copied ${readyState.profile.upiId}")
                                            }
                                        }
                                    )
                                }

                                composable(ApnaPayRoute.PAY.route) {
                                    TransferScreen(
                                        state = readyState,
                                        strings = strings,
                                        onStartPaymentDraft = viewModel::openPaymentDraft,
                                        onOpenAddContact = viewModel::openAddContact
                                    )
                                }

                                composable(ApnaPayRoute.HISTORY.route) {
                                    HistoryScreen(
                                        state = readyState,
                                        strings = strings,
                                        onSelectTransaction = viewModel::selectTransactionDetail
                                    )
                                }

                                composable(ApnaPayRoute.PROFILE.route) {
                                    ProfileScreen(
                                        state = readyState,
                                        strings = strings,
                                        onOpenMyQr = viewModel::openMyQr,
                                        onOpenBankManager = viewModel::openBankManager,
                                        onOpenUpiManager = viewModel::openUpiManager,
                                        onReverifyMobile = viewModel::signOutVerification,
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onUpdateProfile = viewModel::updateProfile,
                                        onChangePin = viewModel::changeUpiPin,
                                        onResetDemoWallet = viewModel::resetDemoWallet
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Modals & Bottom Sheets
            modalState.paymentDraft?.let { draft ->
                PaymentCheckoutSheet(
                    draft = draft,
                    profile = readyState.profile,
                    strings = strings,
                    errorMessage = modalState.errorMessage,
                    onDismiss = viewModel::dismissPaymentDraft,
                    onProceedToPin = viewModel::requestPinForPayment
                )
            }

            modalState.pendingPinPayment?.let { pending ->
                UpiPinDialog(
                    pending = pending,
                    strings = strings,
                    demoPinHint = readyState.profile.upiPin,
                    isProcessing = modalState.isProcessing,
                    errorMessage = modalState.errorMessage,
                    onDismiss = viewModel::dismissPinPrompt,
                    onSubmitPin = viewModel::submitPinAndPay
                )
            }

            modalState.completedReceipt?.let { receipt ->
                PaymentSuccessDialog(
                    receipt = receipt,
                    strings = strings,
                    onDismiss = viewModel::dismissCompletedReceipt
                )
            }

            if (modalState.showAddFundsSheet) {
                AddFundsSheet(
                    bankAccounts = readyState.bankAccounts,
                    fallbackBankName = readyState.profile.bankName,
                    errorMessage = modalState.errorMessage,
                    onDismiss = viewModel::dismissAddFunds,
                    onManageBanks = {
                        viewModel.dismissAddFunds()
                        viewModel.openBankManager()
                    },
                    onAddFunds = viewModel::addFunds
                )
            }

            if (modalState.showScanQrSheet) {
                ScanQrSheet(
                    errorMessage = modalState.errorMessage,
                    onDismiss = viewModel::dismissScanQr,
                    onSelectMerchant = { name, upi, note ->
                        viewModel.openPaymentDraft(
                            PaymentDraft(
                                recipientName = name,
                                recipientUpi = upi,
                                category = "QR Pay",
                                defaultNote = note
                            )
                        )
                    },
                    onQrPayloadSubmit = viewModel::handleQrPayload,
                    onPayCustomUpi = {
                        viewModel.openPaymentDraft(
                            PaymentDraft(
                                recipientName = "",
                                recipientUpi = "",
                                category = "Transfer"
                            )
                        )
                    }
                )
            }

            if (modalState.showMyQrSheet) {
                MyQrDialog(
                    profile = readyState.profile,
                    onDismiss = viewModel::dismissMyQr,
                    onCopied = {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Copied ${readyState.profile.upiId}")
                        }
                    }
                )
            }

            if (modalState.showBankManagerDialog) {
                BankAccountsDialog(
                    bankAccounts = readyState.bankAccounts,
                    errorMessage = modalState.errorMessage,
                    onDismiss = viewModel::dismissBankManager,
                    onSelectPrimary = viewModel::selectPrimaryBank,
                    onAddBank = viewModel::addBankAccount
                )
            }

            if (modalState.showUpiManagerDialog) {
                UpiHandlesDialog(
                    upiHandles = readyState.upiHandles,
                    errorMessage = modalState.errorMessage,
                    onDismiss = viewModel::dismissUpiManager,
                    onSelectPrimary = viewModel::selectPrimaryUpi,
                    onCreateUpi = viewModel::createUpiHandle
                )
            }

            modalState.selectedTransactionDetail?.let { tx ->
                TransactionDetailDialog(
                    transaction = tx,
                    onDismiss = { viewModel.selectTransactionDetail(null) },
                    onRepeatPayment = { repeatTx ->
                        viewModel.selectTransactionDetail(null)
                        viewModel.openPaymentDraft(
                            PaymentDraft(
                                recipientName = repeatTx.counterpartyName,
                                recipientUpi = repeatTx.counterpartyUpi,
                                category = repeatTx.category,
                                defaultNote = repeatTx.note,
                                suggestedAmountRupees = (repeatTx.amountPaise / 100).toString(),
                                isBillFlow = repeatTx.type == "BILL"
                            )
                        )
                    }
                )
            }

            if (modalState.showAddContactDialog) {
                AddContactDialog(
                    errorMessage = modalState.errorMessage,
                    onDismiss = viewModel::dismissAddContact,
                    onSave = viewModel::saveContact
                )
            }
        }
    }
}
