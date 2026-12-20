package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

object Routes {
    const val DASHBOARD = "dashboard"
    const val HISTORY = "history"
    const val ACCOUNTS = "accounts"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val CATEGORIES = "categories"
    const val AI_ASSISTANT = "ai_assistant"
    const val PROFILE = "profile"
    const val SAVINGS_PLAN = "savings_plan"
    const val GOALS = "goals"
    const val TOOLS = "tools"
    const val ATTACHMENTS = "attachments"
}

data class BottomNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

// 4 tabs flanking the center elevated transfer/new-transaction square button (matches reference)
val LeftNavDestinations = listOf(
    BottomNavDestination(
        route = Routes.DASHBOARD,
        label = "Carteira",
        selectedIcon = Icons.Rounded.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "nav_dashboard",
    ),
    BottomNavDestination(
        route = Routes.REPORTS,
        label = "Relatórios",
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_reports",
    ),
)

val RightNavDestinations = listOf(
    BottomNavDestination(
        route = Routes.HISTORY,
        label = "Histórico",
        selectedIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
        testTag = "nav_history",
    ),
    BottomNavDestination(
        route = Routes.SETTINGS,
        label = "Definições",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
    ),
)

val MainDestinations = LeftNavDestinations + RightNavDestinations
