package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.rememberDatePickerState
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
import com.example.data.local.entities.FinancialGoalEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.KwanzaTheme
import com.example.ui.theme.MoneyCardStyle
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    goals: List<FinancialGoalEntity>,
    hideBalances: Boolean,
    onSaveGoal: (id: Long?, title: String, targetCents: Long, currentCents: Long, deadlineMillis: Long?, colorIdx: Int, note: String) -> Unit,
    onAdjustGoal: (FinancialGoalEntity, Long) -> Unit,
    onDeleteGoal: (FinancialGoalEntity) -> Unit,
    onBack: () -> Unit,
) {
    val semantic = KwanzaTheme.semantic
    val palette = semantic.chartPalette

    var showEditor by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<FinancialGoalEntity?>(null) }
    var deletingGoal by remember { mutableStateOf<FinancialGoalEntity?>(null) }
    var adjustingGoal by remember { mutableStateOf<FinancialGoalEntity?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Objetivos Financeiros", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("goals_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingGoal = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("goals_add_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Novo objetivo")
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
            if (goals.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Flag,
                        title = "Nenhum objetivo criado",
                        message = "Defina metas como \"Atingir 100.000,00 Kz\" e acompanhe a evolução com barra de percentagem e valor acumulado.",
                        actionLabel = "Criar objetivo",
                        onAction = {
                            editingGoal = null
                            showEditor = true
                        },
                    )
                }
            } else {
                items(goals, key = { it.id }) { goal ->
                    val accent = palette.getOrElse(goal.colorIndex % palette.size) { palette.first() }
                    val rawRatio = if (goal.targetCents > 0L) {
                        (goal.currentCents.toFloat() / goal.targetCents.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val animatedRatio by animateFloatAsState(
                        targetValue = rawRatio,
                        animationSpec = tween(420),
                        label = "goal_progress",
                    )
                    val pct = (rawRatio * 100f)
                    val remaining = (goal.targetCents - goal.currentCents).coerceAtLeast(0L)
                    val reached = goal.currentCents >= goal.targetCents && goal.targetCents > 0L

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { adjustingGoal = goal }
                            .testTag("goal_card_${goal.id}"),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (reached) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else semantic.borderSubtle,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = goal.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (reached) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = "Objetivo concluído",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    goal.deadlineMillis?.let { dl ->
                                        Text(
                                            text = "Prazo: ${DateUtils.formatDate(dl)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = accent.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = "${String.format(Locale.US, "%.0f", pct)}%",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                    IconButton(onClick = {
                                        editingGoal = goal
                                        showEditor = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Editar objetivo", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deletingGoal = goal }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar objetivo",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            // Progress bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedRatio)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(accent),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("Acumulado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        CurrencyFormatter.format(goal.currentCents, hide = hideBalances),
                                        style = MoneyCardStyle.copy(fontWeight = FontWeight.Bold),
                                        color = accent,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        if (reached) "Meta concluída" else "Meta (faltam ${CurrencyFormatter.format(remaining, hide = hideBalances)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        CurrencyFormatter.format(goal.targetCents, hide = hideBalances),
                                        style = MoneyCardStyle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { adjustingGoal = goal }) {
                                    Text(if (reached) "Ajustar valor" else "Registar reforço")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        GoalEditorDialog(
            editing = editingGoal,
            palette = palette,
            onSave = { title, target, current, deadline, colorIdx, note ->
                onSaveGoal(editingGoal?.id, title, target, current, deadline, colorIdx, note)
                showEditor = false
            },
            onDismiss = { showEditor = false },
        )
    }

    adjustingGoal?.let { goal ->
        AmountAdjustDialog(
            title = "Atualizar objetivo: ${goal.title}",
            onApply = { delta ->
                onAdjustGoal(goal, delta)
                adjustingGoal = null
            },
            onDismiss = { adjustingGoal = null },
        )
    }

    deletingGoal?.let { goal ->
        ConfirmDeleteDialog(
            title = "Eliminar objetivo?",
            message = "O objetivo \"${goal.title}\" será removido permanentemente.",
            onConfirm = {
                onDeleteGoal(goal)
                deletingGoal = null
            },
            onDismiss = { deletingGoal = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorDialog(
    editing: FinancialGoalEntity?,
    palette: List<Color>,
    onSave: (String, Long, Long, Long?, Int, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
    var targetText by remember(editing) {
        mutableStateOf(editing?.let { CurrencyFormatter.formatInputValue(it.targetCents) } ?: "")
    }
    var currentText by remember(editing) {
        mutableStateOf(editing?.let { CurrencyFormatter.formatInputValue(it.currentCents) } ?: "0")
    }
    var deadlineMillis by remember(editing) { mutableStateOf(editing?.deadlineMillis) }
    var note by remember(editing) { mutableStateOf(editing?.note ?: "") }
    var colorIdx by remember(editing) { mutableIntStateOf(editing?.colorIndex ?: 0) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Novo objetivo" else "Editar objetivo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título (ex.: Atingir 100.000,00 Kz)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("goal_title_input"),
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Valor da meta (Kz)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("goal_target_input"),
                )
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { currentText = it },
                    label = { Text("Valor acumulado (Kz)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("goal_current_input"),
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = deadlineMillis?.let { "Prazo: ${DateUtils.formatDate(it)}" } ?: "Definir prazo (opcional)",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota opcional") },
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
                    val target = CurrencyFormatter.parseToCents(targetText) ?: 0L
                    val current = CurrencyFormatter.parseToCents(currentText) ?: 0L
                    onSave(title, target, current, deadlineMillis, colorIdx, note)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("goal_save_button"),
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = deadlineMillis ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    deadlineMillis = state.selectedDateMillis?.let { DateUtils.normalizeToNoon(it) }
                    showDatePicker = false
                }) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            },
        ) { DatePicker(state = state) }
    }
}
