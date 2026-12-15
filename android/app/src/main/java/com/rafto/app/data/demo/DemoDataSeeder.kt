package com.rafto.app.data.demo

import com.rafto.app.data.local.RaftoDatabase
import com.rafto.app.data.local.entity.*
import com.rafto.app.domain.model.*
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Populates clearly-labelled Demo Mode data (isDemo = true) so users can explore Rafto
 * without polluting real business records.
 */
@Singleton
class DemoDataSeeder @Inject constructor(
    private val db: RaftoDatabase
) {
    suspend fun seedDemoData(orgId: String = "demo-org") {
        clearDemoData()
        val today = LocalDate.now().toString()
        val yesterday = LocalDate.now().minusDays(1).toString()

        val vehicle = VehicleEntity(
            id = "demo-veh-1",
            organizationId = orgId,
            registrationNumber = "GJ-01-HT-4589",
            brand = "Tata",
            model = "Ultra T.7",
            category = "Goods Carrier",
            engineNumber = "ENG-9988123",
            chassisNumber = "CHS-4455667",
            registrationDate = "2024-03-15",
            purchaseDate = "2024-03-10",
            purchasePrice = 1650000.0,
            downPayment = 350000.0,
            loanAmount = 1300000.0,
            loanProvider = "HDFC Commercial Finance",
            interestRate = 9.25,
            loanTenureMonths = 48,
            monthlyEmi = 32500.0,
            currentOdometer = 48250L,
            isDemo = true
        )
        db.vehicleDao().upsert(vehicle)

        val driver = DriverEntity(
            id = "demo-drv-1",
            organizationId = orgId,
            name = "Ramesh Kumar",
            mobile = "9876543210",
            address = "Naroda, Ahmedabad",
            licenceNumber = "GJ01-20190045123",
            licenceExpiry = LocalDate.now().plusDays(22).toString(),
            assignedVehicleId = vehicle.id,
            joiningDate = "2024-04-01",
            monthlySalary = 18000.0,
            advanceBalance = 2500.0,
            isDemo = true
        )
        db.driverDao().upsert(driver)

        val customer = CustomerEntity(
            id = "demo-cust-1",
            organizationId = orgId,
            name = "Patel Traders",
            mobile = "9825012345",
            address = "GIDC, Vatva, Ahmedabad",
            businessName = "Patel Agro & Logistics",
            paymentDueDate = LocalDate.now().plusDays(5).toString(),
            notes = "Regular Ahmedabad–Vadodara route",
            isDemo = true
        )
        db.customerDao().upsert(customer)

        val trip1 = TripEntity(
            id = "demo-trip-1",
            organizationId = orgId,
            vehicleId = vehicle.id,
            driverId = driver.id,
            customerId = customer.id,
            tripCode = "TRP-DEMO-001",
            tripDate = today,
            pickupLocation = "Ahmedabad",
            destination = "Vadodara",
            customerName = customer.name,
            customerContact = customer.mobile,
            goodsType = "Hardware & Pipes",
            goodsWeightKg = 3200.0,
            freightAmount = 8500.0,
            advancePayment = 3000.0,
            remainingPayment = 5500.0,
            startOdometer = 48130L,
            endOdometer = 48250L,
            totalKm = 120L,
            status = TripStatus.COMPLETED,
            notes = "Delivered on time",
            isDemo = true
        )
        db.tripDao().upsert(trip1)

        db.cashbookDao().upsert(
            CashbookEntity(
                id = "demo-cb-1",
                organizationId = orgId,
                vehicleId = vehicle.id,
                driverId = driver.id,
                tripId = trip1.id,
                customerId = customer.id,
                entryDate = today,
                entryType = CashbookEntryType.INCOME,
                category = CashbookCategory.ADVANCE_RECEIVED,
                amount = 3000.0,
                paymentMethod = PaymentMethod.UPI,
                isTripSettlementPart = true,
                notes = "Advance for TRP-DEMO-001",
                isDemo = true
            )
        )
        db.cashbookDao().upsert(
            CashbookEntity(
                id = "demo-cb-2",
                organizationId = orgId,
                vehicleId = vehicle.id,
                driverId = driver.id,
                tripId = trip1.id,
                entryDate = today,
                entryType = CashbookEntryType.EXPENSE,
                category = CashbookCategory.DIESEL,
                amount = 1800.0,
                paymentMethod = PaymentMethod.CASH,
                notes = "IndianOil Highway Pump",
                isDemo = true
            )
        )
        db.cashbookDao().upsert(
            CashbookEntity(
                id = "demo-cb-3",
                organizationId = orgId,
                vehicleId = vehicle.id,
                driverId = driver.id,
                tripId = trip1.id,
                entryDate = today,
                entryType = CashbookEntryType.EXPENSE,
                category = CashbookCategory.TOLL,
                amount = 240.0,
                paymentMethod = PaymentMethod.UPI,
                notes = "Expressway Toll",
                isDemo = true
            )
        )

        db.fuelDao().upsert(
            FuelLogEntity(
                id = "demo-fuel-1",
                organizationId = orgId,
                vehicleId = vehicle.id,
                driverId = driver.id,
                fuelDate = yesterday,
                pumpName = "HPCL Narol",
                litres = 40.0,
                pricePerLitre = 92.0,
                totalAmount = 3680.0,
                odometerReading = 47850L,
                isFullTank = true,
                paymentMethod = PaymentMethod.UPI,
                isDemo = true
            )
        )
        db.fuelDao().upsert(
            FuelLogEntity(
                id = "demo-fuel-2",
                organizationId = orgId,
                vehicleId = vehicle.id,
                driverId = driver.id,
                tripId = trip1.id,
                fuelDate = today,
                pumpName = "IndianOil Anand",
                litres = 35.0,
                pricePerLitre = 92.0,
                totalAmount = 3220.0,
                odometerReading = 48250L,
                isFullTank = true,
                paymentMethod = PaymentMethod.CASH,
                isDemo = true
            )
        )

        db.loanDao().upsertLoan(
            LoanEntity(
                id = "demo-loan-1",
                organizationId = orgId,
                vehicleId = vehicle.id,
                financeCompany = "HDFC Commercial Finance",
                originalAmount = 1300000.0,
                interestRate = 9.25,
                rateType = InterestRateType.FIXED,
                tenureMonths = 48,
                emiAmount = 32500.0,
                emiDueDay = 5,
                startDate = "2024-04-05",
                totalInstalments = 48,
                paidInstalments = 20,
                isDemo = true
            )
        )

        db.documentDao().upsert(
            DocumentEntity(
                id = "demo-doc-1",
                organizationId = orgId,
                vehicleId = vehicle.id,
                docType = DocumentType.INSURANCE,
                title = "Comprehensive Motor Insurance",
                docNumber = "POL-88990011",
                issueDate = "2026-01-10",
                expiryDate = LocalDate.now().plusDays(18).toString(),
                isDemo = true
            )
        )

        db.maintenanceDao().upsert(
            MaintenanceEntity(
                id = "demo-maint-1",
                organizationId = orgId,
                vehicleId = vehicle.id,
                serviceDate = yesterday,
                serviceType = ServiceType.ENGINE_OIL,
                odometerAtService = 48000L,
                cost = 4200.0,
                sparePartsDetails = "15W40 Synthetic Oil + Filter",
                serviceCentreName = "Tata Authorized Service",
                nextServiceOdometer = 58000L,
                isDemo = true
            )
        )
    }

    suspend fun clearDemoData() {
        db.vehicleDao().clearDemo()
        db.driverDao().clearDemoDrivers()
        db.driverDao().clearDemoAttendance()
        db.driverDao().clearDemoSalary()
        db.customerDao().clearDemo()
        db.tripDao().clearDemo()
        db.fuelDao().clearDemo()
        db.cashbookDao().clearDemo()
        db.loanDao().clearDemoLoans()
        db.loanDao().clearDemoEmi()
        db.documentDao().clearDemo()
        db.maintenanceDao().clearDemo()
        db.checklistDao().clearDemo()
        db.dailyClosingDao().clearDemo()
    }
}
