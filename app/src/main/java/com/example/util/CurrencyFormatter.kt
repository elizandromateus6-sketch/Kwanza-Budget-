package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object CurrencyFormatter {
    private val angolaSymbols = DecimalFormatSymbols(Locale.forLanguageTag("pt-AO")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val kwanzaFormat = DecimalFormat("#,##0.00", angolaSymbols)
    private val kwanzaCompactFormat = DecimalFormat("#,##0", angolaSymbols)

    fun format(amountCents: Long, hide: Boolean = false, showSign: Boolean = false): String {
        if (hide) return "•••••• Kz"
        val isNegative = amountCents < 0L
        val absValue = abs(amountCents).toDouble() / 100.0
        val formatted = kwanzaFormat.format(absValue)
        val sign = when {
            isNegative -> "-"
            showSign && amountCents > 0L -> "+"
            else -> ""
        }
        return "$sign$formatted Kz"
    }

    fun formatShort(amountCents: Long): String {
        val absValue = abs(amountCents).toDouble() / 100.0
        val prefix = if (amountCents < 0L) "-" else ""
        return when {
            absValue >= 1_000_000.0 -> {
                val m = absValue / 1_000_000.0
                "$prefix${String.format(Locale.US, "%.1f", m).replace('.', ',')}M"
            }
            absValue >= 1_000.0 -> {
                val k = absValue / 1_000.0
                "$prefix${String.format(Locale.US, "%.0f", k)}k"
            }
            else -> "$prefix${kwanzaCompactFormat.format(absValue)}"
        }
    }

    fun formatInputValue(amountCents: Long): String {
        if (amountCents == 0L) return ""
        val value = amountCents.toDouble() / 100.0
        return if (amountCents % 100L == 0L) {
            (amountCents / 100L).toString()
        } else {
            String.format(Locale.US, "%.2f", value).replace('.', ',')
        }
    }

    /**
     * Parses user-typed monetary strings in Portuguese/Angolan or standard format:
     * e.g., "12500", "12500,50", "12.500,50", "12500.50", "12 500,00"
     * Returns null if invalid or negative.
     */
    fun parseToCents(raw: String): Long? {
        val cleaned = raw.trim()
            .replace("Kz", "", ignoreCase = true)
            .replace("AOA", "", ignoreCase = true)
            .replace(" ", "")
            .replace("\u00A0", "")
        if (cleaned.isEmpty()) return null
        if (cleaned.startsWith("-")) return null

        val normalized = when {
            cleaned.contains(",") && cleaned.contains(".") -> {
                val lastComma = cleaned.lastIndexOf(',')
                val lastDot = cleaned.lastIndexOf('.')
                if (lastComma > lastDot) {
                    // Format 1.234,56 -> 1234.56
                    cleaned.replace(".", "").replace(",", ".")
                } else {
                    // Format 1,234.56 -> 1234.56
                    cleaned.replace(",", "")
                }
            }
            cleaned.contains(",") -> {
                cleaned.replace(",", ".")
            }
            else -> cleaned
        }

        val value = normalized.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value < 0.0) return null
        return (value * 100.0).roundToLong()
    }
}
