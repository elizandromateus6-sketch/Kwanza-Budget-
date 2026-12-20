package com.example

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.util.CalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SidebarAndToolsRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `sidebar starts hidden opens on avatar tap lists all 8 items and navigates cleanly`() {
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("brand_header_logo").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
        composeRule.waitForIdle()

        // Hidden by default
        composeRule.onNodeWithTag("sidebar_drawer_panel").assertDoesNotExist()

        // Open sidebar by tapping top-left 'K' / avatar button
        composeRule.onNodeWithTag("brand_header_logo").performClick()
        composeRule.waitForIdle()

        // Verify panel and all 8 required items are rendered
        composeRule.onNodeWithTag("sidebar_drawer_panel").assertExists()
        composeRule.onNodeWithTag("sidebar_item_profile").assertExists()
        composeRule.onNodeWithTag("sidebar_item_accounts").assertExists()
        composeRule.onNodeWithTag("sidebar_item_categories").assertExists()
        composeRule.onNodeWithTag("sidebar_item_savings").assertExists()
        composeRule.onNodeWithTag("sidebar_item_goals").assertExists()
        composeRule.onNodeWithTag("sidebar_item_tools").assertExists()
        composeRule.onNodeWithTag("sidebar_item_attachments").assertExists()
        composeRule.onNodeWithTag("sidebar_item_settings").assertExists()

        // Bottom navigation bar remains untouched
        composeRule.onNodeWithTag("nav_dashboard").assertExists()

        // Navigate to Objetivos Financeiros and create a 100.000,00 Kz goal
        composeRule.onNodeWithTag("sidebar_item_goals").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("goals_add_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("goal_title_input").performTextInput("Atingir 100.000,00 Kz")
        composeRule.onNodeWithTag("goal_target_input").performTextInput("100000")
        composeRule.onNodeWithTag("goal_current_input").performClick()
        composeRule.onNodeWithTag("goal_current_input").performTextInput("25000")
        composeRule.onNodeWithTag("goal_save_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(hasText("25%", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate back to Dashboard, open sidebar, test Ferramentas (Calculator + Interest)
        composeRule.onNodeWithTag("goals_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("brand_header_logo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sidebar_item_tools").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calc_key_2").performClick()
        composeRule.onNodeWithTag("calc_key_5").performClick()
        composeRule.onNodeWithTag("calc_key_+").performClick()
        composeRule.onNodeWithTag("calc_key_5").performClick()
        composeRule.onNodeWithTag("calc_key_=").performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodes(hasText("30")).fetchSemanticsNodes().isNotEmpty(),
        )
        composeRule.onNodeWithTag("tools_tab_interest").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("interest_final_amount").assertExists()

        // Navigate back, open sidebar, verify Plano de Poupança, Perfil, and Imagens Anexadas load
        composeRule.onNodeWithTag("tools_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("brand_header_logo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sidebar_item_savings").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("savings_add_fab").assertExists()
        composeRule.onNodeWithTag("savings_back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("brand_header_logo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sidebar_item_attachments").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("attachments_add_fab").assertExists()
        composeRule.onNodeWithTag("attachments_back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("brand_header_logo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sidebar_item_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_save_button").assertExists()
        composeRule.onNodeWithTag("profile_back_button").performClick()
        composeRule.waitForIdle()

        // Close sidebar via scrim tap
        composeRule.onNodeWithTag("brand_header_logo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sidebar_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sidebar_drawer_panel").assertDoesNotExist()
    }

    @Test
    fun `calculator engine handles expressions division by zero and simple compound interest accurately`() {
        assertEquals(30.0, CalculatorEngine.evaluateExpression("25+5")!!, 0.0001)
        assertEquals(42.0, CalculatorEngine.evaluateExpression("2+5×8")!!, 0.0001)
        assertEquals(20.0, CalculatorEngine.evaluateExpression("200×10%")!!, 0.0001)
        assertNull(CalculatorEngine.evaluateExpression("10÷0"))

        val simple = CalculatorEngine.calculateSimpleInterest(
            principalCents = 10_000_000L, // 100.000,00 Kz
            ratePercent = 12.0,
            periods = 12,
            isAnnualRate = true,
            isYearsPeriod = false,
        )
        assertEquals(1_200_000L, simple.interestCents) // 12.000,00 Kz
        assertEquals(11_200_000L, simple.finalAmountCents) // 112.000,00 Kz

        val compound = CalculatorEngine.calculateCompoundInterest(
            principalCents = 10_000_000L,
            monthlyContributionCents = 0L,
            ratePercent = 12.0,
            periods = 1,
            isAnnualRate = true,
            isYearsPeriod = true,
        )
        assertTrue(compound.finalAmountCents >= 11_199_000L && compound.finalAmountCents <= 11_201_000L)
    }
}
