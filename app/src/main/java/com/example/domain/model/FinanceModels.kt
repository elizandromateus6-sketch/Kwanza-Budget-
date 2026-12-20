package com.example.domain.model

import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.TransactionEntity

enum class TransactionType(val label: String) {
    INCOME("Entrada"),
    EXPENSE("Saída"),
    TRANSFER("Transferência");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

enum class AccountType(val label: String, val iconKey: String) {
    CASH("Dinheiro físico", "payments"),
    BANK("Banco", "account_balance"),
    DIGITAL_WALLET("Carteira digital", "phone_android"),
    SAVINGS("Poupança", "savings");

    companion object {
        fun fromRaw(raw: String): AccountType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BANK
    }
}

enum class ReportPeriod(val label: String) {
    DAY("Dia"),
    WEEK("Semana"),
    MONTH("Mês"),
    YEAR("Ano"),
}

enum class HistoryTypeFilter(val label: String) {
    ALL("Todas"),
    INCOME("Entradas"),
    EXPENSE("Saídas"),
    TRANSFER("Transferências"),
}

enum class HistoryPeriodFilter(val label: String) {
    ALL("Todo período"),
    TODAY("Hoje"),
    THIS_WEEK("Esta semana"),
    THIS_MONTH("Este mês"),
    LAST_30_DAYS("30 dias"),
    THIS_YEAR("Este ano"),
}

data class AccountWithBalance(
    val account: AccountEntity,
    val balanceCents: Long,
    val transactionCount: Int,
)

data class CategoryBreakdownItem(
    val categoryId: Long?,
    val categoryName: String,
    val colorIndex: Int,
    val iconKey: String,
    val amountCents: Long,
    val percentage: Float,
    val count: Int,
)

data class MonthlyEvolutionPoint(
    val year: Int,
    val monthZeroBased: Int,
    val label: String,
    val incomeCents: Long,
    val expenseCents: Long,
    val netCents: Long,
)

data class PeriodSummary(
    val label: String,
    val startMillis: Long,
    val endMillis: Long,
    val incomeCents: Long,
    val expenseCents: Long,
    val netCents: Long,
    val transferVolumeCents: Long,
    val previousIncomeCents: Long,
    val previousExpenseCents: Long,
    val previousNetCents: Long,
    val transactionCount: Int,
    val expenseBreakdown: List<CategoryBreakdownItem>,
    val incomeBreakdown: List<CategoryBreakdownItem>,
) {
    val expenseDeltaPercent: Double?
        get() = if (previousExpenseCents > 0L) {
            ((expenseCents - previousExpenseCents).toDouble() / previousExpenseCents.toDouble()) * 100.0
        } else null

    val incomeDeltaPercent: Double?
        get() = if (previousIncomeCents > 0L) {
            ((incomeCents - previousIncomeCents).toDouble() / previousIncomeCents.toDouble()) * 100.0
        } else null
}

data class DashboardMetrics(
    val totalBalanceCents: Long,
    val currentMonthIncomeCents: Long,
    val currentMonthExpenseCents: Long,
    val currentMonthNetCents: Long,
    val previousMonthIncomeCents: Long,
    val previousMonthExpenseCents: Long,
    val previousMonthNetCents: Long,
    val evolution: List<MonthlyEvolutionPoint>,
    val expenseDistribution: List<CategoryBreakdownItem>,
    val recentTransactions: List<TransactionEntity>,
    val hasAnyTransactions: Boolean,
) {
    val incomeChangePercent: Double?
        get() = if (previousMonthIncomeCents > 0L) {
            ((currentMonthIncomeCents - previousMonthIncomeCents).toDouble() / previousMonthIncomeCents.toDouble()) * 100.0
        } else null

    val expenseChangePercent: Double?
        get() = if (previousMonthExpenseCents > 0L) {
            ((currentMonthExpenseCents - previousMonthExpenseCents).toDouble() / previousMonthExpenseCents.toDouble()) * 100.0
        } else null
}

data class HistoryFilterState(
    val query: String = "",
    val typeFilter: HistoryTypeFilter = HistoryTypeFilter.ALL,
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val periodFilter: HistoryPeriodFilter = HistoryPeriodFilter.ALL,
)

data class BackupPayload(
    val version: Int,
    val exportedAtMillis: Long,
    val currency: String,
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
)
