package com.hfremovalsadelaide.invoices

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.hfremovalsadelaide.invoices.data.PreviewDemoRepository
import com.hfremovalsadelaide.invoices.jobs.JobsResult
import com.hfremovalsadelaide.invoices.settings.ThemeMode
import com.hfremovalsadelaide.invoices.ui.PlatformUiState
import com.hfremovalsadelaide.invoices.ui.auth.BrandedSignInScreen
import com.hfremovalsadelaide.invoices.ui.dashboard.DashboardScreen
import com.hfremovalsadelaide.invoices.ui.invoices.CreateInvoiceFormState
import com.hfremovalsadelaide.invoices.ui.invoices.QuickInvoiceForm
import com.hfremovalsadelaide.invoices.ui.theme.HFRemovalsTheme
import com.hfremovalsadelaide.invoices.ui.validation.FormValidators
import java.math.BigDecimal
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class Phase2ErpVerificationTest {

    @Suppress("DEPRECATION")
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun formValidators_validatesEmailPhoneDatesMoneyAndBookingWindows() {
        assertNotNull(FormValidators.validateRequired("   ", "Name"))
        assertNull(FormValidators.validateRequired("Adelaide Hills Move", "Name"))

        assertNull(FormValidators.validateEmail("", required = false))
        assertNotNull(FormValidators.validateEmail("", required = true))
        assertNotNull(FormValidators.validateEmail("bad-email", required = true))
        assertNull(FormValidators.validateEmail("ops@hfremovals.com.au", required = true))

        assertNull(FormValidators.validateAustralianPhone("", required = false))
        assertNotNull(FormValidators.validateAustralianPhone("1234", required = true))
        assertNull(FormValidators.validateAustralianPhone("0412 345 678", required = true))
        assertNull(FormValidators.validateAustralianPhone("+61 8 8123 4567", required = true))

        assertNotNull(FormValidators.validateIsoDate("2026-02-30", required = true))
        assertNotNull(FormValidators.validateIsoDate("12/05/2026", required = true))
        assertNull(FormValidators.validateIsoDate("2026-05-12", required = true))

        assertNotNull(FormValidators.validateMoneyAmount("0", required = true, allowZero = false))
        assertNull(FormValidators.validateMoneyAmount("0", required = true, allowZero = true))
        assertNotNull(FormValidators.validateMoneyAmount("12.345", required = true))
        assertNull(FormValidators.validateMoneyAmount("1,450.50", required = true))
        assertEquals(BigDecimal("48860.00"), FormValidators.parseCurrencyDisplay("$48,860.00"))

        val start = Instant.parse("2026-05-12T08:00:00Z")
        assertNotNull(FormValidators.validateBookingWindow(start, start))
        assertNotNull(FormValidators.validateBookingWindow(start, start.plusSeconds(300)))
        assertNull(FormValidators.validateBookingWindow(start, start.plusSeconds(7200)))
    }

    @Test
    fun formValidators_exactAustralianGstCalculations() {
        assertEquals(BigDecimal("10.00"), FormValidators.gstFromInclusive(BigDecimal("110.00")))
        assertEquals(BigDecimal("100.00"), FormValidators.subtotalFromInclusive(BigDecimal("110.00")))
        assertEquals(BigDecimal("44.55"), FormValidators.gstFromInclusive(BigDecimal("490.00")))
        assertEquals(BigDecimal("445.45"), FormValidators.subtotalFromInclusive(BigDecimal("490.00")))
        assertEquals(BigDecimal("49.00"), FormValidators.gstFromExclusive(BigDecimal("490.00")))
    }

    @Test
    fun signInScreen_darkMode_rendersAccessibleControlsAndValidatesInline() {
        var enteredDemo = false
        var staffLoginCalled = false
        composeRule.setContent {
            HFRemovalsTheme(themeMode = ThemeMode.DARK) {
                BrandedSignInScreen(
                    busy = false,
                    error = null,
                    checkingSession = false,
                    onEnterDemoMode = { enteredDemo = true },
                    onLoginStaff = { _, _ -> staffLoginCalled = true },
                    onLoginAdmin = {},
                    onAcceptInvite = { _, _ -> },
                    onResetPassword = { _, _ -> },
                    onUseLegacyWebLogin = {}
                )
            }
        }

        composeRule.onNodeWithTag("sign_in_brand_header").assertIsDisplayed()
        composeRule.onNodeWithTag("sign_in_card").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_mode_staff").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_mode_admin").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_toggle_password").assertIsDisplayed()

        // Invalid email triggers inline error without calling onLoginStaff
        composeRule.onNodeWithTag("auth_email").performTextInput("not-an-email")
        composeRule.onNodeWithTag("auth_password").performTextInput("secret123")
        composeRule.onNodeWithTag("auth_submit").performScrollTo().performClick()
        assertTrue(!staffLoginCalled)
        composeRule.onNodeWithText("Enter a valid email address (e.g. name@example.com).").assertIsDisplayed()

        // Switch to Owner/Admin mode
        composeRule.onNodeWithTag("auth_mode_admin").performScrollTo().performClick()
        composeRule.onNodeWithTag("auth_admin_password").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Administrator password").assertIsDisplayed()

        // Interactive Preview CTA works
        composeRule.onNodeWithTag("auth_enter_demo").performScrollTo().performClick()
        assertTrue(enteredDemo)
    }

    @Test
    fun signInScreen_lightModeNarrow320dp_rendersCleanly() {
        composeRule.setContent {
            HFRemovalsTheme(themeMode = ThemeMode.LIGHT) {
                Box(modifier = Modifier.width(320.dp).fillMaxHeight()) {
                    BrandedSignInScreen(
                        busy = false,
                        error = "Invalid credentials",
                        checkingSession = false,
                        onEnterDemoMode = {},
                        onLoginStaff = { _, _ -> },
                        onLoginAdmin = {},
                        onAcceptInvite = { _, _ -> },
                        onResetPassword = { _, _ -> },
                        onUseLegacyWebLogin = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("sign_in_brand_header").assertIsDisplayed()
        composeRule.onNodeWithTag("sign_in_card").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_error_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_submit").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithTag("auth_enter_demo").performScrollTo().assertIsEnabled()
    }

    @Test
    fun quickInvoiceForm_narrowScreen320dpDarkMode_rendersCleanly() {
        composeRule.setContent {
            HFRemovalsTheme(themeMode = ThemeMode.DARK) {
                Box(modifier = Modifier.width(320.dp).fillMaxHeight()) {
                    QuickInvoiceForm(
                        formState = CreateInvoiceFormState(
                            customerName = "Glenelg Residence",
                            totalAmount = "660.00",
                            issuedDate = "2026-05-12"
                        ),
                        availableCustomers = emptyList(),
                        onSelectCustomer = {},
                        onCustomerNameChanged = {},
                        onTotalAmountChanged = {},
                        onInvoiceDateChanged = {},
                        onIssueImmediatelyChanged = {},
                        onResetForm = {},
                        onSubmit = {},
                        onOpenFullInvoiceForm = {},
                        onGoToSignIn = {},
                        onNavigateBack = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("quick_invoice_form_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_invoice_customer_name").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quick_invoice_total_amount").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quick_invoice_date").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quick_invoice_submit_btn").performScrollTo().assertIsEnabled()
    }

    @Test
    fun executiveDashboard_demoData_showsAccurateCollectionRateAndOperationsPulse() {
        val demoUser = PreviewDemoRepository.demoUser
        val demoAnalytics = PreviewDemoRepository.buildAnalyticsSnapshot()
        val demoEnquiries = PreviewDemoRepository.buildEnquiriesSnapshot()
        val demoFleet = PreviewDemoRepository.buildFleetSnapshot()
        val demoStaff = PreviewDemoRepository.demoStaff
        val demoCrm = PreviewDemoRepository.buildCrmSnapshot()
        val demoJobs = runBlocking {
            (PreviewDemoRepository.createDemoJobsGateway().snapshot() as? JobsResult.Success)?.value
        }

        var enquiriesClicked = false
        var fleetClicked = false
        composeRule.setContent {
            HFRemovalsTheme(themeMode = ThemeMode.LIGHT) {
                DashboardScreen(
                    platformState = PlatformUiState(
                        user = demoUser,
                        analytics = demoAnalytics,
                        enquiries = demoEnquiries,
                        fleet = demoFleet,
                        staff = demoStaff,
                        crm = demoCrm,
                        demoMode = true
                    ),
                    jobsSnapshot = demoJobs,
                    jobsLoading = false,
                    onRefreshAll = {},
                    onOpenNotifications = {},
                    onOpenSettings = {},
                    onSyncNow = {},
                    onOpenOfflineQueue = {},
                    onOpenJob = {},
                    onNavigateJobsDispatch = {},
                    onNavigateNewInvoice = {},
                    onNavigateQuickInvoice = {},
                    onNavigateAnalytics = {},
                    onNavigateTimesheets = {},
                    onNavigateEnquiries = { enquiriesClicked = true },
                    onNavigateFleet = { fleetClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("executive_financial_hero").assertIsDisplayed()
        // Verifies comma-formatted "48,860.00" vs "41,240.00" computes exact non-zero collection rate (84%)
        composeRule.onNodeWithText("84% collected").assertIsDisplayed()

        composeRule.onNodeWithTag("dashboard_operations_pulse").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_pulse_enquiries").performClick()
        assertTrue(enquiriesClicked)

        composeRule.onNodeWithTag("dashboard_pulse_fleet").performClick()
        assertTrue(fleetClicked)
    }
}
