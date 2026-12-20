package com.example.domain.ai

/**
 * Modular contract prepared for future cloud AI financial assistant integration
 * (for example, Gemini via Firebase AI Logic if enabled by the user).
 * API keys MUST NEVER be stored in the Android client.
 */
data class AiPromptSuggestion(
    val id: String,
    val label: String,
    val question: String,
    val category: InsightCategory = InsightCategory.SUMMARY,
)

enum class InsightCategory(val label: String) {
    SUMMARY("Resumo"),
    SPENDING("Gastos"),
    PROJECTION("Projeção"),
    SAVINGS("Poupança"),
    GOALS("Objetivos"),
    PLAN("Orçamento"),
    DIAGNOSIS("Alertas"),
}

data class AiInsightResponse(
    val question: String,
    val answer: String,
    val groundedMetrics: List<Pair<String, String>>,
    val source: InsightSource,
    val title: String = "",
    val bullets: List<String> = emptyList(),
    val actionTip: String? = null,
    val category: InsightCategory = InsightCategory.SUMMARY,
)

enum class InsightSource(val label: String) {
    LOCAL_DETERMINISTIC("Motor inteligente local (offline)"),
    FUTURE_AI_BACKEND("Gemini via Firebase (requer ativação)"),
}

interface FinancialAiAssistant {
    val isRemoteAiEnabled: Boolean
    suspend fun answerQuestion(question: String, contextJson: String): AiInsightResponse
}

object DefaultAiSuggestions {
    val questions: List<AiPromptSuggestion> = listOf(
        AiPromptSuggestion("health", "Diagnóstico", "Como está a minha saúde financeira?", InsightCategory.DIAGNOSIS),
        AiPromptSuggestion("month_spent", "Gastos do mês", "Quanto gastei este mês?", InsightCategory.SPENDING),
        AiPromptSuggestion("projection", "Projeção", "Qual é a projeção para o fim do mês?", InsightCategory.PROJECTION),
        AiPromptSuggestion("top_category", "Maior categoria", "Qual é a minha maior categoria de despesas?", InsightCategory.SPENDING),
        AiPromptSuggestion("savings", "Poupança", "Quanto consegui poupar?", InsightCategory.SAVINGS),
        AiPromptSuggestion("reduce_tips", "Cortar custos", "Em que categorias posso reduzir despesas?", InsightCategory.PLAN),
        AiPromptSuggestion("budget_503020", "Regra 50/30/20", "Como distribuir o meu orçamento 50/30/20?", InsightCategory.PLAN),
        AiPromptSuggestion("compare_prev", "Comparar meses", "Compara as minhas despesas deste mês com as do mês anterior.", InsightCategory.PROJECTION),
        AiPromptSuggestion("goals", "Objetivos", "Como estão os meus objetivos financeiros?", InsightCategory.GOALS),
        AiPromptSuggestion("savings_plan", "Reservas", "Como está o meu plano de poupança?", InsightCategory.SAVINGS),
        AiPromptSuggestion("biggest", "Maiores gastos", "Quais foram as minhas maiores despesas?", InsightCategory.SPENDING),
        AiPromptSuggestion("anomalies", "Recorrentes", "Que despesas recorrentes ou aumentos detetas?", InsightCategory.DIAGNOSIS),
    )
}
