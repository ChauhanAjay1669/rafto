package com.rafto.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.local.entity.TripEntity
import com.rafto.app.data.local.entity.VehicleEntity
import com.rafto.app.data.preferences.SessionState
import com.rafto.app.domain.calculator.CashbookSummary
import com.rafto.app.domain.calculator.MileageResult
import com.rafto.app.domain.model.TripStatus
import com.rafto.app.domain.model.UserRole
import com.rafto.app.ui.common.*
import com.rafto.app.ui.theme.*
import java.time.LocalDate

@Composable
fun DashboardScreen(
    session: SessionState,
    vehicles: List<VehicleEntity>,
    trips: List<TripEntity>,
    cashbookSummary: CashbookSummary,
    mileageResult: MileageResult,
    isGpsTrackingActive: Boolean,
    expiringDocsCount: Int,
    onSelectActiveVehicle: (String?) -> Unit,
    onNavigate: (String) -> Unit,
    onDriverCheckIn: () -> Unit
) {
    val lang = session.language
    val today = LocalDate.now().toString()
    val filteredTrips = if (session.activeVehicleId == null) trips else trips.filter { it.vehicleId == session.activeVehicleId }
    val todayTrips = filteredTrips.filter { it.tripDate == today }
    val activeTrip = filteredTrips.firstOrNull { it.status == TripStatus.STARTED || it.status == TripStatus.IN_PROGRESS }
    var showAlertsDialog by remember { mutableStateOf(false) }

    val pendingDueCount = filteredTrips.count { it.remainingPayment > 0 }
    val alertCount = expiringDocsCount + pendingDueCount

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr(lang, "Welcome, ${session.fullName}", "नमस्ते, ${session.fullName}"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (session.role == UserRole.OWNER) tr(lang, "Owner Business Dashboard", "मालिक बिज़नेस डैशबोर्ड")
                        else tr(lang, "Driver Duty Dashboard", "ड्राइवर ड्यूटी डैशबोर्ड"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isGpsTrackingActive) {
                        AssistChip(
                            onClick = { onNavigate("gps") },
                            label = { Text(tr(lang, "GPS Live", "GPS चालू")) },
                            leadingIcon = { LivePulseDot(RaftoGreen) }
                        )
                    }
                    BadgedBox(badge = { if (alertCount > 0) Badge { Text("$alertCount") } }) {
                        IconButton(onClick = { showAlertsDialog = true }) {
                            Icon(Icons.Default.Notifications, contentDescription = "Alerts")
                        }
                    }
                }
            }
        }

        // Multi-Vehicle Switcher Bar (Owner)
        if (session.role == UserRole.OWNER && vehicles.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = session.activeVehicleId == null,
                        onClick = { onSelectActiveVehicle(null) },
                        label = { Text(tr(lang, "All Vehicles (${vehicles.size})", "सभी वाहन (${vehicles.size})")) }
                    )
                    vehicles.forEach { v ->
                        FilterChip(
                            selected = session.activeVehicleId == v.id,
                            onClick = { onSelectActiveVehicle(v.id) },
                            label = { Text(v.registrationNumber) }
                        )
                    }
                }
            }
        }

        if (session.role == UserRole.OWNER) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KpiCard(
                        title = tr(lang, "Cash Balance", "नकद बैलेंस"),
                        value = formatInr(cashbookSummary.cashBalance),
                        icon = Icons.Default.Payments,
                        accentColor = RaftoGreen,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = tr(lang, "Bank / UPI", "बैंक / UPI"),
                        value = formatInr(cashbookSummary.bankUpiBalance),
                        icon = Icons.Default.AccountBalance,
                        accentColor = RaftoBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KpiCard(
                        title = tr(lang, "Total Income", "कुल आय"),
                        value = formatInr(cashbookSummary.totalIncome),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = RaftoTeal,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = tr(lang, "Total Expenses", "कुल खर्च"),
                        value = formatInr(cashbookSummary.totalExpense),
                        icon = Icons.AutoMirrored.Filled.TrendingDown,
                        accentColor = RaftoRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            // Visual Profit & Cashflow Bar Card
            item {
                val pendingPayments = filteredTrips.sumOf { it.remainingPayment }
                val maxFlow = maxOf(cashbookSummary.totalIncome, cashbookSummary.totalExpense, 1.0)
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(tr(lang, "Net Operating Profit", "शुद्ध मुनाफा"), style = MaterialTheme.typography.labelMedium)
                                Text(formatInr(cashbookSummary.netProfit), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = RaftoBlue)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(tr(lang, "Pending Customer Due", "ग्राहक बकाया"), style = MaterialTheme.typography.labelMedium)
                                Text(formatInr(pendingPayments), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RaftoAmber)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((cashbookSummary.totalIncome / maxFlow).toFloat().coerceIn(0.05f, 1f))
                                .height(10.dp)
                                .background(RaftoGreen, RoundedCornerShape(6.dp))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((cashbookSummary.totalExpense / maxFlow).toFloat().coerceIn(0.05f, 1f))
                                .height(10.dp)
                                .background(RaftoRed, RoundedCornerShape(6.dp))
                        )
                    }
                }
            }
        } else {
            item {
                val assignedVehicle = vehicles.firstOrNull { it.id == session.assignedVehicleId } ?: vehicles.firstOrNull()
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(tr(lang, "Assigned Vehicle", "नियत वाहन"), style = MaterialTheme.typography.labelMedium)
                        Text(
                            assignedVehicle?.let { "${it.registrationNumber} • ${it.brand} ${it.model}" }
                                ?: tr(lang, "No vehicle assigned yet", "अभी कोई वाहन नियत नहीं"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (assignedVehicle != null) {
                            Text("${tr(lang, "Odometer", "ओडोमीटर")}: ${assignedVehicle.currentOdometer} km")
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onDriverCheckIn, modifier = Modifier.weight(1f)) {
                                Text(tr(lang, "Mark Duty Check-In", "ड्यूटी चेक-इन"))
                            }
                            OutlinedButton(onClick = { onNavigate("checklist") }, modifier = Modifier.weight(1f)) {
                                Text(tr(lang, "Pre-Trip Check", "प्री-ट्रिप जांच"))
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions
        item {
            SectionHeader(tr(lang, "Quick Actions", "त्वरित कार्य"))
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickActionTile(tr(lang, "Trips", "ट्रिप्स"), Icons.Default.AddRoad, Modifier.weight(1f)) { onNavigate("trips") }
                QuickActionTile(tr(lang, "Diesel", "डीज़ल"), Icons.Default.LocalGasStation, Modifier.weight(1f)) { onNavigate("expenses") }
                QuickActionTile(tr(lang, "Closing", "क्लोज़िंग"), Icons.AutoMirrored.Filled.FactCheck, Modifier.weight(1f)) { onNavigate("closing") }
                if (session.role == UserRole.OWNER) {
                    QuickActionTile(tr(lang, "Reports", "रिपोर्ट्स"), Icons.Default.Assessment, Modifier.weight(1f)) { onNavigate("reports") }
                } else {
                    QuickActionTile(tr(lang, "GPS Map", "GPS मैप"), Icons.Default.Map, Modifier.weight(1f)) { onNavigate("gps") }
                }
            }
        }

        if (activeTrip != null) {
            item {
                ElevatedCard(
                    onClick = { onNavigate("gps") },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                        Text(tr(lang, "Active Trip (Tap for Live Map)", "सक्रिय ट्रिप (मैप देखें)"), style = MaterialTheme.typography.labelMedium)
                        Text("${activeTrip.pickupLocation} → ${activeTrip.destination}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${activeTrip.customerName} • ${activeTrip.status.labelEn}")
                    }
                }
            }
        }

        item {
            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr(lang, "Fleet & Business Pulse", "व्यापार स्थिति"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("• ${tr(lang, "Today's Trips", "आज की ट्रिप्स")}: ${todayTrips.size}")
                    val mileageText = when (mileageResult) {
                        is MileageResult.Reliable -> "${"%.2f".format(mileageResult.averageKmPerLitre)} km/L (₹${"%.2f".format(mileageResult.costPerKm)}/km)"
                        is MileageResult.InsufficientData -> tr(lang, "Need 2+ full-tank entries", "सटीक माइलेज के लिए 2+ फुल-टैंक एंट्री ज़रूरी")
                    }
                    Text("• ${tr(lang, "Average Mileage", "औसत माइलेज")}: $mileageText")
                    if (expiringDocsCount > 0) {
                        Text("• ${tr(lang, "Documents Expiring Soon", "दस्तावेज़ जल्द समाप्त")}: $expiringDocsCount", color = RaftoAmber, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showAlertsDialog) {
        AlertDialog(
            onDismissRequest = { showAlertsDialog = false },
            title = { Text(tr(lang, "Business Alerts & Reminders", "बिज़नेस अलर्ट और रिमाइंडर")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• ${tr(lang, "Expiring Documents", "समाप्त होने वाले दस्तावेज़")}: $expiringDocsCount")
                    Text("• ${tr(lang, "Trips with Pending Payment", "बाकी भुगतान वाली ट्रिप्स")}: $pendingDueCount")
                    if (alertCount == 0) Text(tr(lang, "All clear! No urgent alerts.", "सब ठीक है! कोई ज़रूरी अलर्ट नहीं।"))
                }
            },
            confirmButton = {
                TextButton(onClick = { showAlertsDialog = false; onNavigate("documents") }) {
                    Text(tr(lang, "View Docs", "दस्तावेज़ देखें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAlertsDialog = false }) { Text(tr(lang, "Close", "बंद करें")) }
            }
        )
    }
}

@Composable
private fun QuickActionTile(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(14.dp)) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}
