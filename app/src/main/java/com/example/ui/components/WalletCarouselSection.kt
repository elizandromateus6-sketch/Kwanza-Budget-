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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.domain.model.AccountWithBalance
import com.example.domain.model.AngolanBankRegistry
import com.example.ui.theme.KwanzaTheme
import kotlin.math.abs

/**
 * Pillar-style horizontal snap card carousel displaying individual active account cards
 * (with official Angolan bank themes, cash wallet visual, or custom colors) and animated pill dots.
 */
@Composable
fun WalletCarouselSection(
    totalBalanceCents: Long,
    accountsWithBalance: List<AccountWithBalance>,
    hideBalances: Boolean,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (accountsWithBalance.isEmpty()) return

    val semantic = KwanzaTheme.semantic
    val totalPages = accountsWithBalance.size
    val pagerState = rememberPagerState(pageCount = { totalPages })

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(start = 16.dp, end = if (totalPages > 1) 48.dp else 16.dp),
            pageSpacing = 12.dp,
            flingBehavior = PagerDefaults.flingBehavior(state = pagerState),
            key = { page -> "acc_${accountsWithBalance[page].account.id}" },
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

            val item = accountsWithBalance[page]
            val visual = remember(item.account) {
                AngolanBankRegistry.resolveForAccount(item.account)
            }

            BankCardPreview(
                visual = visual,
                accountName = item.account.name,
                balanceCents = item.balanceCents,
                hideBalances = hideBalances,
                height = 172.dp,
                onClick = onCardClick,
                cardTestTag = "account_carousel_card_${item.account.id}",
                balanceTestTag = "account_card_balance_${item.account.id}",
                modifier = cardModifier,
            )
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
                    val acc = accountsWithBalance.getOrNull(index)?.account
                    val dotAccent = if (acc != null) {
                        val visual = AngolanBankRegistry.resolveForAccount(acc)
                        visual.startColor
                    } else {
                        semantic.heroSheen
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
