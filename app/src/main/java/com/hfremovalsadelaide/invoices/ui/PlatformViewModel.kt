package com.hfremovalsadelaide.invoices.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hfremovalsadelaide.invoices.auth.AuthRepository
import com.hfremovalsadelaide.invoices.auth.SessionUser
import com.hfremovalsadelaide.invoices.auth.UserRole
import com.hfremovalsadelaide.invoices.data.AnalyticsSnapshot
import com.hfremovalsadelaide.invoices.data.AllocationRecommendationsRecord
import com.hfremovalsadelaide.invoices.data.CalendarApplyAction
import com.hfremovalsadelaide.invoices.data.CalendarDiscrepancyRecord
import com.hfremovalsadelaide.invoices.data.CalendarReconSnapshot
import com.hfremovalsadelaide.invoices.data.ComplianceRecord
import com.hfremovalsadelaide.invoices.data.DispatchBoardSnapshot
import com.hfremovalsadelaide.invoices.data.IdenticalPayment
import com.hfremovalsadelaide.invoices.data.OperationalDocumentRecord
import com.hfremovalsadelaide.invoices.data.SubcontractorWorkspaceRecord
import com.hfremovalsadelaide.invoices.jobs.JobsApi
import com.hfremovalsadelaide.invoices.data.AssistantBriefingRecord
import com.hfremovalsadelaide.invoices.data.AvailabilityEntryRecord
import com.hfremovalsadelaide.invoices.data.CrmSnapshot
import com.hfremovalsadelaide.invoices.data.CustomerSummary
import com.hfremovalsadelaide.invoices.data.DocumentCenterEntryRecord
import com.hfremovalsadelaide.invoices.data.DuplicateCustomerMatch
import com.hfremovalsadelaide.invoices.data.EnquiryCustomerChoice
import com.hfremovalsadelaide.invoices.data.EnquiryCustomerReview
import com.hfremovalsadelaide.invoices.data.EnquiriesSnapshot
import com.hfremovalsadelaide.invoices.data.EnquiryConversationRecord
import com.hfremovalsadelaide.invoices.data.EnquiryFilter
import com.hfremovalsadelaide.invoices.data.FleetSnapshot
import com.hfremovalsadelaide.invoices.data.NotificationFeedItem
import com.hfremovalsadelaide.invoices.data.OperationsRepository
import com.hfremovalsadelaide.invoices.data.PlatformRepository
import com.hfremovalsadelaide.invoices.data.PricingPolicyRecord
import com.hfremovalsadelaide.invoices.data.PricingRepository
import com.hfremovalsadelaide.invoices.data.PushDeliveryStatusRecord
import com.hfremovalsadelaide.invoices.data.QuotationRepository
import com.hfremovalsadelaide.invoices.data.QuoteDetailPayload
import com.hfremovalsadelaide.invoices.data.QuoteDraftStore
import com.hfremovalsadelaide.invoices.data.QuotePriceResult
import com.hfremovalsadelaide.invoices.data.QuoteRecord
import com.hfremovalsadelaide.invoices.data.QuoteSelectedServiceDraft
import com.hfremovalsadelaide.invoices.data.QuoteServiceDayDraft
import com.hfremovalsadelaide.invoices.data.QuoteWizardDraft
import com.hfremovalsadelaide.invoices.data.QuoteWizardStop
import com.hfremovalsadelaide.invoices.data.RateCard
import com.hfremovalsadelaide.invoices.data.ReconciliationOverviewRecord
import com.hfremovalsadelaide.invoices.data.ServiceCatalogueItem
import com.hfremovalsadelaide.invoices.data.ServiceUnit
import com.hfremovalsadelaide.invoices.data.GstTreatment
import com.hfremovalsadelaide.invoices.data.StaffMember
import com.hfremovalsadelaide.invoices.data.SubcontractorProfileRecord
import com.hfremovalsadelaide.invoices.data.TermsVersionRecord
import com.hfremovalsadelaide.invoices.data.TimesheetsSnapshot
import com.hfremovalsadelaide.invoices.network.ApiResult
import com.hfremovalsadelaide.invoices.offline.OfflineSyncQueue
import com.hfremovalsadelaide.invoices.offline.QueuedOperation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Navigation sections accessible inside the "More" hub or via sub-navigation.
 */
enum class MoreSection {
    HUB,
    STAFF,
    SUBCONTRACTOR_PORTAL,
    FLEET,
    CALENDAR_RECON,
    PRICING,
    TIMESHEETS,
    RECONCILIATION,
    ANALYTICS,
    DOCUMENTS,
    ENQUIRIES,
    ASSISTANT,
    NOTIFICATIONS,
    OFFLINE_QUEUE,
    WORKSPACE
}

data class PlatformUiState(
    val checkingSession: Boolean = true,
    val authRequired: Boolean = false,
    val demoMode: Boolean = false,
    val user: SessionUser? = null,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val showSignInSheet: Boolean = false,
    val isOffline: Boolean = false,
    val queuedOps: List<QueuedOperation> = emptyList(),
    val syncBusy: Boolean = false,
    val staff: List<StaffMember> = emptyList(),
    val subcontractors: List<SubcontractorProfileRecord> = emptyList(),
    val staffLoaded: Boolean = false,
    val fleet: FleetSnapshot? = null,
    val rateCards: List<RateCard> = emptyList(),
    val pricingPolicies: List<PricingPolicyRecord> = emptyList(),
    val serviceCatalogue: List<ServiceCatalogueItem> = emptyList(),
    val termsVersions: List<TermsVersionRecord> = emptyList(),
    val pricingLoaded: Boolean = false,
    val crm: CrmSnapshot? = null,
    val showQuoteWizard: Boolean = false,
    val quoteWizardDraft: QuoteWizardDraft? = null,
    val quotePricePreview: QuotePriceResult? = null,
    val quotePricingBusy: Boolean = false,
    val quoteDuplicateMatches: List<DuplicateCustomerMatch> = emptyList(),
    val activeQuoteDetail: QuoteDetailPayload? = null,
    val quoteBookingConflictMessage: String? = null,
    val timesheets: TimesheetsSnapshot? = null,
    val analytics: AnalyticsSnapshot? = null,
    val notifications: List<NotificationFeedItem> = emptyList(),
    val pushStatus: PushDeliveryStatusRecord? = null,
    val myAvailability: List<AvailabilityEntryRecord> = emptyList(),
    val enquiries: EnquiriesSnapshot? = null,
    val enquiryReview: EnquiryCustomerReview? = null,
    val enquiryFilter: EnquiryFilter = EnquiryFilter(),
    val enquiryConversation: EnquiryConversationRecord? = null,
    val assistant: AssistantBriefingRecord? = null,
    val reconciliation: ReconciliationOverviewRecord? = null,
    val bankMatchReview: BankMatchReview? = null,
    val bankMatchBusy: Boolean = false,
    val documents: List<DocumentCenterEntryRecord> = emptyList(),
    val dispatchBoard: DispatchBoardSnapshot? = null,
    val allocationRecs: AllocationRecommendationsRecord? = null,
    val calendarRecon: CalendarReconSnapshot? = null,
    val calendarReviewBusy: Boolean = false,
    val complianceRecords: List<ComplianceRecord> = emptyList(),
    val fleetDocuments: List<OperationalDocumentRecord> = emptyList(),
    val subcontractorWorkspace: SubcontractorWorkspaceRecord? = null,
    val loadingModule: Boolean = false,
    val lastInviteOrResetToken: String? = null,
    val portalLinkPreview: String? = null,
    val renderedTemplate: Pair<String, String>? = null,
    val feedbackMessage: String? = null
) {
    val unreadNotificationsCount: Int
        get() = notifications.count { it.readAt == null }

    val pendingOfflineCount: Int
        get() = queuedOps.count { it.status == com.hfremovalsadelaide.invoices.offline.QueueOpStatus.PENDING }

    val conflictOfflineCount: Int
        get() = queuedOps.count { it.status != com.hfremovalsadelaide.invoices.offline.QueueOpStatus.PENDING }
}

/** A bank receipt the server refused as identical to a recorded payment; staff confirm it with a reason. */
data class BankMatchReview(
    val entryId: String,
    val invoiceId: String,
    val message: String,
    val error: String? = null
)

internal fun mutationFailureMessage(res: ApiResult<*>): String = when (res) {
    ApiResult.AuthRequired -> "Sign in required."
    is ApiResult.Forbidden -> res.message
    is ApiResult.NetworkError -> res.message
    is ApiResult.ServerError -> res.message
    is ApiResult.Success -> ""
}

