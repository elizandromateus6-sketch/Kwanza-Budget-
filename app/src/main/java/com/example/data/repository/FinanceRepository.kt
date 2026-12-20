package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.InitialSeedData
import com.example.data.local.KwanzaDatabase
import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.AttachmentEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.FinancialGoalEntity
import com.example.data.local.entities.SavingsPlanEntity
import com.example.data.local.entities.TransactionEntity
import kotlinx.coroutines.flow.Flow

sealed interface RepositoryResult<out T> {
    data class Success<T>(val data: T) : RepositoryResult<T>
    data class Error(val message: String) : RepositoryResult<Nothing>
}

class FinanceRepository(private val db: KwanzaDatabase) {
    private val accountDao = db.accountDao()
    private val categoryDao = db.categoryDao()
    private val transactionDao = db.transactionDao()
    private val savingsPlanDao = db.savingsPlanDao()
    private val financialGoalDao = db.financialGoalDao()
    private val attachmentDao = db.attachmentDao()

    val accounts: Flow<List<AccountEntity>> = accountDao.observeAll()
    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val transactions: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    val savingsPlans: Flow<List<SavingsPlanEntity>> = savingsPlanDao.observeAll()
    val financialGoals: Flow<List<FinancialGoalEntity>> = financialGoalDao.observeAll()
    val attachments: Flow<List<AttachmentEntity>> = attachmentDao.observeAll()

    suspend fun ensureInitialCatalog() {
        db.withTransaction {
            if (categoryDao.count() == 0) {
                categoryDao.insertAll(InitialSeedData.starterCategories)
            }
            if (accountDao.count() == 0) {
                accountDao.insertAll(InitialSeedData.starterAccounts)
            }
        }
    }

    suspend fun addTransaction(transaction: TransactionEntity): RepositoryResult<Long> {
        val insertedId = transactionDao.insertIgnoreDuplicate(transaction)
        return if (insertedId == -1L) {
            RepositoryResult.Error("Este registo já foi submetido anteriormente.")
        } else {
            RepositoryResult.Success(insertedId)
        }
    }

    suspend fun updateTransaction(transaction: TransactionEntity): RepositoryResult<Unit> {
        transactionDao.update(transaction)
        return RepositoryResult.Success(Unit)
    }

    suspend fun deleteTransaction(transactionId: Long): RepositoryResult<Unit> {
        transactionDao.deleteById(transactionId)
        return RepositoryResult.Success(Unit)
    }

    suspend fun addAccount(account: AccountEntity): RepositoryResult<Long> {
        val id = accountDao.insert(account)
        return RepositoryResult.Success(id)
    }

    suspend fun updateAccount(account: AccountEntity): RepositoryResult<Unit> {
        accountDao.update(account)
        return RepositoryResult.Success(Unit)
    }

    suspend fun deleteAccount(account: AccountEntity): RepositoryResult<Unit> {
        val linked = transactionDao.countByAccount(account.id)
        if (linked > 0) {
            return RepositoryResult.Error(
                "Não é possível eliminar esta conta porque existem $linked movimentações associadas.",
            )
        }
        accountDao.delete(account)
        return RepositoryResult.Success(Unit)
    }

    suspend fun addCategory(category: CategoryEntity): RepositoryResult<Long> {
        val id = categoryDao.insert(category)
        return RepositoryResult.Success(id)
    }

    suspend fun updateCategory(category: CategoryEntity): RepositoryResult<Unit> {
        categoryDao.update(category)
        return RepositoryResult.Success(Unit)
    }

    suspend fun deleteCategory(category: CategoryEntity): RepositoryResult<Unit> {
        val linked = transactionDao.countByCategory(category.id)
        if (linked > 0) {
            // ForeignKey SET_NULL preserves transaction history safely
            categoryDao.delete(category)
            return RepositoryResult.Success(Unit)
        }
        categoryDao.delete(category)
        return RepositoryResult.Success(Unit)
    }

    suspend fun getSnapshot(): Triple<List<AccountEntity>, List<CategoryEntity>, List<TransactionEntity>> {
        return Triple(
            accountDao.getAllOnce(),
            categoryDao.getAllOnce(),
            transactionDao.getAllOnce(),
        )
    }

    suspend fun restoreBackup(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
    ) {
        db.withTransaction {
            transactionDao.deleteAll()
            categoryDao.deleteAll()
            accountDao.deleteAll()
            if (categories.isNotEmpty()) {
                categoryDao.insertAll(categories)
            } else {
                categoryDao.insertAll(InitialSeedData.starterCategories)
            }
            if (accounts.isNotEmpty()) {
                accountDao.insertAll(accounts)
            } else {
                accountDao.insertAll(InitialSeedData.starterAccounts)
            }
            if (transactions.isNotEmpty()) {
                transactionDao.insertAll(transactions)
            }
        }
    }

    suspend fun clearAllTransactionsAndResetBalances() {
        db.withTransaction {
            transactionDao.deleteAll()
            val accounts = accountDao.getAllOnce()
            accounts.forEach { acc ->
                accountDao.update(acc.copy(initialBalanceCents = 0L))
            }
        }
    }

    // --- Planos de Poupança ---
    suspend fun addSavingsPlan(plan: SavingsPlanEntity): Long = savingsPlanDao.insert(plan)
    suspend fun updateSavingsPlan(plan: SavingsPlanEntity) = savingsPlanDao.update(plan)
    suspend fun deleteSavingsPlan(plan: SavingsPlanEntity) = savingsPlanDao.delete(plan)

    // --- Objetivos Financeiros ---
    suspend fun addGoal(goal: FinancialGoalEntity): Long = financialGoalDao.insert(goal)
    suspend fun updateGoal(goal: FinancialGoalEntity) = financialGoalDao.update(goal)
    suspend fun deleteGoal(goal: FinancialGoalEntity) = financialGoalDao.delete(goal)

    // --- Imagens Anexadas (Faturas & Comprovativos) ---
    suspend fun addAttachment(attachment: AttachmentEntity): Long = attachmentDao.insert(attachment)
    suspend fun updateAttachment(attachment: AttachmentEntity) = attachmentDao.update(attachment)
    suspend fun deleteAttachment(attachment: AttachmentEntity) = attachmentDao.delete(attachment)
}
