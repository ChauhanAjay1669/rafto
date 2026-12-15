package com.rafto.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.local.entity.DocumentEntity
import com.rafto.app.data.local.entity.VehicleEntity
import com.rafto.app.domain.model.AppLanguage
import com.rafto.app.domain.model.DocumentType
import com.rafto.app.ui.common.tr
import com.rafto.app.ui.theme.RaftoAmber
import com.rafto.app.ui.theme.RaftoGreen
import com.rafto.app.ui.theme.RaftoRed
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(
    lang: AppLanguage,
    documents: List<DocumentEntity>,
    vehicles: List<VehicleEntity>,
    orgId: String,
    onSaveDocument: (DocumentEntity) -> Unit,
    onBack: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }

    val filtered = documents.filter {
        search.isBlank() || it.title.contains(search, true) || it.docType.labelEn.contains(search, true) || it.docNumber.contains(search, true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(lang, "Document Vault", "दस्तावेज़ वॉल्ट")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, contentDescription = "Add Document") }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text(tr(lang, "Search documents (RC, PUC, Insurance...)", "दस्तावेज़ खोजें...")) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                singleLine = true
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { doc ->
                    val daysLeft = runCatching {
                        ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(doc.expiryDate))
                    }.getOrNull()
                    ElevatedCard(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(doc.title, fontWeight = FontWeight.Bold)
                            }
                            Text("${doc.docType.labelEn} • ${doc.docNumber}")
                            if (doc.expiryDate.isNotBlank()) {
                                val color = when {
                                    daysLeft == null -> MaterialTheme.colorScheme.onSurface
                                    daysLeft < 0 -> RaftoRed
                                    daysLeft <= doc.reminderDaysBefore -> RaftoAmber
                                    else -> RaftoGreen
                                }
                                Text("Expiry: ${doc.expiryDate}" + (daysLeft?.let { " ($it days)" } ?: ""), color = color, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var docType by remember { mutableStateOf(DocumentType.INSURANCE) }
        var title by remember { mutableStateOf("") }
        var docNo by remember { mutableStateOf("") }
        var expiry by remember { mutableStateOf("") }
        var pickedUri by remember { mutableStateOf("") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) pickedUri = uri.toString()
        }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "Upload Document", "दस्तावेज़ जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(DocumentType.RC, DocumentType.INSURANCE, DocumentType.PUC, DocumentType.PERMIT).forEach { dt ->
                            FilterChip(selected = docType == dt, onClick = { docType = dt }, label = { Text(dt.name) })
                        }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("Title *") }, singleLine = true)
                    OutlinedTextField(docNo, { docNo = it }, label = { Text("Document Number") }, singleLine = true)
                    OutlinedTextField(expiry, { expiry = it }, label = { Text("Expiry Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedButton(onClick = { picker.launch("*/*") }) {
                        Text(if (pickedUri.isBlank()) tr(lang, "Attach PDF / Image", "PDF या फोटो चुनें") else "File Attached ✓")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveDocument(
                            DocumentEntity(
                                organizationId = orgId,
                                vehicleId = vehicles.firstOrNull()?.id,
                                docType = docType,
                                title = title.trim(),
                                docNumber = docNo.trim(),
                                expiryDate = expiry.trim(),
                                fileUri = pickedUri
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
