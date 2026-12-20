package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CategoryBreakdownItem
import com.example.domain.model.MonthlyEvolutionPoint
import com.example.ui.theme.KwanzaTheme
import com.example.util.CurrencyFormatter
import kotlin.math.max

/**
 * Compact multi-color segmented horizontal pill bar for the Dashboard Despesas tile.
 */
@Composable
fun SegmentedHorizontalBar(
    items: List<CategoryBreakdownItem>,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    val palette = semantic.chartPalette
    val total = items.sumOf { it.amountCents }

    if (items.isEmpty() || total <= 0L) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.weight(0.42f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(palette[0].copy(alpha = 0.28f)))
            Box(Modifier.weight(0.24f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(palette[1].copy(alpha = 0.28f)))
            Box(Modifier.weight(0.14f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(palette[2].copy(alpha = 0.28f)))
            Box(Modifier.weight(0.20f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(palette[3].copy(alpha = 0.28f)))
        }
        return
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.take(5).forEach { item ->
            val weight = (item.amountCents.toFloat() / total.toFloat()).coerceAtLeast(0.08f)
            val color = palette.getOrElse(item.colorIndex % palette.size) { palette.first() }
            Box(
                modifier = Modifier
                    .weight(weight)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(color),
            )
        }
    }
}

/**
 * Thick flat segmented donut ring with crisp dark separators matching the Pillar Spending screen.
 */
@Composable
fun HeroSegmentedDonutChart(
    items: List<CategoryBreakdownItem>,
    totalExpenseCents: Long,
    label: String,
    hideBalances: Boolean,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    val palette = semantic.chartPalette
    val separatorColor = MaterialTheme.colorScheme.background
    val hasData = items.isNotEmpty() && totalExpenseCents > 0L

    Box(
        modifier = modifier.size(232.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(232.dp)) {
            val strokeWidth = 28.dp.toPx()
            val inset = strokeWidth / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)

            if (!hasData) {
                val demoAngles = listOf(88f, 68f, 52f, 84f, 68f)
                var start = -90f
                demoAngles.forEachIndexed { idx, sweep ->
                    drawArc(
                        color = palette[idx % palette.size].copy(alpha = 0.28f),
                        startAngle = start,
                        sweepAngle = sweep - 3f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    )
                    start += sweep
                }
            } else {
                val gapDegrees = if (items.size > 1) 2.5f else 0f
                var startAngle = -90f
                items.forEach { item ->
                    val rawSweep = (item.amountCents.toFloat() / totalExpenseCents.toFloat()) * 360f
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(3f)
                    val color = palette.getOrElse(item.colorIndex % palette.size) { palette.first() }
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    )
                    startAngle += rawSweep
                }
            }

            // Crisp inner hairline separator ring echoing the flat reference donut
            drawCircle(
                color = separatorColor.copy(alpha = 0.35f),
                radius = (arcSize.minDimension - strokeWidth) / 2f - 1.dp.toPx(),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = CurrencyFormatter.format(totalExpenseCents, hide = hideBalances),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun MonthlyEvolutionBarChart(
    points: List<MonthlyEvolutionPoint>,
    hideBalances: Boolean,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    val maxValue = max(
        1L,
        points.maxOfOrNull { max(it.incomeCents, it.expenseCents) } ?: 1L,
    )
    val hasData = points.any { it.incomeCents > 0L || it.expenseCents > 0L }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(label = "Entradas", color = semantic.income)
            LegendDot(label = "Saídas", color = semantic.expense)
            Spacer(modifier = Modifier.weight(1f))
            if (!hideBalances && hasData) {
                Text(
                    text = "Máx: ${CurrencyFormatter.formatShort(maxValue)} Kz",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!hasData) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Sem dados suficientes para o gráfico",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val gridColor = semantic.borderSubtle.copy(alpha = 0.7f)
            val incomeColor = semantic.income
            val expenseColor = semantic.expense

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
            ) {
                val width = size.width
                val height = size.height
                val usableHeight = height - 6.dp.toPx()

                for (i in 0..3) {
                    val y = usableHeight * (i / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                if (points.isNotEmpty()) {
                    val groupWidth = width / points.size.toFloat()
                    val barWidth = (groupWidth * 0.28f).coerceIn(8.dp.toPx(), 16.dp.toPx())
                    val gap = 4.dp.toPx()

                    points.forEachIndexed { index, pt ->
                        val centerX = groupWidth * index + groupWidth / 2f
                        val incRatio = pt.incomeCents.toFloat() / maxValue.toFloat()
                        val expRatio = pt.expenseCents.toFloat() / maxValue.toFloat()

                        val incHeight = (incRatio * usableHeight).coerceAtLeast(if (pt.incomeCents > 0) 4.dp.toPx() else 0f)
                        val expHeight = (expRatio * usableHeight).coerceAtLeast(if (pt.expenseCents > 0) 4.dp.toPx() else 0f)

                        if (incHeight > 0f) {
                            drawRoundRect(
                                color = incomeColor,
                                topLeft = Offset(centerX - barWidth - gap / 2f, usableHeight - incHeight),
                                size = Size(barWidth, incHeight),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            )
                        }
                        if (expHeight > 0f) {
                            drawRoundRect(
                                color = expenseColor,
                                topLeft = Offset(centerX + gap / 2f, usableHeight - expHeight),
                                size = Size(barWidth, expHeight),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
