package com.hfremovalsadelaide.invoices.ui.invoices

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.hfremovalsadelaide.invoices.R
import com.hfremovalsadelaide.invoices.ui.theme.HFRemovalsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QuickInvoiceValidationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun validatorRejectsEmptyFieldsAndNonNumericAmounts() {
        val empty = QuickInvoiceValidator.validate(
            customerName = "   ",
            totalAmount = "",
            invoiceDate = ""
        )
        assertFalse(empty.isValid)
        assertEquals(R.string.validation_customer_name_required, empty.customerNameError)
        assertEquals(R.string.validation_amount_required, empty.totalAmountError)
        assertEquals(R.string.validation_invoice_date_required, empty.invoiceDateError)

        listOf("abc", "12abc", "12.3.4", ".", "-50", "1e4", "10.123", "$100").forEach { badAmount ->
            val res = QuickInvoiceValidator.validate("Sarah Mitchell", badAmount, "2026-12-05")
            assertFalse("Expected '$badAmount' to fail validation", res.isValid)
            assertEquals("Expected numeric error for '$badAmount'", R.string.validation_amount_numeric, res.totalAmountError)
        }

        listOf("0", "0.0", "0.00").forEach { zeroAmount ->
            val res = QuickInvoiceValidator.validate("Sarah Mitchell", zeroAmount, "2026-12-05")
            assertFalse("Expected '$zeroAmount' to fail validation", res.isValid)
            assertEquals(R.string.validation_amount_positive, res.totalAmountError)
        }

        listOf("2026-02-30", "05/12/2026", "not-a-date").forEach { badDate ->
            val res = QuickInvoiceValidator.validate("Sarah Mitchell", "450.50", badDate)
            assertFalse("Expected '$badDate' to fail validation", res.isValid)
            assertEquals(R.string.validation_invoice_date_invalid, res.invoiceDateError)
        }
    }

    @Test
    fun validatorAcceptsValidQuickInvoiceInputs() {
        val valid = QuickInvoiceValidator.validate(
            customerName = "Adelaide Property Group",
            totalAmount = "1250.50",
            invoiceDate = "2026-12-05"
        )
        assertTrue(valid.isValid)
        assertNull(valid.customerNameError)
        assertNull(valid.totalAmountError)
        assertNull(valid.invoiceDateError)
        assertEquals(0, valid.parsedAmount!!.compareTo(BigDecimal("1250.50")))
        assertEquals(LocalDate.of(2026, 12, 5), valid.parsedDate)
    }

    @Test
    fun viewModelBlocksInvalidQuickInvoiceSubmission() {
        val viewModel = InvoicesViewModel()
        viewModel.onIssueDateChanged("")

        viewModel.submitQuickInvoice()

        val form = viewModel.uiState.value.form
        assertEquals(R.string.validation_customer_name_required, form.customerNameError)
        assertEquals(R.string.validation_amount_required, form.totalAmountError)
        assertEquals(R.string.validation_invoice_date_required, form.issuedDateError)
        assertFalse(form.isSubmitting)

        viewModel.onCustomerNameChanged("Sarah Mitchell")
        viewModel.onTotalAmountChanged("0")
        viewModel.onIssueDateChanged("2026-13-40")
        viewModel.submitQuickInvoice()

        val second = viewModel.uiState.value.form
        assertNull(second.customerNameError)
        assertEquals(R.string.validation_amount_positive, second.totalAmountError)
        assertEquals(R.string.validation_invoice_date_invalid, second.issuedDateError)
        assertFalse(second.isSubmitting)
    }

    @Test
    fun quickInvoiceFormBlocksSubmissionUntilAllFieldsAreValid() {
        var formState by mutableStateOf(CreateInvoiceFormState(issuedDate = "2026-12-05"))
        var submitCount = 0

        composeRule.setContent {
            HFRemovalsTheme {
                QuickInvoiceForm(
                    formState = formState,
                    onCustomerNameChanged = { formState = formState.copy(customerName = it) },
                    onTotalAmountChanged = { formState = formState.copy(totalAmount = it) },
                    onInvoiceDateChanged = { formState = formState.copy(issuedDate = it) },
                    onSubmit = { submitCount++ }
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Submitting with empty customer name & amount must block submission and display inline errors
        composeRule.onNodeWithTag("quick_invoice_submit_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(0, submitCount)
        composeRule.onNodeWithTag("quick_invoice_validation_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quick_invoice_customer_name").performScrollTo()
        composeRule.onNodeWithTag("quick_invoice_customer_name_error", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("quick_invoice_total_amount").performScrollTo()
        composeRule.onNodeWithTag("quick_invoice_total_amount_error", useUnmergedTree = true).assertIsDisplayed()

        // 2. Entering non-numeric amount and clearing date must continue blocking submission
        composeRule.onNodeWithTag("quick_invoice_customer_name").performScrollTo().performTextInput("Sarah Mitchell")
        composeRule.onNodeWithTag("quick_invoice_total_amount").performScrollTo().performTextInput("abc")
        composeRule.onNodeWithTag("quick_invoice_date").performScrollTo().performTextClearance()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("quick_invoice_submit_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(0, submitCount)
        composeRule.onNodeWithTag("quick_invoice_total_amount").performScrollTo()
        composeRule.onNodeWithTag("quick_invoice_total_amount_error", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("quick_invoice_date").performScrollTo()
        composeRule.onNodeWithTag("quick_invoice_date_error", useUnmergedTree = true).assertIsDisplayed()

        // 3. Providing valid numeric amount and ISO date clears errors and allows submission
        composeRule.onNodeWithTag("quick_invoice_total_amount").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("quick_invoice_total_amount").performTextInput("850.50")
        composeRule.onNodeWithTag("quick_invoice_date").performScrollTo().performTextInput("2026-12-05")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("quick_invoice_submit_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, submitCount)
    }
}
