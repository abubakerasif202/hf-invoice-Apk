package com.hfremovalsadelaide.invoices.ui.invoices

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hfremovalsadelaide.invoices.R
import com.hfremovalsadelaide.invoices.data.CreateInvoiceLineItem
import com.hfremovalsadelaide.invoices.data.CreateInvoiceRequest
import com.hfremovalsadelaide.invoices.data.CustomerSummary
import com.hfremovalsadelaide.invoices.data.IdenticalPayment
import com.hfremovalsadelaide.invoices.data.InvoiceApiRepository
import com.hfremovalsadelaide.invoices.data.InvoiceRepositoryResult
import com.hfremovalsadelaide.invoices.data.InvoiceStatus
import com.hfremovalsadelaide.invoices.data.InvoiceSummary
import com.hfremovalsadelaide.invoices.data.PlatformRepository
import com.hfremovalsadelaide.invoices.data.RateCard
import com.hfremovalsadelaide.invoices.data.WorkspaceCompanyConfig
import com.hfremovalsadelaide.invoices.network.ApiResult
import com.hfremovalsadelaide.invoices.offline.EncryptedStore
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

sealed interface InvoicesLoadState {
    data object Loading : InvoicesLoadState
    data object AuthRequired : InvoicesLoadState
    data class Loaded(
        val invoices: List<InvoiceSummary>,
        val customers: List<CustomerSummary>,
        val config: WorkspaceCompanyConfig
    ) : InvoicesLoadState

    data class Error(
        @StringRes val messageResId: Int,
        val detail: String? = null
    ) : InvoicesLoadState
}

data class CreateInvoiceFormState(
    val selectedCustomerId: String? = null,
    val customerName: String = "",
    val customerAddress: String = "",
    val pickup: String = "",
    val delivery: String = "",
    val servicesPerformed: String = "",
    val totalAmount: String = "",
    val issuedDate: String = defaultDateString(offsetDays = 0),
    val dueDate: String = defaultDateString(offsetDays = 7),
    val issueImmediately: Boolean = false,
    val segment: String = "residential",
    val rateCardId: String? = null,
    val extraItems: List<CreateInvoiceLineItem> = emptyList(),
    @StringRes val customerNameError: Int? = null,
    @StringRes val customerAddressError: Int? = null,
    @StringRes val servicesPerformedError: Int? = null,
    @StringRes val totalAmountError: Int? = null,
    @StringRes val issuedDateError: Int? = null,
    val isSubmitting: Boolean = false,
    val submissionError: String? = null,
    @StringRes val submissionErrorResId: Int? = null
) {
    val parsedAmount: BigDecimal?
        get() = runCatching {
            val cleaned = totalAmount.replace(",", "").replace("$", "").trim()
            if (cleaned.isBlank()) null else BigDecimal(cleaned)
        }.getOrNull()

    companion object {
        fun defaultDateString(offsetDays: Int): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, offsetDays)
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }
    }
}

