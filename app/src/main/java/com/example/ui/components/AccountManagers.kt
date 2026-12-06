package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.BankAccountEntity
import com.example.data.UpiHandleEntity
import com.example.ui.theme.CreditGreen
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BankAccountsDialog(
    bankAccounts: List<BankAccountEntity>,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSelectPrimary: (Long) -> Unit,
    onAddBank: (bankName: String, last4: String, ifsc: String) -> Unit
) {
    var bankName by remember { mutableStateOf("") }
    var last4 by remember { mutableStateOf("") }
    var ifsc by remember { mutableStateOf("") }

    val quickBanks = listOf(
        Triple("HDFC Demo Bank", "6104", "HDFC0001092"),
        Triple("ICICI Demo Bank", "9281", "ICIC0000412"),
        Triple("Axis Demo Bank", "3519", "UTIB0000815")
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = EmeraldPrimary
                    )
                    Text("Demo Bank Accounts", style = MaterialTheme.typography.titleLarge)
                }

                bankAccounts.forEach { bank ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (bank.isPrimary) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectPrimary(bank.id) }
                            .testTag("bank_item_${bank.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bank.displayLabel, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "IFSC: ${bank.ifscCode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (bank.isPrimary) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Primary bank",
                                    tint = CreditGreen
                                )
                            } else {
                                Text(
                                    text = "Set Primary",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text("Link Another Demo Bank", style = MaterialTheme.typography.titleSmall)

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickBanks.forEach { (bName, bLast4, bIfsc) ->
                        AssistChip(
                            onClick = {
                                bankName = bName
                                last4 = bLast4
                                ifsc = bIfsc
                            },
                            label = { Text(bName.substringBefore(" ")) }
                        )
                    }
                }

                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = { Text("Bank Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bank_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = last4,
                        onValueChange = { last4 = it.filter(Char::isDigit).take(4) },
                        label = { Text("Last 4 Digits") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("bank_last4_input")
                    )
                    OutlinedTextField(
                        value = ifsc,
                        onValueChange = { ifsc = it.uppercase().take(11) },
                        label = { Text("IFSC Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("bank_ifsc_input")
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Close")
                    }
                    Button(
                        onClick = {
                            onAddBank(bankName, last4, ifsc)
                            if (bankName.length >= 3 && last4.length == 4 && ifsc.length >= 6) {
                                bankName = ""
                                last4 = ""
                                ifsc = ""
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("link_bank_button")
                    ) {
                        Text("Link Bank")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpiHandlesDialog(
    upiHandles: List<UpiHandleEntity>,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSelectPrimary: (Long) -> Unit,
    onCreateUpi: (prefix: String, domain: String) -> Unit
) {
    var prefix by remember { mutableStateOf("") }
    var selectedDomain by remember { mutableStateOf("apnapay") }
    val domains = listOf("apnapay", "okapna", "apnabank")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AlternateEmail,
                        contentDescription = null,
                        tint = EmeraldPrimary
                    )
                    Text("My UPI IDs", style = MaterialTheme.typography.titleLarge)
                }

                upiHandles.forEach { handle ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (handle.isPrimary) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectPrimary(handle.id) }
                            .testTag("upi_item_${handle.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = handle.upiHandle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = handle.linkedBankLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (handle.isPrimary) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Primary UPI ID",
                                    tint = CreditGreen
                                )
                            } else {
                                Text(
                                    text = "Activate",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text("Create New UPI ID", style = MaterialTheme.typography.titleSmall)

                OutlinedTextField(
                    value = prefix,
                    onValueChange = { prefix = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch in "._-" } },
                    label = { Text("Choose UPI Username") },
                    suffix = { Text("@$selectedDomain", fontFamily = JetBrainsMono) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_upi_prefix_input")
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    domains.forEach { dom ->
                        FilterChip(
                            selected = selectedDomain == dom,
                            onClick = { selectedDomain = dom },
                            label = { Text("@$dom", fontFamily = JetBrainsMono) }
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Close")
                    }
                    Button(
                        onClick = {
                            onCreateUpi(prefix, selectedDomain)
                            if (prefix.length >= 3) prefix = ""
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("create_upi_button")
                    ) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Create UPI ID")
                    }
                }
            }
        }
    }
}
