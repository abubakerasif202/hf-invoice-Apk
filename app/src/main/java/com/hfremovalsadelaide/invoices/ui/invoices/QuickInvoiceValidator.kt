package com.hfremovalsadelaide.invoices.ui.invoices

import androidx.annotation.StringRes
import com.hfremovalsadelaide.invoices.R
import com.hfremovalsadelaide.invoices.ui.validation.FormValidators
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Result of validating [QuickInvoiceForm] inputs prior to submission.
 */
data class QuickInvoiceValidationResult(
    @StringRes val customerNameError: Int? = null,
    @StringRes val totalAmountError: Int? = null,
    @StringRes val invoiceDateError: Int? = null,
    val parsedAmount: BigDecimal? = null,
    val parsedDate: LocalDate? = null
) {
    val isValid: Boolean
        get() = customerNameError == null &&
            totalAmountError == null &&
            invoiceDateError == null &&
            parsedAmount != null &&
            parsedDate != null
}

/**
 * Shared validation rules for [QuickInvoiceForm] and [InvoicesViewModel.submitQuickInvoice].
 * Ensures no required field is empty, total amount is a strict positive numeric value
 * (up to 2 decimal places), and invoice date is a valid ISO calendar date (YYYY-MM-DD).
 */
object QuickInvoiceValidator {
    private val STRICT_DECIMAL_PATTERN = Regex("^[0-9]{1,10}(?:\\.[0-9]{1,2})?$")

    @StringRes
    fun validateCustomerName(rawName: String): Int? {
        return if (FormValidators.validateRequired(rawName, "Customer name") != null) {
            R.string.validation_customer_name_required
        } else {
            null
        }
    }

    fun validateAmount(rawAmount: String): Pair<Int?, BigDecimal?> {
        val trimmed = rawAmount.trim()
        if (trimmed.isEmpty()) {
            return R.string.validation_amount_required to null
        }
        if (!STRICT_DECIMAL_PATTERN.matches(trimmed)) {
            return R.string.validation_amount_numeric to null
        }
        val parsed = FormValidators.parseStrictMoney(trimmed)
            ?: return R.string.validation_amount_numeric to null
        if (parsed.signum() <= 0) {
            return R.string.validation_amount_positive to null
        }
        return null to parsed
    }

    fun validateInvoiceDate(rawDate: String): Pair<Int?, LocalDate?> {
        val trimmed = rawDate.trim()
        if (trimmed.isEmpty()) {
            return R.string.validation_invoice_date_required to null
        }
        if (FormValidators.validateIsoDate(trimmed, required = true) != null) {
            return R.string.validation_invoice_date_invalid to null
        }
        val parsed = runCatching { LocalDate.parse(trimmed) }.getOrNull()
            ?: return R.string.validation_invoice_date_invalid to null
        return null to parsed
    }

    fun validate(
        customerName: String,
        totalAmount: String,
        invoiceDate: String
    ): QuickInvoiceValidationResult {
        val nameError = validateCustomerName(customerName)
        val (amountError, parsedAmount) = validateAmount(totalAmount)
        val (dateError, parsedDate) = validateInvoiceDate(invoiceDate)
        return QuickInvoiceValidationResult(
            customerNameError = nameError,
            totalAmountError = amountError,
            invoiceDateError = dateError,
            parsedAmount = parsedAmount,
            parsedDate = parsedDate
        )
    }
}
