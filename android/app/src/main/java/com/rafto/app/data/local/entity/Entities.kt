package com.rafto.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rafto.app.domain.model.*
import java.util.UUID

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val registrationNumber: String,
    val brand: String,
    val model: String,
    val category: String = "Goods Carrier",
    val engineNumber: String = "",
    val chassisNumber: String = "",
    val registrationDate: String = "",
    val purchaseDate: String = "",
    val purchasePrice: Double = 0.0,
    val downPayment: Double = 0.0,
    val loanAmount: Double = 0.0,
    val loanProvider: String = "",
    val interestRate: Double = 0.0,
    val loanTenureMonths: Int = 0,
    val monthlyEmi: Double = 0.0,
    val currentOdometer: Long = 0L,
    val photoUrisJson: String = "[]",
    val isActive: Boolean = true,
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val idempotencyKey: String = UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "drivers")
data class DriverEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val name: String,
    val mobile: String,
    val address: String = "",
    val licenceNumber: String = "",
    val licenceExpiry: String = "",
    val assignedVehicleId: String? = null,
    val joiningDate: String = "",
    val monthlySalary: Double = 0.0,
    val advanceBalance: Double = 0.0,
    val isActive: Boolean = true,
    val permissionsJson: String = "{}",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val idempotencyKey: String = UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "driver_attendance")
data class AttendanceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val driverId: String,
    val vehicleId: String? = null,
    val attendanceDate: String,
    val checkInTime: Long? = null,
    val checkOutTime: Long? = null,
    val workingHours: Double = 0.0,
    val status: AttendanceStatus = AttendanceStatus.PRESENT,
    val notes: String = "",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "driver_salary_ledger")
data class SalaryLedgerEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val driverId: String,
    val entryDate: String,
    val entryType: SalaryEntryType,
    val amount: Double,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val notes: String = "",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val name: String,
    val mobile: String,
    val address: String = "",
    val businessName: String = "",
    val paymentDueDate: String = "",
    val notes: String = "",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val idempotencyKey: String = UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val vehicleId: String,
    val driverId: String? = null,
    val customerId: String? = null,
    val tripCode: String,
    val tripDate: String, // YYYY-MM-DD
    val startTime: Long? = null,
    val endTime: Long? = null,
    val pickupLocation: String,
    val destination: String,
    val customerName: String,
    val customerContact: String = "",
    val goodsType: String,
    val goodsWeightKg: Double = 0.0,
    val freightAmount: Double = 0.0,
    val advancePayment: Double = 0.0,
    val remainingPayment: Double = 0.0,
    val startOdometer: Long = 0L,
    val endOdometer: Long = 0L,
    val totalKm: Long = 0L,
    val status: TripStatus = TripStatus.PLANNED,
    val deliveryReceiptUri: String = "",
    val notes: String = "",
    val photoUrisJson: String = "[]",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val idempotencyKey: String = UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "fuel_logs")
data class FuelLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val vehicleId: String,
    val driverId: String? = null,
    val tripId: String? = null,
    val fuelDate: String,
    val pumpName: String = "",
    val litres: Double,
    val pricePerLitre: Double,
    val totalAmount: Double,
    val odometerReading: Long,
    val isFullTank: Boolean = true,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val billPhotoUri: String = "",
    val notes: String = "",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val idempotencyKey: String = UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "cashbook_entries")
data class CashbookEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val vehicleId: String? = null,
    val driverId: String? = null,
    val tripId: String? = null,
    val customerId: String? = null,
    val entryDate: String,
    val entryType: CashbookEntryType,
    val category: CashbookCategory,
    val amount: Double,
    val paymentMethod: PaymentMethod,
    val isTripSettlementPart: Boolean = false,
    val billPhotoUri: String = "",
    val notes: String = "",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val idempotencyKey: String = UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val vehicleId: String,
    val financeCompany: String,
    val originalAmount: Double,
    val interestRate: Double,
    val rateType: InterestRateType = InterestRateType.FIXED,
    val tenureMonths: Int,
    val emiAmount: Double,
    val emiDueDay: Int,
    val startDate: String,
    val totalInstalments: Int,
    val paidInstalments: Int = 0,
    val lenderConfirmedBalance: Double? = null,
    val lenderConfirmedAt: String? = null,
    val documentUrisJson: String = "[]",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "emi_payments")
data class EmiPaymentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val loanId: String,
    val instalmentNumber: Int,
    val dueDate: String,
    val paidDate: String? = null,
    val amountPaid: Double,
    val paymentMethod: PaymentMethod = PaymentMethod.BANK_TRANSFER,
    val isPaid: Boolean = false,
    val receiptUri: String = "",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val vehicleId: String? = null,
    val driverId: String? = null,
    val docType: DocumentType,
    val title: String,
    val docNumber: String = "",
    val issueDate: String = "",
    val expiryDate: String = "",
    val fileUri: String = "",
    val mimeType: String = "application/pdf",
    val reminderDaysBefore: Int = 30,
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "maintenance_logs")
data class MaintenanceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val vehicleId: String,
    val driverId: String? = null,
    val serviceDate: String,
    val serviceType: ServiceType,
    val odometerAtService: Long = 0L,
    val cost: Double = 0.0,
    val sparePartsDetails: String = "",
    val serviceCentreName: String = "",
    val serviceCentrePhone: String = "",
    val nextServiceDate: String = "",
    val nextServiceOdometer: Long? = null,
    val billPhotoUri: String = "",
    val notes: String = "",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "vehicle_checklists")
data class ChecklistEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val vehicleId: String,
    val driverId: String,
    val tripId: String? = null,
    val checkDate: String,
    val tyresOk: Boolean = true,
    val brakesOk: Boolean = true,
    val headlightsOk: Boolean = true,
    val indicatorsOk: Boolean = true,
    val mirrorsOk: Boolean = true,
    val hornOk: Boolean = true,
    val fuelOk: Boolean = true,
    val engineOk: Boolean = true,
    val documentsOk: Boolean = true,
    val issuesReported: String = "",
    val issuePhotoUrisJson: String = "[]",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "gps_points")
data class GpsPointEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val tripId: String,
    val vehicleId: String,
    val latitude: Double,
    val longitude: Double,
    val speedMps: Float = 0f,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_closings")
data class DailyClosingEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val organizationId: String,
    val vehicleId: String? = null,
    val closingDate: String,
    val closedByName: String,
    val closedByRole: UserRole,
    val totalTrips: Int,
    val totalKm: Long,
    val totalTripIncome: Double,
    val totalAdvance: Double,
    val totalRemaining: Double,
    val dieselExpense: Double,
    val tollParkingExpense: Double,
    val otherExpense: Double,
    val cashReceived: Double,
    val onlineReceived: Double,
    val cashExpense: Double,
    val operatingBalance: Double,
    val isLocked: Boolean = false,
    val correctionNote: String = "",
    val pdfUri: String = "",
    val isDemo: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val updatedAt: Long = System.currentTimeMillis()
)
