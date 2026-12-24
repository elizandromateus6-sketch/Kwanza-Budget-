package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.entities.TransactionEntity
import com.example.data.preferences.ThemeMode
import com.example.domain.model.TransactionType
import com.example.ui.components.KwanzaSidebarOverlay
import com.example.ui.components.PinLockScreen
import com.example.ui.components.TransactionFormSheet
import com.example.ui.navigation.BottomNavDestination
import com.example.ui.navigation.LeftNavDestinations
import com.example.ui.navigation.MainDestinations
import com.example.ui.navigation.RightNavDestinations
import com.example.ui.navigation.Routes
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AiPreparationScreen
import com.example.ui.screens.AttachmentsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SavingsPlanScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.KwanzaBudgetTheme
import com.example.ui.theme.KwanzaTheme
import com.example.ui.theme.LimePrimary
import com.example.ui.theme.OledBlack
import com.example.ui.viewmodel.FinanceViewModel
import com.example.ui.viewmodel.UiEvent
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var appViewModel: FinanceViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as KwanzaBudgetApp

        setContent {
            val vm: FinanceViewModel = viewModel(
                factory = FinanceViewModel.Factory(app.repository, app.preferencesStore),
            )
            appViewModel = vm
            KwanzaBudgetRoot(viewModel = vm)
        }
    }

    override fun onStop() {
        super.onStop()
        appViewModel?.onAppBackgrounded()
    }
}

