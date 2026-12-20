package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldDeep
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.KwanzaTheme

/**
 * Abstract geometric brand emblem for Kwanza Budget:
 * an upward progression arc intertwined with a stylized 'K'
 * and a refined leaf/growth fold accent in emerald green, teal, and gold.
 */
@Composable
fun KwanzaBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    showContainer: Boolean = true,
) {
    val borderColor = KwanzaTheme.semantic.borderSubtle
    val containerBg = MaterialTheme.colorScheme.surface

    val emblemContent: @Composable () -> Unit = {
        Canvas(
            modifier = Modifier
                .size(if (showContainer) size * 0.72f else size)
                .semantics { contentDescription = "Logótipo Kwanza Budget" },
        ) {
            val w = this.size.width
            val h = this.size.height
            val strokeThin = w * 0.09f
            val strokeMain = w * 0.115f

            // Subtle soft emerald glow behind the emblem
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BrandEmerald.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.52f, h * 0.50f),
                    radius = w * 0.52f,
                ),
                radius = w * 0.52f,
                center = Offset(w * 0.52f, h * 0.50f),
            )

            // 1. Stylized 'K' vertical spine (emerald -> teal gradient)
            val spinePath = Path().apply {
                moveTo(w * 0.26f, h * 0.16f)
                lineTo(w * 0.26f, h * 0.84f)
            }
            drawPath(
                path = spinePath,
                brush = Brush.linearGradient(
                    colors = listOf(BrandTeal, BrandEmerald, BrandEmeraldDeep),
                    start = Offset(w * 0.26f, h * 0.16f),
                    end = Offset(w * 0.26f, h * 0.84f),
                ),
                style = Stroke(width = strokeMain, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // 2. Stylized 'K' lower diagonal leg (balanced downward stroke)
            val lowerLegPath = Path().apply {
                moveTo(w * 0.36f, h * 0.50f)
                lineTo(w * 0.72f, h * 0.82f)
            }
            drawPath(
                path = lowerLegPath,
                brush = Brush.linearGradient(
                    colors = listOf(BrandEmerald, BrandTeal),
                    start = Offset(w * 0.36f, h * 0.50f),
                    end = Offset(w * 0.72f, h * 0.82f),
                ),
                style = Stroke(width = strokeMain * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // 3. Upward progression arc sweeping through the 'K' from bottom-left to top-right
            val progressionArc = Path().apply {
                moveTo(w * 0.14f, h * 0.74f)
                cubicTo(
                    w * 0.34f, h * 0.64f,
                    w * 0.50f, h * 0.38f,
                    w * 0.82f, h * 0.20f,
                )
            }
            drawPath(
                path = progressionArc,
                brush = Brush.linearGradient(
                    colors = listOf(BrandEmerald, BrandTeal, BrandGold),
                    start = Offset(w * 0.14f, h * 0.74f),
                    end = Offset(w * 0.82f, h * 0.20f),
                ),
                style = Stroke(width = strokeThin, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // 4. Growth leaf fold at the upper tip of the 'K' / progression arc
            val leafPath = Path().apply {
                moveTo(w * 0.57f, h * 0.34f)
                quadraticTo(w * 0.64f, h * 0.12f, w * 0.86f, h * 0.16f)
                quadraticTo(w * 0.82f, h * 0.36f, w * 0.57f, h * 0.34f)
                close()
            }
            drawPath(
                path = leafPath,
                brush = Brush.linearGradient(
                    colors = listOf(BrandEmerald, BrandTeal, BrandGold.copy(alpha = 0.92f)),
                    start = Offset(w * 0.57f, h * 0.34f),
                    end = Offset(w * 0.86f, h * 0.16f),
                ),
            )

            // Subtle gold highlight vein inside the leaf fold
            val veinPath = Path().apply {
                moveTo(w * 0.60f, h * 0.32f)
                quadraticTo(w * 0.71f, h * 0.24f, w * 0.81f, h * 0.19f)
            }
            drawPath(
                path = veinPath,
                color = BrandGold.copy(alpha = 0.85f),
                style = Stroke(width = w * 0.032f, cap = StrokeCap.Round),
            )

            // Crisp small gold balance node at the pivot of the 'K'
            drawCircle(
                color = BrandGold,
                radius = w * 0.048f,
                center = Offset(w * 0.26f, h * 0.50f),
            )
        }
    }

    if (showContainer) {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.30f))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            containerBg,
                            BrandEmeraldDeep.copy(alpha = 0.22f),
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(120f, 120f),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            BrandEmerald.copy(alpha = 0.45f),
                            borderColor,
                            BrandGold.copy(alpha = 0.35f),
                        ),
                    ),
                    shape = RoundedCornerShape(size * 0.30f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            emblemContent()
        }
    } else {
        Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
            emblemContent()
        }
    }
}
