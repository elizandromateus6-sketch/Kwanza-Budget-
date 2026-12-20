package com.example.domain.ai

import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.AttachmentEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.FinancialGoalEntity
import com.example.data.local.entities.SavingsPlanEntity
import com.example.data.local.entities.TransactionEntity
import com.example.domain.model.AccountWithBalance
import com.example.domain.model.CategoryBreakdownItem
import com.example.domain.model.DashboardMetrics
import com.example.domain.model.TransactionType
import com.example.domain.service.FinancialCalculator
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

enum class AlertSeverity { CRITICAL, WARNING, POSITIVE, INFO }

data class SmartAlert(
    val id: String,
    val title: String,
    val message: String,
    val severity: AlertSeverity,
    val followUpQuestion: String,
)

data class HealthPillar(
    val id: String,
    val label: String,
    val score: Int,
    val maxScore: Int,
    val detail: String,
)

data class RecurringHint(
    val description: String,
    val count: Int,
    val averageCents: Long,
    val totalCents: Long,
)

data class CategoryDelta(
    val categoryName: String,
    val currentCents: Long,
    val previousCents: Long,
    val diffCents: Long,
    val changePercent: Double?,
)

data class FinancialHealthReport(
    val score: Int,
    val gradeLabel: String,
    val summary: String,
    val hasData: Boolean,
    val referencePeriod: String,
    val daysElapsedInMonth: Int,
    val daysInMonth: Int,
    val daysRemainingInMonth: Int,
    val dailyAverageExpenseCents: Long,
    val dailyAverageIncomeCents: Long,
    val projectedMonthExpenseCents: Long,
    val projectedMonthNetCents: Long,
    val savingsRatePercent: Double?,
    val runwayMonths: Double?,
    val dashboardMetrics: DashboardMetrics,
    val accountBalances: List<AccountWithBalance>,
    val incomeBreakdown: List<CategoryBreakdownItem>,
    val categoryDeltas: List<CategoryDelta>,
    val biggestExpense: TransactionEntity?,
    val biggestIncome: TransactionEntity?,
    val recurringHints: List<RecurringHint>,
    val alerts: List<SmartAlert>,
    val pillars: List<HealthPillar>,
    val totalSavingsAllocatedCents: Long,
    val totalSavingsPercent: Float,
    val goalsTotalTargetCents: Long,
    val goalsTotalCurrentCents: Long,
    val completedGoalsCount: Int,
    val expensesWithAttachmentCount: Int,
    val totalExpenseCount: Int,
)

/**
 * Pure deterministic analyzer that computes a financial health score (0-100),
 * spending pace projections, recurring expense detection, category spikes,
 * goal/savings diagnostics, and actionable recommendations strictly from real local data.
 */
object FinancialHealthAnalyzer {

    fun analyze(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        savingsPlans: List<SavingsPlanEntity> = emptyList(),
        financialGoals: List<FinancialGoalEntity> = emptyList(),
        attachments: List<AttachmentEntity> = emptyList(),
        nowMillis: Long = System.currentTimeMillis(),
    ): FinancialHealthReport {
        val dashboard = FinancialCalculator.buildDashboardMetrics(accounts, categories, transactions, nowMillis)
        val accountBalances = FinancialCalculator.calculateAccountBalances(accounts, transactions)
        val (year, month) = DateUtils.yearMonthOf(nowMillis)
        val (prevYear, prevMonth) = DateUtils.previousMonth(year, month)
        val periodLabel = DateUtils.formatMonthYear(year, month)

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)
        val daysElapsed = cal.get(Calendar.DAY_OF_MONTH).coerceIn(1, daysInMonth)
        val daysRemaining = (daysInMonth - daysElapsed).coerceAtLeast(0)

        val curStart = DateUtils.startOfMonth(year, month)
        val curEnd = DateUtils.endOfMonth(year, month)
        val prevStart = DateUtils.startOfMonth(prevYear, prevMonth)
        val prevEnd = DateUtils.endOfMonth(prevYear, prevMonth)

        val curSlice = transactions.filter { it.dateMillis in curStart..curEnd }
        val prevSlice = transactions.filter { it.dateMillis in prevStart..prevEnd }

