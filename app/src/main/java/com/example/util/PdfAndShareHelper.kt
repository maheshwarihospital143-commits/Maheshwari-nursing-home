package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.model.DocumentType
import com.example.model.HospitalSettings
import com.example.model.LedgerTransaction
import com.example.model.PatientRecord
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.Locale

object PdfAndShareHelper {

    fun generatePatientPdf(
        context: Context,
        settings: HospitalSettings,
        patient: PatientRecord,
        transactions: List<LedgerTransaction>,
        docType: DocumentType,
    ): Result<File> = runCatching {
        val folder = BackupManager.getSingleBackupFolder(context)
        val dateKey = DateTimeHelper.dateKey()
        val safeUhid = patient.uhid.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val fileName = "${dateKey}_${safeUhid}_${docType.fileTag}.pdf"
        val outFile = File(folder, fileName)

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val headerBgPaint = Paint().apply { color = Color.parseColor("#064E3B") }
        val accentPaint = Paint().apply { color = Color.parseColor("#059669") }
        val whiteBoldPaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val whiteSubPaint = Paint().apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 11f
            isAntiAlias = true
        }
        val sectionTitlePaint = Paint().apply {
            color = Color.parseColor("#064E3B")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 11.5f
            isAntiAlias = true
        }
        val underlineNamePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isUnderlineText = true
            isAntiAlias = true
        }
        val boxPaint = Paint().apply {
            color = Color.parseColor("#F0FDF4")
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        // Top Hospital Banner
        canvas.drawRect(0f, 0f, 595f, 112f, headerBgPaint)
        canvas.drawRect(0f, 112f, 595f, 118f, accentPaint)

        // Green + emblem box
        val plusBg = Paint().apply { color = Color.parseColor("#10B981") }
        canvas.drawRoundRect(24f, 20f, 74f, 70f, 12f, 12f, plusBg)
        val plusWhite = Paint().apply { color = Color.WHITE }
        canvas.drawRect(44f, 29f, 54f, 61f, plusWhite)
        canvas.drawRect(33f, 40f, 65f, 50f, plusWhite)

        canvas.drawText(settings.hospitalName.uppercase(Locale.US), 88f, 38f, whiteBoldPaint)
        canvas.drawText(
            "${settings.doctorName}  |  ${settings.qualification}",
            88f,
            56f,
            whiteSubPaint
        )
        canvas.drawText(
            "${settings.address}  •  Est. ${settings.openingDate}",
            88f,
            74f,
            whiteSubPaint
        )
        canvas.drawText(
            "24/7 Emergency Helpline: ${settings.phonePrimary}" +
                if (settings.phoneSecondary.isNotBlank()) " / ${settings.phoneSecondary}" else "",
            88f,
            92f,
            whiteSubPaint
        )

        var y = 146f
        // Document Title Pill
        canvas.drawRoundRect(24f, y - 20f, 571f, y + 10f, 8f, 8f, boxPaint)
        canvas.drawText(docType.title.uppercase(Locale.US), 36f, y, sectionTitlePaint)
        canvas.drawText("Date: ${DateTimeHelper.dateTimeDisplay()}", 380f, y, labelPaint)
        y += 30f

        // Patient Summary Box
        canvas.drawText("UHID:", 24f, y, labelPaint)
        canvas.drawText(patient.uhid, 72f, y, sectionTitlePaint)
        canvas.drawText("Dept/Status:", 280f, y, labelPaint)
        canvas.drawText(
            "${patient.department} / ${patient.statusEnum().label}" +
                if (patient.bedNumber > 0) " (Bed #${patient.bedNumber})" else "",
            360f,
            y,
            bodyPaint
        )
        y += 22f

        canvas.drawText("Patient:", 24f, y, labelPaint)
        canvas.drawText(patient.name, 80f, y, underlineNamePaint)
        y += 20f

        canvas.drawText("Age/Gender:", 24f, y, labelPaint)
        canvas.drawText("${patient.age} / ${patient.gender}", 105f, y, bodyPaint)
        canvas.drawText("Mobile:", 280f, y, labelPaint)
        canvas.drawText(patient.mobile.ifBlank { "-" }, 330f, y, bodyPaint)
        y += 18f

        if (patient.guardianName.isNotBlank()) {
            canvas.drawText("Guardian:", 24f, y, labelPaint)
            canvas.drawText(patient.guardianName, 92f, y, bodyPaint)
            y += 18f
        }
        if (patient.address.isNotBlank()) {
            canvas.drawText("Address:", 24f, y, labelPaint)
            canvas.drawText(patient.address.take(85), 92f, y, bodyPaint)
            y += 18f
        }
        canvas.drawText("Admit Time:", 24f, y, labelPaint)
        canvas.drawText(patient.admitTimeDisplay, 105f, y, bodyPaint)
        if (patient.dischargeTimeDisplay.isNotBlank()) {
            canvas.drawText("Discharge:", 310f, y, labelPaint)
            canvas.drawText(patient.dischargeTimeDisplay, 380f, y, bodyPaint)
        }
        y += 14f
        canvas.drawLine(24f, y, 571f, y, linePaint)
        y += 22f

        fun drawWrapped(title: String, text: String) {
            if (text.isBlank() || y > 720f) return
            canvas.drawText(title, 24f, y, sectionTitlePaint)
            y += 16f
            val words = text.replace("\n", " \n ").split(" ")
            var line = ""
            for (word in words) {
                if (word == "\n") {
                    canvas.drawText(line.trim(), 28f, y, bodyPaint)
                    y += 15f
                    line = ""
                } else if ((line + " " + word).length > 82) {
                    canvas.drawText(line.trim(), 28f, y, bodyPaint)
                    y += 15f
                    line = word
                } else {
                    line = if (line.isEmpty()) word else "$line $word"
                }
                if (y > 730f) break
            }
            if (line.isNotBlank() && y <= 730f) {
                canvas.drawText(line.trim(), 28f, y, bodyPaint)
                y += 18f
            }
            y += 6f
        }

        when (docType) {
            DocumentType.OPD_PRESCRIPTION -> {
                drawWrapped("Vitals", patient.vitals)
                drawWrapped("Diagnosis / Chief Complaint", patient.diagnosis)
                drawWrapped("Rx / Prescription", patient.prescription.ifBlank { "Advised rest & hydration." })
                drawWrapped("Clinical Notes", patient.clinicalNotes)
            }
            DocumentType.ADMIT_SLIP -> {
                drawWrapped("Admission Details", "Admitted to ${patient.department} Ward, Bed #${patient.bedNumber} under ${settings.doctorName}.")
                drawWrapped("Provisional Diagnosis", patient.diagnosis)
                drawWrapped("Vitals on Admission", patient.vitals)
                drawWrapped("Initial Treatment Plan", patient.prescription)
            }
            DocumentType.BILL_RECEIPT -> {
                canvas.drawText("BILLING & PAYMENT STATEMENT", 24f, y, sectionTitlePaint)
                y += 18f
                val patientTxs = transactions.filter { it.patientId == patient.id }
                if (patientTxs.isEmpty()) {
                    canvas.drawText("Consolidated Hospital Charges", 28f, y, bodyPaint)
                    canvas.drawText("Rs. ${formatRupees(patient.totalBilled)}", 450f, y, bodyPaint)
                    y += 18f
                } else {
                    patientTxs.take(14).forEach { tx ->
                        if (y < 650f) {
                            val prefix = when (tx.txType) {
                                "CHARGE" -> "[+]"
                                "DISCOUNT" -> "[-]"
                                else -> "[PAY ${tx.paymentMode}]"
                            }
                            canvas.drawText("${tx.dateKey} $prefix ${tx.category}", 28f, y, bodyPaint)
                            canvas.drawText("Rs. ${formatRupees(tx.amount)}", 460f, y, bodyPaint)
                            y += 16f
                        }
                    }
                }
                y += 8f
                canvas.drawLine(24f, y, 571f, y, linePaint)
                y += 20f
                canvas.drawText("Gross Billed: Rs. ${formatRupees(patient.totalBilled)}", 28f, y, bodyPaint)
                canvas.drawText("Less / Discount: Rs. ${formatRupees(patient.discountAmount)}", 280f, y, bodyPaint)
                y += 18f
                canvas.drawText("Paid Amount: Rs. ${formatRupees(patient.paidAmount)}", 28f, y, sectionTitlePaint)
                canvas.drawText("Balance Due: Rs. ${formatRupees(patient.balanceDue)}", 280f, y, sectionTitlePaint)
                y += 24f
            }
            DocumentType.DISCHARGE_SUMMARY -> {
                drawWrapped("Final Diagnosis", patient.diagnosis)
                drawWrapped("Hospital Course & Clinical Notes", patient.clinicalNotes)
                drawWrapped("Discharge Medication (Rx)", patient.prescription)
                drawWrapped("Follow-up Advice", "Follow up with ${settings.doctorName} after 5 days or earlier in emergency (24/7).")
            }
            DocumentType.MEDICAL_CERTIFICATE -> {
                drawWrapped(
                    "To Whomsoever It May Concern",
                    "This is to certify that ${patient.name} (UHID: ${patient.uhid}, Age/Sex: ${patient.age}/${patient.gender}) was examined and treated at ${settings.hospitalName}, ${settings.address} for ${patient.diagnosis.ifBlank { "medical illness" }}."
                )
                drawWrapped("Clinical Recommendation", patient.clinicalNotes.ifBlank { "Advised medical treatment and rest." })
            }
            DocumentType.FITNESS_CERTIFICATE -> {
                drawWrapped(
                    "Medical Fitness Certification",
                    "This is to certify that I have examined ${patient.name} (UHID: ${patient.uhid}, Age/Sex: ${patient.age}/${patient.gender}). Clinical vitals: ${patient.vitals.ifBlank { "WNL" }}. The patient is now medically FIT to resume normal duties."
                )
            }
            DocumentType.BIRTH_CERTIFICATE -> {
                drawWrapped("Birth Record Notification", "Patient / Mother: ${patient.name} (UHID: ${patient.uhid})")
                drawWrapped("Birth Details", patient.dispositionDetail.ifBlank { patient.clinicalNotes.ifBlank { "Live birth recorded at ${settings.hospitalName} on ${patient.admitTimeDisplay}." } })
            }
            DocumentType.DEATH_CERTIFICATE -> {
                drawWrapped("Death Record Notification", "Deceased: ${patient.name} (UHID: ${patient.uhid}, Age/Sex: ${patient.age}/${patient.gender})")
                drawWrapped("Cause & Time Details", patient.dispositionDetail.ifBlank { patient.clinicalNotes.ifBlank { "Recorded at ${settings.hospitalName}." } })
            }
            DocumentType.LAMA_REFER_SLIP -> {
                drawWrapped("Disposition Status", "Status: ${patient.statusEnum().label}")
                drawWrapped("Reason / Referral Details", patient.dispositionDetail.ifBlank { patient.clinicalNotes.ifBlank { "Patient moved under ${patient.statusEnum().label}." } })
                drawWrapped("Vitals & Treatment Given", "${patient.vitals}\n${patient.prescription}")
            }
        }

        // Billing Box Footer if not already drawn
        if (docType != DocumentType.BILL_RECEIPT && y < 710f) {
            y = maxOf(y + 10f, 660f)
            canvas.drawRoundRect(24f, y - 16f, 571f, y + 18f, 8f, 8f, boxPaint)
            canvas.drawText(
                "Bill: Rs.${formatRupees(patient.totalBilled)} | Less: Rs.${formatRupees(patient.discountAmount)} | Paid: Rs.${formatRupees(patient.paidAmount)} | Due: Rs.${formatRupees(patient.balanceDue)}",
                34f,
                y + 4f,
                labelPaint
            )
        }

        // Signature Footer
        canvas.drawLine(24f, 770f, 571f, 770f, linePaint)
        canvas.drawText("Authorised Signatory: ${settings.doctorName}", 330f, 792f, sectionTitlePaint)
        canvas.drawText("${settings.hospitalName} • Dehgawan (243638)", 24f, 792f, labelPaint)

        pdf.finishPage(page)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()

        if (settings.backupTreeUri.isNotBlank()) {
            BackupManager.copyFileToSafTree(context, settings.backupTreeUri, outFile, "application/pdf")
        }
        outFile
    }

    fun openPdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            sharePdf(context, file)
        }
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF via WhatsApp / Email / Print"))
    }

    fun buildPatientSummaryMessage(settings: HospitalSettings, patient: PatientRecord): String {
        return buildString {
            appendLine("*${settings.hospitalName}* (${settings.doctorName})")
            appendLine("UHID: ${patient.uhid}")
            appendLine("Patient: ${patient.name} (${patient.age}/${patient.gender})")
            appendLine("Dept/Status: ${patient.department} - ${patient.statusEnum().label}" +
                if (patient.bedNumber > 0) " (Bed #${patient.bedNumber})" else "")
            if (patient.diagnosis.isNotBlank()) appendLine("Diagnosis: ${patient.diagnosis}")
            if (patient.prescription.isNotBlank()) appendLine("Rx: ${patient.prescription}")
            appendLine("Total: Rs.${formatRupees(patient.totalBilled)} | Disc: Rs.${formatRupees(patient.discountAmount)} | Paid: Rs.${formatRupees(patient.paidAmount)} | Due: Rs.${formatRupees(patient.balanceDue)}")
            append("24/7 Helpline: ${settings.phonePrimary} / ${settings.phoneSecondary} | ${settings.address}")
        }
    }

    fun sendSms(context: Context, mobile: String, message: String) {
        val cleanPhone = mobile.filter { it.isDigit() || it == '+' }
        val uri = Uri.parse("smsto:$cleanPhone")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No SMS app available", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareViaWhatsApp(context: Context, mobile: String, message: String) {
        val digits = mobile.filter { it.isDigit() }
        val formattedPhone = when {
            digits.length == 10 -> "91$digits"
            digits.length > 10 -> digits
            else -> ""
        }
        val encoded = URLEncoder.encode(message, "UTF-8")
        if (formattedPhone.isNotBlank()) {
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$formattedPhone?text=$encoded"))
            try {
                context.startActivity(waIntent)
                return
            } catch (_: Exception) {
            }
        }
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(fallback, "Share via WhatsApp"))
    }

    fun dialPhone(context: Context, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open dialer", Toast.LENGTH_SHORT).show()
        }
    }

    fun formatRupees(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            String.format(Locale.US, "%.0f", amount)
        } else {
            String.format(Locale.US, "%.2f", amount)
        }
    }
}
