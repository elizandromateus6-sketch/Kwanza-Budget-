package com.example.domain.model

import androidx.compose.ui.graphics.Color
import com.example.data.local.entities.AccountEntity
import java.text.Normalizer
import java.util.Locale

data class CardGradientPreset(
    val id: String,
    val label: String,
    val startHex: String,
    val endHex: String,
    val accentHex: String = "",
    val darkText: Boolean = false,
)

data class AngolanBankPreset(
    val id: String,
    val badgeTitle: String,
    val displayName: String,
    val aliases: List<String>,
    val startHex: String,
    val endHex: String,
    val accentHex: String = "",
    val darkText: Boolean = false,
    val isQuickChip: Boolean = false,
)

data class ResolvedCardVisual(
    val badgeTitle: String,
    val startColor: Color,
    val endColor: Color,
    val accentColor: Color?,
    val contentColor: Color,
    val iconKey: String,
    val isCash: Boolean,
    val matchedBank: AngolanBankPreset?,
)

object AngolanBankRegistry {

    const val CASH_START_HEX = "#A2F2B6"
    const val CASH_END_HEX = "#3992D8"
    const val CASH_ACCENT_HEX = "#5AE0CE"

    const val DEFAULT_BANK_START_HEX = "#232B2E"
    const val DEFAULT_BANK_END_HEX = "#121719"

    val banks: List<AngolanBankPreset> = listOf(
        AngolanBankPreset(
            id = "bfa",
            badgeTitle = "BFA",
            displayName = "Banco de Fomento Angola",
            aliases = listOf("bfa", "banco de fomento angola", "banco de fomento", "fomento"),
            startHex = "#FF6600",
            endHex = "#D94E00",
            accentHex = "#FFB067",
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "atlantico",
            badgeTitle = "ATLÂNTICO",
            displayName = "Banco Millennium Atlântico",
            aliases = listOf("atlantico", "millennium atlantico", "millennium", "banco atlantico", "bma", "atl"),
            startHex = "#003B5C",
            endHex = "#007791",
            accentHex = "#E6007E",
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "bai",
            badgeTitle = "BAI",
            displayName = "Banco Angolano de Investimentos",
            aliases = listOf("bai", "banco angolano de investimentos", "angolano de investimentos"),
            startHex = "#002855",
            endHex = "#0055A5",
            accentHex = "#62A8E5",
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "bic",
            badgeTitle = "BIC",
            displayName = "Banco BIC",
            aliases = listOf("bic", "banco bic"),
            startHex = "#D90000",
            endHex = "#7F0000",
            accentHex = "#FF6666",
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "bpc",
            badgeTitle = "BPC",
            displayName = "Banco de Poupança e Crédito",
            aliases = listOf("bpc", "banco de poupanca e credito", "poupanca e credito"),
            startHex = "#002147",
            endHex = "#1B365D",
            accentHex = "#D4AF37",
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "sol",
            badgeTitle = "SOL",
            displayName = "Banco Sol",
            aliases = listOf("sol", "banco sol"),
            startHex = "#F59E0B",
            endHex = "#B45309",
            accentHex = "#FDE68A",
            darkText = true,
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "standard_bank",
            badgeTitle = "STANDARD BANK",
            displayName = "Standard Bank Angola",
            aliases = listOf("standard bank", "standard bank angola", "sba"),
            startHex = "#0033A1",
            endHex = "#0052CC",
            accentHex = "#7FB2FF",
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "economico",
            badgeTitle = "ECONÓMICO",
            displayName = "Banco Económico",
            aliases = listOf("economico", "banco economico", "be"),
            startHex = "#4A0E4E",
            endHex = "#7A1C24",
            accentHex = "#D87A9E",
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "keve",
            badgeTitle = "KEVE",
            displayName = "Banco Keve",
            aliases = listOf("keve", "banco keve"),
            startHex = "#005A32",
            endHex = "#008B45",
            accentHex = "#7EE0A5",
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "caixa_angola",
            badgeTitle = "CAIXA ANGOLA",
            displayName = "Banco Caixa Geral Angola",
            aliases = listOf("caixa", "caixa angola", "caixa geral", "bcga", "bca"),
            startHex = "#005CA9",
            endHex = "#003A70",
            accentHex = "#F26522",
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "bci",
            badgeTitle = "BCI",
            displayName = "Banco de Comércio e Indústria",
            aliases = listOf("bci", "banco de comercio e industria", "comercio e industria"),
            startHex = "#0F4C81",
            endHex = "#1D72B8",
            accentHex = "#F5B700",
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "yetu",
            badgeTitle = "YETU",
            displayName = "Banco Yetu",
            aliases = listOf("yetu", "banco yetu"),
            startHex = "#006B3F",
            endHex = "#009B5A",
            accentHex = "#F5C400",
            isQuickChip = true,
        ),
        AngolanBankPreset(
            id = "bni",
            badgeTitle = "BNI",
            displayName = "Banco de Negócios Internacional",
            aliases = listOf("bni", "banco de negocios internacional", "negocios internacional"),
            startHex = "#0B4F3F",
            endHex = "#1B7F65",
            accentHex = "#C9A227",
        ),
        AngolanBankPreset(
            id = "finibanco",
            badgeTitle = "FINIBANCO",
            displayName = "Finibanco Angola",
            aliases = listOf("finibanco", "finibanco angola", "fna"),
            startHex = "#004B87",
            endHex = "#0077C8",
            accentHex = "#7CC4FA",
        ),
        AngolanBankPreset(
            id = "valor",
            badgeTitle = "VALOR",
            displayName = "Banco Valor",
            aliases = listOf("valor", "banco valor"),
            startHex = "#1B2A4A",
            endHex = "#2F4878",
            accentHex = "#00A8E8",
        ),
        AngolanBankPreset(
            id = "vtb",
            badgeTitle = "VTB",
            displayName = "Banco VTB África",
            aliases = listOf("vtb", "vtb africa", "banco vtb"),
            startHex = "#002882",
            endHex = "#009FE3",
            accentHex = "#7CD6FF",
        ),
        AngolanBankPreset(
            id = "access",
            badgeTitle = "ACCESS",
            displayName = "Access Bank Angola",
            aliases = listOf("access", "access bank", "access bank angola"),
            startHex = "#003B71",
            endHex = "#00843D",
            accentHex = "#FF6B00",
        ),
        AngolanBankPreset(
            id = "standard_chartered",
            badgeTitle = "SCB",
            displayName = "Standard Chartered Bank",
            aliases = listOf("standard chartered", "chartered", "scb"),
            startHex = "#0072AA",
            endHex = "#009F4D",
            accentHex = "#91E6B5",
        ),
        AngolanBankPreset(
            id = "bank_of_china",
            badgeTitle = "BOC",
            displayName = "Bank of China",
            aliases = listOf("bank of china", "boc", "banco da china"),
            startHex = "#A6192E",
            endHex = "#6D111F",
            accentHex = "#D4AF37",
        ),
        AngolanBankPreset(
            id = "bmf",
            badgeTitle = "BMF",
            displayName = "Banco Mais Fácil",
            aliases = listOf("bmf", "banco mais facil", "mais facil"),
            startHex = "#1E40AF",
            endHex = "#3B82F6",
            accentHex = "#93C5FD",
        ),
        AngolanBankPreset(
            id = "bda",
            badgeTitle = "BDA",
            displayName = "Banco de Desenvolvimento de Angola",
            aliases = listOf("bda", "banco de desenvolvimento", "desenvolvimento de angola"),
            startHex = "#1E3A2F",
            endHex = "#2E6F40",
            accentHex = "#D4AF37",
        ),
        AngolanBankPreset(
            id = "bch",
            badgeTitle = "BCH",
            displayName = "Banco Comercial do Huambo",
            aliases = listOf("bch", "banco comercial do huambo", "comercial do huambo", "huambo"),
            startHex = "#0A3D62",
            endHex = "#1E6091",
            accentHex = "#85C1E9",
        ),
    )

