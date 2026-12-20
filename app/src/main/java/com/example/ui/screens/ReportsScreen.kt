package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.TransactionEntity
import com.example.domain.model.ReportPeriod
import com.example.ui.components.HeroSegmentedDonutChart
import com.example.ui.components.MonthlyEvolutionBarChart
import com.example.ui.components.TransactionRow
import com.example.ui.theme.KwanzaTheme
import com.example.ui.theme.MoneyRowStyle
import com.example.ui.viewmodel.FinanceUiState
import com.example.util.CurrencyFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    state: FinanceUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onBackToDashboard: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onOpenAiAssistant: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    val summary = state.reportSummary
    val hide = state.preferences.hideBalances
    val accMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }
    var showBarChart by remember { mutableStateOf(false) }

    val periodTransactions = remember(state.transactions, summary.startMillis, summary.endMillis) {
        state.transactions
            .filter { it.dateMillis in summary.startMillis..summary.endMillis }
            .sortedWith(compareByDescending<TransactionEntity> { it.dateMillis }.thenByDescending { it.createdAtMillis })
    }

    val donutSubtitle = when (state.reportPeriod) {
        ReportPeriod.DAY -> "Hoje"
        ReportPeriod.WEEK -> "Total"
        ReportPeriod.MONTH -> "Total"
        ReportPeriod.YEAR -> "Ano"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header matching Pillar Spending screen: Title + period subtitle on left, Export CSV/JSON on right
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Despesas",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = summary.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onExportCsv,
                        modifier = Modifier.testTag("export_csv_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TableChart,
                            contentDescription = "Exportar CSV",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onExportJson,
                        modifier = Modifier.testTag("export_json_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = "Exportar JSON",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Large Centered Flat Segmented Donut Ring OR 6-Month Bar Chart
        item {
            if (!showBarChart) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    HeroSegmentedDonutChart(
                        items = summary.expenseBreakdown,
                        totalExpenseCents = summary.expenseCents,
                        label = donutSubtitle,
                        hideBalances = hide,
                    )
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.borderSubtle),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Evolução mensal (6 meses)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        MonthlyEvolutionBarChart(
                            points = state.dashboardMetrics.evolution,
                            hideBalances = hide,
                        )
                    }
                }
            }
        }

        // Pillar Period Pill Row (Dia | Semana | Mês | Ano) + Donut/Bar Chart Toggle Pill
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReportPeriod.entries.forEach { period ->
                        val selected = state.reportPeriod == period
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectPeriod(period) }
                                .testTag("report_period_${period.name.lowercase()}"),
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) semantic.actionCircle else Color.Transparent,
                        ) {
                            Text(
                                text = period.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) semantic.onActionCircle else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }

                // Donut / Bar view switcher matching Pillar's right pill toggle
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.borderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (!showBarChart) semantic.actionCircle else Color.Transparent)
                                .clickable { showBarChart = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DonutLarge,
                                contentDescription = "Gráfico circular",
                                tint = if (!showBarChart) semantic.onActionCircle else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (showBarChart) semantic.actionCircle else Color.Transparent)
                                .clickable { showBarChart = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = "Gráfico de barras",
                                tint = if (showBarChart) semantic.onActionCircle else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Pillar colored-dot Legend row
        if (summary.expenseBreakdown.isNotEmpty()) {
            item {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    summary.expenseBreakdown.forEach { item ->
                        val color = semantic.chartPalette.getOrElse(item.colorIndex % semantic.chartPalette.size) {
                            semantic.chartPalette.first()
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(color),
                            )
                            Text(
                                text = item.categoryName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Compact Income / Expense stat strip + Smart Analysis Insight Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactStatPill(
                        label = "Entradas",
                        value = CurrencyFormatter.format(summary.incomeCents, hide = hide),
                        color = semantic.income,
                        modifier = Modifier.weight(1f),
                    )
                    CompactStatPill(
                        label = "Saídas",
                        value = CurrencyFormatter.format(summary.expenseCents, hide = hide),
                        color = semantic.expense,
                        modifier = Modifier.weight(1f),
                    )
                }

                val health = state.healthReport
                if (health.hasData) {
                    val scoreColor = when {
                        health.score >= 80 -> semantic.income
                        health.score >= 60 -> semantic.warning
                        health.score >= 40 -> Color(0xFFFFB74D)
                        else -> semantic.expense
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenAiAssistant)
                            .testTag("reports_ai_insight_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.28f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = scoreColor,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Saúde: ${health.score}/100 (${health.gradeLabel})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = scoreColor,
                                    )
                                }
                                Text(
                                    text = "Abrir IA →",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = semantic.income,
                                )
                            }
                            Text(
                                text = health.alerts.firstOrNull()?.message ?: health.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Média/dia: ${CurrencyFormatter.format(health.dailyAverageExpenseCents, hide = hide)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text("•", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "Projeção: ${CurrencyFormatter.format(health.projectedMonthExpenseCents, hide = hide)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pillar "Recent / View all" list section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Recentes",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${periodTransactions.size} registo(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (periodTransactions.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, semantic.borderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Nenhuma movimentação neste período.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 22.dp, horizontal = 16.dp),
                        )
                    }
                } else {
                    periodTransactions.forEach { tx ->
                        TransactionRow(
                            transaction = tx,
                            account = accMap[tx.accountId],
                            destinationAccount = tx.destinationAccountId?.let { accMap[it] },
                            category = tx.categoryId?.let { catMap[it] },
                            hideBalances = hide,
                            showCardBorder = false,
                            hasAttachment = tx.id in state.attachedTransactionIds,
                            onClick = { onTransactionClick(tx) },
                        )
                    }
                }

                if (summary.expenseBreakdown.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Peso por categoria",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    summary.expenseBreakdown.forEach { item ->
                        val color = semantic.chartPalette.getOrElse(item.colorIndex % semantic.chartPalette.size) {
                            semantic.chartPalette.first()
                        }
                        val pct = String.format(Locale.US, "%.1f", item.percentage).replace('.', ',')
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "${item.categoryName} ($pct%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    CurrencyFormatter.format(item.amountCents, hide = hide),
                                    style = MoneyRowStyle,
                                    color = color,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
                                color = color,
                                trackColor = semantic.pillActive,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, KwanzaTheme.semantic.borderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = color,
                maxLines = 1,
            )
        }
    }
}
