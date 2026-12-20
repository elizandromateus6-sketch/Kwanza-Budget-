package com.example.domain.ai

import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.AttachmentEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.FinancialGoalEntity
import com.example.data.local.entities.SavingsPlanEntity
import com.example.data.local.entities.TransactionEntity
import com.example.domain.model.TransactionType
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import kotlin.math.abs

/**
 * Upgraded deterministic offline financial analyzer.
 * Routes through the FinancialAiAssistant interface when cloud AI (Gemini via Firebase)
 * is not enabled. Never invents data: every figure, category, account, goal, and bullet
 * comes directly from the user's real SQLite records.
 */
class LocalInsightsEngine {

    fun analyze(
        question: String,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        savingsPlans: List<SavingsPlanEntity> = emptyList(),
        financialGoals: List<FinancialGoalEntity> = emptyList(),
        attachments: List<AttachmentEntity> = emptyList(),
    ): AiInsightResponse {
        val report = FinancialHealthAnalyzer.analyze(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            savingsPlans = savingsPlans,
            financialGoals = financialGoals,
            attachments = attachments,
            nowMillis = nowMillis,
        )
        val metrics = report.dashboardMetrics
        val period = report.referencePeriod
        val q = FinancialHealthAnalyzer.normalizeKey(question)

        if (!report.hasData) {
            return AiInsightResponse(
                question = question,
                title = "Sem dados suficientes",
                answer = "Ainda não existem movimentações, metas ou reservas registadas. Adicione as suas primeiras entradas e saídas para desbloquear o diagnóstico financeiro completo.",
                groundedMetrics = listOf("Saldo atual" to CurrencyFormatter.format(metrics.totalBalanceCents)),
                bullets = listOf(
                    "Registe pelo menos uma receita e uma despesa deste mês.",
                    "Crie um objetivo financeiro ou reserva no menu lateral para acompanhar o progresso.",
                ),
                actionTip = "Toque no botão + no ecrã inicial para registar o seu primeiro movimento.",
                category = InsightCategory.SUMMARY,
                source = InsightSource.LOCAL_DETERMINISTIC,
            )
        }

        // 1. Check if the user asked about a SPECIFIC category or account by name
        val matchedCategory = categories
            .filter { it.name.trim().length >= 3 }
            .sortedByDescending { it.name.length }
            .firstOrNull { cat -> q.contains(FinancialHealthAnalyzer.normalizeKey(cat.name)) }

        val matchedAccount = accounts
            .filter { it.name.trim().length >= 3 }
            .sortedByDescending { it.name.length }
            .firstOrNull { acc -> q.contains(FinancialHealthAnalyzer.normalizeKey(acc.name)) }

        val (year, month) = DateUtils.yearMonthOf(nowMillis)
        val curStart = DateUtils.startOfMonth(year, month)
        val curEnd = DateUtils.endOfMonth(year, month)
        val curSlice = transactions.filter { it.dateMillis in curStart..curEnd }
        val catMap = categories.associateBy { it.id }
        val accMap = accounts.associateBy { it.id }

        return when {
            matchedCategory != null && !containsAny(q, "maior categoria", "reduzir", "compar") ->
                answerForCategory(question, matchedCategory, curSlice, transactions, period)

            matchedAccount != null && !containsAny(q, "compar", "maior categoria", "objetivo", "meta") ->
                answerForAccount(question, matchedAccount, report, transactions)

            containsAny(q, "projecao", "previsao", "fim do mes", "ritmo", "estimativa", "media diaria", "por dia") ->
                answerProjection(question, report)

            containsAny(q, "50/30/20", "50 30 20", "distribuir", "orcamento", "dividir rendimento", "organizar dinheiro") ->
                answerBudget503020(question, report)

            containsAny(q, "objetivo", "meta", "metas", "atingir") ->
                answerGoals(question, financialGoals, nowMillis)

            containsAny(q, "plano de poupanca", "reserva", "reservas", "fundo de emergencia", "alocacao") ->
                answerSavingsPlan(question, savingsPlans, metrics.totalBalanceCents)

            containsAny(q, "recorrente", "repetid", "aumento", "pico", "anomalia", "alerta", "estranh") ->
                answerRecurringAndAlerts(question, report)

            containsAny(q, "maior despesa", "maiores despesas", "maior gasto", "maiores gastos", "mais caro", "mais paguei") ->
                answerBiggestExpenses(question, curSlice, transactions, catMap, accMap, period)

            containsAny(q, "maior entrada", "maiores entradas", "recebi", "rendimento", "salario", "receita", "ganhei") ->
                answerIncome(question, report)

            containsAny(q, "comprovativo", "fatura", "anexo", "recibo", "imagem") ->
                answerAttachments(question, report, attachments.size)

            containsAny(q, "compar", "anterior", "evolucao", "tendencia", "ultimo mes", "mes passado") ->
                answerCompare(question, report)

            containsAny(q, "maior categoria", "onde gasto mais", "em que gasto mais", "top categoria", "ranking") ->
                answerTopCategories(question, report)

            containsAny(q, "reduzir", "cortar", "economizar", "poupar mais", "onde poupar", "dica") ->
                answerReduceTips(question, report)

            containsAny(q, "poupar", "poupanca", "poupei", "sobrou", "liquido", "taxa de poupanca") ->
                answerSavings(question, report)

            containsAny(q, "quanto gastei", "total de despesas", "despesas este mes", "saidas", "gastei") ->
                answerMonthSpent(question, report)

            containsAny(q, "saldo", "quanto tenho", "patrimonio", "contas", "carteira") ->
                answerBalance(question, report)

            containsAny(q, "saude", "diagnostico", "pontuacao", "score", "avaliacao", "financas", "como estao", "como esta") ->
                answerHealth(question, report)

            else -> {
                // Smart search against real transaction descriptions/notes before falling back to executive summary
                val descMatch = searchTransactionsByKeywords(q, transactions, catMap, accMap)
                if (descMatch != null) {
                    descMatch.copy(question = question)
                } else {
                    answerExecutiveSummary(question, report)
                }
            }
        }
    }

