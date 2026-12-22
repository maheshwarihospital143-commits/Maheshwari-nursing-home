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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Department
import com.example.model.HospitalSettings
import com.example.model.PatientRecord
import com.example.model.PatientStatus
import com.example.model.PaymentMode
import com.example.ui.components.Mnh3DCard
import com.example.ui.theme.LocalMnhColors
import com.example.util.DateTimeHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientRegistrationScreen(
    settings: HospitalSettings,
    existingPatients: List<PatientRecord>,
    initialDepartment: Department,
    initialBedNumber: Int?,
    onBack: () -> Unit,
    onSubmit: (
        uhid: String,
        name: String,
        age: String,
        gender: String,
        mobile: String,
        guardianName: String,
        address: String,
        department: Department,
        status: PatientStatus,
        bedNumber: Long,
        diagnosis: String,
        prescription: String,
        vitals: String,
        clinicalNotes: String,
        initialCharge: Double,
        initialChargeLabel: String,
        initialPaid: Double,
        paymentMode: PaymentMode,
    ) -> Unit,
) {
    BackHandler(onBack = onBack)

    val mnh = LocalMnhColors.current
    val todayCount = remember(existingPatients) {
        val today = DateTimeHelper.dateKey()
        existingPatients.count { it.admitDateKey == today }
    }
    var uhid by remember {
        mutableStateOf(DateTimeHelper.generateUhid(settings.uhidPrefix, todayCount))
    }
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var mobile by remember { mutableStateOf("") }
    var guardianName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("Dehgawan - 243638") }
    var department by remember { mutableStateOf(initialDepartment) }
    var status by remember {
        mutableStateOf(
            when (initialDepartment) {
                Department.OPD -> PatientStatus.OPD
                Department.IPD -> PatientStatus.ADMITTED
                Department.OT -> PatientStatus.OT
                Department.EMERGENCY -> PatientStatus.EMERGENCY
            }
        )
    }
    var selectedBed by remember { mutableStateOf(initialBedNumber ?: if (initialDepartment == Department.OPD) 0 else 1) }
    var diagnosis by remember { mutableStateOf("") }
    var vitals by remember { mutableStateOf("BP: 120/80, Pulse: 78, SpO2: 98%") }
    var prescription by remember { mutableStateOf("") }
    var clinicalNotes by remember { mutableStateOf("") }
    var initialChargeText by remember {
        mutableStateOf(
            if (initialDepartment == Department.OPD) settings.defaultOpdFee.toInt().toString()
            else settings.defaultBedCharge.toInt().toString()
        )
    }
    var initialPaidText by remember { mutableStateOf("0") }
    var paymentMode by remember { mutableStateOf(PaymentMode.CASH) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val totalBeds = settings.totalBeds.toInt().coerceIn(1, 100)
    val occupiedBeds = remember(existingPatients) {
        existingPatients.filter { it.bedNumber > 0 && it.statusEnum().occupiesBed() }
            .map { it.bedNumber.toInt() }
            .toSet()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New Patient & Auto UHID") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Auto UHID & Date-Time Card
            Mnh3DCard(accentColor = mnh.emerald) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Badge, contentDescription = null, tint = mnh.emerald)
                        Column {
                            Text("Auto-Generated UHID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(uhid, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = mnh.emerald)
                        }
                    }
                    IconButton(
                        onClick = {
                            uhid = DateTimeHelper.generateUhid(settings.uhidPrefix, todayCount)
                        },
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Regenerate UHID", tint = mnh.emerald)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Date & Time: ${DateTimeHelper.dateTimeDisplay()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Department & Bed Selection
            Mnh3DCard(accentColor = mnh.ipdBlue) {
                Text("Department & Status", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Department.entries.forEach { dept ->
                        FilterChip(
                            selected = department == dept,
                            onClick = {
                                department = dept
                                status = when (dept) {
                                    Department.OPD -> PatientStatus.OPD
                                    Department.IPD -> PatientStatus.ADMITTED
                                    Department.OT -> PatientStatus.OT
                                    Department.EMERGENCY -> PatientStatus.EMERGENCY
                                }
                                if (dept == Department.OPD) {
                                    selectedBed = 0
                                    initialChargeText = settings.defaultOpdFee.toInt().toString()
                                } else {
                                    if (selectedBed == 0) {
                                        selectedBed = (1..totalBeds).firstOrNull { it !in occupiedBeds } ?: 1
                                    }
                                    initialChargeText = settings.defaultBedCharge.toInt().toString()
                                }
                            },
                            label = { Text(dept.label) },
                        )
                    }
                }

                if (department != Department.OPD) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Assign Bed (1 to $totalBeds)", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        (1..totalBeds).forEach { bed ->
                            val isBusy = bed in occupiedBeds
                            FilterChip(
                                selected = selectedBed == bed,
                                onClick = { selectedBed = bed },
                                label = {
                                    Text(if (isBusy) "B-$bed (Busy)" else "B-$bed")
                                },
                            )
                        }
                    }
                }
            }

            // Patient Demographics & Contact
            Mnh3DCard {
                Text("Patient Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Patient Full Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("reg_name_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = age,
                        onValueChange = { age = it },
                        label = { Text("Age (e.g. 32Y) *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("reg_age_input"),
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it },
                        label = { Text("Mobile (IPD/OT/OPD)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.3f).testTag("reg_mobile_input"),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Male", "Female", "Other").forEach { g ->
                        FilterChip(
                            selected = gender == g,
                            onClick = { gender = g },
                            label = { Text(g) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = guardianName,
                    onValueChange = { guardianName = it },
                    label = { Text("Father / Spouse / Guardian Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Clinical & Prescription
            Mnh3DCard {
                Text("Clinical & Prescription (Rx)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = vitals,
                    onValueChange = { vitals = it },
                    label = { Text("Vitals (BP, Pulse, Temp, SpO2)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = diagnosis,
                    onValueChange = { diagnosis = it },
                    label = { Text("Chief Complaint / Diagnosis") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = prescription,
                    onValueChange = { prescription = it },
                    label = { Text("Prescription (Medicines & Dosage)") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = clinicalNotes,
                    onValueChange = { clinicalNotes = it },
                    label = { Text("Doctor Notes / OT Plan") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Initial Billing & Payment
            Mnh3DCard(accentColor = mnh.otAmber) {
                Text("Per-Patient Billing & Payment", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = initialChargeText,
                        onValueChange = { initialChargeText = it },
                        label = { Text("Initial Bill (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = initialPaidText,
                        onValueChange = { initialPaidText = it },
                        label = { Text("Paid Now (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Payment Option", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(PaymentMode.CASH, PaymentMode.UPI, PaymentMode.CARD, PaymentMode.BANK).forEach { mode ->
                        FilterChip(
                            selected = paymentMode == mode,
                            onClick = { paymentMode = mode },
                            label = { Text(mode.label) },
                        )
                    }
                }
            }

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = {
                    if (name.isBlank()) {
                        validationError = "Please enter patient full name."
                        return@Button
                    }
                    if (age.isBlank()) {
                        validationError = "Please enter patient age."
                        return@Button
                    }
                    validationError = null
                    onSubmit(
                        uhid.trim(),
                        name.trim(),
                        age.trim(),
                        gender,
                        mobile.trim(),
                        guardianName.trim(),
                        address.trim(),
                        department,
                        status,
                        if (department == Department.OPD) 0L else selectedBed.toLong(),
                        diagnosis.trim(),
                        prescription.trim(),
                        vitals.trim(),
                        clinicalNotes.trim(),
                        initialChargeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        if (department == Department.OPD) "OPD Consultation" else "${department.label} Admission Charge",
                        initialPaidText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        paymentMode,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("register_patient_submit"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Register Patient & Generate UHID", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
