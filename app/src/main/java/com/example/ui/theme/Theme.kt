package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = AccentEmerald,
    onPrimary = PillarOnLightPill,
    primaryContainer = GraphitePill,
    onPrimaryContainer = AccentEmerald,
    secondary = PillarAquaMid,
    onSecondary = PillarOnLightPill,
    secondaryContainer = IncomeContainerDark,
    onSecondaryContainer = AccentEmerald,
    tertiary = AccentBlue,
    onTertiary = PillarOnLightPill,
    tertiaryContainer = TransferContainerDark,
    onTertiaryContainer = AccentTeal,
    background = OledBlack,
    onBackground = GraphiteTextPrimary,
    surface = GraphiteCard,
    onSurface = GraphiteTextPrimary,
    surfaceVariant = GraphiteElevated,
    onSurfaceVariant = GraphiteTextSecondary,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = GraphiteCard,
    surfaceContainer = GraphiteCard,
    surfaceContainerHigh = GraphiteElevated,
    surfaceContainerHighest = GraphitePill,
    outline = GraphiteBorder,
    outlineVariant = GraphiteElevated,
    error = ExpenseCoralDark,
    onError = PillarOnLightPill,
    errorContainer = ExpenseContainerDark,
    onErrorContainer = ExpenseCoralDark,
)

private val LightColorScheme = lightColorScheme(
    primary = LightTextPrimary,
    onPrimary = PillarMintStart,
    primaryContainer = LightPill,
    onPrimaryContainer = LightTextPrimary,
    secondary = BrandEmeraldDeep,
    onSecondary = Color.White,
    secondaryContainer = IncomeContainerLight,
    onSecondaryContainer = IncomeEmeraldLight,
    tertiary = TransferBlueLight,
    onTertiary = Color.White,
    tertiaryContainer = TransferContainerLight,
    onTertiaryContainer = TransferBlueLight,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightCard,
    onSurface = LightTextPrimary,
    surfaceVariant = LightElevated,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightCard,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightElevated,
    surfaceContainerHighest = LightPill,
    outline = LightBorder,
    outlineVariant = LightElevated,
    error = ExpenseCoralLight,
    onError = Color.White,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = ExpenseCoralLight,
)

val KwanzaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object KwanzaTheme {
    val semantic: KwanzaSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalKwanzaColors.current
}

@Composable
fun KwanzaBudgetTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkKwanzaColors else LightKwanzaColors

    CompositionLocalProvider(LocalKwanzaColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KwanzaTypography,
            shapes = KwanzaShapes,
            content = content,
        )
    }
}
