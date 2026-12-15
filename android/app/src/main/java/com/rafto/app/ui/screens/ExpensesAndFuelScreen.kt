package com.rafto.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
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
import com.rafto.app.ui.theme.RaftoAmber
import com.rafto.app.ui.theme.RaftoBlue
import com.rafto.app.ui.theme.RaftoGreen
import com.rafto.app.ui.theme.RaftoRed
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCashbookSheet by remember { mutableStateOf(false) }
    var showFuelSheet by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { if (selectedTab == 0) showCashbookSheet = true else showFuelSheet = true }) {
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
                                    if (item.billPhotoUri.isNotBlank()) Text("Receipt Attached ✓", style = MaterialTheme.typography.labelSmall, color = RaftoBlue)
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
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (log.isFullTank) Text("Full Tank ✓", style = MaterialTheme.typography.labelSmall, color = RaftoGreen)
                                    if (log.billPhotoUri.isNotBlank()) Text("Bill Attached ✓", style = MaterialTheme.typography.labelSmall, color = RaftoBlue)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCashbookSheet) {
        var isIncome by remember { mutableStateOf(false) }
        var category by remember { mutableStateOf(CashbookCategory.TOLL) }
        var amount by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var notes by remember { mutableStateOf("") }
        var billUri by remember { mutableStateOf("") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) billUri = uri.toString()
        }

        ModalBottomSheet(onDismissRequest = { showCashbookSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(tr(lang, "Add Cashbook Entry", "कैशबुक एंट्री जोड़ें"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isIncome, onClick = {
                        isIncome = false; category = CashbookCategory.TOLL
                    }, label = { Text(tr(lang, "Expense", "खर्च")) })
                    FilterChip(selected = isIncome, onClick = {
                        isIncome = true; category = CashbookCategory.OTHER_INCOME
                    }, label = { Text(tr(lang, "Income", "आय")) })
                }
                Text(tr(lang, "Category", "श्रेणी"), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CashbookCategory.entries.filter { it.isIncome == isIncome }.forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(if (lang == AppLanguage.HINDI) c.labelHi else c.labelEn) }
                        )
                    }
                }
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount (₹) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.labelEn) })
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (billUri.isBlank()) tr(lang, "Attach Bill / Receipt Photo", "बिल / रसीद फोटो जोड़ें") else "Bill Photo Attached ✓")
                }
                Button(
                    onClick = {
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
                                    billPhotoUri = billUri,
                                    notes = notes.trim()
                                )
                            )
                            showCashbookSheet = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(tr(lang, "Save Entry", "एंट्री सहेजें"), fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showFuelSheet) {
        val activeVehicle = vehicles.firstOrNull()
        var pump by remember { mutableStateOf("") }
        var litres by remember { mutableStateOf("") }
        var rate by remember { mutableStateOf("92") }
        var odometer by remember { mutableStateOf((activeVehicle?.currentOdometer ?: 0L).toString()) }
        var fullTank by remember { mutableStateOf(true) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var billUri by remember { mutableStateOf("") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) billUri = uri.toString()
        }

        val calcTotal = (litres.toDoubleOrNull() ?: 0.0) * (rate.toDoubleOrNull() ?: 0.0)
        val odoVal = odometer.toLongOrNull() ?: 0L
        val odoWarning = activeVehicle != null && odoVal > 0 && odoVal < activeVehicle.currentOdometer

        ModalBottomSheet(onDismissRequest = { showFuelSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(tr(lang, "Add Diesel Record", "डीज़ल रिकॉर्ड जोड़ें"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(pump, { pump = it }, label = { Text("Petrol Pump Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(litres, { litres = it }, label = { Text("Litres *") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(rate, { rate = it }, label = { Text("Rate ₹/L *") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("${tr(lang, "Total Amount", "कुल राशि")}: ${formatInr(calcTotal)}", fontWeight = FontWeight.Bold, color = RaftoBlue)
                OutlinedTextField(odometer, { odometer = it }, label = { Text("Odometer Reading (km) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (odoWarning) {
                    Text(
                        tr(lang, "Warning: Odometer is lower than vehicle's last reading (${activeVehicle?.currentOdometer} km).", "चेतावनी: ओडोमीटर पिछले रिकॉर्ड (${activeVehicle?.currentOdometer} km) से कम है।"),
                        color = RaftoAmber,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(checked = fullTank, onCheckedChange = { fullTank = it })
                    Text(tr(lang, "Full Tank (for reliable mileage)", "फुल टैंक (सटीक माइलेज के लिए)"), modifier = Modifier.padding(top = 12.dp))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.labelEn) })
                    }
                }
                OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (billUri.isBlank()) tr(lang, "Attach Diesel Bill Photo", "डीज़ल बिल फोटो जोड़ें") else "Bill Photo Attached ✓")
                }
                Button(
                    onClick = {
                        val l = litres.toDoubleOrNull() ?: 0.0
                        val r = rate.toDoubleOrNull() ?: 0.0
                        val vId = activeVehicle?.id ?: "default-veh"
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
                                    odometerReading = odoVal,
                                    isFullTank = fullTank,
                                    paymentMethod = method,
                                    billPhotoUri = billUri
                                )
                            )
                            showFuelSheet = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(tr(lang, "Save Diesel Record", "डीज़ल रिकॉर्ड सहेजें"), fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
