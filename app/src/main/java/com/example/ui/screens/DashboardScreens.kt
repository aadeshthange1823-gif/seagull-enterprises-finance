package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.model.Agreement
import com.example.model.AppNotification
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.COMPANY_CONTACT
import com.example.model.COMPANY_NAME
import com.example.model.COMPANY_PUBLIC_NAME
import com.example.model.Customer
import com.example.model.Enquiry
import com.example.model.EnquiryStatus
import com.example.model.LocalizedLabels
import com.example.model.MarketingVisit
import com.example.model.Member
import com.example.model.OrgConfig
import com.example.model.PaymentRecord
import com.example.model.StaffDirectoryEntry
import com.example.ui.components.Base64PhotoImage
import com.example.ui.components.CompanyHeroCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiCard
import com.example.ui.components.NavyTopBar
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.PrimaryNavyButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.state.AppRoute
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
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

@Composable
fun AdminDashboardScreen(
    labels: LocalizedLabels,
    member: Member,
    orgConfig: OrgConfig?,
    customers: List<Customer>,
    enquiries: List<Enquiry>,
    agreements: List<Agreement>,
    payments: List<PaymentRecord>,
    attendance: List<AttendanceRecord>,
    visits: List<MarketingVisit>,
    notifications: List<AppNotification>,
    staffDirectory: List<StaffDirectoryEntry>,
    onNavigate: (AppRoute) -> Unit
) {
    val todayKey = DateUtils.todayKey()
    val monthKey = DateUtils.currentMonthKey()
    val unreadCount = notifications.count { !it.read }

    val todayVisitsAll = remember(visits, todayKey) { visits.filter { it.visitDateKey == todayKey } }
    val monthVisits = remember(visits, monthKey) { visits.filter { it.visitDateKey.startsWith(monthKey) } }
    val todayAttendance = remember(attendance, todayKey) { attendance.filter { it.dateKey == todayKey } }
    val activeInCount = todayAttendance.count { it.status == AttendanceStatus.IN.name }
    val totalCollection = remember(payments) { payments.sumOf { it.amountReceived } }
    val newEnquiriesCount = enquiries.count { it.status == EnquiryStatus.NEW.name }
    val pendingFollowUps = remember(visits, enquiries) {
        visits.count { it.followUpRequired && it.followUpDateKey.isNotBlank() } +
            enquiries.count { it.status == EnquiryStatus.FOLLOW_UP.name }
    }

    var selectedEmpFilter by remember { mutableStateOf("ALL") }
    var selectedAreaFilter by remember { mutableStateOf("ALL") }
    var selectedDateFilter by remember { mutableStateOf(todayKey) }

    val areaOptions = remember(visits) { listOf("ALL") + visits.map { it.area.trim() }.filter { it.isNotBlank() }.distinct().sorted() }
    val fieldEmpNames = remember(staffDirectory, visits) {
        val dirNames = staffDirectory.filter { it.fieldEmployee && it.active }.map { it.fullName }
        val visitNames = visits.map { it.employeeName }
        (dirNames + visitNames).distinct().sorted()
    }
    val filteredVisits = remember(visits, selectedEmpFilter, selectedAreaFilter, selectedDateFilter) {
        visits.filter { v ->
            (selectedDateFilter == "ALL" || v.visitDateKey == selectedDateFilter) &&
                (selectedEmpFilter == "ALL" || v.employeeName == selectedEmpFilter) &&
                (selectedAreaFilter == "ALL" || v.area.equals(selectedAreaFilter, ignoreCase = true))
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(
            title = "Admin Dashboard",
            subtitle = "Welcome, ${member.fullName}",
            actions = {
                IconButton(
                    onClick = { onNavigate(AppRoute.Notifications) },
                    modifier = Modifier.testTag("admin_notifications_button")
                ) {
                    BadgedBox(badge = {
                        if (unreadCount > 0) Badge(containerColor = GoldPrimary, contentColor = NavyDeep) { Text("$unreadCount") }
                    }) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = GoldBright)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                CompanyHeroCard(
                    orgName = orgConfig?.orgName ?: COMPANY_NAME,
                    publicName = orgConfig?.publicName ?: COMPANY_PUBLIC_NAME,
                    contactPhone = orgConfig?.contactPhone ?: COMPANY_CONTACT,
                    subtitleBadge = "ADMIN PANEL · ${member.staffCode}"
                )
            }

            // KPI Summary Grid (2x3)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            label = labels.customers,
                            value = "${customers.size}",
                            icon = Icons.Default.People,
                            accent = NavyDeep,
                            onClick = { onNavigate(AppRoute.Customers) },
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "New Enquiries",
                            value = "$newEnquiriesCount",
                            icon = Icons.Default.QuestionAnswer,
                            accent = StatusInfo,
                            onClick = { onNavigate(AppRoute.Enquiries) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            label = "Agreements",
                            value = "${agreements.size}",
                            icon = Icons.Default.Description,
                            accent = GoldDeep,
                            onClick = { onNavigate(AppRoute.AgreementDraft) },
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Collection (${payments.size})",
                            value = DateUtils.formatInr(totalCollection),
                            icon = Icons.Default.CurrencyRupee,
                            accent = StatusSuccess,
                            onClick = { onNavigate(AppRoute.Payments) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            label = "Today IN / Present",
                            value = "$activeInCount / ${todayAttendance.size}",
                            icon = Icons.Default.AccessTime,
                            accent = StatusWarning,
                            onClick = { onNavigate(AppRoute.Attendance) },
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Follow-ups Pending",
                            value = "$pendingFollowUps",
                            icon = Icons.Default.TrendingUp,
                            accent = StatusDanger,
                            onClick = { onNavigate(AppRoute.Reports) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // KEY SECTION: TODAY'S MARKETING VISITS
            item {
                SectionHeader(
                    title = labels.todaysMarketing,
                    actionLabel = "View All (${visits.size})",
                    onAction = { onNavigate(AppRoute.MarketingVisits) }
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyDeep),
                    border = BorderStroke(1.dp, GoldPrimary)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Today's Total Visits", style = MaterialTheme.typography.bodySmall, color = GoldSoft)
                                Text(
                                    "${todayVisitsAll.size}",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = GoldBright
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("This Month", style = MaterialTheme.typography.bodySmall, color = GoldSoft)
                                Text(
                                    "${monthVisits.size} Visits",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite
                                )
                            }
                        }

                        // Employee-wise visit breakdown for field staff
                        val displayStaff = if (fieldEmpNames.isEmpty()) listOf("No field staff added yet") else fieldEmpNames
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Employee-wise Today / Month",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.78f)
                            )
                            displayStaff.forEach { empName ->
                                val tCount = todayVisitsAll.count { it.employeeName == empName }
                                val mCount = monthVisits.count { it.employeeName == empName }
                                Surface(
                                    color = PureWhite.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(empName, color = PureWhite, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            if (empName == "No field staff added yet") "Add in Employees" else "$tCount today · $mCount month",
                                            color = GoldBright,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Visit Filters (Date / Employee / Area)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedDateFilter == todayKey,
                        onClick = { selectedDateFilter = if (selectedDateFilter == todayKey) "ALL" else todayKey },
                        label = { Text(if (selectedDateFilter == todayKey) "Today" else "All Dates") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyDeep, selectedLabelColor = PureWhite)
                    )
                    fieldEmpNames.forEach { emp ->
                        FilterChip(
                            selected = selectedEmpFilter == emp,
                            onClick = { selectedEmpFilter = if (selectedEmpFilter == emp) "ALL" else emp },
                            label = { Text(emp.substringBefore(" ")) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldSoft, selectedLabelColor = NavyDeep)
                        )
                    }
                    areaOptions.filter { it != "ALL" }.forEach { area ->
                        FilterChip(
                            selected = selectedAreaFilter == area,
                            onClick = { selectedAreaFilter = if (selectedAreaFilter == area) "ALL" else area },
                            label = { Text(area) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StatusInfoSoft, selectedLabelColor = NavyDeep)
                        )
                    }
                }
            }

            if (filteredVisits.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Storefront,
                        title = "No Marketing Visits Found",
                        subtitle = "Field employees can log shop visits with photos from the Marketing module.",
                        actionLabel = labels.addVisit,
                        onAction = { onNavigate(AppRoute.MarketingVisits) }
                    )
                }
            } else {
                items(filteredVisits.take(8), key = { it.id }) { visit ->
                    DashboardVisitCard(visit = visit, onClick = { onNavigate(AppRoute.MarketingVisitDetail(visit.id)) })
                }
            }

            // Today's Employee IN/OUT Attendance Status
            item {
                SectionHeader(
                    title = "Today's Attendance Status",
                    actionLabel = "Manage",
                    onAction = { onNavigate(AppRoute.Attendance) }
                )
            }

            if (todayAttendance.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Badge,
                        title = "No Attendance Marked Yet",
                        subtitle = "Employees & admins can mark IN/OUT with exact server timestamps."
                    )
                }
            } else {
                items(todayAttendance, key = { it.id }) { rec ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.employeeName, style = MaterialTheme.typography.titleSmall, color = NavyDeep)
                                Text(
                                    "IN: ${rec.inTimeText.ifBlank { "--" }}  ·  OUT: ${rec.outTimeText.ifBlank { "--" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val (tc, bc) = when (rec.status) {
                                AttendanceStatus.IN.name -> StatusSuccess to StatusSuccessSoft
                                AttendanceStatus.OUT.name -> NavyDeep to StatusInfoSoft
                                else -> StatusWarning to StatusWarningSoft
                            }
                            StatusPill(
                                if (rec.lateArrival) "${rec.status} · LATE" else rec.status,
                                tc,
                                bc
                            )
                        }
                    }
                }
            }

            // Quick Actions Grid
            item {
                SectionHeader(title = "Office Shortcuts")
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile("Agreement\nDraft", Icons.Default.Description, { onNavigate(AppRoute.AgreementDraft) }, Modifier.weight(1f))
                    QuickActionTile("Payments &\nReceipts", Icons.Default.CurrencyRupee, { onNavigate(AppRoute.Payments) }, Modifier.weight(1f))
                    QuickActionTile("Reports &\nExports", Icons.Default.Assessment, { onNavigate(AppRoute.Reports) }, Modifier.weight(1f))
                    QuickActionTile("Employees\n& Roles", Icons.Default.Groups, { onNavigate(AppRoute.Employees) }, Modifier.weight(1f))
                }
            }

            // Recent Activities
            item {
                SectionHeader(
                    title = "Recent Activities",
                    actionLabel = "All Alerts",
                    onAction = { onNavigate(AppRoute.Notifications) }
                )
            }
            if (notifications.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Notifications,
                        title = "All Caught Up",
                        subtitle = "Attendance, visits, payments, and customer updates will appear here in real time."
                    )
                }
            } else {
                items(notifications.take(5), key = { it.id }) { n ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = if (n.read) PureWhite else GoldSoft.copy(alpha = 0.55f)),
                        border = BorderStroke(1.dp, if (n.read) MaterialTheme.colorScheme.outline else GoldBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, color = NavyDeep)
                                Text(n.eventTimeText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmployeeDashboardScreen(
    labels: LocalizedLabels,
    member: Member,
    orgConfig: OrgConfig?,
    todayAttendance: AttendanceRecord?,
    myVisits: List<MarketingVisit>,
    myEnquiries: List<Enquiry>,
    myPayments: List<PaymentRecord>,
    notifications: List<AppNotification>,
    onMarkIn: () -> Unit,
    onMarkOut: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val todayKey = DateUtils.todayKey()
    val todayVisits = myVisits.filter { it.visitDateKey == todayKey }
    val pendingFollowUps = myVisits.count { it.followUpRequired } + myEnquiries.count { it.status == EnquiryStatus.FOLLOW_UP.name }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(
            title = "Employee Dashboard",
            subtitle = "${member.fullName} · ${member.staffCode}",
            actions = {
                IconButton(onClick = { onNavigate(AppRoute.Notifications) }) {
                    Icon(Icons.Default.Notifications, "Notifications", tint = GoldBright)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                CompanyHeroCard(
                    orgName = orgConfig?.orgName ?: COMPANY_NAME,
                    publicName = orgConfig?.publicName ?: COMPANY_PUBLIC_NAME,
                    contactPhone = orgConfig?.contactPhone ?: COMPANY_CONTACT,
                    subtitleBadge = if (member.fieldEmployee) "FIELD MARKETING" else "OFFICE STAFF"
                )
            }

            // Quick Attendance IN/OUT Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, GoldBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Today's Attendance", style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                                Text(DateUtils.formatDateKey(todayKey), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = todayAttendance?.status ?: "NOT MARKED",
                                textColor = when (todayAttendance?.status) {
                                    AttendanceStatus.IN.name -> StatusSuccess
                                    AttendanceStatus.OUT.name -> StatusInfo
                                    else -> StatusWarning
                                },
                                bgColor = when (todayAttendance?.status) {
                                    AttendanceStatus.IN.name -> StatusSuccessSoft
                                    AttendanceStatus.OUT.name -> StatusInfoSoft
                                    else -> StatusWarningSoft
                                }
                            )
                        }
                        if (todayAttendance != null) {
                            Text(
                                "IN: ${todayAttendance.inTimeText}   ·   OUT: ${todayAttendance.outTimeText.ifBlank { "Active" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PrimaryGoldButton(
                                text = labels.markIn,
                                enabled = todayAttendance == null,
                                onClick = onMarkIn,
                                modifier = Modifier.weight(1f).testTag("emp_quick_in_button")
                            )
                            PrimaryNavyButton(
                                text = labels.markOut,
                                enabled = todayAttendance?.status == AttendanceStatus.IN.name,
                                onClick = onMarkOut,
                                modifier = Modifier.weight(1f).testTag("emp_quick_out_button")
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("My Visits Today", "${todayVisits.size}", Icons.Default.Storefront, GoldDeep, onClick = { onNavigate(AppRoute.MarketingVisits) }, modifier = Modifier.weight(1f))
                    KpiCard("Pending Follow-ups", "$pendingFollowUps", Icons.Default.Assignment, StatusWarning, onClick = { onNavigate(AppRoute.Enquiries) }, modifier = Modifier.weight(1f))
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile("Add Field\nVisit", Icons.Default.AddCircleOutline, { onNavigate(AppRoute.MarketingVisits) }, Modifier.weight(1f))
                    QuickActionTile("New\nEnquiry", Icons.Default.QuestionAnswer, { onNavigate(AppRoute.Enquiries) }, Modifier.weight(1f))
                    QuickActionTile("Record\nPayment", Icons.Default.CurrencyRupee, { onNavigate(AppRoute.Payments) }, Modifier.weight(1f))
                    if (member.canGenerateAgreement) {
                        QuickActionTile("Agreement\nPreview", Icons.Default.Description, { onNavigate(AppRoute.AgreementDraft) }, Modifier.weight(1f))
                    } else {
                        QuickActionTile("My\nAttendance", Icons.Default.AccessTime, { onNavigate(AppRoute.Attendance) }, Modifier.weight(1f))
                    }
                }
            }

            item {
                SectionHeader("My Today's Marketing Visits", "View All", { onNavigate(AppRoute.MarketingVisits) })
            }
            if (todayVisits.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Storefront,
                        title = "No Visits Logged Today",
                        subtitle = "Tap below to record your shop visit and upload a shop-front photo.",
                        actionLabel = labels.addVisit,
                        onAction = { onNavigate(AppRoute.MarketingVisits) }
                    )
                }
            } else {
                items(todayVisits, key = { it.id }) { visit ->
                    DashboardVisitCard(visit, onClick = { onNavigate(AppRoute.MarketingVisitDetail(visit.id)) })
                }
            }

            item {
                Text(
                    "My recorded payments: ${myPayments.size}  ·  Notifications: ${notifications.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
fun DashboardVisitCard(visit: MarketingVisit, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GoldSoft),
                contentAlignment = Alignment.Center
            ) {
                if (visit.photoBase64.isNotBlank()) {
                    Base64PhotoImage(
                        base64 = visit.photoBase64,
                        contentDescription = "${visit.shopName} photo",
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.Storefront, null, tint = GoldDeep, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(visit.shopName, style = MaterialTheme.typography.titleMedium, color = NavyDeep, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, null, tint = GoldDeep, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(visit.area, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Text(
                    "${visit.employeeName} · ${visit.visitTimeText}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusInfo
                )
            }
            if (visit.followUpRequired) {
                StatusPill("Follow-up", StatusWarning, StatusWarningSoft)
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, GoldBorder.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(GoldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = NavyDeep, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = NavyDeep,
                maxLines = 2,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
