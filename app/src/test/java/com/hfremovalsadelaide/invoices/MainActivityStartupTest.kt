package com.hfremovalsadelaide.invoices

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.hfremovalsadelaide.invoices.data.PreviewDemoRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityStartupTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun coldLaunchShowsBrandedSignInAndInteractivePreviewWalksAllModules() {
        // 1. Cold launch immediately renders BrandedSignInScreen (no empty dashboard flash)
        composeRule.onNodeWithTag("sign_in_card").assertIsDisplayed()
        if (!PreviewDemoRepository.isAvailable) {
            composeRule.onNodeWithTag("auth_enter_demo").assertDoesNotExist()
            return
        }
        composeRule.onNodeWithTag("auth_enter_demo").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // 2. Executive Dashboard renders with synthetic QA banner and Financial Hero Card
        composeRule.onNodeWithTag("preview_demo_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("executive_financial_hero").assertIsDisplayed()

        // 3. Jobs & Dispatch tab renders synthetic Adelaide bookings
        composeRule.onNodeWithTag("nav_tab_jobs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("jobs_list").assertIsDisplayed()

        // 4. Invoices tab renders metrics banner & quick create button
        composeRule.onNodeWithTag("nav_tab_invoices").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("invoice_list_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("invoices_metrics_banner").assertIsDisplayed()

        // 5. Customers & Quotes tab renders directory
        composeRule.onNodeWithTag("nav_tab_customers").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customers_screen").assertIsDisplayed()

        // 6. More Hub renders expandable business module groups
        composeRule.onNodeWithTag("nav_tab_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("more_enquiries").assertIsDisplayed()

        // 7. Exit preview via banner button returns cleanly to sign-in screen
        composeRule.onNodeWithTag("exit_demo_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sign_in_card").assertIsDisplayed()
    }
}