        val curExpenses = curSlice.filter { TransactionType.fromRaw(it.type) == TransactionType.EXPENSE }
        val curIncomes = curSlice.filter { TransactionType.fromRaw(it.type) == TransactionType.INCOME }
        val allExpenses = transactions.filter { TransactionType.fromRaw(it.type) == TransactionType.EXPENSE }

        val incomeBreakdown = FinancialCalculator.buildCategoryBreakdown(curSlice, categories, TransactionType.INCOME)
        val prevExpenseBreakdown = FinancialCalculator.buildCategoryBreakdown(prevSlice, categories, TransactionType.EXPENSE)

        val dailyAvgExp = dashboard.currentMonthExpenseCents / daysElapsed
        val dailyAvgInc = dashboard.currentMonthIncomeCents / daysElapsed
        val projectedExp = if (daysElapsed >= daysInMonth) {
            dashboard.currentMonthExpenseCents
        } else {
            ((dashboard.currentMonthExpenseCents.toDouble() / daysElapsed) * daysInMonth).roundToInt().toLong()
        }
        val projectedNet = dashboard.currentMonthIncomeCents - projectedExp

        val savingsRate: Double? = if (dashboard.currentMonthIncomeCents > 0L) {
            (dashboard.currentMonthNetCents.toDouble() / dashboard.currentMonthIncomeCents.toDouble()) * 100.0
        } else {
            null
        }

        val monthlyBurnBase = when {
            dashboard.currentMonthExpenseCents > 0L && daysElapsed >= 10 -> projectedExp
            dashboard.previousMonthExpenseCents > 0L -> dashboard.previousMonthExpenseCents
            dashboard.currentMonthExpenseCents > 0L -> dashboard.currentMonthExpenseCents
            else -> 0L
        }
        val runwayMonths: Double? = if (monthlyBurnBase > 0L && dashboard.totalBalanceCents > 0L) {
            dashboard.totalBalanceCents.toDouble() / monthlyBurnBase.toDouble()
        } else {
            null
        }

        val categoryDeltas = buildCategoryDeltas(dashboard.expenseDistribution, prevExpenseBreakdown)
        val recurringHints = detectRecurringExpenses(allExpenses)

        val biggestExpense = curExpenses.maxByOrNull { it.amountCents }
            ?: allExpenses.maxByOrNull { it.amountCents }
        val biggestIncome = curIncomes.maxByOrNull { it.amountCents }
            ?: transactions.filter { TransactionType.fromRaw(it.type) == TransactionType.INCOME }.maxByOrNull { it.amountCents }

        val totalSavingsAllocated = savingsPlans.sumOf { it.allocatedCents }
        val totalSavingsPct = savingsPlans.sumOf { it.allocationPercent.toDouble() }.toFloat()

        val goalsTarget = financialGoals.sumOf { it.targetCents }
        val goalsCurrent = financialGoals.sumOf { it.currentCents }
        val completedGoals = financialGoals.count { it.currentCents >= it.targetCents && it.targetCents > 0L }

        val linkedTxIds = attachments.mapNotNull { it.transactionId }.toSet()
        val expWithAtt = allExpenses.count { it.id in linkedTxIds }

        val hasData = transactions.isNotEmpty() || savingsPlans.isNotEmpty() || financialGoals.isNotEmpty()

        // --- Pillar Scoring (0..100) ---
        val savingsScore: Int
        val savingsDetail: String
        when {
            savingsRate == null && dashboard.currentMonthExpenseCents == 0L -> {
                savingsScore = 10
                savingsDetail = "Registe receitas e despesas"
            }
            savingsRate == null -> {
                savingsScore = 0
                savingsDetail = "Sem receitas em $periodLabel"
            }
            savingsRate >= 20.0 -> {
                savingsScore = 30
                savingsDetail = "Excelente (${fmtPct(savingsRate)})"
            }
            savingsRate >= 10.0 -> {
                savingsScore = 22
                savingsDetail = "Boa margem (${fmtPct(savingsRate)})"
            }
            savingsRate >= 0.0 -> {
                savingsScore = 12
                savingsDetail = "Margem curta (${fmtPct(savingsRate)})"
            }
            else -> {
                savingsScore = 0
                savingsDetail = "Défice (${fmtPct(savingsRate)})"
            }
        }

