package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.local.entities.AccountEntity
import com.example.domain.model.AccountType
import com.example.ui.components.AccountEditorDialog
import com.example.ui.theme.KwanzaBudgetTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountEditorDialogRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun newAccount_hasNoBankTextBlock_andManualPanelStaysCollapsedUntilToggled() {
        composeRule.setContent {
            KwanzaBudgetTheme(darkTheme = true) {
                AccountEditorDialog(
                    editing = null,
                    onSave = {},
                    onDismiss = {},
                )
            }
        }

        // No "Instituição bancária" field/label
        composeRule.onNodeWithText("Instituição bancária").assertDoesNotExist()
        composeRule.onNodeWithTag("account_bank_input").assertDoesNotExist()

        // Manual customization panel MUST NOT appear automatically
        composeRule.onNodeWithTag("manual_customization_panel").assertDoesNotExist()

        // Typing an unrecognized account name MUST NOT auto-open customization
        composeRule.onNodeWithTag("account_name_input").performTextInput("Conta Especial XYZ")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manual_customization_panel").assertDoesNotExist()

        // Tapping the toggle opens it on demand
        composeRule.onNodeWithTag("account_manual_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            runCatching {
                composeRule.onNodeWithTag("manual_customization_panel", useUnmergedTree = true).fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
    }

    @Test
    fun editingExistingCustomAccount_keepsManualPanelCollapsedInitially() {
        val customAccount = AccountEntity(
            id = 42,
            name = "Conta Poupança",
            type = AccountType.BANK.name,
            initialBalanceCents = 150_000_00L,
            bankName = "BFA",
            cardTitle = "POUPANCA",
            cardStartHex = "#312E81",
            cardEndHex = "#6D28D9",
            cardAccentHex = "#C4B5FD",
            cardTextDark = false,
            isCustomVisual = true,
        )

        var savedIsCustom: Boolean? = null
        var savedStartHex: String? = null
        composeRule.setContent {
            KwanzaBudgetTheme(darkTheme = true) {
                AccountEditorDialog(
                    editing = customAccount,
                    onSave = {
                        savedIsCustom = it.isCustomVisual
                        savedStartHex = it.cardStartHex
                    },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Instituição bancária").assertDoesNotExist()
        composeRule.onNodeWithTag("manual_customization_panel").assertDoesNotExist()

        // Saving without touching customization preserves the saved custom visual
        composeRule.onNodeWithTag("save_account_button").performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(true, savedIsCustom)
        org.junit.Assert.assertEquals("#312E81", savedStartHex)
    }
}