@Composable
private fun KwanzaBudgetRoot(viewModel: FinanceViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()
    val aiResponses by viewModel.aiResponses.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val useDarkTheme = when (state.preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var showPinSetup by remember { mutableStateOf(false) }
    var showTxSheet by remember { mutableStateOf(false) }
    var txInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var txInitialAccountId by remember { mutableStateOf<Long?>(null) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = viewModel.generateCsvExport()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Não foi possível abrir o ficheiro para escrita.")
                    }
                }.onSuccess {
                    viewModel.notifyExportSuccess("CSV")
                }.onFailure { err ->
                    viewModel.notifyExportError("Erro ao exportar CSV: ${err.localizedMessage ?: "tente novamente"}")
                }
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.generateJsonBackup()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Não foi possível abrir o ficheiro para escrita.")
                    }
                }.onSuccess {
                    viewModel.notifyExportSuccess("Backup JSON")
                }.onFailure { err ->
                    viewModel.notifyExportError("Erro ao exportar JSON: ${err.localizedMessage ?: "tente novamente"}")
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val textResult = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error("Não foi possível ler o ficheiro selecionado.")
                    }
                }
                textResult.onSuccess { jsonText ->
                    viewModel.restoreFromJson(jsonText)
                }.onFailure { err ->
                    viewModel.notifyExportError("Erro ao ler ficheiro: ${err.localizedMessage ?: "tente novamente"}")
                }
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { ev ->
            when (ev) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(ev.text)
            }
        }
    }

    fun triggerCsvExport() {
        val stamp = DateUtils.formatDate(System.currentTimeMillis()).replace("/", "-")
        exportCsvLauncher.launch("kwanza_budget_$stamp.csv")
    }

    fun triggerJsonExport() {
        val stamp = DateUtils.formatDate(System.currentTimeMillis()).replace("/", "-")
        exportJsonLauncher.launch("kwanza_budget_backup_$stamp.json")
    }

    fun openNewTransaction(type: TransactionType, accountId: Long? = null) {
        editingTx = null
        txInitialType = type
        txInitialAccountId = accountId
        showTxSheet = true
    }

    fun openEditTransaction(tx: TransactionEntity) {
        editingTx = tx
        txInitialType = TransactionType.fromRaw(tx.type)
        txInitialAccountId = tx.accountId
        showTxSheet = true
    }

    KwanzaBudgetTheme(darkTheme = useDarkTheme) {
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            state.preferences.isPinEnabled && !isUnlocked -> {
                PinLockScreen(
                    onPinSubmitted = { pin -> viewModel.unlockWithPin(pin) },
                )
            }
            showPinSetup -> {
                PinLockScreen(
                    title = "Configurar PIN",
                    isSetupMode = true,
                    onCancelSetup = { showPinSetup = false },
                    onPinSubmitted = { pin ->
                        viewModel.configurePin(pin)
                        showPinSetup = false
                        true
                    },
                )
            }
            else -> {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: Routes.DASHBOARD
                val showBottomBar = MainDestinations.any { it.route == currentRoute }
                var isSidebarOpen by remember { mutableStateOf(false) }

                fun navigateTab(route: String) {
                    if (route == Routes.DASHBOARD) {
                        navController.popBackStack(Routes.DASHBOARD, inclusive = false)
                    } else {
                        navController.navigate(route) {
                            popUpTo(Routes.DASHBOARD) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavRail && showBottomBar) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.background,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                            ) {
                                MainDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTab(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label,
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1) },
                                        modifier = Modifier.testTag(dest.testTag),
                                    )
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            floatingActionButton = {
                                if (currentRoute == Routes.DASHBOARD) {
                                    FloatingActionButton(
                                        onClick = { openNewTransaction(TransactionType.EXPENSE) },
                                        shape = CircleShape,
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        elevation = FloatingActionButtonDefaults.elevation(
                                            defaultElevation = 8.dp,
                                            pressedElevation = 12.dp,
                                        ),
                                        modifier = Modifier
                                            .size(58.dp)
                                            .testTag("dashboard_green_fab"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Registar entrada, transferência ou saída",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }
                            },
                            bottomBar = {
                                if (!useNavRail && showBottomBar) {
                                    ReferenceBottomBar(
                                        currentRoute = currentRoute,
                                        onNavigate = ::navigateTab,
                                        onCenterAction = { openNewTransaction(TransactionType.EXPENSE) },
                                    )
                                }
                            },
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                NavHost(
                                    navController = navController,
                                    startDestination = Routes.DASHBOARD,
                                    modifier = Modifier.widthIn(max = 720.dp),
                                ) {
                                    composable(Routes.DASHBOARD) {
                                        DashboardScreen(
                                            state = state,
                                            onQuickAction = { type -> openNewTransaction(type) },
                                            onTransactionClick = { tx -> openEditTransaction(tx) },
                                            onOpenSidebar = { isSidebarOpen = !isSidebarOpen },
                                            onOpenReports = { navigateTab(Routes.REPORTS) },
                                            onOpenAccounts = { navController.navigate(Routes.ACCOUNTS) },
                                            onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                                            onSeeAllHistory = { navigateTab(Routes.HISTORY) },
                                            onOpenSearch = { navigateTab(Routes.HISTORY) },
                                            onOpenAiInsights = { navController.navigate(Routes.AI_ASSISTANT) },
                                            onExportJson = { triggerJsonExport() },
                                            onTogglePrivacy = { viewModel.togglePrivacyBalances() },
                                            onLockNow = { viewModel.lockNow() },
                                        )
                                    }
                                    composable(Routes.HISTORY) {
                                        HistoryScreen(
                                            state = state,
                                            onFilterChange = { viewModel.updateHistoryFilter(it) },
                                            onResetFilters = { viewModel.resetHistoryFilters() },
                                            onEditTransaction = { openEditTransaction(it) },
                                            onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                        )
                                    }
                                    composable(Routes.ACCOUNTS) {
                                        AccountsScreen(
                                            state = state,
                                            onSaveAccount = { id, name, type, initCents, colorIdx, iconKey, note, bankName, cardTitle, cardStartHex, cardEndHex, cardAccentHex, cardTextDark, isCustomVisual ->
                                                viewModel.saveAccount(
                                                    existingId = id,
                                                    name = name,
                                                    type = type,
                                                    initialBalanceCents = initCents,
                                                    colorIndex = colorIdx,
                                                    iconKey = iconKey,
                                                    note = note,
                                                    bankName = bankName,
                                                    cardTitle = cardTitle,
                                                    cardStartHex = cardStartHex,
                                                    cardEndHex = cardEndHex,
                                                    cardAccentHex = cardAccentHex,
                                                    cardTextDark = cardTextDark,
                                                    isCustomVisual = isCustomVisual,
                                                )
                                            },
                                            onDeleteAccount = { viewModel.deleteAccount(it) },
                                            onOpenTransfer = { openNewTransaction(TransactionType.TRANSFER) },
                                            onBack = { navController.popBackStack() },
                                        )
                                    }
                                    composable(Routes.REPORTS) {
                                        ReportsScreen(
                                            state = state,
                                            onSelectPeriod = { viewModel.setReportPeriod(it) },
                                            onBackToDashboard = { navigateTab(Routes.DASHBOARD) },
                                            onTransactionClick = { tx -> openEditTransaction(tx) },
                                            onExportCsv = { triggerCsvExport() },
                                            onExportJson = { triggerJsonExport() },
                                            onOpenAiAssistant = { navController.navigate(Routes.AI_ASSISTANT) },
                                        )
                                    }
                                    composable(Routes.SETTINGS) {
                                        SettingsScreen(
                                            state = state,
                                            onSetThemeMode = { viewModel.setThemeMode(it) },
                                            onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                                            onOpenAiAssistant = { navController.navigate(Routes.AI_ASSISTANT) },
                                            onStartPinSetup = { showPinSetup = true },
                                            onDisablePin = { viewModel.disablePin() },
                                            onSetLockOnResume = { viewModel.setLockOnResume(it) },
                                            onExportCsv = { triggerCsvExport() },
                                            onExportJson = { triggerJsonExport() },
                                            onImportJson = {
                                                importJsonLauncher.launch(arrayOf("application/json", "text/plain"))
                                            },
                                            onClearAllTransactions = { viewModel.clearAllTransactions() },
                                        )
                                    }
                                    composable(Routes.CATEGORIES) {
                                        CategoriesScreen(
                                            categories = state.categories,
                                            onBack = { navController.popBackStack() },
                                            onSaveCategory = { id, name, type, colorIdx, iconKey ->
                                                viewModel.saveCategory(id, name, type, colorIdx, iconKey)
                                            },
                                            onDeleteCategory = { viewModel.deleteCategory(it) },
                                        )
                                    }
                                    composable(Routes.AI_ASSISTANT) {
                                        AiPreparationScreen(
                                            healthReport = state.healthReport,
                                            responses = aiResponses,
                                            contextJsonPreview = { viewModel.buildAiContextPreview() },
                                            onAskQuestion = { viewModel.askLocalInsight(it) },
                                            onClearConversation = { viewModel.clearAiConversation() },
                                            onBack = { navController.popBackStack() },
                                            hideBalances = state.preferences.hideBalances,
                                        )
                                    }
                                    composable(Routes.PROFILE) {
                                        ProfileScreen(
                                            state = state,
                                            onSaveProfile = { name, email -> viewModel.updateProfile(name, email) },
                                            onUpdateAvatar = { path -> viewModel.updateUserAvatar(path) },
                                            onBack = { navController.popBackStack() },
                                        )
                                    }
                                    composable(Routes.SAVINGS_PLAN) {
                                        SavingsPlanScreen(
                                            totalBalanceCents = state.dashboardMetrics.totalBalanceCents,
                                            plans = state.savingsPlans,
                                            hideBalances = state.preferences.hideBalances,
                                            onSavePlan = { id, name, pct, cents, colorIdx, note ->
                                                viewModel.saveSavingsPlan(id, name, pct, cents, colorIdx, note)
                                            },
                                            onAdjustPlan = { plan, delta -> viewModel.adjustSavingsPlan(plan, delta) },
                                            onDeletePlan = { plan -> viewModel.deleteSavingsPlan(plan) },
                                            onBack = { navController.popBackStack() },
                                        )
                                    }
                                    composable(Routes.GOALS) {
                                        GoalsScreen(
                                            goals = state.financialGoals,
                                            hideBalances = state.preferences.hideBalances,
                                            onSaveGoal = { id, title, target, current, deadline, colorIdx, note ->
                                                viewModel.saveGoal(id, title, target, current, deadline, colorIdx, note)
                                            },
                                            onAdjustGoal = { goal, delta -> viewModel.adjustGoalProgress(goal, delta) },
                                            onDeleteGoal = { goal -> viewModel.deleteGoal(goal) },
                                            onBack = { navController.popBackStack() },
                                        )
                                    }
                                    composable(Routes.TOOLS) {
                                        ToolsScreen(onBack = { navController.popBackStack() })
                                    }
                                    composable(Routes.ATTACHMENTS) {
                                        AttachmentsScreen(
                                            attachments = state.attachments,
                                            transactions = state.transactions,
                                            onAddAttachment = { title, filePath, txId, note ->
                                                viewModel.addAttachment(title, filePath, txId, note)
                                            },
                                            onUpdateLink = { att, txId, title ->
                                                viewModel.updateAttachmentLink(att, txId, title)
                                            },
                                            onDeleteAttachment = { att -> viewModel.deleteAttachment(att) },
                                            onBack = { navController.popBackStack() },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    KwanzaSidebarOverlay(
                        isOpen = isSidebarOpen,
                        currentRoute = currentRoute,
                        userName = state.preferences.userName,
                        userEmail = state.preferences.userEmail,
                        userAvatarPath = state.preferences.userAvatarPath,
                        onNavigate = { route ->
                            if (route == Routes.SETTINGS) {
                                navigateTab(route)
                            } else if (currentRoute != route) {
                                navController.navigate(route) { launchSingleTop = true }
                            }
                        },
                        onClose = { isSidebarOpen = false },
                    )
                }

                if (showTxSheet) {
                    TransactionFormSheet(
                        initialType = txInitialType,
                        initialAccountId = txInitialAccountId,
                        editingTransaction = editingTx,
                        accounts = state.accounts,
                        categories = state.categories,
                        isSaving = state.isSaving,
                        onSave = { id, type, amountCents, desc, catId, accId, destAccId, dateMillis, notes, nonce ->
                            viewModel.saveTransaction(
                                existingId = id,
                                type = type,
                                amountCents = amountCents,
                                description = desc,
                                categoryId = catId,
                                accountId = accId,
                                destinationAccountId = destAccId,
                                dateMillis = dateMillis,
                                notes = notes,
                                clientRequestId = nonce,
                                onSuccess = { showTxSheet = false },
                            )
                        },
                        onDelete = { id -> viewModel.deleteTransaction(id) },
                        onDismiss = { showTxSheet = false },
                    )
                }
            }
        }
    }
}

/**
 * Ultra-clean pitch-black bottom navigation bar matching the reference image:
 * 2 minimal icons | Elevated rounded-square center transfer/add button | 2 minimal icons
 */
@Composable
private fun ReferenceBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onCenterAction: () -> Unit,
) {
    val semantic = KwanzaTheme.semantic
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                color = semantic.borderSubtle.copy(alpha = 0.6f),
                thickness = 1.dp,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(68.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LeftNavDestinations.forEach { dest ->
                    BottomIconSlot(
                        dest = dest,
                        selected = currentRoute == dest.route,
                        onClick = { onNavigate(dest.route) },
                    )
                }

                // Elevated rounded-square center action button matching reference image
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onCenterAction)
                        .testTag("fab_add_transaction"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Nova movimentação ou transferência",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                RightNavDestinations.forEach { dest ->
                    BottomIconSlot(
                        dest = dest,
                        selected = currentRoute == dest.route,
                        onClick = { onNavigate(dest.route) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomIconSlot(
    dest: BottomNavDestination,
    selected: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(dest.testTag),
    ) {
        Icon(
            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = dest.label,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}
