package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.model.Agreement
import com.example.model.AttendanceRecord
import com.example.model.Customer
import com.example.model.Enquiry
import com.example.model.EnquiryStatus
import com.example.model.FinanceCategory
import com.example.model.LocalizedLabels
import com.example.model.MarketingVisit
import com.example.model.PaymentRecord
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NavyTopBar
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.util.ExportUtils

private enum class ReportKind(val title: String) {
    CUSTOMERS("Customers"),
    ATTENDANCE("Attendance"),
    MARKETING_EMP("Visits by Employee"),
    MARKETING_AREA("Visits by Area"),
    SHOP_HISTORY("Shop History"),
    FOLLOW_UPS("Pending Follow-ups"),
    PAYMENTS("Payment Collection"),
    AGREEMENTS("Agreements")
}

@Composable
fun ReportsScreen(
    labels: LocalizedLabels,
    customers: List<Customer>,
    attendance: List<AttendanceRecord>,
    visits: List<MarketingVisit>,
    enquiries: List<Enquiry>,
    payments: List<PaymentRecord>,
    agreements: List<Agreement>,
    onBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var selected by remember { mutableStateOf(ReportKind.MARKETING_EMP) }

    val (headers, rows) = remember(selected, customers, attendance, visits, enquiries, payments, agreements) {
        when (selected) {
            ReportKind.CUSTOMERS -> listOf("Name", "Mobile", "Category", "Vehicle") to
                customers.map { listOf(it.fullName, it.mobile, FinanceCategory.fromRaw(it.category).label, it.vehicleNumber) }

            ReportKind.ATTENDANCE -> listOf("Employee", "Date", "IN", "OUT", "Duration", "Status") to
                attendance.map { listOf(it.employeeName, it.dateKey, it.inTimeText, it.outTimeText, DateUtils.formatWorkingDuration(it.workingMinutes), if (it.lateArrival) "${it.status} (Late)" else it.status) }

            ReportKind.MARKETING_EMP -> {
                val grouped = visits.groupBy { it.employeeName }
                listOf("Employee", "Total Visits", "Today", "Follow-ups", "With Photo") to
                    grouped.map { (emp, list) ->
                        val today = DateUtils.todayKey()
                        listOf(emp, "${list.size}", "${list.count { it.visitDateKey == today }}", "${list.count { it.followUpRequired }}", "${list.count { it.photoBase64.isNotBlank() }}")
                    }
            }

            ReportKind.MARKETING_AREA -> {
                val grouped = visits.groupBy { it.area.trim().ifBlank { "Unspecified" } }
                listOf("Area", "Visits", "Employees", "Follow-ups") to
                    grouped.map { (area, list) ->
                        listOf(area, "${list.size}", "${list.map { it.employeeName }.distinct().size}", "${list.count { it.followUpRequired }}")
                    }
            }

            ReportKind.SHOP_HISTORY -> listOf("Shop", "Area", "Date", "Time", "Employee", "Purpose") to
                visits.map { listOf(it.shopName, it.area, it.visitDateKey, it.visitTimeText, it.employeeName, it.purpose) }

            ReportKind.FOLLOW_UPS -> {
                val vRows = visits.filter { it.followUpRequired }.map {
                    listOf("Visit", it.shopName, it.area, it.followUpDateKey, it.employeeName)
                }
                val eRows = enquiries.filter { it.status == EnquiryStatus.FOLLOW_UP.name || it.status == EnquiryStatus.NEW.name }.map {
                    listOf("Enquiry", it.customerName, it.mobile, it.followUpDateKey, it.assignedToName)
                }
                listOf("Type", "Name", "Info", "Follow-up Date", "Staff") to (vRows + eRows)
            }

            ReportKind.PAYMENTS -> listOf("Receipt", "Customer", "Amount", "Date", "Mode", "Status") to
                payments.map { listOf(it.receiptNo, it.customerName, DateUtils.formatInr(it.amountReceived), it.paymentDateKey, it.paymentMode, it.verificationStatus) }

            ReportKind.AGREEMENTS -> listOf("Customer", "Mobile", "Category", "Date", "Draft", "Prepared By") to
                agreements.map { listOf(it.customerName, it.mobile, FinanceCategory.fromRaw(it.category).label, it.agreementDateKey, it.draftTitle, it.employeeName) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(title = labels.reports, subtitle = "8 Exportable Reports · PDF & Excel CSV", onBack = onBack)

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportKind.entries.forEach { rk ->
                FilterChip(
                    selected = selected == rk,
                    onClick = { selected = rk },
                    label = { Text(rk.title) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyDeep, selectedLabelColor = PureWhite)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val lines = buildList {
                        add(headers.joinToString(" | "))
                        add("-".repeat(70))
                        rows.forEach { add(it.joinToString(" | ")) }
                    }
                    ExportUtils.generateTextDocumentPdf(
                        context,
                        "Report_${selected.name}",
                        selected.title,
                        "Generated ${DateUtils.formatDateKey(DateUtils.todayKey())} · ${rows.size} rows",
                        lines
                    ).onSuccess { ExportUtils.shareFile(context, it, "application/pdf", "Share Report PDF") }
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
                    ExportUtils.generateCsvFile(context, "Report_${selected.name}", headers, rows)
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (rows.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Assessment,
                        title = "No Data For ${selected.title}",
                        subtitle = "Records will populate here automatically as staff use the app."
                    )
                }
            } else {
                items(rows) { row ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(row.firstOrNull().orEmpty(), style = MaterialTheme.typography.titleSmall, color = NavyDeep)
                            headers.drop(1).zip(row.drop(1)).forEach { (h, v) ->
                                if (v.isNotBlank()) {
                                    Text("$h: $v", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
