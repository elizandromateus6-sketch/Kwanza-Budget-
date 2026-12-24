package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.AttachmentEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.FinancialGoalEntity
import com.example.data.local.entities.SavingsPlanEntity
import com.example.data.local.entities.TransactionEntity
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesStore
import com.example.data.repository.FinanceRepository
import com.example.data.repository.RepositoryResult
import com.example.domain.ai.AiInsightResponse
import com.example.domain.ai.FinancialAiContextBuilder
import com.example.domain.ai.FinancialHealthAnalyzer
import com.example.domain.ai.FinancialHealthReport
import com.example.domain.ai.LocalDeterministicAssistant
import com.example.domain.model.AccountType
import com.example.domain.model.AccountWithBalance
import com.example.domain.model.DashboardMetrics
import com.example.domain.model.HistoryFilterState
import com.example.domain.model.PeriodSummary
import com.example.domain.model.ReportPeriod
import com.example.domain.model.TransactionType
import com.example.domain.service.BackupExportService
import com.example.domain.service.FinancialCalculator
import com.example.domain.service.PinSecurityService
import com.example.util.LocalImageStorage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface UiEvent {
    data class Message(val text: String, val isError: Boolean = false) : UiEvent
}

data class FinanceUiState(
    val isLoading: Boolean = true,
    val accounts: List<AccountEntity> = emptyList(),
    val accountsWithBalance: List<AccountWithBalance> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val savingsPlans: List<SavingsPlanEntity> = emptyList(),
    val financialGoals: List<FinancialGoalEntity> = emptyList(),
    val attachments: List<AttachmentEntity> = emptyList(),
    val attachedTransactionIds: Set<Long> = emptySet(),
    val dashboardMetrics: DashboardMetrics = FinancialCalculator.buildDashboardMetrics(emptyList(), emptyList(), emptyList()),
    val healthReport: FinancialHealthReport = FinancialHealthAnalyzer.analyze(emptyList(), emptyList(), emptyList()),
    val reportPeriod: ReportPeriod = ReportPeriod.MONTH,
    val reportSummary: PeriodSummary = FinancialCalculator.buildPeriodSummary(emptyList(), emptyList(), ReportPeriod.MONTH),
    val historyFilter: HistoryFilterState = HistoryFilterState(),
    val preferences: UserPreferences = UserPreferences(),
    val isSaving: Boolean = false,
)

