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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.AccountEntity
import com.example.domain.model.AccountType
import com.example.domain.model.AngolanBankRegistry
import com.example.ui.components.AccountEditorDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.theme.KwanzaTheme
import com.example.ui.theme.MoneyCardStyle
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.viewmodel.FinanceUiState
import com.example.util.CurrencyFormatter

@Composable
fun AccountsScreen(
    state: FinanceUiState,
    onSaveAccount: (
        existingId: Long?,
        name: String,
        type: AccountType,
        initialBalanceCents: Long,
        colorIndex: Int,
        iconKey: String,
        note: String,
        bankName: String,
        cardTitle: String,
        cardStartHex: String,
        cardEndHex: String,
        cardAccentHex: String,
        cardTextDark: Boolean,
        isCustomVisual: Boolean,
    ) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit,
    onOpenTransfer: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    val totalCents = state.dashboardMetrics.totalBalanceCents

    var showAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<AccountEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Voltar",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Contas financeiras",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "${state.accounts.size} contas configuradas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        editingAccount = null
                        showAccountDialog = true
                    },
                    modifier = Modifier.testTag("add_account_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Nova conta",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Resumo patrimonial
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Saldo consolidado",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                    Text(
                        text = CurrencyFormatter.format(totalCents, hide = state.preferences.hideBalances),
                        style = MoneyHeroStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenTransfer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("accounts_transfer_button"),
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Transferir")
                        }
                        OutlinedButton(
                            onClick = {
                                editingAccount = null
                                showAccountDialog = true
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Nova conta")
                        }
                    }
                }
            }
        }

        items(state.accountsWithBalance, key = { it.account.id }) { item ->
            val acc = item.account
            val visual = remember(acc) { AngolanBankRegistry.resolveForAccount(acc) }
            val typeLabel = if (visual.isCash) {
                "Dinheiro Físico"
            } else {
                visual.matchedBank?.displayName ?: AccountType.fromRaw(acc.type).label
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, semantic.borderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        editingAccount = acc
                        showAccountDialog = true
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = 40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(visual.startColor, visual.endColor),
                                    start = Offset(0f, 0f),
                                    end = Offset(140f, 96f),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (visual.isCash) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = typeLabel,
                                tint = visual.contentColor,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Text(
                                text = visual.badgeTitle.take(6),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                    fontSize = 9.sp,
                                ),
                                color = visual.contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = acc.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "$typeLabel • ${item.transactionCount} mov.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (acc.note.isNotBlank()) {
                            Text(
                                text = acc.note,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = CurrencyFormatter.format(item.balanceCents, hide = state.preferences.hideBalances),
                            style = MoneyCardStyle,
                            color = if (item.balanceCents >= 0L) MaterialTheme.colorScheme.onSurface else semantic.expense,
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    editingAccount = acc
                                    showAccountDialog = true
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Editar conta",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { deleteCandidate = acc },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Eliminar conta",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = semantic.transferContainer.copy(alpha = 0.7f),
            ) {
                Text(
                    text = "Nota: As transferências entre contas atualizam os saldos individuais sem afetar o saldo consolidado nem os relatórios de entradas/saídas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.transfer,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }

    if (showAccountDialog) {
        AccountEditorDialog(
            editing = editingAccount,
            onSave = { result ->
                onSaveAccount(
                    editingAccount?.id,
                    result.name,
                    result.type,
                    result.initialBalanceCents,
                    result.colorIndex,
                    result.iconKey,
                    result.note,
                    result.bankName,
                    result.cardTitle,
                    result.cardStartHex,
                    result.cardEndHex,
                    result.cardAccentHex,
                    result.cardTextDark,
                    result.isCustomVisual,
                )
                showAccountDialog = false
            },
            onDismiss = { showAccountDialog = false },
        )
    }

    deleteCandidate?.let { acc ->
        ConfirmDeleteDialog(
            title = "Eliminar conta \"${acc.name}\"?",
            message = "Só é possível eliminar contas sem movimentações associadas.",
            onConfirm = {
                deleteCandidate = null
                onDeleteAccount(acc)
            },
            onDismiss = { deleteCandidate = null },
        )
    }
}