        val controlScore: Int
        val controlDetail: String
        val expDelta = dashboard.expenseChangePercent
        when {
            dashboard.currentMonthExpenseCents == 0L && dashboard.previousMonthExpenseCents == 0L -> {
                controlScore = 12
                controlDetail = "Sem histórico comparável"
            }
            dashboard.previousMonthExpenseCents == 0L -> {
                val ratio = if (dashboard.currentMonthIncomeCents > 0L) {
                    projectedExp.toDouble() / dashboard.currentMonthIncomeCents.toDouble()
                } else 1.5
                when {
                    ratio <= 0.7 -> { controlScore = 23; controlDetail = "Ritmo controlado" }
                    ratio <= 0.95 -> { controlScore = 16; controlDetail = "Dentro do rendimento" }
                    else -> { controlScore = 7; controlDetail = "Ritmo acima das receitas" }
                }
            }
            expDelta != null && expDelta <= -5.0 -> {
                controlScore = 25
                controlDetail = "Redução de ${fmtPct(abs(expDelta))}"
            }
            expDelta != null && expDelta <= 10.0 -> {
                controlScore = 19
                controlDetail = "Estável (${signedPct(expDelta)})"
            }
            expDelta != null && expDelta <= 25.0 -> {
                controlScore = 10
                controlDetail = "Subiu ${fmtPct(expDelta)}"
            }
            else -> {
                controlScore = 4
                controlDetail = "Subida forte (${signedPct(expDelta ?: 0.0)})"
            }
        }

        val liquidityScore: Int
        val liquidityDetail: String
        when {
            dashboard.totalBalanceCents < 0L -> {
                liquidityScore = 0
                liquidityDetail = "Saldo total negativo"
            }
            runwayMonths != null && runwayMonths >= 3.0 -> {
                liquidityScore = 20
                liquidityDetail = "${fmtOne(runwayMonths)} meses de reserva"
            }
            runwayMonths != null && runwayMonths >= 1.0 -> {
                liquidityScore = 14
                liquidityDetail = "${fmtOne(runwayMonths)} mês(es) de cobertura"
            }
            dashboard.totalBalanceCents > 0L -> {
                liquidityScore = 9
                liquidityDetail = "Saldo positivo, reforce reserva"
            }
            else -> {
                liquidityScore = 4
                liquidityDetail = "Sem reserva líquida"
            }
        }

        val planningScore: Int
        val planningDetail: String
        val goalPct = if (goalsTarget > 0L) (goalsCurrent.toDouble() / goalsTarget.toDouble()) * 100.0 else 0.0
        when {
            financialGoals.isNotEmpty() && savingsPlans.isNotEmpty() -> {
                planningScore = if (goalPct >= 50.0) 15 else 12
                planningDetail = "${financialGoals.size} meta(s), ${savingsPlans.size} reserva(s)"
            }
            financialGoals.isNotEmpty() || savingsPlans.isNotEmpty() -> {
                planningScore = 9
                planningDetail = if (financialGoals.isNotEmpty()) "${financialGoals.size} meta(s) ativa(s)" else "${savingsPlans.size} reserva(s) definida(s)"
            }
            else -> {
                planningScore = 3
                planningDetail = "Crie metas ou reservas"
            }
        }

        val uncategorizedExpenses = allExpenses.count { it.categoryId == null }
        val categorizedRatio = if (allExpenses.isNotEmpty()) {
            (allExpenses.size - uncategorizedExpenses).toDouble() / allExpenses.size.toDouble()
        } else 0.5
        val attachmentBonus = if (expWithAtt > 0) 3 else 0
        val orgScore = ((categorizedRatio * 7.0).roundToInt() + attachmentBonus).coerceIn(0, 10)
        val orgDetail = if (allExpenses.isEmpty()) "Sem despesas para auditar"
        else "${(categorizedRatio * 100).roundToInt()}% categorizadas • $expWithAtt fatura(s)"

        val pillars = listOf(
            HealthPillar("savings", "Taxa de poupança", savingsScore, 30, savingsDetail),
            HealthPillar("control", "Controlo de gastos", controlScore, 25, controlDetail),
            HealthPillar("liquidity", "Liquidez & reserva", liquidityScore, 20, liquidityDetail),
            HealthPillar("planning", "Metas & reservas", planningScore, 15, planningDetail),
            HealthPillar("organization", "Organização", orgScore, 10, orgDetail),
        )

