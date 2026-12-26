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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.model.Agreement
import com.example.model.AgreementDraft
import com.example.model.Customer
import com.example.model.DraftPreviewPayload
import com.example.model.FinanceCategory
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NavyTopBar
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.PrimaryNavyButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoSoft
import com.example.util.ExportUtils

private val PLACEHOLDERS = listOf(
    "{CUSTOMER_NAME}",
    "{MOBILE}",
    "{AGREEMENT_DATE}",
    "{VEHICLE_NUMBER}"
)

@Composable
fun AgreementDraftScreen(
    isAdmin: Boolean,
    canGenerateAgreement: Boolean,
    drafts: List<AgreementDraft>,
    customers: List<Customer>,
    agreements: List<Agreement>,
    onBack: () -> Unit,
    onSaveDraft: (draftId: String?, title: String, category: String, bodyText: String) -> Unit,
    onOpenPreview: (DraftPreviewPayload) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(if (isAdmin) 0 else 1) }
    var selectedDraftId by remember { mutableStateOf(drafts.firstOrNull()?.id) }
    val activeDraft = drafts.firstOrNull { it.id == selectedDraftId } ?: drafts.firstOrNull()

    // Master Draft Editor State (Admin only)
    var draftTitle by remember(activeDraft?.id) { mutableStateOf(activeDraft?.title ?: "") }
    var draftCategory by remember(activeDraft?.id) { mutableStateOf(activeDraft?.category ?: "ALL") }
    var draftBody by remember(activeDraft?.id) { mutableStateOf(activeDraft?.bodyText ?: "") }

    // Generator State
    var selectedCustomerId by remember { mutableStateOf(customers.firstOrNull()?.id ?: "") }
    val pickedCustomer = customers.firstOrNull { it.id == selectedCustomerId }
    var genName by remember(selectedCustomerId) { mutableStateOf(pickedCustomer?.fullName ?: "") }
    var genMobile by remember(selectedCustomerId) { mutableStateOf(pickedCustomer?.mobile ?: "") }
    var genVehicle by remember(selectedCustomerId) { mutableStateOf(pickedCustomer?.vehicleNumber ?: "") }
    var genDate by remember { mutableStateOf(DateUtils.todayKey()) }
    var genCategory by remember(selectedCustomerId) {
        mutableStateOf(if (pickedCustomer != null) FinanceCategory.fromRaw(pickedCustomer.category) else FinanceCategory.PRIVATE_FINANCE)
    }
    var formError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(title = "Agreement Draft", subtitle = "No automatic interest or EMI clauses added", onBack = onBack)

        TabRow(selectedTabIndex = selectedTab, containerColor = PureWhite, contentColor = NavyDeep) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Master Draft") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Generate") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Saved (${agreements.size})") })
        }

        when (selectedTab) {
            0 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (drafts.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            drafts.forEach { d ->
                                FilterChip(
                                    selected = activeDraft?.id == d.id,
                                    onClick = { selectedDraftId = d.id },
                                    label = { Text(d.title) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyDeep, selectedLabelColor = PureWhite)
                                )
                            }
                            if (isAdmin) {
                                FilterChip(
                                    selected = selectedDraftId == null && drafts.isNotEmpty(),
                                    onClick = { selectedDraftId = null; draftTitle = ""; draftBody = ""; draftCategory = "ALL" },
                                    label = { Text("+ New Draft") }
                                )
                            }
                        }
                    }

                    if (!isAdmin) {
                        StatusPill("View Only · Only Admins can edit master agreement terms", StatusInfo, StatusInfoSoft)
                    }

                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { if (isAdmin) draftTitle = it },
                        readOnly = !isAdmin,
                        label = { Text("Draft Title (e.g., Vehicle Mortgage Agreement)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("draft_title_input")
                    )

                    Text("Placeholder Tokens (Tap to insert — exact terms preserved)", style = MaterialTheme.typography.labelMedium, color = NavyDeep)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PLACEHOLDERS.forEach { token ->
                            AssistChip(
                                onClick = { if (isAdmin) draftBody = if (draftBody.isBlank()) token else "$draftBody $token" },
                                label = { Text(token, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draftBody,
                        onValueChange = { if (isAdmin) draftBody = it },
                        readOnly = !isAdmin,
                        label = { Text("Paste or type your exact agreement draft here...") },
                        minLines = 12,
                        modifier = Modifier.fillMaxWidth().testTag("draft_body_input")
                    )

                    if (isAdmin) {
                        PrimaryGoldButton(
                            text = "Save Master Draft",
                            icon = Icons.Default.Save,
                            onClick = {
                                if (draftTitle.trim().length < 2 || draftBody.isBlank()) {
                                    onNotify("Enter both draft title and agreement text.")
                                } else {
                                    onSaveDraft(selectedDraftId, draftTitle, draftCategory, draftBody)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_draft_button")
                        )
                    }
                }
            }

            1 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!canGenerateAgreement) {
                        EmptyStateCard(
                            icon = Icons.Default.Description,
                            title = "Admin Permission Required",
                            subtitle = "Ask Owner or Admin 2 (Sir) to enable agreement generation for your account."
                        )
                    } else if (drafts.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.Description,
                            title = "No Master Draft Saved Yet",
                            subtitle = "An admin must paste and save a master agreement draft in the 'Master Draft' tab first.",
                            actionLabel = if (isAdmin) "Create Master Draft" else null,
                            onAction = if (isAdmin) ({ selectedTab = 0 }) else null
                        )
                    } else {
                        SectionHeader("Select Saved Draft")
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            drafts.forEach { d ->
                                FilterChip(
                                    selected = activeDraft?.id == d.id,
                                    onClick = { selectedDraftId = d.id },
                                    label = { Text(d.title) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyDeep, selectedLabelColor = PureWhite)
                                )
                            }
                        }

                        if (customers.isNotEmpty()) {
                            SectionHeader("Quick Pick Customer")
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                customers.take(12).forEach { c ->
                                    FilterChip(
                                        selected = selectedCustomerId == c.id,
                                        onClick = { selectedCustomerId = c.id },
                                        label = { Text(c.fullName) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldSoft, selectedLabelColor = NavyDeep)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(value = genName, onValueChange = { genName = it }, label = { Text("Customer Name ({CUSTOMER_NAME}) *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("gen_customer_name"))
                        OutlinedTextField(value = genMobile, onValueChange = { genMobile = it }, label = { Text("Mobile Number ({MOBILE}) *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("gen_customer_mobile"))
                        OutlinedTextField(value = genVehicle, onValueChange = { genVehicle = it.uppercase() }, label = { Text("Vehicle Number ({VEHICLE_NUMBER})") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = genDate, onValueChange = { genDate = it }, label = { Text("Agreement Date ({AGREEMENT_DATE})") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        if (formError != null) Text(formError!!, color = StatusDanger, style = MaterialTheme.typography.bodySmall)

                        PrimaryGoldButton(
                            text = "Preview Agreement",
                            icon = Icons.Default.Preview,
                            onClick = {
                                val d = activeDraft ?: return@PrimaryGoldButton
                                if (genName.trim().length < 2 || genMobile.trim().length < 6) {
                                    formError = "Enter customer name and valid mobile number."
                                } else {
                                    formError = null
                                    val replaced = DateUtils.replaceAgreementPlaceholders(
                                        template = d.bodyText,
                                        customerName = genName,
                                        mobile = genMobile,
                                        agreementDate = DateUtils.formatDateKey(genDate),
                                        vehicleNumber = genVehicle
                                    )
                                    onOpenPreview(
                                        DraftPreviewPayload(
                                            customerId = selectedCustomerId.ifBlank { "manual_${System.currentTimeMillis()}" },
                                            customerName = genName.trim(),
                                            mobile = genMobile.trim(),
                                            vehicleNumber = genVehicle.trim(),
                                            category = genCategory,
                                            agreementDateKey = genDate.trim(),
                                            draftTitle = d.title,
                                            renderedText = replaced
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("preview_agreement_button")
                        )
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (agreements.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Description,
                                title = "No Saved Agreements",
                                subtitle = "Generate and save an agreement from your master draft to view PDFs here."
                            )
                        }
                    } else {
                        items(agreements, key = { it.id }) { agr ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(agr.customerName, style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                                        StatusPill(DateUtils.formatDateKey(agr.agreementDateKey), GoldDeep, GoldSoft)
                                    }
                                    Text("${agr.draftTitle} · ${agr.mobile}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Prepared by ${agr.employeeName}", style = MaterialTheme.typography.labelSmall, color = StatusInfo)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = {
                                            ExportUtils.generateAgreementPdf(context, agr)
                                                .onSuccess { ExportUtils.shareFile(context, it, "application/pdf", "Share Agreement PDF") }
                                                .onFailure { onNotify(it.message ?: "PDF export failed") }
                                        }) {
                                            Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share PDF")
                                        }
                                        OutlinedButton(onClick = {
                                            ExportUtils.generateAgreementPdf(context, agr)
                                                .onSuccess { ExportUtils.printPdfFile(context, it, "Agreement_${agr.customerName}") }
                                                .onFailure { onNotify(it.message ?: "Print failed") }
                                        }) {
                                            Icon(Icons.Default.Print, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Print")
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
}

@Composable
fun AgreementPreviewScreen(
    payload: DraftPreviewPayload,
    busy: Boolean,
    onBack: () -> Unit,
    onSaveAgreement: (DraftPreviewPayload, (Agreement) -> Unit) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var savedAgreement by remember { mutableStateOf<Agreement?>(null) }

    val previewAgreement = savedAgreement ?: Agreement(
        customerId = payload.customerId,
        customerName = payload.customerName,
        mobile = payload.mobile,
        vehicleNumber = payload.vehicleNumber,
        category = payload.category.name,
        agreementDateKey = payload.agreementDateKey,
        draftTitle = payload.draftTitle,
        renderedText = payload.renderedText,
        employeeName = "Preview"
    )

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(title = "Agreement Preview", subtitle = payload.customerName, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, GoldBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(payload.draftTitle, style = MaterialTheme.typography.headlineMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                    Text(
                        "Customer: ${payload.customerName}  ·  Mobile: ${payload.mobile}\nDate: ${DateUtils.formatDateKey(payload.agreementDateKey)}${if (payload.vehicleNumber.isNotBlank()) "  ·  Vehicle: ${payload.vehicleNumber}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDeep
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = payload.renderedText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (savedAgreement == null) {
                PrimaryGoldButton(
                    text = if (busy) "Saving..." else "Save Under Customer Profile",
                    icon = Icons.Default.Save,
                    enabled = !busy,
                    onClick = { onSaveAgreement(payload) { savedAgreement = it } },
                    modifier = Modifier.fillMaxWidth().testTag("save_generated_agreement_button")
                )
            } else {
                StatusPill("Saved under customer profile", StatusInfo, StatusInfoSoft)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryNavyButton(
                    text = "PDF / Share",
                    icon = Icons.Default.Share,
                    onClick = {
                        ExportUtils.generateAgreementPdf(context, previewAgreement)
                            .onSuccess { ExportUtils.shareFile(context, it, "application/pdf", "Share Agreement PDF") }
                            .onFailure { onNotify(it.message ?: "PDF generation failed") }
                    },
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        ExportUtils.generateAgreementPdf(context, previewAgreement)
                            .onSuccess { ExportUtils.printPdfFile(context, it, "Agreement_${payload.customerName}") }
                            .onFailure { onNotify(it.message ?: "Print failed") }
                    },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Print, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Print")
                }
            }
        }
    }
}
