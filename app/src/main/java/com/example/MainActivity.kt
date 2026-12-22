package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.HospitalRepository
import com.example.model.Department
import com.example.model.UiState
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LenDenScreen
import com.example.ui.screens.PatientDetailScreen
import com.example.ui.screens.PatientRegistrationScreen
import com.example.ui.screens.PatientsScreen
import com.example.ui.screens.SettingsAndBackupScreen
import com.example.ui.theme.MnhHospitalTheme
import com.example.viewmodel.HospitalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

private enum class NavTab(val label: String, val icon: ImageVector) {
    DASHBOARD("20-Bed", Icons.Filled.Dashboard),
    PATIENTS("Patients", Icons.Filled.People),
    LENDEN("Len-Den", Icons.Filled.AccountBalanceWallet),
    SETTINGS("Settings", Icons.Filled.Settings),
}

private data class RegistrationArgs(
    val department: Department,
    val bedNumber: Int?,
)

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var preAuthDarkMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        MnhHospitalTheme(darkTheme = preAuthDarkMode) {
            AuthScreen(
                isDarkMode = preAuthDarkMode,
                onToggleDarkMode = { preAuthDarkMode = !preAuthDarkMode },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            )
        }
    } else {
        val uid = user.uid
        key(uid) {
            MainHospitalShell(
                currentUserId = uid,
                userEmail = user.email,
                onSignedOut = { currentUser = null },
            )
        }
    }
}

