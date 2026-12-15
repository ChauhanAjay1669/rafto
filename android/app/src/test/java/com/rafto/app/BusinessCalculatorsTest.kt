package com.rafto.app

import com.rafto.app.data.local.entity.CashbookEntity
import com.rafto.app.data.local.entity.FuelLogEntity
import com.rafto.app.data.local.entity.TripEntity
import com.rafto.app.domain.calculator.*
import com.rafto.app.domain.model.CashbookCategory
import com.rafto.app.domain.model.CashbookEntryType
import com.rafto.app.domain.model.PaymentMethod
import org.junit.Assert.*
import org.junit.Test

class BusinessCalculatorsTest {

    @Test
    fun cashbook_separates_cash_and_bank_upi_balances() {
        val entries = listOf(
            CashbookEntity(
                organizationId = "org", entryDate = "2026-12-15",
                entryType = CashbookEntryType.INCOME, category = CashbookCategory.ADVANCE_RECEIVED,
                amount = 5000.0, paymentMethod = PaymentMethod.CASH
            ),
            CashbookEntity(
                organizationId = "org", entryDate = "2026-12-15",
                entryType = CashbookEntryType.INCOME, category = CashbookCategory.REMAINING_FREIGHT,
                amount = 8000.0, paymentMethod = PaymentMethod.UPI
            ),
            CashbookEntity(
                organizationId = "org", entryDate = "2026-12-15",
                entryType = CashbookEntryType.EXPENSE, category = CashbookCategory.DIESEL,
                amount = 2000.0, paymentMethod = PaymentMethod.CASH
            )
        )
        val summary = CashbookCalculator.summarize(entries)
        assertEquals(13000.0, summary.totalIncome, 0.01)
        assertEquals(2000.0, summary.totalExpense, 0.01)
        assertEquals(11000.0, summary.netProfit, 0.01)
        assertEquals(3000.0, summary.cashBalance, 0.01)
        assertEquals(8000.0, summary.bankUpiBalance, 0.01)
    }

    @Test
    fun mileage_requires_two_full_tank_logs_and_rejects_incomplete_data() {
        val singleLog = listOf(
            FuelLogEntity(
                organizationId = "org", vehicleId = "v1", fuelDate = "2026-12-15",
                litres = 40.0, pricePerLitre = 92.0, totalAmount = 3680.0,
                odometerReading = 10000L, isFullTank = true
            )
        )
        val insufficient = MileageCalculator.calculate(singleLog)
        assertTrue(insufficient is MileageResult.InsufficientData)

        val validLogs = listOf(
            FuelLogEntity(
                organizationId = "org", vehicleId = "v1", fuelDate = "2026-12-10",
                litres = 40.0, pricePerLitre = 90.0, totalAmount = 3600.0,
                odometerReading = 10000L, isFullTank = true
            ),
            FuelLogEntity(
                organizationId = "org", vehicleId = "v1", fuelDate = "2026-12-15",
                litres = 50.0, pricePerLitre = 92.0, totalAmount = 4600.0,
                odometerReading = 10500L, isFullTank = true
            )
        )
        val reliable = MileageCalculator.calculate(validLogs)
        assertTrue(reliable is MileageResult.Reliable)
        val r = reliable as MileageResult.Reliable
        assertEquals(10.0, r.averageKmPerLitre, 0.01)
        assertEquals(500L, r.totalDistanceKm)
    }

    @Test
    fun duplicate_trip_detector_flags_matching_same_day_trip() {
        val t1 = TripEntity(
            id = "t1", organizationId = "org", vehicleId = "v1", tripCode = "TRP-1",
            tripDate = "2026-12-15", pickupLocation = "Ahmedabad", destination = "Vadodara",
            customerName = "Patel", goodsType = "Pipes", freightAmount = 8500.0
        )
        val t2 = t1.copy(id = "t2", tripCode = "TRP-2")
        assertTrue(DuplicateTripDetector.isPotentialDuplicate(t2, listOf(t1)))
    }

    @Test
    fun loan_amortization_calculates_emi_and_remaining_balance() {
        val emi = LoanAmortizationCalculator.calculateMonthlyEmi(1200000.0, 9.0, 48)
        assertTrue(emi > 29000.0 && emi < 31000.0)
        val balAfter12 = LoanAmortizationCalculator.estimateOutstandingBalance(1200000.0, 9.0, 48, 12)
        assertTrue(balAfter12 > 900000.0 && balAfter12 < 1000000.0)
    }
}
