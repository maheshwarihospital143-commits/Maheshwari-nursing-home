package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Department
import com.example.model.DocumentType
import com.example.model.HospitalSettings
import com.example.model.LedgerTransaction
import com.example.model.PatientRecord
import com.example.model.PatientStatus
import com.example.model.PaymentMode
import com.example.model.TxType
import com.example.ui.components.Mnh3DCard
import com.example.ui.components.PatientNameText
import com.example.ui.theme.LocalMnhColors
import com.example.util.PdfAndShareHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientDetailScreen(
    patient: PatientRecord,
    settings: HospitalSettings,
    allTransactions: List<LedgerTransaction>,
    onBack: () -> Unit,
    onUpdatePatient: (PatientRecord) -> Unit,
    onChangeDisposition: (PatientRecord, PatientStatus, Department, Long, String) -> Unit,
    onAddBilling: (PatientRecord, TxType, String, PaymentMode, Double, String) -> Unit,
    onGeneratePdf: (PatientRecord, DocumentType, Boolean) -> Unit,
    onDeletePatient: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val mnh = LocalMnhColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val patientTxs = remember(allTransactions, patient.id) {
        allTransactions.filter { it.patientId == patient.id }
    }

    var editName by remember(patient.id, patient.name) { mutableStateOf(patient.name) }
    var editAge by remember(patient.id, patient.age) { mutableStateOf(patient.age) }
    var editMobile by remember(patient.id, patient.mobile) { mutableStateOf(patient.mobile) }
    var editAddress by remember(patient.id, patient.address) { mutableStateOf(patient.address) }
    var editVitals by remember(patient.id, patient.vitals) { mutableStateOf(patient.vitals) }
    var editDiagnosis by remember(patient.id, patient.diagnosis) { mutableStateOf(patient.diagnosis) }
    var editPrescription by remember(patient.id, patient.prescription) { mutableStateOf(patient.prescription) }
    var editNotes by remember(patient.id, patient.clinicalNotes) { mutableStateOf(patient.clinicalNotes) }

    var dispositionNote by remember(patient.id, patient.dispositionDetail) { mutableStateOf(patient.dispositionDetail) }
    var selectedBedForTransfer by remember(patient.id, patient.bedNumber) {
        mutableStateOf(if (patient.bedNumber > 0) patient.bedNumber else 1L)
    }

    // Billing controls
    var billingDialogType by remember { mutableStateOf<TxType?>(null) }

    val summaryMsg = remember(patient, settings) {
        PdfAndShareHelper.buildPatientSummaryMessage(settings, patient)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(patient.uhid, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (patient.mobile.isNotBlank()) {
                        IconButton(onClick = { PdfAndShareHelper.dialPhone(context, patient.mobile) }) {
                            Icon(Icons.Filled.Call, contentDescription = "Call patient", tint = mnh.ipdBlue)
                        }
                        IconButton(onClick = { PdfAndShareHelper.sendSms(context, patient.mobile, summaryMsg) }) {
                            Icon(Icons.Filled.Sms, contentDescription = "SMS patient", tint = mnh.otAmber)
                        }
                        IconButton(onClick = { PdfAndShareHelper.shareViaWhatsApp(context, patient.mobile, summaryMsg) }) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "WhatsApp", tint = mnh.emerald)
                        }
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete record", tint = mnh.emergencyRed)
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Patient Banner Card
            Mnh3DCard(accentColor = mnh.emerald) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        PatientNameText(
                            name = patient.name,
                            darkUnderline = settings.darkUnderlineName,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${patient.age} / ${patient.gender} • ${patient.department} • ${patient.statusEnum().label}" +
                                if (patient.bedNumber > 0) " (Bed #${patient.bedNumber})" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Admitted: ${patient.admitTimeDisplay}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        FinMetric("Gross Bill", "₹${PdfAndShareHelper.formatRupees(patient.totalBilled)}", MaterialTheme.colorScheme.onSurface)
                        FinMetric("Less/Disc", "₹${PdfAndShareHelper.formatRupees(patient.discountAmount)}", mnh.otAmber)
                        FinMetric("Paid", "₹${PdfAndShareHelper.formatRupees(patient.paidAmount)}", mnh.emerald)
                        FinMetric("Due", "₹${PdfAndShareHelper.formatRupees(patient.balanceDue)}", if (patient.balanceDue > 0) mnh.emergencyRed else mnh.emerald)
                    }
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                listOf("Clinical & Rx", "Ward / Status", "Bill (+/-)", "PDF & Certs").forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    // Clinical & Prescription Tab
                    Mnh3DCard {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Patient Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = editAge,
                                onValueChange = { editAge = it },
                                label = { Text("Age") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = editMobile,
                                onValueChange = { editMobile = it },
                                label = { Text("Mobile") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.weight(1.3f),
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = editAddress,
                            onValueChange = { editAddress = it },
                            label = { Text("Address") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = editVitals,
                            onValueChange = { editVitals = it },
                            label = { Text("Vitals (BP, Pulse, Temp, SpO2)") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = editDiagnosis,
                            onValueChange = { editDiagnosis = it },
                            label = { Text("Diagnosis") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = editPrescription,
                            onValueChange = { editPrescription = it },
                            label = { Text("Prescription (Rx)") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = editNotes,
                            onValueChange = { editNotes = it },
                            label = { Text("Clinical / OT Notes") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onUpdatePatient(
                                    patient.copy(
                                        name = editName,
                                        age = editAge,
                                        mobile = editMobile,
                                        address = editAddress,
                                        vitals = editVitals,
                                        diagnosis = editDiagnosis,
                                        prescription = editPrescription,
                                        clinicalNotes = editNotes,
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text("Save Clinical & Rx Update")
                        }
                    }
                }

                1 -> {
                    // Status / Ward / LAMA / Refer / Discharge / Birth / Death
                    Mnh3DCard(accentColor = mnh.ipdBlue) {
                        Text("Assign Bed & Disposition", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Bed Selection (for IPD / OT / Emergency)", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        val totalBeds = settings.totalBeds.toInt().coerceIn(1, 100)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            (1..totalBeds).forEach { bed ->
                                FilterChip(
                                    selected = selectedBedForTransfer == bed.toLong(),
                                    onClick = { selectedBedForTransfer = bed.toLong() },
                                    label = { Text("Bed $bed") },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = dispositionNote,
                            onValueChange = { dispositionNote = it },
                            label = { Text("LAMA / Refer Hospital / Birth (Wt/Sex) / Death Reason") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("One-Tap Status Update", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                DispositionBtn("Admit IPD", mnh.ipdBlue, Modifier.weight(1f)) {
                                    onChangeDisposition(patient, PatientStatus.ADMITTED, Department.IPD, selectedBedForTransfer, dispositionNote)
                                }
                                DispositionBtn("Move to OT", mnh.otAmber, Modifier.weight(1f)) {
                                    onChangeDisposition(patient, PatientStatus.OT, Department.OT, selectedBedForTransfer, dispositionNote)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                DispositionBtn("Discharge", mnh.dischargeTeal, Modifier.weight(1f)) {
                                    onChangeDisposition(patient, PatientStatus.DISCHARGED, patient.departmentEnum(), 0L, dispositionNote)
                                }
                                DispositionBtn("Emergency", mnh.emergencyRed, Modifier.weight(1f)) {
                                    onChangeDisposition(patient, PatientStatus.EMERGENCY, Department.EMERGENCY, selectedBedForTransfer, dispositionNote)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                DispositionBtn("LAMA", mnh.otAmber, Modifier.weight(1f)) {
                                    onChangeDisposition(patient, PatientStatus.LAMA, patient.departmentEnum(), 0L, dispositionNote)
                                }
                                DispositionBtn("Refer Out", mnh.otAmber, Modifier.weight(1f)) {
                                    onChangeDisposition(patient, PatientStatus.REFERRED, patient.departmentEnum(), 0L, dispositionNote)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                DispositionBtn("Birth Record", mnh.birthViolet, Modifier.weight(1f)) {
                                    onChangeDisposition(patient, PatientStatus.BIRTH, Department.IPD, selectedBedForTransfer, dispositionNote)
                                }
                                DispositionBtn("Death Record", mnh.emergencyRed, Modifier.weight(1f)) {
                                    onChangeDisposition(patient, PatientStatus.DEATH, patient.departmentEnum(), 0L, dispositionNote)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Per-Patient Billing (+/-) & Payment Options
                    Mnh3DCard(accentColor = mnh.otAmber) {
                        Text("Bill Add / Less & Payment Options", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { billingDialogType = TxType.CHARGE },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("bill_add_charge_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = mnh.ipdBlue),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.padding(2.dp))
                                Text("Add Bill", maxLines = 1)
                            }
                            Button(
                                onClick = { billingDialogType = TxType.DISCOUNT },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("bill_less_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = mnh.otAmber),
                            ) {
                                Icon(Icons.Filled.Discount, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.padding(2.dp))
                                Text("Less", maxLines = 1)
                            }
                            Button(
                                onClick = { billingDialogType = TxType.PAYMENT },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("bill_pay_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = mnh.emerald),
                            ) {
                                Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.padding(2.dp))
                                Text("Pay", maxLines = 1)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Patient Ledger History (${patientTxs.size})", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        if (patientTxs.isEmpty()) {
                            Text(
                                text = "No itemized billing entries yet. Use Add Bill, Less, or Pay above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                patientTxs.forEach { tx ->
                                    val txColor = when (tx.txTypeEnum()) {
                                        TxType.CHARGE -> mnh.ipdBlue
                                        TxType.DISCOUNT -> mnh.otAmber
                                        TxType.PAYMENT -> mnh.emerald
                                        TxType.EXPENSE -> mnh.emergencyRed
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = txColor.copy(alpha = 0.10f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${tx.txTypeEnum().label} • ${tx.category}", style = MaterialTheme.typography.labelLarge, color = txColor)
                                                Text(
                                                    text = "${tx.dateKey} ${tx.timeDisplay} • ${tx.paymentModeEnum().label}" +
                                                        if (tx.note.isNotBlank()) " • ${tx.note}" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Text(
                                                text = "₹${PdfAndShareHelper.formatRupees(tx.amount)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = txColor,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // Certificates & PDFs
                    Mnh3DCard(accentColor = mnh.birthViolet) {
                        Text("Generate & Save PDFs (Single Date Folder)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DocumentType.entries.forEach { docType ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedButton(
                                        onClick = { onGeneratePdf(patient, docType, false) },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = mnh.birthViolet, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.padding(4.dp))
                                        Text(docType.title, maxLines = 1)
                                    }
                                    IconButton(onClick = { onGeneratePdf(patient, docType, true) }) {
                                        Icon(Icons.Filled.Share, contentDescription = "Share ${docType.title}", tint = mnh.emerald)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (billingDialogType != null) {
        BillingEntryDialog(
            txType = billingDialogType!!,
            onDismiss = { billingDialogType = null },
            onConfirm = { category, mode, amount, note ->
                onAddBilling(patient, billingDialogType!!, category, mode, amount, note)
                billingDialogType = null
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Patient Record?") },
            text = { Text("Remove ${patient.name} (${patient.uhid}) from active records?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePatient(patient.id)
                    },
                ) {
                    Text("Delete", color = mnh.emergencyRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun FinMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun DispositionBtn(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
    ) {
        Text(label, maxLines = 1)
    }
}

@Composable
private fun BillingEntryDialog(
    txType: TxType,
    onDismiss: () -> Unit,
    onConfirm: (category: String, mode: PaymentMode, amount: Double, note: String) -> Unit,
) {
    val defaultCat = when (txType) {
        TxType.CHARGE -> "OT / Procedure"
        TxType.DISCOUNT -> "Discount / Less"
        TxType.PAYMENT -> "Bill Payment"
        TxType.EXPENSE -> "Expense"
    }
    val presets = when (txType) {
        TxType.CHARGE -> listOf("OPD Fee", "Bed Charge", "OT Charge", "Medicine", "Lab / X-Ray", "Nursing")
        TxType.DISCOUNT -> listOf("Doctor Concession", "Charity Less", "Settlement Less")
        TxType.PAYMENT -> listOf("OPD Payment", "IPD Advance", "Final Settlement", "OT Payment")
        TxType.EXPENSE -> listOf("Staff", "Medicine", "Utility")
    }
    var category by remember { mutableStateOf(defaultCat) }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(PaymentMode.CASH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(txType.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = category == preset,
                            onClick = { category = preset },
                            label = { Text(preset) },
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Particular / Category") },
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
                if (txType == TxType.PAYMENT) {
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
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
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
                        onConfirm(category, mode, amt, note)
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
