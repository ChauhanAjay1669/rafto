package com.rafto.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.rafto.app.data.local.dao.*
import com.rafto.app.data.local.entity.*
import com.rafto.app.domain.model.*

class RaftoTypeConverters {
    @TypeConverter fun fromUserRole(v: UserRole): String = v.name
    @TypeConverter fun toUserRole(v: String): UserRole = UserRole.valueOf(v)

    @TypeConverter fun fromSyncStatus(v: SyncStatus): String = v.name
    @TypeConverter fun toSyncStatus(v: String): SyncStatus = SyncStatus.valueOf(v)

    @TypeConverter fun fromTripStatus(v: TripStatus): String = v.name
    @TypeConverter fun toTripStatus(v: String): TripStatus = TripStatus.valueOf(v)

    @TypeConverter fun fromCashbookType(v: CashbookEntryType): String = v.name
    @TypeConverter fun toCashbookType(v: String): CashbookEntryType = CashbookEntryType.valueOf(v)

    @TypeConverter fun fromCashbookCategory(v: CashbookCategory): String = v.name
    @TypeConverter fun toCashbookCategory(v: String): CashbookCategory = CashbookCategory.valueOf(v)

    @TypeConverter fun fromPaymentMethod(v: PaymentMethod): String = v.name
    @TypeConverter fun toPaymentMethod(v: String): PaymentMethod = PaymentMethod.valueOf(v)

    @TypeConverter fun fromDocumentType(v: DocumentType): String = v.name
    @TypeConverter fun toDocumentType(v: String): DocumentType = DocumentType.valueOf(v)

    @TypeConverter fun fromServiceType(v: ServiceType): String = v.name
    @TypeConverter fun toServiceType(v: String): ServiceType = ServiceType.valueOf(v)

    @TypeConverter fun fromRateType(v: InterestRateType): String = v.name
    @TypeConverter fun toRateType(v: String): InterestRateType = InterestRateType.valueOf(v)

    @TypeConverter fun fromAttendanceStatus(v: AttendanceStatus): String = v.name
    @TypeConverter fun toAttendanceStatus(v: String): AttendanceStatus = AttendanceStatus.valueOf(v)

    @TypeConverter fun fromSalaryEntryType(v: SalaryEntryType): String = v.name
    @TypeConverter fun toSalaryEntryType(v: String): SalaryEntryType = SalaryEntryType.valueOf(v)
}

@Database(
    entities = [
        VehicleEntity::class,
        DriverEntity::class,
        AttendanceEntity::class,
        SalaryLedgerEntity::class,
        CustomerEntity::class,
        TripEntity::class,
        FuelLogEntity::class,
        CashbookEntity::class,
        LoanEntity::class,
        EmiPaymentEntity::class,
        DocumentEntity::class,
        MaintenanceEntity::class,
        ChecklistEntity::class,
        GpsPointEntity::class,
        DailyClosingEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(RaftoTypeConverters::class)
abstract class RaftoDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun driverDao(): DriverDao
    abstract fun customerDao(): CustomerDao
    abstract fun tripDao(): TripDao
    abstract fun fuelDao(): FuelDao
    abstract fun cashbookDao(): CashbookDao
    abstract fun loanDao(): LoanDao
    abstract fun documentDao(): DocumentDao
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun checklistDao(): ChecklistDao
    abstract fun gpsDao(): GpsDao
    abstract fun dailyClosingDao(): DailyClosingDao
}
