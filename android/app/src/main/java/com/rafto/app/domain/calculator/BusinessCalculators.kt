package com.rafto.app.domain.calculator

import com.rafto.app.data.local.entity.*
import com.rafto.app.domain.model.CashbookEntryType
import com.rafto.app.domain.model.PaymentMethod
import kotlin.math.pow

data class CashbookSummary(
    val totalIncome: Double,
    val totalExpense: Double,
    val netProfit: Double,
    val cashBalance: Double,
    val bankUpiBalance: Double
)

object CashbookCalculator {
    fun summarize(entries: List<CashbookEntity>): CashbookSummary {
        var totalIncome = 0.0
        var totalExpense = 0.0
        var cashIn = 0.0
        var cashOut = 0.0
        var bankIn = 0.0
        var bankOut = 0.0

        for (e in entries) {
            if (e.isDeleted) continue
            val isCash = e.paymentMethod == PaymentMethod.CASH
            val isBank = e.paymentMethod == PaymentMethod.UPI || e.paymentMethod == PaymentMethod.BANK_TRANSFER
            if (e.entryType == CashbookEntryType.INCOME) {
                totalIncome += e.amount
                if (isCash) cashIn += e.amount else if (isBank) bankIn += e.amount
            } else {
                totalExpense += e.amount
                if (isCash) cashOut += e.amount else if (isBank) bankOut += e.amount
            }
        }
        return CashbookSummary(
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netProfit = totalIncome - totalExpense,
            cashBalance = cashIn - cashOut,
            bankUpiBalance = bankIn - bankOut
        )
    }
}

sealed class MileageResult {
    data class Reliable(
        val averageKmPerLitre: Double,
        val costPerKm: Double,
        val totalDistanceKm: Long,
        val totalLitresUsed: Double
    ) : MileageResult()

    data class InsufficientData(val reason: String) : MileageResult()
}

object MileageCalculator {
    /**
     * Computes reliable mileage strictly from consecutive full-tank fuel logs with monotonically
     * increasing odometer readings. Never fabricates mileage from incomplete data.
     */
    fun calculate(logs: List<FuelLogEntity>): MileageResult {
        val fullTankLogs = logs
            .filter { !it.isDeleted && it.isFullTank && it.odometerReading > 0 && it.litres > 0 }
            .sortedBy { it.odometerReading }

        if (fullTankLogs.size < 2) {
            return MileageResult.InsufficientData(
                "At least 2 full-tank fuel entries with valid odometer readings are required for reliable mileage."
            )
        }

        val firstOdo = fullTankLogs.first().odometerReading
        val lastOdo = fullTankLogs.last().odometerReading
        val distanceKm = lastOdo - firstOdo
        if (distanceKm <= 0L) {
            return MileageResult.InsufficientData("Odometer readings must increase across fuel entries.")
        }

        // Fuel consumed between first full tank and last full tank = sum of all refills after the first full tank
        val validIntervalLogs = logs
            .filter { !it.isDeleted && it.odometerReading > firstOdo && it.odometerReading <= lastOdo && it.litres > 0 }
        val totalLitres = validIntervalLogs.sumOf { it.litres }
        val totalCost = validIntervalLogs.sumOf { it.totalAmount }

        if (totalLitres <= 0.0) {
            return MileageResult.InsufficientData("Fuel quantity must be positive.")
        }

        return MileageResult.Reliable(
            averageKmPerLitre = distanceKm.toDouble() / totalLitres,
            costPerKm = totalCost / distanceKm.toDouble(),
            totalDistanceKm = distanceKm,
            totalLitresUsed = totalLitres
        )
    }
}

object TripProfitCalculator {
    fun calculateNetProfit(trip: TripEntity, linkedExpenses: List<CashbookEntity>): Double {
        val expenseTotal = linkedExpenses
            .filter { !it.isDeleted && it.tripId == trip.id && it.entryType == CashbookEntryType.EXPENSE }
            .sumOf { it.amount }
        return trip.freightAmount - expenseTotal
    }

    fun calculateRemaining(freight: Double, receivedPayments: Double): Double {
        return (freight - receivedPayments).coerceAtLeast(0.0)
    }
}

object DuplicateTripDetector {
    fun isPotentialDuplicate(candidate: TripEntity, existingSameDay: List<TripEntity>): Boolean {
        return existingSameDay.any {
            !it.isDeleted &&
                it.id != candidate.id &&
                it.vehicleId == candidate.vehicleId &&
                it.pickupLocation.trim().equals(candidate.pickupLocation.trim(), ignoreCase = true) &&
                it.destination.trim().equals(candidate.destination.trim(), ignoreCase = true) &&
                it.freightAmount == candidate.freightAmount
        }
    }
}

object LoanAmortizationCalculator {
    fun calculateMonthlyEmi(principal: Double, annualRatePercent: Double, tenureMonths: Int): Double {
        if (principal <= 0.0 || tenureMonths <= 0) return 0.0
        if (annualRatePercent <= 0.0) return principal / tenureMonths
        val monthlyRate = annualRatePercent / 12.0 / 100.0
        val factor = (1.0 + monthlyRate).pow(tenureMonths)
        return principal * monthlyRate * factor / (factor - 1.0)
    }

    fun estimateOutstandingBalance(
        principal: Double,
        annualRatePercent: Double,
        tenureMonths: Int,
        paidInstalments: Int
    ): Double {
        if (principal <= 0.0 || tenureMonths <= 0) return 0.0
        if (paidInstalments >= tenureMonths) return 0.0
        if (annualRatePercent <= 0.0) {
            return (principal / tenureMonths) * (tenureMonths - paidInstalments)
        }
        val r = annualRatePercent / 12.0 / 100.0
        val factorTotal = (1.0 + r).pow(tenureMonths)
        val factorPaid = (1.0 + r).pow(paidInstalments)
        return principal * (factorTotal - factorPaid) / (factorTotal - 1.0)
    }
}
