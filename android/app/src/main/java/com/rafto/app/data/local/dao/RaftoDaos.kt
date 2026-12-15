package com.rafto.app.data.local.dao

import androidx.room.*
import com.rafto.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles WHERE isDeleted = 0 AND isDemo = :isDemo ORDER BY registrationNumber ASC")
    fun observeVehicles(isDemo: Boolean): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VehicleEntity?

    @Upsert
    suspend fun upsert(vehicle: VehicleEntity)

    @Query("UPDATE vehicles SET currentOdometer = :odometer, updatedAt = :ts WHERE id = :vehicleId AND currentOdometer < :odometer")
    suspend fun updateOdometerIfHigher(vehicleId: String, odometer: Long, ts: Long = System.currentTimeMillis())

    @Query("DELETE FROM vehicles WHERE isDemo = 1")
    suspend fun clearDemo()
}

@Dao
interface DriverDao {
    @Query("SELECT * FROM drivers WHERE isDeleted = 0 AND isDemo = :isDemo ORDER BY name ASC")
    fun observeDrivers(isDemo: Boolean): Flow<List<DriverEntity>>

    @Upsert
    suspend fun upsert(driver: DriverEntity)

    @Query("SELECT * FROM driver_attendance WHERE isDemo = :isDemo ORDER BY attendanceDate DESC")
    fun observeAttendance(isDemo: Boolean): Flow<List<AttendanceEntity>>

    @Upsert
    suspend fun upsertAttendance(item: AttendanceEntity)

    @Query("SELECT * FROM driver_salary_ledger WHERE isDemo = :isDemo ORDER BY entryDate DESC")
    fun observeSalaryLedger(isDemo: Boolean): Flow<List<SalaryLedgerEntity>>

    @Upsert
    suspend fun upsertSalaryLedger(item: SalaryLedgerEntity)

    @Query("DELETE FROM drivers WHERE isDemo = 1")
    suspend fun clearDemoDrivers()

    @Query("DELETE FROM driver_attendance WHERE isDemo = 1")
    suspend fun clearDemoAttendance()

    @Query("DELETE FROM driver_salary_ledger WHERE isDemo = 1")
    suspend fun clearDemoSalary()
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE isDeleted = 0 AND isDemo = :isDemo ORDER BY name ASC")
    fun observeCustomers(isDemo: Boolean): Flow<List<CustomerEntity>>

    @Upsert
    suspend fun upsert(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE isDemo = 1")
    suspend fun clearDemo()
}

@Dao
interface TripDao {
    @Query("SELECT * FROM trips WHERE isDeleted = 0 AND isDemo = :isDemo ORDER BY tripDate DESC, updatedAt DESC")
    fun observeTrips(isDemo: Boolean): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE isDeleted = 0 AND isDemo = :isDemo AND tripDate = :date")
    suspend fun getTripsByDate(date: String, isDemo: Boolean): List<TripEntity>

    @Query("SELECT * FROM trips WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TripEntity?

    @Upsert
    suspend fun upsert(trip: TripEntity)

    @Query("DELETE FROM trips WHERE isDemo = 1")
    suspend fun clearDemo()
}

@Dao
interface FuelDao {
    @Query("SELECT * FROM fuel_logs WHERE isDeleted = 0 AND isDemo = :isDemo ORDER BY fuelDate DESC, odometerReading DESC")
    fun observeFuelLogs(isDemo: Boolean): Flow<List<FuelLogEntity>>

    @Upsert
    suspend fun upsert(log: FuelLogEntity)

    @Query("DELETE FROM fuel_logs WHERE isDemo = 1")
    suspend fun clearDemo()
}

@Dao
interface CashbookDao {
    @Query("SELECT * FROM cashbook_entries WHERE isDeleted = 0 AND isDemo = :isDemo ORDER BY entryDate DESC, updatedAt DESC")
    fun observeEntries(isDemo: Boolean): Flow<List<CashbookEntity>>

    @Query("SELECT * FROM cashbook_entries WHERE tripId = :tripId AND isDeleted = 0")
    suspend fun getEntriesForTrip(tripId: String): List<CashbookEntity>

    @Upsert
    suspend fun upsert(entry: CashbookEntity)

    @Query("DELETE FROM cashbook_entries WHERE isDemo = 1")
    suspend fun clearDemo()
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans WHERE isDeleted = 0 AND isDemo = :isDemo ORDER BY startDate DESC")
    fun observeLoans(isDemo: Boolean): Flow<List<LoanEntity>>

    @Upsert
    suspend fun upsertLoan(loan: LoanEntity)

    @Query("SELECT * FROM emi_payments WHERE isDemo = :isDemo ORDER BY dueDate ASC")
    fun observeEmiPayments(isDemo: Boolean): Flow<List<EmiPaymentEntity>>

    @Upsert
    suspend fun upsertEmiPayment(payment: EmiPaymentEntity)

    @Query("DELETE FROM loans WHERE isDemo = 1")
    suspend fun clearDemoLoans()

    @Query("DELETE FROM emi_payments WHERE isDemo = 1")
    suspend fun clearDemoEmi()
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE isDeleted = 0 AND isDemo = :isDemo ORDER BY expiryDate ASC")
    fun observeDocuments(isDemo: Boolean): Flow<List<DocumentEntity>>

    @Upsert
    suspend fun upsert(doc: DocumentEntity)

    @Query("DELETE FROM documents WHERE isDemo = 1")
    suspend fun clearDemo()
}

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenance_logs WHERE isDeleted = 0 AND isDemo = :isDemo ORDER BY serviceDate DESC")
    fun observeMaintenance(isDemo: Boolean): Flow<List<MaintenanceEntity>>

    @Upsert
    suspend fun upsert(log: MaintenanceEntity)

    @Query("DELETE FROM maintenance_logs WHERE isDemo = 1")
    suspend fun clearDemo()
}

@Dao
interface ChecklistDao {
    @Query("SELECT * FROM vehicle_checklists WHERE isDemo = :isDemo ORDER BY checkDate DESC, updatedAt DESC")
    fun observeChecklists(isDemo: Boolean): Flow<List<ChecklistEntity>>

    @Upsert
    suspend fun upsert(item: ChecklistEntity)

    @Query("DELETE FROM vehicle_checklists WHERE isDemo = 1")
    suspend fun clearDemo()
}

@Dao
interface GpsDao {
    @Query("SELECT * FROM gps_points WHERE tripId = :tripId ORDER BY recordedAt ASC")
    fun observePointsForTrip(tripId: String): Flow<List<GpsPointEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoint(point: GpsPointEntity)
}

@Dao
interface DailyClosingDao {
    @Query("SELECT * FROM daily_closings WHERE isDemo = :isDemo ORDER BY closingDate DESC")
    fun observeClosings(isDemo: Boolean): Flow<List<DailyClosingEntity>>

    @Upsert
    suspend fun upsert(closing: DailyClosingEntity)

    @Query("DELETE FROM daily_closings WHERE isDemo = 1")
    suspend fun clearDemo()
}
