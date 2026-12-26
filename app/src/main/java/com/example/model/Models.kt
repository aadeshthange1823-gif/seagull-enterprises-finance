package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val COMPANY_NAME = "SEAGULL ENTERPRISES PRIVATE FINANCE"
const val COMPANY_PUBLIC_NAME = "SANTOSH . S. HARCHANDE"
const val COMPANY_CONTACT = "9867365562"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage(val label: String) {
    ENGLISH("English"),
    MARATHI("English + मराठी")
}

enum class UserRole(val label: String) {
    ADMIN("Admin"),
    EMPLOYEE("Employee");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: EMPLOYEE
    }
}

enum class FinanceCategory(val label: String, val marathiLabel: String) {
    VEHICLE_MORTGAGE("Vehicle Mortgage Finance", "वाहन तारण फायनान्स"),
    PROPERTY_LOCK_KEY("Property Lock & Key Finance", "प्रॉपर्टी लॉक अँड की फायनान्स"),
    PERSONAL_FINANCE("Personal Finance", "पर्सनल फायनान्स"),
    PRIVATE_FINANCE("Private Finance", "प्रायव्हेट फायनान्स");

    companion object {
        fun fromRaw(raw: String?): FinanceCategory =
            entries.firstOrNull { it.name == raw } ?: PRIVATE_FINANCE
    }
}

enum class EnquiryStatus(val label: String, val marathiLabel: String) {
    NEW("New", "नवीन"),
    FOLLOW_UP("Follow-up", "फॉलो-अप"),
    CONVERTED("Converted", "रूपांतरित"),
    NOT_INTERESTED("Not Interested", "स्वारस्य नाही");

    companion object {
        fun fromRaw(raw: String?): EnquiryStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): PaymentMode =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class VerificationStatus(val label: String) {
    PENDING("Pending"),
    VERIFIED("Verified"),
    FLAGGED("Flagged");

    companion object {
        fun fromRaw(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AttendanceStatus(val label: String) {
    IN("IN"),
    OUT("OUT"),
    CORRECTED("Corrected");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: IN
    }
}

@Keep
@IgnoreExtraProperties
data class OrgConfig(
    @DocumentId val id: String = "",
    val orgName: String = COMPANY_NAME,
    val publicName: String = COMPANY_PUBLIC_NAME,
    val contactPhone: String = COMPANY_CONTACT,
    val ownerUid: String = "",
    val ownerEmail: String = "",
    val setupComplete: Boolean = false,
    val officeStartHour: Long = 10L,
    val officeStartMinute: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Member(
    @DocumentId val id: String = "",
    val uid: String = "",
    val inviteKey: String = "",
    val staffCode: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.EMPLOYEE.name,
    val designation: String = "",
    val fieldEmployee: Boolean = false,
    val canGenerateAgreement: Boolean = false,
    val canEditOwnVisits: Boolean = true,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isAdminRole: Boolean get() = UserRole.fromRaw(role) == UserRole.ADMIN
}

@Keep
@IgnoreExtraProperties
data class StaffDirectoryEntry(
    @DocumentId val id: String = "",
    val staffCode: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.EMPLOYEE.name,
    val designation: String = "",
    val fieldEmployee: Boolean = false,
    val canGenerateAgreement: Boolean = false,
    val canEditOwnVisits: Boolean = true,
    val active: Boolean = true,
    val linkedUid: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isAdminRole: Boolean get() = UserRole.fromRaw(role) == UserRole.ADMIN
}

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val mobile: String = "",
    val address: String = "",
    val vehicleNumber: String = "",
    val vehicleDetails: String = "",
    val category: String = FinanceCategory.PRIVATE_FINANCE.name,
    val notes: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgreementDraft(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "ALL",
    val bodyText: String = "",
    val updatedByUid: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Agreement(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val mobile: String = "",
    val vehicleNumber: String = "",
    val category: String = FinanceCategory.PRIVATE_FINANCE.name,
    val agreementDateKey: String = "",
    val draftTitle: String = "",
    val renderedText: String = "",
    val employeeUid: String = "",
    val employeeName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val employeeUid: String = "",
    val employeeName: String = "",
    val staffCode: String = "",
    val dateKey: String = "",
    @ServerTimestamp val inTime: Timestamp? = null,
    @ServerTimestamp val outTime: Timestamp? = null,
    val inTimeText: String = "",
    val outTimeText: String = "",
    val workingMinutes: Long = 0L,
    val status: String = AttendanceStatus.IN.name,
    val lateArrival: Boolean = false,
    val correctionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketingVisit(
    @DocumentId val id: String = "",
    val employeeUid: String = "",
    val employeeName: String = "",
    val staffCode: String = "",
    val shopName: String = "",
    val contactPerson: String = "",
    val mobile: String = "",
    val mobileConsent: Boolean = false,
    val area: String = "",
    val address: String = "",
    val visitDateKey: String = "",
    val visitTimeText: String = "",
    val purpose: String = "",
    val discussionNotes: String = "",
    val followUpRequired: Boolean = false,
    val followUpDateKey: String = "",
    val photoBase64: String = "",
    val photoMime: String = "",
    val photoSizeBytes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Enquiry(
    @DocumentId val id: String = "",
    val customerName: String = "",
    val mobile: String = "",
    val serviceCategory: String = FinanceCategory.PRIVATE_FINANCE.name,
    val enquiryDateKey: String = "",
    val followUpDateKey: String = "",
    val notes: String = "",
    val assignedToUid: String = "",
    val assignedToName: String = "",
    val employeeUid: String = "",
    val status: String = EnquiryStatus.NEW.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val receiptNo: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val mobile: String = "",
    val amountReceived: Double = 0.0,
    val paymentDateKey: String = "",
    val paymentMode: String = PaymentMode.CASH.name,
    val referenceNo: String = "",
    val notes: String = "",
    val employeeUid: String = "",
    val employeeName: String = "",
    val verificationStatus: String = VerificationStatus.PENDING.name,
    val verifiedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val type: String = "",
    val title: String = "",
    val message: String = "",
    val employeeUid: String = "",
    val employeeName: String = "",
    val recipientRole: String = UserRole.ADMIN.name,
    val recipientUid: String = "",
    val referenceId: String = "",
    val eventTimeText: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = UserRole.EMPLOYEE.name,
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BackupRecord(
    @DocumentId val id: String = "",
    val backupLabel: String = "",
    val action: String = "EXPORT",
    val recordCount: Long = 0L,
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class DraftPreviewPayload(
    val customerId: String,
    val customerName: String,
    val mobile: String,
    val vehicleNumber: String,
    val category: FinanceCategory,
    val agreementDateKey: String,
    val draftTitle: String,
    val renderedText: String
)
