package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.pow

data class InterestCalculationResult(
    val principalCents: Long,
    val totalContributionsCents: Long,
    val interestCents: Long,
    val finalAmountCents: Long,
)

/**
 * Pure, crash-free arithmetic evaluator for the standard calculator and
 * simple / compound interest calculator in Kwanzas (AOA/Kz).
 */
object CalculatorEngine {

    fun evaluateExpression(raw: String): Double? {
        val clean = raw
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", ".")
            .replace(" ", "")
        if (clean.isBlank()) return null

        val parser = ExprParser(clean)
        return runCatching {
            val result = parser.parse()
            if (result.isNaN() || result.isInfinite()) null else result
        }.getOrNull()
    }

    fun formatCalculatorNumber(value: Double): String {
        val symbols = DecimalFormatSymbols(Locale.forLanguageTag("pt-AO")).apply {
            decimalSeparator = ','
            groupingSeparator = '.'
        }
        val formatter = DecimalFormat("#,##0.######", symbols)
        return formatter.format(if (value == -0.0) 0.0 else value)
    }

    fun calculateSimpleInterest(
        principalCents: Long,
        ratePercent: Double,
        periods: Int,
        isAnnualRate: Boolean,
        isYearsPeriod: Boolean,
    ): InterestCalculationResult {
        val safePrincipal = principalCents.coerceAtLeast(0L)
        val safePeriods = periods.coerceAtLeast(0)
        val monthlyRate = if (isAnnualRate) (ratePercent / 100.0) / 12.0 else ratePercent / 100.0
        val months = if (isYearsPeriod) safePeriods * 12 else safePeriods
        val interestCents = (safePrincipal.toDouble() * monthlyRate * months.toDouble()).toLong().coerceAtLeast(0L)
        return InterestCalculationResult(
            principalCents = safePrincipal,
            totalContributionsCents = 0L,
            interestCents = interestCents,
            finalAmountCents = safePrincipal + interestCents,
        )
    }

    fun calculateCompoundInterest(
        principalCents: Long,
        monthlyContributionCents: Long,
        ratePercent: Double,
        periods: Int,
        isAnnualRate: Boolean,
        isYearsPeriod: Boolean,
    ): InterestCalculationResult {
        val safePrincipal = principalCents.coerceAtLeast(0L).toDouble()
        val safeContribution = monthlyContributionCents.coerceAtLeast(0L).toDouble()
        val safePeriods = periods.coerceAtLeast(0)
        val months = if (isYearsPeriod) safePeriods * 12 else safePeriods
        val monthlyRate = if (isAnnualRate) {
            (1.0 + (ratePercent / 100.0)).pow(1.0 / 12.0) - 1.0
        } else {
            ratePercent / 100.0
        }

        val compoundedPrincipal = safePrincipal * (1.0 + monthlyRate).pow(months.toDouble())
        val compoundedContributions = if (monthlyRate == 0.0 || months == 0) {
            safeContribution * months
        } else {
            safeContribution * (((1.0 + monthlyRate).pow(months.toDouble()) - 1.0) / monthlyRate)
        }
        val finalDouble = compoundedPrincipal + compoundedContributions
        val totalContributions = (safeContribution * months).toLong()
        val investedTotal = safePrincipal.toLong() + totalContributions
        val finalCents = finalDouble.toLong().coerceAtLeast(investedTotal)
        return InterestCalculationResult(
            principalCents = safePrincipal.toLong(),
            totalContributionsCents = totalContributions,
            interestCents = (finalCents - investedTotal).coerceAtLeast(0L),
            finalAmountCents = finalCents,
        )
    }

    private class ExprParser(private val input: String) {
        private var pos = 0

        fun parse(): Double {
            val value = parseAddSub()
            if (pos < input.length) error("Unexpected character")
            return value
        }

        private fun parseAddSub(): Double {
            var left = parseMulDiv()
            while (pos < input.length) {
                when (input[pos]) {
                    '+' -> {
                        pos++
                        left += parseMulDiv()
                    }
                    '-' -> {
                        pos++
                        left -= parseMulDiv()
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseMulDiv(): Double {
            var left = parseUnary()
            while (pos < input.length) {
                when (input[pos]) {
                    '*' -> {
                        pos++
                        left *= parseUnary()
                    }
                    '/' -> {
                        pos++
                        val divisor = parseUnary()
                        if (divisor == 0.0) error("Division by zero")
                        left /= divisor
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            if (pos < input.length && input[pos] == '+') {
                pos++
                return parseUnary()
            }
            if (pos < input.length && input[pos] == '-') {
                pos++
                return -parseUnary()
            }
            var value = parsePrimary()
            while (pos < input.length && input[pos] == '%') {
                pos++
                value /= 100.0
            }
            return value
        }

        private fun parsePrimary(): Double {
            if (pos >= input.length) error("Unexpected end")
            if (input[pos] == '(') {
                pos++
                val v = parseAddSub()
                if (pos < input.length && input[pos] == ')') pos++
                return v
            }
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                pos++
            }
            if (start == pos) error("Expected number")
            return input.substring(start, pos).toDouble()
        }
    }
}
