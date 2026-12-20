package com.example.domain.service

import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.TransactionEntity
import com.example.domain.model.AccountWithBalance
import com.example.domain.model.CategoryBreakdownItem
import com.example.domain.model.DashboardMetrics
import com.example.domain.model.HistoryFilterState
import com.example.domain.model.HistoryPeriodFilter
import com.example.domain.model.HistoryTypeFilter
import com.example.domain.model.MonthlyEvolutionPoint
import com.example.domain.model.PeriodSummary
import com.example.domain.model.ReportPeriod
import com.example.domain.model.TransactionType
import com.example.util.DateUtils
import java.util.Calendar

object FinancialCalculator {

    fun calculateAccountBalances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
    ): List<AccountWithBalance> {
        val balanceMap = mutableMapOf<Long, Long>()
        val countMap = mutableMapOf<Long, Int>()

        accounts.forEach { acc ->
            balanceMap[acc.id] = acc.initialBalanceCents
            countMap[acc.id] = 0
        }

        transactions.forEach { tx ->
            when (TransactionType.fromRaw(tx.type)) {
                TransactionType.INCOME -> {
                    balanceMap[tx.accountId] = (balanceMap[tx.accountId] ?: 0L) + tx.amountCents
                    countMap[tx.accountId] = (countMap[tx.accountId] ?: 0) + 1
                }
                TransactionType.EXPENSE -> {
                    balanceMap[tx.accountId] = (balanceMap[tx.accountId] ?: 0L) - tx.amountCents
                    countMap[tx.accountId] = (countMap[tx.accountId] ?: 0) + 1
                }
                TransactionType.TRANSFER -> {
                    balanceMap[tx.accountId] = (balanceMap[tx.accountId] ?: 0L) - tx.amountCents
                    countMap[tx.accountId] = (countMap[tx.accountId] ?: 0) + 1
                    tx.destinationAccountId?.let { destId ->
                        balanceMap[destId] = (balanceMap[destId] ?: 0L) + tx.amountCents
                        countMap[destId] = (countMap[destId] ?: 0) + 1
                    }
                }
            }
        }

        return accounts.map { acc ->
            AccountWithBalance(
                account = acc,
                balanceCents = balanceMap[acc.id] ?: acc.initialBalanceCents,
                transactionCount = countMap[acc.id] ?: 0,
            )
        }
    }

    /**
     * Computes exact net balance across all accounts.
     * Note: Internal transfers always cancel out and never distort net total.
     */
    fun calculateTotalBalance(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
    ): Long {
        val initial = accounts.sumOf { it.initialBalanceCents }
        var delta = 0L
        transactions.forEach { tx ->
            when (TransactionType.fromRaw(tx.type)) {
                TransactionType.INCOME -> delta += tx.amountCents
                TransactionType.EXPENSE -> delta -= tx.amountCents
                TransactionType.TRANSFER -> { /* Transferência interna neutra */ }
            }
        }
        return initial + delta
    }

    fun calculateIncome(transactions: List<TransactionEntity>): Long =
        transactions.filter { TransactionType.fromRaw(it.type) == TransactionType.INCOME }
            .sumOf { it.amountCents }

    fun calculateExpenses(transactions: List<TransactionEntity>): Long =
        transactions.filter { TransactionType.fromRaw(it.type) == TransactionType.EXPENSE }
            .sumOf { it.amountCents }

    fun calculateTransferVolume(transactions: List<TransactionEntity>): Long =
        transactions.filter { TransactionType.fromRaw(it.type) == TransactionType.TRANSFER }
            .sumOf { it.amountCents }

    fun buildCategoryBreakdown(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        type: TransactionType,
    ): List<CategoryBreakdownItem> {
        val filtered = transactions.filter { TransactionType.fromRaw(it.type) == type }
        val total = filtered.sumOf { it.amountCents }
        if (total <= 0L) return emptyList()

        val catMap = categories.associateBy { it.id }
        val grouped = filtered.groupBy { it.categoryId }

        return grouped.map { (catId, list) ->
            val sum = list.sumOf { it.amountCents }
            val cat = catId?.let { catMap[it] }
            CategoryBreakdownItem(
                categoryId = catId,
                categoryName = cat?.name ?: "Sem categoria",
                colorIndex = cat?.colorIndex ?: 7,
                iconKey = cat?.iconKey ?: "category",
                amountCents = sum,
                percentage = (sum.toFloat() / total.toFloat()) * 100f,
                count = list.size,
            )
        }.sortedByDescending { it.amountCents }
    }

    fun buildMonthlyEvolution(
        transactions: List<TransactionEntity>,
        referenceTimeMillis: Long,
        monthCount: Int = 6,
    ): List<MonthlyEvolutionPoint> {
        val (refYear, refMonth) = DateUtils.yearMonthOf(referenceTimeMillis)
        val result = mutableListOf<MonthlyEvolutionPoint>()
        for (offset in (monthCount - 1) downTo 0) {
            val cal = Calendar.getInstance().apply {
                clear()
                set(refYear, refMonth, 1)
                add(Calendar.MONTH, -offset)
            }
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH)
            val start = DateUtils.startOfMonth(year, month)
            val end = DateUtils.endOfMonth(year, month)
            val slice = transactions.filter { it.dateMillis in start..end }
            val inc = calculateIncome(slice)
            val exp = calculateExpenses(slice)
            result.add(
                MonthlyEvolutionPoint(
                    year = year,
                    monthZeroBased = month,
                    label = DateUtils.formatShortMonth(year, month),
                    incomeCents = inc,
                    expenseCents = exp,
                    netCents = inc - exp,
                ),
            )
        }
        return result
    }

    fun buildDashboardMetrics(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        referenceTimeMillis: Long = System.currentTimeMillis(),
    ): DashboardMetrics {
        val (year, month) = DateUtils.yearMonthOf(referenceTimeMillis)
        val (prevYear, prevMonth) = DateUtils.previousMonth(year, month)

        val curStart = DateUtils.startOfMonth(year, month)
        val curEnd = DateUtils.endOfMonth(year, month)
        val prevStart = DateUtils.startOfMonth(prevYear, prevMonth)
        val prevEnd = DateUtils.endOfMonth(prevYear, prevMonth)

        val currentSlice = transactions.filter { it.dateMillis in curStart..curEnd }
        val prevSlice = transactions.filter { it.dateMillis in prevStart..prevEnd }

        val curInc = calculateIncome(currentSlice)
        val curExp = calculateExpenses(currentSlice)
        val prevInc = calculateIncome(prevSlice)
        val prevExp = calculateExpenses(prevSlice)

        return DashboardMetrics(
            totalBalanceCents = calculateTotalBalance(accounts, transactions),
            currentMonthIncomeCents = curInc,
            currentMonthExpenseCents = curExp,
            currentMonthNetCents = curInc - curExp,
            previousMonthIncomeCents = prevInc,
            previousMonthExpenseCents = prevExp,
            previousMonthNetCents = prevInc - prevExp,
            evolution = buildMonthlyEvolution(transactions, referenceTimeMillis, 6),
            expenseDistribution = buildCategoryBreakdown(currentSlice, categories, TransactionType.EXPENSE),
            recentTransactions = transactions.sortedWith(
                compareByDescending<TransactionEntity> { it.dateMillis }
                    .thenByDescending { it.createdAtMillis },
            ).take(6),
            hasAnyTransactions = transactions.isNotEmpty(),
        )
    }

    fun buildPeriodSummary(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        period: ReportPeriod,
        anchorMillis: Long = System.currentTimeMillis(),
    ): PeriodSummary {
        val (year, month) = DateUtils.yearMonthOf(anchorMillis)
        val cal = Calendar.getInstance().apply { timeInMillis = anchorMillis }

        val (start, end, prevStart, prevEnd, label) = when (period) {
            ReportPeriod.DAY -> {
                val s = DateUtils.startOfDay(anchorMillis)
                val e = DateUtils.endOfDay(anchorMillis)
                val ps = s - 86_400_000L
                val pe = e - 86_400_000L
                Quint(s, e, ps, pe, DateUtils.formatDate(anchorMillis))
            }
            ReportPeriod.WEEK -> {
                val s = DateUtils.startOfWeek(anchorMillis)
                val e = DateUtils.endOfWeek(anchorMillis)
                val ps = s - 7L * 86_400_000L
                val pe = e - 7L * 86_400_000L
                val lbl = "${DateUtils.formatDayMonth(s)} – ${DateUtils.formatDate(e)}"
                Quint(s, e, ps, pe, lbl)
            }
            ReportPeriod.MONTH -> {
                val s = DateUtils.startOfMonth(year, month)
                val e = DateUtils.endOfMonth(year, month)
                val (py, pm) = DateUtils.previousMonth(year, month)
                val ps = DateUtils.startOfMonth(py, pm)
                val pe = DateUtils.endOfMonth(py, pm)
                Quint(s, e, ps, pe, DateUtils.formatMonthYear(year, month))
            }
            ReportPeriod.YEAR -> {
                val currentYear = cal.get(Calendar.YEAR)
                val s = DateUtils.startOfYear(currentYear)
                val e = DateUtils.endOfYear(currentYear)
                val ps = DateUtils.startOfYear(currentYear - 1)
                val pe = DateUtils.endOfYear(currentYear - 1)
                Quint(s, e, ps, pe, currentYear.toString())
            }
        }

        val currentSlice = transactions.filter { it.dateMillis in start..end }
        val prevSlice = transactions.filter { it.dateMillis in prevStart..prevEnd }

        val inc = calculateIncome(currentSlice)
        val exp = calculateExpenses(currentSlice)
        val pInc = calculateIncome(prevSlice)
        val pExp = calculateExpenses(prevSlice)

        return PeriodSummary(
            label = label,
            startMillis = start,
            endMillis = end,
            incomeCents = inc,
            expenseCents = exp,
            netCents = inc - exp,
            transferVolumeCents = calculateTransferVolume(currentSlice),
            previousIncomeCents = pInc,
            previousExpenseCents = pExp,
            previousNetCents = pInc - pExp,
            transactionCount = currentSlice.size,
            expenseBreakdown = buildCategoryBreakdown(currentSlice, categories, TransactionType.EXPENSE),
            incomeBreakdown = buildCategoryBreakdown(currentSlice, categories, TransactionType.INCOME),
        )
    }

    fun filterTransactions(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        accounts: List<AccountEntity>,
        filter: HistoryFilterState,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<TransactionEntity> {
        val catMap = categories.associateBy { it.id }
        val accMap = accounts.associateBy { it.id }
        val queryLower = filter.query.trim().lowercase()

        val periodRange: LongRange? = when (filter.periodFilter) {
            HistoryPeriodFilter.ALL -> null
            HistoryPeriodFilter.TODAY -> DateUtils.startOfDay(nowMillis)..DateUtils.endOfDay(nowMillis)
            HistoryPeriodFilter.THIS_WEEK -> DateUtils.startOfWeek(nowMillis)..DateUtils.endOfWeek(nowMillis)
            HistoryPeriodFilter.THIS_MONTH -> {
                val (y, m) = DateUtils.yearMonthOf(nowMillis)
                DateUtils.startOfMonth(y, m)..DateUtils.endOfMonth(y, m)
            }
            HistoryPeriodFilter.LAST_30_DAYS -> {
                val start = DateUtils.startOfDay(nowMillis - 29L * 86_400_000L)
                start..DateUtils.endOfDay(nowMillis)
            }
            HistoryPeriodFilter.THIS_YEAR -> {
                val (y, _) = DateUtils.yearMonthOf(nowMillis)
                DateUtils.startOfYear(y)..DateUtils.endOfYear(y)
            }
        }

        return transactions.filter { tx ->
            val typeOk = when (filter.typeFilter) {
                HistoryTypeFilter.ALL -> true
                HistoryTypeFilter.INCOME -> TransactionType.fromRaw(tx.type) == TransactionType.INCOME
                HistoryTypeFilter.EXPENSE -> TransactionType.fromRaw(tx.type) == TransactionType.EXPENSE
                HistoryTypeFilter.TRANSFER -> TransactionType.fromRaw(tx.type) == TransactionType.TRANSFER
            }
            val categoryOk = filter.categoryId == null || tx.categoryId == filter.categoryId
            val accountOk = filter.accountId == null ||
                tx.accountId == filter.accountId ||
                tx.destinationAccountId == filter.accountId
            val periodOk = periodRange == null || tx.dateMillis in periodRange

            val queryOk = if (queryLower.isEmpty()) {
                true
            } else {
                val catName = tx.categoryId?.let { catMap[it]?.name }.orEmpty().lowercase()
                val accName = accMap[tx.accountId]?.name.orEmpty().lowercase()
                val destName = tx.destinationAccountId?.let { accMap[it]?.name }.orEmpty().lowercase()
                tx.description.lowercase().contains(queryLower) ||
                    tx.notes.lowercase().contains(queryLower) ||
                    catName.contains(queryLower) ||
                    accName.contains(queryLower) ||
                    destName.contains(queryLower)
            }

            typeOk && categoryOk && accountOk && periodOk && queryOk
        }.sortedWith(
            compareByDescending<TransactionEntity> { it.dateMillis }
                .thenByDescending { it.createdAtMillis }
                .thenByDescending { it.id },
        )
    }

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E,
    )
}
