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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DocumentType
import com.example.model.HospitalSettings
import com.example.model.PatientRecord
import com.example.model.PatientStatus
import com.example.model.UiState
import com.example.ui.components.Mnh3DCard
import com.example.ui.components.PatientSummaryCard
import com.example.ui.theme.LocalMnhColors
import com.example.util.PdfAndShareHelper

private enum class PatientFilterTab(val label: String) {
    ALL("All"),
    ACTIVE_BEDS("Active Beds"),
    OPD("OPD"),
    IPD("IPD"),
    OT("OT"),
    EMERGENCY("Emergency"),
    DISCHARGED("Discharged"),
    LAMA_REFER("LAMA / Refer"),
    BIRTH_DEATH("Birth / Death"),
}

@Composable
fun PatientsScreen(
    settings: HospitalSettings,
    patientsState: UiState<List<PatientRecord>>,
    onPatientClick: (PatientRecord) -> Unit,
    onGeneratePdf: (PatientRecord, DocumentType) -> Unit,
) {
    val context = LocalContext.current
    val mnh = LocalMnhColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(PatientFilterTab.ALL) }

    val allPatients = (patientsState as? UiState.Success)?.data ?: emptyList()

    val filteredPatients = remember(allPatients, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        allPatients.filter { p ->
            val st = p.statusEnum()
            val matchesFilter = when (selectedFilter) {
                PatientFilterTab.ALL -> true
                PatientFilterTab.ACTIVE_BEDS -> st.occupiesBed()
                PatientFilterTab.OPD -> st == PatientStatus.OPD
                PatientFilterTab.IPD -> st == PatientStatus.ADMITTED
                PatientFilterTab.OT -> st == PatientStatus.OT
                PatientFilterTab.EMERGENCY -> st == PatientStatus.EMERGENCY
                PatientFilterTab.DISCHARGED -> st == PatientStatus.DISCHARGED
                PatientFilterTab.LAMA_REFER -> st == PatientStatus.LAMA || st == PatientStatus.REFERRED
                PatientFilterTab.BIRTH_DEATH -> st == PatientStatus.BIRTH || st == PatientStatus.DEATH
            }
            val matchesSearch = q.isBlank() ||
                p.name.lowercase().contains(q) ||
                p.uhid.lowercase().contains(q) ||
                p.mobile.lowercase().contains(q) ||
                p.diagnosis.lowercase().contains(q) ||
                (p.bedNumber > 0 && "bed ${p.bedNumber}".contains(q))
            matchesFilter && matchesSearch
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Patient Register & UHID Tracker",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search UHID, Name, Mobile, Bed #, Diagnosis...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("patient_search_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PatientFilterTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedFilter == tab,
                        onClick = { selectedFilter = tab },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelLarge) },
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (filteredPatients.isEmpty()) {
                item {
                    Mnh3DCard(accentColor = mnh.emerald) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(Icons.Filled.PersonSearch, contentDescription = null, tint = mnh.emerald)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No matching patients found",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Try clearing filters or register a new patient with the + button.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(filteredPatients, key = { it.id }) { patient ->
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
