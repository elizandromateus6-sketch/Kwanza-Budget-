package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Pillar-inspired matte obsidian & soft-sage palette harmonized with Kwanza Budget accents
val OledBlack = Color(0xFF0E0F0D)
val LimePrimary = Color(0xFFC6FF33)
val LimeDim = Color(0xFF9ECC24)
val LimeDeep = Color(0xFF4F6B0B)
val LimeGlow = Color(0xFF253009)

// Pillar soft off-white / sage primary surfaces (circular action buttons & active period pill)
val PillarLightPill = Color(0xFFE7EDE3)
val PillarOnLightPill = Color(0xFF121411)

// Pillar vivid mint / aqua / cyan gradient stops for hero wallet cards
val PillarMintStart = Color(0xFFA2F2B6)
val PillarAquaMid = Color(0xFF5AE0CE)
val PillarBlueEnd = Color(0xFF3992D8)

// Matte charcoal dark surfaces matching the reference screenshots
val GraphiteCard = Color(0xFF181A17)
val GraphiteElevated = Color(0xFF212420)
val GraphitePill = Color(0xFF262A24)
val GraphiteBorder = Color(0xFF2D312A)
val GraphiteHandle = Color(0xFF454B40)
val GraphiteTextPrimary = Color(0xFFF6F8F4)
val GraphiteTextSecondary = Color(0xFFA3AAA0)
val GraphiteTextMuted = Color(0xFF6F766C)

// Metallic sheen highlights for hero wallet card
val CardMetallicDark = Color(0xFF111310)
val CardMetallicMid = Color(0xFF1D241E)
val CardMetallicSheen = PillarAquaMid

// Pastel-vibrant category accents inspired by Pillar's Spending Donut ring
val AccentPink = Color(0xFFF7B5B8)
val AccentAmber = Color(0xFFF1E97B)
val AccentEmerald = Color(0xFF7BE39A)
val AccentTeal = Color(0xFF67D2D6)
val AccentViolet = Color(0xFFC5A3F7)
val AccentBlue = Color(0xFF7DB4F5)
val AccentCoral = Color(0xFFFF7A7E)
val AccentOrange = Color(0xFFF5B278)
val AccentSlate = Color(0xFF8C98A4)
val AccentLime = LimePrimary

// Brand Identity & Floating Action Button accents
val BrandEmerald = Color(0xFF65E2A6)
val BrandEmeraldDeep = Color(0xFF1D7A56)
val BrandTeal = PillarAquaMid
val BrandGold = Color(0xFFE7FF99)

val CategoryPaletteColors: List<Color> = listOf(
    AccentEmerald,
    AccentAmber,
    AccentPink,
    AccentTeal,
    AccentViolet,
    AccentBlue,
    AccentCoral,
    LimePrimary,
    AccentOrange,
    AccentSlate,
)

// Clean Light Mode alternative (optional toggle in Settings)
val LightBg = Color(0xFFF3F6F1)
val LightCard = Color(0xFFFFFFFF)
val LightElevated = Color(0xFFE7ECE4)
val LightPill = Color(0xFFDCECE2)
val LightBorder = Color(0xFFD2DACD)
val LightTextPrimary = Color(0xFF10120F)
val LightTextSecondary = Color(0xFF535B50)

// Financial Semantic Colors
val IncomeEmeraldDark = Color(0xFF7BE39A)
val IncomeEmeraldLight = Color(0xFF1C7C4B)
val IncomeContainerDark = Color(0xFF16271C)
val IncomeContainerLight = Color(0xFFE1F7E9)

val ExpenseCoralDark = Color(0xFFFF7A7E)
val ExpenseCoralLight = Color(0xFFC83E3B)
val ExpenseContainerDark = Color(0xFF2D191A)
val ExpenseContainerLight = Color(0xFFFCEAEA)

val TransferBlueDark = Color(0xFF67D2D6)
val TransferBlueLight = Color(0xFF186D73)
val TransferContainerDark = Color(0xFF122628)
val TransferContainerLight = Color(0xFFE1F3F4)

val WarningAmberDark = Color(0xFFF1E97B)
val WarningAmberLight = Color(0xFFB4690E)

@Immutable
data class KwanzaSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val transfer: Color,
    val transferContainer: Color,
    val warning: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroSheen: Color,
    val heroText: Color,
    val heroSubtext: Color,
    val borderSubtle: Color,
    val pillActive: Color,
    val actionCircle: Color,
    val onActionCircle: Color,
    val handle: Color,
    val chartPalette: List<Color>,
)

val DarkKwanzaColors = KwanzaSemanticColors(
    income = IncomeEmeraldDark,
    incomeContainer = IncomeContainerDark,
    expense = ExpenseCoralDark,
    expenseContainer = ExpenseContainerDark,
    transfer = TransferBlueDark,
    transferContainer = TransferContainerDark,
    warning = WarningAmberDark,
    heroStart = PillarMintStart,
    heroEnd = PillarBlueEnd,
    heroSheen = PillarAquaMid,
    heroText = PillarOnLightPill,
    heroSubtext = Color(0xFF1F3836),
    borderSubtle = GraphiteBorder,
    pillActive = GraphitePill,
    actionCircle = PillarLightPill,
    onActionCircle = PillarOnLightPill,
    handle = GraphiteHandle,
    chartPalette = CategoryPaletteColors,
)

val LightKwanzaColors = KwanzaSemanticColors(
    income = IncomeEmeraldLight,
    incomeContainer = IncomeContainerLight,
    expense = ExpenseCoralLight,
    expenseContainer = ExpenseContainerLight,
    transfer = TransferBlueLight,
    transferContainer = TransferContainerLight,
    warning = WarningAmberLight,
    heroStart = PillarMintStart,
    heroEnd = PillarBlueEnd,
    heroSheen = PillarAquaMid,
    heroText = PillarOnLightPill,
    heroSubtext = Color(0xFF1F3836),
    borderSubtle = LightBorder,
    pillActive = LightPill,
    actionCircle = Color(0xFF181A17),
    onActionCircle = Color.White,
    handle = LightBorder,
    chartPalette = listOf(
        Color(0xFF16A34A),
        Color(0xFFCA8A04),
        Color(0xFFE11D48),
        Color(0xFF0D9488),
        Color(0xFF7C3AED),
        Color(0xFF2563EB),
        Color(0xFFEA580C),
        Color(0xFF65A30D),
        Color(0xFFD97706),
        Color(0xFF475569),
    ),
)

val LocalKwanzaColors = staticCompositionLocalOf { DarkKwanzaColors }
