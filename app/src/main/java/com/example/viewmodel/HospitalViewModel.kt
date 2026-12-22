package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HospitalRepository
import com.example.data.PatientsWithMeta
import com.example.data.SnapshotSyncMeta
import com.example.model.Department
import com.example.model.DocumentType
import com.example.model.HospitalSettings
import com.example.model.LedgerTransaction
import com.example.model.PatientRecord
import com.example.model.PatientStatus
import com.example.model.PaymentMode
import com.example.model.SyncStatus
import com.example.model.TxType
import com.example.model.UiState
import com.example.util.BackupFileEntry
import com.example.util.BackupManager
import com.example.util.DateTimeHelper
import com.example.util.PdfAndShareHelper
import com.example.util.observeNetworkConnectivity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class HospitalViewModel(
    private val repository: HospitalRepository,
    private val currentUserId: String,
    private val appContext: Context,
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _backupFiles = MutableStateFlow<List<BackupFileEntry>>(emptyList())
    val backupFiles: StateFlow<List<BackupFileEntry>> = _backupFiles.asStateFlow()

    private val _currentDateTime = MutableStateFlow(DateTimeHelper.dateTimeDisplay())
    val currentDateTime: StateFlow<String> = _currentDateTime.asStateFlow()

    val isOnline: StateFlow<Boolean> = observeNetworkConnectivity(appContext)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = true,
        )

    val settings: StateFlow<HospitalSettings> = repository.observeSettings(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing settings", firestoreError ?: error)
            emit(HospitalSettings.defaultsFor(currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = HospitalSettings.defaultsFor(currentUserId),
        )

    private val patientsMetaFlow: StateFlow<UiState<PatientsWithMeta>> =
        repository.observePatients(currentUserId)
            .map<PatientsWithMeta, UiState<PatientsWithMeta>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing patients", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load patient records"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val patientsState: StateFlow<UiState<List<PatientRecord>>> = patientsMetaFlow
        .map { state ->
            when (state) {
                is UiState.Loading -> UiState.Loading
                is UiState.Success -> UiState.Success(state.data.patients)
                is UiState.Error -> UiState.Error(state.message)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<LedgerTransaction>, UiState<List<LedgerTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing transactions", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load Len-Den ledger"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val syncStatus: StateFlow<SyncStatus> = combine(isOnline, patientsMetaFlow) { online, metaState ->
        val meta = (metaState as? UiState.Success)?.data?.meta ?: SnapshotSyncMeta()
        SyncStatus(
            isOnline = online,
            isFromCache = meta.isFromCache,
            hasPendingWrites = meta.hasPendingWrites,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SyncStatus(),
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettings(currentUserId, isOnline.value)
        }
        viewModelScope.launch {
            while (true) {
                _currentDateTime.value = DateTimeHelper.dateTimeDisplay()
                delay(30_000L)
            }
        }
        refreshBackupFilesList()
        viewModelScope.launch {
            combine(settings, patientsState, transactionsState) { s, pState, tState ->
                Triple(s, pState, tState)
            }.collect { (s, pState, tState) ->
                if (s.autoDailyBackup && pState is UiState.Success && tState is UiState.Success) {
                    withContext(Dispatchers.IO) {
                        BackupManager.writeDateByDateBackup(
                            context = appContext,
                            dateKey = DateTimeHelper.dateKey(),
                            settings = s,
                            patients = pState.data,
                            transactions = tState.data,
                        )
                    }
                    refreshBackupFilesList()
                }
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun toggleDarkMode() {
        val current = settings.value
        val updated = current.copy(darkThemeEnabled = !current.darkThemeEnabled)
        saveSettings(updated)
    }

    fun saveSettings(updated: HospitalSettings) {
        viewModelScope.launch {
            val res = repository.saveSettings(currentUserId, updated, isOnline.value)
            _toastMessage.value = res.fold(
                onSuccess = { "Settings saved & synced" },
                onFailure = { it.message ?: "Failed to save settings" },
            )
        }
    }

    fun registerPatient(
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
        onCreated: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = repository.registerPatient(
                userId = currentUserId,
                uhid = uhid,
                name = name,
                age = age,
                gender = gender,
                mobile = mobile,
                guardianName = guardianName,
                address = address,
                department = department,
                status = status,
                bedNumber = bedNumber,
                diagnosis = diagnosis,
                prescription = prescription,
                vitals = vitals,
                clinicalNotes = clinicalNotes,
                initialCharge = initialCharge,
                initialChargeLabel = initialChargeLabel,
                initialPaid = initialPaid,
                paymentMode = paymentMode,
                isOnline = isOnline.value,
            )
            res.fold(
                onSuccess = { id ->
                    _toastMessage.value = if (isOnline.value) {
                        "Patient $uhid registered & synced"
                    } else {
                        "Patient $uhid saved offline (auto-sync queued)"
                    }
                    onCreated(id)
                },
                onFailure = {
                    _toastMessage.value = it.message ?: "Failed to register patient"
                },
            )
        }
    }

    fun updatePatient(updated: PatientRecord, successMessage: String = "Patient record updated") {
        viewModelScope.launch {
            val res = repository.updatePatientRecord(currentUserId, updated, isOnline.value)
            _toastMessage.value = res.fold(
                onSuccess = { successMessage },
                onFailure = { it.message ?: "Update failed" },
            )
        }
    }

    fun changePatientDisposition(
        patient: PatientRecord,
        newStatus: PatientStatus,
        newDepartment: Department = patient.departmentEnum(),
        newBedNumber: Long = if (newStatus.occupiesBed()) patient.bedNumber else 0L,
        detail: String = patient.dispositionDetail,
    ) {
        val nowDisplay = if (newStatus in listOf(
                PatientStatus.DISCHARGED,
                PatientStatus.LAMA,
                PatientStatus.REFERRED,
                PatientStatus.DEATH,
            )
        ) {
            DateTimeHelper.dateTimeDisplay()
        } else {
            patient.dischargeTimeDisplay
        }

        val updated = patient.copy(
            status = newStatus.name,
            department = newDepartment.name,
            bedNumber = newBedNumber,
            dispositionDetail = detail,
            dischargeTimeDisplay = nowDisplay,
        )
        updatePatient(updated, "Status updated to ${newStatus.label}")
    }

    fun addPatientBilling(
        patient: PatientRecord,
        txType: TxType,
        category: String,
        paymentMode: PaymentMode,
        amount: Double,
        note: String,
    ) {
        viewModelScope.launch {
            val res = repository.addPatientBillingTransaction(
                userId = currentUserId,
                patient = patient,
                txType = txType,
                category = category,
                paymentMode = paymentMode,
                amount = amount,
                note = note,
                isOnline = isOnline.value,
            )
            _toastMessage.value = res.fold(
                onSuccess = { "${txType.label}: Rs.${PdfAndShareHelper.formatRupees(amount)} saved" },
                onFailure = { it.message ?: "Billing update failed" },
            )
        }
    }

    fun addLenDenEntry(
        txType: TxType,
        category: String,
        paymentMode: PaymentMode,
        amount: Double,
        note: String,
        dateKey: String,
    ) {
        viewModelScope.launch {
            val res = repository.addLenDenEntry(
                userId = currentUserId,
                txType = txType,
                category = category,
                paymentMode = paymentMode,
                amount = amount,
                note = note,
                dateKey = dateKey,
                isOnline = isOnline.value,
            )
            _toastMessage.value = res.fold(
                onSuccess = { "Len-Den entry saved for ${DateTimeHelper.formatDateKeyPretty(dateKey)}" },
                onFailure = { it.message ?: "Failed to save Len-Den entry" },
            )
        }
    }

    fun deletePatient(patientId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.deletePatient(currentUserId, patientId, isOnline.value)
            res.fold(
                onSuccess = {
                    _toastMessage.value = "Patient record removed"
                    onDeleted()
                },
                onFailure = { _toastMessage.value = it.message ?: "Delete failed" },
            )
        }
    }

    fun generatePdfAndOpen(
        context: Context,
        patient: PatientRecord,
        docType: DocumentType,
        shareImmediately: Boolean = false,
    ) {
        viewModelScope.launch {
            val txs = (transactionsState.value as? UiState.Success)?.data ?: emptyList()
            val result = withContext(Dispatchers.IO) {
                PdfAndShareHelper.generatePatientPdf(
                    context = appContext,
                    settings = settings.value,
                    patient = patient,
                    transactions = txs,
                    docType = docType,
                )
            }
            result.fold(
                onSuccess = { file: File ->
                    refreshBackupFilesList()
                    _toastMessage.value = "PDF saved in single backup folder: ${file.name}"
                    if (shareImmediately) {
                        PdfAndShareHelper.sharePdf(context, file)
                    } else {
                        PdfAndShareHelper.openPdf(context, file)
                    }
                },
                onFailure = {
                    _toastMessage.value = "PDF generation error: ${it.message}"
                },
            )
        }
    }

    fun runDateBackupNow(dateKey: String = DateTimeHelper.dateKey()) {
        viewModelScope.launch {
            val patients = (patientsState.value as? UiState.Success)?.data ?: emptyList()
            val txs = (transactionsState.value as? UiState.Success)?.data ?: emptyList()
            val result = withContext(Dispatchers.IO) {
                BackupManager.writeDateByDateBackup(
                    context = appContext,
                    dateKey = dateKey,
                    settings = settings.value,
                    patients = patients,
                    transactions = txs,
                )
            }
            result.fold(
                onSuccess = { files ->
                    refreshBackupFilesList()
                    _toastMessage.value = "Backed up ${files.size} files for $dateKey into single folder"
                },
                onFailure = {
                    _toastMessage.value = "Backup failed: ${it.message}"
                },
            )
        }
    }

    fun refreshBackupFilesList() {
        viewModelScope.launch(Dispatchers.IO) {
            _backupFiles.value = BackupManager.listBackupFiles(appContext)
        }
    }

    private companion object {
        const val TAG = "HospitalVM"
    }
}
