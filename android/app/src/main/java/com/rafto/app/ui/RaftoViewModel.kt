package com.rafto.app.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafto.app.data.demo.DemoDataSeeder
import com.rafto.app.data.local.entity.*
import com.rafto.app.data.preferences.SecureSessionManager
import com.rafto.app.data.preferences.SessionState
import com.rafto.app.data.remote.AiAssistantRequest
import com.rafto.app.data.remote.AiProposedAction
import com.rafto.app.data.remote.SupabaseClient
import com.rafto.app.data.repository.RaftoRepository
import com.rafto.app.domain.calculator.CashbookCalculator
import com.rafto.app.domain.calculator.CashbookSummary
import com.rafto.app.domain.calculator.MileageCalculator
import com.rafto.app.domain.calculator.MileageResult
import com.rafto.app.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val proposedAction: AiProposedAction? = null
)

@HiltViewModel
class RaftoViewModel @Inject constructor(
    private val repo: RaftoRepository,
    private val sessionManager: SecureSessionManager,
    private val demoSeeder: DemoDataSeeder,
    private val supabaseClient: SupabaseClient,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    val session: StateFlow<SessionState> = sessionManager.session

    val vehicles = repo.observeVehicles().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val drivers = repo.observeDrivers().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val attendance = repo.observeAttendance().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val salaryLedger = repo.observeSalaryLedger().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val customers = repo.observeCustomers().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val trips = repo.observeTrips().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val fuelLogs = repo.observeFuelLogs().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val cashbook = repo.observeCashbook().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val loans = repo.observeLoans().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val emiPayments = repo.observeEmiPayments().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val documents = repo.observeDocuments().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val maintenance = repo.observeMaintenance().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val checklists = repo.observeChecklists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val dailyClosings = repo.observeDailyClosings().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cashbookSummary: StateFlow<CashbookSummary> = cashbook
        .map { CashbookCalculator.summarize(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CashbookSummary(0.0, 0.0, 0.0, 0.0, 0.0))

    val mileageResult: StateFlow<MileageResult> = fuelLogs
        .map { MileageCalculator.calculate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MileageResult.InsufficientData("No fuel records yet."))

    private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _isGpsTrackingActive = MutableStateFlow(false)
    val isGpsTrackingActive: StateFlow<Boolean> = _isGpsTrackingActive.asStateFlow()

    private val _activeGpsTripId = MutableStateFlow<String?>(null)
    val activeGpsTripId: StateFlow<String?> = _activeGpsTripId.asStateFlow()

    fun loginLocalOrAccount(fullName: String, emailOrPhone: String, role: UserRole) {
        sessionManager.saveLogin(
            userId = UUID.randomUUID().toString(),
            organizationId = "org-main",
            fullName = fullName.ifBlank { if (role == UserRole.OWNER) "Fleet Owner" else "Driver" },
            email = emailOrPhone,
            role = role,
            isDemoMode = false
        )
    }

    fun startDemoMode(role: UserRole = UserRole.OWNER) {
        viewModelScope.launch {
            demoSeeder.seedDemoData("demo-org")
            sessionManager.saveLogin(
                userId = "demo-user",
                organizationId = "demo-org",
                fullName = if (role == UserRole.OWNER) "Demo Owner" else "Ramesh Kumar (Demo)",
                email = "demo@rafto.app",
                role = role,
                isDemoMode = true
            )
        }
    }

    fun exitDemoMode() {
        viewModelScope.launch {
            demoSeeder.clearDemoData()
            sessionManager.setDemoMode(false)
            sessionManager.logout()
        }
    }

    fun switchRole(role: UserRole) = sessionManager.switchRole(role)
    fun setLanguage(lang: AppLanguage) = sessionManager.setLanguage(lang)
    fun setDarkMode(enabled: Boolean) = sessionManager.setDarkMode(enabled)
    fun setActiveVehicle(vehicleId: String?) = sessionManager.setActiveVehicle(vehicleId)
    fun updateDriverPermissions(perms: DriverPermissions) = sessionManager.updateDriverPermissions(perms)

    fun logout() {
        sessionManager.logout()
        _aiMessages.value = emptyList()
    }

    fun deleteAccount() {
        viewModelScope.launch {
            val token = session.value.accessToken
            if (token.isNotBlank()) {
                supabaseClient.deleteAccount(token)
            }
            demoSeeder.clearDemoData()
            sessionManager.logout()
        }
    }

    fun saveVehicle(v: VehicleEntity) = viewModelScope.launch { repo.saveVehicle(v) }
    fun saveDriver(d: DriverEntity) = viewModelScope.launch { repo.saveDriver(d) }
    fun saveAttendance(a: AttendanceEntity) = viewModelScope.launch { repo.saveAttendance(a) }
    fun saveSalaryEntry(s: SalaryLedgerEntity) = viewModelScope.launch { repo.saveSalaryEntry(s) }
    fun saveCustomer(c: CustomerEntity) = viewModelScope.launch { repo.saveCustomer(c) }
    fun saveTrip(t: TripEntity, method: PaymentMethod = PaymentMethod.CASH) = viewModelScope.launch { repo.saveTrip(t, method) }
    suspend fun isDuplicateTrip(t: TripEntity): Boolean = repo.checkDuplicateTrip(t)
    fun recordTripPayment(tripId: String, amount: Double, method: PaymentMethod) = viewModelScope.launch {
        repo.recordTripPayment(tripId, amount, method, LocalDate.now().toString())
    }
    fun saveFuelLog(f: FuelLogEntity) = viewModelScope.launch { repo.saveFuelLog(f) }
    fun saveCashbookEntry(e: CashbookEntity) = viewModelScope.launch { repo.saveCashbookEntry(e) }
    fun saveLoan(l: LoanEntity) = viewModelScope.launch { repo.saveLoan(l) }
    fun saveEmiPayment(p: EmiPaymentEntity) = viewModelScope.launch { repo.saveEmiPayment(p) }
    fun saveDocument(d: DocumentEntity) = viewModelScope.launch { repo.saveDocument(d) }
    fun saveMaintenance(m: MaintenanceEntity) = viewModelScope.launch { repo.saveMaintenance(m) }
    fun saveChecklist(c: ChecklistEntity) = viewModelScope.launch { repo.saveChecklist(c) }
    fun saveDailyClosing(c: DailyClosingEntity) = viewModelScope.launch { repo.saveDailyClosing(c) }

    fun setGpsTrackingState(active: Boolean, tripId: String?) {
        _isGpsTrackingActive.value = active
        _activeGpsTripId.value = tripId
    }

    fun observeGpsPoints(tripId: String) = repo.observeGpsPoints(tripId)

    /**
     * Sends a query to the backend AI proxy when online/authenticated, or uses a deterministic
     * offline Hindi/English/Hinglish parser + DB summary responder when offline, ALWAYS requiring
     * user confirmation before saving financial records.
     */
    fun sendAiMessage(userText: String, imageBase64: String? = null, imageMimeType: String? = null) {
        if (userText.isBlank() && imageBase64 == null) return
        _aiMessages.value = _aiMessages.value + AiChatMessage(isUser = true, text = userText.ifBlank { "[Bill Image Uploaded]" })
        viewModelScope.launch {
            _aiLoading.value = true
            val summary = cashbookSummary.value
            val mileage = mileageResult.value
            val mileageStr = when (mileage) {
                is MileageResult.Reliable -> "${"%.2f".format(mileage.averageKmPerLitre)} km/L"
                is MileageResult.InsufficientData -> mileage.reason
            }
            val pendingTotal = trips.value.sumOf { it.remainingPayment }
            val localContext = mapOf(
                "totalIncome" to summary.totalIncome.toString(),
                "totalExpense" to summary.totalExpense.toString(),
                "netProfit" to summary.netProfit.toString(),
                "cashBalance" to summary.cashBalance.toString(),
                "bankUpiBalance" to summary.bankUpiBalance.toString(),
                "mileage" to mileageStr,
                "pendingCustomerPayments" to pendingTotal.toString(),
                "totalTrips" to trips.value.size.toString()
            )

            val remoteResult = supabaseClient.callAiAssistant(
                accessToken = session.value.accessToken,
                request = AiAssistantRequest(
                    message = userText,
                    language = if (session.value.language == AppLanguage.HINDI) "hi" else "hinglish",
                    imageBase64 = imageBase64,
                    imageMimeType = imageMimeType,
                    localContextSummary = localContext
                )
            )

            val aiReply = remoteResult.getOrElse {
                buildDeterministicOfflineAiReply(userText, summary, mileageStr, pendingTotal)
            }
            _aiMessages.value = _aiMessages.value + AiChatMessage(
                isUser = false,
                text = aiReply.reply,
                proposedAction = aiReply.proposedAction
            )
            _aiLoading.value = false
        }
    }

    fun confirmAiAction(messageId: String, action: AiProposedAction) {
        val today = LocalDate.now().toString()
        val vehicleId = session.value.activeVehicleId ?: vehicles.value.firstOrNull()?.id ?: ""
        val amount = action.fields["amount"]?.toDoubleOrNull() ?: 0.0
        when (action.actionType) {
            "ADD_FUEL" -> {
                if (vehicleId.isNotBlank() && amount > 0) {
                    val litres = action.fields["litres"]?.toDoubleOrNull() ?: (amount / 92.0)
                    val odo = vehicles.value.firstOrNull { it.id == vehicleId }?.currentOdometer ?: 0L
                    saveFuelLog(
                        FuelLogEntity(
                            organizationId = session.value.organizationId,
                            vehicleId = vehicleId,
                            fuelDate = today,
                            pumpName = action.fields["pump"] ?: "Highway Pump",
                            litres = litres,
                            pricePerLitre = if (litres > 0) amount / litres else 0.0,
                            totalAmount = amount,
                            odometerReading = odo,
                            isFullTank = false,
                            paymentMethod = PaymentMethod.CASH,
                            notes = "Confirmed via AI Assistant"
                        )
                    )
                }
            }
            "ADD_EXPENSE" -> {
                if (amount > 0) {
                    saveCashbookEntry(
                        CashbookEntity(
                            organizationId = session.value.organizationId,
                            vehicleId = vehicleId.ifBlank { null },
                            entryDate = today,
                            entryType = CashbookEntryType.EXPENSE,
                            category = CashbookCategory.OTHER_EXPENSE,
                            amount = amount,
                            paymentMethod = PaymentMethod.CASH,
                            notes = action.summary
                        )
                    )
                }
            }
            "ADD_INCOME" -> {
                if (amount > 0) {
                    saveCashbookEntry(
                        CashbookEntity(
                            organizationId = session.value.organizationId,
                            vehicleId = vehicleId.ifBlank { null },
                            entryDate = today,
                            entryType = CashbookEntryType.INCOME,
                            category = CashbookCategory.ADVANCE_RECEIVED,
                            amount = amount,
                            paymentMethod = PaymentMethod.CASH,
                            notes = action.summary
                        )
                    )
                }
            }
        }
        // Clear proposedAction button after confirmation
        _aiMessages.value = _aiMessages.value.map {
            if (it.id == messageId) it.copy(proposedAction = null, text = "${it.text}\n\n[Saved to database]") else it
        }
    }

    private fun buildDeterministicOfflineAiReply(
        query: String,
        summary: CashbookSummary,
        mileageStr: String,
        pendingTotal: Double
    ): com.rafto.app.data.remote.AiAssistantResponse {
        val q = query.lowercase()
        val amountMatch = Regex("""(\d+(?:\.\d+)?)""").find(q)?.groupValues?.getOrNull(1)
        return when {
            (q.contains("diesel") || q.contains("डीज़ल") || q.contains("fuel")) && amountMatch != null -> {
                com.rafto.app.data.remote.AiAssistantResponse(
                    reply = "मैंने ₹$amountMatch का डीज़ल खर्च पहचाना है। कृपया सहेजने से पहले पुष्टि करें। (Detected ₹$amountMatch diesel expense. Please confirm to save.)",
                    proposedAction = AiProposedAction(
                        actionType = "ADD_FUEL",
                        summary = "Diesel expense ₹$amountMatch",
                        fields = mapOf("amount" to amountMatch)
                    )
                )
            }
            (q.contains("advance") || q.contains("mile") || q.contains("मिला") || q.contains("मिले")) && amountMatch != null -> {
                com.rafto.app.data.remote.AiAssistantResponse(
                    reply = "₹$amountMatch एडवांस/आय एंट्री तैयार है। कृपया पुष्टि करें। (Prepared ₹$amountMatch income entry. Confirm to save.)",
                    proposedAction = AiProposedAction(
                        actionType = "ADD_INCOME",
                        summary = "Advance / Income ₹$amountMatch",
                        fields = mapOf("amount" to amountMatch)
                    )
                )
            }
            q.contains("profit") || q.contains("मुनाफा") || q.contains("income") || q.contains("खर्च") -> {
                com.rafto.app.data.remote.AiAssistantResponse(
                    reply = "आपके रिकॉर्ड के अनुसार:\n• कुल आय (Income): ₹${"%.0f".format(summary.totalIncome)}\n• कुल खर्च (Expenses): ₹${"%.0f".format(summary.totalExpense)}\n• शुद्ध मुनाफा (Net Profit): ₹${"%.0f".format(summary.netProfit)}\n• नकद (Cash): ₹${"%.0f".format(summary.cashBalance)} | बैंक/UPI: ₹${"%.0f".format(summary.bankUpiBalance)}"
                )
            }
            q.contains("mileage") || q.contains("माइलेज") || q.contains("average") -> {
                com.rafto.app.data.remote.AiAssistantResponse(
                    reply = "आपकी गाड़ी का माइलेज (Verified Fuel Records): $mileageStr"
                )
            }
            q.contains("pending") || q.contains("बाकी") || q.contains("customer") -> {
                com.rafto.app.data.remote.AiAssistantResponse(
                    reply = "ग्राहकों से कुल बकाया (Pending Customer Payments): ₹${"%.0f".format(pendingTotal)}"
                )
            }
            else -> {
                com.rafto.app.data.remote.AiAssistantResponse(
                    reply = "मैं रफ़्तो AI हूँ! आप मुझसे पूछ सकते हैं:\n• 'Mera profit batao'\n• 'Average mileage kya hai?'\n• 'Aaj 1200 rupaye ka diesel bharwaya'\n• 'Pending customer payments?'"
                )
            }
        }
    }
}
