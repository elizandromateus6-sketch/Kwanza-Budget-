package com.example

import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.TransactionEntity
import com.example.domain.model.TransactionType
import com.example.domain.service.FinancialCalculator
import com.example.domain.service.PinSecurityService
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialCalculatorTest {

    private val cashAccount = AccountEntity(id = 1L, name = "Dinheiro físico", type = "CASH", initialBalanceCents = 100_000L)
    private val bankAccount = AccountEntity(id = 2L, name = "Banco", type = "BANK", initialBalanceCents = 500_000L)
    private val walletAccount = AccountEntity(id = 3L, name = "Carteira digital", type = "DIGITAL_WALLET", initialBalanceCents = 0L)

    private val salaryCat = CategoryEntity(id = 10L, name = "Salário", type = "INCOME")
    private val foodCat = CategoryEntity(id = 20L, name = "Alimentação", type = "EXPENSE")
    private val transportCat = CategoryEntity(id = 21L, name = "Transporte", type = "EXPENSE")

    private val now = DateUtils.normalizeToNoon(System.currentTimeMillis())

    @Test
    fun `income and expense totals exclude internal transfers`() {
        val txs = listOf(
            TransactionEntity(
                id = 1, type = TransactionType.INCOME.name, amountCents = 15_000_000L,
                description = "Salário", categoryId = 10L, accountId = 2L,
                dateMillis = now, clientRequestId = "r1",
            ),
            TransactionEntity(
                id = 2, type = TransactionType.EXPENSE.name, amountCents = 3_500_000L,
                description = "Mercado", categoryId = 20L, accountId = 2L,
                dateMillis = now, clientRequestId = "r2",
            ),
            TransactionEntity(
                id = 3, type = TransactionType.EXPENSE.name, amountCents = 1_500_000L,
                description = "Táxi", categoryId = 21L, accountId = 1L,
                dateMillis = now, clientRequestId = "r3",
            ),
            TransactionEntity(
                id = 4, type = TransactionType.TRANSFER.name, amountCents = 2_000_000L,
                description = "Reforço carteira", categoryId = null, accountId = 2L,
                destinationAccountId = 3L, dateMillis = now, clientRequestId = "r4",
            ),
        )

        assertEquals(15_000_000L, FinancialCalculator.calculateIncome(txs))
        assertEquals(5_000_000L, FinancialCalculator.calculateExpenses(txs))
        assertEquals(2_000_000L, FinancialCalculator.calculateTransferVolume(txs))
    }

    @Test
    fun `total balance stays invariant on internal transfer and updates each account`() {
        val accounts = listOf(cashAccount, bankAccount, walletAccount)
        val initialTotal = FinancialCalculator.calculateTotalBalance(accounts, emptyList())
        assertEquals(600_000L, initialTotal)

        val txs = listOf(
            TransactionEntity(
                id = 1, type = TransactionType.TRANSFER.name, amountCents = 250_000L,
                description = "Transferência interna", categoryId = null, accountId = 2L,
                destinationAccountId = 3L, dateMillis = now, clientRequestId = "tr1",
            ),
        )

        val afterTotal = FinancialCalculator.calculateTotalBalance(accounts, txs)
        assertEquals(initialTotal, afterTotal)

        val perAccount = FinancialCalculator.calculateAccountBalances(accounts, txs).associateBy { it.account.id }
        assertEquals(100_000L, perAccount[1L]?.balanceCents)
        assertEquals(250_000L, perAccount[2L]?.balanceCents)
        assertEquals(250_000L, perAccount[3L]?.balanceCents)
    }

    @Test
    fun `account balances accurately reflect income expenses and transfers combined`() {
        val accounts = listOf(cashAccount, bankAccount)
        val txs = listOf(
            TransactionEntity(
                id = 1, type = TransactionType.INCOME.name, amountCents = 1_000_000L,
                description = "Freela", categoryId = 10L, accountId = 2L,
                dateMillis = now, clientRequestId = "a1",
            ),
            TransactionEntity(
                id = 2, type = TransactionType.TRANSFER.name, amountCents = 300_000L,
                description = "Levantamento", categoryId = null, accountId = 2L,
                destinationAccountId = 1L, dateMillis = now, clientRequestId = "a2",
            ),
            TransactionEntity(
                id = 3, type = TransactionType.EXPENSE.name, amountCents = 150_000L,
                description = "Almoço", categoryId = 20L, accountId = 1L,
                dateMillis = now, clientRequestId = "a3",
            ),
        )

        val balances = FinancialCalculator.calculateAccountBalances(accounts, txs).associateBy { it.account.id }
        // Cash: 100k + 300k - 150k = 250k
        assertEquals(250_000L, balances[1L]?.balanceCents)
        // Bank: 500k + 1000k - 300k = 1200k
        assertEquals(1_200_000L, balances[2L]?.balanceCents)
        // Total: 1450k = initial 600k + 1000k income - 150k expense
        assertEquals(1_450_000L, FinancialCalculator.calculateTotalBalance(accounts, txs))
    }

    @Test
    fun `category breakdown sums to 100 percent and excludes transfers`() {
        val txs = listOf(
            TransactionEntity(
                id = 1, type = TransactionType.EXPENSE.name, amountCents = 75_000L,
                description = "Supermercado", categoryId = 20L, accountId = 1L,
                dateMillis = now, clientRequestId = "b1",
            ),
            TransactionEntity(
                id = 2, type = TransactionType.EXPENSE.name, amountCents = 25_000L,
                description = "Autocarro", categoryId = 21L, accountId = 1L,
                dateMillis = now, clientRequestId = "b2",
            ),
            TransactionEntity(
                id = 3, type = TransactionType.TRANSFER.name, amountCents = 500_000L,
                description = "Interna", categoryId = null, accountId = 2L,
                destinationAccountId = 1L, dateMillis = now, clientRequestId = "b3",
            ),
        )
        val breakdown = FinancialCalculator.buildCategoryBreakdown(
            txs,
            listOf(salaryCat, foodCat, transportCat),
            TransactionType.EXPENSE,
        )
        assertEquals(2, breakdown.size)
        assertEquals("Alimentação", breakdown[0].categoryName)
        assertEquals(75f, breakdown[0].percentage, 0.01f)
        assertEquals("Transporte", breakdown[1].categoryName)
        assertEquals(25f, breakdown[1].percentage, 0.01f)
    }

    @Test
    fun `currency parser handles angolan and decimal inputs cleanly`() {
        assertEquals(125_000_50L, CurrencyFormatter.parseToCents("125.000,50"))
        assertEquals(12_500_00L, CurrencyFormatter.parseToCents("12 500 Kz"))
        assertEquals(500_25L, CurrencyFormatter.parseToCents("500,25"))
        assertEquals(1_000_00L, CurrencyFormatter.parseToCents("1000"))
        assertNull(CurrencyFormatter.parseToCents("-500"))
        assertNull(CurrencyFormatter.parseToCents("abc"))
        assertNotNull(CurrencyFormatter.format(125_000_00L))
    }

    @Test
    fun `pin hashing verifies correct pin and rejects wrong pin`() {
        val salt = PinSecurityService.generateSalt()
        val hash = PinSecurityService.hashPin("4829", salt)
        assertTrue(PinSecurityService.verifyPin("4829", hash, salt))
        assertFalse(PinSecurityService.verifyPin("0000", hash, salt))
    }
}
