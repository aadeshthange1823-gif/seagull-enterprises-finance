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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.model.COMPANY_CONTACT
import com.example.model.COMPANY_NAME
import com.example.model.COMPANY_PUBLIC_NAME
import com.example.model.Customer
import com.example.model.LocalizedLabels
import com.example.model.PaymentMode
import com.example.model.PaymentRecord
import com.example.model.VerificationStatus
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NavyTopBar
import com.example.ui.components.PrimaryGoldButton
import com.example.ui.components.PrimaryNavyButton
import com.example.ui.components.SeagullLogo
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerSoft
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessSoft
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningSoft
import com.example.util.ExportUtils

@Composable
fun PaymentManagementScreen(
    labels: LocalizedLabels,
    isAdmin: Boolean,
    payments: List<PaymentRecord>,
    customers: List<Customer>,
    onBack: () -> Unit,
    onRecordPayment: (
        customerId: String,
        customerName: String,
        mobile: String,
        amountReceived: Double,
        paymentDateKey: String,
        paymentMode: PaymentMode,
        referenceNo: String,
        notes: String,
        onSaved: (PaymentRecord) -> Unit
    ) -> Unit,
    onVerifyPayment: (PaymentRecord, VerificationStatus) -> Unit,
    onDeletePayment: (PaymentRecord) -> Unit,
    onOpenReceipt: (PaymentRecord) -> Unit
) {
    BackHandler(onBack = onBack)
    var showForm by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<PaymentRecord?>(null) }
    val totalCollected = remember(payments) { payments.sumOf { it.amountReceived } }
    val verifiedCollected = remember(payments) {
        payments.filter { it.verificationStatus == VerificationStatus.VERIFIED.name }.sumOf { it.amountReceived }
    }

    Scaffold(
        topBar = { NavyTopBar(title = labels.payments, subtitle = "No EMI or interest calculation", onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showForm = true },
                containerColor = GoldPrimary,
                contentColor = NavyDeep,
                modifier = Modifier.testTag("add_payment_fab")
            ) {
                Icon(Icons.Default.Add, "Record Payment")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyDeep),
                    border = BorderStroke(1.dp, GoldPrimary)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Received", style = MaterialTheme.typography.bodySmall, color = GoldSoft)
                            Text(DateUtils.formatInr(totalCollected), style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Admin Verified", style = MaterialTheme.typography.bodySmall, color = GoldSoft)
                            Text(DateUtils.formatInr(verifiedCollected), style = MaterialTheme.typography.titleLarge, color = GoldPrimary)
                        }
                    }
                }
            }

            if (payments.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.CurrencyRupee,
                        title = "No Payments Recorded",
                        subtitle = "Log customer payment entries (Cash, UPI, Bank Transfer, Other) and print official PDF receipts.",
                        actionLabel = labels.recordPayment,
                        onAction = { showForm = true }
                    )
                }
            } else {
                items(payments, key = { it.id }) { pay ->
                    val vs = VerificationStatus.fromRaw(pay.verificationStatus)
                    val (tc, bc) = when (vs) {
                        VerificationStatus.VERIFIED -> StatusSuccess to StatusSuccessSoft
                        VerificationStatus.PENDING -> StatusWarning to StatusWarningSoft
                        VerificationStatus.FLAGGED -> StatusDanger to StatusDangerSoft
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenReceipt(pay) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pay.customerName, style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                                    Text("${pay.receiptNo} · ${DateUtils.formatDateKey(pay.paymentDateKey)} · ${PaymentMode.fromRaw(pay.paymentMode).label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(DateUtils.formatInr(pay.amountReceived), style = MaterialTheme.typography.titleLarge, color = StatusSuccess, fontWeight = FontWeight.Bold)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(vs.label, tc, bc)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isAdmin && vs != VerificationStatus.VERIFIED) {
                                        IconButton(onClick = { onVerifyPayment(pay, VerificationStatus.VERIFIED) }) {
                                            Icon(Icons.Default.CheckCircle, "Verify payment", tint = StatusSuccess, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    if (isAdmin && vs != VerificationStatus.FLAGGED) {
                                        IconButton(onClick = { onVerifyPayment(pay, VerificationStatus.FLAGGED) }) {
                                            Icon(Icons.Default.Flag, "Flag payment", tint = StatusWarning, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    if (isAdmin) {
                                        IconButton(onClick = { deleteTarget = pay }) {
                                            Icon(Icons.Default.Delete, "Delete payment", tint = StatusDanger, modifier = Modifier.size(20.dp))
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
        var selectedCustomer by remember { mutableStateOf(customers.firstOrNull()) }
        var custName by remember(selectedCustomer?.id) { mutableStateOf(selectedCustomer?.fullName ?: "") }
        var mobile by remember(selectedCustomer?.id) { mutableStateOf(selectedCustomer?.mobile ?: "") }
        var amount by remember { mutableStateOf("") }
        var dateKey by remember { mutableStateOf(DateUtils.todayKey()) }
        var mode by remember { mutableStateOf(PaymentMode.CASH) }
        var refNo by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text("Record Payment Entry", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (customers.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            customers.take(10).forEach { c ->
                                FilterChip(
                                    selected = selectedCustomer?.id == c.id,
                                    onClick = { selectedCustomer = c },
                                    label = { Text(c.fullName) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldSoft, selectedLabelColor = NavyDeep)
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = custName, onValueChange = { custName = it }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("payment_customer_name"))
                    OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile Number *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amount, onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Amount Received (Rs.) *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().testTag("payment_amount_input"))
                    OutlinedTextField(value = dateKey, onValueChange = { dateKey = it }, label = { Text("Payment Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Payment Mode", style = MaterialTheme.typography.labelMedium, color = NavyDeep)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMode.entries.forEach { pm ->
                            FilterChip(selected = mode == pm, onClick = { mode = pm }, label = { Text(pm.label) })
                        }
                    }
                    OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text("Reference / UTR No. (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    if (err != null) Text(err!!, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                PrimaryGoldButton("Save & Generate Receipt", onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    when {
                        custName.trim().length < 2 -> err = "Enter customer name."
                        mobile.trim().length < 6 -> err = "Enter valid mobile number."
                        amt <= 0 -> err = "Enter an amount greater than 0."
                        else -> onRecordPayment(
                            selectedCustomer?.id ?: "manual_${System.currentTimeMillis()}",
                            custName, mobile, amt, dateKey, mode, refNo, notes
                        ) { saved ->
                            showForm = false
                            onOpenReceipt(saved)
                        }
                    }
                }, modifier = Modifier.testTag("save_payment_button"))
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Payment?",
            message = "Delete receipt ${target.receiptNo} (${DateUtils.formatInr(target.amountReceived)})?",
            onConfirm = { onDeletePayment(target); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
fun ReceiptDetailScreen(
    payment: PaymentRecord,
    onBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(title = "Payment Receipt", subtitle = payment.receiptNo, onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.5.dp, GoldPrimary)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SeagullLogo(size = 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(COMPANY_NAME, style = MaterialTheme.typography.titleSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                            Text("$COMPANY_PUBLIC_NAME · $COMPANY_CONTACT", style = MaterialTheme.typography.labelSmall, color = GoldDeep)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    StatusPill("OFFICIAL PAYMENT RECEIPT", GoldDeep, GoldSoft)
                    Text(DateUtils.formatInr(payment.amountReceived), style = MaterialTheme.typography.displayMedium, color = StatusSuccess)
                    Text("Receipt No: ${payment.receiptNo}", style = MaterialTheme.typography.labelSmall, color = NavyDeep)
                    Text("Date: ${DateUtils.formatDateKey(payment.paymentDateKey)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Received From: ${payment.customerName} (${payment.mobile})", style = MaterialTheme.typography.bodyMedium)
                    Text("Mode: ${PaymentMode.fromRaw(payment.paymentMode).label}", style = MaterialTheme.typography.bodyMedium)
                    if (payment.referenceNo.isNotBlank()) Text("Ref / UTR: ${payment.referenceNo}", style = MaterialTheme.typography.bodyMedium)
                    if (payment.notes.isNotBlank()) Text("Notes: ${payment.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Recorded by: ${payment.employeeName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Verification: ${payment.verificationStatus}${if (payment.verifiedByName.isNotBlank()) " by ${payment.verifiedByName}" else ""}", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryNavyButton(
                    text = "Share PDF",
                    icon = Icons.Default.PictureAsPdf,
                    onClick = {
                        ExportUtils.generatePaymentReceiptPdf(context, payment)
                            .onSuccess { ExportUtils.shareFile(context, it, "application/pdf", "Share Payment Receipt") }
                            .onFailure { onNotify(it.message ?: "PDF export failed") }
                    },
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        ExportUtils.generatePaymentReceiptPdf(context, payment)
                            .onSuccess { ExportUtils.printPdfFile(context, it, "Receipt_${payment.receiptNo}") }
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
