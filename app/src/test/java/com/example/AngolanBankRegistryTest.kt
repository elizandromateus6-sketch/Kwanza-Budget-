package com.example

import com.example.data.local.entities.AccountEntity
import com.example.domain.model.AccountType
import com.example.domain.model.AngolanBankRegistry
import com.example.domain.service.BackupExportService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AngolanBankRegistryTest {

    @Test
    fun matchBank_recognizesMajorAngolanBanksIgnoringCaseAndAccents() {
        assertEquals("bfa", AngolanBankRegistry.matchBank("BFA")?.id)
        assertEquals("bfa", AngolanBankRegistry.matchBank("banco de fomento angola")?.id)
        assertEquals("atlantico", AngolanBankRegistry.matchBank("atlantico")?.id)
        assertEquals("atlantico", AngolanBankRegistry.matchBank("ATLÂNTICO")?.id)
        assertEquals("atlantico", AngolanBankRegistry.matchBank("Millennium Atlântico")?.id)
        assertEquals("atlantico", AngolanBankRegistry.matchBank("atl")?.id)
        assertEquals("bai", AngolanBankRegistry.matchBank("BAI")?.id)
        assertEquals("bai", AngolanBankRegistry.matchBank("Banco Angolano de Investimentos")?.id)
        assertEquals("bic", AngolanBankRegistry.matchBank("bic")?.id)
        assertEquals("bpc", AngolanBankRegistry.matchBank("Banco de Poupança e Crédito")?.id)
        assertEquals("sol", AngolanBankRegistry.matchBank("Banco Sol")?.id)
        assertEquals("standard_bank", AngolanBankRegistry.matchBank("standard bank")?.id)
        assertEquals("economico", AngolanBankRegistry.matchBank("economico")?.id)
        assertEquals("economico", AngolanBankRegistry.matchBank("Banco Económico")?.id)
        assertEquals("keve", AngolanBankRegistry.matchBank("keve")?.id)
        assertEquals("caixa_angola", AngolanBankRegistry.matchBank("Caixa Angola")?.id)
        assertEquals("bci", AngolanBankRegistry.matchBank("BCI")?.id)
        assertEquals("yetu", AngolanBankRegistry.matchBank("yetu")?.id)
        assertEquals("bni", AngolanBankRegistry.matchBank("BNI")?.id)
        assertEquals("finibanco", AngolanBankRegistry.matchBank("Finibanco")?.id)
        assertEquals("valor", AngolanBankRegistry.matchBank("Valor")?.id)
        assertEquals("vtb", AngolanBankRegistry.matchBank("VTB África")?.id)
        assertEquals("access", AngolanBankRegistry.matchBank("Access Bank")?.id)
        assertEquals("standard_chartered", AngolanBankRegistry.matchBank("Standard Chartered")?.id)
        assertEquals("bank_of_china", AngolanBankRegistry.matchBank("Bank of China")?.id)
        assertEquals("bmf", AngolanBankRegistry.matchBank("BMF")?.id)
        assertEquals("bda", AngolanBankRegistry.matchBank("BDA")?.id)
        assertEquals("bch", AngolanBankRegistry.matchBank("BCH")?.id)
    }

    @Test
    fun matchBank_returnsNullForUnknownOrVeryShortInput() {
        assertNull(AngolanBankRegistry.matchBank(""))
        assertNull(AngolanBankRegistry.matchBank("b"))
        assertNull(AngolanBankRegistry.matchBank("Banco Imaginario XYZ"))
    }

    @Test
    fun officialThemes_haveExpectedColorsAndContrast() {
        val bfa = AngolanBankRegistry.matchBank("BFA")
        assertNotNull(bfa)
        assertEquals("#FF6600", bfa!!.startHex)
        assertEquals("#D94E00", bfa.endHex)

        val atl = AngolanBankRegistry.matchBank("Atlântico")
        assertNotNull(atl)
        assertEquals("#E6007E", atl!!.accentHex)

        val bpc = AngolanBankRegistry.matchBank("BPC")
        assertNotNull(bpc)
        assertEquals("#D4AF37", bpc!!.accentHex)

        val sol = AngolanBankRegistry.matchBank("Banco Sol")
        assertNotNull(sol)
        assertTrue(sol!!.darkText)
    }

    @Test
    fun resolveForAccount_handlesCashAutoMatchAndManualOverride() {
        val cashAccount = AccountEntity(
            id = 1,
            name = "Carteira",
            type = AccountType.CASH.name,
        )
        val cashVisual = AngolanBankRegistry.resolveForAccount(cashAccount)
        assertTrue(cashVisual.isCash)
        assertEquals("wallet", cashVisual.iconKey)
        assertNull(cashVisual.matchedBank)

        val bfaAccount = AccountEntity(
            id = 2,
            name = "Conta Ordenado",
            type = AccountType.BANK.name,
            bankName = "Banco de Fomento Angola",
        )
        val bfaVisual = AngolanBankRegistry.resolveForAccount(bfaAccount)
        assertFalse(bfaVisual.isCash)
        assertEquals("BFA", bfaVisual.badgeTitle)
        assertEquals("bfa", bfaVisual.matchedBank?.id)
        assertEquals(AngolanBankRegistry.parseHexColor("#FF6600", androidx.compose.ui.graphics.Color.Unspecified), bfaVisual.startColor)

        val customOverride = bfaAccount.copy(
            cardTitle = "PESSOAL",
            cardStartHex = "#312E81",
            cardEndHex = "#6D28D9",
            cardTextDark = false,
            isCustomVisual = true,
        )
        val customVisual = AngolanBankRegistry.resolveForAccount(customOverride)
        assertEquals("PESSOAL", customVisual.badgeTitle)
        assertEquals(AngolanBankRegistry.parseHexColor("#312E81", androidx.compose.ui.graphics.Color.Unspecified), customVisual.startColor)
    }

    @Test
    fun hueToHexPair_producesValidHexColors() {
        val (start, end) = AngolanBankRegistry.hueToHexPair(210f)
        assertTrue(start.matches(Regex("^#[0-9A-F]{6}$")))
        assertTrue(end.matches(Regex("^#[0-9A-F]{6}$")))
    }

    @Test
    fun backupExport_roundTripsBankVisualFieldsAndImportsLegacyJson() {
        val original = AccountEntity(
            id = 10,
            name = "Conta Salário",
            type = AccountType.BANK.name,
            initialBalanceCents = 250_000_00L,
            colorIndex = 2,
            iconKey = "account_balance",
            note = "Principal",
            createdAtMillis = 1_700_000_000_000L,
            bankName = "ATLÂNTICO",
            cardTitle = "ATLÂNTICO",
            cardStartHex = "#003B5C",
            cardEndHex = "#007791",
            cardAccentHex = "#E6007E",
            cardTextDark = false,
            isCustomVisual = true,
        )
        val json = BackupExportService.toJsonBackup(
            accounts = listOf(original),
            categories = emptyList(),
            transactions = emptyList(),
        )
        val restored = BackupExportService.parseJsonBackup(json).getOrThrow().accounts.single()
        assertEquals("ATLÂNTICO", restored.bankName)
        assertEquals("ATLÂNTICO", restored.cardTitle)
        assertEquals("#003B5C", restored.cardStartHex)
        assertEquals("#007791", restored.cardEndHex)
        assertEquals("#E6007E", restored.cardAccentHex)
        assertFalse(restored.cardTextDark)
        assertTrue(restored.isCustomVisual)

        val legacyJson = """
            {
              "app": "Kwanza Budget",
              "schemaVersion": 1,
              "accounts": [
                { "id": 1, "name": "BAI Antigo", "type": "BANK", "initialBalanceCents": 10000 }
              ],
              "categories": [],
              "transactions": []
            }
        """.trimIndent()
        val legacyRestored = BackupExportService.parseJsonBackup(legacyJson).getOrThrow().accounts.single()
        assertEquals("", legacyRestored.bankName)
        assertFalse(legacyRestored.isCustomVisual)
        assertEquals("bai", AngolanBankRegistry.resolveForAccount(legacyRestored).matchedBank?.id)
    }
}