class FinanceViewModel(
    private val repository: FinanceRepository,
    private val preferencesStore: UserPreferencesStore,
) : ViewModel() {

    private val historyFilter = MutableStateFlow(HistoryFilterState())
    private val reportPeriod = MutableStateFlow(ReportPeriod.MONTH)
    private val isSaving = MutableStateFlow(false)
    private val isInitialized = MutableStateFlow(false)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val _isAppUnlocked = MutableStateFlow(true)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    private val _aiResponses = MutableStateFlow<List<AiInsightResponse>>(emptyList())
    val aiResponses: StateFlow<List<AiInsightResponse>> = _aiResponses.asStateFlow()

    private val aiAssistant = LocalDeterministicAssistant()

    private var pinCheckDoneOnStart = false

    val uiState: StateFlow<FinanceUiState> = combine(
        combine(repository.accounts, repository.categories, repository.transactions) { acc, cat, tx ->
            Triple(acc, cat, tx)
        },
        combine(repository.savingsPlans, repository.financialGoals, repository.attachments) { plans, goals, atts ->
            Triple(plans, goals, atts)
        },
        historyFilter,
        reportPeriod,
        combine(preferencesStore.preferences, isSaving, isInitialized) { prefs, saving, init ->
            Triple(prefs, saving, init)
        },
    ) { (accounts, categories, transactions), (plans, goals, atts), filter, period, (prefs, saving, initDone) ->
        if (!pinCheckDoneOnStart) {
            pinCheckDoneOnStart = true
            if (prefs.isPinEnabled) {
                _isAppUnlocked.value = false
            }
        }
        val accountsWithBal = FinancialCalculator.calculateAccountBalances(accounts, transactions)
        val filtered = FinancialCalculator.filterTransactions(transactions, categories, accounts, filter)
        val dashboard = FinancialCalculator.buildDashboardMetrics(accounts, categories, transactions)
        val health = FinancialHealthAnalyzer.analyze(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            savingsPlans = plans,
            financialGoals = goals,
            attachments = atts,
        )
        val summary = FinancialCalculator.buildPeriodSummary(transactions, categories, period)
        val linkedIds = atts.mapNotNull { it.transactionId }.toSet()
        FinanceUiState(
            isLoading = !initDone,
            accounts = accounts,
            accountsWithBalance = accountsWithBal,
            categories = categories,
            transactions = transactions,
            filteredTransactions = filtered,
            savingsPlans = plans,
            financialGoals = goals,
            attachments = atts,
            attachedTransactionIds = linkedIds,
            dashboardMetrics = dashboard,
            healthReport = health,
            reportPeriod = period,
            reportSummary = summary,
            historyFilter = filter,
            preferences = prefs,
            isSaving = saving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FinanceUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialCatalog()
            preferencesStore.markSeedInitialized()
            isInitialized.value = true
        }
    }

    private fun emitMessage(text: String, isError: Boolean = false) {
        _events.tryEmit(UiEvent.Message(text, isError))
    }

    // --- Filtros e período ---
    fun updateHistoryFilter(transform: (HistoryFilterState) -> HistoryFilterState) {
        historyFilter.value = transform(historyFilter.value)
    }

    fun resetHistoryFilters() {
        historyFilter.value = HistoryFilterState()
    }

    fun setReportPeriod(period: ReportPeriod) {
        reportPeriod.value = period
    }

    // --- Transações (Entradas, Saídas, Transferências) ---
    fun saveTransaction(
        existingId: Long? = null,
        type: TransactionType,
        amountCents: Long,
        description: String,
        categoryId: Long?,
        accountId: Long,
        destinationAccountId: Long?,
        dateMillis: Long,
        notes: String,
        clientRequestId: String = UUID.randomUUID().toString(),
        onSuccess: () -> Unit = {},
    ) {
        if (isSaving.value) return
        if (amountCents <= 0L) {
            emitMessage("Introduza um valor válido superior a zero.", isError = true)
            return
        }
        val cleanDesc = description.trim()
        if (cleanDesc.isEmpty()) {
            emitMessage("Introduza uma descrição.", isError = true)
            return
        }
        if (type == TransactionType.TRANSFER) {
            if (destinationAccountId == null || destinationAccountId == accountId) {
                emitMessage("Escolha contas de origem e destino diferentes.", isError = true)
                return
            }
        }

        viewModelScope.launch {
            isSaving.value = true
            try {
                val entity = TransactionEntity(
                    id = existingId ?: 0L,
                    type = type.name,
                    amountCents = amountCents,
                    description = cleanDesc,
                    categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
                    accountId = accountId,
                    destinationAccountId = if (type == TransactionType.TRANSFER) destinationAccountId else null,
                    dateMillis = dateMillis,
                    notes = notes.trim(),
                    clientRequestId = clientRequestId,
                    createdAtMillis = if (existingId != null) {
                        uiState.value.transactions.firstOrNull { it.id == existingId }?.createdAtMillis
                            ?: System.currentTimeMillis()
                    } else {
                        System.currentTimeMillis()
                    },
                )
                val result = if (existingId == null) {
                    repository.addTransaction(entity)
                } else {
                    repository.updateTransaction(entity)
                }
                when (result) {
                    is RepositoryResult.Success<*> -> {
                        val actionLabel = if (existingId == null) "registada" else "atualizada"
                        emitMessage("${type.label} $actionLabel com sucesso.")
                        onSuccess()
                    }
                    is RepositoryResult.Error -> emitMessage(result.message, isError = true)
                }
            } catch (e: Exception) {
                emitMessage("Erro ao guardar movimentação: ${e.localizedMessage ?: "tente novamente"}", isError = true)
            } finally {
                isSaving.value = false
            }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            try {
                repository.deleteTransaction(id)
                emitMessage("Movimentação eliminada.")
            } catch (e: Exception) {
                emitMessage("Não foi possível eliminar o registo.", isError = true)
            }
        }
    }

    // --- Contas ---
    fun saveAccount(
        existingId: Long? = null,
        name: String,
        type: AccountType,
        initialBalanceCents: Long,
        colorIndex: Int,
        iconKey: String,
        note: String,
        bankName: String = "",
        cardTitle: String = "",
        cardStartHex: String = "",
        cardEndHex: String = "",
        cardAccentHex: String = "",
        cardTextDark: Boolean = false,
        isCustomVisual: Boolean = false,
        onSuccess: () -> Unit = {},
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            emitMessage("Indique o nome da conta.", isError = true)
            return
        }
        viewModelScope.launch {
            try {
                val entity = AccountEntity(
                    id = existingId ?: 0L,
                    name = cleanName,
                    type = type.name,
                    initialBalanceCents = initialBalanceCents,
                    colorIndex = colorIndex,
                    iconKey = iconKey,
                    note = note.trim(),
                    createdAtMillis = if (existingId != null) {
                        uiState.value.accounts.firstOrNull { it.id == existingId }?.createdAtMillis
                            ?: System.currentTimeMillis()
                    } else {
                        System.currentTimeMillis()
                    },
                    bankName = bankName.trim(),
                    cardTitle = cardTitle.trim(),
                    cardStartHex = cardStartHex.trim(),
                    cardEndHex = cardEndHex.trim(),
                    cardAccentHex = cardAccentHex.trim(),
                    cardTextDark = cardTextDark,
                    isCustomVisual = isCustomVisual,
                )
                if (existingId == null) {
                    repository.addAccount(entity)
                    emitMessage("Conta criada com sucesso.")
                } else {
                    repository.updateAccount(entity)
                    emitMessage("Conta atualizada com sucesso.")
                }
                onSuccess()
            } catch (e: Exception) {
                emitMessage("Erro ao guardar conta.", isError = true)
            }
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            when (val result = repository.deleteAccount(account)) {
                is RepositoryResult.Success<*> -> emitMessage("Conta eliminada.")
                is RepositoryResult.Error -> emitMessage(result.message, isError = true)
            }
        }
    }

    // --- Categorias ---
    fun saveCategory(
        existingId: Long? = null,
        name: String,
        type: TransactionType,
        colorIndex: Int,
        iconKey: String,
        onSuccess: () -> Unit = {},
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            emitMessage("Indique o nome da categoria.", isError = true)
            return
        }
        val catType = if (type == TransactionType.INCOME) "INCOME" else "EXPENSE"
        viewModelScope.launch {
            try {
                val existing = existingId?.let { id -> uiState.value.categories.firstOrNull { it.id == id } }
                val entity = CategoryEntity(
                    id = existingId ?: 0L,
                    name = cleanName,
                    type = catType,
                    colorIndex = colorIndex,
                    iconKey = iconKey,
                    isSystemDefault = existing?.isSystemDefault ?: false,
                )
                if (existingId == null) {
                    repository.addCategory(entity)
                    emitMessage("Categoria criada.")
                } else {
                    repository.updateCategory(entity)
                    emitMessage("Categoria atualizada.")
                }
                onSuccess()
            } catch (e: Exception) {
                emitMessage("Erro ao guardar categoria.", isError = true)
            }
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            try {
                repository.deleteCategory(category)
                emitMessage("Categoria eliminada. As movimentações antigas foram preservadas.")
            } catch (e: Exception) {
                emitMessage("Não foi possível eliminar a categoria.", isError = true)
            }
        }
    }

    // --- Preferências e Tema ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesStore.setThemeMode(mode) }
    }

    fun togglePrivacyBalances() {
        viewModelScope.launch {
            preferencesStore.setHideBalances(!uiState.value.preferences.hideBalances)
        }
    }

    // --- Proteção por PIN (bloqueio local de acesso; NÃO encripta SQLite) ---
    fun configurePin(pin: String) {
        if (pin.length !in 4..6 || !pin.all { it.isDigit() }) {
            emitMessage("O PIN deve ter entre 4 e 6 dígitos.", isError = true)
            return
        }
        viewModelScope.launch {
            val salt = PinSecurityService.generateSalt()
            val hash = PinSecurityService.hashPin(pin, salt)
            preferencesStore.setPin(hash, salt)
            emitMessage("Bloqueio por PIN ativado.")
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            preferencesStore.clearPin()
            _isAppUnlocked.value = true
            emitMessage("Bloqueio por PIN desativado.")
        }
    }

    fun setLockOnResume(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setLockOnResume(enabled) }
    }

    fun unlockWithPin(pin: String): Boolean {
        val prefs = uiState.value.preferences
        val hash = prefs.pinHash ?: return true
        val salt = prefs.pinSalt ?: return true
        val ok = PinSecurityService.verifyPin(pin, hash, salt)
        if (ok) _isAppUnlocked.value = true
        return ok
    }

    fun lockNow() {
        if (uiState.value.preferences.isPinEnabled) {
            _isAppUnlocked.value = false
        }
    }

    fun onAppBackgrounded() {
        val prefs = uiState.value.preferences
        if (prefs.isPinEnabled && prefs.lockOnResume) {
            _isAppUnlocked.value = false
        }
    }

    // --- Exportação CSV & Backup JSON ---
    suspend fun generateCsvExport(): String {
        val (acc, cat, tx) = repository.getSnapshot()
        return BackupExportService.toCsvExport(acc, cat, tx)
    }

    suspend fun generateJsonBackup(): String {
        val (acc, cat, tx) = repository.getSnapshot()
        return BackupExportService.toJsonBackup(acc, cat, tx)
    }

    fun restoreFromJson(jsonText: String) {
        viewModelScope.launch {
            val parsed = BackupExportService.parseJsonBackup(jsonText)
            parsed.onSuccess { payload ->
                try {
                    repository.restoreBackup(
                        accounts = payload.accounts,
                        categories = payload.categories,
                        transactions = payload.transactions,
                    )
                    emitMessage("Cópia de segurança restaurada (${payload.transactions.size} movimentações).")
                } catch (e: Exception) {
                    emitMessage("Erro ao restaurar dados: ${e.localizedMessage ?: "ficheiro incompatível"}", isError = true)
                }
            }.onFailure { err ->
                emitMessage(err.localizedMessage ?: "Ficheiro JSON inválido.", isError = true)
            }
        }
    }

    fun notifyExportSuccess(label: String) {
        emitMessage("$label exportado com sucesso.")
    }

    fun notifyExportError(message: String) {
        emitMessage(message, isError = true)
    }

    fun clearAllTransactions() {
        viewModelScope.launch {
            try {
                repository.clearAllTransactionsAndResetBalances()
                emitMessage("Todas as movimentações foram eliminadas e os saldos repostos a 0,00 Kz.")
            } catch (e: Exception) {
                emitMessage("Erro ao limpar dados.", isError = true)
            }
        }
    }

    // --- Análise local inteligente / Preparação para Gemini via Firebase ---
    fun askLocalInsight(question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        val state = uiState.value
        val response = aiAssistant.analyzeLocal(
            question = clean,
            accounts = state.accounts,
            categories = state.categories,
            transactions = state.transactions,
            savingsPlans = state.savingsPlans,
            financialGoals = state.financialGoals,
            attachments = state.attachments,
        )
        _aiResponses.value = listOf(response) + _aiResponses.value
    }

    fun clearAiConversation() {
        _aiResponses.value = emptyList()
    }

    fun buildAiContextPreview(): String {
        val state = uiState.value
        return FinancialAiContextBuilder.buildStructuredContext(
            accounts = state.accounts,
            categories = state.categories,
            transactions = state.transactions,
            savingsPlans = state.savingsPlans,
            financialGoals = state.financialGoals,
            attachments = state.attachments,
        )
    }

    // --- Perfil do Utilizador ---
    fun updateProfile(name: String, email: String) {
        viewModelScope.launch {
            preferencesStore.updateProfile(name, email)
            emitMessage("Perfil atualizado.")
        }
    }

    fun updateUserAvatar(newPath: String?) {
        val oldPath = uiState.value.preferences.userAvatarPath
        viewModelScope.launch {
            preferencesStore.setUserAvatarPath(newPath)
            if (oldPath != null && oldPath != newPath) {
                LocalImageStorage.deleteFileQuietly(oldPath)
            }
            emitMessage(if (newPath == null) "Foto de perfil removida." else "Foto de perfil atualizada.")
        }
    }

    // --- Plano de Poupança ---
    fun saveSavingsPlan(
        existingId: Long? = null,
        name: String,
        allocationPercent: Float,
        allocatedCents: Long,
        colorIndex: Int,
        note: String,
        onSuccess: () -> Unit = {},
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            emitMessage("Indique o nome da reserva.", isError = true)
            return
        }
        viewModelScope.launch {
            val entity = SavingsPlanEntity(
                id = existingId ?: 0L,
                name = cleanName,
                allocationPercent = allocationPercent.coerceIn(0f, 100f),
                allocatedCents = allocatedCents.coerceAtLeast(0L),
                colorIndex = colorIndex,
                note = note.trim(),
            )
            if (existingId == null) {
                repository.addSavingsPlan(entity)
                emitMessage("Reserva adicionada ao plano.")
            } else {
                repository.updateSavingsPlan(entity)
                emitMessage("Reserva atualizada.")
            }
            onSuccess()
        }
    }

    fun adjustSavingsPlan(plan: SavingsPlanEntity, deltaCents: Long) {
        viewModelScope.launch {
            val updated = plan.copy(allocatedCents = (plan.allocatedCents + deltaCents).coerceAtLeast(0L))
            repository.updateSavingsPlan(updated)
            emitMessage("Valor da reserva atualizado.")
        }
    }

    fun deleteSavingsPlan(plan: SavingsPlanEntity) {
        viewModelScope.launch {
            repository.deleteSavingsPlan(plan)
            emitMessage("Reserva eliminada.")
        }
    }

    // --- Objetivos Financeiros ---
    fun saveGoal(
        existingId: Long? = null,
        title: String,
        targetCents: Long,
        currentCents: Long,
        deadlineMillis: Long?,
        colorIndex: Int,
        note: String,
        onSuccess: () -> Unit = {},
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            emitMessage("Indique o nome do objetivo.", isError = true)
            return
        }
        if (targetCents <= 0L) {
            emitMessage("A meta deve ser superior a zero.", isError = true)
            return
        }
        viewModelScope.launch {
            val entity = FinancialGoalEntity(
                id = existingId ?: 0L,
                title = cleanTitle,
                targetCents = targetCents,
                currentCents = currentCents.coerceAtLeast(0L),
                deadlineMillis = deadlineMillis,
                colorIndex = colorIndex,
                note = note.trim(),
            )
            if (existingId == null) {
                repository.addGoal(entity)
                emitMessage("Objetivo criado.")
            } else {
                repository.updateGoal(entity)
                emitMessage("Objetivo atualizado.")
            }
            onSuccess()
        }
    }

    fun adjustGoalProgress(goal: FinancialGoalEntity, deltaCents: Long) {
        viewModelScope.launch {
            val updated = goal.copy(currentCents = (goal.currentCents + deltaCents).coerceAtLeast(0L))
            repository.updateGoal(updated)
            val reached = updated.currentCents >= updated.targetCents
            emitMessage(if (reached) "Parabéns! Objetivo atingido!" else "Progresso atualizado.")
        }
    }

    fun deleteGoal(goal: FinancialGoalEntity) {
        viewModelScope.launch {
            repository.deleteGoal(goal)
            emitMessage("Objetivo eliminado.")
        }
    }

    // --- Imagens Anexadas (Faturas & Comprovativos) ---
    fun addAttachment(
        title: String,
        filePath: String,
        transactionId: Long?,
        note: String,
        onSuccess: () -> Unit = {},
    ) {
        val cleanTitle = title.trim().ifEmpty { "Fatura / Comprovativo" }
        viewModelScope.launch {
            repository.addAttachment(
                AttachmentEntity(
                    title = cleanTitle,
                    filePath = filePath,
                    transactionId = transactionId,
                    note = note.trim(),
                ),
            )
            emitMessage(
                if (transactionId != null) "Imagem guardada e vinculada à movimentação."
                else "Imagem guardada na galeria.",
            )
            onSuccess()
        }
    }

    fun updateAttachmentLink(attachment: AttachmentEntity, transactionId: Long?, title: String? = null) {
        viewModelScope.launch {
            repository.updateAttachment(
                attachment.copy(
                    title = title?.trim()?.ifEmpty { attachment.title } ?: attachment.title,
                    transactionId = transactionId,
                ),
            )
            emitMessage(
                if (transactionId != null) "Movimentação vinculada atualizada."
                else "Vínculo removido.",
            )
        }
    }

    fun deleteAttachment(attachment: AttachmentEntity) {
        viewModelScope.launch {
            repository.deleteAttachment(attachment)
            LocalImageStorage.deleteFileQuietly(attachment.filePath)
            emitMessage("Imagem eliminada.")
        }
    }

    class Factory(
        private val repository: FinanceRepository,
        private val preferencesStore: UserPreferencesStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FinanceViewModel(repository, preferencesStore) as T
        }
    }
}
