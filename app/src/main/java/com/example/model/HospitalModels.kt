package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class Department(val label: String) {
    OPD("OPD"),
    IPD("IPD"),
    OT("OT"),
    EMERGENCY("Emergency"),
}

enum class PatientStatus(val label: String) {
    OPD("OPD"),
    ADMITTED("Admitted (IPD)"),
    OT("In OT"),
    EMERGENCY("Emergency"),
    DISCHARGED("Discharged"),
    LAMA("LAMA"),
    REFERRED("Referred"),
    BIRTH("Birth"),
    DEATH("Death");

    fun occupiesBed(): Boolean = this == ADMITTED || this == OT || this == EMERGENCY
}

enum class TxType(val label: String) {
    CHARGE("Bill Add (+)"),
    DISCOUNT("Less / Disc (-)"),
    PAYMENT("Payment Recv"),
    EXPENSE("Hospital Expense"),
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI / QR"),
    CARD("Card"),
    BANK("Bank"),
    NA("N/A"),
}

enum class DocumentType(val title: String, val fileTag: String) {
    OPD_PRESCRIPTION("OPD & Prescription Slip", "OPD_Rx"),
    ADMIT_SLIP("IPD Admit Card", "Admit_Slip"),
    BILL_RECEIPT("Detailed Bill & Receipt", "Bill_Receipt"),
    DISCHARGE_SUMMARY("Discharge Summary", "Discharge"),
    MEDICAL_CERTIFICATE("Medical Certificate", "Medical_Cert"),
    FITNESS_CERTIFICATE("Fitness Certificate", "Fitness_Cert"),
    BIRTH_CERTIFICATE("Birth Record Certificate", "Birth_Cert"),
    DEATH_CERTIFICATE("Death Record Certificate", "Death_Cert"),
    LAMA_REFER_SLIP("LAMA / Referral Slip", "LAMA_Refer"),
}

@Keep
@IgnoreExtraProperties
data class HospitalSettings(
    @DocumentId val id: String = "hospital",
    val userId: String = "",
    val hospitalName: String = "Maheshwari Hospital",
    val hospitalSubtitle: String = "24/7 Emergency • MNH Nursing Home",
    val doctorName: String = "Dr. Sumit Maheshwari",
    val qualification: String = "MNH Medical & Surgical Centre",
    val address: String = "Maheshwari Nursing Home, Dehgawan - 243638",
    val phonePrimary: String = "7078475000",
    val phoneSecondary: String = "9760080142",
    val openingDate: String = "15 March 2018",
    val totalBeds: Long = 20L,
    val defaultOpdFee: Double = 200.0,
    val defaultBedCharge: Double = 800.0,
    val uhidPrefix: String = "MNH",
    val darkUnderlineName: Boolean = true,
    val darkThemeEnabled: Boolean = false,
    val autoDailyBackup: Boolean = true,
    val backupTreeUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        fun defaultsFor(userId: String): HospitalSettings = HospitalSettings(userId = userId)
    }
}

@Keep
@IgnoreExtraProperties
data class PatientRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uhid: String = "",
    val name: String = "",
    val age: String = "",
    val gender: String = "Male",
    val mobile: String = "",
    val guardianName: String = "",
    val address: String = "",
    val department: String = Department.OPD.name,
    val status: String = PatientStatus.OPD.name,
    val bedNumber: Long = 0L,
    val diagnosis: String = "",
    val prescription: String = "",
    val vitals: String = "",
    val clinicalNotes: String = "",
    val dispositionDetail: String = "",
    val admitDateKey: String = "",
    val admitTimeDisplay: String = "",
    val admitEpochMs: Long = 0L,
    val dischargeTimeDisplay: String = "",
    val totalBilled: Double = 0.0,
    val discountAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val netBill: Double
        get() = (totalBilled - discountAmount).coerceAtLeast(0.0)

    val balanceDue: Double
        get() = (netBill - paidAmount).coerceAtLeast(0.0)

    fun departmentEnum(): Department =
        enumValues<Department>().firstOrNull { it.name == department } ?: Department.OPD

    fun statusEnum(): PatientStatus =
        enumValues<PatientStatus>().firstOrNull { it.name == status } ?: PatientStatus.OPD
}

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientUhid: String = "",
    val patientName: String = "",
    val txType: String = TxType.PAYMENT.name,
    val category: String = "",
    val paymentMode: String = PaymentMode.CASH.name,
    val amount: Double = 0.0,
    val note: String = "",
    val dateKey: String = "",
    val timeDisplay: String = "",
    val epochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun txTypeEnum(): TxType =
        enumValues<TxType>().firstOrNull { it.name == txType } ?: TxType.PAYMENT

    fun paymentModeEnum(): PaymentMode = when (paymentMode) {
        "N/A" -> PaymentMode.NA
        else -> enumValues<PaymentMode>().firstOrNull { it.name == paymentMode } ?: PaymentMode.CASH
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SyncStatus(
    val isOnline: Boolean = true,
    val isFromCache: Boolean = false,
    val hasPendingWrites: Boolean = false,
)
