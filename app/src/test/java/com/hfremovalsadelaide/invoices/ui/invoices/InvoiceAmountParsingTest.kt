package com.hfremovalsadelaide.invoices.ui.invoices

import com.hfremovalsadelaide.invoices.R
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InvoiceAmountParsingTest {
    @Test
    fun malformedAmountsAreNotReinterpreted() {
        listOf("1,2,3", "12,34.50", "1,0000", "1e3", "1.005", "-10", "+10", "1\$2", "\$\$12", "1 234").forEach {
            assertNull(it, CreateInvoiceFormState(totalAmount = it).parsedAmount)
        }
    }

    @Test
    fun quickInvoiceDoesNotSubmitReinterpretedInput() {
        val vm = InvoicesViewModel()
        vm.onCustomerNameChanged("QA Customer")
        vm.onIssueDateChanged("2026-12-05")
        listOf("1,2,3", "-10", "1e3", "1.005").forEach { input ->
            vm.onTotalAmountChanged(input)
            vm.submitQuickInvoice()
            val form = vm.uiState.value.form
            assertEquals(input, form.totalAmount)
            assertEquals(R.string.validation_amount_invalid, form.totalAmountError)
            assertEquals(false, form.isSubmitting)
        }
    }

    @Test
    fun validAmountsRemainExact() {
        assertEquals(BigDecimal("1234.50"), CreateInvoiceFormState(totalAmount = " \$1,234.50 ").parsedAmount)
        assertEquals(BigDecimal("1250.50"), CreateInvoiceFormState(totalAmount = "1250.50").parsedAmount)
        assertEquals(BigDecimal("0.00"), CreateInvoiceFormState(totalAmount = "0.00").parsedAmount)
    }
}
