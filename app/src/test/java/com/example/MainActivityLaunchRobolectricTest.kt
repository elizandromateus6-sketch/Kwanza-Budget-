package com.example

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.TransactionEntity
import com.example.domain.ai.DefaultAiSuggestions
import com.example.domain.ai.FinancialAiContextBuilder
import com.example.domain.ai.LocalInsightsEngine
import com.example.domain.model.TransactionType
import com.example.domain.service.BackupExportService
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityLaunchRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app launches cleanly and renders all primary screens with live transactions without crashing`() {
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("nav_dashboard").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
        composeRule.waitForIdle()

        // Verify updated brand logo, horizontal account carousel (without 'Saldo Total' card), dots, and FAB are present on Dashboard
        composeRule.onNodeWithTag("brand_header_logo").assertExists()
        composeRule.onNodeWithTag("wallet_carousel_pager").assertExists()
        composeRule.onNodeWithTag("hero_total_title", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Saldo Total").assertDoesNotExist()
        composeRule.onNodeWithTag("wallet_carousel_dots").assertExists()
        composeRule.onNodeWithTag("dashboard_green_fab").assertExists()

        // 1. Create an Income transaction using the lime FAB (also open date picker dialog to verify it renders safely)
        composeRule.onNodeWithTag("dashboard_green_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("type_income").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tx_date_picker_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Confirmar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tx_amount_input").performScrollTo().performTextInput("150000")
        composeRule.onNodeWithTag("tx_description_input").performScrollTo().performTextInput("Salario Mensal")
        composeRule.onNodeWithTag("save_transaction_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 2. Create an Expense transaction
        composeRule.onNodeWithTag("fab_add_transaction").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("type_expense").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tx_amount_input").performScrollTo().performTextInput("25000")
        composeRule.onNodeWithTag("tx_description_input").performScrollTo().performTextInput("Supermercado")
        composeRule.onNodeWithTag("save_transaction_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 3. Create an Internal Transfer
        composeRule.onNodeWithTag("fab_add_transaction").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("type_transfer").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tx_amount_input").performScrollTo().performTextInput("10000")
        composeRule.onNodeWithTag("tx_description_input").performScrollTo().performTextInput("Reforco Banco")
        composeRule.onNodeWithTag("save_transaction_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 4. Exercise Reports screen with live data & all period tabs
        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_period_day").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_period_week").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_period_month").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report_period_year").performClick()
        composeRule.waitForIdle()

        // 5. Exercise History screen with live data & search
        composeRule.onNodeWithTag("nav_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_search_input").performTextInput("Super")
        composeRule.waitForIdle()

        // 6. Exercise Settings screen & Theme switch
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_light").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_dark").performClick()
        composeRule.waitForIdle()

        // 7. Navigate to Categories screen from Settings
        composeRule.onNodeWithTag("settings_categories_row").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        // 8. Return to Dashboard, assert exact real balance (150k - 25k = 125k, transfer neutral)
        composeRule.onNodeWithTag("nav_dashboard").performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasText("125.000,00 Kz", substring = true),
            ).fetchSemanticsNodes().isNotEmpty(),
        )

        // 9. Open Accounts screen from 'Gerir contas' button
        composeRule.onNodeWithTag("bento_accounts_card").performScrollTo()
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodes(hasTestTag("accounts_transfer_button")).fetchSemanticsNodes().isNotEmpty())
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        // 10. Open AI screen from Settings and verify real answer (25.000,00 Kz expense)
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_ai_row").performScrollTo()
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_question_input").performTextInput("Quanto gastei este mes?")
        composeRule.onNodeWithTag("ai_send_button").performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodes(
                androidx.compose.ui.test.hasText("25.000,00 Kz", substring = true),
            ).fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun `backup json roundtrip csv export and local insights engine succeed`() {
        val now = DateUtils.normalizeToNoon(System.currentTimeMillis())
        val accounts = listOf(
            AccountEntity(id = 1, name = "Dinheiro", type = "CASH", initialBalanceCents = 10_000L),
            AccountEntity(id = 2, name = "Banco", type = "BANK", initialBalanceCents = 50_000L),
        )
        val categories = listOf(
            CategoryEntity(id = 10, name = "Salário", type = "INCOME"),
            CategoryEntity(id = 20, name = "Alimentação", type = "EXPENSE"),
        )
        val transactions = listOf(
            TransactionEntity(
                id = 1, type = TransactionType.INCOME.name, amountCents = 100_000L,
                description = "Salário", categoryId = 10, accountId = 2,
                dateMillis = now, clientRequestId = "req-1",
            ),
            TransactionEntity(
                id = 2, type = TransactionType.EXPENSE.name, amountCents = 30_000L,
                description = "Mercado", categoryId = 20, accountId = 1,
                dateMillis = now, clientRequestId = "req-2",
            ),
        )

        val json = BackupExportService.toJsonBackup(accounts, categories, transactions)
        val restored = BackupExportService.parseJsonBackup(json).getOrThrow()
        assertEquals(2, restored.accounts.size)
        assertEquals(2, restored.categories.size)
        assertEquals(2, restored.transactions.size)

        val csv = BackupExportService.toCsvExport(accounts, categories, transactions)
        assertTrue(csv.contains("Mercado"))
        assertTrue(csv.contains("Salário"))

        val contextJson = FinancialAiContextBuilder.buildStructuredContext(accounts, categories, transactions, now)
        assertTrue(contextJson.contains("AOA"))

        val engine = LocalInsightsEngine()
        DefaultAiSuggestions.questions.forEach { q ->
            val resp = engine.analyze(q.question, accounts, categories, transactions, now)
            assertTrue("Expected non-blank answer for ${q.question}", resp.answer.isNotBlank())
        }
    }
}
