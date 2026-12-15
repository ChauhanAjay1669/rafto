package com.rafto.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafto.app.data.preferences.SessionState
import com.rafto.app.domain.model.AppLanguage
import com.rafto.app.domain.model.UserRole
import com.rafto.app.export.ReportExporter
import com.rafto.app.ui.common.tr
import com.rafto.app.ui.theme.RaftoRed

@Composable
fun ProfileAndSettingsScreen(
    session: SessionState,
    onNavigate: (String) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onSwitchRole: (UserRole) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val context = LocalContext.current
    val lang = session.language
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(session.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${session.role.name} • ${session.email.ifBlank { "Offline Local Account" }}")
                    if (session.isDemoMode) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                            FilterChip(selected = session.role == UserRole.OWNER, onClick = { onSwitchRole(UserRole.OWNER) }, label = { Text("Owner View") })
                            FilterChip(selected = session.role == UserRole.DRIVER, onClick = { onSwitchRole(UserRole.DRIVER) }, label = { Text("Driver View") })
                        }
                    }
                }
            }
        }

        item {
            Text(tr(lang, "Business Modules", "बिज़नेस मॉड्यूल"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModuleRow(tr(lang, "Vehicles", "वाहन"), Icons.Default.LocalShipping) { onNavigate("vehicles") }
                ModuleRow(tr(lang, "Customers & WhatsApp Ledger", "ग्राहक और व्हाट्सएप खाता"), Icons.Default.People) { onNavigate("customers") }
                ModuleRow(tr(lang, "Drivers, Attendance & Salary", "ड्राइवर, उपस्थिति और वेतन"), Icons.Default.Badge) { onNavigate("drivers") }
                if (session.role == UserRole.OWNER || session.driverPermissions.canViewLoans) {
                    ModuleRow(tr(lang, "Loans & EMI Manager", "लोन और ईएमआई"), Icons.Default.AccountBalanceWallet) { onNavigate("loans") }
                }
                ModuleRow(tr(lang, "Document Vault & Expiry", "दस्तावेज़ वॉल्ट"), Icons.Default.Description) { onNavigate("documents") }
                ModuleRow(tr(lang, "Vehicle Maintenance", "वाहन रखरखाव"), Icons.Default.Build) { onNavigate("maintenance") }
                ModuleRow(tr(lang, "Pre-Trip Checklist", "प्री-ट्रिप चेकलिस्ट"), Icons.Default.Checklist) { onNavigate("checklist") }
                ModuleRow(tr(lang, "GPS & Route Map", "GPS और रूट मैप"), Icons.Default.Map) { onNavigate("gps") }
                ModuleRow(tr(lang, "Daily Closing System", "दैनिक क्लोज़िंग"), Icons.Default.FactCheck) { onNavigate("closing") }
                if (session.role == UserRole.OWNER) {
                    ModuleRow(tr(lang, "Reports & Analytics (PDF/Excel)", "रिपोर्ट्स (PDF/Excel)"), Icons.Default.Assessment) { onNavigate("reports") }
                }
            }
        }

        item {
            ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr(lang, "Preferences & Security", "सेटिंग्स और सुरक्षा"), fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr(lang, "Language", "भाषा"), modifier = Modifier.padding(top = 10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = lang == AppLanguage.ENGLISH, onClick = { onLanguageChange(AppLanguage.ENGLISH) }, label = { Text("English") })
                            FilterChip(selected = lang == AppLanguage.HINDI, onClick = { onLanguageChange(AppLanguage.HINDI) }, label = { Text("हिंदी") })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr(lang, "Dark Mode", "डार्क मोड"), modifier = Modifier.padding(top = 12.dp))
                        Switch(checked = session.isDarkMode, onCheckedChange = onDarkModeChange)
                    }
                    OutlinedButton(
                        onClick = {
                            val backup = ReportExporter.generateCsvExcelReport(
                                context,
                                "Rafto_Backup_Metadata.csv",
                                listOf("Account", "Role", "Organization", "Language"),
                                listOf(listOf(session.fullName, session.role.name, session.organizationId, lang.code))
                            )
                            ReportExporter.shareFile(context, backup, "text/csv", "Rafto Data Export")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(tr(lang, "Export Data Backup", "डेटा बैकअप निर्यात करें")) }

                    OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                        Text(tr(lang, "Logout", "लॉगआउट"))
                    }
                    TextButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr(lang, "Delete Account", "अकाउंट हटाएं"), color = RaftoRed)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(tr(lang, "Delete Account?", "अकाउंट हटाएं?")) },
            text = { Text(tr(lang, "This will permanently delete your account session.", "यह आपका अकाउंट स्थायी रूप से हटा देगा।")) },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDeleteAccount()
                }, colors = ButtonDefaults.buttonColors(containerColor = RaftoRed)) {
                    Text(tr(lang, "Delete", "हटाएं"))
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}

@Composable
private fun ModuleRow(title: String, icon: ImageVector, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, fontWeight = FontWeight.Medium)
        }
    }
}
