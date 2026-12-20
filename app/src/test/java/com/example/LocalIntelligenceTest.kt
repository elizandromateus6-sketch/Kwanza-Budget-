package com.example

import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.AttachmentEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.FinancialGoalEntity
import com.example.data.local.entities.SavingsPlanEntity
import com.example.data.local.entities.TransactionEntity
import com.example.domain.ai.FinancialAiContextBuilder
import com.example.domain.ai.FinancialHealthAnalyzer
import com.example.domain.ai.InsightCategory
import com.example.domain.ai.LocalInsightsEngine
import com.example.domain.model.TransactionType
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalIntelligenceTest {

    private val now = DateUtils.normalizeToNoon(System.currentTimeMillis())

    private val accounts = listOf(
        AccountEntity(id = 1L, name = "Banco BAI", type = "BANK", initialBalanceCents = 200_000_00L),
        AccountEntity(id = 2L, name = "Dinheiro", type = "CASH", initialBalanceCents = 50_000_00L),
    )

    private val categories = listOf(
        CategoryEntity(id = 10L, name = "Salário", type = "INCOME"),
        CategoryEntity(id = 20L, name = "Alimentação", type = "EXPENSE"),
        CategoryEntity(id = 21L, name = "Transporte", type = "EXPENSE"),
    )

    private val transactions = listOf(
        TransactionEntity(
            id = 1L, type = TransactionType.INCOME.name, amountCents = 300_000_00L,
            description = "Salário Mensal", categoryId = 10L, accountId = 1L,
            dateMillis = now, clientRequestId = "t-1",
        ),
        TransactionEntity(
            id = 2L, type = TransactionType.EXPENSE.name, amountCents = 60_000_00L,
            description = "Supermercado Candando", categoryId = 20L, accountId = 1L,
            dateMillis = now, clientRequestId = "t-2",
        ),
        TransactionEntity(
            id = 3L, type = TransactionType.EXPENSE.name, amountCents = 15_000_00L,
            description = "Unitel Net Casa", categoryId = 21L, accountId = 2L,
            dateMillis = now, clientRequestId = "t-3",
        ),
        TransactionEntity(
            id = 4L, type = TransactionType.EXPENSE.name, amountCents = 15_000_00L,
            description = "Unitel Net Casa", categoryId = 21L, accountId = 2L,
            dateMillis = now - 30L * 86_400_000L, clientRequestId = "t-4",
        ),
    )

    private val savingsPlans = listOf(
        SavingsPlanEntity(id = 1L, name = "Reserva Emergência", allocationPercent = 60f, allocatedCents = 120_000_00L),
        SavingsPlanEntity(id = 2L, name = "Investimentos", allocationPercent = 40f, allocatedCents = 80_000_00L),
    )

    private val goals = listOf(
        FinancialGoalEntity(
            id = 1L, title = "Fundo de emergência",
            targetCents = 100_000_00L, currentCents = 80_000_00L,
            deadlineMillis = now + 60L * 86_400_000L,
        ),
    )

    private val attachments = listOf(
        AttachmentEntity(id = 1L, title = "Talão Candando", filePath = "/tmp/fake.jpg", transactionId = 2L),
    )

    @Test
    fun `health analyzer calculates score, pillars, recurring hints, and alerts accurately`() {
        val report = FinancialHealthAnalyzer.analyze(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            savingsPlans = savingsPlans,
            financialGoals = goals,
            attachments = attachments,
            nowMillis = now,
        )

        assertTrue(report.hasData)
        assertTrue("Expected score in 1..100, got ${report.score}", report.score in 1..100)
        assertEquals(5, report.pillars.size)
        assertEquals(1, report.recurringHints.size)
        assertEquals("Unitel Net Casa", report.recurringHints.first().description)
        assertEquals(1, report.expensesWithAttachmentCount)
        assertTrue(report.alerts.any { it.id == "near_goal" })
        assertTrue(report.alerts.any { it.id == "great_savings" })
    }

    @Test
    fun `local insights engine handles accent-insensitive category, account, goals, 50-30-20, and keyword search`() {
        val engine = LocalInsightsEngine()

        // Specific category without accent
        val catResp = engine.analyze(
            "quanto gastei em alimentacao?", accounts, categories, transactions, now, savingsPlans, goals, attachments,
        )
        assertTrue(catResp.title.contains("Alimentação"))
        assertTrue(catResp.answer.contains("60.000,00 Kz"))

        // Specific account
        val accResp = engine.analyze(
            "quanto tenho no banco bai?", accounts, categories, transactions, now, savingsPlans, goals, attachments,
        )
        assertTrue(accResp.title.contains("Banco BAI"))

        // Goals
        val goalResp = engine.analyze(
            "como estao os meus objetivos?", accounts, categories, transactions, now, savingsPlans, goals, attachments,
        )
        assertEquals(InsightCategory.GOALS, goalResp.category)
        assertTrue(goalResp.bullets.any { it.contains("Fundo de emergência") })

        // 50/30/20
        val budgetResp = engine.analyze(
            "distribuir orcamento 50/30/20", accounts, categories, transactions, now, savingsPlans, goals, attachments,
        )
        assertTrue(budgetResp.answer.contains("300.000,00 Kz"))
        assertTrue(budgetResp.bullets.any { it.contains("150.000,00 Kz") })

        // Keyword search in transaction descriptions
        val searchResp = engine.analyze(
            "quanto paguei na unitel?", accounts, categories, transactions, now, savingsPlans, goals, attachments,
        )
        assertTrue(searchResp.answer.contains("30.000,00 Kz"))
        assertTrue(searchResp.title.contains("Pesquisa inteligente"))

        // Savings plan
        val planResp = engine.analyze(
            "como esta o meu plano de poupanca?", accounts, categories, transactions, now, savingsPlans, goals, attachments,
        )
        assertTrue(planResp.answer.contains("200.000,00 Kz"))
    }

    @Test
    fun `context builder includes enriched sections`() {
        val json = FinancialAiContextBuilder.buildStructuredContext(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            nowMillis = now,
            savingsPlans = savingsPlans,
            financialGoals = goals,
            attachments = attachments,
        )
        assertTrue(json.contains("healthScore"))
        assertTrue(json.contains("monthlyEvolution6M"))
        assertTrue(json.contains("savingsPlans"))
        assertTrue(json.contains("financialGoals"))
        assertTrue(json.contains("recurringExpenses"))
        assertTrue(json.contains("recentTransactions"))
    }
}