    private fun answerHealth(question: String, report: FinancialHealthReport): AiInsightResponse {
        val bullets = report.pillars.map { p ->
            "${p.label}: ${p.score}/${p.maxScore} pts — ${p.detail}"
        }
        val weakest = report.pillars.minByOrNull { it.score.toDouble() / it.maxScore.toDouble() }
        return AiInsightResponse(
            question = question,
            title = "Saúde financeira: ${report.score}/100 (${report.gradeLabel})",
            answer = report.summary,
            groundedMetrics = listOf(
                "Pontuação" to "${report.score}/100",
                "Classificação" to report.gradeLabel,
                "Saldo total" to CurrencyFormatter.format(report.dashboardMetrics.totalBalanceCents),
                "Taxa poupança" to (report.savingsRatePercent?.let { FinancialHealthAnalyzer.fmtPct(it) } ?: "—"),
            ),
            bullets = bullets,
            actionTip = weakest?.let { "Maior oportunidade de melhoria: ${it.label} (${it.detail})." },
            category = InsightCategory.DIAGNOSIS,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerProjection(question: String, report: FinancialHealthReport): AiInsightResponse {
        val m = report.dashboardMetrics
        val netLabel = if (report.projectedMonthNetCents >= 0L) "superávit previsto" else "défice previsto"
        val bullets = buildList {
            add("Dias decorridos em ${report.referencePeriod}: ${report.daysElapsedInMonth} de ${report.daysInMonth} (${report.daysRemainingInMonth} restantes).")
            add("Ritmo médio de despesa: ${CurrencyFormatter.format(report.dailyAverageExpenseCents)}/dia.")
            add("Projeção total de saídas até ao fim do mês: ${CurrencyFormatter.format(report.projectedMonthExpenseCents)}.")
            report.runwayMonths?.let {
                add("Com o saldo atual, a sua reserva cobre cerca de ${FinancialHealthAnalyzer.fmtOne(it)} mês(es) ao ritmo atual.")
            }
        }
        val tip = if (report.projectedMonthNetCents < 0L && report.daysRemainingInMonth > 0) {
            val safeDaily = (m.currentMonthIncomeCents - m.currentMonthExpenseCents).coerceAtLeast(0L) / report.daysRemainingInMonth
            "Para evitar fechar o mês no vermelho, limite os gastos a cerca de ${CurrencyFormatter.format(safeDaily)}/dia nos próximos ${report.daysRemainingInMonth} dias."
        } else {
            "Mantendo este ritmo, termina o mês com margem de ${CurrencyFormatter.format(report.projectedMonthNetCents, showSign = true)}."
        }
        return AiInsightResponse(
            question = question,
            title = "Projeção para fim de ${report.referencePeriod}",
            answer = "Ao ritmo atual de ${CurrencyFormatter.format(report.dailyAverageExpenseCents)}/dia, deverá fechar o mês com ${CurrencyFormatter.format(report.projectedMonthExpenseCents)} em despesas ($netLabel de ${CurrencyFormatter.format(abs(report.projectedMonthNetCents))}).",
            groundedMetrics = listOf(
                "Gasto/dia" to CurrencyFormatter.format(report.dailyAverageExpenseCents),
                "Projeção saídas" to CurrencyFormatter.format(report.projectedMonthExpenseCents),
                "Dias restantes" to "${report.daysRemainingInMonth}",
            ),
            bullets = bullets,
            actionTip = tip,
            category = InsightCategory.PROJECTION,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerMonthSpent(question: String, report: FinancialHealthReport): AiInsightResponse {
        val m = report.dashboardMetrics
        val top = m.expenseDistribution.firstOrNull()
        val bullets = buildList {
            if (top != null) add("Maior categoria: ${top.categoryName} (${CurrencyFormatter.format(top.amountCents)}, ${FinancialHealthAnalyzer.fmtPct(top.percentage.toDouble())}).")
            add("Média diária: ${CurrencyFormatter.format(report.dailyAverageExpenseCents)}/dia.")
            m.expenseChangePercent?.let {
                val trend = if (it > 0) "acima" else "abaixo"
                add("Está ${FinancialHealthAnalyzer.fmtPct(abs(it))} $trend do mês anterior.")
            }
            add("Projeção para fim do mês: ${CurrencyFormatter.format(report.projectedMonthExpenseCents)}.")
        }
        val msg = if (m.currentMonthExpenseCents == 0L) {
            "Em ${report.referencePeriod} ainda não registou nenhuma saída."
        } else {
            "Em ${report.referencePeriod} gastou ${CurrencyFormatter.format(m.currentMonthExpenseCents)}, com média de ${CurrencyFormatter.format(report.dailyAverageExpenseCents)} por dia."
        }
        return AiInsightResponse(
            question = question,
            title = "Despesas de ${report.referencePeriod}",
            answer = msg,
            groundedMetrics = listOf(
                "Saídas (${report.referencePeriod})" to CurrencyFormatter.format(m.currentMonthExpenseCents),
                "Entradas (${report.referencePeriod})" to CurrencyFormatter.format(m.currentMonthIncomeCents),
                "Média/dia" to CurrencyFormatter.format(report.dailyAverageExpenseCents),
            ),
            bullets = bullets,
            actionTip = top?.let { "Rever ${it.categoryName} é a forma mais rápida de controlar este mês." },
            category = InsightCategory.SPENDING,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerTopCategories(question: String, report: FinancialHealthReport): AiInsightResponse {
        val list = report.dashboardMetrics.expenseDistribution.take(5)
        if (list.isEmpty()) {
            return AiInsightResponse(
                question = question,
                title = "Sem despesas no mês",
                answer = "Não existem despesas registadas em ${report.referencePeriod} para classificar categorias.",
                groundedMetrics = emptyList(),
                category = InsightCategory.SPENDING,
                source = InsightSource.LOCAL_DETERMINISTIC,
            )
        }
        val top = list.first()
        val bullets = list.mapIndexed { idx, item ->
            "${idx + 1}. ${item.categoryName}: ${CurrencyFormatter.format(item.amountCents)} (${FinancialHealthAnalyzer.fmtPct(item.percentage.toDouble())} • ${item.count} registo(s))"
        }
        return AiInsightResponse(
            question = question,
            title = "Ranking de despesas",
            answer = "A maior categoria em ${report.referencePeriod} é ${top.categoryName}, com ${CurrencyFormatter.format(top.amountCents)} (${FinancialHealthAnalyzer.fmtPct(top.percentage.toDouble())} do total).",
            groundedMetrics = listOf(
                "1ª categoria" to top.categoryName,
                "Valor" to CurrencyFormatter.format(top.amountCents),
                "Peso" to FinancialHealthAnalyzer.fmtPct(top.percentage.toDouble()),
            ),
            bullets = bullets,
            actionTip = "As 2 primeiras categorias concentram ${FinancialHealthAnalyzer.fmtPct(list.take(2).sumOf { it.percentage.toDouble() })} dos seus gastos.",
            category = InsightCategory.SPENDING,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerSavings(question: String, report: FinancialHealthReport): AiInsightResponse {
        val m = report.dashboardMetrics
        val net = m.currentMonthNetCents
        val rateText = report.savingsRatePercent?.let { FinancialHealthAnalyzer.fmtPct(it) } ?: "—"
        val msg = when {
            net > 0L -> "Em ${report.referencePeriod} poupou ${CurrencyFormatter.format(net)} ($rateText das entradas)."
            net == 0L -> "Em ${report.referencePeriod} as entradas igualam exatamente as saídas (0,00 Kz poupados)."
            else -> "Em ${report.referencePeriod} as saídas superaram as entradas em ${CurrencyFormatter.format(abs(net))}."
        }
        val bullets = buildList {
            add("Entradas do mês: ${CurrencyFormatter.format(m.currentMonthIncomeCents)}.")
            add("Saídas do mês: ${CurrencyFormatter.format(m.currentMonthExpenseCents)}.")
            if (report.totalSavingsAllocatedCents > 0L) {
                add("Total já alocado no Plano de Poupança: ${CurrencyFormatter.format(report.totalSavingsAllocatedCents)}.")
            }
            if (net > 0L) {
                add("Se mantiver este ritmo durante 12 meses, acumula cerca de ${CurrencyFormatter.format(net * 12)}.")
            }
        }
        return AiInsightResponse(
            question = question,
            title = "Poupança de ${report.referencePeriod}",
            answer = msg,
            groundedMetrics = listOf(
                "Resultado líquido" to CurrencyFormatter.format(net, showSign = true),
                "Taxa poupança" to rateText,
                "Saldo total" to CurrencyFormatter.format(m.totalBalanceCents),
            ),
            bullets = bullets,
            actionTip = "Como referência saudável, tente reter pelo menos 20% das suas entradas mensais.",
            category = InsightCategory.SAVINGS,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerReduceTips(question: String, report: FinancialHealthReport): AiInsightResponse {
        val top3 = report.dashboardMetrics.expenseDistribution.take(3)
        if (top3.isEmpty()) {
            return AiInsightResponse(
                question = question,
                title = "Sem oportunidades ainda",
                answer = "Ainda não há despesas neste mês para simular cortes inteligentes.",
                groundedMetrics = emptyList(),
                category = InsightCategory.PLAN,
                source = InsightSource.LOCAL_DETERMINISTIC,
            )
        }
        val cut10Total = top3.sumOf { (it.amountCents * 10L) / 100L }
        val cut20Top = (top3.first().amountCents * 20L) / 100L
        val bullets = top3.map { item ->
            val ten = (item.amountCents * 10L) / 100L
            "${item.categoryName} (${CurrencyFormatter.format(item.amountCents)}): cortar 10% poupa ${CurrencyFormatter.format(ten)}/mês (${CurrencyFormatter.format(ten * 12)}/ano)."
        }
        return AiInsightResponse(
            question = question,
            title = "Plano prático de redução",
            answer = "Reduzir 10% nas suas 3 maiores categorias liberta ${CurrencyFormatter.format(cut10Total)} por mês — cerca de ${CurrencyFormatter.format(cut10Total * 12)} por ano.",
            groundedMetrics = top3.map { it.categoryName to CurrencyFormatter.format(it.amountCents) } +
                ("Poupança anual (10%)" to CurrencyFormatter.format(cut10Total * 12)),
            bullets = bullets,
            actionTip = "Foque primeiro em ${top3.first().categoryName}: um corte de 20% gera logo ${CurrencyFormatter.format(cut20Top)} extra este mês.",
            category = InsightCategory.PLAN,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerBudget503020(question: String, report: FinancialHealthReport): AiInsightResponse {
        val income = report.dashboardMetrics.currentMonthIncomeCents
            .takeIf { it > 0L } ?: report.dashboardMetrics.previousMonthIncomeCents
        if (income <= 0L) {
            return AiInsightResponse(
                question = question,
                title = "Regra 50/30/20",
                answer = "Registe pelo menos uma receita (ex.: salário) para calcularmos automaticamente quanto destinar a Essenciais (50%), Estilo de Vida (30%) e Poupança/Metas (20%).",
                groundedMetrics = emptyList(),
                category = InsightCategory.PLAN,
                source = InsightSource.LOCAL_DETERMINISTIC,
            )
        }
        val essentials = (income * 50L) / 100L
        val lifestyle = (income * 30L) / 100L
        val savings = income - essentials - lifestyle
        val spent = report.dashboardMetrics.currentMonthExpenseCents
        val maxSpend = essentials + lifestyle
        val bullets = listOf(
            "50% Essenciais (renda, alimentação, transporte, contas): ${CurrencyFormatter.format(essentials)}",
            "30% Estilo de vida (lazer, compras, saídas): ${CurrencyFormatter.format(lifestyle)}",
            "20% Poupança & objetivos (reserva, investimentos): ${CurrencyFormatter.format(savings)}",
            "Gasto atual em ${report.referencePeriod}: ${CurrencyFormatter.format(spent)} (teto ideal de despesas: ${CurrencyFormatter.format(maxSpend)}).",
        )
        return AiInsightResponse(
            question = question,
            title = "Distribuição 50/30/20 em Kz",
            answer = "Com base em ${CurrencyFormatter.format(income)} de rendimento mensal, esta é a divisão recomendada para equilibrar o seu orçamento:",
            groundedMetrics = listOf(
                "Essenciais (50%)" to CurrencyFormatter.format(essentials),
                "Lazer (30%)" to CurrencyFormatter.format(lifestyle),
                "Poupança (20%)" to CurrencyFormatter.format(savings),
            ),
            bullets = bullets,
            actionTip = if (spent > maxSpend) "Já ultrapassou o teto de 80% (${CurrencyFormatter.format(spent - maxSpend)} acima)." else "Ainda tem ${CurrencyFormatter.format(maxSpend - spent)} dentro do limite de gastos deste mês.",
            category = InsightCategory.PLAN,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerGoals(
        question: String,
        goals: List<FinancialGoalEntity>,
        nowMillis: Long,
    ): AiInsightResponse {
        if (goals.isEmpty()) {
            return AiInsightResponse(
                question = question,
                title = "Sem objetivos definidos",
                answer = "Ainda não criou objetivos financeiros. Abra o menu lateral → Objetivos Financeiros para definir metas (ex.: Fundo de emergência ou 100.000,00 Kz).",
                groundedMetrics = emptyList(),
                category = InsightCategory.GOALS,
                source = InsightSource.LOCAL_DETERMINISTIC,
            )
        }
        val totalTarget = goals.sumOf { it.targetCents }
        val totalCurrent = goals.sumOf { it.currentCents }
        val pct = if (totalTarget > 0L) (totalCurrent.toDouble() / totalTarget.toDouble()) * 100.0 else 0.0
        val bullets = goals.take(6).map { g ->
            val p = if (g.targetCents > 0L) (g.currentCents.toDouble() / g.targetCents.toDouble()) * 100.0 else 0.0
            val missing = (g.targetCents - g.currentCents).coerceAtLeast(0L)
            val deadlinePart = g.deadlineMillis?.let { dl ->
                val daysLeft = ((dl - nowMillis) / 86_400_000L).toInt()
                if (daysLeft <= 0 && missing > 0L) " • prazo ultrapassado"
                else if (daysLeft > 0 && missing > 0L) {
                    val monthsLeft = (daysLeft / 30.0).coerceAtLeast(1.0)
                    " • ~${CurrencyFormatter.format((missing / monthsLeft).toLong())}/mês"
                } else ""
            }.orEmpty()
            "• ${g.title}: ${FinancialHealthAnalyzer.fmtPct(p)} (${CurrencyFormatter.format(g.currentCents)} / ${CurrencyFormatter.format(g.targetCents)})$deadlinePart"
        }
        return AiInsightResponse(
            question = question,
            title = "Progresso dos objetivos (${goals.size})",
            answer = "No conjunto, já acumulou ${CurrencyFormatter.format(totalCurrent)} de ${CurrencyFormatter.format(totalTarget)} (${FinancialHealthAnalyzer.fmtPct(pct)}).",
            groundedMetrics = listOf(
                "Acumulado" to CurrencyFormatter.format(totalCurrent),
                "Meta global" to CurrencyFormatter.format(totalTarget),
                "Progresso" to FinancialHealthAnalyzer.fmtPct(pct),
            ),
            bullets = bullets,
            actionTip = "Priorize reforçar o objetivo mais próximo de 100% ou com prazo mais curto.",
            category = InsightCategory.GOALS,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerSavingsPlan(
        question: String,
        plans: List<SavingsPlanEntity>,
        totalBalanceCents: Long,
    ): AiInsightResponse {
        if (plans.isEmpty()) {
            return AiInsightResponse(
                question = question,
                title = "Plano de poupança vazio",
                answer = "Ainda não configurou reservas no seu Plano de Poupança. Abra o menu lateral → Plano de Poupança para distribuir o seu saldo.",
                groundedMetrics = listOf("Saldo atual" to CurrencyFormatter.format(totalBalanceCents)),
                category = InsightCategory.SAVINGS,
                source = InsightSource.LOCAL_DETERMINISTIC,
            )
        }
        val totalAlloc = plans.sumOf { it.allocatedCents }
        val totalPct = plans.sumOf { it.allocationPercent.toDouble() }
        val bullets = plans.map { p ->
            "• ${p.name}: ${FinancialHealthAnalyzer.fmtPct(p.allocationPercent.toDouble())} — ${CurrencyFormatter.format(p.allocatedCents)}"
        }
        val tip = when {
            totalPct < 99.5 -> "Tem ${FinancialHealthAnalyzer.fmtPct(100.0 - totalPct)} ainda por distribuir entre reservas."
            totalPct > 100.5 -> "As percentagens somam ${FinancialHealthAnalyzer.fmtPct(totalPct)} — ajuste para fechar em 100%."
            else -> "Distribuição equilibrada em 100%!"
        }
        return AiInsightResponse(
            question = question,
            title = "Plano de poupança (${plans.size} reservas)",
            answer = "Tem ${CurrencyFormatter.format(totalAlloc)} alocados nas suas reservas (${FinancialHealthAnalyzer.fmtPct(totalPct)} definidos em percentagem).",
            groundedMetrics = listOf(
                "Total reservado" to CurrencyFormatter.format(totalAlloc),
                "Soma %" to FinancialHealthAnalyzer.fmtPct(totalPct),
                "Saldo disponível" to CurrencyFormatter.format((totalBalanceCents - totalAlloc).coerceAtLeast(0L)),
            ),
            bullets = bullets,
            actionTip = tip,
            category = InsightCategory.SAVINGS,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerCompare(question: String, report: FinancialHealthReport): AiInsightResponse {
        val m = report.dashboardMetrics
        val diff = m.currentMonthExpenseCents - m.previousMonthExpenseCents
        val pct = m.expenseChangePercent
        val msg = when {
            m.previousMonthExpenseCents == 0L ->
                "No mês anterior não houve saídas registadas. Em ${report.referencePeriod} o total é ${CurrencyFormatter.format(m.currentMonthExpenseCents)}."
            diff > 0L ->
                "As suas despesas subiram ${CurrencyFormatter.format(diff)} (${FinancialHealthAnalyzer.signedPct(pct ?: 0.0)}) face ao mês anterior."
            diff < 0L ->
                "Boa! As suas despesas diminuíram ${CurrencyFormatter.format(abs(diff))} (${FinancialHealthAnalyzer.signedPct(pct ?: 0.0)}) face ao mês anterior."
            else ->
                "As despesas mantiveram-se exatamente iguais às do mês anterior (${CurrencyFormatter.format(m.currentMonthExpenseCents)})."
        }
        val bullets = report.categoryDeltas.take(4).map { d ->
            val sign = if (d.diffCents > 0) "+" else ""
            val pctStr = d.changePercent?.let { " (${FinancialHealthAnalyzer.signedPct(it)})" }.orEmpty()
            "• ${d.categoryName}: ${CurrencyFormatter.format(d.previousCents)} → ${CurrencyFormatter.format(d.currentCents)} ($sign${CurrencyFormatter.format(d.diffCents)}$pctStr)"
        }
        return AiInsightResponse(
            question = question,
            title = "Comparação mensal",
            answer = msg,
            groundedMetrics = listOf(
                "Mês atual" to CurrencyFormatter.format(m.currentMonthExpenseCents),
                "Mês anterior" to CurrencyFormatter.format(m.previousMonthExpenseCents),
                "Variação" to CurrencyFormatter.format(diff, showSign = true),
            ),
            bullets = bullets,
            actionTip = report.categoryDeltas.firstOrNull { it.diffCents > 0 }?.let {
                "A maior subida foi em ${it.categoryName}."
            },
            category = InsightCategory.PROJECTION,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerRecurringAndAlerts(question: String, report: FinancialHealthReport): AiInsightResponse {
        val bullets = buildList {
            report.recurringHints.forEach { h ->
                add("Recorrente: \"${h.description}\" (${h.count}x • média ${CurrencyFormatter.format(h.averageCents)} • total ${CurrencyFormatter.format(h.totalCents)})")
            }
            report.alerts.take(3).forEach { a ->
                add("Alerta: ${a.title} — ${a.message}")
            }
        }
        val answer = if (bullets.isEmpty()) {
            "Não foram detetadas despesas recorrentes repetidas nem alertas críticos nos seus registos atuais."
        } else {
            "Detetei ${report.recurringHints.size} padrão(ões) recorrente(s) e ${report.alerts.size} ponto(s) de atenção nos seus dados reais."
        }
        return AiInsightResponse(
            question = question,
            title = "Recorrências & alertas",
            answer = answer,
            groundedMetrics = listOf(
                "Recorrentes" to "${report.recurringHints.size}",
                "Alertas ativos" to "${report.alerts.size}",
            ),
            bullets = bullets,
            actionTip = "Reveja subscrições ou pagamentos fixos repetidos para libertar orçamento mensal.",
            category = InsightCategory.DIAGNOSIS,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerBiggestExpenses(
        question: String,
        curSlice: List<TransactionEntity>,
        allTransactions: List<TransactionEntity>,
        catMap: Map<Long, CategoryEntity>,
        accMap: Map<Long, AccountEntity>,
        period: String,
    ): AiInsightResponse {
        val list = curSlice
            .filter { TransactionType.fromRaw(it.type) == TransactionType.EXPENSE }
            .sortedByDescending { it.amountCents }
            .take(5)
            .ifEmpty {
                allTransactions
                    .filter { TransactionType.fromRaw(it.type) == TransactionType.EXPENSE }
                    .sortedByDescending { it.amountCents }
                    .take(5)
            }
        if (list.isEmpty()) {
            return AiInsightResponse(
                question = question,
                title = "Sem despesas registadas",
                answer = "Ainda não existem despesas para listar.",
                groundedMetrics = emptyList(),
                category = InsightCategory.SPENDING,
                source = InsightSource.LOCAL_DETERMINISTIC,
            )
        }
        val top = list.first()
        val bullets = list.mapIndexed { idx, tx ->
            val cat = tx.categoryId?.let { catMap[it]?.name } ?: "Sem categoria"
            val acc = accMap[tx.accountId]?.name ?: "Conta"
            "${idx + 1}. ${tx.description}: ${CurrencyFormatter.format(tx.amountCents)} • $cat ($acc, ${DateUtils.formatDate(tx.dateMillis)})"
        }
        return AiInsightResponse(
            question = question,
            title = "Maiores despesas ($period)",
            answer = "A maior despesa individual é \"${top.description}\" no valor de ${CurrencyFormatter.format(top.amountCents)}.",
            groundedMetrics = listOf(
                "Maior gasto" to CurrencyFormatter.format(top.amountCents),
                "Registos listados" to "${list.size}",
            ),
            bullets = bullets,
            actionTip = "Anexe o comprovativo das maiores despesas em Imagens Anexadas para controlo futuro.",
            category = InsightCategory.SPENDING,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerIncome(question: String, report: FinancialHealthReport): AiInsightResponse {
        val inc = report.dashboardMetrics.currentMonthIncomeCents
        val bullets = report.incomeBreakdown.map { item ->
            "• ${item.categoryName}: ${CurrencyFormatter.format(item.amountCents)} (${FinancialHealthAnalyzer.fmtPct(item.percentage.toDouble())})"
        }
        return AiInsightResponse(
            question = question,
            title = "Entradas de ${report.referencePeriod}",
            answer = if (inc > 0L) "Em ${report.referencePeriod} registou ${CurrencyFormatter.format(inc)} em entradas."
            else "Ainda não existem entradas registadas em ${report.referencePeriod}.",
            groundedMetrics = listOf(
                "Entradas" to CurrencyFormatter.format(inc),
                "Mês anterior" to CurrencyFormatter.format(report.dashboardMetrics.previousMonthIncomeCents),
            ),
            bullets = bullets,
            actionTip = report.biggestIncome?.let { "Maior entrada: \"${it.description}\" (${CurrencyFormatter.format(it.amountCents)})." },
            category = InsightCategory.SUMMARY,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerBalance(question: String, report: FinancialHealthReport): AiInsightResponse {
        val bullets = report.accountBalances.map { a ->
            "• ${a.account.name}: ${CurrencyFormatter.format(a.balanceCents)} (${a.transactionCount} movimento(s))"
        }
        return AiInsightResponse(
            question = question,
            title = "Saldo consolidado",
            answer = "O seu saldo total somando ${report.accountBalances.size} conta(s) ativa(s) é de ${CurrencyFormatter.format(report.dashboardMetrics.totalBalanceCents)}.",
            groundedMetrics = listOf(
                "Saldo Total" to CurrencyFormatter.format(report.dashboardMetrics.totalBalanceCents),
                "Contas ativas" to "${report.accountBalances.size}",
            ),
            bullets = bullets,
            category = InsightCategory.SUMMARY,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerAttachments(
        question: String,
        report: FinancialHealthReport,
        totalAttachments: Int,
    ): AiInsightResponse {
        val pct = if (report.totalExpenseCount > 0) {
            (report.expensesWithAttachmentCount.toDouble() / report.totalExpenseCount.toDouble()) * 100.0
        } else 0.0
        return AiInsightResponse(
            question = question,
            title = "Organização de comprovativos",
            answer = "Tem $totalAttachments imagem(ns) guardada(s), cobrindo ${report.expensesWithAttachmentCount} de ${report.totalExpenseCount} despesa(s) (${FinancialHealthAnalyzer.fmtPct(pct)}).",
            groundedMetrics = listOf(
                "Faturas guardadas" to "$totalAttachments",
                "Cobertura" to FinancialHealthAnalyzer.fmtPct(pct),
            ),
            actionTip = "Use o menu lateral → Imagens Anexadas para vincular faturas às despesas mais importantes.",
            category = InsightCategory.DIAGNOSIS,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerForCategory(
        question: String,
        category: CategoryEntity,
        curSlice: List<TransactionEntity>,
        allTransactions: List<TransactionEntity>,
        period: String,
    ): AiInsightResponse {
        val monthItems = curSlice.filter { it.categoryId == category.id }
        val allItems = allTransactions.filter { it.categoryId == category.id }
        val monthTotal = monthItems.sumOf { it.amountCents }
        val allTotal = allItems.sumOf { it.amountCents }
        val bullets = monthItems.sortedByDescending { it.amountCents }.take(4).map { tx ->
            "• ${tx.description}: ${CurrencyFormatter.format(tx.amountCents)} (${DateUtils.formatDate(tx.dateMillis)})"
        }
        return AiInsightResponse(
            question = question,
            title = "Categoria: ${category.name}",
            answer = "Em $period registou ${CurrencyFormatter.format(monthTotal)} em ${category.name} (${monthItems.size} movimento(s)). Total histórico: ${CurrencyFormatter.format(allTotal)}.",
            groundedMetrics = listOf(
                "Em $period" to CurrencyFormatter.format(monthTotal),
                "Total histórico" to CurrencyFormatter.format(allTotal),
                "Registos (mês)" to "${monthItems.size}",
            ),
            bullets = bullets,
            category = InsightCategory.SPENDING,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerForAccount(
        question: String,
        account: AccountEntity,
        report: FinancialHealthReport,
        allTransactions: List<TransactionEntity>,
    ): AiInsightResponse {
        val bal = report.accountBalances.firstOrNull { it.account.id == account.id }
        val recent = allTransactions
            .filter { it.accountId == account.id || it.destinationAccountId == account.id }
            .sortedByDescending { it.dateMillis }
            .take(4)
            .map { tx ->
                "• ${tx.description}: ${CurrencyFormatter.format(tx.amountCents)} (${DateUtils.formatDate(tx.dateMillis)})"
            }
        return AiInsightResponse(
            question = question,
            title = "Conta: ${account.name}",
            answer = "O saldo atual da conta ${account.name} é de ${CurrencyFormatter.format(bal?.balanceCents ?: account.initialBalanceCents)} com ${bal?.transactionCount ?: 0} movimento(s) registado(s).",
            groundedMetrics = listOf(
                "Saldo (${account.name})" to CurrencyFormatter.format(bal?.balanceCents ?: account.initialBalanceCents),
                "Movimentos" to "${bal?.transactionCount ?: 0}",
            ),
            bullets = recent,
            category = InsightCategory.SUMMARY,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun searchTransactionsByKeywords(
        normalizedQuery: String,
        transactions: List<TransactionEntity>,
        catMap: Map<Long, CategoryEntity>,
        accMap: Map<Long, AccountEntity>,
    ): AiInsightResponse? {
        val stopWords = setOf(
            "quanto", "paguei", "gastei", "qual", "quais", "onde", "como", "esta", "este",
            "minha", "meu", "meus", "minhas", "sobre", "para", "pelo", "pela", "com", "sem",
            "que", "foi", "foram", "mes", "ano", "dia", "valor", "total", "tudo", "mais",
        )
        val tokens = normalizedQuery
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 4 && it !in stopWords }
            .distinct()
        if (tokens.isEmpty()) return null

        val matches = transactions.filter { tx ->
            val hay = FinancialHealthAnalyzer.normalizeKey("${tx.description} ${tx.notes}")
            tokens.any { hay.contains(it) }
        }
        if (matches.isEmpty()) return null

        val total = matches.sumOf { it.amountCents }
        val bullets = matches.sortedByDescending { it.dateMillis }.take(5).map { tx ->
            val cat = tx.categoryId?.let { catMap[it]?.name } ?: "Sem categoria"
            val acc = accMap[tx.accountId]?.name ?: "Conta"
            "• ${tx.description}: ${CurrencyFormatter.format(tx.amountCents)} ($cat • $acc • ${DateUtils.formatDate(tx.dateMillis)})"
        }
        return AiInsightResponse(
            question = normalizedQuery,
            title = "Pesquisa inteligente (${matches.size} registo(s))",
            answer = "Encontrei ${matches.size} movimentação(ões) relacionada(s), somando ${CurrencyFormatter.format(total)}.",
            groundedMetrics = listOf(
                "Registos encontrados" to "${matches.size}",
                "Soma total" to CurrencyFormatter.format(total),
            ),
            bullets = bullets,
            category = InsightCategory.SUMMARY,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun answerExecutiveSummary(question: String, report: FinancialHealthReport): AiInsightResponse {
        val m = report.dashboardMetrics
        val top = m.expenseDistribution.firstOrNull()
        val bullets = buildList {
            add("Pontuação de saúde: ${report.score}/100 (${report.gradeLabel}).")
            add("Entradas: ${CurrencyFormatter.format(m.currentMonthIncomeCents)} • Saídas: ${CurrencyFormatter.format(m.currentMonthExpenseCents)}.")
            top?.let { add("Maior categoria: ${it.categoryName} (${CurrencyFormatter.format(it.amountCents)}).") }
            add("Projeção fim do mês: ${CurrencyFormatter.format(report.projectedMonthExpenseCents)} em saídas.")
            if (report.alerts.isNotEmpty()) {
                add("Alerta principal: ${report.alerts.first().title}.")
            }
        }
        return AiInsightResponse(
            question = question,
            title = "Resumo executivo (${report.referencePeriod})",
            answer = report.summary,
            groundedMetrics = listOf(
                "Saldo total" to CurrencyFormatter.format(m.totalBalanceCents),
                "Saúde" to "${report.score}/100",
                "Líquido mês" to CurrencyFormatter.format(m.currentMonthNetCents, showSign = true),
            ),
            bullets = bullets,
            actionTip = "Experimente perguntar por uma categoria, conta, objetivo ou pela regra 50/30/20.",
            category = InsightCategory.SUMMARY,
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }
}

/**
 * Adapter conforming to the single FinancialAiAssistant contract.
 * Currently executes offline deterministically because cloud Gemini (Firebase AI Logic) is disabled.
 */
class LocalDeterministicAssistant(
    private val engine: LocalInsightsEngine = LocalInsightsEngine(),
) : FinancialAiAssistant {
    override val isRemoteAiEnabled: Boolean = false

    override suspend fun answerQuestion(question: String, contextJson: String): AiInsightResponse {
        return AiInsightResponse(
            question = question,
            title = "Motor offline",
            answer = "Use analyze() com os dados locais para respostas completas offline.",
            groundedMetrics = emptyList(),
            source = InsightSource.LOCAL_DETERMINISTIC,
        )
    }

    fun analyzeLocal(
        question: String,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        savingsPlans: List<SavingsPlanEntity>,
        financialGoals: List<FinancialGoalEntity>,
        attachments: List<AttachmentEntity>,
    ): AiInsightResponse = engine.analyze(
        question = question,
        accounts = accounts,
        categories = categories,
        transactions = transactions,
        savingsPlans = savingsPlans,
        financialGoals = financialGoals,
        attachments = attachments,
    )
}
