package com.rafto.app.domain.model

import kotlinx.serialization.Serializable

enum class UserRole { OWNER, DRIVER }

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिंदी")
}

enum class SyncStatus { SYNCED, PENDING_UPLOAD, CONFLICT }

enum class TripStatus(val labelEn: String, val labelHi: String) {
    PLANNED("Planned", "नियोजित"),
    STARTED("Started", "शुरू"),
    IN_PROGRESS("In Progress", "रास्ते में"),
    COMPLETED("Completed", "पूर्ण"),
    CANCELLED("Cancelled", "रद्द")
}

enum class CashbookEntryType { INCOME, EXPENSE }

enum class CashbookCategory(val isIncome: Boolean, val labelEn: String, val labelHi: String) {
    TRIP_INCOME(true, "Trip Income", "ट्रिप आय"),
    ADVANCE_RECEIVED(true, "Advance Received", "एडवांस प्राप्त"),
    REMAINING_FREIGHT(true, "Remaining Freight", "बाकी भाड़ा"),
    OTHER_INCOME(true, "Other Income", "अन्य आय"),
    DIESEL(false, "Diesel", "डीज़ल"),
    TOLL(false, "Toll", "टोल"),
    PARKING(false, "Parking", "पार्किंग"),
    FOOD(false, "Food", "भोजन"),
    LOADING_UNLOADING(false, "Loading & Unloading", "लोडिंग / अनलोडिंग"),
    REPAIR(false, "Repair", "मरम्मत"),
    MAINTENANCE(false, "Maintenance", "रखरखाव"),
    DRIVER_SALARY(false, "Driver Salary", "ड्राइवर वेतन"),
    INSURANCE(false, "Insurance", "बीमा"),
    OTHER_EXPENSE(false, "Other Expense", "अन्य खर्च")
}

enum class PaymentMethod(val labelEn: String, val labelHi: String) {
    CASH("Cash", "नकद"),
    UPI("UPI", "UPI"),
    BANK_TRANSFER("Bank Transfer", "बैंक ट्रांसफर"),
    OTHER("Other", "अन्य")
}

enum class DocumentType(val labelEn: String, val labelHi: String) {
    RC("RC", "आरसी (RC)"),
    INSURANCE("Insurance", "बीमा"),
    PUC("PUC", "पीयूसी (PUC)"),
    FITNESS("Fitness Certificate", "फिटनेस प्रमाणपत्र"),
    PERMIT("National/State Permit", "परमिट"),
    DRIVING_LICENCE("Driving Licence", "ड्राइविंग लाइसेंस"),
    LOAN("Loan Document", "लोन दस्तावेज़"),
    TAX_RECEIPT("Tax Receipt", "टैक्स रसीद"),
    OTHER("Other", "अन्य")
}

enum class ServiceType(val labelEn: String, val labelHi: String) {
    ENGINE_OIL("Engine Oil Change", "इंजन ऑयल"),
    TYRE("Tyre Replacement", "टायर बदलना"),
    BATTERY("Battery Replacement", "बैटरी बदलना"),
    BRAKE("Brake Service", "ब्रेक सर्विस"),
    GENERAL_SERVICE("General Servicing", "सामान्य सर्विस"),
    REPAIR("Vehicle Repair", "वाहन मरम्मत"),
    SPARE_PARTS("Spare Parts", "स्पेयर पार्ट्स")
}

enum class InterestRateType { FIXED, FLOATING }

enum class AttendanceStatus { PRESENT, ABSENT, HALF_DAY }

enum class SalaryEntryType { SALARY, ADVANCE, ADVANCE_DEDUCTION, BONUS }

@Serializable
data class DriverPermissions(
    val canViewAllTrips: Boolean = false,
    val canViewAllCustomers: Boolean = false,
    val canShareStatements: Boolean = false,
    val canViewLoans: Boolean = false,
    val canEditClosedDay: Boolean = false,
    val canShareGps: Boolean = true
)
