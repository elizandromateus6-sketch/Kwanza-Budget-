package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val ptLocale = Locale.forLanguageTag("pt-AO")

    fun formatDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", ptLocale)
        return sdf.format(Date(epochMillis))
    }

    fun formatDayMonth(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd/MM", ptLocale)
        return sdf.format(Date(epochMillis))
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        val sdf = SimpleDateFormat("MMMM yyyy", ptLocale)
        val raw = sdf.format(cal.time)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ptLocale) else it.toString() }
    }

    fun formatShortMonth(year: Int, monthZeroBased: Int): String {
        val months = listOf("Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez")
        return months.getOrElse(monthZeroBased) { "?" }
    }

    fun formatRelativeHeader(epochMillis: Long): String {
        val today = startOfDay(System.currentTimeMillis())
        val target = startOfDay(epochMillis)
        val diffDays = ((today - target) / 86_400_000L).toInt()
        return when (diffDays) {
            0 -> "Hoje • ${formatDate(epochMillis)}"
            1 -> "Ontem • ${formatDate(epochMillis)}"
            else -> formatDate(epochMillis)
        }
    }

    fun parseDate(input: String): Long? {
        val trimmed = input.trim()
        val sdf = SimpleDateFormat("dd/MM/yyyy", ptLocale).apply { isLenient = false }
        return runCatching {
            val date = sdf.parse(trimmed) ?: return null
            normalizeToNoon(date.time)
        }.getOrNull()
    }

    fun normalizeToNoon(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun startOfDay(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDay(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun startOfWeek(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfWeek(epochMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfWeek(epochMillis)
            add(Calendar.DAY_OF_YEAR, 6)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun startOfMonth(year: Int, monthZeroBased: Int): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfMonth(year: Int, monthZeroBased: Int): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        return cal.timeInMillis
    }

    fun startOfYear(year: Int): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, Calendar.JANUARY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfYear(year: Int): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, Calendar.DECEMBER, 31, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun yearMonthOf(epochMillis: Long): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun previousMonth(year: Int, monthZeroBased: Int): Pair<Int, Int> {
        return if (monthZeroBased == 0) (year - 1) to 11 else year to (monthZeroBased - 1)
    }
}