data class InvoicesUiState(
    val loadState: InvoicesLoadState = InvoicesLoadState.Loading,
    val isRefreshing: Boolean = false,
    val searchQuery: String = "",
    val selectedStatusFilter: InvoiceStatus? = null,
    val form: CreateInvoiceFormState = CreateInvoiceFormState(),
    val rateCards: List<RateCard> = emptyList(),
    val selectedInvoice: InvoiceSummary? = null,
    val actionBusy: Boolean = false,
    val paymentError: String? = null,
    val actionMessage: String? = null,
    val identicalPaymentReview: IdenticalPaymentReview? = null
) {
    val allInvoices: List<InvoiceSummary>
        get() = (loadState as? InvoicesLoadState.Loaded)?.invoices.orEmpty()

    val availableCustomers: List<CustomerSummary>
        get() = (loadState as? InvoicesLoadState.Loaded)?.customers.orEmpty()

    val companyConfig: WorkspaceCompanyConfig
        get() = (loadState as? InvoicesLoadState.Loaded)?.config ?: WorkspaceCompanyConfig()

    val filteredInvoices: List<InvoiceSummary>
        get() {
            val query = searchQuery.trim().lowercase()
            return allInvoices.filter { invoice ->
                val matchesStatus = selectedStatusFilter == null || invoice.status == selectedStatusFilter
                val matchesQuery = query.isBlank() ||
                    invoice.number.lowercase().contains(query) ||
                    invoice.customerName.lowercase().contains(query) ||
                    invoice.servicesDescription.lowercase().contains(query) ||
                    invoice.issuedDate.lowercase().contains(query) ||
                    invoice.status.serverLabel.lowercase().contains(query)
                matchesStatus && matchesQuery
            }
        }

    val paidCount: Int
        get() = allInvoices.count { it.status == InvoiceStatus.PAID }

    val outstandingCount: Int
        get() = allInvoices.count {
            it.status == InvoiceStatus.ISSUED ||
                it.status == InvoiceStatus.PARTIALLY_PAID ||
                it.status == InvoiceStatus.OVERDUE
        }
}

sealed interface InvoicesEvent {
    data class InvoiceSaved(
        val invoiceId: String,
        val wasIssued: Boolean
    ) : InvoicesEvent

    data object RequireSignIn : InvoicesEvent
}

enum class IdenticalPaymentKind { RECORD_PAYMENT, MARK_PAID }

/** The server refused a payment identical to one already recorded; staff must confirm it with a reason. */
data class IdenticalPaymentReview(
    val invoiceId: String,
    val kind: IdenticalPaymentKind,
    val message: String
)

internal data class PaymentIntent(
    val invoiceId: String,
    val amount: String,
    val date: String,
    val reference: String,
    val notes: String
)

internal class PendingPaymentRequests(
    private val store: EncryptedStore? = null,
    private val accountId: () -> String? = { null }
) {
    private val ids = mutableMapOf<String, String>()

    private fun keyFor(payment: PaymentIntent): String {
        val fields = listOf(accountId().orEmpty(), payment.invoiceId, payment.amount, payment.date, payment.reference, payment.notes)
        val canonical = fields.joinToString("") { "${it.length}:$it" }
        val hash = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return "payment_retry_" + hash.joinToString("") { "%02x".format(it) }
    }

    fun idFor(payment: PaymentIntent): String {
        val key = keyFor(payment)
        return ids.getOrPut(key) {
            store?.readText(key) ?: UUID.randomUUID().toString().also { store?.writeText(key, it) }
        }
    }

    fun confirm(payment: PaymentIntent) {
        val key = keyFor(payment)
        ids.remove(key)
        store?.delete(key)
    }

    fun clear() = ids.clear()
}

