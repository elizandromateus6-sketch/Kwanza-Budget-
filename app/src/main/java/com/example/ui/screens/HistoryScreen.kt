package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.TransactionEntity
import com.example.domain.model.HistoryFilterState
import com.example.domain.model.HistoryPeriodFilter
import com.example.domain.model.HistoryTypeFilter
import com.example.domain.model.TransactionType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TransactionRow
import com.example.ui.theme.KwanzaTheme
import com.example.ui.theme.MoneyCardStyle
import com.example.ui.viewmodel.FinanceUiState
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: FinanceUiState,
    onFilterChange: ((HistoryFilterState) -> HistoryFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    val filter = state.historyFilter
    val accMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }

    val grouped = remember(state.filteredTransactions) {
        state.filteredTransactions.groupBy { DateUtils.startOfDay(it.dateMillis) }
            .toSortedMap(compareByDescending { it })
    }

    var detailTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<TransactionEntity?>(null) }
    var categoryDropdownOpen by remember { mutableStateOf(false) }

    val hasActiveFilters = filter.query.isNotBlank() ||
        filter.typeFilter != HistoryTypeFilter.ALL ||
        filter.categoryId != null ||
        filter.periodFilter != HistoryPeriodFilter.ALL ||
        filter.accountId != null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Histórico financeiro",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "${state.filteredTransactions.size} movimentações encontradas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (hasActiveFilters) {
                    IconButton(onClick = onResetFilters) {
                        Icon(
                            imageVector = Icons.Rounded.FilterAltOff,
                            contentDescription = "Limpar filtros",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Campo de pesquisa
        item {
            OutlinedTextField(
                value = filter.query,
                onValueChange = { q -> onFilterChange { it.copy(query = q) } },
                placeholder = { Text("Pesquisar descrição, categoria ou conta...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { onFilterChange { it.copy(query = "") } }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpar pesquisa")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input"),
            )
        }

        // Filtros por tipo
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HistoryTypeFilter.entries.forEach { tf ->
                    FilterChip(
                        selected = filter.typeFilter == tf,
                        onClick = { onFilterChange { it.copy(typeFilter = tf) } },
                        label = { Text(tf.label) },
                    )
                }
            }
        }

        // Filtros por período e categoria
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HistoryPeriodFilter.entries.forEach { pf ->
                        FilterChip(
                            selected = filter.periodFilter == pf,
                            onClick = { onFilterChange { it.copy(periodFilter = pf) } },
                            label = { Text(pf.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }
        }

        // Filtro de categoria (dropdown)
        item {
            val selectedCategoryLabel = filter.categoryId?.let { id -> catMap[id]?.name } ?: "Todas as categorias"
            ExposedDropdownMenuBox(
                expanded = categoryDropdownOpen,
                onExpandedChange = { categoryDropdownOpen = it },
            ) {
                OutlinedTextField(
                    value = selectedCategoryLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Filtrar por categoria") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownOpen) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = categoryDropdownOpen,
                    onDismissRequest = { categoryDropdownOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Todas as categorias") },
                        onClick = {
                            onFilterChange { it.copy(categoryId = null) }
                            categoryDropdownOpen = false
                        },
                    )
                    state.categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text("${cat.name} (${if (cat.type == "INCOME") "Entrada" else "Saída"})") },
                            onClick = {
                                onFilterChange { it.copy(categoryId = cat.id) }
                                categoryDropdownOpen = false
                            },
                        )
                    }
                }
            }
        }

        if (grouped.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = if (hasActiveFilters) "Sem resultados para estes filtros" else "Histórico vazio",
                    message = if (hasActiveFilters) {
                        "Ajuste a pesquisa ou limpe os filtros para ver todas as suas movimentações."
                    } else {
                        "As entradas, saídas e transferências registadas aparecerão organizadas por data aqui."
                    },
                    actionLabel = if (hasActiveFilters) "Limpar filtros" else null,
                    onAction = if (hasActiveFilters) onResetFilters else null,
                )
            }
        } else {
            grouped.forEach { (dayStart, itemsForDay) ->
                item(key = "header_$dayStart") {
                    Text(
                        text = DateUtils.formatRelativeHeader(dayStart),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                    )
                }
                items(itemsForDay, key = { it.id }) { tx ->
                    TransactionRow(
                        transaction = tx,
                        account = accMap[tx.accountId],
                        destinationAccount = tx.destinationAccountId?.let { accMap[it] },
                        category = tx.categoryId?.let { catMap[it] },
                        hideBalances = state.preferences.hideBalances,
                        hasAttachment = tx.id in state.attachedTransactionIds,
                        onClick = { detailTransaction = tx },
                    )
                }
            }
        }
    }

    // Modal de detalhes da movimentação
    detailTransaction?.let { tx ->
        val type = TransactionType.fromRaw(tx.type)
        val color = when (type) {
            TransactionType.INCOME -> semantic.income
            TransactionType.EXPENSE -> semantic.expense
            TransactionType.TRANSFER -> semantic.transfer
        }
        val sourceAcc = accMap[tx.accountId]?.name ?: "—"
        val destAcc = tx.destinationAccountId?.let { accMap[it]?.name } ?: "—"
        val catName = tx.categoryId?.let { catMap[it]?.name } ?: "Sem categoria"

        AlertDialog(
            onDismissRequest = { detailTransaction = null },
            title = { Text(tx.description, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    ) {
                        Text(
                            text = CurrencyFormatter.format(tx.amountCents, hide = state.preferences.hideBalances),
                            style = MoneyCardStyle,
                            color = color,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                        )
                    }
                    DetailLine("Tipo", type.label)
                    DetailLine("Data", DateUtils.formatDate(tx.dateMillis))
                    if (type == TransactionType.TRANSFER) {
                        DetailLine("Origem", sourceAcc)
                        DetailLine("Destino", destAcc)
                    } else {
                        DetailLine("Categoria", catName)
                        DetailLine("Conta", sourceAcc)
                    }
                    if (tx.notes.isNotBlank()) {
                        DetailLine("Observações", tx.notes)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        detailTransaction = null
                        onEditTransaction(tx)
                    },
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null)
                    Spacer(Modifier.padding(start = 4.dp))
                    Text("Editar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        detailTransaction = null
                        deleteCandidate = tx
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null)
                    Spacer(Modifier.padding(start = 4.dp))
                    Text("Eliminar")
                }
            },
        )
    }

    deleteCandidate?.let { tx ->
        ConfirmDeleteDialog(
            title = "Eliminar movimentação?",
            message = "Tem a certeza que pretende eliminar \"${tx.description}\" (${CurrencyFormatter.format(tx.amountCents)})?",
            onConfirm = {
                deleteCandidate = null
                onDeleteTransaction(tx.id)
            },
            onDismiss = { deleteCandidate = null },
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
