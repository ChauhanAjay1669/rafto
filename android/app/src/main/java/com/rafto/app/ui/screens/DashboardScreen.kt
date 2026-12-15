package com.rafto.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.local.entity.AttendanceEntity
import com.rafto.app.data.local.entity.TripEntity
import com.rafto.app.data.local.entity.VehicleEntity
import com.rafto.app.data.preferences.SessionState
import com.rafto.app.domain.calculator.CashbookSummary
import com.rafto.app.domain.calculator.MileageResult
import com.rafto.app.domain.model.AppLanguage
import com.rafto.app.domain.model.AttendanceStatus
import com.rafto.app.domain.model.TripStatus
import com.rafto.app.domain.model.UserRole
import com.rafto.app.ui.common.KpiCard
import com.rafto.app.ui.common.SectionHeader
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr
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
    onNavigate: (String) -> Unit,
    onDriverCheckIn: () -> Unit
) {
    val lang = session.language
    val today = LocalDate.now().toString()
    val todayTrips = trips.filter { it.tripDate == today }
    val activeTrip = trips.firstOrNull { it.status == TripStatus.STARTED || it.status == TripStatus.IN_PROGRESS }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(
                        tr(lang, "Welcome, ${session.fullName}", "नमस्ते, ${session.fullName}"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (session.role == UserRole.OWNER) tr(lang, "Owner Panel", "मालिक पैनल")
                        else tr(lang, "Driver Panel", "ड्राइवर पैनल"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (isGpsTrackingActive) {
                    AssistChip(
                        onClick = { onNavigate("gps") },
                        label = { Text(tr(lang, "GPS Live", "GPS चालू")) },
                        leadingIcon = { Icon(Icons.Default.MyLocation, contentDescription = null, tint = RaftoGreen, modifier = Modifier.size(16.dp)) }
                    )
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
                        icon = Icons.Default.TrendingUp,
                        accentColor = RaftoTeal,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = tr(lang, "Total Expenses", "कुल खर्च"),
                        value = formatInr(cashbookSummary.totalExpense),
                        icon = Icons.Default.TrendingDown,
                        accentColor = RaftoRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                val pendingPayments = trips.sumOf { it.remainingPayment }
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(tr(lang, "Net Operating Profit", "शुद्ध मुनाफा"), style = MaterialTheme.typography.labelMedium)
                            Text(formatInr(cashbookSummary.netProfit), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = RaftoBlue)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(tr(lang, "Pending Customer Due", "ग्राहक बकाया"), style = MaterialTheme.typography.labelMedium)
                            Text(formatInr(pendingPayments), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RaftoAmber)
                        }
                    }
                }
            }
        } else {
            // Driver Dashboard
            item {
                val assignedVehicle = vehicles.firstOrNull()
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
                QuickActionTile(tr(lang, "New Trip", "नई ट्रिप"), Icons.Default.AddRoad, Modifier.weight(1f)) { onNavigate("trips") }
                QuickActionTile(tr(lang, "Add Fuel", "डीज़ल"), Icons.Default.LocalGasStation, Modifier.weight(1f)) { onNavigate("expenses") }
                QuickActionTile(tr(lang, "Closing", "क्लोज़िंग"), Icons.Default.FactCheck, Modifier.weight(1f)) { onNavigate("closing") }
                if (session.role == UserRole.OWNER) {
                    QuickActionTile(tr(lang, "Reports", "रिपोर्ट्स"), Icons.Default.Assessment, Modifier.weight(1f)) { onNavigate("reports") }
                } else {
                    QuickActionTile(tr(lang, "GPS Map", "GPS मैप"), Icons.Default.Map, Modifier.weight(1f)) { onNavigate("gps") }
                }
            }
        }

        // Active Trip & Alerts
        if (activeTrip != null) {
            item {
                ElevatedCard(
                    onClick = { onNavigate("trips") },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                        Text(tr(lang, "Active Trip", "सक्रिय ट्रिप"), style = MaterialTheme.typography.labelMedium)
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
                        is MileageResult.Reliable -> "${"%.2f".format(mileageResult.averageKmPerLitre)} km/L"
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