    val quickChips: List<AngolanBankPreset> = banks.filter { it.isQuickChip }

    val manualGradientPresets: List<CardGradientPreset> = listOf(
        CardGradientPreset("mint_aqua", "Menta", "#A2F2B6", "#3992D8", "#5AE0CE", darkText = true),
        CardGradientPreset("obsidian", "Grafite", "#2C302B", "#121412", "#7BE39A"),
        CardGradientPreset("orange", "Laranja", "#FF6600", "#C2410C", "#FDBA74"),
        CardGradientPreset("ocean", "Oceano", "#003B5C", "#0284C7", "#7DD3FC"),
        CardGradientPreset("crimson", "Rubi", "#D90000", "#7F1D1D", "#FCA5A5"),
        CardGradientPreset("royal", "Índigo", "#312E81", "#6D28D9", "#C4B5FD"),
        CardGradientPreset("emerald", "Esmeralda", "#065F46", "#10B981", "#A7F3D0"),
        CardGradientPreset("gold", "Ouro", "#F59E0B", "#B45309", "#FDE68A", darkText = true),
        CardGradientPreset("plum", "Bordeaux", "#4A0E4E", "#881337", "#F9A8D4"),
        CardGradientPreset("teal", "Petróleo", "#0F766E", "#134E4A", "#5EEAD4"),
    )

