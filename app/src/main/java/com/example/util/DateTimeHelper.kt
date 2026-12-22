package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTimeHelper {
    private val dateKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val dateTimeDisplayFmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
    private val timeDisplayFmt = SimpleDateFormat("hh:mm a", Locale.US)
    private val dateDisplayFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val uhidDateFmt = SimpleDateFormat("yyMMdd", Locale.US)

    fun nowEpochMs(): Long = System.currentTimeMillis()

    fun dateKey(epochMs: Long = nowEpochMs()): String = dateKeyFmt.format(Date(epochMs))

    fun dateTimeDisplay(epochMs: Long = nowEpochMs()): String = dateTimeDisplayFmt.format(Date(epochMs))

    fun timeDisplay(epochMs: Long = nowEpochMs()): String = timeDisplayFmt.format(Date(epochMs))

    fun dateDisplay(epochMs: Long = nowEpochMs()): String = dateDisplayFmt.format(Date(epochMs))

    fun formatDateKeyPretty(key: String): String {
        return try {
            val parsed = dateKeyFmt.parse(key) ?: return key
            dateDisplayFmt.format(parsed)
        } catch (_: Exception) {
            key
        }
    }

    fun shiftDateKey(key: String, daysDelta: Int): String {
        return try {
            val parsed = dateKeyFmt.parse(key) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = parsed
                add(Calendar.DAY_OF_MONTH, daysDelta)
            }
            dateKeyFmt.format(cal.time)
        } catch (_: Exception) {
            dateKey()
        }
    }

    fun generateUhid(prefix: String, existingPatientsCountToday: Int, epochMs: Long = nowEpochMs()): String {
        val cleanPrefix = prefix.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "").ifBlank { "MNH" }
        val dayStamp = uhidDateFmt.format(Date(epochMs))
        val seq = (existingPatientsCountToday + 1).toString().padStart(3, '0')
        val suffix = ((epochMs / 1000L) % 100L).toString().padStart(2, '0')
        return "$cleanPrefix-$dayStamp-$seq$suffix"
    }
}