class InvoicesViewModel internal constructor(
    private val repository: InvoiceApiRepository = InvoiceApiRepository(),
    private val pendingPayments: PendingPaymentRequests = PendingPaymentRequests(),
    private val isDemoMode: () -> Boolean = { false }
) : ViewModel() {

    private val _uiState = MutableStateFlow(InvoicesUiState())
    val uiState: StateFlow<InvoicesUiState> = _uiState.asStateFlow()

    /** The action awaiting staff confirmation of an identical payment; resent unchanged with the reason. */
    private sealed interface ReviewTarget {
        data class Payment(val payment: PaymentIntent) : ReviewTarget
        data class MarkPaid(val invoiceId: String, val date: String, val reference: String) : ReviewTarget
    }

    private var reviewTarget: ReviewTarget? = null

    fun resetAccountState() {
        viewModelScope.coroutineContext.cancelChildren()
        pendingPayments.clear()
        reviewTarget = null
        _uiState.value = InvoicesUiState()
    }

    private val _events = MutableSharedFlow<InvoicesEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<InvoicesEvent> = _events.asSharedFlow()

    fun loadInvoices(isPullRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { state ->
                if (isPullRefresh && state.loadState is InvoicesLoadState.Loaded) {
                    state.copy(isRefreshing = true)
                } else {
                    state.copy(
                        loadState = InvoicesLoadState.Loading,
                        isRefreshing = false
                    )
                }
            }

            when (val result = repository.fetchInvoices()) {
                is InvoiceRepositoryResult.Success -> {
                    _uiState.update { state ->
                        val updatedSelected = state.selectedInvoice?.let { sel ->
                            result.data.invoices.firstOrNull { it.id == sel.id }
                        }
                        state.copy(
                            loadState = InvoicesLoadState.Loaded(
                                invoices = result.data.invoices,
                                customers = result.data.customers,
                                config = result.data.config
                            ),
                            selectedInvoice = updatedSelected,
                            isRefreshing = false
                        )
                    }
                    loadRateCards()
                }

                InvoiceRepositoryResult.AuthRequired -> {
                    _uiState.update {
                        it.copy(
                            loadState = InvoicesLoadState.AuthRequired,
                            isRefreshing = false
                        )
                    }
                }

                InvoiceRepositoryResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            loadState = InvoicesLoadState.Error(R.string.invoices_error_network),
                            isRefreshing = false
                        )
                    }
                }

                is InvoiceRepositoryResult.ServerError -> {
                    _uiState.update {
                        it.copy(
                            loadState = InvoicesLoadState.Error(
                                messageResId = R.string.invoices_error_server,
                                detail = result.message
                            ),
                            isRefreshing = false
                        )
                    }
                }
            }
        }
    }

    fun loadRateCards() {
        if (isDemoMode() && com.hfremovalsadelaide.invoices.data.PreviewDemoRepository.isAvailable) {
            _uiState.update {
                it.copy(rateCards = com.hfremovalsadelaide.invoices.data.PreviewDemoRepository.demoRateCards.filter { rc -> rc.active })
            }
            return
        }
        viewModelScope.launch {
            val res = PlatformRepository.fetchRateCards()
            if (res is ApiResult.Success) {
                _uiState.update { it.copy(rateCards = res.data.filter { rc -> rc.active }) }
            }
        }
    }

    fun selectInvoice(invoice: InvoiceSummary?) {
        if (invoice == null) reviewTarget = null
        _uiState.update {
            if (invoice == null) it.copy(selectedInvoice = null, identicalPaymentReview = null) else it.copy(selectedInvoice = invoice)
        }
    }

    fun consumeActionMessage() {
        _uiState.update { it.copy(actionMessage = null) }
    }

    fun clearPaymentError() {
        _uiState.update { it.copy(paymentError = null) }
    }

    fun recordPayment(invoiceId: String, amount: String, date: String, reference: String, notes: String) {
        val amountText = amount.trim()
        val value = amountText.takeIf { it.matches(Regex("[0-9]{1,14}(?:[.][0-9]{1,2})?")) }?.toBigDecimalOrNull()
        if (value == null || value.signum() <= 0) {
            _uiState.update { it.copy(paymentError = "Enter a positive payment amount with no more than two decimal places.") }
            return
        }

        val payment = PaymentIntent(invoiceId, value.stripTrailingZeros().toPlainString(), date.trim(), reference.trim(), notes.trim())
        submitPayment(payment, identicalPaymentReason = null)
    }

    private fun submitPayment(payment: PaymentIntent, identicalPaymentReason: String?) {
        runInvoiceAction("Payment recorded", paymentDialog = true, reviewTarget = ReviewTarget.Payment(payment)) {
            // The pending ID is reused on the confirmation retry and only released once the server records it.
            val result = repository.recordPayment(
                payment.invoiceId, payment.amount, payment.date, payment.reference, payment.notes,
                pendingPayments.idFor(payment), identicalPaymentReason
            )
            if (result is InvoiceRepositoryResult.Success) pendingPayments.confirm(payment)
            result
        }
    }

    fun markPaid(invoiceId: String, date: String, reference: String) {
        submitMarkPaid(ReviewTarget.MarkPaid(invoiceId, date.trim(), reference.trim()), identicalPaymentReason = null)
    }

    private fun submitMarkPaid(target: ReviewTarget.MarkPaid, identicalPaymentReason: String?) {
        // A failed confirmation is shown inside the review dialog, so it uses the dialog error slot.
        val intent = PaymentIntent(target.invoiceId, "__MARK_PAID__", target.date, target.reference, "")
        runInvoiceAction("Invoice marked Paid", paymentDialog = identicalPaymentReason != null, reviewTarget = target) {
            val result = repository.markPaid(
                target.invoiceId,
                target.date,
                target.reference,
                identicalPaymentReason,
                pendingPayments.idFor(intent)
            )
            if (result is InvoiceRepositoryResult.Success) pendingPayments.confirm(intent)
            result
        }
    }

    /** Resends the reviewed payment with the staff reason; ignored unless the trimmed reason has 8-500 characters. */
    fun confirmIdenticalPayment(reason: String) {
        val normalised = IdenticalPayment.normaliseReason(reason) ?: return
        when (val target = reviewTarget) {
            is ReviewTarget.Payment -> submitPayment(target.payment, normalised)
            is ReviewTarget.MarkPaid -> submitMarkPaid(target, normalised)
            null -> Unit
        }
    }

    fun cancelIdenticalPaymentReview() {
        reviewTarget = null
        _uiState.update { it.copy(identicalPaymentReview = null, paymentError = null) }
    }

    fun voidInvoice(invoiceId: String) {
        runInvoiceAction("Invoice voided") {
            repository.voidInvoice(invoiceId)
        }
    }

    fun duplicateInvoice(invoiceId: String) {
        runInvoiceAction("Invoice duplicated as Draft") {
            repository.duplicateInvoice(invoiceId)
        }
    }

    private fun runInvoiceAction(
        okMsg: String,
        paymentDialog: Boolean = false,
        reviewTarget: ReviewTarget? = null,
        call: suspend () -> InvoiceRepositoryResult<String>
    ) {
        if (_uiState.value.actionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true, paymentError = null) }
            when (val res = call()) {
                is InvoiceRepositoryResult.Success -> {
                    this@InvoicesViewModel.reviewTarget = null
                    _uiState.update {
                        it.copy(actionBusy = false, actionMessage = okMsg, selectedInvoice = null, identicalPaymentReview = null)
                    }
                    loadInvoices(isPullRefresh = true)
                }
                is InvoiceRepositoryResult.ServerError if res.requiresIdenticalPaymentReview && reviewTarget != null -> {
                    this@InvoicesViewModel.reviewTarget = reviewTarget
                    val invoiceId = when (reviewTarget) {
                        is ReviewTarget.Payment -> reviewTarget.payment.invoiceId
                        is ReviewTarget.MarkPaid -> reviewTarget.invoiceId
                    }
                    val kind = if (reviewTarget is ReviewTarget.Payment) IdenticalPaymentKind.RECORD_PAYMENT else IdenticalPaymentKind.MARK_PAID
                    _uiState.update {
                        it.copy(
                            actionBusy = false,
                            paymentError = null,
                            identicalPaymentReview = IdenticalPaymentReview(
                                invoiceId, kind, res.message ?: "A payment with this date, amount and reference is already recorded."
                            )
                        )
                    }
                }
                InvoiceRepositoryResult.AuthRequired -> {
                    _uiState.update { it.copy(actionBusy = false) }
                    _events.tryEmit(InvoicesEvent.RequireSignIn)
                }
                InvoiceRepositoryResult.NetworkError -> {
                    val message = if (paymentDialog) {
                        "Payment confirmation was unavailable. Reconnect and retry the same details."
                    } else {
                        "No connection. Financial actions require live server verification."
                    }
                    setActionError(message, paymentDialog)
                }
                is InvoiceRepositoryResult.ServerError -> {
                    setActionError(res.message ?: "Action failed.", paymentDialog)
                }
            }
        }
    }

    private fun setActionError(message: String, paymentDialog: Boolean) {
        _uiState.update {
            if (paymentDialog) it.copy(actionBusy = false, paymentError = message)
            else it.copy(actionBusy = false, actionMessage = message)
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onStatusFilterSelected(status: InvoiceStatus?) {
        _uiState.update { it.copy(selectedStatusFilter = status) }
    }

    fun onSelectExistingCustomer(customer: CustomerSummary?) {
        _uiState.update { state ->
            if (customer == null) {
                state.copy(
                    form = state.form.copy(
                        selectedCustomerId = null,
                        customerName = "",
                        customerAddress = "",
                        customerNameError = null,
                        customerAddressError = null,
                        submissionError = null,
                        submissionErrorResId = null
                    )
                )
            } else {
                state.copy(
                    form = state.form.copy(
                        selectedCustomerId = customer.id,
                        customerName = customer.name,
                        customerAddress = customer.address,
                        segment = if (customer.kind.equals("Business", ignoreCase = true)) "commercial" else state.form.segment,
                        customerNameError = null,
                        customerAddressError = null,
                        submissionError = null,
                        submissionErrorResId = null
                    )
                )
            }
        }
    }

    fun onSegmentChanged(segment: String) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(segment = segment, rateCardId = null))
        }
    }

    fun onRateCardSelected(rateCard: RateCard?) {
        _uiState.update { state ->
            if (rateCard == null) {
                state.copy(form = state.form.copy(rateCardId = null))
            } else {
                val nextServices = state.form.servicesPerformed.ifBlank {
                    "${rateCard.name} (${rateCard.truckClass}, ${rateCard.movers} movers @ $${rateCard.hourlyRate}/hr)"
                }
                state.copy(
                    form = state.form.copy(
                        rateCardId = rateCard.id,
                        segment = rateCard.segment,
                        servicesPerformed = nextServices,
                        servicesPerformedError = null
                    )
                )
            }
        }
    }

    fun onPickupChanged(value: String) {
        _uiState.update { state -> state.copy(form = state.form.copy(pickup = value)) }
    }

    fun onDeliveryChanged(value: String) {
        _uiState.update { state -> state.copy(form = state.form.copy(delivery = value)) }
    }

    fun addExtraItem(item: CreateInvoiceLineItem) {
        if (item.description.isBlank()) return
        _uiState.update { state ->
            state.copy(form = state.form.copy(extraItems = state.form.extraItems + item))
        }
    }

    fun removeExtraItem(index: Int) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    extraItems = state.form.extraItems.filterIndexed { i, _ -> i != index }
                )
            )
        }
    }

    fun onCustomerNameChanged(value: String) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    selectedCustomerId = null,
                    customerName = value,
                    customerNameError = null,
                    submissionError = null,
                    submissionErrorResId = null
                )
            )
        }
    }

    fun onCustomerAddressChanged(value: String) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    customerAddress = value,
                    customerAddressError = null,
                    submissionError = null,
                    submissionErrorResId = null
                )
            )
        }
    }

    fun onServicesPerformedChanged(value: String) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    servicesPerformed = value,
                    servicesPerformedError = null,
                    submissionError = null,
                    submissionErrorResId = null
                )
            )
        }
    }

    fun onTotalAmountChanged(value: String) {
        val sanitized = value.filter { it.isDigit() || it == '.' }
        val dotCount = sanitized.count { it == '.' }
        val normalized = if (dotCount <= 1) {
            val parts = sanitized.split('.')
            if (parts.size == 2 && parts[1].length > 2) {
                "${parts[0]}.${parts[1].take(2)}"
            } else {
                sanitized
            }
        } else {
            _uiState.value.form.totalAmount
        }

        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    totalAmount = normalized,
                    totalAmountError = null,
                    submissionError = null,
                    submissionErrorResId = null
                )
            )
        }
    }

    fun onIssueDateChanged(isoDate: String) {
        _uiState.update { state ->
            state.copy(
                form = state.form.copy(
                    issuedDate = isoDate,
                    issuedDateError = null,
                    submissionError = null,
                    submissionErrorResId = null
                )
            )
        }
    }

    fun onDueDateChanged(isoDate: String) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(dueDate = isoDate))
        }
    }

    fun onIssueImmediatelyChanged(issueImmediately: Boolean) {
        _uiState.update { state ->
            state.copy(form = state.form.copy(issueImmediately = issueImmediately))
        }
    }

    fun resetForm() {
        _uiState.update { it.copy(form = CreateInvoiceFormState()) }
    }

    fun submitNewInvoice() {
        val currentState = _uiState.value
        val form = currentState.form
        if (form.isSubmitting) return

        val nameError = if (form.customerName.trim().isEmpty()) {
            R.string.validation_customer_name_required
        } else null

        val addressError = if (form.customerAddress.trim().isEmpty()) {
            R.string.validation_customer_address_required
        } else null

        val servicesError = if (form.servicesPerformed.trim().isEmpty()) {
            R.string.validation_services_required
        } else null

        val parsedAmount = form.parsedAmount
        val amountError = if (parsedAmount == null || parsedAmount <= BigDecimal.ZERO) {
            R.string.validation_amount_invalid
        } else null

        if (nameError != null || addressError != null || servicesError != null || amountError != null) {
            _uiState.update { state ->
                state.copy(
                    form = state.form.copy(
                        customerNameError = nameError,
                        customerAddressError = addressError,
                        servicesPerformedError = servicesError,
                        totalAmountError = amountError
                    )
                )
            }
            return
        }

        val amount = parsedAmount ?: return
        val request = CreateInvoiceRequest(
            customerId = form.selectedCustomerId,
            customerName = form.customerName.trim(),
            customerAddress = form.customerAddress.trim(),
            servicesPerformed = form.servicesPerformed.trim(),
            totalAmount = amount,
            issuedDate = form.issuedDate,
            dueDate = form.dueDate,
            issueImmediately = form.issueImmediately,
            segment = form.segment,
            rateCardId = form.rateCardId,
            pickup = form.pickup.trim(),
            delivery = form.delivery.trim(),
            extraItems = form.extraItems
        )

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    form = state.form.copy(
                        isSubmitting = true,
                        submissionError = null,
                        submissionErrorResId = null
                    )
                )
            }

            when (val result = repository.createInvoice(request, currentState.companyConfig)) {
                is InvoiceRepositoryResult.Success -> {
                    _uiState.update { state ->
                        state.copy(form = CreateInvoiceFormState())
                    }
                    loadInvoices(isPullRefresh = false)
                    _events.tryEmit(
                        InvoicesEvent.InvoiceSaved(
                            invoiceId = result.data,
                            wasIssued = request.issueImmediately
                        )
                    )
                }

                InvoiceRepositoryResult.AuthRequired -> {
                    _uiState.update { state ->
                        state.copy(
                            form = state.form.copy(
                                isSubmitting = false,
                                submissionErrorResId = R.string.create_invoice_auth_needed
                            )
                        )
                    }
                    _events.tryEmit(InvoicesEvent.RequireSignIn)
                }

                InvoiceRepositoryResult.NetworkError -> {
                    _uiState.update { state ->
                        state.copy(
                            form = state.form.copy(
                                isSubmitting = false,
                                submissionErrorResId = R.string.invoices_error_network
                            )
                        )
                    }
                }

                is InvoiceRepositoryResult.ServerError -> {
                    _uiState.update { state ->
                        state.copy(
                            form = state.form.copy(
                                isSubmitting = false,
                                submissionError = result.message,
                                submissionErrorResId = if (result.message.isNullOrBlank()) {
                                    R.string.invoices_error_server
                                } else null
                            )
                        )
                    }
                }
            }
        }
    }

    /**
     * Streamlined submission path for QuickInvoiceForm, requiring only customer name,
     * positive AUD total amount, and a valid ISO invoice date (YYYY-MM-DD).
     */
    fun submitQuickInvoice() {
        val currentState = _uiState.value
        val form = currentState.form
        if (form.isSubmitting) return

        val nameError = if (form.customerName.trim().isEmpty()) {
            R.string.validation_customer_name_required
        } else null

        val parsedAmount = form.parsedAmount
        val amountError = if (parsedAmount == null || parsedAmount <= BigDecimal.ZERO) {
            R.string.validation_amount_invalid
        } else null

        val trimmedDate = form.issuedDate.trim()
        val parsedDate = runCatching { java.time.LocalDate.parse(trimmedDate) }.getOrNull()
        val dateError = if (parsedDate == null) {
            R.string.validation_invoice_date_invalid
        } else null

        if (nameError != null || amountError != null || dateError != null) {
            _uiState.update { state ->
                state.copy(
                    form = state.form.copy(
                        customerNameError = nameError,
                        totalAmountError = amountError,
                        issuedDateError = dateError
                    )
                )
            }
            return
        }

        val amount = parsedAmount ?: return
        val dueIso = parsedDate!!.plusDays(7).toString()
        val request = CreateInvoiceRequest(
            customerId = form.selectedCustomerId,
            customerName = form.customerName.trim(),
            customerAddress = form.customerAddress.trim().ifBlank { "Adelaide SA" },
            servicesPerformed = form.servicesPerformed.trim().ifBlank { "Removalist services — Quick Invoice" },
            totalAmount = amount,
            issuedDate = trimmedDate,
            dueDate = dueIso,
            issueImmediately = form.issueImmediately,
            segment = form.segment,
            rateCardId = form.rateCardId,
            pickup = form.pickup.trim(),
            delivery = form.delivery.trim(),
            extraItems = form.extraItems
        )

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    form = state.form.copy(
                        isSubmitting = true,
                        submissionError = null,
                        submissionErrorResId = null
                    )
                )
            }

            when (val result = repository.createInvoice(request, currentState.companyConfig)) {
                is InvoiceRepositoryResult.Success -> {
                    _uiState.update { state ->
                        state.copy(form = CreateInvoiceFormState())
                    }
                    loadInvoices(isPullRefresh = false)
                    _events.tryEmit(
                        InvoicesEvent.InvoiceSaved(
                            invoiceId = result.data,
                            wasIssued = request.issueImmediately
                        )
                    )
                }

                InvoiceRepositoryResult.AuthRequired -> {
                    _uiState.update { state ->
                        state.copy(
                            form = state.form.copy(
                                isSubmitting = false,
                                submissionErrorResId = R.string.create_invoice_auth_needed
                            )
                        )
                    }
                    _events.tryEmit(InvoicesEvent.RequireSignIn)
                }

                InvoiceRepositoryResult.NetworkError -> {
                    _uiState.update { state ->
                        state.copy(
                            form = state.form.copy(
                                isSubmitting = false,
                                submissionErrorResId = R.string.invoices_error_network
                            )
                        )
                    }
                }

                is InvoiceRepositoryResult.ServerError -> {
                    _uiState.update { state ->
                        state.copy(
                            form = state.form.copy(
                                isSubmitting = false,
                                submissionError = result.message,
                                submissionErrorResId = if (result.message.isNullOrBlank()) {
                                    R.string.invoices_error_server
                                } else null
                            )
                        )
                    }
                }
            }
        }
    }
}
