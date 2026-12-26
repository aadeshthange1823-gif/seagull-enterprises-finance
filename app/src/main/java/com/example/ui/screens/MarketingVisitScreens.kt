package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.DateUtils
import com.example.model.LocalizedLabels
import com.example.model.MarketingVisit
import com.example.model.Member
import com.example.ui.components.Base64PhotoImage
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NavyTopBar
import com.example.ui.components.PrimaryGoldButton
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
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningSoft
import com.example.util.PhotoUtils

@Composable
fun MarketingVisitsScreen(
    labels: LocalizedLabels,
    member: Member,
    isAdmin: Boolean,
    visits: List<MarketingVisit>,
    onBack: (() -> Unit)? = null,
    onSaveVisit: (
        existingId: String?,
        shopName: String,
        contactPerson: String,
        mobile: String,
        mobileConsent: Boolean,
        area: String,
        address: String,
        purpose: String,
        discussionNotes: String,
        followUpRequired: Boolean,
        followUpDateKey: String,
        photoBase64: String,
        photoMime: String,
        photoSizeBytes: Long,
        onDone: () -> Unit
    ) -> Unit,
    onOpenVisitDetail: (MarketingVisit) -> Unit,
    onNotify: (String) -> Unit
) {
    if (onBack != null) BackHandler(onBack = onBack)
    var showForm by remember { mutableStateOf(false) }
    var editingVisit by remember { mutableStateOf<MarketingVisit?>(null) }
    var empFilter by remember { mutableStateOf("ALL") }
    var areaFilter by remember { mutableStateOf("ALL") }
    var followUpOnly by remember { mutableStateOf(false) }

    val empOptions = remember(visits) { listOf("ALL") + visits.map { it.employeeName }.distinct().sorted() }
    val areaOptions = remember(visits) { listOf("ALL") + visits.map { it.area }.distinct().sorted() }
    val filtered = remember(visits, empFilter, areaFilter, followUpOnly) {
        visits.filter { v ->
            (empFilter == "ALL" || v.employeeName == empFilter) &&
                (areaFilter == "ALL" || v.area == areaFilter) &&
                (!followUpOnly || v.followUpRequired)
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    Scaffold(
        topBar = {
            NavyTopBar(
                title = labels.marketing,
                subtitle = if (isAdmin) "All field visits (${visits.size})" else "My visits (${visits.size})",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingVisit = null; showForm = true },
                containerColor = GoldPrimary,
                contentColor = NavyDeep,
                modifier = Modifier.testTag("add_marketing_visit_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Marketing Visit")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = followUpOnly,
                    onClick = { followUpOnly = !followUpOnly },
                    label = { Text("Follow-up Only") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StatusWarningSoft, selectedLabelColor = StatusWarning)
                )
                if (isAdmin) {
                    empOptions.filter { it != "ALL" }.forEach { emp ->
                        FilterChip(
                            selected = empFilter == emp,
                            onClick = { empFilter = if (empFilter == emp) "ALL" else emp },
                            label = { Text(emp.substringBefore(" ")) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyDeep, selectedLabelColor = PureWhite)
                        )
                    }
                }
                areaOptions.filter { it != "ALL" }.forEach { area ->
                    FilterChip(
                        selected = areaFilter == area,
                        onClick = { areaFilter = if (areaFilter == area) "ALL" else area },
                        label = { Text(area) },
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
                            icon = Icons.Default.Storefront,
                            title = "No Field Visits Yet",
                            subtitle = "Capture shop details, discussion notes, follow-up date, and a shop-front photo.",
                            actionLabel = labels.addVisit,
                            onAction = { editingVisit = null; showForm = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { visit ->
                        DashboardVisitCard(visit = visit, onClick = { onOpenVisitDetail(visit) })
                    }
                }
            }
        }
    }

    if (showForm) {
        MarketingVisitFormDialog(
            initial = editingVisit,
            onDismiss = { showForm = false },
            onNotify = onNotify,
            onSave = { shop, contact, mobile, consent, area, address, purpose, notes, fu, fuDate, b64, mime, size ->
                onSaveVisit(
                    editingVisit?.id, shop, contact, mobile, consent, area, address,
                    purpose, notes, fu, fuDate, b64, mime, size
                ) {
                    showForm = false
                }
            }
        )
    }
}

@Composable
fun MarketingVisitFormDialog(
    initial: MarketingVisit?,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit,
    onSave: (
        shop: String,
        contact: String,
        mobile: String,
        consent: Boolean,
        area: String,
        address: String,
        purpose: String,
        notes: String,
        followUp: Boolean,
        followUpDate: String,
        photoB64: String,
        photoMime: String,
        photoSize: Long
    ) -> Unit
) {
    val context = LocalContext.current
    var shopName by remember { mutableStateOf(initial?.shopName ?: "") }
    var contactPerson by remember { mutableStateOf(initial?.contactPerson ?: "") }
    var mobile by remember { mutableStateOf(initial?.mobile ?: "") }
    var mobileConsent by remember { mutableStateOf(initial?.mobileConsent ?: false) }
    var area by remember { mutableStateOf(initial?.area ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var purpose by remember { mutableStateOf(initial?.purpose ?: "") }
    var discussionNotes by remember { mutableStateOf(initial?.discussionNotes ?: "") }
    var followUpRequired by remember { mutableStateOf(initial?.followUpRequired ?: false) }
    var followUpDate by remember { mutableStateOf(initial?.followUpDateKey ?: DateUtils.todayKey()) }

    var photoBase64 by remember { mutableStateOf(initial?.photoBase64 ?: "") }
    var photoMime by remember { mutableStateOf(initial?.photoMime ?: "") }
    var photoSize by remember { mutableStateOf(initial?.photoSizeBytes ?: 0L) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            PhotoUtils.compressAndEncodeUri(context, uri).onSuccess { encoded ->
                photoBase64 = encoded.base64
                photoMime = encoded.mimeType
                photoSize = encoded.sizeBytes
            }.onFailure { onNotify(it.message ?: "Failed to process selected photo.") }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = tempCameraUri
        if (ok && uri != null) {
            PhotoUtils.compressAndEncodeUri(context, uri).onSuccess { encoded ->
                photoBase64 = encoded.base64
                photoMime = encoded.mimeType
                photoSize = encoded.sizeBytes
            }.onFailure { onNotify(it.message ?: "Failed to process captured photo.") }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = PhotoUtils.createCameraImageUri(context)
            tempCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            onNotify("Camera permission denied. You can still choose a photo from Gallery.")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Marketing Visit" else "Edit Marketing Visit", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Shop / Business Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("visit_shop_input"))
                OutlinedTextField(value = contactPerson, onValueChange = { contactPerson = it }, label = { Text("Owner / Contact Person (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile (Optional)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                if (mobile.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = mobileConsent, onCheckedChange = { mobileConsent = it })
                        Text("Customer gave consent to store mobile number", style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area / Locality *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("visit_area_input"))
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Full Address / Landmark *") }, modifier = Modifier.fillMaxWidth().testTag("visit_address_input"))
                OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text("Visit Purpose *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("visit_purpose_input"))
                OutlinedTextField(value = discussionNotes, onValueChange = { discussionNotes = it }, label = { Text("Result / Discussion Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Follow-up Required?", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = followUpRequired, onCheckedChange = { followUpRequired = it })
                }
                if (followUpRequired) {
                    OutlinedTextField(value = followUpDate, onValueChange = { followUpDate = it }, label = { Text("Follow-up Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                Spacer(Modifier.height(4.dp))
                Text("Shop-Front / Visit Photo (Optional · Auto-Compressed)", style = MaterialTheme.typography.labelMedium, color = NavyDeep)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                val uri = PhotoUtils.createCameraImageUri(context)
                                tempCameraUri = uri
                                takePictureLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Camera")
                    }
                    OutlinedButton(
                        onClick = {
                            pickPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gallery")
                    }
                }
                if (photoBase64.isNotBlank()) {
                    Base64PhotoImage(
                        base64 = photoBase64,
                        contentDescription = "Selected shop photo preview",
                        modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Text("Compressed size: ${photoSize / 1024} KB (ready to sync)", style = MaterialTheme.typography.labelSmall, color = StatusInfo)
                }

                if (err != null) Text(err!!, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            PrimaryGoldButton(
                text = "Save Visit",
                onClick = {
                    when {
                        shopName.trim().length < 2 -> err = "Enter shop / business name."
                        area.trim().length < 2 -> err = "Enter area / locality."
                        address.trim().length < 2 -> err = "Enter address or landmark."
                        purpose.trim().length < 2 -> err = "Enter visit purpose."
                        mobile.isNotBlank() && !mobileConsent -> err = "Confirm mobile consent or clear the mobile field."
                        else -> onSave(shopName, contactPerson, mobile, mobileConsent, area, address, purpose, discussionNotes, followUpRequired, followUpDate, photoBase64, photoMime, photoSize)
                    }
                },
                modifier = Modifier.testTag("save_visit_button")
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun MarketingVisitDetailScreen(
    visit: MarketingVisit,
    isAdmin: Boolean,
    canEdit: Boolean,
    onBack: () -> Unit,
    onEdit: (
        existingId: String?,
        shopName: String,
        contactPerson: String,
        mobile: String,
        mobileConsent: Boolean,
        area: String,
        address: String,
        purpose: String,
        discussionNotes: String,
        followUpRequired: Boolean,
        followUpDateKey: String,
        photoBase64: String,
        photoMime: String,
        photoSizeBytes: Long,
        onDone: () -> Unit
    ) -> Unit,
    onDelete: (MarketingVisit) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var showEdit by remember { mutableStateOf(false) }
    var showFullPhoto by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavyTopBar(
            title = visit.shopName,
            subtitle = "${visit.area} · ${visit.visitTimeText}",
            onBack = onBack,
            actions = {
                if (canEdit) {
                    IconButton(onClick = { showEdit = true }) { Icon(Icons.Default.Edit, "Edit visit") }
                }
                if (isAdmin) {
                    IconButton(onClick = { showDelete = true }) { Icon(Icons.Default.Delete, "Delete visit", tint = StatusDanger) }
                }
            }
        )

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (visit.photoBase64.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showFullPhoto = true }
                ) {
                    Base64PhotoImage(
                        base64 = visit.photoBase64,
                        contentDescription = "Shop photo",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text("Tap photo to view full screen", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, GoldBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusPill("${visit.employeeName} (${visit.staffCode})", NavyDeep, StatusInfoSoft)
                        if (visit.followUpRequired) {
                            StatusPill("Follow-up: ${visit.followUpDateKey}", StatusWarning, StatusWarningSoft)
                        }
                    }
                    Text(visit.shopName, style = MaterialTheme.typography.headlineMedium, color = NavyDeep)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, null, tint = GoldDeep, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${visit.area} — ${visit.address}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("Visit Date & Time: ${DateUtils.formatDateKey(visit.visitDateKey)} · ${visit.visitTimeText}", style = MaterialTheme.typography.labelSmall, color = GoldDeep)
                    if (visit.contactPerson.isNotBlank()) Text("Contact Person: ${visit.contactPerson}", style = MaterialTheme.typography.bodyMedium)
                    if (visit.mobile.isNotBlank()) Text("Mobile (Consented): ${visit.mobile}", style = MaterialTheme.typography.bodyMedium)
                    Text("Purpose: ${visit.purpose}", style = MaterialTheme.typography.titleSmall, color = NavyDeep)
                    if (visit.discussionNotes.isNotBlank()) {
                        Text("Notes: ${visit.discussionNotes}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showFullPhoto && visit.photoBase64.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { showFullPhoto = false },
            title = { Text(visit.shopName) },
            text = {
                Base64PhotoImage(
                    base64 = visit.photoBase64,
                    contentDescription = "Full screen visit photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = { TextButton(onClick = { showFullPhoto = false }) { Text("Close") } }
        )
    }

    if (showEdit) {
        MarketingVisitFormDialog(
            initial = visit,
            onDismiss = { showEdit = false },
            onNotify = onNotify,
            onSave = { shop, contact, mobile, consent, area, address, purpose, notes, fu, fuDate, b64, mime, size ->
                onEdit(visit.id, shop, contact, mobile, consent, area, address, purpose, notes, fu, fuDate, b64, mime, size) {
                    showEdit = false
                }
            }
        )
    }

    if (showDelete) {
        ConfirmDeleteDialog(
            title = "Delete Marketing Visit?",
            message = "Delete the visit record for ${visit.shopName}?",
            onConfirm = { showDelete = false; onDelete(visit) },
            onDismiss = { showDelete = false }
        )
    }
}
