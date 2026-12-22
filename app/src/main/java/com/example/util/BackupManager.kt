package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import com.example.model.HospitalSettings
import com.example.model.LedgerTransaction
import com.example.model.PatientRecord
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupFileEntry(
    val file: File,
    val name: String,
    val dateLabel: String,
    val sizeKb: Long,
    val lastModifiedMs: Long,
)

object BackupManager {
    private const val FOLDER_NAME = "MNH_Hospital_Backups"

    fun getSingleBackupFolder(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        val folder = File(base, FOLDER_NAME)
        if (!folder.exists()) {
            folder.mkdirs()
        }
        return folder
    }

    fun writeDateByDateBackup(
        context: Context,
        dateKey: String,
        settings: HospitalSettings,
        patients: List<PatientRecord>,
        transactions: List<LedgerTransaction>,
    ): Result<List<File>> = runCatching {
        val folder = getSingleBackupFolder(context)
        val dayTransactions = transactions.filter { it.dateKey == dateKey }
        val dayPatients = patients.filter {
            it.admitDateKey == dateKey || it.statusEnum().occupiesBed()
        }

        // 1. Date-by-date JSON snapshot
        val jsonFile = File(folder, "${dateKey}_MNH_FullBackup.json")
        val rootJson = JSONObject().apply {
            put("backupDate", dateKey)
            put("generatedAt", DateTimeHelper.dateTimeDisplay())
            put("hospital", JSONObject().apply {
                put("hospitalName", settings.hospitalName)
                put("doctorName", settings.doctorName)
                put("address", settings.address)
                put("phonePrimary", settings.phonePrimary)
                put("phoneSecondary", settings.phoneSecondary)
                put("openingDate", settings.openingDate)
                put("totalBeds", settings.totalBeds)
            })
            put("patientsCount", patients.size)
            put("activeOrDayPatients", JSONArray().apply {
                dayPatients.forEach { p ->
                    put(JSONObject().apply {
                        put("uhid", p.uhid)
                        put("name", p.name)
                        put("age", p.age)
                        put("gender", p.gender)
                        put("mobile", p.mobile)
                        put("address", p.address)
                        put("department", p.department)
                        put("status", p.status)
                        put("bedNumber", p.bedNumber)
                        put("diagnosis", p.diagnosis)
                        put("prescription", p.prescription)
                        put("totalBilled", p.totalBilled)
                        put("discountAmount", p.discountAmount)
                        put("paidAmount", p.paidAmount)
                        put("balanceDue", p.balanceDue)
                        put("admitTime", p.admitTimeDisplay)
                    })
                }
            })
            put("dayTransactions", JSONArray().apply {
                dayTransactions.forEach { t ->
                    put(JSONObject().apply {
                        put("dateKey", t.dateKey)
                        put("time", t.timeDisplay)
                        put("txType", t.txType)
                        put("category", t.category)
                        put("paymentMode", t.paymentMode)
                        put("amount", t.amount)
                        put("patientUhid", t.patientUhid)
                        put("patientName", t.patientName)
                        put("note", t.note)
                    })
                }
            })
        }
        jsonFile.writeText(rootJson.toString(2))

        // 2. Date-by-date Len-Den CSV
        val lenDenCsv = File(folder, "${dateKey}_MNH_LenDen.csv")
        val lenDenSb = StringBuilder().apply {
            appendLine("Date,Time,Type,Category,PaymentMode,Amount,UHID,PatientName,Note")
            dayTransactions.forEach { t ->
                appendLine(
                    listOf(
                        t.dateKey,
                        t.timeDisplay,
                        t.txType,
                        csvEscape(t.category),
                        t.paymentMode,
                        String.format(Locale.US, "%.2f", t.amount),
                        t.patientUhid,
                        csvEscape(t.patientName),
                        csvEscape(t.note)
                    ).joinToString(",")
                )
            }
        }
        lenDenCsv.writeText(lenDenSb.toString())

        // 3. Date-by-date Patients Register CSV
        val patientsCsv = File(folder, "${dateKey}_MNH_Patients.csv")
        val patSb = StringBuilder().apply {
            appendLine("UHID,Name,Age,Gender,Mobile,Department,Status,Bed,TotalBilled,Discount,Paid,BalanceDue,AdmitTime,Address,Diagnosis")
            patients.forEach { p ->
                appendLine(
                    listOf(
                        p.uhid,
                        csvEscape(p.name),
                        csvEscape(p.age),
                        p.gender,
                        csvEscape(p.mobile),
                        p.department,
                        p.status,
                        p.bedNumber.toString(),
                        String.format(Locale.US, "%.2f", p.totalBilled),
                        String.format(Locale.US, "%.2f", p.discountAmount),
                        String.format(Locale.US, "%.2f", p.paidAmount),
                        String.format(Locale.US, "%.2f", p.balanceDue),
                        csvEscape(p.admitTimeDisplay),
                        csvEscape(p.address),
                        csvEscape(p.diagnosis)
                    ).joinToString(",")
                )
            }
        }
        patientsCsv.writeText(patSb.toString())

        val createdFiles = listOf(jsonFile, lenDenCsv, patientsCsv)
        if (settings.backupTreeUri.isNotBlank()) {
            createdFiles.forEach { file ->
                val mime = if (file.name.endsWith(".json")) "application/json" else "text/csv"
                copyFileToSafTree(context, settings.backupTreeUri, file, mime)
            }
        }
        createdFiles
    }

    fun copyFileToSafTree(context: Context, treeUriString: String, sourceFile: File, mimeType: String) {
        if (treeUriString.isBlank() || !sourceFile.exists()) return
        try {
            val treeUri = Uri.parse(treeUriString)
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val createdUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentDocUri,
                mimeType,
                sourceFile.name
            ) ?: return
            context.contentResolver.openOutputStream(createdUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
        } catch (_: Exception) {
            // SAF URI may have expired or been revoked; local single folder still holds the file safely.
        }
    }

    fun listBackupFiles(context: Context): List<BackupFileEntry> {
        val folder = getSingleBackupFolder(context)
        val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        return (folder.listFiles()?.toList() ?: emptyList())
            .filter { it.isFile }
            .sortedByDescending { it.lastModified() }
            .map { file ->
                BackupFileEntry(
                    file = file,
                    name = file.name,
                    dateLabel = fmt.format(Date(file.lastModified())),
                    sizeKb = (file.length() / 1024L).coerceAtLeast(1L),
                    lastModifiedMs = file.lastModified(),
                )
            }
    }

    fun shareBackupFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val mime = when {
            file.name.endsWith(".pdf", true) -> "application/pdf"
            file.name.endsWith(".json", true) -> "application/json"
            file.name.endsWith(".csv", true) -> "text/csv"
            else -> "*/*"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\n", " ").replace("\r", " ")
        return "\"${clean.replace("\"", "\"\"")}\""
    }
}
