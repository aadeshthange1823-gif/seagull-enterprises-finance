package com.example.data

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val keyFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val monthFormat get() = SimpleDateFormat("yyyy-MM", Locale.US)
    private val monthTitleFormat get() = SimpleDateFormat("MMMM yyyy", Locale.US)
    private val displayDateFormat get() = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val displayTimeFormat get() = SimpleDateFormat("hh:mm a", Locale.US)
    private val receiptStampFormat get() = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US)

    fun todayKey(): String = keyFormat.format(Date())

    fun currentMonthKey(): String = monthFormat.format(Date())

    fun currentMonthTitle(monthKey: String = currentMonthKey()): String {
        return try {
            val d = monthFormat.parse(monthKey) ?: Date()
            monthTitleFormat.format(d)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun nowTimeText(): String = displayTimeFormat.format(Date())

    fun formatTimestampTime(ts: Timestamp?): String =
        if (ts != null) displayTimeFormat.format(ts.toDate()) else "--:--"

    fun formatTimestampDateTime(ts: Timestamp?): String {
        if (ts == null) return "Syncing..."
        val d = ts.toDate()
        return "${displayDateFormat.format(d)} · ${displayTimeFormat.format(d)}"
    }

    fun formatDateKey(dateKey: String): String {
        return try {
            val d = keyFormat.parse(dateKey) ?: return dateKey
            displayDateFormat.format(d)
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatWorkingDuration(minutes: Long): String {
        if (minutes <= 0L) return "0m"
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun computeWorkingMinutes(inTs: Timestamp?, outDate: Date = Date()): Long {
        if (inTs == null) return 0L
        val diffMs = (outDate.time - inTs.toDate().time).coerceAtLeast(0L)
        return (diffMs / 60_000L).coerceIn(0L, 1440L)
    }

    fun isLateArrival(startHour: Int, startMinute: Int): Boolean {
        val cal = Calendar.getInstance()
        val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val graceEnd = startHour * 60 + startMinute + 15
        return nowMins > graceEnd
    }

    fun generateReceiptNo(countHint: Int): String {
        val suffix = (countHint + 1).toString().padStart(4, '0')
        return "SE-${SimpleDateFormat("yyMM", Locale.US).format(Date())}-$suffix"
    }

    fun generateBackupLabel(): String = "Seagull-Backup-${receiptStampFormat.format(Date())}"

    fun inviteKeyForEmail(email: String): String {
        val clean = email.trim().lowercase(Locale.US)
        return clean
            .replace("@", "_at_")
            .replace(".", "_dot_")
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .take(120)
    }

    fun formatInr(amount: Double): String {
        val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        format.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        return format.format(amount)
    }

    fun daysInMonthUpToToday(monthKey: String): Int {
        return try {
            val today = Calendar.getInstance()
            val currentMk = currentMonthKey()
            if (monthKey == currentMk) {
                today.get(Calendar.DAY_OF_MONTH)
            } else {
                val cal = Calendar.getInstance()
                cal.time = monthFormat.parse(monthKey) ?: Date()
                cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            }
        } catch (_: Exception) {
            1
        }
    }

    fun replaceAgreementPlaceholders(
        template: String,
        customerName: String,
        mobile: String,
        agreementDate: String,
        vehicleNumber: String
    ): String {
        return template
            .replace("{CUSTOMER_NAME}", customerName.trim())
            .replace("{MOBILE}", mobile.trim())
            .replace("{AGREEMENT_DATE}", agreementDate.trim())
            .replace("{VEHICLE_NUMBER}", vehicleNumber.trim().ifBlank { "N/A" })
    }
}
