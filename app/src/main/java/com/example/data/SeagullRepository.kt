package com.example.data

import com.example.model.Agreement
import com.example.model.AgreementDraft
import com.example.model.AppNotification
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.AuditLog
import com.example.model.BackupRecord
import com.example.model.COMPANY_CONTACT
import com.example.model.COMPANY_NAME
import com.example.model.COMPANY_PUBLIC_NAME
import com.example.model.Customer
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class SeagullRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val ESTIMATE = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing company records.")

    // --- Session & First-Time Setup ---

    suspend fun fetchOrgConfig(): Result<OrgConfig?> = runSafe(OperationType.GET, "org_config/main") {
        val snap = db.collection("org_config").document("main").get().await()
        if (!snap.exists()) null else snap.toObject(OrgConfig::class.java, ESTIMATE)
    }

    suspend fun fetchCurrentMember(uid: String): Result<Member?> = runSafe(OperationType.GET, "members/$uid") {
        val snap = db.collection("members").document(uid).get().await()
        if (!snap.exists()) null else snap.toObject(Member::class.java, ESTIMATE)
    }

    suspend fun fetchInviteForEmail(email: String): StaffDirectoryEntry? {
        val key = DateUtils.inviteKeyForEmail(email)
        return try {
            val snap = db.collection("staff_directory").document(key).get().await()
            if (snap.exists()) snap.toObject(StaffDirectoryEntry::class.java, ESTIMATE) else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Expected PERMISSION_DENIED when email is not pre-registered
            null
        }
    }

    suspend fun bootstrapOwnerAndOrg(
        ownerFullName: String,
        ownerUsername: String,
        ownerPhone: String,
        orgName: String,
        publicName: String,
        contactPhone: String,
        officeStartHour: Int,
        officeStartMinute: Int
    ): Result<Member> = runSafe(OperationType.WRITE, "org_config/main") {
        val user = auth.currentUser ?: error("Not signed in")
        val email = user.email ?: error("Google account email unavailable")
        val batch = db.batch()

        val orgRef = db.collection("org_config").document("main")
        val orgPayload = mapOf(
            "orgName" to orgName.trim().ifBlank { COMPANY_NAME }.take(120),
            "publicName" to publicName.trim().ifBlank { COMPANY_PUBLIC_NAME }.take(100),
            "contactPhone" to contactPhone.trim().ifBlank { COMPANY_CONTACT }.take(20),
            "ownerUid" to user.uid,
            "ownerEmail" to email.trim().lowercase(),
            "setupComplete" to true,
            "officeStartHour" to officeStartHour.coerceIn(0, 23),
            "officeStartMinute" to officeStartMinute.coerceIn(0, 59),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        batch.set(orgRef, orgPayload)

        val memberRef = db.collection("members").document(user.uid)
        val memberPayload = mapOf(
            "uid" to user.uid,
            "staffCode" to "ADM-01",
            "fullName" to ownerFullName.trim().take(100),
            "username" to ownerUsername.trim().take(50),
            "email" to email.trim().lowercase(),
            "phone" to ownerPhone.trim().take(20),
            "role" to UserRole.ADMIN.name,
            "designation" to "Owner / Admin",
            "fieldEmployee" to false,
            "canGenerateAgreement" to true,
            "canEditOwnVisits" to true,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        batch.set(memberRef, memberPayload)
        batch.commit().await()

        val saved = memberRef.get().await().toObject(Member::class.java, ESTIMATE)
            ?: Member(
                uid = user.uid,
                staffCode = "ADM-01",
                fullName = ownerFullName.trim(),
                username = ownerUsername.trim(),
                email = email.trim().lowercase(),
                phone = ownerPhone.trim(),
                role = UserRole.ADMIN.name,
                designation = "Owner / Admin",
                fieldEmployee = false,
                canGenerateAgreement = true,
                canEditOwnVisits = true,
                active = true
            )
        writeAuditLogInternal(
            actor = saved,
            action = "ORG_INITIALIZED",
            entityType = "org_config",
            entityId = "main",
            summary = "First-time setup completed by Owner ${saved.fullName}"
        )
        saved
    }

    suspend fun claimStaffInvite(invite: StaffDirectoryEntry): Result<Member> =
        runSafe(OperationType.CREATE, "members/${auth.currentUser?.uid ?: ""}") {
            val user = auth.currentUser ?: error("Not signed in")
            val email = user.email ?: error("Email unavailable")
            val inviteKey = invite.id.ifBlank { DateUtils.inviteKeyForEmail(invite.email) }
            val memberRef = db.collection("members").document(user.uid)
            val payload = mapOf(
                "uid" to user.uid,
                "inviteKey" to inviteKey,
                "staffCode" to invite.staffCode,
                "fullName" to invite.fullName,
                "username" to invite.username,
                "email" to email,
                "phone" to invite.phone,
                "role" to invite.role,
                "designation" to invite.designation,
                "fieldEmployee" to invite.fieldEmployee,
                "canGenerateAgreement" to invite.canGenerateAgreement,
                "canEditOwnVisits" to invite.canEditOwnVisits,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            memberRef.set(payload).await()
            try {
                db.collection("staff_directory").document(inviteKey)
                    .update(mapOf("linkedUid" to user.uid, "updatedAt" to FieldValue.serverTimestamp()))
                    .await()
            } catch (_: Exception) {
                // Non-fatal if invite link update is delayed
            }
            memberRef.get().await().toObject(Member::class.java, ESTIMATE)
                ?: error("Account activation completed; please reopen the app.")
        }

    // --- Real-Time Streams ---

    fun observeOrgConfig(): Flow<OrgConfig?> =
        db.collection("org_config").document("main").snapshots()
            .map { if (it.exists()) it.toObject(OrgConfig::class.java, ESTIMATE) else null }
            .logOnError(OperationType.GET, "org_config/main")

    fun observeMembers(isAdmin: Boolean, uid: String): Flow<List<Member>> =
        if (isAdmin) {
            db.collection("members").snapshots()
                .map { it.toObjects(Member::class.java, ESTIMATE).sortedBy { m -> m.staffCode } }
                .logOnError(OperationType.LIST, "members")
        } else {
            db.collection("members").document(uid).snapshots()
                .map { snap -> listOfNotNull(snap.toObject(Member::class.java, ESTIMATE)) }
                .logOnError(OperationType.GET, "members/$uid")
        }

    fun observeStaffDirectory(): Flow<List<StaffDirectoryEntry>> =
        db.collection("staff_directory").snapshots()
            .map { it.toObjects(StaffDirectoryEntry::class.java, ESTIMATE).sortedBy { s -> s.staffCode } }
            .logOnError(OperationType.LIST, "staff_directory")

    fun observeCustomers(isAdmin: Boolean, uid: String): Flow<List<Customer>> {
        val query = if (isAdmin) db.collection("customers")
        else db.collection("customers").whereEqualTo("createdByUid", uid)
        return query.snapshots()
            .map { it.toObjects(Customer::class.java, ESTIMATE).sortedByDescending { c -> c.createdAt?.seconds ?: 0L } }
            .logOnError(OperationType.LIST, "customers")
    }

    fun observeAgreementDrafts(): Flow<List<AgreementDraft>> =
        db.collection("agreement_drafts").snapshots()
            .map { it.toObjects(AgreementDraft::class.java, ESTIMATE).sortedByDescending { d -> d.updatedAt?.seconds ?: 0L } }
            .logOnError(OperationType.LIST, "agreement_drafts")

    fun observeAgreements(isAdmin: Boolean, uid: String): Flow<List<Agreement>> {
        val query = if (isAdmin) db.collection("agreements")
        else db.collection("agreements").whereEqualTo("employeeUid", uid)
        return query.snapshots()
            .map { it.toObjects(Agreement::class.java, ESTIMATE).sortedByDescending { a -> a.createdAt?.seconds ?: 0L } }
            .logOnError(OperationType.LIST, "agreements")
    }

    fun observeAttendance(isAdmin: Boolean, uid: String): Flow<List<AttendanceRecord>> {
        val query = if (isAdmin) db.collection("attendance")
        else db.collection("attendance").whereEqualTo("employeeUid", uid)
        return query.snapshots()
            .map { it.toObjects(AttendanceRecord::class.java, ESTIMATE).sortedByDescending { r -> r.dateKey } }
            .logOnError(OperationType.LIST, "attendance")
    }

    fun observeMarketingVisits(isAdmin: Boolean, uid: String): Flow<List<MarketingVisit>> {
        val query = if (isAdmin) db.collection("marketing_visits")
        else db.collection("marketing_visits").whereEqualTo("employeeUid", uid)
        return query.snapshots()
            .map {
                it.toObjects(MarketingVisit::class.java, ESTIMATE)
                    .sortedByDescending { v -> v.createdAt?.seconds ?: 0L }
            }
            .logOnError(OperationType.LIST, "marketing_visits")
    }

    fun observeEnquiries(isAdmin: Boolean, uid: String): Flow<List<Enquiry>> {
        val query = if (isAdmin) db.collection("enquiries")
        else db.collection("enquiries").whereEqualTo("employeeUid", uid)
        return query.snapshots()
            .map { it.toObjects(Enquiry::class.java, ESTIMATE).sortedByDescending { e -> e.createdAt?.seconds ?: 0L } }
            .logOnError(OperationType.LIST, "enquiries")
    }

    fun observePayments(isAdmin: Boolean, uid: String): Flow<List<PaymentRecord>> {
        val query = if (isAdmin) db.collection("payments")
        else db.collection("payments").whereEqualTo("employeeUid", uid)
        return query.snapshots()
            .map { it.toObjects(PaymentRecord::class.java, ESTIMATE).sortedByDescending { p -> p.createdAt?.seconds ?: 0L } }
            .logOnError(OperationType.LIST, "payments")
    }

    fun observeNotifications(isAdmin: Boolean, uid: String): Flow<List<AppNotification>> {
        val query = if (isAdmin) db.collection("notifications")
        else db.collection("notifications").whereEqualTo("recipientUid", uid)
        return query.snapshots()
            .map { it.toObjects(AppNotification::class.java, ESTIMATE).sortedByDescending { n -> n.createdAt?.seconds ?: 0L } }
            .logOnError(OperationType.LIST, "notifications")
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        db.collection("audit_logs").snapshots()
            .map { it.toObjects(AuditLog::class.java, ESTIMATE).sortedByDescending { l -> l.createdAt?.seconds ?: 0L } }
            .logOnError(OperationType.LIST, "audit_logs")

    fun observeBackups(): Flow<List<BackupRecord>> =
        db.collection("backups").snapshots()
            .map { it.toObjects(BackupRecord::class.java, ESTIMATE).sortedByDescending { b -> b.createdAt?.seconds ?: 0L } }
            .logOnError(OperationType.LIST, "backups")

    // --- Staff / Employee Management (Admin) ---

    suspend fun upsertStaffDirectory(
        actor: Member,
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
        existingLinkedUid: String = ""
    ): Result<Unit> {
        val normalizedEmail = email.trim().lowercase()
        val inviteKey = DateUtils.inviteKeyForEmail(normalizedEmail)
        return runSafe(OperationType.WRITE, "staff_directory/$inviteKey") {
            require(fullName.trim().length >= 2) { "Full name is required." }
            require(normalizedEmail.contains("@")) { "Enter a valid Google email address." }
            val ref = db.collection("staff_directory").document(inviteKey)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "staffCode" to staffCode.trim().take(30),
                    "fullName" to fullName.trim().take(100),
                    "username" to username.trim().take(50),
                    "email" to normalizedEmail.take(160),
                    "phone" to phone.trim().take(20),
                    "role" to role.name,
                    "designation" to designation.trim().take(80),
                    "fieldEmployee" to fieldEmployee,
                    "canGenerateAgreement" to canGenerateAgreement,
                    "canEditOwnVisits" to canEditOwnVisits,
                    "active" to active,
                    "linkedUid" to existingLinkedUid.take(128),
                    "notes" to notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val updates = mapOf(
                    "staffCode" to staffCode.trim().take(30),
                    "fullName" to fullName.trim().take(100),
                    "username" to username.trim().take(50),
                    "email" to normalizedEmail.take(160),
                    "phone" to phone.trim().take(20),
                    "role" to role.name,
                    "designation" to designation.trim().take(80),
                    "fieldEmployee" to fieldEmployee,
                    "canGenerateAgreement" to canGenerateAgreement,
                    "canEditOwnVisits" to canEditOwnVisits,
                    "active" to active,
                    "notes" to notes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            }
            if (existingLinkedUid.isNotBlank()) {
                try {
                    db.collection("members").document(existingLinkedUid).update(
                        mapOf(
                            "staffCode" to staffCode.trim().take(30),
                            "fullName" to fullName.trim().take(100),
                            "username" to username.trim().take(50),
                            "phone" to phone.trim().take(20),
                            "role" to role.name,
                            "designation" to designation.trim().take(80),
                            "fieldEmployee" to fieldEmployee,
                            "canGenerateAgreement" to canGenerateAgreement,
                            "canEditOwnVisits" to canEditOwnVisits,
                            "active" to active,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                    // Member doc might not be claimed yet
                }
            }
            writeAuditLogInternal(
                actor = actor,
                action = if (snap.exists()) "UPDATE_STAFF" else "CREATE_STAFF",
                entityType = "staff_directory",
                entityId = inviteKey,
                summary = "${if (snap.exists()) "Updated" else "Added"} ${role.label} $fullName ($staffCode)"
            )
        }
    }

    suspend fun deleteStaffDirectory(actor: Member, inviteKey: String, fullName: String): Result<Unit> =
        runSafe(OperationType.DELETE, "staff_directory/$inviteKey") {
            db.collection("staff_directory").document(inviteKey).delete().await()
            writeAuditLogInternal(actor, "DELETE_STAFF", "staff_directory", inviteKey, "Removed staff record $fullName")
        }

    suspend fun updateOrgSettings(
        actor: Member,
        orgName: String,
        publicName: String,
        contactPhone: String,
        officeStartHour: Int,
        officeStartMinute: Int
    ): Result<Unit> = runSafe(OperationType.UPDATE, "org_config/main") {
        db.collection("org_config").document("main").update(
            mapOf(
                "orgName" to orgName.trim().take(120),
                "publicName" to publicName.trim().take(100),
                "contactPhone" to contactPhone.trim().take(20),
                "officeStartHour" to officeStartHour.coerceIn(0, 23),
                "officeStartMinute" to officeStartMinute.coerceIn(0, 59),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeAuditLogInternal(actor, "UPDATE_ORG", "org_config", "main", "Updated company details / office start time")
    }

    // --- Customers ---

    suspend fun saveCustomer(
        actor: Member,
        existingId: String?,
        fullName: String,
        mobile: String,
        address: String,
        vehicleNumber: String,
        vehicleDetails: String,
        category: FinanceCategory,
        notes: String
    ): Result<String> {
        val uid = requireUid()
        val isCreate = existingId.isNullOrBlank()
        val docRef = if (isCreate) db.collection("customers").document()
        else db.collection("customers").document(existingId!!)
        return runSafe(if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path) {
            require(fullName.trim().length >= 2) { "Customer full name must be at least 2 characters." }
            require(mobile.trim().length >= 6) { "Enter a valid mobile number." }
            require(address.trim().length >= 2) { "Address is required." }
            if (isCreate) {
                docRef.set(
                    mapOf(
                        "fullName" to fullName.trim().take(120),
                        "mobile" to mobile.trim().take(20),
                        "address" to address.trim().take(400),
                        "vehicleNumber" to vehicleNumber.trim().take(40),
                        "vehicleDetails" to vehicleDetails.trim().take(300),
                        "category" to category.name,
                        "notes" to notes.trim().take(1000),
                        "createdByUid" to uid,
                        "createdByName" to actor.fullName.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                notifyAdminsInternal(
                    actor = actor,
                    type = "NEW_CUSTOMER",
                    title = "New Customer Added",
                    message = "${fullName.trim()} (${category.label}) added by ${actor.fullName}",
                    referenceId = docRef.id
                )
            } else {
                docRef.update(
                    mapOf(
                        "fullName" to fullName.trim().take(120),
                        "mobile" to mobile.trim().take(20),
                        "address" to address.trim().take(400),
                        "vehicleNumber" to vehicleNumber.trim().take(40),
                        "vehicleDetails" to vehicleDetails.trim().take(300),
                        "category" to category.name,
                        "notes" to notes.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLogInternal(
                actor = actor,
                action = if (isCreate) "CREATE_CUSTOMER" else "EDIT_CUSTOMER",
                entityType = "customers",
                entityId = docRef.id,
                summary = "${if (isCreate) "Added" else "Edited"} customer ${fullName.trim()}"
            )
            docRef.id
        }
    }

    suspend fun deleteCustomer(actor: Member, customer: Customer): Result<Unit> =
        runSafe(OperationType.DELETE, "customers/${customer.id}") {
            db.collection("customers").document(customer.id).delete().await()
            writeAuditLogInternal(actor, "DELETE_CUSTOMER", "customers", customer.id, "Deleted customer ${customer.fullName}")
        }

    // --- Agreement Drafts & Generated Agreements ---

    suspend fun saveAgreementDraft(
        actor: Member,
        draftId: String?,
        title: String,
        category: String,
        bodyText: String
    ): Result<String> {
        val uid = requireUid()
        val isCreate = draftId.isNullOrBlank()
        val ref = if (isCreate) db.collection("agreement_drafts").document()
        else db.collection("agreement_drafts").document(draftId!!)
        return runSafe(if (isCreate) OperationType.CREATE else OperationType.UPDATE, ref.path) {
            require(title.trim().length >= 2) { "Draft title is required." }
            require(bodyText.isNotBlank()) { "Agreement draft text cannot be empty." }
            if (isCreate) {
                ref.set(
                    mapOf(
                        "title" to title.trim().take(120),
                        "category" to category,
                        "bodyText" to bodyText.take(40000),
                        "updatedByUid" to uid,
                        "updatedByName" to actor.fullName.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to title.trim().take(120),
                        "category" to category,
                        "bodyText" to bodyText.take(40000),
                        "updatedByUid" to uid,
                        "updatedByName" to actor.fullName.take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLogInternal(
                actor,
                if (isCreate) "CREATE_DRAFT" else "EDIT_DRAFT",
                "agreement_drafts",
                ref.id,
                "${if (isCreate) "Created" else "Updated"} master agreement draft '${title.trim()}'"
            )
            ref.id
        }
    }

    suspend fun saveGeneratedAgreement(
        actor: Member,
        customerId: String,
        customerName: String,
        mobile: String,
        vehicleNumber: String,
        category: FinanceCategory,
        agreementDateKey: String,
        draftTitle: String,
        renderedText: String
    ): Result<Agreement> {
        val uid = requireUid()
        val ref = db.collection("agreements").document()
        return runSafe(OperationType.CREATE, ref.path) {
            ref.set(
                mapOf(
                    "customerId" to customerId,
                    "customerName" to customerName.trim().take(120),
                    "mobile" to mobile.trim().take(20),
                    "vehicleNumber" to vehicleNumber.trim().take(40),
                    "category" to category.name,
                    "agreementDateKey" to agreementDateKey,
                    "draftTitle" to draftTitle.trim().take(120),
                    "renderedText" to renderedText.take(50000),
                    "employeeUid" to uid,
                    "employeeName" to actor.fullName.take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            notifyAdminsInternal(
                actor,
                "AGREEMENT_GENERATED",
                "Agreement Generated",
                "Agreement for ${customerName.trim()} generated by ${actor.fullName}",
                ref.id
            )
            writeAuditLogInternal(
                actor,
                "GENERATE_AGREEMENT",
                "agreements",
                ref.id,
                "Generated agreement '$draftTitle' for ${customerName.trim()}"
            )
            ref.get().await().toObject(Agreement::class.java, ESTIMATE)
                ?: Agreement(
                    id = ref.id,
                    customerId = customerId,
                    customerName = customerName,
                    mobile = mobile,
                    vehicleNumber = vehicleNumber,
                    category = category.name,
                    agreementDateKey = agreementDateKey,
                    draftTitle = draftTitle,
                    renderedText = renderedText,
                    employeeUid = uid,
                    employeeName = actor.fullName
                )
        }
    }

    // --- Attendance IN / OUT ---

    suspend fun markAttendanceIn(actor: Member, orgConfig: OrgConfig?): Result<Unit> {
        val uid = requireUid()
        val dateKey = DateUtils.todayKey()
        val docId = "${uid}_$dateKey"
        val ref = db.collection("attendance").document(docId)
        return runSafe(OperationType.CREATE, ref.path) {
            val existing = ref.get().await()
            if (existing.exists()) {
                error("Attendance IN has already been marked for today.")
            }
            val startH = orgConfig?.officeStartHour?.toInt() ?: 10
            val startM = orgConfig?.officeStartMinute?.toInt() ?: 0
            val late = DateUtils.isLateArrival(startH, startM)
            val timeText = DateUtils.nowTimeText()
            ref.set(
                mapOf(
                    "employeeUid" to uid,
                    "employeeName" to actor.fullName.take(100),
                    "staffCode" to actor.staffCode.take(30),
                    "dateKey" to dateKey,
                    "inTime" to FieldValue.serverTimestamp(),
                    "inTimeText" to timeText,
                    "workingMinutes" to 0L,
                    "status" to AttendanceStatus.IN.name,
                    "lateArrival" to late,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            notifyAdminsInternal(
                actor,
                "ATTENDANCE_IN",
                "Employee IN",
                "${actor.fullName} marked IN at $timeText${if (late) " (Late)" else ""}",
                docId
            )
            writeAuditLogInternal(actor, "ATTENDANCE_IN", "attendance", docId, "Marked IN at $timeText")
        }
    }

    suspend fun markAttendanceOut(actor: Member, todayRecord: AttendanceRecord?): Result<Unit> {
        val uid = requireUid()
        val dateKey = DateUtils.todayKey()
        val docId = todayRecord?.id?.ifBlank { "${uid}_$dateKey" } ?: "${uid}_$dateKey"
        val ref = db.collection("attendance").document(docId)
        return runSafe(OperationType.UPDATE, ref.path) {
            if (todayRecord == null) error("Please mark IN first before marking OUT.")
            if (todayRecord.status != AttendanceStatus.IN.name) {
                error("OUT has already been recorded for today.")
            }
            val timeText = DateUtils.nowTimeText()
            val mins = DateUtils.computeWorkingMinutes(todayRecord.inTime)
            ref.update(
                mapOf(
                    "outTime" to FieldValue.serverTimestamp(),
                    "outTimeText" to timeText,
                    "workingMinutes" to mins,
                    "status" to AttendanceStatus.OUT.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            notifyAdminsInternal(
                actor,
                "ATTENDANCE_OUT",
                "Employee OUT",
                "${actor.fullName} marked OUT at $timeText (${DateUtils.formatWorkingDuration(mins)})",
                docId
            )
            writeAuditLogInternal(actor, "ATTENDANCE_OUT", "attendance", docId, "Marked OUT at $timeText")
        }
    }

    suspend fun correctAttendance(
        actor: Member,
        record: AttendanceRecord,
        inTimeText: String,
        outTimeText: String,
        workingMinutes: Long,
        lateArrival: Boolean,
        correctionNote: String
    ): Result<Unit> = runSafe(OperationType.UPDATE, "attendance/${record.id}") {
        require(correctionNote.trim().length >= 3) { "Please provide an audit reason for this correction." }
        db.collection("attendance").document(record.id).update(
            mapOf(
                "inTimeText" to inTimeText.trim().take(30),
                "outTimeText" to outTimeText.trim().take(30),
                "workingMinutes" to workingMinutes.coerceIn(0L, 1440L),
                "status" to AttendanceStatus.CORRECTED.name,
                "lateArrival" to lateArrival,
                "correctionNote" to correctionNote.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeAuditLogInternal(
            actor,
            "CORRECT_ATTENDANCE",
            "attendance",
            record.id,
            "Corrected ${record.employeeName} (${record.dateKey}): ${correctionNote.trim()}"
        )
    }

    // --- Marketing Field Visits ---

    suspend fun saveMarketingVisit(
        actor: Member,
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
        photoSizeBytes: Long
    ): Result<String> {
        val uid = requireUid()
        val isCreate = existingId.isNullOrBlank()
        val ref = if (isCreate) db.collection("marketing_visits").document()
        else db.collection("marketing_visits").document(existingId!!)
        return runSafe(if (isCreate) OperationType.CREATE else OperationType.UPDATE, ref.path) {
            require(shopName.trim().length >= 2) { "Shop / business name is required." }
            require(area.trim().length >= 2) { "Area / locality is required." }
            require(address.trim().length >= 2) { "Address or landmark is required." }
            require(purpose.trim().length >= 2) { "Visit purpose is required." }
            if (mobile.isNotBlank() && !mobileConsent) {
                error("Please confirm customer consent before saving their mobile number.")
            }
            val safeMobile = if (mobileConsent) mobile.trim().take(20) else ""
            if (isCreate) {
                val timeText = DateUtils.nowTimeText()
                val dateKey = DateUtils.todayKey()
                val payload = mutableMapOf<String, Any>(
                    "employeeUid" to uid,
                    "employeeName" to actor.fullName.take(100),
                    "staffCode" to actor.staffCode.take(30),
                    "shopName" to shopName.trim().take(140),
                    "contactPerson" to contactPerson.trim().take(100),
                    "mobile" to safeMobile,
                    "mobileConsent" to mobileConsent,
                    "area" to area.trim().take(100),
                    "address" to address.trim().take(400),
                    "visitDateKey" to dateKey,
                    "visitTimeText" to timeText,
                    "purpose" to purpose.trim().take(200),
                    "discussionNotes" to discussionNotes.trim().take(1500),
                    "followUpRequired" to followUpRequired,
                    "followUpDateKey" to if (followUpRequired) followUpDateKey.trim().take(12) else "",
                    "photoBase64" to photoBase64,
                    "photoMime" to if (photoBase64.isNotBlank()) photoMime.ifBlank { "image/jpeg" } else "",
                    "photoSizeBytes" to if (photoBase64.isNotBlank()) photoSizeBytes.coerceIn(0L, 350000L) else 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                notifyAdminsInternal(
                    actor,
                    "MARKETING_VISIT",
                    "New Marketing Visit",
                    "${actor.fullName} visited ${shopName.trim()} (${area.trim()}) at $timeText",
                    ref.id
                )
                if (photoBase64.isNotBlank()) {
                    notifyAdminsInternal(
                        actor,
                        "VISIT_PHOTO",
                        "Marketing Photo Uploaded",
                        "Photo uploaded for ${shopName.trim()} by ${actor.fullName}",
                        ref.id
                    )
                }
            } else {
                val updates = mapOf(
                    "shopName" to shopName.trim().take(140),
                    "contactPerson" to contactPerson.trim().take(100),
                    "mobile" to safeMobile,
                    "mobileConsent" to mobileConsent,
                    "area" to area.trim().take(100),
                    "address" to address.trim().take(400),
                    "purpose" to purpose.trim().take(200),
                    "discussionNotes" to discussionNotes.trim().take(1500),
                    "followUpRequired" to followUpRequired,
                    "followUpDateKey" to if (followUpRequired) followUpDateKey.trim().take(12) else "",
                    "photoBase64" to photoBase64,
                    "photoMime" to if (photoBase64.isNotBlank()) photoMime.ifBlank { "image/jpeg" } else "",
                    "photoSizeBytes" to if (photoBase64.isNotBlank()) photoSizeBytes.coerceIn(0L, 350000L) else 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            }
            writeAuditLogInternal(
                actor,
                if (isCreate) "CREATE_VISIT" else "EDIT_VISIT",
                "marketing_visits",
                ref.id,
                "${if (isCreate) "Submitted" else "Updated"} marketing visit at ${shopName.trim()} ($area)"
            )
            ref.id
        }
    }

    suspend fun deleteMarketingVisit(actor: Member, visit: MarketingVisit): Result<Unit> =
        runSafe(OperationType.DELETE, "marketing_visits/${visit.id}") {
            db.collection("marketing_visits").document(visit.id).delete().await()
            writeAuditLogInternal(actor, "DELETE_VISIT", "marketing_visits", visit.id, "Deleted visit ${visit.shopName}")
        }

    // --- Enquiries ---

    suspend fun saveEnquiry(
        actor: Member,
        customerName: String,
        mobile: String,
        category: FinanceCategory,
        followUpDateKey: String,
        notes: String,
        assignedToUid: String,
        assignedToName: String
    ): Result<String> {
        val uid = requireUid()
        val ref = db.collection("enquiries").document()
        return runSafe(OperationType.CREATE, ref.path) {
            require(customerName.trim().length >= 2) { "Customer name is required." }
            require(mobile.trim().length >= 6) { "Enter a valid mobile number." }
            ref.set(
                mapOf(
                    "customerName" to customerName.trim().take(120),
                    "mobile" to mobile.trim().take(20),
                    "serviceCategory" to category.name,
                    "enquiryDateKey" to DateUtils.todayKey(),
                    "followUpDateKey" to followUpDateKey.trim().take(12),
                    "notes" to notes.trim().take(1000),
                    "assignedToUid" to assignedToUid.take(128),
                    "assignedToName" to assignedToName.take(100),
                    "employeeUid" to uid,
                    "status" to EnquiryStatus.NEW.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            notifyAdminsInternal(
                actor,
                "NEW_ENQUIRY",
                "New Enquiry Submitted",
                "${customerName.trim()} (${category.label}) submitted by ${actor.fullName}",
                ref.id
            )
            if (assignedToUid.isNotBlank() && assignedToUid != uid) {
                notifyUserInternal(
                    actor,
                    assignedToUid,
                    "ENQUIRY_ASSIGNED",
                    "Enquiry Assigned to You",
                    "${customerName.trim()} — ${category.label}. Follow-up: ${followUpDateKey.ifBlank { "TBD" }}",
                    ref.id
                )
            }
            writeAuditLogInternal(actor, "CREATE_ENQUIRY", "enquiries", ref.id, "Added enquiry for ${customerName.trim()}")
            ref.id
        }
    }

    suspend fun updateEnquiryStatus(
        actor: Member,
        enquiry: Enquiry,
        status: EnquiryStatus,
        notes: String,
        followUpDateKey: String
    ): Result<Unit> = runSafe(OperationType.UPDATE, "enquiries/${enquiry.id}") {
        db.collection("enquiries").document(enquiry.id).update(
            mapOf(
                "status" to status.name,
                "notes" to notes.trim().take(1000),
                "followUpDateKey" to followUpDateKey.trim().take(12),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeAuditLogInternal(actor, "UPDATE_ENQUIRY", "enquiries", enquiry.id, "Updated ${enquiry.customerName} status to ${status.label}")
    }

    suspend fun deleteEnquiry(actor: Member, enquiry: Enquiry): Result<Unit> =
        runSafe(OperationType.DELETE, "enquiries/${enquiry.id}") {
            db.collection("enquiries").document(enquiry.id).delete().await()
            writeAuditLogInternal(actor, "DELETE_ENQUIRY", "enquiries", enquiry.id, "Deleted enquiry ${enquiry.customerName}")
        }

    // --- Payments & Receipts ---

    suspend fun recordPayment(
        actor: Member,
        customerId: String,
        customerName: String,
        mobile: String,
        amountReceived: Double,
        paymentDateKey: String,
        paymentMode: PaymentMode,
        referenceNo: String,
        notes: String,
        currentCountHint: Int
    ): Result<PaymentRecord> {
        val uid = requireUid()
        val ref = db.collection("payments").document()
        val receiptNo = DateUtils.generateReceiptNo(currentCountHint)
        val initialStatus = if (actor.isAdminRole) VerificationStatus.VERIFIED.name else VerificationStatus.PENDING.name
        return runSafe(OperationType.CREATE, ref.path) {
            require(customerName.trim().length >= 2) { "Select or enter customer name." }
            require(mobile.trim().length >= 6) { "Enter a valid mobile number." }
            require(amountReceived > 0 && amountReceived <= 100_000_000) { "Enter a valid amount received." }
            ref.set(
                mapOf(
                    "receiptNo" to receiptNo,
                    "customerId" to customerId,
                    "customerName" to customerName.trim().take(120),
                    "mobile" to mobile.trim().take(20),
                    "amountReceived" to amountReceived,
                    "paymentDateKey" to paymentDateKey.ifBlank { DateUtils.todayKey() },
                    "paymentMode" to paymentMode.name,
                    "referenceNo" to referenceNo.trim().take(100),
                    "notes" to notes.trim().take(1000),
                    "employeeUid" to uid,
                    "employeeName" to actor.fullName.take(100),
                    "verificationStatus" to initialStatus,
                    "verifiedByName" to if (actor.isAdminRole) actor.fullName.take(100) else "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            notifyAdminsInternal(
                actor,
                "PAYMENT_ENTRY",
                "Payment Entry Submitted",
                "${DateUtils.formatInr(amountReceived)} (${paymentMode.label}) from ${customerName.trim()} by ${actor.fullName}",
                ref.id
            )
            writeAuditLogInternal(
                actor,
                "RECORD_PAYMENT",
                "payments",
                ref.id,
                "Recorded payment $receiptNo: ${DateUtils.formatInr(amountReceived)} from ${customerName.trim()}"
            )
            ref.get().await().toObject(PaymentRecord::class.java, ESTIMATE)
                ?: PaymentRecord(
                    id = ref.id,
                    receiptNo = receiptNo,
                    customerId = customerId,
                    customerName = customerName,
                    mobile = mobile,
                    amountReceived = amountReceived,
                    paymentDateKey = paymentDateKey,
                    paymentMode = paymentMode.name,
                    referenceNo = referenceNo,
                    notes = notes,
                    employeeUid = uid,
                    employeeName = actor.fullName,
                    verificationStatus = initialStatus
                )
        }
    }

    suspend fun verifyPayment(
        actor: Member,
        payment: PaymentRecord,
        status: VerificationStatus
    ): Result<Unit> = runSafe(OperationType.UPDATE, "payments/${payment.id}") {
        db.collection("payments").document(payment.id).update(
            mapOf(
                "verificationStatus" to status.name,
                "verifiedByName" to actor.fullName.take(100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeAuditLogInternal(
            actor,
            "VERIFY_PAYMENT",
            "payments",
            payment.id,
            "Marked receipt ${payment.receiptNo} as ${status.label}"
        )
    }

    suspend fun deletePayment(actor: Member, payment: PaymentRecord): Result<Unit> =
        runSafe(OperationType.DELETE, "payments/${payment.id}") {
            db.collection("payments").document(payment.id).delete().await()
            writeAuditLogInternal(actor, "DELETE_PAYMENT", "payments", payment.id, "Deleted payment ${payment.receiptNo}")
        }

    // --- Notifications ---

    suspend fun markNotificationRead(notifId: String): Result<Unit> =
        runSafe(OperationType.UPDATE, "notifications/$notifId") {
            db.collection("notifications").document(notifId).update(
                mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    // --- Backup Export & Restore (Admin only) ---

    suspend fun exportBackupJson(actor: Member): Result<Pair<String, String>> =
        runSafe(OperationType.GET, "backups") {
            val collections = listOf(
                "customers",
                "agreement_drafts",
                "agreements",
                "attendance",
                "marketing_visits",
                "enquiries",
                "payments",
                "staff_directory"
            )
            val root = JSONObject()
            val label = DateUtils.generateBackupLabel()
            root.put("backupLabel", label)
            root.put("orgName", COMPANY_NAME)
            root.put("exportedAt", DateUtils.todayKey() + " " + DateUtils.nowTimeText())
            var totalRecords = 0
            for (col in collections) {
                val snap = db.collection(col).get().await()
                val arr = JSONArray()
                snap.documents.forEach { doc ->
                    val obj = JSONObject()
                    obj.put("_docId", doc.id)
                    doc.data?.forEach { (k, v) ->
                        when (v) {
                            is com.google.firebase.Timestamp -> obj.put(k, v.seconds)
                            else -> obj.put(k, v)
                        }
                    }
                    arr.put(obj)
                    totalRecords++
                }
                root.put(col, arr)
            }
            val backupRef = db.collection("backups").document()
            backupRef.set(
                mapOf(
                    "backupLabel" to label,
                    "action" to "EXPORT",
                    "recordCount" to totalRecords.toLong(),
                    "actorUid" to actor.uid,
                    "actorName" to actor.fullName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLogInternal(actor, "BACKUP_EXPORT", "backups", backupRef.id, "Exported $totalRecords records ($label)")
            label to root.toString(2)
        }

    suspend fun restoreBackupJson(actor: Member, jsonString: String): Result<Int> =
        runSafe(OperationType.WRITE, "backups") {
            val root = JSONObject(jsonString)
            var restored = 0
            val customers = root.optJSONArray("customers")
            if (customers != null) {
                for (i in 0 until customers.length()) {
                    val o = customers.getJSONObject(i)
                    val docId = o.optString("_docId").ifBlank { db.collection("customers").document().id }
                    db.collection("customers").document(docId).set(
                        mapOf(
                            "fullName" to o.optString("fullName", "Restored Customer").take(120),
                            "mobile" to o.optString("mobile", "0000000000").take(20),
                            "address" to o.optString("address", "N/A").take(400),
                            "vehicleNumber" to o.optString("vehicleNumber", "").take(40),
                            "vehicleDetails" to o.optString("vehicleDetails", "").take(300),
                            "category" to FinanceCategory.fromRaw(o.optString("category")).name,
                            "notes" to o.optString("notes", "").take(1000),
                            "createdByUid" to actor.uid,
                            "createdByName" to actor.fullName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    restored++
                }
            }
            val drafts = root.optJSONArray("agreement_drafts")
            if (drafts != null) {
                for (i in 0 until drafts.length()) {
                    val o = drafts.getJSONObject(i)
                    val docId = o.optString("_docId").ifBlank { db.collection("agreement_drafts").document().id }
                    db.collection("agreement_drafts").document(docId).set(
                        mapOf(
                            "title" to o.optString("title", "Restored Draft").take(120),
                            "category" to o.optString("category", "ALL"),
                            "bodyText" to o.optString("bodyText", "").ifBlank { " " }.take(40000),
                            "updatedByUid" to actor.uid,
                            "updatedByName" to actor.fullName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    restored++
                }
            }
            val ref = db.collection("backups").document()
            ref.set(
                mapOf(
                    "backupLabel" to DateUtils.generateBackupLabel(),
                    "action" to "RESTORE",
                    "recordCount" to restored.toLong(),
                    "actorUid" to actor.uid,
                    "actorName" to actor.fullName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLogInternal(actor, "BACKUP_RESTORE", "backups", ref.id, "Restored $restored records from JSON backup")
            restored
        }

    // --- Internal Helpers ---

    private suspend fun notifyAdminsInternal(
        actor: Member,
        type: String,
        title: String,
        message: String,
        referenceId: String
    ) {
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "type" to type,
                    "title" to title.take(120),
                    "message" to message.take(500),
                    "employeeUid" to actor.uid,
                    "employeeName" to actor.fullName.take(100),
                    "recipientRole" to UserRole.ADMIN.name,
                    "recipientUid" to "",
                    "referenceId" to referenceId,
                    "eventTimeText" to "${DateUtils.formatDateKey(DateUtils.todayKey())} · ${DateUtils.nowTimeText()}",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Notification delivery must not break core business writes
        }
    }

    private suspend fun notifyUserInternal(
        actor: Member,
        recipientUid: String,
        type: String,
        title: String,
        message: String,
        referenceId: String
    ) {
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "type" to type,
                    "title" to title.take(120),
                    "message" to message.take(500),
                    "employeeUid" to actor.uid,
                    "employeeName" to actor.fullName.take(100),
                    "recipientRole" to UserRole.EMPLOYEE.name,
                    "recipientUid" to recipientUid,
                    "referenceId" to referenceId,
                    "eventTimeText" to "${DateUtils.formatDateKey(DateUtils.todayKey())} · ${DateUtils.nowTimeText()}",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    private suspend fun writeAuditLogInternal(
        actor: Member,
        action: String,
        entityType: String,
        entityId: String,
        summary: String
    ) {
        try {
            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to actor.uid,
                    "actorName" to actor.fullName.take(100),
                    "actorRole" to actor.role,
                    "action" to action.take(80),
                    "entityType" to entityType.take(50),
                    "entityId" to entityId.take(128),
                    "summary" to summary.take(600),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    private suspend fun <T> runSafe(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    private fun <T> Flow<T>.logOnError(op: OperationType, path: String): Flow<T> = catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        if (auth.currentUser != null) {
            handleFirestoreError(fsError ?: error, op, path)
        }
        throw error
    }
}
