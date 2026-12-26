package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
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
import com.example.model.Agreement
import com.example.model.Customer
import com.example.model.FinanceCategory
import com.example.model.LocalizedLabels
import com.example.model.PaymentRecord
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NavyTopBar
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.PrimaryNavyButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoSoft
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessSoft

@Composable
fun CustomerManagementScreen(
    labels: LocalizedLabels,
    isAdmin: Boolean,
    customers: List<Customer>,
    onSaveCustomer: (
        existingId: String?,
        fullName: String,
        mobile: String,
        address: String,
        vehicleNumber: String,
        vehicleDetails: String,
        category: FinanceCategory,
        notes: String,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteCustomer: (Customer) -> Unit,
    onOpenCustomer: (Customer) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<FinanceCategory?>(null) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Customer?>(null) }

    val filtered = remember(customers, search, categoryFilter) {
        val q = search.trim().lowercase()
        customers.filter { c ->
            (categoryFilter == null || c.category == categoryFilter!!.name) &&
                (q.isEmpty() ||
                    c.fullName.lowercase().contains(q) ||
                    c.mobile.lowercase().contains(q) ||
                    c.vehicleNumber.lowercase().contains(q))
        }
    }

    Scaffold(
        topBar = { NavyTopBar(title = labels.customers, subtitle = "${customers.size} profiles · 4 Finance Categories") },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingCustomer = null; showForm = true },
                containerColor = GoldPrimary,
                contentColor = NavyDeep,
                modifier = Modifier.testTag("add_customer_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Customer")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search name, mobile, or vehicle number...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("customer_search_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { categoryFilter = null },
                    label = { Text("All (${customers.size})") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyDeep, selectedLabelColor = PureWhite)
                )
                FinanceCategory.entries.forEach { cat ->
                    val cnt = customers.count { it.category == cat.name }
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                        label = { Text("${cat.label.substringBefore(" Finance")} ($cnt)") },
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
                            icon = Icons.Default.People,
                            title = if (customers.isEmpty()) "No Customers Yet" else "No Matching Customers",
                            subtitle = "Add profiles under Vehicle Mortgage, Property Lock & Key, Personal, or Private Finance.",
                            actionLabel = labels.addCustomer,
                            onAction = { editingCustomer = null; showForm = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { customer ->
                        val cat = FinanceCategory.fromRaw(customer.category)
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onOpenCustomer(customer) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(customer.fullName, style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                                        Spacer(Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Phone, null, tint = GoldDeep, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(customer.mobile, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = { editingCustomer = customer; showForm = true }) {
                                            Icon(Icons.Default.Edit, "Edit customer", tint = NavyDeep, modifier = Modifier.size(20.dp))
                                        }
                                        if (isAdmin) {
                                            IconButton(onClick = { deleteTarget = customer }) {
                                                Icon(Icons.Default.Delete, "Delete customer", tint = StatusDanger, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(cat.label, GoldDeep, GoldSoft)
                                    if (customer.vehicleNumber.isNotBlank()) {
                                        StatusPill(customer.vehicleNumber, StatusInfo, StatusInfoSoft)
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
        CustomerFormDialog(
            initial = editingCustomer,
            onDismiss = { showForm = false },
            onSave = { name, mobile, address, vehNo, vehDet, cat, notes ->
                onSaveCustomer(editingCustomer?.id, name, mobile, address, vehNo, vehDet, cat, notes) {
                    showForm = false
                }
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Customer?",
            message = "Remove ${target.fullName} from company records? This action is logged in the audit trail.",
            onConfirm = {
                onDeleteCustomer(target)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun CustomerFormDialog(
    initial: Customer?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, FinanceCategory, String) -> Unit
) {
    var fullName by remember { mutableStateOf(initial?.fullName ?: "") }
    var mobile by remember { mutableStateOf(initial?.mobile ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var vehicleNumber by remember { mutableStateOf(initial?.vehicleNumber ?: "") }
    var vehicleDetails by remember { mutableStateOf(initial?.vehicleDetails ?: "") }
    var category by remember { mutableStateOf(FinanceCategory.fromRaw(initial?.category)) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Customer" else "Edit Customer", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("customer_name_input"))
                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile Number *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth().testTag("customer_mobile_input"))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address *") }, modifier = Modifier.fillMaxWidth().testTag("customer_address_input"))
                Text("Finance Category", style = MaterialTheme.typography.labelMedium, color = NavyDeep)
                FinanceCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldSoft, selectedLabelColor = NavyDeep)
                    )
                }
                OutlinedTextField(value = vehicleNumber, onValueChange = { vehicleNumber = it.uppercase() }, label = { Text("Vehicle Number (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = vehicleDetails, onValueChange = { vehicleDetails = it }, label = { Text("Vehicle Details (Optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Customer Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (err != null) Text(err!!, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            PrimaryGoldButton(
                text = "Save",
                onClick = {
                    when {
                        fullName.trim().length < 2 -> err = "Enter customer full name."
                        mobile.trim().length < 6 -> err = "Enter a valid mobile number."
                        address.trim().length < 2 -> err = "Enter customer address."
                        else -> onSave(fullName, mobile, address, vehicleNumber, vehicleDetails, category, notes)
                    }
                },
                modifier = Modifier.testTag("save_customer_button")
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CustomerDetailScreen(
    customer: Customer,
    agreements: List<Agreement>,
    payments: List<PaymentRecord>,
    canCreateAgreement: Boolean,
    onBack: () -> Unit,
    onCreateAgreement: () -> Unit,
    onRecordPayment: () -> Unit,
    onOpenReceipt: (PaymentRecord) -> Unit,
    onExportAgreementPdf: (Agreement) -> Unit
) {
    BackHandler(onBack = onBack)
    val cat = FinanceCategory.fromRaw(customer.category)
    val custAgreements = agreements.filter { it.customerId == customer.id }
    val custPayments = payments.filter { it.customerId == customer.id }
    val totalPaid = custPayments.sumOf { it.amountReceived }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(title = customer.fullName, subtitle = cat.label, onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, GoldBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(cat.label, GoldDeep, GoldSoft)
                        Text(customer.fullName, style = MaterialTheme.typography.headlineMedium, color = NavyDeep)
                        Text("Mobile: ${customer.mobile}", style = MaterialTheme.typography.bodyMedium)
                        Text("Address: ${customer.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (customer.vehicleNumber.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DirectionsCar, null, tint = StatusInfo, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${customer.vehicleNumber} ${customer.vehicleDetails}", style = MaterialTheme.typography.labelSmall, color = StatusInfo)
                            }
                        }
                        if (customer.notes.isNotBlank()) {
                            Text("Notes: ${customer.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (canCreateAgreement) {
                                PrimaryNavyButton("New Agreement", onCreateAgreement, modifier = Modifier.weight(1f), icon = Icons.Default.Description)
                            }
                            PrimaryGoldButton("Record Payment", onRecordPayment, modifier = Modifier.weight(1f), icon = Icons.Default.CurrencyRupee)
                        }
                    }
                }
            }

            item {
                SectionHeader("Agreement History (${custAgreements.size})")
            }
            if (custAgreements.isEmpty()) {
                item { EmptyStateCard(Icons.Default.Description, "No Agreements Saved", "Create an agreement from the master draft to attach it here.") }
            } else {
                items(custAgreements, key = { it.id }) { agr ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(agr.draftTitle, style = MaterialTheme.typography.titleSmall, color = NavyDeep)
                                Text("Date: ${DateUtils.formatDateKey(agr.agreementDateKey)} · By ${agr.employeeName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = { onExportAgreementPdf(agr) }) {
                                Text("PDF")
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader("Payment History (${custPayments.size} · ${DateUtils.formatInr(totalPaid)})")
            }
            if (custPayments.isEmpty()) {
                item { EmptyStateCard(Icons.Default.CurrencyRupee, "No Payments Recorded", "Payments logged for this customer appear here with receipts.") }
            } else {
                items(custPayments, key = { it.id }) { pay ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenReceipt(pay) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(DateUtils.formatInr(pay.amountReceived), style = MaterialTheme.typography.titleMedium, color = StatusSuccess)
                                Text("${pay.receiptNo} · ${DateUtils.formatDateKey(pay.paymentDateKey)} · ${pay.paymentMode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(pay.verificationStatus, StatusSuccess, StatusSuccessSoft)
                        }
                    }
                }
            }
        }
    }
}
