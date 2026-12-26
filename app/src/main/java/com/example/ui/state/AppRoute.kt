package com.example.ui.state

sealed class AppRoute(val routeId: String) {
    data object Dashboard : AppRoute("dashboard")
    data object Customers : AppRoute("customers")
    data class CustomerDetail(val customerId: String) : AppRoute("customer_detail")
    data object Enquiries : AppRoute("enquiries")
    data object AgreementDraft : AppRoute("agreement_draft")
    data object AgreementPreview : AppRoute("agreement_preview")
    data object Attendance : AppRoute("attendance")
    data object MarketingVisits : AppRoute("marketing_visits")
    data class MarketingVisitDetail(val visitId: String) : AppRoute("marketing_visit_detail")
    data object Payments : AppRoute("payments")
    data class ReceiptDetail(val paymentId: String) : AppRoute("receipt_detail")
    data object Reports : AppRoute("reports")
    data object Notifications : AppRoute("notifications")
    data object Employees : AppRoute("employees")
    data object Backup : AppRoute("backup")
    data object Settings : AppRoute("settings")
    data object MoreHub : AppRoute("more_hub")
}
