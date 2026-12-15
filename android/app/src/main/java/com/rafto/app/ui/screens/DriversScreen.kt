package com.rafto.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.local.entity.AttendanceEntity
import com.rafto.app.data.local.entity.DriverEntity
import com.rafto.app.data.local.entity.SalaryLedgerEntity
import com.rafto.app.data.local.entity.VehicleEntity
import com.rafto.app.domain.model.*
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DriversScreen(
    lang: AppLanguage,
    role: UserRole,
    drivers: List<DriverEntity>,
    vehicles: List<VehicleEntity>,
    attendance: List<AttendanceEntity>,
    salaryLedger: List<SalaryLedgerEntity>,
    driverPermissions: DriverPermissions,
    orgId: String,
    onSaveDriver: (DriverEntity) -> Unit,
    onSaveAttendance: (AttendanceEntity) -> Unit,
    onSaveSalary: (SalaryLedgerEntity) -> Unit,
    onUpdatePermissions: (DriverPermissions) -> Unit,
    onBack: () -> Unit
) {
    var showAddDriver by remember { mutableStateOf(false) }
    var salaryTarget by remember { mutableStateOf<DriverEntity?>(null) }
    var showPermissionsSheet by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var licence by remember { mutableStateOf("") }
    var licenceExpiry by remember { mutableStateOf("") }
    var salary by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "Drivers & Attendance", "ड्राइवर और उपस्थिति")) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    if (role == UserRole.OWNER) {
                        IconButton(onClick = { showPermissionsSheet = true }) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Driver Permissions")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (role == UserRole.OWNER) {
                FloatingActionButton(onClick = { showAddDriver = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Driver")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(drivers, key = { it.id }) { d ->
                val assignedReg = vehicles.firstOrNull { it.id == d.assignedVehicleId }?.registrationNumber ?: "Unassigned"
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(d.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${tr(lang, "Mobile", "मोबाइल")}: ${d.mobile} • Vehicle: $assignedReg")
                        if (d.licenceNumber.isNotBlank()) Text("DL: ${d.licenceNumber} (Exp: ${d.licenceExpiry})")
                        Text("${tr(lang, "Monthly Salary", "मासिक वेतन")}: ${formatInr(d.monthlySalary)} • ${tr(lang, "Advance", "एडवांस")}: ${formatInr(d.advanceBalance)}")
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                onSaveAttendance(
                                    AttendanceEntity(
                                        organizationId = orgId,
                                        driverId = d.id,
                                        vehicleId = d.assignedVehicleId,
                                        attendanceDate = LocalDate.now().toString(),
                                        checkInTime = System.currentTimeMillis(),
                                        status = AttendanceStatus.PRESENT
                                    )
                                )
                            }) { Text(tr(lang, "Mark Present", "उपस्थिति दर्ज")) }
                            if (role == UserRole.OWNER) {
                                OutlinedButton(onClick = { salaryTarget = d }) {
                                    Text(tr(lang, "Salary / Advance", "वेतन / एडवांस"))
                                }
                            }
                        }
                    }
                }
            }
            if (attendance.isNotEmpty()) {
                item {
                    Text(tr(lang, "Recent Attendance", "हाल की उपस्थिति"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(attendance.take(10), key = { it.id }) { a ->
                    val dName = drivers.firstOrNull { it.id == a.driverId }?.name ?: "Driver"
                    Text("• ${a.attendanceDate} — $dName (${a.status.name})")
                }
            }
            if (salaryLedger.isNotEmpty()) {
                item {
                    Text(tr(lang, "Salary & Advance Ledger", "वेतन और एडवांस खाता"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(salaryLedger.take(10), key = { it.id }) { s ->
                    val dName = drivers.firstOrNull { it.id == s.driverId }?.name ?: "Driver"
                    Text("• ${s.entryDate} — $dName: ${s.entryType.name} ${formatInr(s.amount)}")
                }
            }
        }
    }

    if (showAddDriver) {
        AlertDialog(
            onDismissRequest = { showAddDriver = false },
            title = { Text(tr(lang, "Add Driver", "ड्राइवर जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Driver Name *") }, singleLine = true)
                    OutlinedTextField(mobile, { mobile = it }, label = { Text("Mobile *") }, singleLine = true)
                    OutlinedTextField(licence, { licence = it }, label = { Text("Licence No") }, singleLine = true)
                    OutlinedTextField(licenceExpiry, { licenceExpiry = it }, label = { Text("Licence Expiry (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(salary, { salary = it }, label = { Text("Monthly Salary (₹)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && mobile.isNotBlank()) {
                        onSaveDriver(
                            DriverEntity(
                                organizationId = orgId,
                                name = name.trim(),
                                mobile = mobile.trim(),
                                licenceNumber = licence.trim(),
                                licenceExpiry = licenceExpiry.trim(),
                                assignedVehicleId = vehicles.firstOrNull()?.id,
                                monthlySalary = salary.toDoubleOrNull() ?: 0.0
                            )
                        )
                        showAddDriver = false
                    }
                }) { Text(tr(lang, "Save", "सहेजें")) }
            },
            dismissButton = { TextButton(onClick = { showAddDriver = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }

    salaryTarget?.let { driver ->
        var amt by remember { mutableStateOf("") }
        var entryType by remember { mutableStateOf(SalaryEntryType.ADVANCE) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { salaryTarget = null },
            title = { Text("${driver.name} — ${tr(lang, "Salary / Advance", "वेतन / एडवांस")}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SalaryEntryType.entries.forEach { t ->
                            FilterChip(selected = entryType == t, onClick = { entryType = t }, label = { Text(t.name) })
                        }
                    }
                    OutlinedTextField(amt, { amt = it }, label = { Text("Amount (₹) *") }, singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PaymentMethod.CASH, PaymentMethod.UPI, PaymentMethod.BANK_TRANSFER).forEach { pm ->
                            FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.labelEn) })
                        }
                    }
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val value = amt.toDoubleOrNull() ?: 0.0
                    if (value > 0) {
                        onSaveSalary(
                            SalaryLedgerEntity(
                                organizationId = orgId,
                                driverId = driver.id,
                                entryDate = LocalDate.now().toString(),
                                entryType = entryType,
                                amount = value,
                                paymentMethod = method,
                                notes = notes.trim()
                            )
                        )
                        salaryTarget = null
                    }
                }) { Text(tr(lang, "Save", "सहेजें")) }
            },
            dismissButton = { TextButton(onClick = { salaryTarget = null }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }

    if (showPermissionsSheet) {
        ModalBottomSheet(onDismissRequest = { showPermissionsSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(lang, "Driver Access Permissions", "ड्राइवर अनुमतियाँ"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                PermSwitchRow(tr(lang, "View All Trips", "सभी ट्रिप्स देखें"), driverPermissions.canViewAllTrips) {
                    onUpdatePermissions(driverPermissions.copy(canViewAllTrips = it))
                }
                PermSwitchRow(tr(lang, "View All Customers", "सभी ग्राहक देखें"), driverPermissions.canViewAllCustomers) {
                    onUpdatePermissions(driverPermissions.copy(canViewAllCustomers = it))
                }
                PermSwitchRow(tr(lang, "Share Customer Statements", "ग्राहक स्टेटमेंट भेजें"), driverPermissions.canShareStatements) {
                    onUpdatePermissions(driverPermissions.copy(canShareStatements = it))
                }
                PermSwitchRow(tr(lang, "View Loan & EMI Details", "लोन / EMI देखें"), driverPermissions.canViewLoans) {
                    onUpdatePermissions(driverPermissions.copy(canViewLoans = it))
                }
                PermSwitchRow(tr(lang, "Share Live GPS on Trips", "ट्रिप पर लाइव GPS साझा करें"), driverPermissions.canShareGps) {
                    onUpdatePermissions(driverPermissions.copy(canShareGps = it))
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PermSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.padding(top = 12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
