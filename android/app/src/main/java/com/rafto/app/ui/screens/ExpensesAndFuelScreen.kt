package com.rafto.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.local.entity.CashbookEntity
import com.rafto.app.data.local.entity.FuelLogEntity
import com.rafto.app.data.local.entity.VehicleEntity
import com.rafto.app.domain.calculator.CashbookSummary
import com.rafto.app.domain.calculator.MileageResult
import com.rafto.app.domain.model.*
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr
import com.rafto.app.ui.theme.RaftoBlue
import com.rafto.app.ui.theme.RaftoGreen
import com.rafto.app.ui.theme.RaftoRed
import java.time.LocalDate

@Composable
fun ExpensesAndFuelScreen(
    lang: AppLanguage,
    vehicles: List<VehicleEntity>,
    cashbook: List<CashbookEntity>,
    cashbookSummary: CashbookSummary,
    fuelLogs: List<FuelLogEntity>,
    mileageResult: MileageResult,
    orgId: String,
    onSaveCashbook: (CashbookEntity) -> Unit,
    onSaveFuel: (FuelLogEntity) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Cashbook, 1 = Fuel
    var showCashbookDialog by remember { mutableStateOf(false) }
    var showFuelDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { if (selectedTab == 0) showCashbookDialog = true else showFuelDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(tr(lang, "Digital Cashbook", "डिजिटल कैशबुक")) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(tr(lang, "Fuel & Mileage", "डीज़ल और माइलेज")) })
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${tr(lang, "Cash", "नकद")}: ${formatInr(cashbookSummary.cashBalance)}", fontWeight = FontWeight.Bold, color = RaftoGreen)
                                    Text("${tr(lang, "Bank/UPI", "बैंक/UPI")}: ${formatInr(cashbookSummary.bankUpiBalance)}", fontWeight = FontWeight.Bold, color = RaftoBlue)
                                }
                                HorizontalDivider()
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${tr(lang, "Income", "आय")}: ${formatInr(cashbookSummary.totalIncome)}")
                                    Text("${tr(lang, "Expenses", "खर्च")}: ${formatInr(cashbookSummary.totalExpense)}", color = RaftoRed)
                                }
                            }
                        }
                    }
                    items(cashbook, key = { it.id }) { item ->
                        ElevatedCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (lang == AppLanguage.HINDI) item.category.labelHi else item.category.labelEn, fontWeight = FontWeight.Bold)
                                    Text("${item.entryDate} • ${item.paymentMethod.labelEn}")
                                    if (item.notes.isNotBlank()) Text(item.notes, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    text = (if (item.entryType == CashbookEntryType.INCOME) "+" else "-") + formatInr(item.amount),
                                    color = if (item.entryType == CashbookEntryType.INCOME) RaftoGreen else RaftoRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(tr(lang, "Mileage & Fuel Summary", "माइलेज और डीज़ल सारांश"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                when (mileageResult) {
                                    is MileageResult.Reliable -> {
                                        Text("${tr(lang, "Average Mileage", "औसत माइलेज")}: ${"%.2f".format(mileageResult.averageKmPerLitre)} km/L", color = RaftoGreen, fontWeight = FontWeight.Bold)
                                        Text("${tr(lang, "Fuel Cost/km", "ईंधन खर्च/किमी")}: ₹${"%.2f".format(mileageResult.costPerKm)} • ${mileageResult.totalDistanceKm} km")
                                    }
                                    is MileageResult.InsufficientData -> {
                                        Text(mileageResult.reason, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Text("${tr(lang, "Total Fuel Spend", "कुल डीज़ल खर्च")}: ${formatInr(fuelLogs.sumOf { it.totalAmount })}")
                            }
                        }
                    }
                    items(fuelLogs, key = { it.id }) { log ->
                        ElevatedCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${log.litres} L @ ₹${log.pricePerLitre}/L", fontWeight = FontWeight.Bold)
                                    Text(formatInr(log.totalAmount), fontWeight = FontWeight.Bold, color = RaftoRed)
                                }
                                Text("${log.fuelDate} • ${log.pumpName.ifBlank { "Fuel Station" }} • Odo: ${log.odometerReading} km")
                                if (log.isFullTank) Text("Full Tank ✓", style = MaterialTheme.typography.labelSmall, color = RaftoGreen)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCashbookDialog) {
        var isIncome by remember { mutableStateOf(false) }
        var category by remember { mutableStateOf(CashbookCategory.TOLL) }
        var amount by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCashbookDialog = false },
            title = { Text(tr(lang, "Add Cashbook Entry", "कैशबुक एंट्री जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isIncome, onClick = {
                            isIncome = false; category = CashbookCategory.TOLL
                        }, label = { Text(tr(lang, "Expense", "खर्च")) })
                        FilterChip(selected = isIncome, onClick = {
                            isIncome = true; category = CashbookCategory.OTHER_INCOME
                        }, label = { Text(tr(lang, "Income", "आय")) })
                    }
                    val cats = CashbookCategory.entries.filter { it.isIncome == isIncome }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cats.take(3).forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.labelEn) })
                        }
                    }
                    OutlinedTextField(amount, { amount = it }, label = { Text("Amount (₹) *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.BANK_TRANSFER).forEach { pm ->
                            FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.labelEn) })
                        }
                    }
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        onSaveCashbook(
                            CashbookEntity(
                                organizationId = orgId,
                                vehicleId = vehicles.firstOrNull()?.id,
                                entryDate = LocalDate.now().toString(),
                                entryType = if (isIncome) CashbookEntryType.INCOME else CashbookEntryType.EXPENSE,
                                category = category,
                                amount = amt,
                                paymentMethod = method,
                                notes = notes.trim()
                            )
                        )
                        showCashbookDialog = false
                    }
                }) { Text(tr(lang, "Save", "सहेजें")) }
            },
            dismissButton = { TextButton(onClick = { showCashbookDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }

    if (showFuelDialog) {
        var pump by remember { mutableStateOf("") }
        var litres by remember { mutableStateOf("") }
        var rate by remember { mutableStateOf("92") }
        var odometer by remember { mutableStateOf((vehicles.firstOrNull()?.currentOdometer ?: 0L).toString()) }
        var fullTank by remember { mutableStateOf(true) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }

        AlertDialog(
            onDismissRequest = { showFuelDialog = false },
            title = { Text(tr(lang, "Add Diesel Record", "डीज़ल रिकॉर्ड जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pump, { pump = it }, label = { Text("Petrol Pump Name") }, singleLine = true)
                    OutlinedTextField(litres, { litres = it }, label = { Text("Litres *") }, singleLine = true)
                    OutlinedTextField(rate, { rate = it }, label = { Text("Price / Litre (₹) *") }, singleLine = true)
                    OutlinedTextField(odometer, { odometer = it }, label = { Text("Odometer Reading (km) *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Checkbox(checked = fullTank, onCheckedChange = { fullTank = it })
                        Text(tr(lang, "Full Tank (for reliable mileage)", "फुल टैंक (सटीक माइलेज के लिए)"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PaymentMethod.CASH, PaymentMethod.UPI).forEach { pm ->
                            FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.labelEn) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val l = litres.toDoubleOrNull() ?: 0.0
                    val r = rate.toDoubleOrNull() ?: 0.0
                    val o = odometer.toLongOrNull() ?: 0L
                    val vId = vehicles.firstOrNull()?.id ?: "default-veh"
                    if (l > 0 && r > 0) {
                        onSaveFuel(
                            FuelLogEntity(
                                organizationId = orgId,
                                vehicleId = vId,
                                fuelDate = LocalDate.now().toString(),
                                pumpName = pump.trim(),
                                litres = l,
                                pricePerLitre = r,
                                totalAmount = l * r,
                                odometerReading = o,
                                isFullTank = fullTank,
                                paymentMethod = method
                            )
                        )
                        showFuelDialog = false
                    }
                }) { Text(tr(lang, "Save", "सहेजें")) }
            },
            dismissButton = { TextButton(onClick = { showFuelDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}
