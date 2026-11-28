package com.hfremovalsadelaide.invoices.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReconciliationSuggestionTest {
    private data class Inv(val number: String, val balance: String)
    private val invoices = listOf(Inv("INV-TEST-1", "1200.00"), Inv("INV-TEST-2", "300.00"))
    private fun suggest(ref: String, amount: String, list: List<Inv> = invoices) =
        suggestInvoiceForBankEntry(ref, amount, list) { it.number to it.balance }

    @Test
    fun `suggests the invoice named in the bank reference over the first covering invoice`() {
        assertEquals("INV-TEST-2", suggest("EFT INV-TEST-2 smith", "300")?.number)
    }

    @Test
    fun `does not treat a longer invoice number as a reference match`() {
        val list = listOf(Inv("INV-1", "1000.00"), Inv("INV-10", "500.00"))
        assertEquals("INV-10", suggest("pay INV-10", "500.00", list)?.number)
    }

    @Test
    fun `falls back to an exact balance match when the reference names no invoice`() {
        assertEquals("INV-TEST-2", suggest("", "300.00")?.number)
    }

    @Test
    fun `suggests nothing rather than an unrelated invoice`() {
        assertNull(suggest("unknown payer", "250.00"))
    }

    @Test
    fun `never suggests an invoice whose balance is below the receipt`() {
        assertNull(suggest("INV-TEST-2", "301.00"))
    }

    @Test
    fun `duplicate exact balances require explicit selection`() {
        assertNull(suggest("", "300", invoices + Inv("INV-TEST-3", "300.0")))
    }

    @Test
    fun `conflicting references and duplicate numbers require explicit selection`() {
        assertNull(suggest("INV-TEST-1 / INV-TEST-2", "300"))
        assertNull(suggest("INV-TEST-2", "300", invoices + Inv("INV-TEST-2", "300")))
    }

    @Test
    fun `unknown or longer hyphenated invoice reference cannot match by amount alone`() {
        assertNull(suggest("INV-TEST-2-OLD", "300"))
        assertNull(suggest("INV-PAID-27", "300"))
    }

    @Test
    fun `a validated reference can suggest a partial receipt, whereas amount alone cannot`() {
        assertEquals("INV-TEST-1", suggest("Invoice INV-TEST-1", "250")?.number)
        assertNull(suggest("No invoice reference", "250"))
    }

    @Test
    fun `compares statement amounts numerically`() {
        assertTrue(amountsEqual("450", "450.00"))
        assertFalse(amountsEqual("450.01", "450.00"))
        assertFalse(amountsEqual("", "0"))
    }
}