@Composable
private fun MainHospitalShell(
    currentUserId: String,
    userEmail: String?,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: HospitalViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = HospitalRepository(app)
                HospitalViewModel(repo, currentUserId, app.applicationContext)
            }
        }
    )

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val patientsState by viewModel.patientsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val currentDateTime by viewModel.currentDateTime.collectAsStateWithLifecycle()
    val backupFiles by viewModel.backupFiles.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var registrationArgs by remember { mutableStateOf<RegistrationArgs?>(null) }
    var selectedPatientId by remember { mutableStateOf<String?>(null) }

    val patientsList = (patientsState as? UiState.Success)?.data ?: emptyList()
    val transactionsList = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val selectedPatient = remember(patientsList, selectedPatientId) {
        selectedPatientId?.let { id -> patientsList.firstOrNull { it.id == id } }
    }

    MnhHospitalTheme(darkTheme = settings.darkThemeEnabled) {
        when {
            registrationArgs != null -> {
                PatientRegistrationScreen(
                    settings = settings,
                    existingPatients = patientsList,
                    initialDepartment = registrationArgs!!.department,
                    initialBedNumber = registrationArgs!!.bedNumber,
                    onBack = { registrationArgs = null },
                    onSubmit = { uhid, name, age, gender, mobile, guardian, address, dept, status, bed, dx, rx, vitals, notes, charge, chargeLbl, paid, mode ->
                        viewModel.registerPatient(
                            uhid = uhid,
                            name = name,
                            age = age,
                            gender = gender,
                            mobile = mobile,
                            guardianName = guardian,
                            address = address,
                            department = dept,
                            status = status,
                            bedNumber = bed,
                            diagnosis = dx,
                            prescription = rx,
                            vitals = vitals,
                            clinicalNotes = notes,
                            initialCharge = charge,
                            initialChargeLabel = chargeLbl,
                            initialPaid = paid,
                            paymentMode = mode,
                            onCreated = { newId ->
                                registrationArgs = null
                                selectedPatientId = newId
                            },
                        )
                    },
                )
            }

            selectedPatient != null -> {
                PatientDetailScreen(
                    patient = selectedPatient,
                    settings = settings,
                    allTransactions = transactionsList,
                    onBack = { selectedPatientId = null },
                    onUpdatePatient = { updated -> viewModel.updatePatient(updated) },
                    onChangeDisposition = { p, newStatus, newDept, newBed, detail ->
                        viewModel.changePatientDisposition(p, newStatus, newDept, newBed, detail)
                    },
                    onAddBilling = { p, txType, cat, mode, amt, note ->
                        viewModel.addPatientBilling(p, txType, cat, mode, amt, note)
                    },
                    onGeneratePdf = { p, docType, share ->
                        viewModel.generatePdfAndOpen(context, p, docType, share)
                    },
                    onDeletePatient = { id ->
                        viewModel.deletePatient(id) {
                            selectedPatientId = null
                        }
                    },
                )
            }

            else -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                Spacer(modifier = Modifier.padding(top = 12.dp))
                                NavTab.entries.forEachIndexed { idx, tab ->
                                    NavigationRailItem(
                                        selected = selectedTab == idx,
                                        onClick = { selectedTab = idx },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                    )
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        windowInsets = WindowInsets.navigationBars,
                                    ) {
                                        NavTab.entries.forEachIndexed { idx, tab ->
                                            NavigationBarItem(
                                                selected = selectedTab == idx,
                                                onClick = { selectedTab = idx },
                                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                                label = { Text(tab.label) },
                                            )
                                        }
                                    }
                                }
                            },
                            floatingActionButton = {
                                if (selectedTab == 0 || selectedTab == 1) {
                                    ExtendedFloatingActionButton(
                                        onClick = {
                                            registrationArgs = RegistrationArgs(Department.OPD, null)
                                        },
                                        icon = { Icon(Icons.Filled.Add, contentDescription = "New Patient") },
                                        text = { Text("New UHID") },
                                        modifier = Modifier.testTag("fab_new_patient"),
                                    )
                                }
                            },
                        ) { innerPadding ->
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            ) {
                                when (NavTab.entries[selectedTab]) {
                                    NavTab.DASHBOARD -> DashboardScreen(
                                        settings = settings,
                                        patientsState = patientsState,
                                        transactionsState = transactionsState,
                                        syncStatus = syncStatus,
                                        currentDateTime = currentDateTime,
                                        onToggleDarkMode = { viewModel.toggleDarkMode() },
                                        onNewPatientClick = { dept, bed ->
                                            registrationArgs = RegistrationArgs(dept, bed)
                                        },
                                        onEmergencyClick = {
                                            val totalBeds = settings.totalBeds.toInt().coerceIn(1, 100)
                                            val occupied = patientsList
                                                .filter { it.bedNumber > 0 && it.statusEnum().occupiesBed() }
                                                .map { it.bedNumber.toInt() }
                                                .toSet()
                                            val freeBed = (1..totalBeds).firstOrNull { it !in occupied }
                                            registrationArgs = RegistrationArgs(Department.EMERGENCY, freeBed)
                                        },
                                        onPatientClick = { p -> selectedPatientId = p.id },
                                        onOpenLenDen = { selectedTab = NavTab.LENDEN.ordinal },
                                        onBackupNow = { viewModel.runDateBackupNow() },
                                        onGeneratePdf = { p, docType ->
                                            viewModel.generatePdfAndOpen(context, p, docType, false)
                                        },
                                    )

                                    NavTab.PATIENTS -> PatientsScreen(
                                        settings = settings,
                                        patientsState = patientsState,
                                        onPatientClick = { p -> selectedPatientId = p.id },
                                        onGeneratePdf = { p, docType ->
                                            viewModel.generatePdfAndOpen(context, p, docType, false)
                                        },
                                    )

                                    NavTab.LENDEN -> LenDenScreen(
                                        transactionsState = transactionsState,
                                        onAddLenDen = { txType, cat, mode, amt, note, dateKey ->
                                            viewModel.addLenDenEntry(txType, cat, mode, amt, note, dateKey)
                                        },
                                        onExportDateBackup = { dateKey ->
                                            viewModel.runDateBackupNow(dateKey)
                                        },
                                    )

                                    NavTab.SETTINGS -> SettingsAndBackupScreen(
                                        settings = settings,
                                        backupFiles = backupFiles,
                                        userEmail = userEmail,
                                        onSaveSettings = { updated -> viewModel.saveSettings(updated) },
                                        onRunBackupNow = { viewModel.runDateBackupNow() },
                                        onSignOut = {
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSignOutComplete = onSignedOut,
                                            )
                                        },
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
