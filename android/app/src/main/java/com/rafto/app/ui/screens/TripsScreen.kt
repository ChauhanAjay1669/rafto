package com.rafto.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.local.entity.CashbookEntity
import com.rafto.app.data.local.entity.TripEntity
import com.rafto.app.data.local.entity.VehicleEntity
import com.rafto.app.domain.calculator.TripProfitCalculator
import com.rafto.app.domain.model.*
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr
import com.rafto.app.ui.theme.RaftoAmber
import com.rafto.app.ui.theme.RaftoBlue
import com.rafto.app.ui.theme.RaftoGreen
import com.rafto.app.ui.theme.RaftoRed
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TripsScreen(
    lang: AppLanguage,
    vehicles: List<VehicleEntity>,
    trips: List<TripEntity>,
    cashbook: List<CashbookEntity>,
    orgId: String,
    onSaveTrip: (TripEntity, PaymentMethod) -> Unit,
    onCheckDuplicate: suspend (TripEntity) -> Boolean,
    onRecordPayment: (tripId: String, amount: Double, method: PaymentMethod) -> Unit,
    onStartGpsForTrip: (String) -> Unit,
    onStopGps: () -> Unit,
    onOpenMap: () -> Unit
) {
    var statusFilter by remember { mutableStateOf<TripStatus?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var detailTripTarget by remember { mutableStateOf<TripEntity?>(null) }
    var completeTripTarget by remember { mutableStateOf<TripEntity?>(null) }
    var payTripTarget by remember { mutableStateOf<TripEntity?>(null) }

    val filtered = trips.filter { statusFilter == null || it.status == statusFilter }
    val today = LocalDate.now().toString()
    val todayFreight = trips.filter { it.tripDate == today }.sumOf { it.freightAmount }
    val todayKm = trips.filter { it.tripDate == today }.sumOf { it.totalKm }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddSheet = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Trip")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${tr(lang, "Today", "आज")}: ${trips.count { it.tripDate == today }} ${tr(lang, "trips", "ट्रिप्स")}", fontWeight = FontWeight.Bold)
                    Text("$todayKm km • ${formatInr(todayFreight)}", fontWeight = FontWeight.Bold, color = RaftoBlue)
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text(tr(lang, "All", "सभी")) })
                TripStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(if (lang == AppLanguage.HINDI) st.labelHi else st.labelEn) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filtered.isEmpty()) {
                    item { Text(tr(lang, "No trips found. Tap + to create a trip.", "कोई ट्रिप नहीं मिली। नई ट्रिप के लिए + दबाएं।")) }
                }
                items(filtered, key = { it.id }) { trip ->
                    val netProfit = TripProfitCalculator.calculateNetProfit(trip, cashbook)
                    ElevatedCard(
                        onClick = { detailTripTarget = trip },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${trip.pickupLocation} → ${trip.destination}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                AssistChip(onClick = {}, label = { Text(if (lang == AppLanguage.HINDI) trip.status.labelHi else trip.status.labelEn) })
                            }
                            Text("${trip.tripCode} • ${trip.tripDate} • ${trip.customerName}")
                            Text("${tr(lang, "Goods", "माल")}: ${trip.goodsType} (${trip.goodsWeightKg} kg)")
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${tr(lang, "Freight", "भाड़ा")}: ${formatInr(trip.freightAmount)}", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${tr(lang, "Due", "बाकी")}: ${formatInr(trip.remainingPayment)}",
                                    color = if (trip.remainingPayment > 0) RaftoAmber else RaftoGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${tr(lang, "Distance", "दूरी")}: ${trip.totalKm} km")
                                Text("${tr(lang, "Trip Profit", "ट्रिप मुनाफा")}: ${formatInr(netProfit)}", color = RaftoGreen, fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (trip.status == TripStatus.PLANNED) {
                                    Button(onClick = {
                                        onSaveTrip(trip.copy(status = TripStatus.STARTED, startTime = System.currentTimeMillis()), PaymentMethod.CASH)
                                        onStartGpsForTrip(trip.id)
                                    }) { Text(tr(lang, "Start Trip", "ट्रिप शुरू")) }
                                }
                                if (trip.status == TripStatus.STARTED || trip.status == TripStatus.IN_PROGRESS) {
                                    Button(onClick = { completeTripTarget = trip }) {
                                        Text(tr(lang, "Complete", "पूर्ण करें"))
                                    }
                                }
                                if (trip.remainingPayment > 0) {
                                    OutlinedButton(onClick = { payTripTarget = trip }) {
                                        Text(tr(lang, "Collect Payment", "भुगतान लें"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddTripSheet(
            lang = lang,
            vehicles = vehicles,
            orgId = orgId,
            onCheckDuplicate = onCheckDuplicate,
            onSave = { trip, method ->
                onSaveTrip(trip, method)
                showAddSheet = false
            },
            onDismiss = { showAddSheet = false }
        )
    }

    detailTripTarget?.let { t ->
        val netProfit = TripProfitCalculator.calculateNetProfit(t, cashbook)
        ModalBottomSheet(onDismissRequest = { detailTripTarget = null }) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${t.pickupLocation} → ${t.destination}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = RaftoBlue)
                Text("${t.tripCode} • ${t.tripDate} • ${t.status.labelEn}")
                Text("Customer: ${t.customerName} (${t.customerContact.ifBlank { "N/A" }})")
                Text("Goods: ${t.goodsType} (${t.goodsWeightKg} kg)")
                Text("Odometer: ${t.startOdometer} -> ${t.endOdometer} km (Total: ${t.totalKm} km)")
                Text("Freight: ${formatInr(t.freightAmount)} • Advance: ${formatInr(t.advancePayment)} • Due: ${formatInr(t.remainingPayment)}")
                Text("Net Trip Profit: ${formatInr(netProfit)}", fontWeight = FontWeight.Bold, color = RaftoGreen)
                if (t.notes.isNotBlank()) Text("Notes: ${t.notes}")
                if (t.deliveryReceiptUri.isNotBlank()) Text("Delivery Receipt Attached ✓", color = RaftoBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { detailTripTarget = null; onOpenMap() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "Live Map", "मैप देखें"))
                    }
                    if (t.status != TripStatus.COMPLETED && t.status != TripStatus.CANCELLED) {
                        OutlinedButton(
                            onClick = {
                                onSaveTrip(t.copy(status = TripStatus.CANCELLED), PaymentMethod.CASH)
                                detailTripTarget = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(tr(lang, "Cancel Trip", "ट्रिप रद्द"), color = RaftoRed) }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    completeTripTarget?.let { target ->
        var endOdo by remember { mutableStateOf(target.startOdometer.toString()) }
        AlertDialog(
            onDismissRequest = { completeTripTarget = null },
            title = { Text(tr(lang, "Complete Trip", "ट्रिप पूर्ण करें")) },
            text = {
                OutlinedTextField(
                    value = endOdo,
                    onValueChange = { endOdo = it },
                    label = { Text(tr(lang, "Ending Odometer (km)", "अंतिम ओडोमीटर (km)")) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val end = endOdo.toLongOrNull() ?: target.startOdometer
                    onSaveTrip(
                        target.copy(
                            status = TripStatus.COMPLETED,
                            endTime = System.currentTimeMillis(),
                            endOdometer = end,
                            totalKm = (end - target.startOdometer).coerceAtLeast(0L)
                        ),
                        PaymentMethod.CASH
                    )
                    onStopGps()
                    completeTripTarget = null
                }) { Text(tr(lang, "Complete", "पूर्ण")) }
            },
            dismissButton = { TextButton(onClick = { completeTripTarget = null }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }

    payTripTarget?.let { target ->
        var amt by remember { mutableStateOf(target.remainingPayment.toInt().toString()) }
        var method by remember { mutableStateOf(PaymentMethod.UPI) }
        AlertDialog(
            onDismissRequest = { payTripTarget = null },
            title = { Text(tr(lang, "Record Remaining Payment", "बाकी भुगतान दर्ज करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(amt, { amt = it }, label = { Text("Amount (₹)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.BANK_TRANSFER).forEach { pm ->
                            FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.labelEn) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val value = amt.toDoubleOrNull() ?: 0.0
                    if (value > 0) onRecordPayment(target.id, value, method)
                    payTripTarget = null
                }) { Text(tr(lang, "Save", "सहेजें")) }
            },
            dismissButton = { TextButton(onClick = { payTripTarget = null }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddTripSheet(
    lang: AppLanguage,
    vehicles: List<VehicleEntity>,
    orgId: String,
    onCheckDuplicate: suspend (TripEntity) -> Boolean,
    onSave: (TripEntity, PaymentMethod) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedVehId by remember { mutableStateOf(vehicles.firstOrNull()?.id ?: "default-veh") }
    var pickup by remember { mutableStateOf("") }
    var dest by remember { mutableStateOf("") }
    var customer by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var goods by remember { mutableStateOf("General Cargo") }
    var weight by remember { mutableStateOf("") }
    var freight by remember { mutableStateOf("") }
    var advance by remember { mutableStateOf("") }
    var advMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var startOdo by remember { mutableStateOf((vehicles.firstOrNull()?.currentOdometer ?: 0L).toString()) }
    var notes by remember { mutableStateOf("") }
    var receiptUri by remember { mutableStateOf("") }
    var duplicateWarning by remember { mutableStateOf(false) }

    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) receiptUri = uri.toString()
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(tr(lang, "Create New Trip", "नई ट्रिप बनाएं"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (vehicles.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    vehicles.forEach { v ->
                        FilterChip(selected = selectedVehId == v.id, onClick = { selectedVehId = v.id }, label = { Text(v.registrationNumber) })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(pickup, { pickup = it }, label = { Text("Pickup *") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(dest, { dest = it }, label = { Text("Destination *") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(customer, { customer = it }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(contact, { contact = it }, label = { Text("Mobile") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(goods, { goods = it }, label = { Text("Goods Type") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(weight, { weight = it }, label = { Text("Weight (kg)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(freight, { freight = it }, label = { Text("Freight (₹) *") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(advance, { advance = it }, label = { Text("Advance (₹)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PaymentMethod.entries.forEach { pm ->
                    FilterChip(selected = advMethod == pm, onClick = { advMethod = pm }, label = { Text(pm.labelEn) })
                }
            }
            OutlinedTextField(startOdo, { startOdo = it }, label = { Text("Starting Odometer (km)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            OutlinedButton(onClick = { receiptPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (receiptUri.isBlank()) tr(lang, "Attach Receipt / LR Photo", "रसीद / बिल्टी फोटो जोड़ें") else "Receipt Attached ✓")
            }
            if (duplicateWarning) {
                Text(
                    tr(lang, "Similar trip already exists today! Tap Save again to confirm.", "आज ऐसी ही ट्रिप पहले से मौजूद है! पुष्टि के लिए फिर से सहेजें दबाएं।"),
                    color = RaftoAmber,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Button(
                onClick = {
                    val candidate = TripEntity(
                        organizationId = orgId,
                        vehicleId = selectedVehId,
                        tripCode = "TRP-${System.currentTimeMillis().toString().takeLast(5)}",
                        tripDate = LocalDate.now().toString(),
                        pickupLocation = pickup.trim(),
                        destination = dest.trim(),
                        customerName = customer.trim(),
                        customerContact = contact.trim(),
                        goodsType = goods.trim(),
                        goodsWeightKg = weight.toDoubleOrNull() ?: 0.0,
                        freightAmount = freight.toDoubleOrNull() ?: 0.0,
                        advancePayment = advance.toDoubleOrNull() ?: 0.0,
                        startOdometer = startOdo.toLongOrNull() ?: 0L,
                        deliveryReceiptUri = receiptUri,
                        notes = notes.trim()
                    )
                    if (pickup.isNotBlank() && dest.isNotBlank() && customer.isNotBlank()) {
                        scope.launch {
                            if (!duplicateWarning && onCheckDuplicate(candidate)) {
                                duplicateWarning = true
                            } else {
                                onSave(candidate, advMethod)
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text(tr(lang, "Save Trip", "ट्रिप सहेजें"), fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(16.dp))
        }
    }
}
