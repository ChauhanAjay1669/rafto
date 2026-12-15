package com.rafto.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.local.entity.VehicleEntity
import com.rafto.app.domain.model.AppLanguage
import com.rafto.app.domain.model.UserRole
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehiclesScreen(
    lang: AppLanguage,
    role: UserRole,
    vehicles: List<VehicleEntity>,
    orgId: String,
    onSaveVehicle: (VehicleEntity) -> Unit,
    onBack: () -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    var regNo by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Goods Carrier") }
    var engineNo by remember { mutableStateOf("") }
    var chassisNo by remember { mutableStateOf("") }
    var odometer by remember { mutableStateOf("") }
    var purchasePrice by remember { mutableStateOf("") }
    var loanProvider by remember { mutableStateOf("") }
    var emi by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "Vehicles", "वाहन प्रबंधन")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } }
            )
        },
        floatingActionButton = {
            if (role == UserRole.OWNER) {
                FloatingActionButton(onClick = { showForm = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Vehicle")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (vehicles.isEmpty()) {
                item {
                    Text(tr(lang, "No vehicles added yet. Tap + to add your vehicle.", "अभी कोई वाहन नहीं जोड़ा गया है।"))
                }
            }
            items(vehicles, key = { it.id }) { v ->
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(v.registrationNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text("${v.brand} ${v.model} • ${v.category}")
                        Text("${tr(lang, "Current Odometer", "वर्तमान ओडोमीटर")}: ${v.currentOdometer} km")
                        if (role == UserRole.OWNER && v.purchasePrice > 0) {
                            Text("${tr(lang, "Purchase Price", "खरीद मूल्य")}: ${formatInr(v.purchasePrice)}")
                            if (v.monthlyEmi > 0) Text("EMI: ${formatInr(v.monthlyEmi)} (${v.loanProvider})")
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(tr(lang, "Add Vehicle", "वाहन जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(regNo, { regNo = it.uppercase() }, label = { Text("Registration No *") }, singleLine = true)
                    OutlinedTextField(brand, { brand = it }, label = { Text("Brand (e.g. Tata) *") }, singleLine = true)
                    OutlinedTextField(model, { model = it }, label = { Text("Model (e.g. Ultra T.7) *") }, singleLine = true)
                    OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(odometer, { odometer = it }, label = { Text("Current Odometer (km)") }, singleLine = true)
                    OutlinedTextField(engineNo, { engineNo = it }, label = { Text("Engine No") }, singleLine = true)
                    OutlinedTextField(chassisNo, { chassisNo = it }, label = { Text("Chassis No") }, singleLine = true)
                    OutlinedTextField(purchasePrice, { purchasePrice = it }, label = { Text("Purchase Price (₹)") }, singleLine = true)
                    OutlinedTextField(loanProvider, { loanProvider = it }, label = { Text("Loan Provider") }, singleLine = true)
                    OutlinedTextField(emi, { emi = it }, label = { Text("Monthly EMI (₹)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (regNo.isNotBlank() && brand.isNotBlank()) {
                        onSaveVehicle(
                            VehicleEntity(
                                organizationId = orgId,
                                registrationNumber = regNo.trim(),
                                brand = brand.trim(),
                                model = model.trim(),
                                category = category.trim(),
                                engineNumber = engineNo.trim(),
                                chassisNumber = chassisNo.trim(),
                                currentOdometer = odometer.toLongOrNull() ?: 0L,
                                purchasePrice = purchasePrice.toDoubleOrNull() ?: 0.0,
                                loanProvider = loanProvider.trim(),
                                monthlyEmi = emi.toDoubleOrNull() ?: 0.0
                            )
                        )
                        showForm = false
                    }
                }) { Text(tr(lang, "Save", "सहेजें")) }
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}
