package com.hfremovalsadelaide.invoices.ui.dashboard

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.hfremovalsadelaide.invoices.data.InvoiceStatus
import com.hfremovalsadelaide.invoices.data.InvoiceSummary
import com.hfremovalsadelaide.invoices.data.PreviewDemoRepository
import com.hfremovalsadelaide.invoices.settings.ThemeMode
import com.hfremovalsadelaide.invoices.ui.theme.HFRemovalsTheme
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class FinancialOverviewChartTest {

    @Suppress("DEPRECATION")
    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleInvoices(): List<InvoiceSummary> = listOf(
        InvoiceSummary(
            id = "inv-1",
            number = "INV-2026-001",
            customerName = "Thornton Family",
            customerAddress = "42 Osmond Terrace, Norwood SA 5067",
            servicesDescription = "Residential removal",
            issuedDate = "2026-04-10",
            dueDate = "2026-04-17",
            totalAmount = BigDecimal("2200.00"),
            paidAmount = BigDecimal("2200.00"),
            balanceAmount = BigDecimal("0.00"),
            gstAmount = BigDecimal("200.00"),
            status = InvoiceStatus.PAID
        ),
        InvoiceSummary(
            id = "inv-2",
            number = "INV-2026-002",
            customerName = "Harbourside Studio",
            customerAddress = "118 Jetty Road, Glenelg SA 5045",
            servicesDescription = "Office relocation",
            issuedDate = "2026-05-04",
            dueDate = "2026-05-11",
            totalAmount = BigDecimal("3300.00"),
            paidAmount = BigDecimal("1100.00"),
            balanceAmount = BigDecimal("2200.00"),
            gstAmount = BigDecimal("300.00"),
            status = InvoiceStatus.PARTIALLY_PAID
        ),
        InvoiceSummary(
            id = "inv-3",
            number = "INV-2026-003",
            customerName = "Bayside Medical",
            customerAddress = "245 Seaview Road, Henley Beach SA 5022",
            servicesDescription = "Commercial suite move",
            issuedDate = "2026-05-09",
            dueDate = "2026-05-01",
            totalAmount = BigDecimal("1500.00"),
            paidAmount = BigDecimal("0.00"),
            balanceAmount = BigDecimal("1500.00"),
            gstAmount = BigDecimal("136.36"),
            status = InvoiceStatus.OVERDUE
        ),
        InvoiceSummary(
            id = "inv-void",
            number = "INV-2026-004",
            customerName = "Cancelled Move",
            customerAddress = "10 King William St, Adelaide SA 5000",
            servicesDescription = "Cancelled booking",
            issuedDate = "2026-05-10",
            dueDate = "2026-05-17",
            totalAmount = BigDecimal("999.00"),
            paidAmount = BigDecimal("0.00"),
            balanceAmount = BigDecimal("0.00"),
            gstAmount = BigDecimal("90.82"),
            status = InvoiceStatus.VOID
        )
    )

    @Test
    fun dataBuilder_aggregatesInvoicesAndAnalyticsAccurately() {
        val invoices = sampleInvoices()

        // Fallback monthly series from invoices excludes VOID records
        val monthly = FinancialChartDataBuilder.buildMonthlySeries(emptyList(), invoices)
        assertEquals(2, monthly.size)
        assertEquals("2026-04", monthly[0].monthKey)
        assertEquals("Apr", monthly[0].shortLabel)
        assertEquals(BigDecimal("2200.00"), monthly[0].invoiced)
        assertEquals(100, monthly[0].collectionPercent)

        assertEquals("2026-05", monthly[1].monthKey)
        assertEquals(BigDecimal("4800.00"), monthly[1].invoiced)
        assertEquals(BigDecimal("1100.00"), monthly[1].received)
        assertEquals(BigDecimal("3700.00"), monthly[1].uncollected)

        // Payment status slices exclude VOID and compute exact AUD totals
        val slices = FinancialChartDataBuilder.buildPaymentStatusSlices(invoices, analytics = null)
        assertEquals(3, slices.size)
        assertEquals(InvoiceStatus.PAID, slices[0].filterStatus)
        assertEquals(BigDecimal("2200.00"), slices[0].amount)
        assertEquals(InvoiceStatus.PARTIALLY_PAID, slices[1].filterStatus)
        assertEquals(InvoiceStatus.OVERDUE, slices[2].filterStatus)
        assertEquals(BigDecimal("1500.00"), slices[2].amount)

        // Analytics fallback when invoice list is empty
        val analytics = PreviewDemoRepository.buildAnalyticsSnapshot()
        val fallbackSlices = FinancialChartDataBuilder.buildPaymentStatusSlices(emptyList(), analytics)
        assertTrue(fallbackSlices.any { it.filterStatus == InvoiceStatus.PAID })
        assertTrue(fallbackSlices.any { it.filterStatus == InvoiceStatus.OVERDUE })

        assertEquals("$48.9k", FinancialChartDataBuilder.formatCompactAud(BigDecimal("48860.00")))
        assertEquals("$850", FinancialChartDataBuilder.formatCompactAud(BigDecimal("850.00")))
        assertEquals(50_000.0, FinancialChartDataBuilder.niceAxisMax(48_860.0), 0.01)
    }

    @Test
    fun financialOverviewCard_interactiveMonthlySelectionAndPaymentStatusFilterWork() {
        val analytics = PreviewDemoRepository.buildAnalyticsSnapshot()
        val invoices = sampleInvoices()
        var filteredStatus: InvoiceStatus? = null
        var filterCallbackInvoked = false

        composeRule.setContent {
            HFRemovalsTheme(themeMode = ThemeMode.DARK) {
                FinancialOverviewCard(
                    analytics = analytics,
                    invoices = invoices,
                    onOpenFinanceWithStatus = { status ->
                        filterCallbackInvoked = true
                        filteredStatus = status
                    }
                )
            }
        }

        // Default tab: Monthly Totals with interactive tooltip & canvas
        composeRule.onNodeWithTag("financial_overview_card").assertIsDisplayed()
        composeRule.onNodeWithTag("monthly_chart_tooltip").assertIsDisplayed()
        composeRule.onNodeWithTag("monthly_invoices_canvas").assertIsDisplayed()
        composeRule.onNodeWithText("$48,860.00").assertIsDisplayed()

        // Selecting the first month bar updates tooltip to first month's total ($36,420.00)
        composeRule.onNodeWithTag("monthly_bar_select_0").performClick()
        composeRule.onNodeWithText("$36,420.00").assertIsDisplayed()

        // Switch to Payment Status tab
        composeRule.onNodeWithTag("financial_chart_tab_status").performClick()
        composeRule.onNodeWithTag("payment_status_donut").assertIsDisplayed()
        composeRule.onNodeWithTag("status_slice_paid").assertIsDisplayed()
        composeRule.onNodeWithTag("status_slice_overdue").assertIsDisplayed()

        // Tap Overdue status row -> reveals filter action -> triggers navigation with InvoiceStatus.OVERDUE
        composeRule.onNodeWithTag("status_slice_overdue").performClick()
        composeRule.onNodeWithTag("status_slice_filter_action").assertIsDisplayed().performClick()
        assertTrue(filterCallbackInvoked)
        assertEquals(InvoiceStatus.OVERDUE, filteredStatus)
    }
}
