package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.LedgerTransaction
import com.example.model.PaymentMode
import com.example.model.TxType
import com.example.model.UiState
import com.example.ui.components.Mnh3DCard
import com.example.ui.theme.LocalMnhColors
import com.example.util.DateTimeHelper
import com.example.util.PdfAndShareHelper

@Composable
fun LenDenScreen(
    transactionsState: UiState<List<LedgerTransaction>>,
    onAddLenDen: (TxType, String, PaymentMode, Double, String, String) -> Unit,
    onExportDateBackup: (String) -> Unit,
) {
    val mnh = LocalMnhColors.current
    var selectedDateKey by remember { mutableStateOf(DateTimeHelper.dateKey()) }
    var showAllDates by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    val allTxs = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val filteredTxs = remember(allTxs, selectedDateKey, showAllDates) {
        if (showAllDates) allTxs else allTxs.filter { it.dateKey == selectedDateKey }
    }

    val totalReceived = filteredTxs.filter { it.txTypeEnum() == TxType.PAYMENT }.sumOf { it.amount }
    val cashReceived = filteredTxs.filter { it.txTypeEnum() == TxType.PAYMENT && it.paymentModeEnum() == PaymentMode.CASH }.sumOf { it.amount }
    val onlineReceived = totalReceived - cashReceived
    val totalExpenses = filteredTxs.filter { it.txTypeEnum() == TxType.EXPENSE }.sumOf { it.amount }
    val totalBilled = filteredTxs.filter { it.txTypeEnum() == TxType.CHARGE }.sumOf { it.amount }
    val totalLess = filteredTxs.filter { it.txTypeEnum() == TxType.DISCOUNT }.sumOf { it.amount }
    val netBalance = totalReceived - totalExpenses

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Date-by-Date Len-Den (Cashbook)",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        // Date Selector Strip
        item {
            Mnh3DCard(accentColor = mnh.emerald) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            showAllDates = false
                            selectedDateKey = DateTimeHelper.shiftDateKey(selectedDateKey, -1)
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous date")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = mnh.emerald, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (showAllDates) "All Dates" else DateTimeHelper.formatDateKeyPretty(selectedDateKey),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    IconButton(
                        onClick = {
                            showAllDates = false
                            selectedDateKey = DateTimeHelper.shiftDateKey(selectedDateKey, 1)
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next date")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = !showAllDates && selectedDateKey == DateTimeHelper.dateKey(),
                        onClick = {
                            showAllDates = false
                            selectedDateKey = DateTimeHelper.dateKey()
                        },
                        label = { Text("Today") },
                    )
                    FilterChip(
                        selected = !showAllDates && selectedDateKey == DateTimeHelper.shiftDateKey(DateTimeHelper.dateKey(), -1),
                        onClick = {
                            showAllDates = false
                            selectedDateKey = DateTimeHelper.shiftDateKey(DateTimeHelper.dateKey(), -1)
                        },
                        label = { Text("Yesterday") },
                    )
                    FilterChip(
                        selected = showAllDates,
                        onClick = { showAllDates = !showAllDates },
                        label = { Text("All Dates") },
                    )
                }
            }
        }

        // Daily Len-Den Summary
        item {
            Mnh3DCard(accentColor = mnh.ipdBlue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LenDenStat("Cash-In (Lena)", "₹${PdfAndShareHelper.formatRupees(totalReceived)}", mnh.emerald)
                    LenDenStat("Expense (Dena)", "₹${PdfAndShareHelper.formatRupees(totalExpenses)}", mnh.emergencyRed)
                    LenDenStat("Net Balance", "₹${PdfAndShareHelper.formatRupees(netBalance)}", if (netBalance >= 0) mnh.emerald else mnh.emergencyRed)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Cash: ₹${PdfAndShareHelper.formatRupees(cashReceived)}", style = MaterialTheme.typography.labelSmall)
                        Text("UPI/Bank: ₹${PdfAndShareHelper.formatRupees(onlineReceived)}", style = MaterialTheme.typography.labelSmall)
                        Text("Billed: ₹${PdfAndShareHelper.formatRupees(totalBilled)}", style = MaterialTheme.typography.labelSmall)
                        Text("Less: ₹${PdfAndShareHelper.formatRupees(totalLess)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("add_lenden_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.padding(2.dp))
                        Text("Add Len-Den")
                    }
                    OutlinedButton(
                        onClick = { onExportDateBackup(selectedDateKey) },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.padding(2.dp))
                        Text("Backup Date")
                    }
                }
            }
        }

        item {
            Text(
                text = "Transactions (${filteredTxs.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        if (filteredTxs.isEmpty()) {
            item {
                Mnh3DCard {
                    Text(
                        text = "No Len-Den entries recorded for this selection.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(filteredTxs, key = { it.id }) { tx ->
                val color = when (tx.txTypeEnum()) {
                    TxType.PAYMENT -> mnh.emerald
                    TxType.EXPENSE -> mnh.emergencyRed
                    TxType.DISCOUNT -> mnh.otAmber
                    TxType.CHARGE -> mnh.ipdBlue
                }
                Mnh3DCard(accentColor = color) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${tx.txTypeEnum().label} • ${tx.category}",
                                style = MaterialTheme.typography.titleSmall,
                                color = color,
                                fontWeight = FontWeight.Bold,
                            )
                            if (tx.patientName.isNotBlank()) {
                                Text(
                                    text = "${tx.patientName} (${tx.patientUhid})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = "${tx.dateKey} • ${tx.timeDisplay} • ${tx.paymentModeEnum().label}" +
                                    if (tx.note.isNotBlank()) " • ${tx.note}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = (if (tx.txTypeEnum() == TxType.EXPENSE || tx.txTypeEnum() == TxType.DISCOUNT) "-" else "+") +
                                "₹${PdfAndShareHelper.formatRupees(tx.amount)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = color,
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddHospitalLenDenDialog(
            dateKey = selectedDateKey,
            onDismiss = { showAddDialog = false },
            onConfirm = { txType, category, mode, amount, note ->
                onAddLenDen(txType, category, mode, amount, note, selectedDateKey)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun LenDenStat(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun AddHospitalLenDenDialog(
    dateKey: String,
    onDismiss: () -> Unit,
    onConfirm: (TxType, String, PaymentMode, Double, String) -> Unit,
) {
    var txType by remember { mutableStateOf(TxType.EXPENSE) }
    var category by remember { mutableStateOf("Pharmacy / Medical Supply") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(PaymentMode.CASH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Len-Den (${DateTimeHelper.formatDateKeyPretty(dateKey)})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = txType == TxType.EXPENSE,
                        onClick = {
                            txType = TxType.EXPENSE
                            category = "Pharmacy / Medical Supply"
                        },
                        label = { Text("Expense (Dena)") },
                    )
                    FilterChip(
                        selected = txType == TxType.PAYMENT,
                        onClick = {
                            txType = TxType.PAYMENT
                            category = "Other Income"
                        },
                        label = { Text("Income (Lena)") },
                    )
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(PaymentMode.CASH, PaymentMode.UPI, PaymentMode.CARD, PaymentMode.BANK).forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note / Remark") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0 && category.isNotBlank()) {
                        onConfirm(txType, category, mode, amt, note)
                    }
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
