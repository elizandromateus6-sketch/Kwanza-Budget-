package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.TransactionEntity
import com.example.domain.model.TransactionType
import com.example.ui.theme.KwanzaTheme
import com.example.ui.theme.MoneyCardStyle
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.MoneyRowStyle
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.IconCatalog
import java.util.Locale
import kotlin.math.abs

@Composable
fun HeroBalanceCard(
    totalBalanceCents: Long,
    hideBalances: Boolean,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            semantic.heroStart,
                            semantic.heroSheen,
                            semantic.heroEnd,
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(920f, 640f),
                    ),
                )
                .drawBehind {
                    // Subtle soft-light flowing curves matching the Pillar debit card texture
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.28f),
                                Color.White.copy(alpha = 0.04f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.20f, size.height * 0.10f),
                            radius = size.width * 0.65f,
                        ),
                        radius = size.width * 0.65f,
                        center = Offset(size.width * 0.20f, size.height * 0.10f),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        radius = size.height * 0.90f,
                        center = Offset(size.width * 0.92f, size.height * 0.98f),
                    )
                    // Minimal contactless wave mark (top-right, no card network logo)
                    val cx = size.width - 34.dp.toPx()
                    val cy = 30.dp.toPx()
                    listOf(5.dp, 9.dp, 13.dp).forEach { r ->
                        drawArc(
                            color = semantic.heroText.copy(alpha = 0.55f),
                            startAngle = -55f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(cx - r.toPx(), cy - r.toPx()),
                            size = androidx.compose.ui.geometry.Size(r.toPx() * 2f, r.toPx() * 2f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = 1.6.dp.toPx(),
                                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            ),
                        )
                    }
                }
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Text(
                text = "Saldo Total",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = semantic.heroText.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .testTag("hero_total_title"),
            )

            Text(
                text = CurrencyFormatter.format(totalBalanceCents, hide = hideBalances),
                style = MoneyHeroStyle.copy(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = semantic.heroText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .testTag("hero_total_balance"),
            )
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    valueText: String,
    subtitle: String? = null,
    deltaPercent: Double? = null,
    positiveIsGood: Boolean = true,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semantic.borderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = valueText,
                style = MoneyCardStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (deltaPercent != null) {
                val isPositiveDelta = deltaPercent >= 0.0
                val isGood = if (positiveIsGood) isPositiveDelta else !isPositiveDelta
                val deltaColor = if (isGood) semantic.income else semantic.expense
                val sign = if (deltaPercent > 0) "+" else "-"
                val formatted = "$sign${String.format(Locale.US, "%.1f", abs(deltaPercent)).replace('.', ',')}%"
                Text(
                    text = "$formatted vs. anterior",
                    style = MaterialTheme.typography.labelSmall,
                    color = deltaColor,
                )
            } else if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun TransactionRow(
    transaction: TransactionEntity,
    account: AccountEntity?,
    destinationAccount: AccountEntity?,
    category: CategoryEntity?,
    hideBalances: Boolean,
    onClick: () -> Unit,
    showCardBorder: Boolean = false,
    hasAttachment: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    val type = TransactionType.fromRaw(transaction.type)
    val palette = semantic.chartPalette

    val (circleBg, amountColor, prefix, icon) = when (type) {
        TransactionType.INCOME -> Quad(
            semantic.pillActive,
            semantic.income,
            "+",
            IconCatalog.iconFor(category?.iconKey ?: "attach_money"),
        )
        TransactionType.EXPENSE -> Quad(
            palette.getOrElse((category?.colorIndex ?: 0) % palette.size) { palette.first() },
            MaterialTheme.colorScheme.onSurface,
            "",
            IconCatalog.iconFor(category?.iconKey ?: "category"),
        )
        TransactionType.TRANSFER -> Quad(
            semantic.transfer,
            semantic.transfer,
            "",
            Icons.Rounded.SwapHoriz,
        )
    }

    val iconTint = if (circleBg.luminance() > 0.5f) Color.Black else Color.White

    val secondaryLabel = when (type) {
        TransactionType.TRANSFER -> "${account?.name ?: "Conta"} → ${destinationAccount?.name ?: "Destino"}"
        else -> listOfNotNull(category?.name ?: "Sem categoria", account?.name).joinToString(" • ")
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = if (showCardBorder) MaterialTheme.colorScheme.surface else Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        border = if (showCardBorder) BorderStroke(1.dp, semantic.borderSubtle.copy(alpha = 0.7f)) else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (showCardBorder) 14.dp else 4.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Solid colored circular badge matching the reference transactions list
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(circleBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = type.label,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = transaction.description,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (hasAttachment) {
                        Icon(
                            imageVector = Icons.Rounded.AttachFile,
                            contentDescription = "Tem comprovativo anexado",
                            tint = semantic.income,
                            modifier = Modifier
                                .size(14.dp)
                                .testTag("tx_attachment_badge_${transaction.id}"),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = secondaryLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (hideBalances) "•••• Kz" else "$prefix${CurrencyFormatter.format(transaction.amountCents)}",
                    style = MoneyRowStyle,
                    color = amountColor,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = DateUtils.formatDate(transaction.dateMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.borderSubtle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(semantic.pillActive),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(2.dp))
                TextButton(onClick = onAction) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = semantic.income,
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String = "Eliminar registo?",
    message: String = "Esta ação não pode ser anulada. Os saldos serão recalculados automaticamente.",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text = message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_delete_button"),
            ) {
                Text("Eliminar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = KwanzaTheme.semantic.income,
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
