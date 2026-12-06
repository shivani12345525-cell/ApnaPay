package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.BankAccountEntity
import com.example.data.TransactionEntity
import com.example.data.WalletProfileEntity
import com.example.data.formatRupees
import com.example.ui.AppStrings
import com.example.ui.CompletedReceipt
import com.example.ui.PaymentDraft
import com.example.ui.PendingPinPayment
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.CreditGreenContainer
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SaffronSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun shareTransactionReceipt(context: Context, tx: TransactionEntity) {
    val dateText = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        .format(Date(tx.timestampMillis))
    val body = buildString {
        appendLine("ApnaPay Demo Payment Receipt")
        appendLine("---------------------------")
        appendLine("Amount: ${formatRupees(tx.amountPaise)}")
        appendLine("Status: ${tx.status}")
        appendLine("To / Source: ${tx.counterpartyName}")
        appendLine("UPI / Bank: ${tx.counterpartyUpi}")
        appendLine("Category: ${tx.category}")
        appendLine("UTR Ref: ${tx.utrReference}")
        appendLine("Date: $dateText")
        if (tx.note.isNotBlank()) appendLine("Note: ${tx.note}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "ApnaPay Receipt ${tx.utrReference}")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "Share Receipt"))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentCheckoutSheet(
    draft: PaymentDraft,
    profile: WalletProfileEntity,
    strings: AppStrings,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onProceedToPin: (name: String, upiOrMobile: String, amount: String, category: String, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var recipientName by remember(draft) { mutableStateOf(draft.recipientName) }
    var recipientInput by remember(draft) { mutableStateOf(draft.recipientUpi) }
    var amountText by remember(draft) { mutableStateOf(draft.suggestedAmountRupees) }
    var noteText by remember(draft) { mutableStateOf(draft.defaultNote) }

    val quickAmounts = if (draft.isBillFlow) {
        listOf("199", "299", "499", "999")
    } else {
        listOf("100", "250", "500", "1000", "2000")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ContactAvatar(
                    name = recipientName.ifBlank { "U" },
                    colorIndex = recipientInput.hashCode().and(0x7FFFFFFF),
                    size = 48.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (draft.isBillFlow) "${draft.category} Bill Payment" else "Pay via ApnaPay UPI",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Balance: ${formatRupees(profile.balancePaise)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (draft.recipientUpi.isBlank() || draft.isBillFlow) {
                OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it },
                    label = { Text(if (draft.isBillFlow) "Biller / Operator" else "Recipient Name (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_name_input")
                )
                OutlinedTextField(
                    value = recipientInput,
                    onValueChange = { recipientInput = it },
                    label = {
                        Text(
                            if (draft.isBillFlow) "Consumer Number / Biller UPI"
                            else "UPI ID or 10-Digit Mobile Number"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_upi_input")
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Text(recipientName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            recipientInput,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d{0,6}(\\.\\d{0,2})?$"))) {
                        amountText = input
                    }
                },
                label = { Text("Amount (₹)") },
                prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_amount_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                quickAmounts.forEach { preset ->
                    AssistChip(
                        onClick = { amountText = preset },
                        label = { Text("₹$preset", fontFamily = JetBrainsMono) },
                        modifier = Modifier.testTag("quick_amt_$preset")
                    )
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Add a note (optional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_note_input")
            )

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                onClick = {
                    val normalized = if (draft.isBillFlow && !recipientInput.contains("@")) {
                        "${recipientInput.trim().ifBlank { "bill" }}@apnapay"
                    } else {
                        recipientInput
                    }
                    onProceedToPin(
                        recipientName,
                        normalized,
                        amountText,
                        draft.category,
                        noteText
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("checkout_proceed_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(strings.confirmPay, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
fun UpiPinDialog(
    pending: PendingPinPayment,
    strings: AppStrings,
    demoPinHint: String,
    isProcessing: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmitPin: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Secure UPI PIN",
                            tint = EmeraldPrimary
                        )
                        Text("ApnaPay UPI PIN", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Paying", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(pending.recipientName, style = MaterialTheme.typography.titleSmall)
                            Text(pending.recipientUpi, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = formatRupees(pending.amountPaise),
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                            color = EmeraldPrimary
                        )
                    }
                }

                Text(strings.enterUpiPin, style = MaterialTheme.typography.titleSmall)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { index ->
                        val filled = index < pin.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) EmeraldPrimary else Color.Transparent
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (filled) EmeraldPrimary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Text(
                    text = "Demo PIN: $demoPinHint",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLR", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 72.dp, height = 50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                        .clickable(enabled = !isProcessing) {
                                            when (key) {
                                                "CLR" -> pin = ""
                                                "DEL" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                                else -> {
                                                    if (pin.length < 4) {
                                                        val next = pin + key
                                                        pin = next
                                                        if (next.length == 4) {
                                                            onSubmitPin(next)
                                                            pin = ""
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("pin_key_$key"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (key) {
                                        "DEL" -> Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Backspace",
                                            modifier = Modifier.size(20.dp)
                                        )
                                        "CLR" -> Text("Clear", style = MaterialTheme.typography.labelMedium)
                                        else -> Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentSuccessDialog(
    receipt: CompletedReceipt,
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }
    val scale by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0.5f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "success_scale"
    )

    val tx = receipt.transaction
    val formattedDate = remember(tx.timestampMillis) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(tx.timestampMillis))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(CreditGreenContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = strings.paymentSuccess,
                        tint = CreditGreen,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Text(
                    text = strings.paymentSuccess,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = formatRupees(tx.amountPaise),
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                    color = CreditGreen
                )

                if (receipt.cashbackPaise > 0L) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SaffronSoft
                    ) {
                        Text(
                            text = "Cashback Earned: ${formatRupees(receipt.cashbackPaise)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF92400E),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                ReceiptRow("To / Source", tx.counterpartyName)
                ReceiptRow("UPI / Account", tx.counterpartyUpi)
                ReceiptRow("UTR Reference", tx.utrReference)
                ReceiptRow("Date & Time", formattedDate)

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { shareTransactionReceipt(context, tx) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("receipt_share_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.cd_share_receipt),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(50.dp)
                            .testTag("receipt_done_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(strings.done, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.End
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddFundsSheet(
    bankAccounts: List<BankAccountEntity>,
    fallbackBankName: String,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onManageBanks: () -> Unit,
    onAddFunds: (amountText: String, bankLabel: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember { mutableStateOf("1000") }
    var selectedBankLabel by remember(bankAccounts) {
        mutableStateOf(bankAccounts.firstOrNull { it.isPrimary }?.displayLabel ?: fallbackBankName)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = "Linked Bank",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text("Add Money to Wallet", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Select demo source bank",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = onManageBanks) {
                    Text("+ Bank")
                }
            }

            if (bankAccounts.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    bankAccounts.forEach { bank ->
                        FilterChip(
                            selected = selectedBankLabel == bank.displayLabel,
                            onClick = { selectedBankLabel = bank.displayLabel },
                            label = { Text(bank.displayLabel) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d{0,6}(\\.\\d{0,2})?$"))) {
                        amountText = input
                    }
                },
                label = { Text("Top-up Amount (₹)") },
                prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_funds_input")
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("500", "1000", "2500", "5000").forEach { preset ->
                    AssistChip(
                        onClick = { amountText = preset },
                        label = { Text("+₹$preset", fontFamily = JetBrainsMono) }
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = { onAddFunds(amountText, selectedBankLabel) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_add_funds_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Add ₹${amountText.ifBlank { "0" }} Now", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanQrSheet(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSelectMerchant: (name: String, upiId: String, defaultNote: String) -> Unit,
    onQrPayloadSubmit: (String) -> Unit,
    onPayCustomUpi: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }
    var qrPayloadInput by remember { mutableStateOf("") }

    val merchants = remember {
        listOf(
            Triple("Sharma Chai & Snacks", "sharmachai@apnapay", "Tea & snacks"),
            Triple("Ananya Kirana Store", "ananyakirana@apnapay", "Groceries"),
            Triple("Delhi Metro Smart Pay", "dmrc.metro@apnapay", "Metro card recharge"),
            Triple("Apollo Pharmacy Demo", "apollomed@apnapay", "Pharmacy bill")
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCodeScanner,
                    contentDescription = "Scan QR",
                    tint = EmeraldPrimary
                )
                Text("Camera QR Scanner", style = MaterialTheme.typography.titleLarge)
            }

            // CameraX Preview Box
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NavyDeep,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (hasCameraPermission) {
                        CameraQrPreview(modifier = Modifier.fillMaxSize())
                        Box(
                            modifier = Modifier
                                .size(145.dp)
                                .border(2.5.dp, EmeraldBright, RoundedCornerShape(18.dp))
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NavyDeep.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp)
                        ) {
                            Text(
                                text = "Point camera at QR or tap demo merchant below",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Camera permission needed",
                                tint = EmeraldBright,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Enable camera to scan live UPI QR codes",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldBright,
                                    contentColor = NavyDeep
                                ),
                                modifier = Modifier.testTag("enable_camera_button")
                            ) {
                                Text("Enable Camera")
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = qrPayloadInput,
                    onValueChange = { qrPayloadInput = it },
                    label = { Text("Paste QR / UPI ID (upi://pay?pa=...)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("qr_payload_input")
                )
                Button(
                    onClick = { onQrPayloadSubmit(qrPayloadInput) },
                    modifier = Modifier.height(54.dp).testTag("qr_payload_go_button")
                ) {
                    Text("Pay")
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Text(
                text = "Instant Demo Merchant QRs",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            merchants.forEach { (name, upi, note) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectMerchant(name, upi, note) }
                        .testTag("qr_merchant_$upi")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = name,
                            tint = EmeraldPrimary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleSmall)
                            Text(upi, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "Scan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onPayCustomUpi,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Pay UPI ID or Mobile Manually")
            }
        }
    }
}

@Composable
private fun CameraQrPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val listener = Runnable {
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview
                )
            }
        }
        cameraProviderFuture.addListener(listener, executor)
        onDispose {
            runCatching {
                cameraProviderFuture.get().unbindAll()
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

@Composable
fun MyQrDialog(
    profile: WalletProfileEntity,
    onDismiss: () -> Unit,
    onCopied: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var requestAmount by remember { mutableStateOf("") }
    val qrPayload = remember(profile.upiId, profile.displayName, requestAmount) {
        val base = "upi://pay?pa=${profile.upiId}&pn=${profile.displayName}"
        if (requestAmount.isNotBlank()) "$base&am=$requestAmount&cu=INR" else base
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Receive via ApnaPay", style = MaterialTheme.typography.titleLarge)
                Text(
                    profile.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    QrCodeMatrix(
                        payload = qrPayload,
                        modifier = Modifier
                            .size(190.dp)
                            .padding(16.dp)
                    )
                }

                OutlinedTextField(
                    value = requestAmount,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d{0,5}$"))) {
                            requestAmount = input
                        }
                    },
                    label = { Text("Set Request Amount (optional ₹)") },
                    prefix = { Text("₹ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("my_qr_amount_input")
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            clipboard.setText(AnnotatedString(profile.upiId))
                            onCopied()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            profile.upiId,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy UPI ID",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
fun TransactionDetailDialog(
    transaction: TransactionEntity,
    onDismiss: () -> Unit,
    onRepeatPayment: (TransactionEntity) -> Unit
) {
    val context = LocalContext.current
    val formattedDate = remember(transaction.timestampMillis) {
        SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.getDefault()).format(Date(transaction.timestampMillis))
    }
    val isDebitOrBill = transaction.type == "DEBIT" || transaction.type == "BILL"

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = transaction.counterpartyName,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { shareTransactionReceipt(context, transaction) }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.cd_share_receipt),
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                }
                Text(
                    text = formatRupees(transaction.amountPaise),
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                    color = if (isDebitOrBill) MaterialTheme.colorScheme.onSurface else CreditGreen
                )
                HorizontalDivider()
                ReceiptRow("Status", transaction.status)
                ReceiptRow("Category", transaction.category)
                ReceiptRow("UPI / Source", transaction.counterpartyUpi)
                ReceiptRow("UTR Ref", transaction.utrReference)
                ReceiptRow("Note", transaction.note)
                ReceiptRow("Time", formattedDate)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Close")
                    }
                    if (isDebitOrBill) {
                        Button(
                            onClick = { onRepeatPayment(transaction) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("Pay Again")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddContactDialog(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, upiId: String, phone: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var upiId by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Add Payee Contact", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_contact_name")
                )
                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it },
                    label = { Text("UPI ID (optional if mobile entered)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_contact_upi")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("10-Digit Mobile Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_contact_phone")
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(name, upiId, phone) },
                        modifier = Modifier.testTag("save_contact_button")
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}
