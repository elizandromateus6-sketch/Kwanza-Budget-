package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ResolvedCardVisual
import com.example.ui.theme.MoneyHeroStyle
import com.example.util.CurrencyFormatter

/**
 * Clean, institutional-grade bank & cash wallet card used identically in the
 * account editor live preview and the Home "Cartões & Contas" carousel.
 */
@Composable
fun BankCardPreview(
    visual: ResolvedCardVisual,
    accountName: String,
    balanceCents: Long,
    hideBalances: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 172.dp,
    onClick: (() -> Unit)? = null,
    cardTestTag: String? = null,
    balanceTestTag: String? = null,
) {
    val contentColor = visual.contentColor
    val shape = RoundedCornerShape(24.dp)

    val surfaceModifier = modifier
        .fillMaxWidth()
        .height(height)
        .clip(shape)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }
        .border(
            width = 1.dp,
            color = contentColor.copy(alpha = 0.14f),
            shape = shape,
        )
        .let { m -> if (cardTestTag != null) m.testTag(cardTestTag) else m }

    Surface(
        modifier = surfaceModifier,
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(visual.startColor, visual.endColor),
                        start = Offset(0f, 0f),
                        end = Offset(980f, 640f),
                    ),
                )
                .drawBehind {
                    // Subtle top-left sheen for tactile depth
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.18f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.12f),
                            radius = size.width * 0.58f,
                        ),
                        radius = size.width * 0.58f,
                        center = Offset(size.width * 0.18f, size.height * 0.12f),
                    )

                    // Institutional accent ribbon / glow (e.g., Atlântico magenta, BPC gold)
                    visual.accentColor?.let { accent ->
                        val ribbonPath = Path().apply {
                            moveTo(size.width * 0.58f, size.height)
                            quadraticTo(
                                size.width * 0.80f,
                                size.height * 0.45f,
                                size.width + 12f,
                                size.height * 0.24f,
                            )
                            lineTo(size.width + 12f, size.height)
                            close()
                        }
                        drawPath(
                            path = ribbonPath,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.30f),
                                    accent.copy(alpha = 0.08f),
                                ),
                                start = Offset(size.width * 0.65f, size.height * 0.25f),
                                end = Offset(size.width, size.height),
                            ),
                        )
                        // Thin refined accent stripe along bottom-right
                        drawArc(
                            color = accent.copy(alpha = 0.55f),
                            startAngle = 155f,
                            sweepAngle = 115f,
                            useCenter = false,
                            topLeft = Offset(size.width * 0.62f, size.height * 0.18f),
                            size = Size(size.width * 0.64f, size.height * 1.15f),
                            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    // Contactless NFC wave indicator top-right
                    val cx = size.width - 34.dp.toPx()
                    val cy = 30.dp.toPx()
                    listOf(5.dp, 9.dp, 13.dp).forEach { r ->
                        drawArc(
                            color = contentColor.copy(alpha = 0.56f),
                            startAngle = -55f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(cx - r.toPx(), cy - r.toPx()),
                            size = Size(r.toPx() * 2f, r.toPx() * 2f),
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            // Top-left: Chip + Bank Sigla (or Wallet icon for Dinheiro Físico)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 34.dp)
                    .align(Alignment.TopStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (visual.isCash) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = "Dinheiro Físico",
                            tint = contentColor,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                } else {
                    CardChipMark(
                        tint = contentColor,
                        modifier = Modifier.size(width = 30.dp, height = 22.dp),
                    )
                }

                Text(
                    text = visual.badgeTitle.ifBlank { if (visual.isCash) "CARTEIRA" else "BANCO" },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.3.sp,
                        fontSize = if (visual.badgeTitle.length > 11) 12.sp else 14.sp,
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Center: Account name
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.CenterStart)
                    .padding(top = 6.dp),
            ) {
                Text(
                    text = accountName.ifBlank { if (visual.isCash) "Dinheiro em mão" else "Nome da conta" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                    ),
                    color = contentColor.copy(alpha = if (accountName.isBlank()) 0.65f else 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (visual.isCash) "Dinheiro Físico" else (visual.matchedBank?.displayName ?: "Conta Bancária"),
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.70f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Bottom-left: Balance in Kz
            Text(
                text = CurrencyFormatter.format(balanceCents, hide = hideBalances),
                style = MoneyHeroStyle.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .let { m -> if (balanceTestTag != null) m.testTag(balanceTestTag) else m },
            )
        }
    }
}

@Composable
private fun CardChipMark(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        drawRoundRect(
            color = tint.copy(alpha = 0.24f),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.68f),
            cornerRadius = corner,
            style = Stroke(width = 1.15.dp.toPx()),
        )
        val w = size.width
        val h = size.height
        val stroke = 0.95.dp.toPx()
        // Horizontal and vertical chip contact lines
        drawLine(tint.copy(alpha = 0.62f), Offset(0f, h * 0.36f), Offset(w * 0.32f, h * 0.36f), strokeWidth = stroke)
        drawLine(tint.copy(alpha = 0.62f), Offset(0f, h * 0.66f), Offset(w * 0.32f, h * 0.66f), strokeWidth = stroke)
        drawLine(tint.copy(alpha = 0.62f), Offset(w * 0.68f, h * 0.36f), Offset(w, h * 0.36f), strokeWidth = stroke)
        drawLine(tint.copy(alpha = 0.62f), Offset(w * 0.68f, h * 0.66f), Offset(w, h * 0.66f), strokeWidth = stroke)
        drawLine(tint.copy(alpha = 0.62f), Offset(w * 0.32f, 0f), Offset(w * 0.32f, h), strokeWidth = stroke)
        drawLine(tint.copy(alpha = 0.62f), Offset(w * 0.68f, 0f), Offset(w * 0.68f, h), strokeWidth = stroke)
    }
}
