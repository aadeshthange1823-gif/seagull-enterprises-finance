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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.model.Enquiry
import com.example.model.EnquiryStatus
import com.example.model.FinanceCategory
import com.example.model.LocalizedLabels
import com.example.model.Member
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NavyTopBar
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.StatusPill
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
fun EnquiryScreen(
    labels: LocalizedLabels,
    isAdmin: Boolean,
    enquiries: List<Enquiry>,
    members: List<Member>,
    onBack: () -> Unit,
    onAddEnquiry: (
        customerName: String,
        mobile: String,
        category: FinanceCategory,
        followUpDateKey: String,
        notes: String,
        assignedToUid: String,
        assignedToName: String,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateStatus: (Enquiry, EnquiryStatus, String, String) -> Unit,
    onConvertToCustomer: (Enquiry) -> Unit,
    onDelete: (Enquiry) -> Unit
) {
    BackHandler(onBack = onBack)
    var showForm by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf<EnquiryStatus?>(null) }
    var deleteTarget by remember { mutableStateOf<Enquiry?>(null) }

    val filtered = remember(enquiries, statusFilter) {
        if (statusFilter == null) enquiries else enquiries.filter { it.status == statusFilter!!.name }
    }

    Scaffold(
        topBar = { NavyTopBar(title = labels.enquiries, subtitle = "${enquiries.size} total leads", onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showForm = true },
                containerColor = GoldPrimary,
                contentColor = NavyDeep,
                modifier = Modifier.testTag("add_enquiry_fab")
            ) {
                Icon(Icons.Default.Add, "New Enquiry")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).background(MaterialTheme.colorScheme.background)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All (${enquiries.size})") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyDeep, selectedLabelColor = PureWhite)
                )
                EnquiryStatus.entries.forEach { st ->
                    val cnt = enquiries.count { it.status == st.name }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text("${st.label} ($cnt)") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldSoft, selectedLabelColor = NavyDeep)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.QuestionAnswer,
                            title = "No Enquiries Found",
                            subtitle = "Track new leads, assign staff, and schedule follow-up dates.",
                            actionLabel = labels.addEnquiry,
                            onAction = { showForm = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { enq ->
                        val st = EnquiryStatus.fromRaw(enq.status)
                        val (tc, bc) = when (st) {
                            EnquiryStatus.NEW -> StatusInfo to StatusInfoSoft
                            EnquiryStatus.FOLLOW_UP -> StatusWarning to StatusWarningSoft
                            EnquiryStatus.CONVERTED -> StatusSuccess to StatusSuccessSoft
                            EnquiryStatus.NOT_INTERESTED -> StatusDanger to StatusDangerSoft
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(enq.customerName, style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                                        Text("${enq.mobile} · ${FinanceCategory.fromRaw(enq.serviceCategory).label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(st.label, tc, bc)
                                }
                                Text(
                                    "Enquiry: ${DateUtils.formatDateKey(enq.enquiryDateKey)}  ·  Follow-up: ${enq.followUpDateKey.ifBlank { "TBD" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldDeep
                                )
                                if (enq.assignedToName.isNotBlank()) {
                                    Text("Assigned to: ${enq.assignedToName}", style = MaterialTheme.typography.bodySmall, color = NavyDeep)
                                }
                                if (enq.notes.isNotBlank()) {
                                    Text(enq.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EnquiryStatus.entries.forEach { target ->
                                        FilterChip(
                                            selected = st == target,
                                            onClick = { onUpdateStatus(enq, target, enq.notes, enq.followUpDateKey) },
                                            label = { Text(target.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                    if (st != EnquiryStatus.CONVERTED) {
                                        OutlinedButton(onClick = { onConvertToCustomer(enq) }) {
                                            Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text("Convert")
                                        }
                                    }
                                    if (isAdmin) {
                                        IconButton(onClick = { deleteTarget = enq }) {
                                            Icon(Icons.Default.Delete, "Delete enquiry", tint = StatusDanger, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        var name by remember { mutableStateOf("") }
        var mobile by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(FinanceCategory.VEHICLE_MORTGAGE) }
        var followUp by remember { mutableStateOf(DateUtils.todayKey()) }
        var notes by remember { mutableStateOf("") }
        var assignedMember by remember { mutableStateOf(members.firstOrNull()) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text("New Customer Enquiry", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile Number *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    Text("Service Required", style = MaterialTheme.typography.labelMedium, color = NavyDeep)
                    FinanceCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) }, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(value = followUp, onValueChange = { followUp = it }, label = { Text("Follow-up Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (members.isNotEmpty()) {
                        Text("Assign To", style = MaterialTheme.typography.labelMedium, color = NavyDeep)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            members.forEach { m ->
                                FilterChip(selected = assignedMember?.uid == m.uid, onClick = { assignedMember = m }, label = { Text(m.fullName.substringBefore(" ")) })
                            }
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    if (err != null) Text(err!!, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                PrimaryGoldButton("Submit Enquiry", onClick = {
                    when {
                        name.trim().length < 2 -> err = "Enter customer name."
                        mobile.trim().length < 6 -> err = "Enter valid mobile number."
                        else -> onAddEnquiry(name, mobile, category, followUp, notes, assignedMember?.uid ?: "", assignedMember?.fullName ?: "") {
                            showForm = false
                        }
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Enquiry?",
            message = "Delete enquiry for ${target.customerName}?",
            onConfirm = { onDelete(target); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}
