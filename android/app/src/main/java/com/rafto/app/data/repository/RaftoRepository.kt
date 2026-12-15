package com.rafto.app.data.repository

import androidx.room.withTransaction
import com.rafto.app.data.local.RaftoDatabase
import com.rafto.app.data.local.entity.*
import com.rafto.app.data.preferences.SecureSessionManager
import com.rafto.app.domain.calculator.DuplicateTripDetector
import com.rafto.app.domain.calculator.TripProfitCalculator
import com.rafto.app.domain.model.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class RaftoRepository @Inject constructor(
    private val db: RaftoDatabase,
    private val sessionManager: SecureSessionManager
) {
    private val isDemoFlow = sessionManager.session
    private fun currentDemo(): Boolean = sessionManager.session.value.isDemoMode
    private fun currentOrg(): String = sessionManager.session.value.organizationId

    fun observeVehicles(): Flow<List<VehicleEntity>> =
        isDemoFlow.flatMapLatest { db.vehicleDao().observeVehicles(it.isDemoMode) }

    fun observeDrivers(): Flow<List<DriverEntity>> =
        isDemoFlow.flatMapLatest { db.driverDao().observeDrivers(it.isDemoMode) }

    fun observeAttendance(): Flow<List<AttendanceEntity>> =
        isDemoFlow.flatMapLatest { db.driverDao().observeAttendance(it.isDemoMode) }

    fun observeSalaryLedger(): Flow<List<SalaryLedgerEntity>> =
        isDemoFlow.flatMapLatest { db.driverDao().observeSalaryLedger(it.isDemoMode) }

    fun observeCustomers(): Flow<List<CustomerEntity>> =
        isDemoFlow.flatMapLatest { db.customerDao().observeCustomers(it.isDemoMode) }

    fun observeTrips(): Flow<List<TripEntity>> =
        isDemoFlow.flatMapLatest { db.tripDao().observeTrips(it.isDemoMode) }

    fun observeFuelLogs(): Flow<List<FuelLogEntity>> =
        isDemoFlow.flatMapLatest { db.fuelDao().observeFuelLogs(it.isDemoMode) }

    fun observeCashbook(): Flow<List<CashbookEntity>> =
        isDemoFlow.flatMapLatest { db.cashbookDao().observeEntries(it.isDemoMode) }

    fun observeLoans(): Flow<List<LoanEntity>> =
        isDemoFlow.flatMapLatest { db.loanDao().observeLoans(it.isDemoMode) }

    fun observeEmiPayments(): Flow<List<EmiPaymentEntity>> =
        isDemoFlow.flatMapLatest { db.loanDao().observeEmiPayments(it.isDemoMode) }

    fun observeDocuments(): Flow<List<DocumentEntity>> =
        isDemoFlow.flatMapLatest { db.documentDao().observeDocuments(it.isDemoMode) }

    fun observeMaintenance(): Flow<List<MaintenanceEntity>> =
        isDemoFlow.flatMapLatest { db.maintenanceDao().observeMaintenance(it.isDemoMode) }

    fun observeChecklists(): Flow<List<ChecklistEntity>> =
        isDemoFlow.flatMapLatest { db.checklistDao().observeChecklists(it.isDemoMode) }

    fun observeDailyClosings(): Flow<List<DailyClosingEntity>> =
        isDemoFlow.flatMapLatest { db.dailyClosingDao().observeClosings(it.isDemoMode) }

    fun observeGpsPoints(tripId: String): Flow<List<GpsPointEntity>> =
        db.gpsDao().observePointsForTrip(tripId)

    suspend fun saveVehicle(vehicle: VehicleEntity) {
        db.vehicleDao().upsert(vehicle.copy(organizationId = currentOrg(), isDemo = currentDemo()))
    }

    suspend fun saveDriver(driver: DriverEntity) {
        db.driverDao().upsert(driver.copy(organizationId = currentOrg(), isDemo = currentDemo()))
    }

    suspend fun saveAttendance(attendance: AttendanceEntity) {
        db.driverDao().upsertAttendance(attendance.copy(organizationId = currentOrg(), isDemo = currentDemo()))
    }

    suspend fun saveSalaryEntry(entry: SalaryLedgerEntity, alsoAddCashbookExpense: Boolean = true) {
        db.withTransaction {
            val demo = currentDemo()
            val org = currentOrg()
            db.driverDao().upsertSalaryLedger(entry.copy(organizationId = org, isDemo = demo))
            if (alsoAddCashbookExpense && (entry.entryType == SalaryEntryType.SALARY || entry.entryType == SalaryEntryType.ADVANCE)) {
                db.cashbookDao().upsert(
                    CashbookEntity(
                        organizationId = org,
                        driverId = entry.driverId,
                        entryDate = entry.entryDate,
                        entryType = CashbookEntryType.EXPENSE,
                        category = CashbookCategory.DRIVER_SALARY,
                        amount = entry.amount,
                        paymentMethod = entry.paymentMethod,
                        notes = "${entry.entryType.name}: ${entry.notes}",
                        isDemo = demo
                    )
                )
            }
        }
    }

    suspend fun saveCustomer(customer: CustomerEntity) {
        db.customerDao().upsert(customer.copy(organizationId = currentOrg(), isDemo = currentDemo()))
    }

    suspend fun checkDuplicateTrip(trip: TripEntity): Boolean {
        val existing = db.tripDao().getTripsByDate(trip.tripDate, currentDemo())
        return DuplicateTripDetector.isPotentialDuplicate(trip, existing)
    }

    /**
     * Saves a trip and atomically records any initial advance payment in the Cashbook
     * without double-counting.
     */
    suspend fun saveTrip(trip: TripEntity, advancePaymentMethod: PaymentMethod = PaymentMethod.CASH) {
        db.withTransaction {
            val demo = currentDemo()
            val org = currentOrg()
            val existing = db.tripDao().getById(trip.id)
            val totalKm = if (trip.endOdometer > trip.startOdometer) trip.endOdometer - trip.startOdometer else trip.totalKm
            val remaining = TripProfitCalculator.calculateRemaining(trip.freightAmount, trip.advancePayment)
            val updatedTrip = trip.copy(
                organizationId = org,
                totalKm = totalKm,
                remainingPayment = remaining,
                isDemo = demo,
                updatedAt = System.currentTimeMillis()
            )
            db.tripDao().upsert(updatedTrip)

            if (updatedTrip.endOdometer > 0) {
                db.vehicleDao().updateOdometerIfHigher(updatedTrip.vehicleId, updatedTrip.endOdometer)
            } else if (updatedTrip.startOdometer > 0) {
                db.vehicleDao().updateOdometerIfHigher(updatedTrip.vehicleId, updatedTrip.startOdometer)
            }

            // Record advance only on initial creation to avoid double counting
            if (existing == null && updatedTrip.advancePayment > 0.0) {
                db.cashbookDao().upsert(
                    CashbookEntity(
                        organizationId = org,
                        vehicleId = updatedTrip.vehicleId,
                        driverId = updatedTrip.driverId,
                        tripId = updatedTrip.id,
                        customerId = updatedTrip.customerId,
                        entryDate = updatedTrip.tripDate,
                        entryType = CashbookEntryType.INCOME,
                        category = CashbookCategory.ADVANCE_RECEIVED,
                        amount = updatedTrip.advancePayment,
                        paymentMethod = advancePaymentMethod,
                        isTripSettlementPart = true,
                        notes = "Advance for ${updatedTrip.tripCode} (${updatedTrip.pickupLocation} -> ${updatedTrip.destination})",
                        isDemo = demo
                    )
                )
            }
        }
    }

    suspend fun recordTripPayment(tripId: String, amount: Double, method: PaymentMethod, date: String) {
        db.withTransaction {
            val trip = db.tripDao().getById(tripId) ?: return@withTransaction
            val demo = currentDemo()
            val org = currentOrg()
            db.cashbookDao().upsert(
                CashbookEntity(
                    organizationId = org,
                    vehicleId = trip.vehicleId,
                    driverId = trip.driverId,
                    tripId = trip.id,
                    customerId = trip.customerId,
                    entryDate = date,
                    entryType = CashbookEntryType.INCOME,
                    category = CashbookCategory.REMAINING_FREIGHT,
                    amount = amount,
                    paymentMethod = method,
                    isTripSettlementPart = true,
                    notes = "Payment for ${trip.tripCode}",
                    isDemo = demo
                )
            )
            val newRemaining = (trip.remainingPayment - amount).coerceAtLeast(0.0)
            db.tripDao().upsert(trip.copy(remainingPayment = newRemaining, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun saveFuelLog(log: FuelLogEntity, alsoAddToCashbook: Boolean = true) {
        db.withTransaction {
            val demo = currentDemo()
            val org = currentOrg()
            val total = if (log.totalAmount > 0) log.totalAmount else log.litres * log.pricePerLitre
            val saved = log.copy(organizationId = org, totalAmount = total, isDemo = demo, updatedAt = System.currentTimeMillis())
            db.fuelDao().upsert(saved)
            db.vehicleDao().updateOdometerIfHigher(saved.vehicleId, saved.odometerReading)
            if (alsoAddToCashbook) {
                db.cashbookDao().upsert(
                    CashbookEntity(
                        organizationId = org,
                        vehicleId = saved.vehicleId,
                        driverId = saved.driverId,
                        tripId = saved.tripId,
                        entryDate = saved.fuelDate,
                        entryType = CashbookEntryType.EXPENSE,
                        category = CashbookCategory.DIESEL,
                        amount = saved.totalAmount,
                        paymentMethod = saved.paymentMethod,
                        billPhotoUri = saved.billPhotoUri,
                        notes = "Diesel ${saved.litres}L @ ${saved.pumpName}",
                        isDemo = demo
                    )
                )
            }
        }
    }

    suspend fun saveCashbookEntry(entry: CashbookEntity) {
        db.cashbookDao().upsert(entry.copy(organizationId = currentOrg(), isDemo = currentDemo(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveLoan(loan: LoanEntity) {
        db.loanDao().upsertLoan(loan.copy(organizationId = currentOrg(), isDemo = currentDemo(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveEmiPayment(payment: EmiPaymentEntity) {
        db.loanDao().upsertEmiPayment(payment.copy(organizationId = currentOrg(), isDemo = currentDemo()))
    }

    suspend fun saveDocument(doc: DocumentEntity) {
        db.documentDao().upsert(doc.copy(organizationId = currentOrg(), isDemo = currentDemo(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveMaintenance(log: MaintenanceEntity, alsoAddCashbookExpense: Boolean = true) {
        db.withTransaction {
            val demo = currentDemo()
            val org = currentOrg()
            db.maintenanceDao().upsert(log.copy(organizationId = org, isDemo = demo, updatedAt = System.currentTimeMillis()))
            if (log.odometerAtService > 0) {
                db.vehicleDao().updateOdometerIfHigher(log.vehicleId, log.odometerAtService)
            }
            if (alsoAddCashbookExpense && log.cost > 0) {
                db.cashbookDao().upsert(
                    CashbookEntity(
                        organizationId = org,
                        vehicleId = log.vehicleId,
                        driverId = log.driverId,
                        entryDate = log.serviceDate,
                        entryType = CashbookEntryType.EXPENSE,
                        category = CashbookCategory.MAINTENANCE,
                        amount = log.cost,
                        paymentMethod = PaymentMethod.CASH,
                        notes = "${log.serviceType.labelEn}: ${log.serviceCentreName}",
                        isDemo = demo
                    )
                )
            }
        }
    }

    suspend fun saveChecklist(item: ChecklistEntity) {
        db.checklistDao().upsert(item.copy(organizationId = currentOrg(), isDemo = currentDemo()))
    }

    suspend fun saveGpsPoint(point: GpsPointEntity) {
        db.gpsDao().insertPoint(point)
    }

    suspend fun saveDailyClosing(closing: DailyClosingEntity) {
        db.dailyClosingDao().upsert(closing.copy(organizationId = currentOrg(), isDemo = currentDemo()))
    }
}
