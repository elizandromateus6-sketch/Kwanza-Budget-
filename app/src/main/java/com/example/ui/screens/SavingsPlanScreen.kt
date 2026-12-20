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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.SavingsPlanEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.KwanzaTheme
import com.example.ui.theme.MoneyCardStyle
import com.example.ui.theme.MoneyHeroStyle
import com.example.util.CurrencyFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsPlanScreen(
    totalBalanceCents: Long,
    plans: List<SavingsPlanEntity>,
    hideBalances: Boolean,
    onSavePlan: (id: Long?, name: String, percent: Float, allocatedCents: Long, colorIdx: Int, note: String) -> Unit,
    onAdjustPlan: (SavingsPlanEntity, Long) -> Unit,
    onDeletePlan: (SavingsPlanEntity) -> Unit,
    onBack: () -> Unit,
) {
    val semantic = KwanzaTheme.semantic
    val palette = semantic.chartPalette
    val totalReserved = remember(plans) { plans.sumOf { it.allocatedCents } }
    val freeBalance = totalBalanceCents - totalReserved

    var showEditor by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<SavingsPlanEntity?>(null) }
    var deletingPlan by remember { mutableStateOf<SavingsPlanEntity?>(null) }
    var adjustingPlan by remember { mutableStateOf<SavingsPlanEntity?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Plano de Poupança", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("savings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingPlan = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("savings_add_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nova reserva")
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.heroSheen.copy(alpha = 0.25f)),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Total reservado",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = CurrencyFormatter.format(totalReserved, hide = hideBalances),
                            style = MoneyHeroStyle,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Saldo total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    CurrencyFormatter.format(totalBalanceCents, hide = hideBalances),
                                    style = MoneyCardStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Livre para uso", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    CurrencyFormatter.format(freeBalance, hide = hideBalances),
                                    style = MoneyCardStyle,
                                    color = if (freeBalance >= 0L) semantic.income else semantic.expense,
                                )
                            }
                        }

                        if (totalReserved > 0L) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                plans.filter { it.allocatedCents > 0L }.forEach { plan ->
                                    val w = (plan.allocatedCents.toFloat() / totalReserved.toFloat()).coerceAtLeast(0.03f)
                                    val c = palette.getOrElse(plan.colorIndex % palette.size) { palette.first() }
                                    Box(
                                        modifier = Modifier
                                            .weight(w)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(c),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (plans.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Savings,
                        title = "Sem reservas configuradas",
                        message = "Crie reservas como Fundo de Emergência, Viagem ou Educação para distribuir o seu saldo em Kz.",
                        actionLabel = "Criar reserva",
                        onAction = {
                            editingPlan = null
                            showEditor = true
                        },
                    )
                }
            } else {
                items(plans, key = { it.id }) { plan ->
                    val accent = palette.getOrElse(plan.colorIndex % palette.size) { palette.first() }
                    val sharePct = if (totalBalanceCents > 0L) {
                        ((plan.allocatedCents.toDouble() / totalBalanceCents.toDouble()) * 100.0).coerceIn(0.0, 100.0)
                    } else 0.0
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { adjustingPlan = plan },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, semantic.borderSubtle),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(accent),
                                    )
                                    Column {
                                        Text(
                                            text = plan.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Alvo: ${String.format(Locale.US, "%.0f", plan.allocationPercent)}% • Atual: ${String.format(Locale.US, "%.1f", sharePct).replace('.', ',')}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row {
                                    IconButton(onClick = {
                                        editingPlan = plan
                                        showEditor = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Editar reserva", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deletingPlan = plan }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar reserva",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = CurrencyFormatter.format(plan.allocatedCents, hide = hideBalances),
                                    style = MoneyCardStyle.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                )
                                TextButton(onClick = { adjustingPlan = plan }) {
                                    Text("Ajustar valor")
                                }
                            }
                            if (plan.note.isNotBlank()) {
                                Text(
                                    text = plan.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        SavingsPlanEditorDialog(
            editing = editingPlan,
            totalBalanceCents = totalBalanceCents,
            palette = palette,
            onSave = { name, pct, cents, colorIdx, note ->
                onSavePlan(editingPlan?.id, name, pct, cents, colorIdx, note)
                showEditor = false
            },
            onDismiss = { showEditor = false },
        )
    }

    adjustingPlan?.let { plan ->
        AmountAdjustDialog(
            title = "Ajustar reserva: ${plan.name}",
            onApply = { delta ->
                onAdjustPlan(plan, delta)
                adjustingPlan = null
            },
            onDismiss = { adjustingPlan = null },
        )
    }

    deletingPlan?.let { plan ->
        ConfirmDeleteDialog(
            title = "Eliminar reserva?",
            message = "A reserva \"${plan.name}\" será removida do plano de poupança.",
            onConfirm = {
                onDeletePlan(plan)
                deletingPlan = null
            },
            onDismiss = { deletingPlan = null },
        )
    }
}

@Composable
private fun SavingsPlanEditorDialog(
    editing: SavingsPlanEntity?,
    totalBalanceCents: Long,
    palette: List<Color>,
    onSave: (String, Float, Long, Int, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var pctText by remember(editing) { mutableStateOf(editing?.allocationPercent?.toInt()?.toString() ?: "20") }
    var amountText by remember(editing) {
        mutableStateOf(editing?.let { CurrencyFormatter.formatInputValue(it.allocatedCents) } ?: "")
    }
    var note by remember(editing) { mutableStateOf(editing?.note ?: "") }
    var colorIdx by remember(editing) { mutableIntStateOf(editing?.colorIndex ?: 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Nova reserva" else "Editar reserva") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome (ex.: Emergência)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("savings_name_input"),
                )
                OutlinedTextField(
                    value = pctText,
                    onValueChange = { pctText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Percentagem alvo (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Valor reservado (Kz)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (totalBalanceCents > 0L) {
                    TextButton(
                        onClick = {
                            val pct = pctText.toFloatOrNull()?.coerceIn(0f, 100f) ?: 0f
                            val computed = (totalBalanceCents * (pct / 100.0)).toLong()
                            amountText = CurrencyFormatter.formatInputValue(computed)
                        },
                    ) {
                        Text("Calcular ${pctText.ifBlank { "0" }}% do saldo total")
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Observação (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    palette.take(6).forEachIndexed { idx, color ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = if (idx == colorIdx) 1f else 0.45f))
                                .clickable { colorIdx = idx },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pct = pctText.toFloatOrNull()?.coerceIn(0f, 100f) ?: 0f
                    val cents = CurrencyFormatter.parseToCents(amountText) ?: 0L
                    onSave(name, pct, cents, colorIdx, note)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
internal fun AmountAdjustDialog(
    title: String,
    onApply: (deltaCents: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Valor em Kz") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("adjust_amount_input"),
            )
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = {
                        val cents = CurrencyFormatter.parseToCents(input) ?: 0L
                        if (cents > 0L) onApply(-cents)
                    },
                ) { Text("Retirar", color = MaterialTheme.colorScheme.error) }
                Button(
                    onClick = {
                        val cents = CurrencyFormatter.parseToCents(input) ?: 0L
                        if (cents > 0L) onApply(cents)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) { Text("Adicionar") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
