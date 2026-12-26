package com.example.model

data class LocalizedLabels(
    val isMarathi: Boolean
) {
    fun t(en: String, mr: String): String = if (isMarathi) "$en · $mr" else en

    val dashboard get() = t("Dashboard", "डॅशबोर्ड")
    val customers get() = t("Customers", "ग्राहक")
    val marketing get() = t("Marketing", "मार्केटिंग")
    val attendance get() = t("Attendance", "हजेरी")
    val more get() = t("More", "इतर")
    val todaysMarketing get() = t("Today's Marketing Visits", "आजच्या मार्केटिंग भेटी")
    val enquiries get() = t("Enquiries", "चौकशी")
    val agreements get() = t("Agreements", "करारनामा")
    val payments get() = t("Payments", "पेमेंट")
    val receipts get() = t("Receipts", "पावत्या")
    val reports get() = t("Reports", "अहवाल")
    val notifications get() = t("Notifications", "सूचना")
    val employees get() = t("Employees", "कर्मचारी")
    val backup get() = t("Backup & Audit", "बॅकअप व ऑडिट")
    val settings get() = t("Settings", "सेटिंग्ज")
    val markIn get() = t("MARK IN", "हजेरी IN")
    val markOut get() = t("MARK OUT", "हजेरी OUT")
    val addCustomer get() = t("Add Customer", "नवीन ग्राहक")
    val addVisit get() = t("Add Visit", "नवीन भेट")
    val addEnquiry get() = t("New Enquiry", "नवीन चौकशी")
    val recordPayment get() = t("Record Payment", "पेमेंट नोंदवा")
    val followUps get() = t("Pending Follow-ups", "प्रलंबित फॉलो-अप")
    val save get() = t("Save", "जतन करा")
    val cancel get() = t("Cancel", "रद्द करा")
    val delete get() = t("Delete", "हटवा")
    val edit get() = t("Edit", "बदला")
    val exportPdf get() = t("Export PDF", "PDF डाउनलोड")
    val exportCsv get() = t("Export Excel", "Excel (CSV)")
    val print get() = t("Print", "प्रिंट")
    val share get() = t("Share", "शेअर")
    val signOut get() = t("Sign Out", "बाहेर पडा")
}
