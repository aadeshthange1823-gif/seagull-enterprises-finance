package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.model.AppLanguage
import com.example.model.AuditLog
import com.example.model.BackupRecord
import com.example.model.COMPANY_CONTACT
import com.example.model.COMPANY_NAME
import com.example.model.COMPANY_PUBLIC_NAME
import com.example.model.LocalizedLabels
import com.example.model.Member
import com.example.model.OrgConfig
import com.example.ui.components.CompanyHeroCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NavyTopBar
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.PrimaryNavyButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.state.AppRoute
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoSoft
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessSoft
import com.example.util.ExportUtils

@Composable
fun BackupAndAuditScreen(
    labels: LocalizedLabels,
    backups: List<BackupRecord>,
    auditLogs: List<AuditLog>,
    onBack: () -> Unit,
    onExportBackup: (onReady: (String, String) -> Unit) -> Unit,
    onRestoreBackup: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) pendingRestoreJson = text else onNotify("Selected file is empty.")
            } catch (e: Exception) {
                onNotify("Failed to read backup file: ${e.message}")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(title = labels.backup, subtitle = "Admin-only Cloud Snapshots & Audit Trail", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Secure Database Backup & Restore", style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                        Text(
                            "Export all cloud collections (customers, drafts, agreements, attendance, visits, enquiries, payments, staff) into a JSON backup file, or restore a saved snapshot.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PrimaryGoldButton(
                                text = "Export JSON",
                                icon = Icons.Default.CloudDownload,
                                onClick = {
                                    onExportBackup { label, json ->
                                        ExportUtils.generateJsonFile(context, label, json)
                                            .onSuccess { ExportUtils.shareFile(context, it, "application/json", "Save / Share Backup") }
                                            .onFailure { onNotify(it.message ?: "Export failed") }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            PrimaryNavyButton(
                                text = "Restore JSON",
                                icon = Icons.Default.CloudUpload,
                                onClick = { openJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item { SectionHeader("Backup History (${backups.size})") }
            if (backups.isEmpty()) {
                item { EmptyStateCard(Icons.Default.Backup, "No Backups Exported Yet", "Tap Export JSON to create your first verified backup snapshot.") }
            } else {
                items(backups.take(8), key = { it.id }) { b ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.backupLabel, style = MaterialTheme.typography.titleSmall, color = NavyDeep)
                                Text("${b.recordCount} records · By ${b.actorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(b.action, if (b.action == "EXPORT") StatusSuccess else StatusInfo, if (b.action == "EXPORT") StatusSuccessSoft else StatusInfoSoft)
                        }
                    }
                }
            }

            item { SectionHeader("Immutable Audit Logs (${auditLogs.size})") }
            if (auditLogs.isEmpty()) {
                item { EmptyStateCard(Icons.Default.History, "No Audit Events", "Edits, approvals, agreements, and corrections are permanently logged here.") }
            } else {
                items(auditLogs.take(30), key = { it.id }) { log ->
                    Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatusPill(log.action, GoldDeep, GoldSoft)
                                Text(DateUtils.formatTimestampDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(log.summary, style = MaterialTheme.typography.bodySmall, color = NavyDeep)
                            Text("${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    pendingRestoreJson?.let { json ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("Confirm Restore?") },
            text = { Text("This will restore customer profiles and agreement drafts from the selected JSON backup file into your cloud database.") },
            confirmButton = {
                PrimaryGoldButton("Restore Now", onClick = {
                    onRestoreBackup(json)
                    pendingRestoreJson = null
                })
            },
            dismissButton = { TextButton(onClick = { pendingRestoreJson = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SettingsScreen(
    labels: LocalizedLabels,
    member: Member,
    orgConfig: OrgConfig?,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onUpdateOrg: (String, String, String, Int, Int) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var orgName by remember(orgConfig?.orgName) { mutableStateOf(orgConfig?.orgName ?: COMPANY_NAME) }
    var publicName by remember(orgConfig?.publicName) { mutableStateOf(orgConfig?.publicName ?: COMPANY_PUBLIC_NAME) }
    var contact by remember(orgConfig?.contactPhone) { mutableStateOf(orgConfig?.contactPhone ?: COMPANY_CONTACT) }
    var startHour by remember(orgConfig?.officeStartHour) { mutableStateOf((orgConfig?.officeStartHour ?: 10L).toString()) }
    var startMin by remember(orgConfig?.officeStartMinute) { mutableStateOf((orgConfig?.officeStartMinute ?: 0L).toString()) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(title = labels.settings, subtitle = member.fullName, onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CompanyHeroCard(orgName, publicName, contact, subtitleBadge = "${member.role} · ${member.staffCode}")

            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Display Language (English / मराठी)", style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(selected = language == lang, onClick = { onLanguageChange(lang) }, label = { Text(lang.label) })
                        }
                    }
                }
            }

            if (member.isAdminRole) {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PureWhite), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Company Profile & Office Timings", style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                        OutlinedTextField(value = orgName, onValueChange = { orgName = it }, label = { Text("Company Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = publicName, onValueChange = { publicName = it }, label = { Text("Public Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact Phone") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = startHour, onValueChange = { startHour = it.filter(Char::isDigit).take(2) }, label = { Text("Start Hr") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = startMin, onValueChange = { startMin = it.filter(Char::isDigit).take(2) }, label = { Text("Start Min") }, modifier = Modifier.weight(1f))
                        }
                        PrimaryGoldButton("Save Company Details", onClick = {
                            onUpdateOrg(orgName, publicName, contact, startHour.toIntOrNull() ?: 10, startMin.toIntOrNull() ?: 0)
                        }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = GoldSoft), border = BorderStroke(1.dp, GoldDeep.copy(alpha = 0.4f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Account & Security Note", style = MaterialTheme.typography.titleSmall, color = NavyDeep)
                    Text(
                        "Signed in via Google Sign-In (${member.email}). Cloud Firestore Enterprise syncs all authorized records in real time. For username/password login, external Cloud Storage buckets, or push FCM alerts, configure those manually in Firebase Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NavyDeep
                    )
                }
            }

            OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.Logout, null, tint = StatusDanger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(labels.signOut, color = StatusDanger)
            }
        }
    }
}

@Composable
fun MoreHubScreen(
    labels: LocalizedLabels,
    isAdmin: Boolean,
    member: Member,
    unreadAlerts: Int,
    onNavigate: (AppRoute) -> Unit
) {
    val items = buildList {
        add(HubMenuItem(labels.enquiries, "Track leads & follow-ups", Icons.Default.QuestionAnswer, AppRoute.Enquiries))
        add(HubMenuItem(labels.agreements, "Master draft, preview & PDF", Icons.Default.Description, AppRoute.AgreementDraft))
        add(HubMenuItem(labels.payments, "Entries, verify & receipts", Icons.Default.CurrencyRupee, AppRoute.Payments))
        add(HubMenuItem(labels.reports, "8 reports · PDF & Excel CSV", Icons.Default.Assessment, AppRoute.Reports))
        add(HubMenuItem("${labels.notifications}${if (unreadAlerts > 0) " ($unreadAlerts)" else ""}", "Activity & follow-up alerts", Icons.Default.Notifications, AppRoute.Notifications))
        if (isAdmin) {
            add(HubMenuItem(labels.employees, "Admin 2 & 5 employee roles", Icons.Default.Groups, AppRoute.Employees))
            add(HubMenuItem(labels.backup, "JSON snapshot & audit logs", Icons.Default.Backup, AppRoute.Backup))
        }
        add(HubMenuItem(labels.settings, "Company, language & sign out", Icons.Default.Settings, AppRoute.Settings))
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(title = labels.more, subtitle = "${member.fullName} · ${member.role}")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigate(item.route) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(item.icon, null, tint = NavyDeep, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private data class HubMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: AppRoute
)
