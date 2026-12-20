package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.domain.model.AccountType
import com.example.domain.model.AccountWithBalance
import com.example.ui.theme.KwanzaTheme
import com.example.ui.theme.MoneyHeroStyle
import com.example.util.CurrencyFormatter
import com.example.util.IconCatalog
import kotlin.math.abs

/**
 * Pillar-style horizontal snap card carousel with right-edge peeking cards:
 * - Page 0: Exclusive "Saldo Total" consolidated mint/aqua/blue gradient card
 * - Pages 1..N: Individual active account gradient cards (no Mastercard logo, no '+' button, no subtitle line)
 * - Animated pill dot indicators underneath
 */
@Composable
fun WalletCarouselSection(
    totalBalanceCents: Long,
    accountsWithBalance: List<AccountWithBalance>,
    hideBalances: Boolean,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    val totalPages = 1 + accountsWithBalance.size
    val pagerState = rememberPagerState(pageCount = { totalPages })
    val palette = semantic.chartPalette

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(start = 16.dp, end = 48.dp),
            pageSpacing = 12.dp,
            flingBehavior = PagerDefaults.flingBehavior(state = pagerState),
            key = { page ->
                if (page == 0) "consolidated" else "acc_${accountsWithBalance.getOrNull(page - 1)?.account?.id ?: page}"
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wallet_carousel_pager"),
        ) { page ->
            val pageOffset = abs(pagerState.getOffsetDistanceInPages(page)).coerceIn(0f, 1f)
            val cardModifier = Modifier.graphicsLayer {
                val scale = lerp(1f, 0.96f, pageOffset)
                scaleX = scale
                scaleY = scale
                alpha = lerp(1f, 0.88f, pageOffset)
            }

            if (page == 0) {
                val consolidatedBalanceCents = if (accountsWithBalance.isNotEmpty()) {
                    accountsWithBalance.sumOf { it.balanceCents }
                } else {
                    totalBalanceCents
                }
                HeroBalanceCard(
                    totalBalanceCents = consolidatedBalanceCents,
                    hideBalances = hideBalances,
                    onCardClick = onCardClick,
                    modifier = cardModifier,
                )
            } else {
                val item = accountsWithBalance[page - 1]
                val gradPair = accountGradientFor(page - 1)
                AccountWalletCard(
                    item = item,
                    gradientColors = gradPair,
                    hideBalances = hideBalances,
                    onCardClick = onCardClick,
                    modifier = cardModifier,
                )
            }
        }

        if (totalPages > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.testTag("wallet_carousel_dots"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(totalPages) { index ->
                    val isActive = pagerState.currentPage == index
                    val dotAccent = if (index == 0) {
                        semantic.heroSheen
                    } else {
                        val accColorIdx = accountsWithBalance.getOrNull(index - 1)?.account?.colorIndex ?: 0
                        palette.getOrElse(accColorIdx % palette.size) { semantic.heroSheen }
                    }
                    val dotWidth by animateDpAsState(
                        targetValue = if (isActive) 20.dp else 6.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "carousel_dot_width",
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isActive) dotAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "carousel_dot_color",
                    )

                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
        }
    }
}

private fun accountGradientFor(index: Int): List<Color> = when (index % 5) {
    0 -> listOf(Color(0xFF42C4A0), Color(0xFF1A73A8), Color(0xFF194B8E)) // Aqua to deep blue (matching Pillar's 2nd card)
    1 -> listOf(Color(0xFFBCEF9A), Color(0xFF63D7A6), Color(0xFF28A48F)) // Lime to emerald
    2 -> listOf(Color(0xFF81B9F5), Color(0xFF4D7BE8), Color(0xFF394BB3)) // Sky to indigo
    3 -> listOf(Color(0xFFF3E496), Color(0xFF9DD99A), Color(0xFF3CA38A)) // Soft gold to sage
    else -> listOf(Color(0xFF6B8078), Color(0xFF33433E), Color(0xFF1A2220)) // Matte slate-green
}

@Composable
private fun AccountWalletCard(
    item: AccountWithBalance,
    gradientColors: List<Color>,
    hideBalances: Boolean,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val account = item.account
    val typeLabel = AccountType.fromRaw(account.type).label
    val isLight = gradientColors.first().luminance() > 0.58f
    val textColor = if (isLight) Color(0xFF101512) else Color.White

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onCardClick)
            .testTag("account_carousel_card_${account.id}"),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = gradientColors,
                        start = Offset(0f, 0f),
                        end = Offset(920f, 640f),
                    ),
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.22f, size.height * 0.14f),
                            radius = size.width * 0.62f,
                        ),
                        radius = size.width * 0.62f,
                        center = Offset(size.width * 0.22f, size.height * 0.14f),
                    )
                    // Subtle contactless arcs top-right
                    val cx = size.width - 34.dp.toPx()
                    val cy = 30.dp.toPx()
                    listOf(5.dp, 9.dp, 13.dp).forEach { r ->
                        drawArc(
                            color = textColor.copy(alpha = 0.52f),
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 30.dp)
                    .align(Alignment.TopStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(textColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = IconCatalog.iconFor(account.iconKey),
                        contentDescription = account.name,
                        tint = textColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column {
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = CurrencyFormatter.format(item.balanceCents, hide = hideBalances),
                style = MoneyHeroStyle.copy(
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .testTag("account_card_balance_${account.id}"),
            )
        }
    }
}
