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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import com.example.model.LocalizedLabels
import com.example.model.StaffDirectoryEntry
import com.example.model.UserRole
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

@Composable
fun EmployeeManagementScreen(
    labels: LocalizedLabels,
    staffDirectory: List<StaffDirectoryEntry>,
    onBack: () -> Unit,
    onSaveStaff: (
        staffCode: String,
        fullName: String,
        username: String,
        email: String,
        phone: String,
        role: UserRole,
        designation: String,
        fieldEmployee: Boolean,
        canGenerateAgreement: Boolean,
        canEditOwnVisits: Boolean,
        active: Boolean,
        notes: String,
        existingLinkedUid: String,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteStaff: (inviteKey: String, fullName: String) -> Unit
) {
    BackHandler(onBack = onBack)
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StaffDirectoryEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<StaffDirectoryEntry?>(null) }

    Scaffold(
        topBar = { NavyTopBar(title = labels.employees, subtitle = "Admin 2 (Sir) & 5 Employee Accounts", onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showForm = true },
                containerColor = GoldPrimary,
                contentColor = NavyDeep,
                modifier = Modifier.testTag("add_staff_fab")
            ) {
                Icon(Icons.Default.Add, "Add Staff")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GoldSoft),
                    border = BorderStroke(1.dp, GoldPrimary)
                ) {
                    Text(
                        "Add Admin 2 (Sir) and all 5 Employee accounts using their verified Google email addresses. When they sign in with Google, they automatically receive their assigned role & permissions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NavyDeep,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (staffDirectory.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Groups,
                        title = "No Staff Added Yet",
                        subtitle = "Create Admin 2 (Sir) plus 4 Field Marketing employees and 1 Office employee.",
                        actionLabel = "Add Staff Member",
                        onAction = { editing = null; showForm = true }
                    )
                }
            } else {
                items(staffDirectory, key = { it.id }) { staff ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${staff.fullName} (${staff.staffCode})", style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                                    Text("${staff.username} · ${staff.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row {
                                    IconButton(onClick = { editing = staff; showForm = true }) {
                                        Icon(Icons.Default.Edit, "Edit staff", tint = NavyDeep, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deleteTarget = staff }) {
                                        Icon(Icons.Default.Delete, "Delete staff", tint = StatusDanger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(staff.role, if (staff.isAdminRole) GoldDeep else StatusInfo, if (staff.isAdminRole) GoldSoft else StatusInfoSoft)
                                StatusPill(if (staff.active) "ACTIVE" else "DEACTIVATED", if (staff.active) StatusSuccess else StatusDanger, if (staff.active) StatusSuccessSoft else StatusDangerSoft)
                                if (staff.fieldEmployee) StatusPill("FIELD", NavyDeep, GoldSoft)
                            }
                            Text(
                                "Agreement Access: ${if (staff.canGenerateAgreement) "Yes" else "No"}  ·  Edit Own Visits: ${if (staff.canEditOwnVisits) "Yes" else "No"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        val nextNum = staffDirectory.size + 1
        var staffCode by remember { mutableStateOf(editing?.staffCode ?: "EMP-0$nextNum") }
        var fullName by remember { mutableStateOf(editing?.fullName ?: "") }
        var username by remember { mutableStateOf(editing?.username ?: "") }
        var email by remember { mutableStateOf(editing?.email ?: "") }
        var phone by remember { mutableStateOf(editing?.phone ?: "") }
        var role by remember { mutableStateOf(if (editing != null) UserRole.fromRaw(editing!!.role) else UserRole.EMPLOYEE) }
        var designation by remember { mutableStateOf(editing?.designation ?: "Field Marketing Executive") }
        var fieldEmployee by remember { mutableStateOf(editing?.fieldEmployee ?: true) }
        var canAgreement by remember { mutableStateOf(editing?.canGenerateAgreement ?: false) }
        var canEditVisits by remember { mutableStateOf(editing?.canEditOwnVisits ?: true) }
        var active by remember { mutableStateOf(editing?.active ?: true) }
        var notes by remember { mutableStateOf(editing?.notes ?: "") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editing == null) "Add Staff Account" else "Edit Staff Account", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = staffCode, onValueChange = { staffCode = it.uppercase() }, label = { Text("Staff Code * (e.g., ADM-02, EMP-01)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, readOnly = editing != null, label = { Text("Google Email Address *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (Optional)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text("Designation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UserRole.entries.forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
                        }
                    }
                    ToggleRow("Field Marketing Employee", fieldEmployee) { fieldEmployee = it }
                    ToggleRow("Can Generate Agreements", canAgreement) { canAgreement = it }
                    ToggleRow("Can Edit Own Visits", canEditVisits) { canEditVisits = it }
                    ToggleRow("Account Active", active) { active = it }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                    if (err != null) Text(err!!, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                PrimaryGoldButton("Save Account", onClick = {
                    when {
                        staffCode.isBlank() || fullName.trim().length < 2 -> err = "Enter staff code and full name."
                        username.trim().length < 2 -> err = "Enter username."
                        !email.contains("@") -> err = "Enter valid Google email address."
                        else -> onSaveStaff(
                            staffCode, fullName, username, email, phone, role,
                            designation, fieldEmployee, canAgreement, canEditVisits, active, notes,
                            editing?.linkedUid ?: ""
                        ) { showForm = false }
                    }
                })
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Remove Staff Account?",
            message = "Remove ${target.fullName} from the authorized staff directory?",
            onConfirm = { onDeleteStaff(target.id, target.fullName); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
