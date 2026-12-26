package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SeagullRepository
import com.example.data.friendlyErrorMessage
import com.example.model.Agreement
import com.example.model.AgreementDraft
import com.example.model.AppLanguage
import com.example.model.AppNotification
import com.example.model.AttendanceRecord
import com.example.model.AuditLog
import com.example.model.BackupRecord
import com.example.model.Customer
import com.example.model.DraftPreviewPayload
import com.example.model.Enquiry
import com.example.model.EnquiryStatus
import com.example.model.FinanceCategory
import com.example.model.MarketingVisit
import com.example.model.Member
import com.example.model.OrgConfig
import com.example.model.PaymentMode
import com.example.model.PaymentRecord
import com.example.model.StaffDirectoryEntry
import com.example.model.UserRole
import com.example.model.VerificationStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SeagullViewModel(
    private val repository: SeagullRepository,
    val currentMember: Member,
    initialOrgConfig: OrgConfig?
) : ViewModel() {

    val isAdmin: Boolean = currentMember.isAdminRole
    val uid: String = currentMember.uid

    private val _language = MutableStateFlow(AppLanguage.ENGLISH)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _pendingPreview = MutableStateFlow<DraftPreviewPayload?>(null)
    val pendingPreview: StateFlow<DraftPreviewPayload?> = _pendingPreview.asStateFlow()

    val orgConfig: StateFlow<OrgConfig?> = repository.observeOrgConfig()
        .safeCatchOrg()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initialOrgConfig)

    val members: StateFlow<List<Member>> = repository.observeMembers(isAdmin, uid)
        .safeCatch()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), listOf(currentMember))

    val staffDirectory: StateFlow<List<StaffDirectoryEntry>> =
        if (isAdmin) repository.observeStaffDirectory().safeCatch()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        else MutableStateFlow<List<StaffDirectoryEntry>>(emptyList()).asStateFlow()

    val customers: StateFlow<List<Customer>> = repository.observeCustomers(isAdmin, uid)
        .safeCatch()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val drafts: StateFlow<List<AgreementDraft>> = repository.observeAgreementDrafts()
        .safeCatch()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val agreements: StateFlow<List<Agreement>> = repository.observeAgreements(isAdmin, uid)
        .safeCatch()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val attendance: StateFlow<List<AttendanceRecord>> = repository.observeAttendance(isAdmin, uid)
        .safeCatch()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val marketingVisits: StateFlow<List<MarketingVisit>> = repository.observeMarketingVisits(isAdmin, uid)
        .safeCatch()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val enquiries: StateFlow<List<Enquiry>> = repository.observeEnquiries(isAdmin, uid)
        .safeCatch()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val payments: StateFlow<List<PaymentRecord>> = repository.observePayments(isAdmin, uid)
        .safeCatch()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<AppNotification>> = repository.observeNotifications(isAdmin, uid)
        .safeCatch()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val auditLogs: StateFlow<List<AuditLog>> =
        if (isAdmin) repository.observeAuditLogs().safeCatch()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        else MutableStateFlow<List<AuditLog>>(emptyList()).asStateFlow()

    val backups: StateFlow<List<BackupRecord>> =
        if (isAdmin) repository.observeBackups().safeCatch()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        else MutableStateFlow<List<BackupRecord>>(emptyList()).asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
    }

    fun setPendingPreview(payload: DraftPreviewPayload?) {
        _pendingPreview.value = payload
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    private fun launchOp(successMsg: String? = null, block: suspend () -> Result<Any?>, onSuccess: ((Any?) -> Unit)? = null) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val res = block()
                res.onSuccess { data ->
                    if (!successMsg.isNullOrBlank()) _messages.tryEmit(successMsg)
                    onSuccess?.invoke(data)
                }.onFailure { err ->
                    _messages.tryEmit(friendlyErrorMessage(err, "Operation failed. Please try again."))
                }
            } finally {
                _busy.value = false
            }
        }
    }

    // --- Customers ---
    fun saveCustomer(
        existingId: String?,
        fullName: String,
        mobile: String,
        address: String,
        vehicleNumber: String,
        vehicleDetails: String,
        category: FinanceCategory,
        notes: String,
        onDone: () -> Unit = {}
    ) = launchOp(
        successMsg = if (existingId.isNullOrBlank()) "Customer added successfully." else "Customer updated.",
        block = { repository.saveCustomer(currentMember, existingId, fullName, mobile, address, vehicleNumber, vehicleDetails, category, notes) },
        onSuccess = { onDone() }
    )

    fun deleteCustomer(customer: Customer, onDone: () -> Unit = {}) = launchOp(
        successMsg = "Customer deleted.",
        block = { repository.deleteCustomer(currentMember, customer) },
        onSuccess = { onDone() }
    )

    // --- Agreement Draft & Generation ---
    fun saveDraft(draftId: String?, title: String, category: String, bodyText: String, onDone: () -> Unit = {}) =
        launchOp(
            successMsg = "Master agreement draft saved.",
            block = { repository.saveAgreementDraft(currentMember, draftId, title, category, bodyText) },
            onSuccess = { onDone() }
        )

    fun saveGeneratedAgreement(payload: DraftPreviewPayload, onSaved: (Agreement) -> Unit) =
        launchOp(
            successMsg = "Agreement saved under customer profile.",
            block = {
                repository.saveGeneratedAgreement(
                    actor = currentMember,
                    customerId = payload.customerId,
                    customerName = payload.customerName,
                    mobile = payload.mobile,
                    vehicleNumber = payload.vehicleNumber,
                    category = payload.category,
                    agreementDateKey = payload.agreementDateKey,
                    draftTitle = payload.draftTitle,
                    renderedText = payload.renderedText
                )
            },
            onSuccess = { (it as? Agreement)?.let(onSaved) }
        )

    // --- Attendance ---
    fun markIn() = launchOp(
        successMsg = "Attendance IN recorded.",
        block = { repository.markAttendanceIn(currentMember, orgConfig.value) }
    )

    fun markOut(todayRecord: AttendanceRecord?) = launchOp(
        successMsg = "Attendance OUT recorded.",
        block = { repository.markAttendanceOut(currentMember, todayRecord) }
    )

    fun correctAttendance(
        record: AttendanceRecord,
        inTimeText: String,
        outTimeText: String,
        workingMinutes: Long,
        lateArrival: Boolean,
        note: String,
        onDone: () -> Unit = {}
    ) = launchOp(
        successMsg = "Attendance corrected with audit log.",
        block = { repository.correctAttendance(currentMember, record, inTimeText, outTimeText, workingMinutes, lateArrival, note) },
        onSuccess = { onDone() }
    )

    // --- Marketing Field Visits ---
    fun saveMarketingVisit(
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
        onDone: () -> Unit = {}
    ) = launchOp(
        successMsg = if (existingId.isNullOrBlank()) "Marketing visit saved." else "Marketing visit updated.",
        block = {
            repository.saveMarketingVisit(
                currentMember, existingId, shopName, contactPerson, mobile, mobileConsent,
                area, address, purpose, discussionNotes, followUpRequired, followUpDateKey,
                photoBase64, photoMime, photoSizeBytes
            )
        },
        onSuccess = { onDone() }
    )

    fun deleteMarketingVisit(visit: MarketingVisit, onDone: () -> Unit = {}) = launchOp(
        successMsg = "Marketing visit deleted.",
        block = { repository.deleteMarketingVisit(currentMember, visit) },
        onSuccess = { onDone() }
    )

    // --- Enquiries ---
    fun saveEnquiry(
        customerName: String,
        mobile: String,
        category: FinanceCategory,
        followUpDateKey: String,
        notes: String,
        assignedToUid: String,
        assignedToName: String,
        onDone: () -> Unit = {}
    ) = launchOp(
        successMsg = "New enquiry submitted.",
        block = {
            repository.saveEnquiry(currentMember, customerName, mobile, category, followUpDateKey, notes, assignedToUid, assignedToName)
        },
        onSuccess = { onDone() }
    )

    fun updateEnquiryStatus(enquiry: Enquiry, status: EnquiryStatus, notes: String, followUpDateKey: String, onDone: () -> Unit = {}) =
        launchOp(
            successMsg = "Enquiry updated to ${status.label}.",
            block = { repository.updateEnquiryStatus(currentMember, enquiry, status, notes, followUpDateKey) },
            onSuccess = { onDone() }
        )

    fun deleteEnquiry(enquiry: Enquiry) = launchOp(
        successMsg = "Enquiry deleted.",
        block = { repository.deleteEnquiry(currentMember, enquiry) }
    )

    // --- Payments ---
    fun recordPayment(
        customerId: String,
        customerName: String,
        mobile: String,
        amountReceived: Double,
        paymentDateKey: String,
        paymentMode: PaymentMode,
        referenceNo: String,
        notes: String,
        onSaved: (PaymentRecord) -> Unit = {}
    ) = launchOp(
        successMsg = "Payment recorded successfully.",
        block = {
            repository.recordPayment(
                currentMember, customerId, customerName, mobile, amountReceived,
                paymentDateKey, paymentMode, referenceNo, notes, payments.value.size
            )
        },
        onSuccess = { (it as? PaymentRecord)?.let(onSaved) }
    )

    fun verifyPayment(payment: PaymentRecord, status: VerificationStatus) = launchOp(
        successMsg = "Receipt marked ${status.label}.",
        block = { repository.verifyPayment(currentMember, payment, status) }
    )

    fun deletePayment(payment: PaymentRecord) = launchOp(
        successMsg = "Payment entry deleted.",
        block = { repository.deletePayment(currentMember, payment) }
    )

    // --- Notifications ---
    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    // --- Employees & Org Settings ---
    fun upsertStaff(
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
        existingLinkedUid: String = "",
        onDone: () -> Unit = {}
    ) = launchOp(
        successMsg = "Staff account saved.",
        block = {
            repository.upsertStaffDirectory(
                currentMember, staffCode, fullName, username, email, phone, role,
                designation, fieldEmployee, canGenerateAgreement, canEditOwnVisits, active, notes, existingLinkedUid
            )
        },
        onSuccess = { onDone() }
    )

    fun deleteStaff(inviteKey: String, fullName: String) = launchOp(
        successMsg = "Staff record removed.",
        block = { repository.deleteStaffDirectory(currentMember, inviteKey, fullName) }
    )

    fun updateOrgSettings(orgName: String, publicName: String, contactPhone: String, startHour: Int, startMinute: Int) =
        launchOp(
            successMsg = "Company settings updated.",
            block = { repository.updateOrgSettings(currentMember, orgName, publicName, contactPhone, startHour, startMinute) }
        )

    // --- Backup & Restore ---
    fun exportBackup(onReady: (label: String, json: String) -> Unit) = launchOp(
        successMsg = "Backup snapshot exported.",
        block = { repository.exportBackupJson(currentMember) },
        onSuccess = {
            @Suppress("UNCHECKED_CAST")
            val pair = it as? Pair<String, String>
            if (pair != null) onReady(pair.first, pair.second)
        }
    )

    fun restoreBackup(jsonString: String, onDone: () -> Unit = {}) = launchOp(
        successMsg = "Backup restored cleanly.",
        block = { repository.restoreBackupJson(currentMember, jsonString) },
        onSuccess = { onDone() }
    )

    private fun <T> Flow<List<T>>.safeCatch(): Flow<List<T>> = catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        emit(emptyList())
    }

    private fun Flow<OrgConfig?>.safeCatchOrg(): Flow<OrgConfig?> = catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        emit(orgConfig.value)
    }
}