        val totalScore = if (!hasData) 0 else pillars.sumOf { it.score }.coerceIn(0, 100)
        val grade = when {
            !hasData -> "Sem dados"
            totalScore >= 80 -> "Excelente"
            totalScore >= 60 -> "Saudável"
            totalScore >= 40 -> "Em atenção"
            else -> "Crítico"
        }

        val summary = when {
            !hasData -> "Registe entradas, saídas ou metas para ativar o diagnóstico inteligente."
            dashboard.currentMonthNetCents < 0L ->
                "Em $periodLabel as saídas ultrapassam as entradas em ${CurrencyFormatter.format(abs(dashboard.currentMonthNetCents))}. Priorize reduzir a maior categoria."
            projectedNet < 0L && dashboard.currentMonthIncomeCents > 0L ->
                "Ao ritmo atual (${CurrencyFormatter.format(dailyAvgExp)}/dia), o mês pode fechar com défice de ${CurrencyFormatter.format(abs(projectedNet))}."
            savingsRate != null && savingsRate >= 20.0 ->
                "Ótimo ritmo! Está a poupar ${fmtPct(savingsRate)} do rendimento em $periodLabel. Considere direcionar parte para os seus objetivos."
            else ->
                "Pontuação $totalScore/100 ($grade). Saldo atual de ${CurrencyFormatter.format(dashboard.totalBalanceCents)} com gasto médio de ${CurrencyFormatter.format(dailyAvgExp)}/dia."
        }

        val alerts = buildSmartAlerts(
            dashboard = dashboard,
            periodLabel = periodLabel,
            dailyAvgExp = dailyAvgExp,
            projectedExp = projectedExp,
            projectedNet = projectedNet,
            daysRemaining = daysRemaining,
            savingsRate = savingsRate,
            categoryDeltas = categoryDeltas,
            recurringHints = recurringHints,
            savingsPlans = savingsPlans,
            totalSavingsPct = totalSavingsPct,
            financialGoals = financialGoals,
            nowMillis = nowMillis,
            allExpenses = allExpenses,
            linkedTxIds = linkedTxIds,
        )