    fun normalize(input: String): String {
        val nfd = Normalizer.normalize(input.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return nfd
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9 ]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Real-time, case- and accent-insensitive Angolan bank matcher.
     * Supports exact siglas (e.g., "BFA", "BAI", "ATL"), full names, and partial queries.
     */
    fun matchBank(input: String): AngolanBankPreset? {
        val q = normalize(input)
        if (q.length < 2) return null

        // 1. Exact alias match
        banks.firstOrNull { bank ->
            bank.aliases.any { normalize(it) == q }
        }?.let { return it }

        // 2. Word-boundary / phrase match (prefer longest matching alias to avoid "be" stealing "bch" etc.)
        val phraseMatches = banks.flatMap { bank ->
            bank.aliases.mapNotNull { alias ->
                val na = normalize(alias)
                if (na.length >= 3 && (q.contains(na) || (q.length >= 4 && na.contains(q)))) {
                    na.length to bank
                } else null
            }
        }
        return phraseMatches.maxByOrNull { it.first }?.second
    }

    fun resolveForAccount(account: AccountEntity): ResolvedCardVisual {
        val accountType = AccountType.fromRaw(account.type)
        if (accountType == AccountType.CASH) {
            return ResolvedCardVisual(
                badgeTitle = account.cardTitle.ifBlank { "CARTEIRA" }.uppercase(Locale.ROOT),
                startColor = parseHexColor(account.cardStartHex.ifBlank { CASH_START_HEX }, Color(0xFFA2F2B6)),
                endColor = parseHexColor(account.cardEndHex.ifBlank { CASH_END_HEX }, Color(0xFF3992D8)),
                accentColor = parseHexColorOrNull(account.cardAccentHex.ifBlank { CASH_ACCENT_HEX }),
                contentColor = if (account.cardTextDark || (account.cardStartHex.isBlank())) Color(0xFF101512) else Color.White,
                iconKey = "wallet",
                isCash = true,
                matchedBank = null,
            )
        }

        val bankLookup = account.bankName.ifBlank { account.name }
        val matched = matchBank(bankLookup)

        if (account.isCustomVisual && account.cardStartHex.isNotBlank() && account.cardEndHex.isNotBlank()) {
            return ResolvedCardVisual(
                badgeTitle = account.cardTitle.ifBlank { matched?.badgeTitle ?: bankLookup }.uppercase(Locale.ROOT).take(18),
                startColor = parseHexColor(account.cardStartHex, Color(0xFF232B2E)),
                endColor = parseHexColor(account.cardEndHex, Color(0xFF121719)),
                accentColor = parseHexColorOrNull(account.cardAccentHex),
                contentColor = if (account.cardTextDark) Color(0xFF121412) else Color.White,
                iconKey = "account_balance",
                isCash = false,
                matchedBank = matched,
            )
        }

        if (matched != null) {
            return ResolvedCardVisual(
                badgeTitle = account.cardTitle.ifBlank { matched.badgeTitle }.uppercase(Locale.ROOT).take(18),
                startColor = parseHexColor(matched.startHex, Color(0xFF002855)),
                endColor = parseHexColor(matched.endHex, Color(0xFF0055A5)),
                accentColor = parseHexColorOrNull(matched.accentHex),
                contentColor = if (matched.darkText) Color(0xFF14110A) else Color.White,
                iconKey = "account_balance",
                isCash = false,
                matchedBank = matched,
            )
        }

        val fallbackStart = account.cardStartHex.ifBlank { DEFAULT_BANK_START_HEX }
        val fallbackEnd = account.cardEndHex.ifBlank { DEFAULT_BANK_END_HEX }
        return ResolvedCardVisual(
            badgeTitle = account.cardTitle.ifBlank { bankLookup.ifBlank { "BANCO" } }.uppercase(Locale.ROOT).take(18),
            startColor = parseHexColor(fallbackStart, Color(0xFF232B2E)),
            endColor = parseHexColor(fallbackEnd, Color(0xFF121719)),
            accentColor = parseHexColorOrNull(account.cardAccentHex.ifBlank { "#67D2D6" }),
            contentColor = if (account.cardTextDark) Color(0xFF121412) else Color.White,
            iconKey = "account_balance",
            isCash = false,
            matchedBank = null,
        )
    }

    fun parseHexColor(hex: String, fallback: Color): Color =
        parseHexColorOrNull(hex) ?: fallback

    fun parseHexColorOrNull(hex: String): Color? {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6 && clean.length != 8) return null
        return runCatching {
            val full = if (clean.length == 6) "FF$clean" else clean
            Color(full.toLong(16))
        }.getOrNull()
    }

    fun hueToHexPair(hue: Float): Pair<String, String> {
        val startArgb = android.graphics.Color.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), 0.78f, 0.85f))
        val endArgb = android.graphics.Color.HSVToColor(floatArrayOf(((hue + 22f) % 360f), 0.85f, 0.48f))
        return String.format("#%06X", 0xFFFFFF and startArgb) to String.format("#%06X", 0xFFFFFF and endArgb)
    }
}
