package com.hfremovalsadelaide.invoices.data

import com.hfremovalsadelaide.invoices.network.ApiClient
import com.hfremovalsadelaide.invoices.network.ApiResult
import com.hfremovalsadelaide.invoices.offline.CipherBox
import com.hfremovalsadelaide.invoices.offline.EncryptedStore
import com.hfremovalsadelaide.invoices.ui.BankMatchReview
import com.hfremovalsadelaide.invoices.ui.PlatformUiState
import com.hfremovalsadelaide.invoices.ui.withBankMatchResult
import com.hfremovalsadelaide.invoices.ui.invoices.IdenticalPaymentKind
import com.hfremovalsadelaide.invoices.ui.invoices.InvoicesViewModel
import com.hfremovalsadelaide.invoices.ui.invoices.PaymentIntent
import com.hfremovalsadelaide.invoices.ui.invoices.PendingPaymentRequests
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Identical-payment review (HTTP 409 `identical_payment_review_required`) on manual payment, Mark Paid and bank match. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IdenticalPaymentReviewTest {

    private val dispatcher = StandardTestDispatcher()
    private val reviewMessage = "A payment with this date, amount and reference is already recorded."
    private val identical409 = InvoiceRepositoryResult.ServerError(reviewMessage, "identical_payment_review_required")

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private data class PaymentCall(val invoiceId: String, val amount: String, val requestId: String, val reason: String?)
    private data class MarkPaidCall(val invoiceId: String, val date: String, val reference: String, val reason: String?, val requestId: String? = null)

    private class FakeRepository(
        val paymentResults: ArrayDeque<InvoiceRepositoryResult<String>> = ArrayDeque(),
        val markPaidResults: ArrayDeque<InvoiceRepositoryResult<String>> = ArrayDeque()
    ) : InvoiceApiRepository() {
        val payments = mutableListOf<PaymentCall>()
        val markPaidCalls = mutableListOf<MarkPaidCall>()

        override suspend fun fetchInvoices(): InvoiceRepositoryResult<InvoicesSnapshot> = InvoiceRepositoryResult.NetworkError

        override suspend fun recordPayment(
            invoiceId: String, amount: String, date: String, reference: String, notes: String,
            requestId: String, identicalPaymentReason: String?
        ): InvoiceRepositoryResult<String> {
            payments += PaymentCall(invoiceId, amount, requestId, identicalPaymentReason)
            return paymentResults.removeFirst()
        }

        override suspend fun markPaid(
            invoiceId: String, date: String, reference: String, identicalPaymentReason: String?, requestId: String?
        ): InvoiceRepositoryResult<String> {
            markPaidCalls += MarkPaidCall(invoiceId, date, reference, identicalPaymentReason, requestId)
            return markPaidResults.removeFirst()
        }
    }

    private fun store() = EncryptedStore(RuntimeEnvironment.getApplication(), object : CipherBox {
        override fun encrypt(plainText: String): ByteArray = plainText.toByteArray()
        override fun decrypt(cipherBlob: ByteArray): String = String(cipherBlob)
    }).apply { clearAll() }

    @Test
    fun `payload builders put identicalPaymentReason at the top level and keep requestId`() {
        val payment = InvoiceApiRepository.buildRecordPaymentPayload(
            "inv-test", "25", "2026-11-28", "TEST-EFT", "", "req-1", identicalPaymentReason = "  second equal instalment  "
        )
        assertEquals("req-1", payment.getString("requestId"))
        assertEquals("second equal instalment", payment.getString("identicalPaymentReason"))
        assertFalse(payment.getJSONObject("data").has("identicalPaymentReason"))
        assertFalse(
            InvoiceApiRepository.buildRecordPaymentPayload("inv-test", "25", "2026-11-28", "TEST-EFT", "", "req-1")
                .has("identicalPaymentReason")
        )

        val paid = InvoiceApiRepository.buildMarkPaidPayload("inv-test", "2026-11-28", "TEST-EFT", "second equal instalment", "req-paid-1")
        assertEquals("paid", paid.getString("action"))
        assertEquals("inv-test", paid.getString("id"))
        assertEquals("req-paid-1", paid.getString("requestId"))
        assertEquals("second equal instalment", paid.getString("identicalPaymentReason"))
        assertFalse(paid.getJSONObject("data").has("identicalPaymentReason"))
        assertFalse(InvoiceApiRepository.buildMarkPaidPayload("inv-test", "2026-11-28", "").has("identicalPaymentReason"))

        val match = OperationsRepository.buildMatchInvoicePayload("entry-test", "inv-test", "second equal instalment")
        assertEquals("match_invoice", match.getString("action"))
        assertEquals("entry-test", match.getString("entryId"))
        assertEquals("inv-test", match.getString("invoiceId"))
        assertEquals("second equal instalment", match.getString("identicalPaymentReason"))
        assertFalse(OperationsRepository.buildMatchInvoicePayload("entry-test", "inv-test").has("identicalPaymentReason"))
    }

    @Test
    fun `server error body keeps the machine-readable code`() {
        val parsed = ApiClient.parseErrorBody("""{"error":"$reviewMessage","code":"identical_payment_review_required"}""")
        assertEquals(reviewMessage, parsed?.message)
        assertEquals("identical_payment_review_required", parsed?.code)
        assertNull(ApiClient.parseErrorBody("""{"error":"Plain failure"}""")?.code)
        assertNull(ApiClient.parseErrorBody("not json"))
        // Existing callers keep compiling: the code is optional.
        assertNull(InvoiceRepositoryResult.ServerError("x").code)
        assertNull(ApiResult.ServerError(500, "x").errorCode)
        assertTrue(ApiResult.ServerError(409, reviewMessage, "identical_payment_review_required").requiresIdenticalPaymentReview())
        assertFalse(ApiResult.ServerError(409, reviewMessage).requiresIdenticalPaymentReview())
    }

    @Test
    fun `409 opens the review, keeps the pending request ID, and confirm resends it with the reason`() = runTest(dispatcher) {
        val store = store()
        val repo = FakeRepository(paymentResults = ArrayDeque(listOf(identical409, InvoiceRepositoryResult.Success("inv-test"))))
        val vm = InvoicesViewModel(repo, PendingPaymentRequests(store) { "synthetic-user" })

        vm.recordPayment("inv-test", "25.00", "2026-11-28", "TEST-EFT", "")
        advanceUntilIdle()

        val review = vm.uiState.value.identicalPaymentReview
        assertNotNull(review)
        assertEquals(IdenticalPaymentKind.RECORD_PAYMENT, review!!.kind)
        assertEquals("inv-test", review.invoiceId)
        assertEquals(reviewMessage, review.message)
        assertNull(vm.uiState.value.paymentError)
        assertFalse(vm.uiState.value.actionBusy)
        val firstId = repo.payments.single().requestId
        assertNull(repo.payments.single().reason)
        // The pending ID is neither confirmed nor rotated: a fresh instance over the same store returns it.
        val intent = PaymentIntent("inv-test", "25", "2026-11-28", "TEST-EFT", "")
        assertEquals(firstId, PendingPaymentRequests(store) { "synthetic-user" }.idFor(intent))

        vm.confirmIdenticalPayment("short")
        advanceUntilIdle()
        assertEquals(1, repo.payments.size)

        vm.confirmIdenticalPayment("  two equal instalments, one reference  ")
        advanceUntilIdle()
        assertEquals(2, repo.payments.size)
        assertEquals(firstId, repo.payments[1].requestId)
        assertEquals("two equal instalments, one reference", repo.payments[1].reason)
        assertNull(vm.uiState.value.identicalPaymentReview)
        assertEquals("Payment recorded", vm.uiState.value.actionMessage)
        assertNotEquals(firstId, PendingPaymentRequests(store) { "synthetic-user" }.idFor(intent))
    }

    @Test
    fun `cancel closes the review without sending and a plain server error shows no review`() = runTest(dispatcher) {
        val repo = FakeRepository(
            paymentResults = ArrayDeque(listOf(identical409, InvoiceRepositoryResult.ServerError("Enter a valid payment date.")))
        )
        val vm = InvoicesViewModel(repo, PendingPaymentRequests())
        vm.recordPayment("inv-test", "25", "2026-11-28", "TEST-EFT", "")
        advanceUntilIdle()
        vm.cancelIdenticalPaymentReview()
        assertNull(vm.uiState.value.identicalPaymentReview)
        vm.confirmIdenticalPayment("a reason long enough")
        advanceUntilIdle()
        assertEquals(1, repo.payments.size)

        vm.recordPayment("inv-test", "25", "2026-11-28", "TEST-EFT", "")
        advanceUntilIdle()
        assertNull(vm.uiState.value.identicalPaymentReview)
        assertEquals("Enter a valid payment date.", vm.uiState.value.paymentError)
    }

    @Test
    fun `Mark Paid 409 opens the review and confirm resends with the reason and same requestId`() = runTest(dispatcher) {
        val repo = FakeRepository(markPaidResults = ArrayDeque(listOf(identical409, InvoiceRepositoryResult.Success("inv-test"))))
        val vm = InvoicesViewModel(repo, PendingPaymentRequests())
        vm.markPaid("inv-test", "2026-11-28", "")
        advanceUntilIdle()
        val review = vm.uiState.value.identicalPaymentReview
        assertEquals(IdenticalPaymentKind.MARK_PAID, review?.kind)
        assertEquals(reviewMessage, review?.message)
        val firstReqId = repo.markPaidCalls.single().requestId
        assertNotNull(firstReqId)

        vm.confirmIdenticalPayment("balance paid twice by mistake? no, separate receipt")
        advanceUntilIdle()
        assertEquals(
            MarkPaidCall("inv-test", "2026-11-28", "", "balance paid twice by mistake? no, separate receipt", firstReqId),
            repo.markPaidCalls[1]
        )
        assertNull(vm.uiState.value.identicalPaymentReview)
        assertEquals("Invoice marked Paid", vm.uiState.value.actionMessage)
    }

    @Test
    fun `bank match 409 maps to the review state and success clears it`() {
        val conflict = ApiResult.ServerError(409, reviewMessage, "identical_payment_review_required")
        val reviewing = PlatformUiState(checkingSession = false).withBankMatchResult("entry-test", "inv-test", conflict)
        assertEquals(BankMatchReview("entry-test", "inv-test", reviewMessage), reviewing.bankMatchReview)
        assertNull(reviewing.feedbackMessage)

        val failedConfirm = reviewing.withBankMatchResult("entry-test", "inv-test", ApiResult.NetworkError())
        assertEquals("No connection. Check your internet and try again.", failedConfirm.bankMatchReview?.error)

        val done = failedConfirm.withBankMatchResult("entry-test", "inv-test", ApiResult.Success(true))
        assertNull(done.bankMatchReview)
        assertEquals("Invoice payment reconciled", done.feedbackMessage)

        val plain = PlatformUiState(checkingSession = false)
            .withBankMatchResult("entry-test", "inv-test", ApiResult.ServerError(409, "Entry already matched."))
        assertNull(plain.bankMatchReview)
        assertEquals("Entry already matched.", plain.feedbackMessage)
    }

    @Test
    fun `reason must be 8 to 500 characters after trimming`() {
        assertNull(IdenticalPayment.normaliseReason("  1234567 "))
        assertEquals("12345678", IdenticalPayment.normaliseReason(" 12345678 "))
        assertEquals(500, IdenticalPayment.normaliseReason("x".repeat(600))?.length)
    }
}