/** Applies a match_invoice response: success clears any review, the identical-payment 409 opens one. */
internal fun PlatformUiState.withBankMatchResult(entryId: String, invoiceId: String, res: ApiResult<*>): PlatformUiState {
    val review = bankMatchReview
    return when {
        res is ApiResult.Success -> copy(bankMatchBusy = false, bankMatchReview = null, feedbackMessage = "Invoice payment reconciled")
        res is ApiResult.ServerError && res.requiresIdenticalPaymentReview() ->
            copy(bankMatchBusy = false, bankMatchReview = BankMatchReview(entryId, invoiceId, res.message))
        review != null && res !is ApiResult.AuthRequired ->
            copy(bankMatchBusy = false, bankMatchReview = review.copy(error = mutationFailureMessage(res)))
        else -> copy(
            bankMatchBusy = false,
            bankMatchReview = null,
            loadingModule = false,
            authRequired = res is ApiResult.AuthRequired || authRequired,
            feedbackMessage = mutationFailureMessage(res)
        )
    }
}

class PlatformViewModel(
    private val authRepository: AuthRepository,
    private val syncQueue: OfflineSyncQueue,
    private val scheduleBackgroundSync: () -> Unit = {},
    private val quoteDraftStore: QuoteDraftStore? = null
) : ViewModel() {

    private val _state = MutableStateFlow(
        PlatformUiState(
            user = authRepository.cachedUser(),
            queuedOps = syncQueue.operations.value
        )
    )
    val state: StateFlow<PlatformUiState> = _state.asStateFlow()
    private val accountJob = SupervisorJob(viewModelScope.coroutineContext[Job])
    private val accountScope = CoroutineScope(viewModelScope.coroutineContext + accountJob)
    private var sessionRefresh: Job? = null

    private fun stateForAccount(user: SessionUser?): PlatformUiState {
        val current = _state.value
        if (user != null && current.user?.id == user.id &&
            current.user.role == user.role && current.user.permissions == user.permissions
        ) return current
        accountJob.cancelChildren()
        return PlatformUiState(isOffline = current.isOffline, queuedOps = syncQueue.operations.value)
    }

    init {
        viewModelScope.launch {
            syncQueue.operations.collect { ops ->
                _state.update { if (it.demoMode) it else it.copy(queuedOps = ops) }
            }
        }
        refreshSession()
    }

    fun setOfflineStatus(offline: Boolean) {
        val wasOffline = _state.value.isOffline
        _state.update { it.copy(isOffline = offline) }
        if (wasOffline && !offline && syncQueue.pendingCount > 0) {
            flushOfflineQueue()
        }
    }

    fun openSignInSheet() {
        if (_state.value.demoMode) return
        _state.update { it.copy(showSignInSheet = true, authError = null) }
    }

    fun dismissSignInSheet() {
        _state.update { it.copy(showSignInSheet = false, authError = null) }
    }

    fun refreshSession() {
        if (_state.value.demoMode || _state.value.authBusy || sessionRefresh?.isActive == true) return
        sessionRefresh = viewModelScope.launch {
            _state.update { it.copy(checkingSession = true) }
            when (val res = authRepository.fetchMe()) {
                is ApiResult.Success -> {
                    if (_state.value.demoMode) return@launch
                    _state.value =
                        stateForAccount(res.data).copy(
                            checkingSession = false,
                            authRequired = false,
                            user = res.data,
                            showSignInSheet = false,
                            authError = null
                        )
                    preloadRoleSafeModules(res.data)
                }
                ApiResult.AuthRequired -> {
                    if (_state.value.demoMode) return@launch
                    _state.value =
                        stateForAccount(null).copy(
                            checkingSession = false,
                            authRequired = true,
                            user = null
                        )
                }
                is ApiResult.NetworkError -> {
                    if (_state.value.demoMode) return@launch
                    // Offline with cached encrypted session: remain usable for safe cached operations.
                    _state.update {
                        it.copy(
                            checkingSession = false,
                            authRequired = it.user == null
                        )
                    }
                }
                is ApiResult.Forbidden -> {
                    if (_state.value.demoMode) return@launch
                    _state.value =
                        stateForAccount(null).copy(
                            checkingSession = false,
                            authRequired = true,
                            authError = res.message,
                            user = null
                        )
                }
                is ApiResult.ServerError -> {
                    if (_state.value.demoMode) return@launch
                    _state.value = stateForAccount(null).copy(
                        checkingSession = false, authRequired = true, authError = res.message
                    )
                }
            }
        }
    }

    fun loginAdmin(password: String, onAuthenticated: () -> Unit = {}) {
        if (_state.value.demoMode) return
        if (password.isBlank()) {
            _state.update { it.copy(authError = "Enter your administrator password.") }
            return
        }
        if (_state.value.authBusy) return
        sessionRefresh?.cancel()
        viewModelScope.launch {
            _state.update { it.copy(authBusy = true, authError = null) }
            when (val res = authRepository.loginAdmin(password)) {
                is ApiResult.Success -> {
                    _state.value =
                        stateForAccount(res.data).copy(
                            checkingSession = false,
                            authBusy = false,
                            authRequired = false,
                            user = res.data,
                            showSignInSheet = false,
                            authError = null,
                            feedbackMessage = "Signed in as ${res.data.name}"
                        )
                    preloadRoleSafeModules(res.data)
                    onAuthenticated()
                }
                else -> _state.update { it.copy(checkingSession = false, authBusy = false, authError = extractAuthError(res)) }
            }
        }
    }

    fun loginStaff(email: String, password: String, onAuthenticated: () -> Unit = {}) {
        if (_state.value.demoMode) return
        if (email.isBlank() || password.isBlank()) {
            _state.update { it.copy(authError = "Enter your email and password.") }
            return
        }
        if (_state.value.authBusy) return
        sessionRefresh?.cancel()
        viewModelScope.launch {
            _state.update { it.copy(authBusy = true, authError = null) }
            when (val res = authRepository.loginStaff(email, password)) {
                is ApiResult.Success -> {
                    _state.value =
                        stateForAccount(res.data).copy(
                            checkingSession = false,
                            authBusy = false,
                            authRequired = false,
                            user = res.data,
                            showSignInSheet = false,
                            authError = null,
                            feedbackMessage = "Signed in as ${res.data.name}"
                        )
                    preloadRoleSafeModules(res.data)
                    onAuthenticated()
                }
                else -> _state.update { it.copy(checkingSession = false, authBusy = false, authError = extractAuthError(res)) }
            }
        }
    }

    fun acceptInvite(token: String, password: String, onAuthenticated: () -> Unit = {}) {
        if (_state.value.demoMode) return
        if (token.isBlank() || password.length < 10) {
            _state.update { it.copy(authError = "Enter the invitation token and a password of at least 10 characters.") }
            return
        }
        if (_state.value.authBusy) return
        sessionRefresh?.cancel()
        viewModelScope.launch {
            _state.update { it.copy(authBusy = true, authError = null) }
            when (val res = authRepository.acceptInvite(token, password)) {
                is ApiResult.Success -> {
                    _state.value =
                        stateForAccount(res.data).copy(
                            checkingSession = false,
                            authBusy = false,
                            authRequired = false,
                            user = res.data,
                            showSignInSheet = false,
                            feedbackMessage = "Account activated for ${res.data.name}"
                        )
                    preloadRoleSafeModules(res.data)
                    onAuthenticated()
                }
                else -> _state.update { it.copy(checkingSession = false, authBusy = false, authError = extractAuthError(res)) }
            }
        }
    }

    fun resetPassword(token: String, newPassword: String) {
        if (_state.value.demoMode) return
        if (token.isBlank() || newPassword.length < 10) {
            _state.update { it.copy(authError = "Enter the reset token and a password of at least 10 characters.") }
            return
        }
        if (_state.value.authBusy) return
        viewModelScope.launch {
            _state.update { it.copy(authBusy = true, authError = null) }
            when (val res = authRepository.resetPassword(token, newPassword)) {
                is ApiResult.Success -> _state.update {
                    it.copy(authBusy = false, authError = null, feedbackMessage = "Password updated. Sign in with your new password.")
                }
                else -> _state.update { it.copy(authBusy = false, authError = extractAuthError(res)) }
            }
        }
    }

    fun enterDemoMode(onEntered: () -> Unit = {}) {
        if (!com.hfremovalsadelaide.invoices.data.PreviewDemoRepository.isAvailable || _state.value.user != null || _state.value.authBusy) return
        sessionRefresh?.cancel()
        accountJob.cancelChildren()
        val demo = com.hfremovalsadelaide.invoices.data.PreviewDemoRepository
        val assistant = demo.buildAssistantBriefing()
        _state.value = PlatformUiState(
            checkingSession = false,
            authRequired = false,
            demoMode = true,
            user = demo.demoUser,
            isOffline = false,
            queuedOps = emptyList(),
            staff = demo.demoStaff,
            subcontractors = demo.demoSubcontractors,
            staffLoaded = true,
            fleet = demo.buildFleetSnapshot(),
            rateCards = demo.demoRateCards,
            pricingPolicies = demo.demoPricingPolicies,
            serviceCatalogue = demo.demoServiceCatalogue,
            termsVersions = demo.demoTermsVersions,
            pricingLoaded = true,
            crm = demo.buildCrmSnapshot(),
            timesheets = demo.buildTimesheetsSnapshot(),
            analytics = demo.buildAnalyticsSnapshot(),
            notifications = demo.buildNotifications(),
            pushStatus = assistant.pushStatus,
            enquiries = demo.buildEnquiriesSnapshot(),
            assistant = assistant,
            reconciliation = demo.buildReconciliationOverview(),
            documents = demo.buildDocumentsList(),
            dispatchBoard = demo.buildDispatchBoardSnapshot(),
            calendarRecon = demo.buildCalendarReconSnapshot(),
            complianceRecords = demo.buildComplianceRecords(),
            feedbackMessage = "Interactive Preview active — synthetic Adelaide demo data"
        )
        onEntered()
    }

    fun exitDemoMode(onComplete: () -> Unit = {}) {
        sessionRefresh?.cancel()
        accountJob.cancelChildren()
        _state.value = PlatformUiState(
            checkingSession = false,
            authRequired = true,
            demoMode = false,
            user = null,
            isOffline = _state.value.isOffline,
            queuedOps = syncQueue.operations.value,
            feedbackMessage = "Exited interactive preview"
        )
        onComplete()
    }

    fun logout(onComplete: () -> Unit = {}) {
        if (_state.value.demoMode) {
            exitDemoMode(onComplete)
            return
        }
        if (_state.value.authBusy) return
        sessionRefresh?.cancel()
        viewModelScope.launch {
            _state.value = stateForAccount(null).copy(authRequired = true, authBusy = true)
            val revoked = authRepository.logout()
            _state.value = stateForAccount(null).copy(
                checkingSession = false,
                authRequired = true,
                feedbackMessage = if (revoked) "Signed out and local cache cleared" else
                    "Signed out on this device. The server session could not be revoked."
            )
            onComplete()
        }
    }

    fun preloadRoleSafeModules(user: SessionUser? = _state.value.user) {
        if (_state.value.demoMode) return
        user ?: return
        loadNotifications()
        if (user.can("fleet.read")) loadFleet()
        if (user.can("staff.manage") || user.can("jobs.assign")) loadStaff()
        if (user.can("invoices.read") || user.can("crm.read")) loadRateCards()
        if (user.can("settings.manage") && user.can("invoices.read")) loadPricingAdmin()
        else if (user.can("crm.read") && user.can("invoices.read")) {
            loadPricingAdmin()
        }
        if (user.can("reports.read")) loadAnalytics()
        if (user.can("crm.read")) {
            val savedDraft = quoteDraftStore?.loadDraft(user.id)
            if (savedDraft != null) _state.update { it.copy(quoteWizardDraft = savedDraft) }
            loadCrm()
            loadEnquiries()
        }
        if (user.can("invoices.read")) loadReconciliation()
        if (user.can("jobs.read")) loadDispatchBoard()
        if (user.can("calendar.sync")) loadCalendarReconciliation(false)
        if (user.can("staff.manage") || user.can("jobs.assign")) loadCompliance()
        if (user.role == UserRole.SUBCONTRACTOR) {
            loadSubcontractorSelf()
            loadSubcontractorWorkspace(null)
        }
        loadAssistant()
        loadDocuments()
        loadTimesheets()
    }

    fun loadStaff() = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = PlatformRepository.fetchStaff()
        val subRes = if (_state.value.user?.can("staff.manage") == true) PlatformRepository.fetchSubcontractors() else null
        if (res is ApiResult.Success) {
            _state.update {
                it.copy(
                    staff = res.data,
                    subcontractors = (subRes as? ApiResult.Success)?.data ?: it.subcontractors,
                    staffLoaded = true
                )
            }
        }
    }

    fun saveSubcontractorProfile(
        staffId: String,
        companyName: String,
        contactName: String,
        contactPhone: String,
        licenceNumber: String,
        insuranceProvider: String,
        insurancePolicy: String,
        insuranceExpiry: String?,
        paymentTermsDays: Int?,
        notes: String
    ) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = PlatformRepository.saveSubcontractorProfile(
            staffId, companyName, contactName, contactPhone, licenceNumber, insuranceProvider, insurancePolicy, insuranceExpiry, paymentTermsDays, notes
        )) {
            is ApiResult.Success -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Subcontractor profile saved") }
                loadStaff()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun createStaff(name: String, email: String, phone: String, role: String, employmentType: String, hourlyRate: String?) {
        accountScope.launch {
            _state.update { it.copy(loadingModule = true) }
            when (val res = PlatformRepository.createStaff(name, email, phone, role, employmentType, hourlyRate)) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            loadingModule = false,
                            lastInviteOrResetToken = res.data,
                            feedbackMessage = "Staff invite created"
                        )
                    }
                    loadStaff()
                }
                else -> handleMutationFailure(res)
            }
        }
    }

    fun resetStaffPassword(staffId: String) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = PlatformRepository.resetStaffPassword(staffId)) {
            is ApiResult.Success -> _state.update {
                it.copy(loadingModule = false, lastInviteOrResetToken = res.data, feedbackMessage = "Reset token issued")
            }
            else -> handleMutationFailure(res)
        }
    }

    fun setStaffActive(staffId: String, active: Boolean) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = PlatformRepository.setStaffActive(staffId, active)) {
            is ApiResult.Success -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = if (active) "Account restored" else "Account revoked") }
                loadStaff()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun loadFleet() = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = PlatformRepository.fetchFleet()
        if (res is ApiResult.Success) _state.update { it.copy(fleet = res.data) }
    }

    fun saveVehicle(
        id: String?,
        name: String,
        registration: String,
        vehicleClass: String,
        capacityTonnes: String?,
        status: String,
        regoExpiry: String?,
        nextServiceDate: String?,
        notes: String,
        truckCategory: String = "",
        insuranceExpiry: String? = null,
        outOfServiceReason: String = ""
    ) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (
            val res = PlatformRepository.saveVehicle(
                id = id,
                name = name,
                registration = registration,
                vehicleClass = vehicleClass,
                capacityTonnes = capacityTonnes,
                status = status,
                regoExpiry = regoExpiry,
                nextServiceDate = nextServiceDate,
                notes = notes,
                truckCategory = truckCategory,
                insuranceExpiry = insuranceExpiry,
                outOfServiceReason = outOfServiceReason
            )
        ) {
            is ApiResult.Success -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Vehicle saved") }
                loadFleet()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun addVehicleLog(vehicleId: String, kind: String, occurredOn: String, cost: String?, odometer: Int?, vendor: String, notes: String) =
        accountScope.launch {
            _state.update { it.copy(loadingModule = true) }
            when (val res = PlatformRepository.addVehicleLog(vehicleId, kind, occurredOn, cost, odometer, vendor, notes)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(loadingModule = false, feedbackMessage = "Fleet log recorded") }
                    loadFleet()
                }
                else -> handleMutationFailure(res)
            }
        }

    fun loadRateCards() = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = PlatformRepository.fetchRateCards()
        if (res is ApiResult.Success) _state.update { it.copy(rateCards = res.data) }
    }

    fun loadPricingAdmin() = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val pRes = PricingRepository.fetchPolicies()
        val sRes = PricingRepository.fetchServices()
        val rRes = PlatformRepository.fetchRateCards()
        val tRes = QuotationRepository.fetchTerms()
        _state.update { state ->
            state.copy(
                pricingPolicies = (pRes as? ApiResult.Success)?.data ?: state.pricingPolicies,
                serviceCatalogue = (sRes as? ApiResult.Success)?.data ?: state.serviceCatalogue,
                rateCards = (rRes as? ApiResult.Success)?.data ?: state.rateCards,
                termsVersions = (tRes as? ApiResult.Success)?.data ?: state.termsVersions,
                pricingLoaded = pRes is ApiResult.Success && sRes is ApiResult.Success
            )
        }
    }

    fun saveTermsDraft(segment: String?, title: String, body: String, effectiveFrom: String, supersedesId: String? = null) =
        accountScope.launch {
            _state.update { it.copy(loadingModule = true) }
            when (val res = QuotationRepository.saveTermsDraft(segment, title, body, effectiveFrom, supersedesId)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(loadingModule = false, feedbackMessage = "Terms draft saved") }
                    loadPricingAdmin()
                    loadCrm()
                }
                else -> handleMutationFailure(res)
            }
        }

    fun approveTermsVersion(termsId: String) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = QuotationRepository.approveTerms(termsId)) {
            is ApiResult.Success -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Terms & conditions approved") }
                loadPricingAdmin()
                loadCrm()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun savePolicyDraft(segment: String, key: String, value: String, effectiveFrom: String, notes: String) =
        accountScope.launch {
            _state.update { it.copy(loadingModule = true) }
            when (val res = PricingRepository.savePolicyDraft(segment, key, value, effectiveFrom, notes)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(loadingModule = false, feedbackMessage = "Policy draft saved") }
                    loadPricingAdmin()
                }
                else -> handleMutationFailure(res)
            }
        }

    fun approvePolicy(policyId: String) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = PricingRepository.approvePolicy(policyId)) {
            is ApiResult.Success -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Policy approved and activated") }
                loadPricingAdmin()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun saveRateCard(
        id: String?,
        name: String,
        segment: String,
        truckClass: String,
        movers: Int,
        hourlyRate: String,
        callOutHours: String,
        callOutFee: String,
        overtimeRate: String?,
        effectiveFrom: String,
        active: Boolean,
        notes: String
    ) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = PricingRepository.saveRateCard(
            id, name, segment, truckClass, movers, hourlyRate,
            callOutHours, callOutFee, overtimeRate, effectiveFrom, active, notes
        )) {
            is ApiResult.Success -> {
                val msg = if (res.data.second) "New rate card version created" else "Rate card saved"
                _state.update { it.copy(loadingModule = false, feedbackMessage = msg) }
                loadPricingAdmin()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun saveServiceItem(
        id: String?,
        name: String,
        description: String,
        segment: String?,
        unit: ServiceUnit,
        rate: String?,
        gstTreatment: GstTreatment?,
        effectiveFrom: String,
        active: Boolean
    ) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = PricingRepository.saveService(
            id, name, description, segment, unit, rate, gstTreatment, effectiveFrom, active
        )) {
            is ApiResult.Success -> {
                val msg = if (res.data.second) "New service version created" else "Service saved"
                _state.update { it.copy(loadingModule = false, feedbackMessage = msg) }
                loadPricingAdmin()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun loadCrm() = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = PlatformRepository.fetchCrm()
        if (res is ApiResult.Success) _state.update { it.copy(crm = res.data) }
    }

    fun saveCustomer(id: String?, name: String, kind: String, email: String, phone: String, address: String, notes: String) =
        accountScope.launch {
            if (_state.value.demoMode) {
                val cur = _state.value.crm ?: return@launch
                val savedId = id ?: "demo-cust-${java.util.UUID.randomUUID().toString().take(6)}"
                val rec = CustomerSummary(savedId, name.trim(), address.trim(), email.trim(), phone.trim(), kind, notes.trim())
                val next = if (cur.customers.any { it.id == savedId }) {
                    cur.customers.map { if (it.id == savedId) rec else it }
                } else {
                    listOf(rec) + cur.customers
                }
                _state.update { it.copy(crm = cur.copy(customers = next), feedbackMessage = "Customer saved in preview") }
                return@launch
            }
            _state.update { it.copy(loadingModule = true) }
            when (val res = PlatformRepository.saveCustomer(id, name, kind, email, phone, address, notes)) {
                is ApiResult.Success -> {
                    val dupNote = if (res.data.second > 0) " (${res.data.second} possible duplicate found)" else ""
                    _state.update { it.copy(loadingModule = false, feedbackMessage = "Customer saved$dupNote") }
                    loadCrm()
                }
                else -> handleMutationFailure(res)
            }
        }

    fun saveQuote(
        customerId: String?,
        newCustomerName: String?,
        stage: String,
        segment: String,
        pickup: String,
        delivery: String,
        truckClass: String,
        estimatedTotal: String?,
        notes: String
    ) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = PlatformRepository.saveQuote(customerId, newCustomerName, stage, segment, pickup, delivery, truckClass, estimatedTotal, notes)) {
            is ApiResult.Success -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Quote saved") }
                loadCrm()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun advanceQuote(quoteId: String, nextStage: String) = accountScope.launch {
        when (val res = PlatformRepository.advanceQuote(quoteId, nextStage)) {
            is ApiResult.Success -> {
                _state.update { it.copy(feedbackMessage = "Quote moved to $nextStage") }
                loadCrm()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun createPortalLink(customerId: String, jobId: String? = null, quoteId: String? = null) = accountScope.launch {
        when (val res = PlatformRepository.createPortalLink(customerId, jobId, quoteId)) {
            is ApiResult.Success -> _state.update { it.copy(portalLinkPreview = res.data, feedbackMessage = "Customer portal link created") }
            else -> handleMutationFailure(res)
        }
    }

    fun reviewPortalSubmission(submissionId: String, decision: String) = accountScope.launch {
        when (val res = PlatformRepository.reviewPortalSubmission(submissionId, decision)) {
            is ApiResult.Success -> {
                _state.update { it.copy(feedbackMessage = "Portal update $decision") }
                loadCrm()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun openQuoteWizard(prefillCustomer: CustomerSummary? = null, startFresh: Boolean = false) {
        val userId = _state.value.user?.id.orEmpty()
        val today = LocalDate.now().toString()
        val existing = if (startFresh) null else (_state.value.quoteWizardDraft ?: quoteDraftStore?.loadDraft(userId))
        val initial = when {
            prefillCustomer != null -> QuoteWizardDraft(
                customerId = prefillCustomer.id,
                customerKind = prefillCustomer.kind,
                customerName = prefillCustomer.name,
                customerEmail = prefillCustomer.email,
                customerPhone = prefillCustomer.phone,
                customerAddress = prefillCustomer.address,
                preferredDate = today,
                serviceDays = listOf(QuoteServiceDayDraft(date = today))
            )
            existing != null -> existing
            else -> QuoteWizardDraft(
                preferredDate = today,
                serviceDays = listOf(QuoteServiceDayDraft(date = today))
            )
        }
        if (userId.isNotBlank()) quoteDraftStore?.saveDraft(userId, initial)
        _state.update {
            it.copy(
                quoteWizardDraft = initial,
                showQuoteWizard = true,
                quotePricePreview = null,
                quoteDuplicateMatches = emptyList()
            )
        }
        if (!_state.value.pricingLoaded) loadPricingAdmin()
        refreshQuoteServerPrice(initial)
    }

    fun updateQuoteWizardDraft(transform: (QuoteWizardDraft) -> QuoteWizardDraft) {
        val cur = _state.value.quoteWizardDraft ?: return
        val next = transform(cur)
        _state.value.user?.id?.let { uid -> quoteDraftStore?.saveDraft(uid, next) }
        _state.update { it.copy(quoteWizardDraft = next) }
    }

    fun closeQuoteWizard(clearSavedDraft: Boolean = false) {
        if (clearSavedDraft) {
            _state.value.user?.id?.let { uid -> quoteDraftStore?.clearDraft(uid) }
        }
        _state.update {
            it.copy(
                showQuoteWizard = false,
                quoteWizardDraft = if (clearSavedDraft) null else it.quoteWizardDraft,
                quotePricePreview = if (clearSavedDraft) null else it.quotePricePreview,
                quoteDuplicateMatches = emptyList()
            )
        }
    }

    fun checkDuplicateCustomers(name: String, email: String, phone: String) = accountScope.launch {
        if (name.trim().length < 2 && email.trim().isEmpty() && phone.trim().length < 6) {
            _state.update { it.copy(quoteDuplicateMatches = emptyList()) }
            return@launch
        }
        val res = QuotationRepository.checkDuplicateCustomers(name, email, phone)
        if (res is ApiResult.Success) _state.update { it.copy(quoteDuplicateMatches = res.data) }
    }

    fun refreshQuoteServerPrice(draft: QuoteWizardDraft? = _state.value.quoteWizardDraft) = accountScope.launch {
        val target = draft ?: return@launch
        _state.update { it.copy(quotePricingBusy = true) }
        val res = QuotationRepository.priceQuote(target, LocalDate.now().toString())
        when (res) {
            is ApiResult.Success -> _state.update { it.copy(quotePricingBusy = false, quotePricePreview = res.data) }
            else -> _state.update { it.copy(quotePricingBusy = false) }
        }
    }

    fun saveQuoteWizardDraftToServer(draft: QuoteWizardDraft, onSaved: (String) -> Unit = {}) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        val today = LocalDate.now().toString()
        when (val res = QuotationRepository.saveWizardQuote(draft, today)) {
            is ApiResult.Success -> {
                val updated = draft.copy(editingQuoteId = res.data)
                _state.value.user?.id?.let { uid -> quoteDraftStore?.saveDraft(uid, updated) }
                _state.update {
                    it.copy(
                        loadingModule = false,
                        quoteWizardDraft = updated,
                        feedbackMessage = "Quotation draft saved"
                    )
                }
                loadCrm()
                refreshQuoteServerPrice(updated)
                onSaved(res.data)
            }
            else -> handleMutationFailure(res)
        }
    }

    fun issueQuoteFromWizard(draft: QuoteWizardDraft, reason: String, onIssued: (String) -> Unit = {}) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        val today = LocalDate.now().toString()
        when (val saved = QuotationRepository.saveWizardQuote(draft, today)) {
            is ApiResult.Success -> {
                val quoteId = saved.data
                when (val issued = QuotationRepository.issueQuoteRevision(quoteId, reason, draft.termsVersionId)) {
                    is ApiResult.Success -> {
                        _state.value.user?.id?.let { uid -> quoteDraftStore?.clearDraft(uid) }
                        _state.update {
                            it.copy(
                                loadingModule = false,
                                showQuoteWizard = false,
                                quoteWizardDraft = null,
                                quotePricePreview = null,
                                feedbackMessage = "Quotation issued"
                            )
                        }
                        loadCrm()
                        loadQuoteDetail(quoteId)
                        onIssued(quoteId)
                    }
                    else -> {
                        val updated = draft.copy(editingQuoteId = quoteId)
                        _state.update { it.copy(quoteWizardDraft = updated) }
                        handleMutationFailure(issued)
                    }
                }
            }
            else -> handleMutationFailure(saved)
        }
    }

    fun loadQuoteDetail(quoteId: String) = accountScope.launch {
        when (val res = QuotationRepository.fetchQuoteDetail(quoteId)) {
            is ApiResult.Success -> _state.update { it.copy(activeQuoteDetail = res.data) }
            else -> handleMutationFailure(res)
        }
    }

    fun openRevisionDraftInWizard(quote: QuoteRecord, reason: String) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val opened = QuotationRepository.createRevisionDraft(quote.id, reason)) {
            is ApiResult.Success -> {
                val detailRes = QuotationRepository.fetchQuoteDetail(quote.id)
                val detail = (detailRes as? ApiResult.Success)?.data
                val hydrated = hydrateWizardFromQuote(quote, detail, reason)
                _state.value.user?.id?.let { uid -> quoteDraftStore?.saveDraft(uid, hydrated) }
                _state.update {
                    it.copy(
                        loadingModule = false,
                        quoteWizardDraft = hydrated,
                        showQuoteWizard = true,
                        activeQuoteDetail = detail
                    )
                }
                loadCrm()
                refreshQuoteServerPrice(hydrated)
            }
            else -> handleMutationFailure(opened)
        }
    }

    fun cloneQuoteVariation(quoteId: String, reason: String) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = QuotationRepository.cloneVariation(quoteId, reason)) {
            is ApiResult.Success -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Variation quote created cleanly") }
                loadCrm()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun acceptQuoteRevision(quoteId: String, revisionId: String, method: String, notes: String) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = QuotationRepository.acceptQuoteRevision(quoteId, revisionId, method, notes)) {
            is ApiResult.Success -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Customer acceptance recorded") }
                loadCrm()
                loadQuoteDetail(quoteId)
            }
            else -> handleMutationFailure(res)
        }
    }

    fun convertQuoteToBooking(quoteId: String, overrideReason: String? = null, onConverted: (String) -> Unit = {}) = accountScope.launch {
        _state.update { it.copy(loadingModule = true, quoteBookingConflictMessage = null) }
        when (val res = QuotationRepository.convertQuoteToBooking(quoteId, overrideReason)) {
            is ApiResult.Success -> {
                val msg = if (res.data.second) "Already linked to booking" else "Confirmed booking created"
                _state.update { it.copy(loadingModule = false, feedbackMessage = msg) }
                loadCrm()
                loadQuoteDetail(quoteId)
                onConverted(res.data.first)
            }
            is ApiResult.ServerError -> {
                if (res.code == 409) {
                    _state.update { it.copy(loadingModule = false, quoteBookingConflictMessage = res.message) }
                } else {
                    handleMutationFailure(res)
                }
            }
            else -> handleMutationFailure(res)
        }
    }

    fun dismissQuoteBookingConflict() {
        _state.update { it.copy(quoteBookingConflictMessage = null) }
    }

    fun renderTemplate(
        kind: String,
        customerName: String,
        reference: String?,
        amount: String?,
        date: String? = null,
        pickup: String? = null,
        delivery: String? = null,
        revisionNumber: Int? = null,
        validUntil: String? = null,
        depositAmount: String? = null,
        balance: String? = null,
        truck: String? = null,
        movers: Int? = null
    ) = accountScope.launch {
        when (val res = PlatformRepository.renderTemplate(
            kind, customerName, reference, amount, date, pickup, delivery, revisionNumber, validUntil, depositAmount, balance, truck, movers
        )) {
            is ApiResult.Success -> _state.update { it.copy(renderedTemplate = res.data) }
            else -> handleMutationFailure(res)
        }
    }

    fun clearPreviews() {
        _state.update { it.copy(portalLinkPreview = null, renderedTemplate = null, lastInviteOrResetToken = null) }
    }

    fun loadTimesheets() = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = PlatformRepository.fetchTimesheets()
        if (res is ApiResult.Success) _state.update { it.copy(timesheets = res.data) }
    }

    fun submitOwnTimesheet(workDate: String, regularMinutes: Int, overtimeMinutes: Int, breakMinutes: Int, reimbursements: String, notes: String) =
        accountScope.launch {
            if (_state.value.demoMode) {
                _state.update { it.copy(feedbackMessage = "Preview mode — timesheet draft recorded locally") }
                return@launch
            }
            _state.update { it.copy(loadingModule = true) }
            when (val res = PlatformRepository.submitOwnTimesheet(workDate, regularMinutes, overtimeMinutes, breakMinutes, reimbursements, notes)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(loadingModule = false, feedbackMessage = "Timesheet submitted") }
                    loadTimesheets()
                }
                else -> handleMutationFailure(res)
            }
        }

    fun approveTimesheet(timesheetId: String) = accountScope.launch {
        if (_state.value.demoMode) {
            val ts = _state.value.timesheets ?: return@launch
            _state.update {
                it.copy(
                    timesheets = ts.copy(timesheets = ts.timesheets.map { row -> if (row.id == timesheetId) row.copy(status = "approved") else row }),
                    feedbackMessage = "Timesheet approved in preview"
                )
            }
            return@launch
        }
        when (val res = PlatformRepository.approveTimesheet(timesheetId)) {
            is ApiResult.Success -> {
                _state.update { it.copy(feedbackMessage = "Timesheet approved") }
                loadTimesheets()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun generatePaymentStatement(staffId: String, periodStart: String, periodEnd: String) = accountScope.launch {
        if (_state.value.demoMode) {
            _state.update { it.copy(feedbackMessage = "Preview mode — real pay statements disabled") }
            return@launch
        }
        when (val res = PlatformRepository.generatePaymentStatement(staffId, periodStart, periodEnd)) {
            is ApiResult.Success -> {
                _state.update { it.copy(feedbackMessage = "Statement ${res.data} created") }
                loadTimesheets()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun loadAnalytics(from: String? = null, to: String? = null) = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = PlatformRepository.fetchAnalytics(from, to)
        if (res is ApiResult.Success) _state.update { it.copy(analytics = res.data) }
    }

    fun loadNotifications() = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = PlatformRepository.fetchNotifications()
        val pushRes = OperationsRepository.fetchNotificationsPushStatus()
        if (res is ApiResult.Success) {
            _state.update {
                it.copy(
                    notifications = res.data,
                    pushStatus = (pushRes as? ApiResult.Success)?.data ?: it.pushStatus
                )
            }
        }
    }

    fun refreshNotificationsOnServer() = accountScope.launch {
        if (_state.value.demoMode) {
            _state.update { it.copy(feedbackMessage = "Preview notifications up to date") }
            return@launch
        }
        PlatformRepository.generateNotifications()
        loadNotifications()
    }

    fun markNotificationRead(eventId: String) = accountScope.launch {
        if (_state.value.demoMode) {
            _state.update { st ->
                st.copy(notifications = st.notifications.map { if (it.id == eventId) it.copy(readAt = java.time.Instant.now().toString()) else it })
            }
            return@launch
        }
        if (PlatformRepository.markNotificationRead(eventId) is ApiResult.Success) {
            loadNotifications()
        }
    }

    fun markAllNotificationsRead() = accountScope.launch {
        if (_state.value.demoMode) {
            val now = java.time.Instant.now().toString()
            _state.update { st ->
                st.copy(
                    notifications = st.notifications.map { it.copy(readAt = it.readAt ?: now) },
                    feedbackMessage = "All notifications marked read"
                )
            }
            return@launch
        }
        if (OperationsRepository.markAllNotificationsRead() is ApiResult.Success) {
            _state.update { it.copy(feedbackMessage = "All notifications marked read") }
            loadNotifications()
        }
    }

    fun loadSubcontractorSelf() = accountScope.launch {
        val subRes = PlatformRepository.fetchSubcontractors()
        val availRes = OperationsRepository.fetchAvailability(mineOnly = true)
        _state.update {
            it.copy(
                subcontractors = (subRes as? ApiResult.Success)?.data ?: it.subcontractors,
                myAvailability = (availRes as? ApiResult.Success)?.data ?: it.myAvailability
            )
        }
    }

    fun saveOwnAvailability(kind: String, startsOn: String, endsOn: String, note: String) = accountScope.launch {
        val staffId = _state.value.user?.id ?: return@launch
        _state.update { it.copy(loadingModule = true) }
        when (val res = OperationsRepository.addOwnAvailability(staffId, kind, startsOn, endsOn, note)) {
            is ApiResult.Success -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Availability updated") }
                loadSubcontractorSelf()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun removeOwnAvailability(entryId: String) = accountScope.launch {
        when (val res = OperationsRepository.removeOwnAvailability(entryId)) {
            is ApiResult.Success -> {
                _state.update { it.copy(feedbackMessage = "Availability block removed") }
                loadSubcontractorSelf()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun loadEnquiries() = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val filter = _state.value.enquiryFilter
        val res = OperationsRepository.fetchEnquiries(filter)
        // Drop a response for a filter the user has already changed.
        if (res is ApiResult.Success && _state.value.enquiryFilter == filter) _state.update { it.copy(enquiries = res.data) }
    }

    fun setEnquiryFilter(filter: EnquiryFilter) {
        if (filter == _state.value.enquiryFilter) return
        _state.update { it.copy(enquiryFilter = filter) }
        loadEnquiries()
    }

    fun openEnquiry(enquiryId: String) = accountScope.launch {
        if (_state.value.demoMode) {
            val found = _state.value.enquiries?.enquiries?.firstOrNull { it.id == enquiryId } ?: return@launch
            _state.update {
                it.copy(
                    enquiryConversation = EnquiryConversationRecord(
                        enquiry = found,
                        thread = listOf(found),
                        related = emptyList(),
                        suggestedReply = null
                    )
                )
            }
            return@launch
        }
        when (val res = OperationsRepository.fetchEnquiryConversation(enquiryId)) {
            is ApiResult.Success -> _state.update { it.copy(enquiryConversation = res.data) }
            else -> handleMutationFailure(res)
        }
    }

    fun closeEnquiry() {
        _state.update { it.copy(enquiryConversation = null) }
    }

    fun verifyGmailConnection() = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = OperationsRepository.verifyGmail()) {
            is ApiResult.Success -> _state.update { it.copy(loadingModule = false, feedbackMessage = res.data) }
            else -> handleMutationFailure(res)
        }
    }

    fun setEnquiryFollowUp(enquiryId: String, followUpAtIso: String?, note: String) = accountScope.launch {
        when (val res = OperationsRepository.setEnquiryFollowUp(enquiryId, followUpAtIso, note)) {
            is ApiResult.Success -> {
                _state.update { it.copy(feedbackMessage = if (followUpAtIso == null) "Reminder cleared" else "Follow-up reminder saved") }
                loadEnquiries()
                openEnquiry(enquiryId)
            }
            else -> handleMutationFailure(res)
        }
    }

    fun setEnquiryCategory(enquiryId: String, category: String, priority: String?) = accountScope.launch {
        when (val res = OperationsRepository.setEnquiryCategory(enquiryId, category, priority)) {
            is ApiResult.Success -> {
                _state.update { it.copy(feedbackMessage = "Enquiry updated") }
                loadEnquiries()
                openEnquiry(enquiryId)
            }
            else -> handleMutationFailure(res)
        }
    }

    fun ingestEnquiry(from: String, subject: String, bodyText: String) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = OperationsRepository.ingestEnquiry(from, subject, bodyText)) {
            is ApiResult.Success -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Enquiry imported for review") }
                loadEnquiries()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun syncGmailEnquiries() = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = OperationsRepository.syncMailbox()) {
            is ApiResult.Success -> {
                val (created, deduped, complete) = res.data
                val more = if (complete) "" else " More mail remains; refresh again to continue."
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Gmail refreshed: $created new, $deduped already imported.$more") }
                loadEnquiries()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun reviewEnquiryCustomer(enquiryId: String) = accountScope.launch {
        if (_state.value.loadingModule) return@launch
        _state.update { it.copy(loadingModule = true, enquiryReview = null) }
        when (val res = OperationsRepository.fetchEnquiryReview(enquiryId)) {
            is ApiResult.Success -> _state.update { it.copy(loadingModule = false, enquiryReview = res.data) }
            else -> handleMutationFailure(res)
        }
    }

    fun dismissEnquiryReview() {
        if (!_state.value.loadingModule) _state.update { it.copy(enquiryReview = null) }
    }

    fun convertEnquiryToQuote(enquiryId: String, choice: EnquiryCustomerChoice) = accountScope.launch {
        val review = _state.value.enquiryReview ?: return@launch
        if (_state.value.loadingModule || review.enquiryId != enquiryId) return@launch
        if (choice is EnquiryCustomerChoice.Existing && review.candidates.none { it.id == choice.customerId }) return@launch
        _state.update { it.copy(loadingModule = true) }
        when (val res = OperationsRepository.convertEnquiryToQuote(enquiryId, choice)) {
            is ApiResult.Success -> {
                _state.update {
                    it.copy(loadingModule = false, enquiryReview = null, feedbackMessage = "Quote draft ${res.data} created")
                }
                loadEnquiries()
                loadCrm()
            }
            else -> {
                // Return to the list so stale candidates cannot be confirmed again without a fresh review.
                _state.update { it.copy(enquiryReview = null) }
                handleMutationFailure(res)
            }
        }
    }

    fun setEnquiryStatus(enquiryId: String, status: String) = accountScope.launch {
        when (val res = OperationsRepository.setEnquiryStatus(enquiryId, status)) {
            is ApiResult.Success -> {
                _state.update { it.copy(feedbackMessage = "Enquiry marked $status", enquiryConversation = null) }
                loadEnquiries()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun loadAssistant() = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = OperationsRepository.fetchAssistantBriefing()
        if (res is ApiResult.Success) {
            _state.update { it.copy(assistant = res.data, pushStatus = res.data.pushStatus) }
        }
    }

    fun verifyPushDelivery() = accountScope.launch {
        if (_state.value.demoMode) {
            _state.update { it.copy(feedbackMessage = "Preview mode — simulated push channel verified") }
            return@launch
        }
        when (val res = OperationsRepository.verifyPushDelivery()) {
            is ApiResult.Success -> _state.update {
                it.copy(
                    pushStatus = res.data ?: it.pushStatus,
                    feedbackMessage = res.data?.note ?: "Push status checked"
                )
            }
            else -> handleMutationFailure(res)
        }
    }

    fun loadReconciliation() = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = OperationsRepository.fetchReconciliation()
        if (res is ApiResult.Success) _state.update { it.copy(reconciliation = res.data) }
    }

    private val pendingBankEntryIds = mutableMapOf<String, String>()

    fun recordBankEntry(direction: String, occurredOn: String, amount: String, reference: String, counterparty: String, notes: String) =
        accountScope.launch {
            if (_state.value.demoMode) {
                _state.update { it.copy(feedbackMessage = "Preview mode — real financial ledger writes are disabled") }
                return@launch
            }
            val key = listOf(direction, occurredOn, amount, reference, counterparty, notes).joinToString("|")
            val requestId = pendingBankEntryIds.getOrPut(key) { java.util.UUID.randomUUID().toString() }
            _state.update { it.copy(loadingModule = true) }
            when (val res = OperationsRepository.recordBankEntry(direction, occurredOn, amount, reference, counterparty, notes, requestId)) {
                is ApiResult.Success -> {
                    pendingBankEntryIds.remove(key)
                    _state.update { it.copy(loadingModule = false, feedbackMessage = "Bank entry recorded") }
                    loadReconciliation()
                }
                else -> handleMutationFailure(res)
            }
        }

    fun loadDispatchBoard(range: String = "week", suburb: String = "", subcontractorId: String = "") = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = OperationsRepository.fetchDispatchBoard(range, suburb, subcontractorId)
        if (res is ApiResult.Success) _state.update { it.copy(dispatchBoard = res.data) }
    }

    fun loadAllocationRecommendations(jobId: String) = accountScope.launch {
        if (_state.value.demoMode) return@launch
        _state.update { it.copy(loadingModule = true, allocationRecs = null) }
        when (val res = OperationsRepository.fetchAllocationRecommendations(jobId)) {
            is ApiResult.Success -> _state.update { it.copy(loadingModule = false, allocationRecs = res.data) }
            else -> handleMutationFailure(res)
        }
    }

    fun clearAllocationRecommendations() {
        _state.update { it.copy(allocationRecs = null) }
    }

    fun loadCalendarReconciliation(live: Boolean = true) = accountScope.launch {
        if (_state.value.demoMode) return@launch
        if (_state.value.calendarReviewBusy) return@launch
        _state.update { it.copy(calendarReviewBusy = true) }
        refreshCalendarReconciliation(live)
    }

    private suspend fun refreshCalendarReconciliation(live: Boolean, feedback: String? = null) {
        when (val res = OperationsRepository.fetchCalendarReconciliation(live)) {
            is ApiResult.Success -> _state.update {
                it.copy(calendarReviewBusy = false, calendarRecon = res.data, feedbackMessage = feedback ?: it.feedbackMessage)
            }
            else -> calendarReviewFailed(res)
        }
    }

    private fun calendarReviewFailed(res: ApiResult<*>) {
        _state.update {
            it.copy(
                calendarReviewBusy = false,
                authRequired = res is ApiResult.AuthRequired || it.authRequired,
                feedbackMessage = mutationFailureMessage(res)
            )
        }
    }

    fun resolveCalendarDiscrepancy(
        item: CalendarDiscrepancyRecord,
        decision: String,
        note: String,
        applyAction: CalendarApplyAction? = null
    ) = accountScope.launch {
        val current = _state.value
        val snapshot = current.calendarRecon ?: return@launch
        if (current.demoMode) {
            _state.update { state ->
                state.copy(
                    calendarRecon = snapshot.copy(discrepancies = snapshot.discrepancies.map {
                        if (it == item) it.copy(reviewStatus = decision, resolutionNote = note) else it
                    }),
                    feedbackMessage = "Calendar review marked $decision (preview only)"
                )
            }
            return@launch
        }
        if (current.calendarReviewBusy || item.reviewVersion == null || item !in snapshot.discrepancies) return@launch
        _state.update { it.copy(calendarReviewBusy = true) }
        when (val res = OperationsRepository.resolveCalendarDiscrepancy(item, decision, note, snapshot.liveChecked, applyAction)) {
            is ApiResult.Success -> {
                _state.update { state ->
                    state.copy(calendarRecon = snapshot.copy(discrepancies = snapshot.discrepancies.map {
                        if (it == item) it.copy(reviewStatus = decision, resolutionNote = note) else it
                    }))
                }
                refreshCalendarReconciliation(snapshot.liveChecked, "Calendar review marked $decision")
            }
            else -> calendarReviewFailed(res)
        }
    }

    fun loadCompliance(staffId: String? = null) = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = OperationsRepository.fetchComplianceRecords(staffId)
        if (res is ApiResult.Success) _state.update { it.copy(complianceRecords = res.data) }
    }

    fun saveCompliance(staffId: String, kind: String, referenceNumber: String, expiresOn: String?, verified: Boolean? = null) =
        accountScope.launch {
            _state.update { it.copy(loadingModule = true) }
            when (val res = OperationsRepository.saveComplianceRecord(staffId, kind, referenceNumber, expiresOn, verified)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(loadingModule = false, feedbackMessage = "Compliance record saved") }
                    loadCompliance(staffId)
                    loadSubcontractorWorkspace(staffId)
                }
                else -> handleMutationFailure(res)
            }
        }

    fun loadVehicleDocuments(vehicleId: String) = accountScope.launch {
        val res = OperationsRepository.fetchOperationalDocuments("vehicle", vehicleId)
        if (res is ApiResult.Success) _state.update { it.copy(fleetDocuments = res.data) }
    }

    fun addVehicleLog(
        vehicleId: String,
        kind: String,
        occurredOn: String,
        cost: String?,
        odometer: Int?,
        vendor: String,
        notes: String,
        inspectionPassed: Boolean? = null,
        nextDueDate: String? = null
    ) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = PlatformRepository.addVehicleLog(vehicleId, kind, occurredOn, cost, odometer, vendor, notes, inspectionPassed, nextDueDate)) {
            is ApiResult.Success -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Fleet log recorded") }
                loadFleet()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun loadSubcontractorWorkspace(staffId: String? = null) = accountScope.launch {
        val res = OperationsRepository.fetchSubcontractorWorkspace(staffId)
        if (res is ApiResult.Success) _state.update { it.copy(subcontractorWorkspace = res.data) }
    }

    fun respondToAssignmentOffer(jobId: String, decision: String) = accountScope.launch {
        _state.update { it.copy(loadingModule = true) }
        when (val res = JobsApi.respondAssignment(jobId, decision, "")) {
            is com.hfremovalsadelaide.invoices.jobs.JobsResult.Success<*> -> {
                _state.update { it.copy(loadingModule = false, feedbackMessage = "Offer ${decision}ed") }
                loadSubcontractorWorkspace(null)
            }
            is com.hfremovalsadelaide.invoices.jobs.JobsResult.Failure ->
                _state.update { it.copy(loadingModule = false, feedbackMessage = res.message) }
            com.hfremovalsadelaide.invoices.jobs.JobsResult.AuthRequired ->
                _state.update { it.copy(loadingModule = false, authRequired = true) }
        }
    }

    fun matchBankEntryToInvoice(entryId: String, invoiceId: String) = submitBankMatch(entryId, invoiceId, null)

    /** Resends the reviewed match with the staff reason; ignored unless the trimmed reason has 8-500 characters. */
    fun confirmBankMatchSeparatePayment(reason: String) {
        val review = _state.value.bankMatchReview ?: return
        val normalised = IdenticalPayment.normaliseReason(reason) ?: return
        submitBankMatch(review.entryId, review.invoiceId, normalised)
    }

    fun cancelBankMatchReview() {
        _state.update { it.copy(bankMatchReview = null) }
    }

    private fun submitBankMatch(entryId: String, invoiceId: String, identicalPaymentReason: String?) {
        if (_state.value.bankMatchBusy) return
        _state.update { it.copy(bankMatchBusy = true, bankMatchReview = it.bankMatchReview?.copy(error = null)) }
        accountScope.launch {
            val res = OperationsRepository.matchBankEntryToInvoice(entryId, invoiceId, identicalPaymentReason)
            _state.update { it.withBankMatchResult(entryId, invoiceId, res) }
            if (res is ApiResult.Success) {
                loadReconciliation()
                loadAnalytics()
            }
        }
    }

    fun matchBankEntryToStatement(entryId: String, statementId: String, reference: String) = accountScope.launch {
        when (val res = OperationsRepository.matchBankEntryToStatement(entryId, statementId, reference)) {
            is ApiResult.Success -> {
                _state.update { it.copy(feedbackMessage = "Payment statement reconciled") }
                loadReconciliation()
                loadTimesheets()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun ignoreBankEntry(entryId: String) = accountScope.launch {
        when (val res = OperationsRepository.ignoreBankEntry(entryId)) {
            is ApiResult.Success -> {
                _state.update { it.copy(feedbackMessage = "Bank entry ignored") }
                loadReconciliation()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun loadDocuments() = accountScope.launch {
        if (_state.value.demoMode) return@launch
        val res = OperationsRepository.fetchDocuments()
        if (res is ApiResult.Success) _state.update { it.copy(documents = res.data) }
    }

    fun revokePortalLink(tokenId: String) = accountScope.launch {
        if (_state.value.demoMode) return@launch
        when (val res = OperationsRepository.revokePortalLink(tokenId)) {
            is ApiResult.Success -> {
                _state.update { it.copy(feedbackMessage = "Customer portal link revoked") }
                loadCrm()
            }
            else -> handleMutationFailure(res)
        }
    }

    fun flushOfflineQueue(onApplied: () -> Unit = {}) {
        if (_state.value.demoMode) return
        accountScope.launch {
            _state.update { it.copy(syncBusy = true) }
            when (val res = syncQueue.flush()) {
                is ApiResult.Success -> {
                    val s = res.data
                    val msg = buildString {
                        append("Synced ${s.applied} update(s)")
                        if (s.deduped > 0) append(", ${s.deduped} already applied")
                        if (s.conflicts > 0) append(", ${s.conflicts} conflict(s) need review")
                        if (s.rejected > 0) append(", ${s.rejected} rejected")
                    }
                    _state.update { it.copy(syncBusy = false, feedbackMessage = msg) }
                    if (s.applied > 0) onApplied()
                }
                is ApiResult.NetworkError -> {
                    scheduleBackgroundSync()
                    _state.update { it.copy(syncBusy = false, feedbackMessage = "Still offline — queued for automatic retry") }
                }
                ApiResult.AuthRequired -> _state.update { it.copy(syncBusy = false, authRequired = true) }
                is ApiResult.Forbidden -> _state.update { it.copy(syncBusy = false, feedbackMessage = res.message) }
                is ApiResult.ServerError -> _state.update { it.copy(syncBusy = false, feedbackMessage = res.message) }
            }
        }
    }

    fun dismissQueuedOp(idempotencyKey: String) {
        if (_state.value.demoMode) return
        syncQueue.dismiss(idempotencyKey)
    }

    fun consumeFeedback() {
        _state.update { it.copy(feedbackMessage = null) }
    }

    private fun handleMutationFailure(res: ApiResult<*>) {
        val msg = mutationFailureMessage(res)
        _state.update {
            it.copy(
                loadingModule = false,
                authRequired = res is ApiResult.AuthRequired || it.authRequired,
                feedbackMessage = msg
            )
        }
    }

    private fun extractAuthError(res: ApiResult<*>): String = when (res) {
        ApiResult.AuthRequired -> "Invalid credentials. Check and try again."
        is ApiResult.Forbidden -> res.message
        is ApiResult.NetworkError -> res.message
        is ApiResult.ServerError -> res.message
        is ApiResult.Success -> ""
    }

    private fun hydrateWizardFromQuote(quote: QuoteRecord, detail: QuoteDetailPayload?, reason: String): QuoteWizardDraft {
        val cust = _state.value.crm?.customers.orEmpty().firstOrNull { it.id == quote.customerId }
        val d = detail?.draftDetailsJson
        val req = detail?.pricingRequestJson
        val datesArr = d?.optJSONArray("preferredDates")
        val extraDates = if (datesArr != null && datesArr.length() > 1) {
            List(datesArr.length() - 1) { i -> datesArr.optString(i + 1) }.filter { it.isNotBlank() }
        } else {
            emptyList()
        }
        val stopsArr = d?.optJSONArray("stops")
        val stops = if (stopsArr != null) {
            List(stopsArr.length()) { i ->
                val s = stopsArr.getJSONObject(i)
                QuoteWizardStop(
                    kind = s.optString("kind", "stop"),
                    address = s.optString("address", ""),
                    notes = s.optString("notes", "")
                )
            }
        } else {
            emptyList()
        }
        val reqDaysArr = req?.optJSONArray("serviceDays")
        val days = if (reqDaysArr != null && reqDaysArr.length() > 0) {
            List(reqDaysArr.length()) { i ->
                val dayObj = reqDaysArr.getJSONObject(i)
                QuoteServiceDayDraft(
                    date = dayObj.optString("date", quote.preferredDate ?: LocalDate.now().toString()),
                    rateCardId = if (dayObj.isNull("rateCardId")) null else dayObj.optString("rateCardId").takeIf { it.isNotBlank() },
                    rateUnit = dayObj.optString("rateUnit", "half_hour"),
                    truckClass = dayObj.optString("truckClass", quote.truckClass),
                    manualRate = if (dayObj.isNull("manualRate")) "" else dayObj.optString("manualRate", ""),
                    manualRateReason = if (dayObj.isNull("manualRateReason")) "" else dayObj.optString("manualRateReason", ""),
                    movers = dayObj.optInt("movers", quote.movers),
                    estimatedHours = if (dayObj.isNull("estimatedHours")) "3" else dayObj.optString("estimatedHours", "3"),
                    publicHoliday = dayObj.optBoolean("publicHoliday", false),
                    callOut = dayObj.optBoolean("callOut", false),
                    travel = dayObj.optBoolean("travel", false),
                    expanded = i == 0
                )
            }
        } else {
            listOf(
                QuoteServiceDayDraft(
                    date = quote.preferredDate ?: LocalDate.now().toString(),
                    truckClass = quote.truckClass,
                    movers = quote.movers,
                    estimatedHours = quote.estimatedHours ?: "3"
                )
            )
        }
        val reqSvcArr = req?.optJSONArray("services")
        val catalogById = _state.value.serviceCatalogue.associateBy { it.id }
        val selectedSvcs = if (reqSvcArr != null) {
            List(reqSvcArr.length()) { i ->
                val so = reqSvcArr.getJSONObject(i)
                val catId = so.optString("catalogueId")
                val cat = catalogById[catId]
                QuoteSelectedServiceDraft(
                    catalogueId = catId,
                    name = cat?.name ?: "Service",
                    unit = cat?.unit ?: ServiceUnit.PER_ITEM,
                    quantity = so.optString("quantity", "1")
                )
            }
        } else {
            emptyList()
        }
        val disc = req?.optJSONObject("discount")
        return QuoteWizardDraft(
            stepIndex = 0,
            editingQuoteId = quote.id,
            revisionReason = reason,
            customerId = quote.customerId,
            customerKind = cust?.kind ?: "Individual",
            customerName = cust?.name ?: quote.customerName,
            customerEmail = cust?.email.orEmpty(),
            customerPhone = cust?.phone.orEmpty(),
            customerAddress = cust?.address.orEmpty(),
            segment = quote.segment,
            preferredDate = quote.preferredDate ?: datesArr?.optString(0).orEmpty().ifBlank { LocalDate.now().toString() },
            extraDates = extraDates,
            pickup = quote.pickup,
            delivery = quote.delivery,
            stops = stops,
            propertyType = d?.optString("propertyType", "").orEmpty(),
            bedrooms = d?.optString("bedrooms", "").orEmpty(),
            stairsAndLifts = d?.optString("stairsAndLifts", "").orEmpty(),
            parkingAndAccess = d?.optString("parkingAndAccess", "").orEmpty(),
            inventorySummary = d?.optString("inventorySummary", "").orEmpty(),
            heavyItemsSummary = d?.optString("heavyItemsSummary", "").orEmpty(),
            specialInstructions = d?.optString("specialInstructions", "").orEmpty(),
            pricingMode = req?.optString("pricingMode", "hourly_estimate") ?: "hourly_estimate",
            fixedPrice = if (req != null && !req.isNull("fixedPrice")) req.optString("fixedPrice", "") else "",
            serviceDays = days,
            selectedServices = selectedSvcs,
            packingQuantity = if (req != null && !req.isNull("packingQuantity")) req.optString("packingQuantity", "") else "",
            heavyItemCount = if (req != null && !req.isNull("heavyItemCount")) req.optInt("heavyItemCount", 0).toString() else "",
            materialsNotes = d?.optString("materialsNotes", "").orEmpty(),
            discountEnabled = disc != null,
            discountType = disc?.optString("type", "percent") ?: "percent",
            discountValue = disc?.optString("value", "") ?: "",
            discountReason = disc?.optString("reason", "") ?: "",
            depositReceived = if (req != null && !req.isNull("depositReceived")) req.optString("depositReceived", "") else "",
            termsVersionId = quote.termsVersionId,
            notes = quote.notes,
            followUpDate = quote.followUpDate.orEmpty()
        )
    }
}
