package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.KwanzaTheme
import com.example.ui.theme.MoneyCardStyle
import com.example.ui.theme.MoneyHeroStyle
import com.example.util.CalculatorEngine
import com.example.util.CurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(onBack: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Calculadora, 1 = Juros (Kz)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Ferramentas", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("tools_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("tools_tab_calculator"),
                ) { Text("Calculadora") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("tools_tab_interest"),
                ) { Text("Juros (Kz)") }
            }

            if (selectedTab == 0) {
                StandardCalculatorView(modifier = Modifier.weight(1f))
            } else {
                InterestCalculatorView(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StandardCalculatorView(modifier: Modifier = Modifier) {
    val semantic = KwanzaTheme.semantic
    var expression by remember { mutableStateOf("") }
    var lastResult by remember { mutableStateOf("0") }
    var isError by remember { mutableStateOf(false) }

    val preview = remember(expression) {
        if (expression.isBlank()) null
        else CalculatorEngine.evaluateExpression(expression)?.let { CalculatorEngine.formatCalculatorNumber(it) }
    }

    fun onKey(key: String) {
        isError = false
        when (key) {
            "AC" -> {
                expression = ""
                lastResult = "0"
            }
            "DEL" -> {
                if (expression.isNotEmpty()) expression = expression.dropLast(1)
            }
            "=" -> {
                val res = CalculatorEngine.evaluateExpression(expression)
                if (res == null) {
                    isError = true
                    lastResult = "Erro"
                } else {
                    val formatted = CalculatorEngine.formatCalculatorNumber(res)
                    lastResult = formatted
                    expression = res.toString().removeSuffix(".0").replace(".", ",")
                }
            }
            else -> {
                expression += key
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.3f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, semantic.borderSubtle),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = expression.ifBlank { "0" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = preview ?: lastResult,
                    style = MoneyHeroStyle.copy(fontSize = 32.sp),
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.testTag("calculator_display"),
                )
            }
        }

        val rows = listOf(
            listOf("AC", "DEL", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("0", ",", "="),
        )

        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.95f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { key ->
                    val isOp = key in listOf("÷", "×", "−", "+", "%")
                    val isEquals = key == "="
                    val isClear = key in listOf("AC", "DEL")
                    val bg = when {
                        isEquals -> MaterialTheme.colorScheme.primary
                        isOp -> semantic.pillActive
                        isClear -> MaterialTheme.colorScheme.surfaceVariant
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val fg = when {
                        isEquals -> MaterialTheme.colorScheme.onPrimary
                        isOp -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Surface(
                        modifier = Modifier
                            .weight(if (key == "0") 2f else 1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onKey(key) }
                            .testTag("calc_key_$key"),
                        shape = RoundedCornerShape(16.dp),
                        color = bg,
                        border = if (!isEquals) BorderStroke(1.dp, semantic.borderSubtle) else null,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (key == "DEL") {
                                Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Apagar", tint = fg)
                            } else {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = fg,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InterestCalculatorView(modifier: Modifier = Modifier) {
    val semantic = KwanzaTheme.semantic
    var isCompound by remember { mutableStateOf(true) }
    var capitalText by remember { mutableStateOf("100000") }
    var contributionText by remember { mutableStateOf("0") }
    var rateText by remember { mutableStateOf("12") }
    var periodText by remember { mutableStateOf("12") }
    var isAnnualRate by remember { mutableStateOf(true) }
    var isYearsPeriod by remember { mutableStateOf(false) }

    val principalCents = CurrencyFormatter.parseToCents(capitalText) ?: 0L
    val contributionCents = CurrencyFormatter.parseToCents(contributionText) ?: 0L
    val rate = rateText.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val periods = periodText.toIntOrNull()?.coerceAtLeast(0) ?: 0

    val result = remember(isCompound, principalCents, contributionCents, rate, periods, isAnnualRate, isYearsPeriod) {
        if (isCompound) {
            CalculatorEngine.calculateCompoundInterest(
                principalCents = principalCents,
                monthlyContributionCents = contributionCents,
                ratePercent = rate,
                periods = periods,
                isAnnualRate = isAnnualRate,
                isYearsPeriod = isYearsPeriod,
            )
        } else {
            CalculatorEngine.calculateSimpleInterest(
                principalCents = principalCents,
                ratePercent = rate,
                periods = periods,
                isAnnualRate = isAnnualRate,
                isYearsPeriod = isYearsPeriod,
            )
        }
    }

    val investedCents = result.principalCents + result.totalContributionsCents
    val investedRatio = if (result.finalAmountCents > 0L) {
        (investedCents.toFloat() / result.finalAmountCents.toFloat()).coerceIn(0f, 1f)
    } else 1f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isCompound,
                    onClick = { isCompound = false },
                    label = { Text("Juros Simples") },
                    modifier = Modifier.testTag("interest_simple_chip"),
                )
                FilterChip(
                    selected = isCompound,
                    onClick = { isCompound = true },
                    label = { Text("Juros Compostos") },
                    modifier = Modifier.testTag("interest_compound_chip"),
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.heroSheen.copy(alpha = 0.25f)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Montante final", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = CurrencyFormatter.format(result.finalAmountCents),
                        style = MoneyHeroStyle,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("interest_final_amount"),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(investedRatio)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Investido", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(CurrencyFormatter.format(investedCents), style = MoneyCardStyle, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total em juros", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(CurrencyFormatter.format(result.interestCents), style = MoneyCardStyle, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.borderSubtle),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = capitalText,
                        onValueChange = { capitalText = it },
                        label = { Text("Capital inicial (Kz)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (isCompound) {
                        OutlinedTextField(
                            value = contributionText,
                            onValueChange = { contributionText = it },
                            label = { Text("Reforço mensal opcional (Kz)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = rateText,
                            onValueChange = { rateText = it },
                            label = { Text("Taxa (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(selected = !isAnnualRate, onClick = { isAnnualRate = false }, label = { Text("a.m.") })
                        FilterChip(selected = isAnnualRate, onClick = { isAnnualRate = true }, label = { Text("a.a.") })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = periodText,
                            onValueChange = { periodText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Prazo") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(selected = !isYearsPeriod, onClick = { isYearsPeriod = false }, label = { Text("Meses") })
                        FilterChip(selected = isYearsPeriod, onClick = { isYearsPeriod = true }, label = { Text("Anos") })
                    }
                }
            }
        }
    }
}
