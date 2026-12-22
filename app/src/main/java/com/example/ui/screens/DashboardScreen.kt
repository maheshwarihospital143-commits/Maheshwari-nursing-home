package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Department
import com.example.model.DocumentType
import com.example.model.HospitalSettings
import com.example.model.LedgerTransaction
import com.example.model.PatientRecord
import com.example.model.PatientStatus
import com.example.model.SyncStatus
import com.example.model.TxType
import com.example.model.UiState
import com.example.ui.components.BedTile3D
import com.example.ui.components.HospitalHeroBanner
import com.example.ui.components.Mnh3DCard
import com.example.ui.components.PatientSummaryCard
import com.example.ui.theme.LocalMnhColors
import com.example.util.DateTimeHelper
import com.example.util.PdfAndShareHelper

@Composable
fun DashboardScreen(
    settings: HospitalSettings,
    patientsState: UiState<List<PatientRecord>>,
    transactionsState: UiState<List<LedgerTransaction>>,
    syncStatus: SyncStatus,
    currentDateTime: String,
    onToggleDarkMode: () -> Unit,
    onNewPatientClick: (Department, Int?) -> Unit,
    onEmergencyClick: () -> Unit,
    onPatientClick: (PatientRecord) -> Unit,
    onOpenLenDen: () -> Unit,
    onBackupNow: () -> Unit,
    onGeneratePdf: (PatientRecord, DocumentType) -> Unit,
) {
    val context = LocalContext.current
    val mnh = LocalMnhColors.current
    val patients = (patientsState as? UiState.Success)?.data ?: emptyList()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()

    val totalBeds = settings.totalBeds.toInt().coerceIn(1, 100)
    val occupiedMap = patients
        .filter { it.bedNumber > 0 && it.statusEnum().occupiesBed() }
        .associateBy { it.bedNumber.toInt() }

    val occupiedCount = occupiedMap.size
    val availableCount = (totalBeds - occupiedCount).coerceAtLeast(0)
    val opdToday = patients.count { it.admitDateKey == DateTimeHelper.dateKey() && it.departmentEnum() == Department.OPD }
    val otActive = patients.count { it.statusEnum() == PatientStatus.OT }
    val todayKey = DateTimeHelper.dateKey()
    val todayCollection = transactions
        .filter { it.dateKey == todayKey && it.txTypeEnum() == TxType.PAYMENT }
        .sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            HospitalHeroBanner(
                settings = settings,
                syncStatus = syncStatus,
                currentDateTime = currentDateTime,
                isDarkMode = settings.darkThemeEnabled,
                onToggleDarkMode = onToggleDarkMode,
                onCallPhone = { phone -> PdfAndShareHelper.dialPhone(context, phone) },
            )
        }

        // Real-time KPIs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KpiCard3D(
                    title = "Beds Occupied",
                    value = "$occupiedCount / $totalBeds",
                    subtitle = "$availableCount Available",
                    icon = Icons.Filled.Bed,
                    accent = mnh.ipdBlue,
                    modifier = Modifier.weight(1f),
                )
                KpiCard3D(
                    title = "OPD / OT Today",
                    value = "$opdToday / $otActive",
                    subtitle = "24/7 Active",
                    icon = Icons.Filled.MedicalServices,
                    accent = mnh.otAmber,
                    modifier = Modifier.weight(1f),
                )
                KpiCard3D(
                    title = "Today Cash-In",
                    value = "₹${PdfAndShareHelper.formatRupees(todayCollection)}",
                    subtitle = "Date Len-Den",
                    icon = Icons.Filled.CurrencyRupee,
                    accent = mnh.emerald,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Quick Actions Grid (OPD, IPD, OT, Emergency, Len-Den, 24h Backup)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickActionTile(
                        label = "New OPD",
                        icon = Icons.Filled.MedicalServices,
                        accent = mnh.emerald,
                        onClick = { onNewPatientClick(Department.OPD, null) },
                        modifier = Modifier.weight(1f).testTag("quick_new_opd"),
                    )
                    QuickActionTile(
                        label = "IPD Admit",
                        icon = Icons.Filled.AddCircle,
                        accent = mnh.ipdBlue,
                        onClick = { onNewPatientClick(Department.IPD, null) },
                        modifier = Modifier.weight(1f).testTag("quick_new_admit"),
                    )
                    QuickActionTile(
                        label = "OT Case",
                        icon = Icons.Filled.LocalHospital,
                        accent = mnh.otAmber,
                        onClick = { onNewPatientClick(Department.OT, null) },
                        modifier = Modifier.weight(1f).testTag("quick_new_ot"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickActionTile(
                        label = "Emergency",
                        icon = Icons.Filled.Emergency,
                        accent = mnh.emergencyRed,
                        onClick = onEmergencyClick,
                        modifier = Modifier.weight(1f).testTag("quick_emergency"),
                    )
                    QuickActionTile(
                        label = "Len-Den",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        accent = mnh.dischargeTeal,
                        onClick = onOpenLenDen,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        label = "24h Backup",
                        icon = Icons.Filled.Backup,
                        accent = mnh.birthViolet,
                        onClick = onBackupNow,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 20-Bed Real-Time Availability Grid
        item {
            Mnh3DCard(accentColor = mnh.emerald) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Real-Time $totalBeds-Bed Ward & OT Matrix",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Green: Free • Blue: IPD • Amber: OT • Red: Emergency",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = mnh.emerald.copy(alpha = 0.15f),
                    ) {
                        Text(
                            text = "$availableCount Free",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = mnh.emerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = when {
                        maxWidth >= 700.dp -> 5
                        maxWidth >= 480.dp -> 4
                        else -> 2
                    }
                    val rows = (1..totalBeds).chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowBeds ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowBeds.forEach { bedNo ->
                                    val occupant = occupiedMap[bedNo]
                                    BedTile3D(
                                        bedNumber = bedNo,
                                        patient = occupant,
                                        darkUnderline = settings.darkUnderlineName,
                                        onClick = {
                                            if (occupant != null) {
                                                onPatientClick(occupant)
                                            } else {
                                                onNewPatientClick(Department.IPD, bedNo)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(columns - rowBeds.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active / Recent Patient Feed
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Live Patient Queue (${patients.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        when (patientsState) {
            is UiState.Loading -> {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Loading real-time hospital records...")
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Mnh3DCard(accentColor = mnh.emergencyRed) {
                        Text(
                            text = "Sync Notice: ${patientsState.message}",
                            color = mnh.emergencyRed,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (patients.isEmpty()) {
                    item {
                        Mnh3DCard(accentColor = mnh.emerald) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalHospital,
                                    contentDescription = null,
                                    tint = mnh.emerald,
                                    modifier = Modifier.size(40.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No patients registered yet",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Tap any Bed or 'New Admit' to auto-generate a UHID and start tracking.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(patients.take(10), key = { it.id }) { patient ->
                        val summaryMsg = PdfAndShareHelper.buildPatientSummaryMessage(settings, patient)
                        PatientSummaryCard(
                            patient = patient,
                            darkUnderline = settings.darkUnderlineName,
                            onCardClick = { onPatientClick(patient) },
                            onCallClick = { PdfAndShareHelper.dialPhone(context, patient.mobile) },
                            onSmsClick = { PdfAndShareHelper.sendSms(context, patient.mobile, summaryMsg) },
                            onWhatsAppClick = { PdfAndShareHelper.shareViaWhatsApp(context, patient.mobile, summaryMsg) },
                            onPdfClick = { onGeneratePdf(patient, DocumentType.BILL_RECEIPT) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard3D(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Mnh3DCard(
        modifier = modifier,
        accentColor = accent,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(68.dp),
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = accent, maxLines = 1)
        }
    }
}
