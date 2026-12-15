package com.rafto.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.local.entity.CustomerEntity
import com.rafto.app.data.local.entity.TripEntity
import com.rafto.app.domain.model.AppLanguage
import com.rafto.app.ui.common.formatInr
import com.rafto.app.ui.common.tr
import com.rafto.app.ui.theme.RaftoAmber
import com.rafto.app.ui.theme.RaftoGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    lang: AppLanguage,
    customers: List<CustomerEntity>,
    trips: List<TripEntity>,
    orgId: String,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showForm by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var business by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "Customers & Ledger", "ग्राहक और बकाया खाता")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showForm = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Customer")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(customers, key = { it.id }) { c ->
                val cTrips = trips.filter { it.customerId == c.id || it.customerName.equals(c.name, ignoreCase = true) }
                val totalFreight = cTrips.sumOf { it.freightAmount }
                val pending = cTrips.sumOf { it.remainingPayment }
                val received = totalFreight - pending

                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(c.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (c.businessName.isNotBlank()) Text(c.businessName, style = MaterialTheme.typography.bodySmall)
                        Text("Mobile: ${c.mobile} • Trips: ${cTrips.size}")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${tr(lang, "Freight", "कुल भाड़ा")}: ${formatInr(totalFreight)}")
                            Text("${tr(lang, "Received", "प्राप्त")}: ${formatInr(received)}", color = RaftoGreen)
                            Text("${tr(lang, "Pending", "बाकी")}: ${formatInr(pending)}", color = RaftoAmber, fontWeight = FontWeight.Bold)
                        }
                        if (c.paymentDueDate.isNotBlank()) Text("Due Date: ${c.paymentDueDate}")
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            val statement = "Rafto Payment Statement for ${c.name}\nTotal Trips: ${cTrips.size}\nTotal Freight: ${formatInr(totalFreight)}\nPaid: ${formatInr(received)}\nPending Balance: ${formatInr(pending)}"
                            val waIntent = Intent(Intent.ACTION_VIEW).apply {
                                data = Uri.parse("https://wa.me/91${c.mobile.takeLast(10)}?text=${Uri.encode(statement)}")
                            }
                            runCatching { context.startActivity(waIntent) }.onFailure {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, statement)
                                }
                                context.startActivity(Intent.createChooser(share, "Share Statement"))
                            }
                        }) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr(lang, "Share Statement on WhatsApp", "व्हाट्सएप पर स्टेटमेंट भेजें"))
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(tr(lang, "Add Customer", "ग्राहक जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Customer Name *") }, singleLine = true)
                    OutlinedTextField(mobile, { mobile = it }, label = { Text("Mobile *") }, singleLine = true)
                    OutlinedTextField(business, { business = it }, label = { Text("Business Name") }, singleLine = true)
                    OutlinedTextField(address, { address = it }, label = { Text("Address") }, singleLine = true)
                    OutlinedTextField(dueDate, { dueDate = it }, label = { Text("Payment Due Date (YYYY-MM-DD)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && mobile.isNotBlank()) {
                        onSaveCustomer(
                            CustomerEntity(
                                organizationId = orgId,
                                name = name.trim(),
                                mobile = mobile.trim(),
                                businessName = business.trim(),
                                address = address.trim(),
                                paymentDueDate = dueDate.trim()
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
