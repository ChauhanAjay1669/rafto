package com.rafto.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.local.entity.CashbookEntity
import com.rafto.app.data.local.entity.FuelLogEntity
import com.rafto.app.data.local.entity.LoanEntity
import com.rafto.app.data.local.entity.TripEntity
import com.rafto.app.domain.calculator.CashbookCalculator
import com.rafto.app.domain.model.AppLanguage
import com.rafto.app.export.ReportExporter
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr
import com.rafto.app.ui.theme.RaftoBlue
import com.rafto.app.ui.theme.RaftoGreen
import com.rafto.app.ui.theme.RaftoRed
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    lang: AppLanguage,
    trips: List<TripEntity>,
    cashbook: List<CashbookEntity>,
    fuelLogs: List<FuelLogEntity>,
    loans: List<LoanEntity>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var period by remember { mutableStateOf("Monthly") }
    val today = LocalDate.now()

    val filteredCashbook = cashbook.filter { e ->
        val d = runCatching { LocalDate.parse(e.entryDate) }.getOrNull() ?: return@filter true
        when (period) {
            "Daily" -> d == today
            "Weekly" -> !d.isBefore(today.minusDays(7))
            "Monthly" -> d.month == today.month && d.year == today.year
            else -> d.year == today.year
        }
    }
    val summary = CashbookCalculator.summarize(filteredCashbook)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "Reports & Analytics", "रिपोर्ट्स और विश्लेषण")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Daily", "Weekly", "Monthly", "Yearly").forEach { p ->
                        FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p) })
                    }
                }
            }
            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("$period Profit & Loss", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val maxVal = maxOf(summary.totalIncome, summary.totalExpense, 1.0)
                        Text("Income: ${formatInr(summary.totalIncome)}", color = RaftoGreen, fontWeight = FontWeight.SemiBold)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((summary.totalIncome / maxVal).toFloat().coerceIn(0.05f, 1f))
                                .height(14.dp)
                                .background(RaftoGreen, RoundedCornerShape(6.dp))
                        )
                        Text("Expenses: ${formatInr(summary.totalExpense)}", color = RaftoRed, fontWeight = FontWeight.SemiBold)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((summary.totalExpense / maxVal).toFloat().coerceIn(0.05f, 1f))
                                .height(14.dp)
                                .background(RaftoRed, RoundedCornerShape(6.dp))
                        )
                        HorizontalDivider()
                        Text("Net Profit: ${formatInr(summary.netProfit)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RaftoBlue)
                    }
                }
            }
            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr(lang, "Module Summaries", "मॉड्यूल सारांश"), fontWeight = FontWeight.Bold)
                        Text("• Total Trips: ${trips.size} (${trips.sumOf { it.totalKm }} km)")
                        Text("• Fuel Spend: ${formatInr(fuelLogs.sumOf { it.totalAmount })} (${fuelLogs.sumOf { it.litres }} L)")
                        Text("• Outstanding Customer Payments: ${formatInr(trips.sumOf { it.remainingPayment })}")
                        Text("• Active Loans: ${loans.size}")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val lines = listOf(
                                "Period: $period",
                                "Total Income: ${formatInr(summary.totalIncome)}",
                                "Total Expense: ${formatInr(summary.totalExpense)}",
                                "Net Profit: ${formatInr(summary.netProfit)}",
                                "Cash Balance: ${formatInr(summary.cashBalance)}",
                                "Bank/UPI Balance: ${formatInr(summary.bankUpiBalance)}",
                                "Total Trips: ${trips.size}",
                                "Pending Customer Due: ${formatInr(trips.sumOf { it.remainingPayment })}"
                            )
                            val pdf = ReportExporter.generatePdfReport(context, "Rafto_${period}_Report.pdf", "$period Business Report", lines)
                            ReportExporter.shareFile(context, pdf, "application/pdf", "Rafto $period Report")
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(tr(lang, "Export PDF", "PDF निर्यात")) }

                    OutlinedButton(
                        onClick = {
                            val csv = ReportExporter.generateCsvExcelReport(
                                context,
                                "Rafto_${period}_Cashbook.csv",
                                listOf("Date", "Type", "Category", "Method", "Amount", "Notes"),
                                filteredCashbook.map {
                                    listOf(it.entryDate, it.entryType.name, it.category.labelEn, it.paymentMethod.name, it.amount.toString(), it.notes)
                                }
                            )
                            ReportExporter.shareFile(context, csv, "text/csv", "Rafto $period Excel/CSV")
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(tr(lang, "Export Excel/CSV", "Excel/CSV निर्यात")) }
                }
            }
        }
    }
}
