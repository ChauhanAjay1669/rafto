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
import com.rafto.app.data.local.entity.AttendanceEntity
import com.rafto.app.data.local.entity.DriverEntity
import com.rafto.app.data.local.entity.SalaryLedgerEntity
import com.rafto.app.data.local.entity.VehicleEntity
import com.rafto.app.domain.model.*
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriversScreen(
    lang: AppLanguage,
    role: UserRole,
    drivers: List<DriverEntity>,
    vehicles: List<VehicleEntity>,
    attendance: List<AttendanceEntity>,
    salaryLedger: List<SalaryLedgerEntity>,
    orgId: String,
    onSaveDriver: (DriverEntity) -> Unit,
    onSaveAttendance: (AttendanceEntity) -> Unit,
    onSaveSalary: (SalaryLedgerEntity) -> Unit,
    onBack: () -> Unit
) {
    var showAddDriver by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var licence by remember { mutableStateOf("") }
    var licenceExpiry by remember { mutableStateOf("") }
    var salary by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "Drivers & Attendance", "ड्राइवर और उपस्थिति")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } }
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
                            }) { Text(tr(lang, "Mark Present", "उपस्थिति दर्ज करें")) }
                            if (role == UserRole.OWNER) {
                                OutlinedButton(onClick = {
                                    onSaveSalary(
                                        SalaryLedgerEntity(
                                            organizationId = orgId,
                                            driverId = d.id,
                                            entryDate = LocalDate.now().toString(),
                                            entryType = SalaryEntryType.ADVANCE,
                                            amount = 500.0,
                                            notes = "Daily Advance"
                                        )
                                    )
                                }) { Text("+₹500 Advance") }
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
}
