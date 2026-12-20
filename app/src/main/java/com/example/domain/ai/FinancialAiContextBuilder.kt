package com.example.domain.ai

import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.AttachmentEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.FinancialGoalEntity
import com.example.data.local.entities.SavingsPlanEntity
import com.example.data.local.entities.TransactionEntity
import com.example.util.DateUtils
import org.json.JSONArray
import org.json.JSONObject

/**
 * Serializes ONLY real local financial summaries into a compact structured JSON payload
 * covering balances, 6-month trend, categories, goals, savings plans, recurring items,
 * and recent transactions so analysis stays strictly grounded in recorded data.
 */
object FinancialAiContextBuilder {
    fun buildStructuredContext(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        savingsPlans: List<SavingsPlanEntity> = emptyList(),
        financialGoals: List<FinancialGoalEntity> = emptyList(),
        attachments: List<AttachmentEntity> = emptyList(),
    ): String {
        val report = FinancialHealthAnalyzer.analyze(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            savingsPlans = savingsPlans,
            financialGoals = financialGoals,
            attachments = attachments,
            nowMillis = nowMillis,
        )
        val dashboard = report.dashboardMetrics
        val catMap = categories.associateBy { it.id }
        val accMap = accounts.associateBy { it.id }

        val root = JSONObject().apply {
            put("currency", "AOA")
            put("referencePeriod", report.referencePeriod)
            put("daysElapsedInMonth", report.daysElapsedInMonth)
            put("daysRemainingInMonth", report.daysRemainingInMonth)
            put("healthScore", report.score)
            put("healthGrade", report.gradeLabel)
            put("totalBalanceCents", dashboard.totalBalanceCents)
            put("currentMonthIncomeCents", dashboard.currentMonthIncomeCents)
            put("currentMonthExpenseCents", dashboard.currentMonthExpenseCents)
            put("currentMonthNetCents", dashboard.currentMonthNetCents)
            put("previousMonthIncomeCents", dashboard.previousMonthIncomeCents)
            put("previousMonthExpenseCents", dashboard.previousMonthExpenseCents)
            put("dailyAverageExpenseCents", report.dailyAverageExpenseCents)
            put("projectedMonthExpenseCents", report.projectedMonthExpenseCents)
            put("projectedMonthNetCents", report.projectedMonthNetCents)
            report.savingsRatePercent?.let { put("savingsRatePercent", it) }
            dashboard.expenseChangePercent?.let { put("expenseChangePercent", it) }
            put("totalTransactionCount", transactions.size)
            put("attachmentCount", attachments.size)

            put(
                "accounts",
                JSONArray().apply {
                    report.accountBalances.forEach { item ->
                        put(
                            JSONObject().apply {
                                put("name", item.account.name)
                                put("type", item.account.type)
                                put("balanceCents", item.balanceCents)
                                put("transactionCount", item.transactionCount)
                            },
                        )
                    }
                },
            )

            put(
                "expenseCategoriesCurrentMonth",
                JSONArray().apply {
                    dashboard.expenseDistribution.forEach { cat ->
                        put(
                            JSONObject().apply {
                                put("category", cat.categoryName)
                                put("amountCents", cat.amountCents)
                                put("percentage", cat.percentage.toDouble())
                                put("count", cat.count)
                            },
                        )
                    }
                },
            )

            put(
                "incomeCategoriesCurrentMonth",
                JSONArray().apply {
                    report.incomeBreakdown.forEach { cat ->
                        put(
                            JSONObject().apply {
                                put("category", cat.categoryName)
                                put("amountCents", cat.amountCents)
                                put("percentage", cat.percentage.toDouble())
                                put("count", cat.count)
                            },
                        )
                    }
                },
            )

            put(
                "monthlyEvolution6M",
                JSONArray().apply {
                    dashboard.evolution.forEach { pt ->
                        put(
                            JSONObject().apply {
                                put("label", pt.label)
                                put("incomeCents", pt.incomeCents)
                                put("expenseCents", pt.expenseCents)
                                put("netCents", pt.netCents)
                            },
                        )
                    }
                },
            )

            if (savingsPlans.isNotEmpty()) {
                put(
                    "savingsPlans",
                    JSONArray().apply {
                        savingsPlans.forEach { plan ->
                            put(
                                JSONObject().apply {
                                    put("name", plan.name)
                                    put("allocationPercent", plan.allocationPercent.toDouble())
                                    put("allocatedCents", plan.allocatedCents)
                                },
                            )
                        }
                    },
                )
            }

            if (financialGoals.isNotEmpty()) {
                put(
                    "financialGoals",
                    JSONArray().apply {
                        financialGoals.forEach { goal ->
                            val pct = if (goal.targetCents > 0L) {
                                (goal.currentCents.toDouble() / goal.targetCents.toDouble()) * 100.0
                            } else 0.0
                            put(
                                JSONObject().apply {
                                    put("title", goal.title)
                                    put("targetCents", goal.targetCents)
                                    put("currentCents", goal.currentCents)
                                    put("progressPercent", pct)
                                    goal.deadlineMillis?.let { put("deadline", DateUtils.formatDate(it)) }
                                },
                            )
                        }
                    },
                )
            }

            if (report.recurringHints.isNotEmpty()) {
                put(
                    "recurringExpenses",
                    JSONArray().apply {
                        report.recurringHints.forEach { hint ->
                            put(
                                JSONObject().apply {
                                    put("description", hint.description)
                                    put("count", hint.count)
                                    put("averageCents", hint.averageCents)
                                },
                            )
                        }
                    },
                )
            }

            put(
                "recentTransactions",
                JSONArray().apply {
                    transactions
                        .sortedByDescending { it.dateMillis }
                        .take(20)
                        .forEach { tx ->
                            put(
                                JSONObject().apply {
                                    put("date", DateUtils.formatDate(tx.dateMillis))
                                    put("type", tx.type)
                                    put("description", tx.description)
                                    put("amountCents", tx.amountCents)
                                    put("account", accMap[tx.accountId]?.name ?: "—")
                                    tx.categoryId?.let { catMap[it]?.name }?.let { put("category", it) }
                                },
                            )
                        }
                },
            )
        }

        return root.toString(2)
    }
}
