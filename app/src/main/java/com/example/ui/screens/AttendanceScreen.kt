package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.DateUtils
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.LocalizedLabels
import com.example.model.Member
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.NavyTopBar
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.PrimaryNavyButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerSoft
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoSoft
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessSoft
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningSoft
import com.example.util.ExportUtils

@Composable
fun AttendanceScreen(
    labels: LocalizedLabels,
    member: Member,
    isAdmin: Boolean,
    records: List<AttendanceRecord>,
    onBack: (() -> Unit)? = null,
    onMarkIn: () -> Unit,
    onMarkOut: (AttendanceRecord?) -> Unit,
    onCorrect: (AttendanceRecord, String, String, Long, Boolean, String, () -> Unit) -> Unit,
    onNotify: (String) -> Unit
) {
    if (onBack != null) BackHandler(onBack = onBack)
    val context = LocalContext.current
    val todayKey = DateUtils.todayKey()
    val monthKey = DateUtils.currentMonthKey()
    val myToday = records.firstOrNull { it.employeeUid == member.uid && it.dateKey == todayKey }
    val monthRecords = remember(records, monthKey) { records.filter { it.dateKey.startsWith(monthKey) } }
    val myMonth = monthRecords.filter { it.employeeUid == member.uid }
    val presentDays = myMonth.size
    val elapsedDays = DateUtils.daysInMonthUpToToday(monthKey)
    val absentDays = (elapsedDays - presentDays).coerceAtLeast(0)
    val lateDays = myMonth.count { it.lateArrival }
    val totalMins = myMonth.sumOf { it.workingMinutes }
    var editingRecord by remember { mutableStateOf<AttendanceRecord?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(
            title = labels.attendance,
            subtitle = "${DateUtils.currentMonthTitle(monthKey)} · Server Time · No GPS",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyDeep),
                    border = BorderStroke(1.dp, GoldBorder)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Today · ${DateUtils.formatDateKey(todayKey)}", style = MaterialTheme.typography.bodySmall, color = GoldSoft)
                                Text(
                                    when (myToday?.status) {
                                        AttendanceStatus.IN.name -> "Checked IN (${myToday.inTimeText})"
                                        AttendanceStatus.OUT.name -> "Completed (${DateUtils.formatWorkingDuration(myToday.workingMinutes)})"
                                        AttendanceStatus.CORRECTED.name -> "Corrected by Admin"
                                        else -> "Not Marked Yet"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite
                                )
                            }
                            StatusPill(
                                if (myToday?.lateArrival == true) "LATE" else myToday?.status ?: "PENDING",
                                if (myToday?.lateArrival == true) StatusDanger else GoldDeep,
                                if (myToday?.lateArrival == true) StatusDangerSoft else GoldSoft
                            )
                        }
                        if (myToday != null) {
                            Text(
                                "IN: ${myToday.inTimeText}   ·   OUT: ${myToday.outTimeText.ifBlank { "Active" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.85f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PrimaryGoldButton(
                                text = labels.markIn,
                                icon = Icons.Default.Login,
                                enabled = myToday == null,
                                onClick = onMarkIn,
                                modifier = Modifier.weight(1f).testTag("attendance_in_button")
                            )
                            OutlinedButton(
                                onClick = { onMarkOut(myToday) },
                                enabled = myToday?.status == AttendanceStatus.IN.name,
                                modifier = Modifier.weight(1f).height(50.dp).testTag("attendance_out_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, PureWhite.copy(alpha = if (myToday?.status == AttendanceStatus.IN.name) 0.9f else 0.3f))
                            ) {
                                Icon(Icons.Default.Logout, null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(labels.markOut, color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Monthly Summary Stats
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("My Present", "$presentDays", Icons.Default.AccessTime, StatusSuccess, modifier = Modifier.weight(1f))
                    KpiCard("My Absent", "$absentDays", Icons.Default.AccessTime, StatusDanger, modifier = Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Late Arrivals", "$lateDays", Icons.Default.AccessTime, StatusWarning, modifier = Modifier.weight(1f))
                    KpiCard("Total Duration", DateUtils.formatWorkingDuration(totalMins), Icons.Default.AccessTime, StatusInfo, modifier = Modifier.weight(1f))
                }
            }

            // Export Controls
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val lines = monthRecords.map {
                                "${it.dateKey} | ${it.employeeName} (${it.staffCode}) | IN: ${it.inTimeText} | OUT: ${it.outTimeText} | ${DateUtils.formatWorkingDuration(it.workingMinutes)} | ${it.status}${if (it.lateArrival) " LATE" else ""}"
                            }
                            ExportUtils.generateTextDocumentPdf(
                                context = context,
                                fileBaseName = "Attendance_$monthKey",
                                docTitle = "Monthly Attendance Report",
                                subtitle = DateUtils.currentMonthTitle(monthKey),
                                bodyLines = lines.ifEmpty { listOf("No attendance entries for this month.") }
                            ).onSuccess { ExportUtils.shareFile(context, it, "application/pdf", "Share Attendance PDF") }
                                .onFailure { onNotify(it.message ?: "PDF export failed") }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(labels.exportPdf)
                    }
                    OutlinedButton(
                        onClick = {
                            val headers = listOf("Date", "Employee", "Code", "IN Time", "OUT Time", "Minutes", "Status", "Late", "Correction Note")
                            val rows = monthRecords.map {
                                listOf(it.dateKey, it.employeeName, it.staffCode, it.inTimeText, it.outTimeText, it.workingMinutes.toString(), it.status, if (it.lateArrival) "Yes" else "No", it.correctionNote)
                            }
                            ExportUtils.generateCsvFile(context, "Attendance_$monthKey", headers, rows)
                                .onSuccess { ExportUtils.shareFile(context, it, "text/csv", "Share Excel CSV") }
                                .onFailure { onNotify(it.message ?: "CSV export failed") }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.TableView, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(labels.exportCsv)
                    }
                }
            }

            item {
                SectionHeader(if (isAdmin) "All Staff Records (${monthRecords.size})" else "My Monthly Records (${myMonth.size})")
            }

            if (monthRecords.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.AccessTime,
                        title = "No Attendance Records",
                        subtitle = "Mark IN at the start of the day and OUT when leaving."
                    )
                }
            } else {
                items(monthRecords, key = { it.id }) { rec ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rec.employeeName} · ${DateUtils.formatDateKey(rec.dateKey)}", style = MaterialTheme.typography.titleSmall, color = NavyDeep)
                                Text(
                                    "IN: ${rec.inTimeText.ifBlank { "--" }}  ·  OUT: ${rec.outTimeText.ifBlank { "--" }}  ·  ${DateUtils.formatWorkingDuration(rec.workingMinutes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (rec.correctionNote.isNotBlank()) {
                                    Text("Audit: ${rec.correctionNote}", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(
                                    if (rec.lateArrival) "LATE" else rec.status,
                                    when (rec.status) {
                                        AttendanceStatus.IN.name -> StatusSuccess
                                        AttendanceStatus.OUT.name -> StatusInfo
                                        else -> StatusWarning
                                    },
                                    when (rec.status) {
                                        AttendanceStatus.IN.name -> StatusSuccessSoft
                                        AttendanceStatus.OUT.name -> StatusInfoSoft
                                        else -> StatusWarningSoft
                                    }
                                )
                                if (isAdmin) {
                                    IconButton(onClick = { editingRecord = rec }) {
                                        Icon(Icons.Default.Edit, "Correct attendance", tint = NavyDeep, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingRecord?.let { rec ->
        var inText by remember { mutableStateOf(rec.inTimeText) }
        var outText by remember { mutableStateOf(rec.outTimeText) }
        var mins by remember { mutableStateOf(rec.workingMinutes.toString()) }
        var late by remember { mutableStateOf(rec.lateArrival) }
        var note by remember { mutableStateOf(rec.correctionNote) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingRecord = null },
            title = { Text("Correct Attendance (Audit Logged)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${rec.employeeName} · ${rec.dateKey}", style = MaterialTheme.typography.labelMedium, color = NavyDeep)
                    OutlinedTextField(value = inText, onValueChange = { inText = it }, label = { Text("IN Time Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = outText, onValueChange = { outText = it }, label = { Text("OUT Time Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit) }, label = { Text("Working Minutes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = late, onCheckedChange = { late = it })
                        Text("Late arrival")
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Mandatory Correction Reason *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    if (err != null) Text(err!!, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                PrimaryNavyButton("Apply Correction", onClick = {
                    if (note.trim().length < 3) {
                        err = "Enter a reason for the audit log."
                    } else {
                        onCorrect(rec, inText, outText, mins.toLongOrNull() ?: 0L, late, note) { editingRecord = null }
                    }
                })
            },
            dismissButton = { TextButton(onClick = { editingRecord = null }) { Text("Cancel") } }
        )
    }
}
