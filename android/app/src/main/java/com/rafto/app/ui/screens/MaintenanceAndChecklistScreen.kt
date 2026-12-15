package com.rafto.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.local.entity.ChecklistEntity
import com.rafto.app.data.local.entity.MaintenanceEntity
import com.rafto.app.data.local.entity.VehicleEntity
import com.rafto.app.domain.model.AppLanguage
import com.rafto.app.domain.model.ServiceType
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr
import com.rafto.app.ui.theme.RaftoAmber
import com.rafto.app.ui.theme.RaftoGreen
import com.rafto.app.ui.theme.RaftoRed
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceScreen(
    lang: AppLanguage,
    logs: List<MaintenanceEntity>,
    vehicles: List<VehicleEntity>,
    orgId: String,
    onSaveMaintenance: (MaintenanceEntity) -> Unit,
    onBack: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    val totalSpend = logs.sumOf { it.cost }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "Vehicle Maintenance", "वाहन रखरखाव")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, contentDescription = "Add Maintenance") }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(tr(lang, "Total Maintenance Spend", "कुल रखरखाव खर्च"), style = MaterialTheme.typography.labelMedium)
                        Text(formatInr(totalSpend), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = RaftoRed)
                    }
                }
            }
            items(logs, key = { it.id }) { m ->
                ElevatedCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (lang == AppLanguage.HINDI) m.serviceType.labelHi else m.serviceType.labelEn, fontWeight = FontWeight.Bold)
                            Text(formatInr(m.cost), fontWeight = FontWeight.Bold, color = RaftoRed)
                        }
                        Text("${m.serviceDate} • Odo: ${m.odometerAtService} km • ${m.serviceCentreName}")
                        if (m.sparePartsDetails.isNotBlank()) Text("Parts: ${m.sparePartsDetails}")
                        if (m.nextServiceOdometer != null || m.nextServiceDate.isNotBlank()) {
                            Text("Next Service: ${m.nextServiceDate} / ${m.nextServiceOdometer ?: "-"} km", color = RaftoAmber)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var serviceType by remember { mutableStateOf(ServiceType.ENGINE_OIL) }
        var cost by remember { mutableStateOf("") }
        var odo by remember { mutableStateOf((vehicles.firstOrNull()?.currentOdometer ?: 0L).toString()) }
        var centre by remember { mutableStateOf("") }
        var parts by remember { mutableStateOf("") }
        var nextOdo by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "Add Service / Repair", "सर्विस या मरम्मत जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ServiceType.ENGINE_OIL, ServiceType.TYRE, ServiceType.BRAKE, ServiceType.REPAIR).forEach { st ->
                            FilterChip(selected = serviceType == st, onClick = { serviceType = st }, label = { Text(st.name) })
                        }
                    }
                    OutlinedTextField(cost, { cost = it }, label = { Text("Cost (₹) *") }, singleLine = true)
                    OutlinedTextField(odo, { odo = it }, label = { Text("Odometer (km)") }, singleLine = true)
                    OutlinedTextField(centre, { centre = it }, label = { Text("Service Centre") }, singleLine = true)
                    OutlinedTextField(parts, { parts = it }, label = { Text("Spare Parts") }, singleLine = true)
                    OutlinedTextField(nextOdo, { nextOdo = it }, label = { Text("Next Service Odometer (km)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveMaintenance(
                        MaintenanceEntity(
                            organizationId = orgId,
                            vehicleId = vehicles.firstOrNull()?.id ?: "default-veh",
                            serviceDate = LocalDate.now().toString(),
                            serviceType = serviceType,
                            odometerAtService = odo.toLongOrNull() ?: 0L,
                            cost = cost.toDoubleOrNull() ?: 0.0,
                            serviceCentreName = centre.trim(),
                            sparePartsDetails = parts.trim(),
                            nextServiceOdometer = nextOdo.toLongOrNull()
                        )
                    )
                    showAdd = false
                }) { Text(tr(lang, "Save", "सहेजें")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistScreen(
    lang: AppLanguage,
    checklists: List<ChecklistEntity>,
    vehicles: List<VehicleEntity>,
    orgId: String,
    onSaveChecklist: (ChecklistEntity) -> Unit,
    onBack: () -> Unit
) {
    var tyres by remember { mutableStateOf(true) }
    var brakes by remember { mutableStateOf(true) }
    var headlights by remember { mutableStateOf(true) }
    var indicators by remember { mutableStateOf(true) }
    var mirrors by remember { mutableStateOf(true) }
    var horn by remember { mutableStateOf(true) }
    var fuel by remember { mutableStateOf(true) }
    var engine by remember { mutableStateOf(true) }
    var docs by remember { mutableStateOf(true) }
    var issues by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "Pre-Trip Vehicle Checklist", "प्री-ट्रिप वाहन जांच")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                val items = listOf(
                    Triple(tr(lang, "Tyres", "टायर"), tyres) { v: Boolean -> tyres = v },
                    Triple(tr(lang, "Brakes", "ब्रेक"), brakes) { v: Boolean -> brakes = v },
                    Triple(tr(lang, "Headlights", "हेडलाइट"), headlights) { v: Boolean -> headlights = v },
                    Triple(tr(lang, "Indicators", "इंडिकेटर"), indicators) { v: Boolean -> indicators = v },
                    Triple(tr(lang, "Mirrors", "शीशे"), mirrors) { v: Boolean -> mirrors = v },
                    Triple(tr(lang, "Horn", "हॉर्न"), horn) { v: Boolean -> horn = v },
                    Triple(tr(lang, "Fuel", "ईंधन"), fuel) { v: Boolean -> fuel = v },
                    Triple(tr(lang, "Engine Condition", "इंजन स्थिति"), engine) { v: Boolean -> engine = v },
                    Triple(tr(lang, "Vehicle Documents", "वाहन दस्तावेज़"), docs) { v: Boolean -> docs = v }
                )
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        items.forEach { (label, checked, onToggle) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(label, modifier = Modifier.padding(top = 12.dp))
                                Switch(checked = checked, onCheckedChange = onToggle)
                            }
                        }
                        OutlinedTextField(
                            value = issues,
                            onValueChange = { issues = it },
                            label = { Text(tr(lang, "Report Problem / Notes", "समस्या या नोट्स लिखें")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                onSaveChecklist(
                                    ChecklistEntity(
                                        organizationId = orgId,
                                        vehicleId = vehicles.firstOrNull()?.id ?: "default-veh",
                                        driverId = "current-driver",
                                        checkDate = LocalDate.now().toString(),
                                        tyresOk = tyres, brakesOk = brakes, headlightsOk = headlights,
                                        indicatorsOk = indicators, mirrorsOk = mirrors, hornOk = horn,
                                        fuelOk = fuel, engineOk = engine, documentsOk = docs,
                                        issuesReported = issues.trim()
                                    )
                                )
                                issues = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(tr(lang, "Submit Checklist", "चेकलिस्ट जमा करें"))
                        }
                    }
                }
            }
            items(checklists, key = { it.id }) { c ->
                val allOk = c.tyresOk && c.brakesOk && c.headlightsOk && c.indicatorsOk && c.mirrorsOk && c.hornOk && c.fuelOk && c.engineOk && c.documentsOk
                ElevatedCard(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${c.checkDate} — ${if (allOk) "PASS ✓" else "ISSUES FOUND"}", color = if (allOk) RaftoGreen else RaftoAmber, fontWeight = FontWeight.Bold)
                        if (c.issuesReported.isNotBlank()) Text(c.issuesReported)
                    }
                }
            }
        }
    }
}
