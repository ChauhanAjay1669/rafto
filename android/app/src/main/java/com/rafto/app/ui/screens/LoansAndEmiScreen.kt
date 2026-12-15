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
import com.rafto.app.data.local.entity.EmiPaymentEntity
import com.rafto.app.data.local.entity.LoanEntity
import com.rafto.app.data.local.entity.VehicleEntity
import com.rafto.app.domain.calculator.LoanAmortizationCalculator
import com.rafto.app.domain.model.AppLanguage
import com.rafto.app.domain.model.InterestRateType
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr
import com.rafto.app.ui.theme.RaftoAmber
import com.rafto.app.ui.theme.RaftoBlue
import com.rafto.app.ui.theme.RaftoGreen
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoansAndEmiScreen(
    lang: AppLanguage,
    loans: List<LoanEntity>,
    vehicles: List<VehicleEntity>,
    orgId: String,
    onSaveLoan: (LoanEntity) -> Unit,
    onSaveEmiPayment: (EmiPaymentEntity) -> Unit,
    onBack: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "Loans & EMI", "लोन और ईएमआई")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, contentDescription = "Add Loan") }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(loans, key = { it.id }) { loan ->
                val estimatedBal = LoanAmortizationCalculator.estimateOutstandingBalance(
                    loan.originalAmount, loan.interestRate, loan.tenureMonths, loan.paidInstalments
                )
                val remainingCount = (loan.totalInstalments - loan.paidInstalments).coerceAtLeast(0)
                val regNo = vehicles.firstOrNull { it.id == loan.vehicleId }?.registrationNumber ?: "Vehicle"

                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${loan.financeCompany} • $regNo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Original: ${formatInr(loan.originalAmount)} • ${loan.interestRate}% (${loan.rateType.name})")
                        Text("EMI: ${formatInr(loan.emiAmount)} • Due day: ${loan.emiDueDay} of every month", color = RaftoBlue, fontWeight = FontWeight.SemiBold)
                        Text("Instalments: ${loan.paidInstalments}/${loan.totalInstalments} paid ($remainingCount remaining)")
                        HorizontalDivider()
                        Text("Estimated Outstanding: ${formatInr(estimatedBal)}", color = RaftoAmber, fontWeight = FontWeight.SemiBold)
                        if (loan.lenderConfirmedBalance != null) {
                            Text("Lender-Confirmed Balance: ${formatInr(loan.lenderConfirmedBalance)} (as of ${loan.lenderConfirmedAt})", color = RaftoGreen, fontWeight = FontWeight.Bold)
                        } else {
                            Text("Lender-confirmed balance not entered yet (showing amortization estimate).", style = MaterialTheme.typography.labelSmall)
                        }
                        if (remainingCount > 0) {
                            Button(onClick = {
                                val nextNo = loan.paidInstalments + 1
                                onSaveEmiPayment(
                                    EmiPaymentEntity(
                                        organizationId = orgId,
                                        loanId = loan.id,
                                        instalmentNumber = nextNo,
                                        dueDate = LocalDate.now().toString(),
                                        paidDate = LocalDate.now().toString(),
                                        amountPaid = loan.emiAmount,
                                        isPaid = true
                                    )
                                )
                                onSaveLoan(loan.copy(paidInstalments = nextNo))
                            }) {
                                Text(tr(lang, "Mark Next EMI Paid", "अगली EMI भुगतान दर्ज करें"))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var company by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var rate by remember { mutableStateOf("9.5") }
        var tenure by remember { mutableStateOf("48") }
        var dueDay by remember { mutableStateOf("5") }
        var rateType by remember { mutableStateOf(InterestRateType.FIXED) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "Add Vehicle Loan", "वाहन लोन जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(company, { company = it }, label = { Text("Finance Company *") }, singleLine = true)
                    OutlinedTextField(amount, { amount = it }, label = { Text("Loan Amount (₹) *") }, singleLine = true)
                    OutlinedTextField(rate, { rate = it }, label = { Text("Interest Rate (%)") }, singleLine = true)
                    OutlinedTextField(tenure, { tenure = it }, label = { Text("Tenure (Months)") }, singleLine = true)
                    OutlinedTextField(dueDay, { dueDay = it }, label = { Text("EMI Due Day (1-31)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = rateType == InterestRateType.FIXED, onClick = { rateType = InterestRateType.FIXED }, label = { Text("Fixed") })
                        FilterChip(selected = rateType == InterestRateType.FLOATING, onClick = { rateType = InterestRateType.FLOATING }, label = { Text("Floating") })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = amount.toDoubleOrNull() ?: 0.0
                    val r = rate.toDoubleOrNull() ?: 0.0
                    val n = tenure.toIntOrNull() ?: 12
                    val emi = LoanAmortizationCalculator.calculateMonthlyEmi(p, r, n)
                    if (company.isNotBlank() && p > 0) {
                        onSaveLoan(
                            LoanEntity(
                                organizationId = orgId,
                                vehicleId = vehicles.firstOrNull()?.id ?: "default-veh",
                                financeCompany = company.trim(),
                                originalAmount = p,
                                interestRate = r,
                                rateType = rateType,
                                tenureMonths = n,
                                emiAmount = emi,
                                emiDueDay = (dueDay.toIntOrNull() ?: 5).coerceIn(1, 31),
                                startDate = LocalDate.now().toString(),
                                totalInstalments = n
                            )
                        )
                        showAdd = false
                    }
                }) { Text(tr(lang, "Save", "सहेजें")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}
