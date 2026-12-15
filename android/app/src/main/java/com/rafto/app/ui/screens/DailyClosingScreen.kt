package com.rafto.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.local.entity.CashbookEntity
import com.rafto.app.data.local.entity.DailyClosingEntity
import com.rafto.app.data.local.entity.TripEntity
import com.rafto.app.data.preferences.SessionState
import com.rafto.app.domain.model.CashbookCategory
import com.rafto.app.domain.model.CashbookEntryType
import com.rafto.app.domain.model.PaymentMethod
import com.rafto.app.export.ReportExporter
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyClosingScreen(
    session: SessionState,
    trips: List<TripEntity>,
    cashbook: List<CashbookEntity>,
    closings: List<DailyClosingEntity>,
    onSaveClosing: (DailyClosingEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = session.language
    val today = LocalDate.now().toString()

    val todayTrips = trips.filter { it.tripDate == today }
    val todayCashbook = cashbook.filter { it.entryDate == today }

    val totalKm = todayTrips.sumOf { it.totalKm }
    val totalIncome = todayCashbook.filter { it.entryType == CashbookEntryType.INCOME }.sumOf { it.amount }
    val totalAdvance = todayCashbook.filter { it.category == CashbookCategory.ADVANCE_RECEIVED }.sumOf { it.amount }
    val totalRemaining = todayTrips.sumOf { it.remainingPayment }
    val diesel = todayCashbook.filter { it.category == CashbookCategory.DIESEL }.sumOf { it.amount }
    val tollPark = todayCashbook.filter { it.category == CashbookCategory.TOLL || it.category == CashbookCategory.PARKING }.sumOf { it.amount }
    val otherExp = todayCashbook.filter {
        it.entryType == CashbookEntryType.EXPENSE && it.category != CashbookCategory.DIESEL && it.category != CashbookCategory.TOLL && it.category != CashbookCategory.PARKING
    }.sumOf { it.amount }
    val cashRec = todayCashbook.filter { it.entryType == CashbookEntryType.INCOME && it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amount }
    val onlineRec = todayCashbook.filter { it.entryType == CashbookEntryType.INCOME && it.paymentMethod != PaymentMethod.CASH }.sumOf { it.amount }
    val cashExp = todayCashbook.filter { it.entryType == CashbookEntryType.EXPENSE && it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amount }
    val operatingBal = totalIncome - (diesel + tollPark + otherExp)

    val currentSummary = DailyClosingEntity(
        organizationId = session.organizationId,
        closingDate = today,
        closedByName = session.fullName,
        closedByRole = session.role,
        totalTrips = todayTrips.size,
        totalKm = totalKm,
        totalTripIncome = totalIncome,
        totalAdvance = totalAdvance,
        totalRemaining = totalRemaining,
        dieselExpense = diesel,
        tollParkingExpense = tollPark,
        otherExpense = otherExp,
        cashReceived = cashRec,
        onlineReceived = onlineRec,
        cashExpense = cashExp,
        operatingBalance = operatingBal,
        isLocked = true
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "Daily Closing ($today)", "दैनिक क्लोज़िंग ($today)")) },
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
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr(lang, "Today's Summary", "आज का सारांश"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Trips: ${currentSummary.totalTrips} • Distance: ${currentSummary.totalKm} km")
                        Text("Total Income: ${formatInr(totalIncome)} (Advance: ${formatInr(totalAdvance)})")
                        Text("Remaining Due: ${formatInr(totalRemaining)}")
                        HorizontalDivider()
                        Text("Diesel: ${formatInr(diesel)} | Toll/Parking: ${formatInr(tollPark)} | Other: ${formatInr(otherExp)}")
                        Text("Cash In: ${formatInr(cashRec)} | Online In: ${formatInr(onlineRec)} | Cash Out: ${formatInr(cashExp)}")
                        Text("Operating Balance: ${formatInr(operatingBal)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { onSaveClosing(currentSummary) }, modifier = Modifier.weight(1f)) {
                                Text(tr(lang, "Close & Save Day", "दिन बंद करें और सहेजें"))
                            }
                            OutlinedButton(onClick = {
                                val pdf = ReportExporter.generateDailyClosingPdf(context, currentSummary)
                                ReportExporter.shareFile(context, pdf, "application/pdf", "Rafto Daily Closing $today")
                            }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF")
                            }
                        }
                    }
                }
            }
            if (closings.isNotEmpty()) {
                item { Text(tr(lang, "Past Daily Closings", "पिछली दैनिक क्लोज़िंग"), fontWeight = FontWeight.Bold) }
                items(closings, key = { it.id }) { c ->
                    ElevatedCard(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${c.closingDate} (${c.totalTrips} trips)")
                            Text(formatInr(c.operatingBalance), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
