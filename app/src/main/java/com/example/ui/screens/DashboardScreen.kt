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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.TransactionEntity
import com.example.domain.model.TransactionType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedHorizontalBar
import com.example.ui.components.TransactionRow
import com.example.ui.components.UserAvatarBadge
import com.example.ui.components.WalletCarouselSection
import com.example.ui.theme.KwanzaTheme
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.viewmodel.FinanceUiState
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@Composable
fun DashboardScreen(
    state: FinanceUiState,
    onQuickAction: (TransactionType) -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onOpenSidebar: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenCategories: () -> Unit,
    onSeeAllHistory: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAiInsights: () -> Unit,
    onExportJson: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    val metrics = state.dashboardMetrics
    val accMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
    val catMap = remember(state.categories) { state.categories.associateBy { it.id } }
    val (year, month) = remember { DateUtils.yearMonthOf(System.currentTimeMillis()) }
    val shortMonthName = remember(year, month) { DateUtils.formatMonthYear(year, month).substringBefore(" ") }
    val displayName = state.preferences.userName.ifBlank { "Kwanza Budget" }
    val consolidatedBalanceCents = if (state.accountsWithBalance.isNotEmpty()) {
        state.accountsWithBalance.sumOf { it.balanceCents }
    } else {
        metrics.totalBalanceCents
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Pillar-style Header: Circular Avatar (opens sidebar) + Greeting + Outlined Search/Lock Icons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenSidebar)
                        .padding(end = 8.dp)
                        .testTag("brand_header_logo"),
                ) {
                    UserAvatarBadge(
                        avatarPath = state.preferences.userAvatarPath,
                        size = 44.dp,
                    )
                    Column {
                        Text(
                            text = "Olá,",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.preferences.isPinEnabled) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, semantic.borderSubtle),
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onLockNow)
                                .testTag("dashboard_lock_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Bloquear aplicação",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, semantic.borderSubtle),
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSearch)
                            .testTag("dashboard_search_bar"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Pesquisar movimentações",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // 2. Pillar Balance Panel: "Saldo Total" + large tabular balance + Eye toggle + 4 soft circular actions
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.borderSubtle),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Saldo Disponível",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = CurrencyFormatter.format(consolidatedBalanceCents, hide = state.preferences.hideBalances),
                                style = MoneyHeroStyle.copy(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            IconButton(
                                onClick = onTogglePrivacy,
                                modifier = Modifier.testTag("privacy_toggle_button"),
                            ) {
                                Icon(
                                    imageVector = if (state.preferences.hideBalances) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (state.preferences.hideBalances) "Mostrar saldos" else "Ocultar saldos",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    // 4 Pillar soft circular quick-action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PillarQuickCircleAction(
                            icon = Icons.Rounded.ArrowUpward,
                            label = "Saída",
                            onClick = { onQuickAction(TransactionType.EXPENSE) },
                            testTag = "quick_expense_button",
                        )
                        PillarQuickCircleAction(
                            icon = Icons.Rounded.ArrowDownward,
                            label = "Entrada",
                            onClick = { onQuickAction(TransactionType.INCOME) },
                            testTag = "quick_income_button",
                        )
                        PillarQuickCircleAction(
                            icon = Icons.Rounded.SwapHoriz,
                            label = "Transferir",
                            onClick = { onQuickAction(TransactionType.TRANSFER) },
                            testTag = "quick_transfer_button",
                        )
                        PillarQuickCircleAction(
                            icon = Icons.Rounded.AutoAwesome,
                            label = "IA",
                            onClick = onOpenAiInsights,
                            testTag = "dashboard_ai_button",
                        )
                    }
                }
            }
        }

        // 3. Pillar "Cards" Horizontal Peeking Carousel (Saldo Total + Individual Account Cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Cartões & Contas",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenAccounts)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("bento_accounts_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Gerir contas",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                WalletCarouselSection(
                    totalBalanceCents = consolidatedBalanceCents,
                    accountsWithBalance = state.accountsWithBalance,
                    hideBalances = state.preferences.hideBalances,
                    onCardClick = onOpenAccounts,
                )
            }
        }

        // 4. Recent Movements (matching Pillar's "Investments portfolio / View all")
        item {
            SectionHeader(
                title = "Movimentações recentes",
                actionLabel = if (metrics.hasAnyTransactions) "Ver tudo" else null,
                onAction = onSeeAllHistory,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        if (!metrics.hasAnyTransactions) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = "Sem movimentações ainda",
                    message = "Todos os saldos são reais. Toque em Saída, Entrada ou no botão + para registar o primeiro movimento em Kz.",
                    actionLabel = "Registar entrada",
                    onAction = { onQuickAction(TransactionType.INCOME) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            items(metrics.recentTransactions.take(4), key = { it.id }) { tx ->
                TransactionRow(
                    transaction = tx,
                    account = accMap[tx.accountId],
                    destinationAccount = tx.destinationAccountId?.let { accMap[it] },
                    category = tx.categoryId?.let { catMap[it] },
                    hideBalances = state.preferences.hideBalances,
                    hasAttachment = tx.id in state.attachedTransactionIds,
                    onClick = { onTransactionClick(tx) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        // 5. Compact Utility Strip (Despesas bar + Categorias + Cópia de segurança)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1.25f)
                        .height(92.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenReports)
                        .testTag("bento_transactions_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.borderSubtle),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "Despesas",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = shortMonthName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        SegmentedHorizontalBar(items = metrics.expenseDistribution)
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(0.75f)
                        .height(92.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenCategories)
                        .testTag("dashboard_categories_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.borderSubtle),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Categorias",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onExportJson),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.borderSubtle),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(semantic.pillActive),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Backup,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Cópia de segurança",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Exportar registos em JSON",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = semantic.pillActive,
                    ) {
                        Text(
                            text = "Exportar",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PillarQuickCircleAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val semantic = KwanzaTheme.semantic
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(semantic.actionCircle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = semantic.onActionCircle,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}
