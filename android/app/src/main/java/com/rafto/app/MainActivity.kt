package com.rafto.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rafto.app.data.local.entity.AttendanceEntity
import com.rafto.app.domain.model.AttendanceStatus
import com.rafto.app.domain.model.UserRole
import com.rafto.app.gps.TripLocationService
import com.rafto.app.ui.RaftoViewModel
import com.rafto.app.ui.common.DemoModeBanner
import com.rafto.app.ui.common.tr
import com.rafto.app.ui.screens.*
import com.rafto.app.ui.theme.RaftoTheme
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private const val MIN_SPLASH_MS = 300L

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        val shownAt = SystemClock.uptimeMillis()
        splash.setKeepOnScreenCondition {
            SystemClock.uptimeMillis() - shownAt < MIN_SPLASH_MS
        }
        setContent {
            RaftoAppRoot()
        }
    }
}

@Composable
fun RaftoAppRoot(vm: RaftoViewModel = hiltViewModel()) {
    val session by vm.session.collectAsState()
    val vehicles by vm.vehicles.collectAsState()
    val drivers by vm.drivers.collectAsState()
    val attendance by vm.attendance.collectAsState()
    val salaryLedger by vm.salaryLedger.collectAsState()
    val customers by vm.customers.collectAsState()
    val trips by vm.trips.collectAsState()
    val fuelLogs by vm.fuelLogs.collectAsState()
    val cashbook by vm.cashbook.collectAsState()
    val cashbookSummary by vm.cashbookSummary.collectAsState()
    val mileageResult by vm.mileageResult.collectAsState()
    val loans by vm.loans.collectAsState()
    val documents by vm.documents.collectAsState()
    val maintenance by vm.maintenance.collectAsState()
    val checklists by vm.checklists.collectAsState()
    val dailyClosings by vm.dailyClosings.collectAsState()
    val aiMessages by vm.aiMessages.collectAsState()
    val aiLoading by vm.aiLoading.collectAsState()
    val isGpsActive by vm.isGpsTrackingActive.collectAsState()
    val activeGpsTripId by vm.activeGpsTripId.collectAsState()

    val context = LocalContext.current
    val lang = session.language

    val expiringDocsCount = remember(documents) {
        val today = LocalDate.now()
        documents.count { doc ->
            val exp = runCatching { LocalDate.parse(doc.expiryDate) }.getOrNull() ?: return@count false
            ChronoUnit.DAYS.between(today, exp) in 0..doc.reminderDaysBefore.toLong()
        }
    }

    RaftoTheme(darkTheme = session.isDarkMode) {
        if (!session.isLoggedIn) {
            AuthScreen(
                language = lang,
                onLanguageChange = vm::setLanguage,
                onLogin = vm::loginLocalOrAccount,
                onStartDemo = vm::startDemoMode
            )
            return@RaftoTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: "home"
        val topLevelRoutes = setOf("home", "trips", "expenses", "ai", "profile")

        Scaffold(
            bottomBar = {
                if (currentRoute in topLevelRoutes) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentRoute == "home",
                            onClick = { navController.navigate("home") { launchSingleTop = true } },
                            icon = { Icon(Icons.Default.Home, contentDescription = null) },
                            label = { Text(tr(lang, "Home", "होम")) }
                        )
                        NavigationBarItem(
                            selected = currentRoute == "trips",
                            onClick = { navController.navigate("trips") { launchSingleTop = true } },
                            icon = { Icon(Icons.Default.Route, contentDescription = null) },
                            label = { Text(tr(lang, "Trips", "ट्रिप्स")) }
                        )
                        NavigationBarItem(
                            selected = currentRoute == "expenses",
                            onClick = { navController.navigate("expenses") { launchSingleTop = true } },
                            icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null) },
                            label = { Text(tr(lang, "Expenses", "खर्च")) }
                        )
                        NavigationBarItem(
                            selected = currentRoute == "ai",
                            onClick = { navController.navigate("ai") { launchSingleTop = true } },
                            icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                            label = { Text(tr(lang, "AI", "AI सहायक")) }
                        )
                        NavigationBarItem(
                            selected = currentRoute == "profile",
                            onClick = { navController.navigate("profile") { launchSingleTop = true } },
                            icon = { Icon(Icons.Default.Person, contentDescription = null) },
                            label = { Text(tr(lang, "Profile", "प्रोफ़ाइल")) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (session.isDemoMode) {
                    DemoModeBanner(lang = lang, onExitDemo = vm::exitDemoMode)
                }

                NavHost(navController = navController, startDestination = "home", modifier = Modifier.weight(1f)) {
                    composable("home") {
                        DashboardScreen(
                            session = session,
                            vehicles = vehicles,
                            trips = trips,
                            cashbookSummary = cashbookSummary,
                            mileageResult = mileageResult,
                            isGpsTrackingActive = isGpsActive,
                            expiringDocsCount = expiringDocsCount,
                            onSelectActiveVehicle = vm::setActiveVehicle,
                            onNavigate = { navController.navigate(it) },
                            onDriverCheckIn = {
                                vm.saveAttendance(
                                    AttendanceEntity(
                                        organizationId = session.organizationId,
                                        driverId = session.assignedDriverId ?: drivers.firstOrNull()?.id ?: "driver-1",
                                        vehicleId = vehicles.firstOrNull()?.id,
                                        attendanceDate = LocalDate.now().toString(),
                                        checkInTime = System.currentTimeMillis(),
                                        status = AttendanceStatus.PRESENT
                                    )
                                )
                            }
                        )
                    }
                    composable("trips") {
                        TripsScreen(
                            lang = lang,
                            vehicles = vehicles,
                            trips = trips,
                            cashbook = cashbook,
                            orgId = session.organizationId,
                            onSaveTrip = vm::saveTrip,
                            onCheckDuplicate = vm::isDuplicateTrip,
                            onRecordPayment = vm::recordTripPayment,
                            onStartGpsForTrip = { tripId ->
                                vm.setGpsTrackingState(true, tripId)
                                val hasFine = androidx.core.content.ContextCompat.checkSelfPermission(
                                    context, android.Manifest.permission.ACCESS_FINE_LOCATION
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                if (hasFine) {
                                    TripLocationService.start(context, tripId, vehicles.firstOrNull()?.id ?: "default-veh")
                                }
                            },
                            onStopGps = {
                                TripLocationService.stop(context)
                                vm.setGpsTrackingState(false, null)
                            },
                            onOpenMap = { navController.navigate("gps") }
                        )
                    }
                    composable("expenses") {
                        ExpensesAndFuelScreen(
                            lang = lang,
                            vehicles = vehicles,
                            cashbook = cashbook,
                            cashbookSummary = cashbookSummary,
                            fuelLogs = fuelLogs,
                            mileageResult = mileageResult,
                            orgId = session.organizationId,
                            onSaveCashbook = vm::saveCashbookEntry,
                            onSaveFuel = vm::saveFuelLog
                        )
                    }
                    composable("ai") {
                        AiAssistantScreen(
                            lang = lang,
                            messages = aiMessages,
                            isLoading = aiLoading,
                            onSendMessage = vm::sendAiMessage,
                            onConfirmAction = vm::confirmAiAction
                        )
                    }
                    composable("profile") {
                        ProfileAndSettingsScreen(
                            session = session,
                            onNavigate = { navController.navigate(it) },
                            onLanguageChange = vm::setLanguage,
                            onDarkModeChange = vm::setDarkMode,
                            onSwitchRole = vm::switchRole,
                            onLogout = vm::logout,
                            onDeleteAccount = vm::deleteAccount
                        )
                    }
                    composable("vehicles") {
                        VehiclesScreen(lang, session.role, vehicles, session.organizationId, vm::saveVehicle) { navController.popBackStack() }
                    }
                    composable("drivers") {
                        DriversScreen(
                            lang = lang,
                            role = session.role,
                            drivers = drivers,
                            vehicles = vehicles,
                            attendance = attendance,
                            salaryLedger = salaryLedger,
                            driverPermissions = session.driverPermissions,
                            orgId = session.organizationId,
                            onSaveDriver = vm::saveDriver,
                            onSaveAttendance = vm::saveAttendance,
                            onSaveSalary = vm::saveSalaryEntry,
                            onUpdatePermissions = vm::updateDriverPermissions
                        ) { navController.popBackStack() }
                    }
                    composable("customers") {
                        CustomersScreen(lang, customers, trips, session.organizationId, vm::saveCustomer) { navController.popBackStack() }
                    }
                    composable("loans") {
                        if (session.role == UserRole.OWNER || session.driverPermissions.canViewLoans) {
                            LoansAndEmiScreen(lang, loans, vehicles, session.organizationId, vm::saveLoan, vm::saveEmiPayment) { navController.popBackStack() }
                        }
                    }
                    composable("documents") {
                        DocumentsScreen(lang, documents, vehicles, session.organizationId, vm::saveDocument) { navController.popBackStack() }
                    }
                    composable("maintenance") {
                        MaintenanceScreen(lang, maintenance, vehicles, session.organizationId, vm::saveMaintenance) { navController.popBackStack() }
                    }
                    composable("checklist") {
                        ChecklistScreen(lang, checklists, vehicles, session.organizationId, vm::saveChecklist) { navController.popBackStack() }
                    }
                    composable("gps") {
                        GpsMapScreen(
                            lang = lang,
                            role = session.role,
                            trips = trips,
                            drivers = drivers,
                            vehicles = vehicles,
                            isTrackingActive = isGpsActive,
                            activeTripId = activeGpsTripId,
                            observePoints = vm::observeGpsPoints,
                            onTrackingChanged = vm::setGpsTrackingState
                        ) { navController.popBackStack() }
                    }
                    composable("closing") {
                        DailyClosingScreen(session, trips, cashbook, dailyClosings, vm::saveDailyClosing) { navController.popBackStack() }
                    }
                    composable("reports") {
                        if (session.role == UserRole.OWNER) {
                            ReportsScreen(lang, trips, cashbook, fuelLogs, loans) { navController.popBackStack() }
                        }
                    }
                }
            }
        }
    }
}