        return FinancialHealthReport(
            score = totalScore,
            gradeLabel = grade,
            summary = summary,
            hasData = hasData,
            referencePeriod = periodLabel,
            daysElapsedInMonth = daysElapsed,
            daysInMonth = daysInMonth,
            daysRemainingInMonth = daysRemaining,
            dailyAverageExpenseCents = dailyAvgExp,
            dailyAverageIncomeCents = dailyAvgInc,
            projectedMonthExpenseCents = projectedExp,
            projectedMonthNetCents = projectedNet,
            savingsRatePercent = savingsRate,
            runwayMonths = runwayMonths,
            dashboardMetrics = dashboard,
            accountBalances = accountBalances,
            incomeBreakdown = incomeBreakdown,
            categoryDeltas = categoryDeltas,
            biggestExpense = biggestExpense,
            biggestIncome = biggestIncome,
            recurringHints = recurringHints,
            alerts = alerts,
            pillars = pillars,
            totalSavingsAllocatedCents = totalSavingsAllocated,
            totalSavingsPercent = totalSavingsPct,
            goalsTotalTargetCents = goalsTarget,
            goalsTotalCurrentCents = goalsCurrent,
            completedGoalsCount = completedGoals,
            expensesWithAttachmentCount = expWithAtt,
            totalExpenseCount = allExpenses.size,
        )
    }

    private fun buildCategoryDeltas(
        current: List<CategoryBreakdownItem>,
        previous: List<CategoryBreakdownItem>,
    ): List<CategoryDelta> {
        val prevMap = previous.associateBy { it.categoryName }
        val curMap = current.associateBy { it.categoryName }
        val allNames = (curMap.keys + prevMap.keys).distinct()
        return allNames.map { name ->
            val curAmt = curMap[name]?.amountCents ?: 0L
            val prevAmt = prevMap[name]?.amountCents ?: 0L
            val diff = curAmt - prevAmt
            val pct = if (prevAmt > 0L) (diff.toDouble() / prevAmt.toDouble()) * 100.0 else null
            CategoryDelta(
                categoryName = name,
                currentCents = curAmt,
                previousCents = prevAmt,
                diffCents = diff,
                changePercent = pct,
            )
        }.sortedByDescending { abs(it.diffCents) }
    }

    private fun detectRecurringExpenses(expenses: List<TransactionEntity>): List<RecurringHint> {
        return expenses
            .groupBy { normalizeKey(it.description) }
            .filter { (key, list) -> key.length >= 3 && list.size >= 2 }
            .map { (_, list) ->
                val total = list.sumOf { it.amountCents }
                RecurringHint(
                    description = list.first().description.trim(),
                    count = list.size,
                    averageCents = total / list.size,
                    totalCents = total,
                )
            }
            .sortedByDescending { it.totalCents }
            .take(5)
    }

    private fun buildSmartAlerts(
        dashboard: DashboardMetrics,
        periodLabel: String,
        dailyAvgExp: Long,
        projectedExp: Long,
        projectedNet: Long,
        daysRemaining: Int,
        savingsRate: Double?,
        categoryDeltas: List<CategoryDelta>,
        recurringHints: List<RecurringHint>,
        savingsPlans: List<SavingsPlanEntity>,
        totalSavingsPct: Float,
        financialGoals: List<FinancialGoalEntity>,
        nowMillis: Long,
        allExpenses: List<TransactionEntity>,
        linkedTxIds: Set<Long>,
    ): List<SmartAlert> {
        val alerts = mutableListOf<SmartAlert>()

        // 1. Real monthly deficit
        if (dashboard.currentMonthNetCents < 0L) {
            alerts += SmartAlert(
                id = "deficit",
                title = "Saldo do mês negativo",
                message = "Em $periodLabel gastou ${CurrencyFormatter.format(abs(dashboard.currentMonthNetCents))} acima das entradas.",
                severity = AlertSeverity.CRITICAL,
                followUpQuestion = "Em que categorias posso reduzir despesas?",
            )
        } else if (projectedNet < 0L && dashboard.currentMonthIncomeCents > 0L && daysRemaining > 0) {
            alerts += SmartAlert(
                id = "proj_deficit",
                title = "Risco de défice até ao fim do mês",
                message = "Com ${CurrencyFormatter.format(dailyAvgExp)}/dia, a projeção é ${CurrencyFormatter.format(projectedExp)} (${CurrencyFormatter.format(abs(projectedNet))} acima do rendimento).",
                severity = AlertSeverity.WARNING,
                followUpQuestion = "Qual é a projeção para o fim do mês?",
            )
        }

        // 2. Category spike vs previous month
        val biggestSpike = categoryDeltas.firstOrNull { (it.changePercent ?: 0.0) >= 25.0 && it.diffCents >= 500_00L }
            ?: categoryDeltas.firstOrNull { (it.changePercent ?: 0.0) >= 25.0 && it.diffCents > 0L }
        if (biggestSpike != null) {
            alerts += SmartAlert(
                id = "cat_spike",
                title = "Subida em ${biggestSpike.categoryName}",
                message = "Aumentou ${CurrencyFormatter.format(biggestSpike.diffCents)} (+${fmtPct(biggestSpike.changePercent ?: 0.0)}) face ao mês anterior.",
                severity = AlertSeverity.WARNING,
                followUpQuestion = "Compara as minhas despesas deste mês com as do mês anterior.",
            )
        }

        // 3. Concentration alert
        val topCat = dashboard.expenseDistribution.firstOrNull()
        if (topCat != null && topCat.percentage >= 45f && dashboard.expenseDistribution.size >= 2) {
            alerts += SmartAlert(
                id = "concentration",
                title = "Despesas concentradas",
                message = "${topCat.categoryName} representa ${fmtPct(topCat.percentage.toDouble())} de tudo o que gastou em $periodLabel.",
                severity = AlertSeverity.INFO,
                followUpQuestion = "Qual é a minha maior categoria de despesas?",
            )
        }

        // 4. Positive savings milestone
        if (savingsRate != null && savingsRate >= 20.0) {
            alerts += SmartAlert(
                id = "great_savings",
                title = "Boa taxa de poupança",
                message = "Está a reter ${fmtPct(savingsRate)} (${CurrencyFormatter.format(dashboard.currentMonthNetCents)}) das entradas de $periodLabel.",
                severity = AlertSeverity.POSITIVE,
                followUpQuestion = "Como distribuir o meu orçamento 50/30/20?",
            )
        }

        // 5. Goals near completion or overdue
        val nearGoal = financialGoals.firstOrNull {
            it.targetCents > 0L && it.currentCents < it.targetCents && (it.currentCents.toDouble() / it.targetCents) >= 0.75
        }
        if (nearGoal != null) {
            val missing = nearGoal.targetCents - nearGoal.currentCents
            alerts += SmartAlert(
                id = "near_goal",
                title = "Quase a atingir \"${nearGoal.title}\"",
                message = "Faltam apenas ${CurrencyFormatter.format(missing)} para concluir esta meta.",
                severity = AlertSeverity.POSITIVE,
                followUpQuestion = "Como estão os meus objetivos financeiros?",
            )
        }
        val overdueGoal = financialGoals.firstOrNull {
            it.deadlineMillis != null && it.deadlineMillis < nowMillis && it.currentCents < it.targetCents
        }
        if (overdueGoal != null) {
            alerts += SmartAlert(
                id = "overdue_goal",
                title = "Meta com prazo ultrapassado",
                message = "\"${overdueGoal.title}\" precisa de atenção ou de um novo prazo.",
                severity = AlertSeverity.WARNING,
                followUpQuestion = "Como estão os meus objetivos financeiros?",
            )
        }

        // 6. Savings plan not summing to 100%
        if (savingsPlans.isNotEmpty() && abs(totalSavingsPct - 100f) > 0.5f && totalSavingsPct > 0f) {
            alerts += SmartAlert(
                id = "savings_pct",
                title = "Plano de poupança em ${fmtPct(totalSavingsPct.toDouble())}",
                message = if (totalSavingsPct < 100f) "Ainda tem ${fmtPct((100f - totalSavingsPct).toDouble())} por alocar nas suas reservas."
                else "A soma das percentagens ultrapassa 100%. Ajuste a distribuição.",
                severity = AlertSeverity.INFO,
                followUpQuestion = "Como está o meu plano de poupança?",
            )
        }

        // 7. Recurring expenses detected
        if (recurringHints.isNotEmpty()) {
            val top = recurringHints.first()
            alerts += SmartAlert(
                id = "recurring",
                title = "Despesa recorrente detetada",
                message = "\"${top.description}\" repetiu-se ${top.count}x (média ${CurrencyFormatter.format(top.averageCents)}).",
                severity = AlertSeverity.INFO,
                followUpQuestion = "Que despesas recorrentes ou aumentos detetas?",
            )
        }

        // 8. Unattached receipts reminder for large expenses
        val bigExpense = allExpenses.maxByOrNull { it.amountCents }
        if (bigExpense != null && bigExpense.id !in linkedTxIds && allExpenses.size >= 3 && alerts.size < 5) {
            alerts += SmartAlert(
                id = "receipts",
                title = "Comprovativo pendente",
                message = "A maior despesa (\"${bigExpense.description}\") ainda não tem fatura anexada.",
                severity = AlertSeverity.INFO,
                followUpQuestion = "Como está a organização dos meus comprovativos?",
            )
        }

        return alerts.sortedBy {
            when (it.severity) {
                AlertSeverity.CRITICAL -> 0
                AlertSeverity.WARNING -> 1
                AlertSeverity.INFO -> 2
                AlertSeverity.POSITIVE -> 3
            }
        }.take(5)
    }

    fun normalizeKey(text: String): String {
        val nfd = java.text.Normalizer.normalize(text.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
        return nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").trim()
    }

    fun fmtPct(value: Double): String = "${String.format(Locale.US, "%.1f", value).replace('.', ',')}%"
    fun signedPct(value: Double): String {
        val prefix = if (value > 0) "+" else ""
        return "$prefix${fmtPct(value)}"
    }
    fun fmtOne(value: Double): String = String.format(Locale.US, "%.1f", max(0.0, value)).replace('.', ',')
}
