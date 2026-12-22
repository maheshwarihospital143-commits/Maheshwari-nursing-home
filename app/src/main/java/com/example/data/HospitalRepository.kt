package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Department
import com.example.model.HospitalSettings
import com.example.model.LedgerTransaction
import com.example.model.PatientRecord
import com.example.model.PatientStatus
import com.example.model.PaymentMode
import com.example.model.TxType
import com.example.util.DateTimeHelper
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class SnapshotSyncMeta(
    val isFromCache: Boolean = false,
    val hasPendingWrites: Boolean = false,
)

data class PatientsWithMeta(
    val patients: List<PatientRecord>,
    val meta: SnapshotSyncMeta,
)

class HospitalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private suspend fun <T> commitOfflineFriendly(
        task: Task<T>,
        isOnline: Boolean,
        operationType: OperationType,
        path: String,
    ) {
        task.addOnFailureListener { error ->
            handleFirestoreError(error, operationType, path)
        }
        if (isOnline) {
            withTimeoutOrNull(2500L) {
                task.await()
            }
        }
    }

    fun observeSettings(userId: String): Flow<HospitalSettings> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val docRef = db.collection("users").document(uid).collection("settings").document("hospital")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(HospitalSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: HospitalSettings.defaultsFor(uid)
                    } else {
                        HospitalSettings.defaultsFor(uid)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDefaultSettings(userId: String, isOnline: Boolean): Result<Unit> {
        val docPath = "users/$userId/settings/hospital"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("settings").document("hospital")
            val existing = withTimeoutOrNull(1800L) { docRef.get().await() }
            if (existing == null || !existing.exists()) {
                val defaults = HospitalSettings.defaultsFor(uid)
                val payload = settingsCreateMap(uid, defaults)
                commitOfflineFriendly(docRef.set(payload), isOnline, OperationType.CREATE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSettings(userId: String, settings: HospitalSettings, isOnline: Boolean): Result<Unit> {
        val docPath = "users/$userId/settings/hospital"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(settings.hospitalName.isNotBlank()) { "Hospital name is required" }
            require(settings.doctorName.isNotBlank()) { "Doctor name is required" }
            require(settings.address.isNotBlank()) { "Address is required" }
            require(settings.phonePrimary.trim().length >= 5) { "Primary phone must be at least 5 digits" }
            require(settings.totalBeds in 1L..100L) { "Total beds must be between 1 and 100" }

            val docRef = db.collection("users").document(uid).collection("settings").document("hospital")
            val snapshot = withTimeoutOrNull(1800L) { docRef.get().await() }
            if (snapshot != null && snapshot.exists()) {
                val updateMap = mapOf(
                    "hospitalName" to settings.hospitalName.trim().take(100),
                    "hospitalSubtitle" to settings.hospitalSubtitle.trim().take(120),
                    "doctorName" to settings.doctorName.trim().take(80),
                    "qualification" to settings.qualification.trim().take(100),
                    "address" to settings.address.trim().take(200),
                    "phonePrimary" to settings.phonePrimary.trim().take(20),
                    "phoneSecondary" to settings.phoneSecondary.trim().take(20),
                    "openingDate" to settings.openingDate.trim().take(40),
                    "totalBeds" to settings.totalBeds.coerceIn(1L, 100L),
                    "defaultOpdFee" to settings.defaultOpdFee.coerceAtLeast(0.0),
                    "defaultBedCharge" to settings.defaultBedCharge.coerceAtLeast(0.0),
                    "uhidPrefix" to settings.uhidPrefix.trim().uppercase().take(12).ifBlank { "MNH" },
                    "darkUnderlineName" to settings.darkUnderlineName,
                    "darkThemeEnabled" to settings.darkThemeEnabled,
                    "autoDailyBackup" to settings.autoDailyBackup,
                    "backupTreeUri" to settings.backupTreeUri.take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                commitOfflineFriendly(docRef.update(updateMap), isOnline, OperationType.UPDATE, docPath)
            } else {
                val payload = settingsCreateMap(uid, settings)
                commitOfflineFriendly(docRef.set(payload), isOnline, OperationType.CREATE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun settingsCreateMap(uid: String, s: HospitalSettings): Map<String, Any> = mapOf(
        "userId" to uid,
        "hospitalName" to s.hospitalName.trim().take(100).ifBlank { "Maheshwari Hospital" },
        "hospitalSubtitle" to s.hospitalSubtitle.trim().take(120),
        "doctorName" to s.doctorName.trim().take(80).ifBlank { "Dr. Sumit Maheshwari" },
        "qualification" to s.qualification.trim().take(100),
        "address" to s.address.trim().take(200).ifBlank { "Maheshwari Nursing Home, Dehgawan - 243638" },
        "phonePrimary" to s.phonePrimary.trim().take(20).ifBlank { "7078475000" },
        "phoneSecondary" to s.phoneSecondary.trim().take(20),
        "openingDate" to s.openingDate.trim().take(40).ifBlank { "15 March 2018" },
        "totalBeds" to s.totalBeds.coerceIn(1L, 100L),
        "defaultOpdFee" to s.defaultOpdFee.coerceAtLeast(0.0),
        "defaultBedCharge" to s.defaultBedCharge.coerceAtLeast(0.0),
        "uhidPrefix" to s.uhidPrefix.trim().uppercase().take(12).ifBlank { "MNH" },
        "darkUnderlineName" to s.darkUnderlineName,
        "darkThemeEnabled" to s.darkThemeEnabled,
        "autoDailyBackup" to s.autoDailyBackup,
        "backupTreeUri" to s.backupTreeUri.take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun observePatients(userId: String): Flow<PatientsWithMeta> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = db.collection("users").document(uid).collection("patients")
        emitAll(
            colRef.snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val list = snapshot.toObjects(
                        PatientRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.admitEpochMs }
                    PatientsWithMeta(
                        patients = list,
                        meta = SnapshotSyncMeta(
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites(),
                        )
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = db.collection("users").document(uid).collection("transactions")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LedgerTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.epochMs }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun registerPatient(
        userId: String,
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
        isOnline: Boolean,
    ): Result<String> {
        val colPath = "users/$userId/patients"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = name.trim().take(100)
            val cleanAge = age.trim().take(20)
            require(cleanName.isNotBlank()) { "Patient name is required" }
            require(cleanAge.isNotBlank()) { "Patient age is required" }
            require(uhid.trim().length in 3..40) { "Valid UHID is required" }

            val nowMs = DateTimeHelper.nowEpochMs()
            val dateKey = DateTimeHelper.dateKey(nowMs)
            val dateTimeDisplay = DateTimeHelper.dateTimeDisplay(nowMs)
            val timeDisplay = DateTimeHelper.timeDisplay(nowMs)

            val patientRef = db.collection("users").document(uid).collection("patients").document()
            val patientId = patientRef.id
            val batch = db.batch()

            val billed = initialCharge.coerceAtLeast(0.0)
            val paid = initialPaid.coerceAtLeast(0.0)

            val patientPayload = mapOf(
                "userId" to uid,
                "uhid" to uhid.trim().take(40),
                "name" to cleanName,
                "age" to cleanAge,
                "gender" to if (gender in listOf("Male", "Female", "Other")) gender else "Male",
                "mobile" to mobile.trim().take(20),
                "guardianName" to guardianName.trim().take(100),
                "address" to address.trim().take(250),
                "department" to department.name,
                "status" to status.name,
                "bedNumber" to bedNumber.coerceIn(0L, 100L),
                "diagnosis" to diagnosis.trim().take(400),
                "prescription" to prescription.trim().take(2000),
                "vitals" to vitals.trim().take(200),
                "clinicalNotes" to clinicalNotes.trim().take(2000),
                "dispositionDetail" to "",
                "admitDateKey" to dateKey,
                "admitTimeDisplay" to dateTimeDisplay,
                "admitEpochMs" to nowMs,
                "dischargeTimeDisplay" to "",
                "totalBilled" to billed,
                "discountAmount" to 0.0,
                "paidAmount" to paid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(patientRef, patientPayload)

            if (billed > 0.0) {
                val chargeRef = db.collection("users").document(uid).collection("transactions").document()
                batch.set(
                    chargeRef,
                    mapOf(
                        "userId" to uid,
                        "patientId" to patientId,
                        "patientUhid" to uhid.trim().take(40),
                        "patientName" to cleanName,
                        "txType" to TxType.CHARGE.name,
                        "category" to initialChargeLabel.trim().take(60).ifBlank { "${department.label} Registration" },
                        "paymentMode" to "N/A",
                        "amount" to billed,
                        "note" to "Initial ${department.label} bill",
                        "dateKey" to dateKey,
                        "timeDisplay" to timeDisplay,
                        "epochMs" to nowMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            if (paid > 0.0) {
                val payRef = db.collection("users").document(uid).collection("transactions").document()
                val modeStr = if (paymentMode == PaymentMode.NA) PaymentMode.CASH.name else paymentMode.name
                batch.set(
                    payRef,
                    mapOf(
                        "userId" to uid,
                        "patientId" to patientId,
                        "patientUhid" to uhid.trim().take(40),
                        "patientName" to cleanName,
                        "txType" to TxType.PAYMENT.name,
                        "category" to "${department.label} Payment",
                        "paymentMode" to modeStr,
                        "amount" to paid,
                        "note" to "Paid on registration",
                        "dateKey" to dateKey,
                        "timeDisplay" to timeDisplay,
                        "epochMs" to nowMs + 1,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            commitOfflineFriendly(batch.commit(), isOnline, OperationType.CREATE, colPath)
            Result.success(patientId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun updatePatientRecord(
        userId: String,
        patient: PatientRecord,
        isOnline: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId/patients/${patient.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(patient.id.isNotBlank()) { "Patient ID missing" }
            require(patient.name.isNotBlank()) { "Patient name is required" }
            require(patient.age.isNotBlank()) { "Patient age is required" }

            val docRef = db.collection("users").document(uid).collection("patients").document(patient.id)
            val updateMap = mapOf(
                "name" to patient.name.trim().take(100),
                "age" to patient.age.trim().take(20),
                "gender" to if (patient.gender in listOf("Male", "Female", "Other")) patient.gender else "Male",
                "mobile" to patient.mobile.trim().take(20),
                "guardianName" to patient.guardianName.trim().take(100),
                "address" to patient.address.trim().take(250),
                "department" to patient.departmentEnum().name,
                "status" to patient.statusEnum().name,
                "bedNumber" to patient.bedNumber.coerceIn(0L, 100L),
                "diagnosis" to patient.diagnosis.trim().take(400),
                "prescription" to patient.prescription.trim().take(2000),
                "vitals" to patient.vitals.trim().take(200),
                "clinicalNotes" to patient.clinicalNotes.trim().take(2000),
                "dispositionDetail" to patient.dispositionDetail.trim().take(500),
                "dischargeTimeDisplay" to patient.dischargeTimeDisplay.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            commitOfflineFriendly(docRef.update(updateMap), isOnline, OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPatientBillingTransaction(
        userId: String,
        patient: PatientRecord,
        txType: TxType,
        category: String,
        paymentMode: PaymentMode,
        amount: Double,
        note: String,
        isOnline: Boolean,
    ): Result<Unit> {
        val txPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(patient.id.isNotBlank()) { "Patient ID missing" }
            require(amount > 0.0) { "Amount must be greater than 0" }
            require(txType != TxType.EXPENSE) { "Use hospital Len-Den for expenses" }

            val nowMs = DateTimeHelper.nowEpochMs()
            val dateKey = DateTimeHelper.dateKey(nowMs)
            val timeDisplay = DateTimeHelper.timeDisplay(nowMs)

            val batch = db.batch()
            val txRef = db.collection("users").document(uid).collection("transactions").document()
            val modeStr = when {
                txType == TxType.PAYMENT && paymentMode == PaymentMode.NA -> PaymentMode.CASH.name
                txType == TxType.PAYMENT -> paymentMode.name
                else -> "N/A"
            }

            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "patientId" to patient.id,
                    "patientUhid" to patient.uhid,
                    "patientName" to patient.name,
                    "txType" to txType.name,
                    "category" to category.trim().take(60).ifBlank { txType.label },
                    "paymentMode" to modeStr,
                    "amount" to amount,
                    "note" to note.trim().take(300),
                    "dateKey" to dateKey,
                    "timeDisplay" to timeDisplay,
                    "epochMs" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            val patientRef = db.collection("users").document(uid).collection("patients").document(patient.id)
            val deltaField = when (txType) {
                TxType.CHARGE -> "totalBilled"
                TxType.DISCOUNT -> "discountAmount"
                TxType.PAYMENT -> "paidAmount"
                TxType.EXPENSE -> "totalBilled"
            }
            batch.update(
                patientRef,
                mapOf(
                    deltaField to FieldValue.increment(amount),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            commitOfflineFriendly(batch.commit(), isOnline, OperationType.WRITE, txPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, txPath)
            Result.failure(e)
        }
    }

    suspend fun addLenDenEntry(
        userId: String,
        txType: TxType,
        category: String,
        paymentMode: PaymentMode,
        amount: Double,
        note: String,
        dateKey: String,
        isOnline: Boolean,
    ): Result<Unit> {
        val txPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(amount > 0.0) { "Amount must be greater than 0" }
            require(category.isNotBlank()) { "Category is required" }

            val nowMs = DateTimeHelper.nowEpochMs()
            val txRef = db.collection("users").document(uid).collection("transactions").document()
            val modeStr = if (paymentMode == PaymentMode.NA) PaymentMode.CASH.name else paymentMode.name

            val payload = mapOf(
                "userId" to uid,
                "patientId" to "",
                "patientUhid" to "",
                "patientName" to "",
                "txType" to txType.name,
                "category" to category.trim().take(60),
                "paymentMode" to modeStr,
                "amount" to amount,
                "note" to note.trim().take(300),
                "dateKey" to dateKey.trim().take(20).ifBlank { DateTimeHelper.dateKey(nowMs) },
                "timeDisplay" to DateTimeHelper.timeDisplay(nowMs),
                "epochMs" to nowMs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            commitOfflineFriendly(txRef.set(payload), isOnline, OperationType.CREATE, txPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, txPath)
            Result.failure(e)
        }
    }

    suspend fun deletePatient(userId: String, patientId: String, isOnline: Boolean): Result<Unit> {
        val docPath = "users/$userId/patients/$patientId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(patientId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("patients").document(patientId)
            commitOfflineFriendly(docRef.delete(), isOnline, OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        @Volatile
        private var configuredDb: FirebaseFirestore? = null

        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            configuredDb?.let { return it }
            synchronized(this) {
                configuredDb?.let { return it }
                val databaseId = context.getString(R.string.firestore_database_id)
                val instance = FirebaseFirestore.getInstance(databaseId)
                try {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(
                            PersistentCacheSettings.newBuilder()
                                .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                                .build()
                        )
                        .build()
                    instance.firestoreSettings = settings
                } catch (_: IllegalStateException) {
                    // Already configured on an earlier instance call
                }
                configuredDb = instance
                return instance
            }
        }
    }
}
