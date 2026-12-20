package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.navigation.Routes
import com.example.ui.theme.KwanzaTheme
import com.example.ui.theme.LimePrimary
import com.example.ui.theme.OledBlack

private data class SidebarMenuItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val MiddleSidebarItems = listOf(
    SidebarMenuItem(
        route = Routes.ACCOUNTS,
        label = "Contas",
        selectedIcon = Icons.Rounded.AccountBalance,
        unselectedIcon = Icons.Outlined.AccountBalance,
        testTag = "sidebar_item_accounts",
    ),
    SidebarMenuItem(
        route = Routes.CATEGORIES,
        label = "Categorias",
        selectedIcon = Icons.Rounded.Category,
        unselectedIcon = Icons.Outlined.Category,
        testTag = "sidebar_item_categories",
    ),
    SidebarMenuItem(
        route = Routes.SAVINGS_PLAN,
        label = "Plano de Poupança",
        selectedIcon = Icons.Rounded.Savings,
        unselectedIcon = Icons.Outlined.Savings,
        testTag = "sidebar_item_savings",
    ),
    SidebarMenuItem(
        route = Routes.GOALS,
        label = "Objetivos Financeiros",
        selectedIcon = Icons.Rounded.Flag,
        unselectedIcon = Icons.Outlined.Flag,
        testTag = "sidebar_item_goals",
    ),
    SidebarMenuItem(
        route = Routes.TOOLS,
        label = "Ferramentas",
        selectedIcon = Icons.Rounded.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
        testTag = "sidebar_item_tools",
    ),
    SidebarMenuItem(
        route = Routes.ATTACHMENTS,
        label = "Imagens Anexadas",
        selectedIcon = Icons.Rounded.Image,
        unselectedIcon = Icons.Outlined.Image,
        testTag = "sidebar_item_attachments",
    ),
)

/**
 * Modern collapsible left sidebar drawer overlay with rounded right corners,
 * semi-transparent backdrop scrim, and Black (#000000) / Lime (#C6FF33) active highlights.
 * Hidden by default and leaves the bottom navigation bar untouched.
 */
@Composable
fun KwanzaSidebarOverlay(
    isOpen: Boolean,
    currentRoute: String,
    userName: String,
    userEmail: String,
    userAvatarPath: String?,
    onNavigate: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isOpen) {
        BackHandler(onBack = onClose)
    }

    val semantic = KwanzaTheme.semantic
    val isDark = MaterialTheme.colorScheme.background == OledBlack
    val drawerBg = if (isDark) Color(0xFF141613) else MaterialTheme.colorScheme.surface
    val drawerBorder = semantic.borderSubtle

    Box(modifier = modifier.fillMaxSize()) {
        // Semi-transparent backdrop scrim
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(animationSpec = tween(220)),
            exit = fadeOut(animationSpec = tween(180)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose,
                    )
                    .testTag("sidebar_scrim"),
            )
        }

        // Retractable rounded left sidebar panel
        AnimatedVisibility(
            visible = isOpen,
            enter = slideInHorizontally(
                animationSpec = tween(260),
                initialOffsetX = { -it },
            ) + fadeIn(animationSpec = tween(200)),
            exit = slideOutHorizontally(
                animationSpec = tween(220),
                targetOffsetX = { -it },
            ) + fadeOut(animationSpec = tween(160)),
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.80f)
                    .widthIn(max = 304.dp)
                    .testTag("sidebar_drawer_panel"),
                shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                color = drawerBg,
                border = BorderStroke(1.dp, drawerBorder),
                shadowElevation = 16.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    // 1. Perfil (top circular photo + user name + toggle button)
                    val isProfileActive = currentRoute == Routes.PROFILE
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                onClose()
                                onNavigate(Routes.PROFILE)
                            }
                            .testTag("sidebar_item_profile"),
                        shape = RoundedCornerShape(20.dp),
                        color = if (isProfileActive) {
                            if (isDark) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else semantic.pillActive
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isProfileActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            else drawerBorder.copy(alpha = 0.8f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            UserAvatarBadge(
                                avatarPath = userAvatarPath,
                                size = 44.dp,
                                modifier = Modifier.clickable(onClick = onClose),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userName.ifBlank { "Utilizador" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = userEmail.ifBlank { "Ver perfil" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isProfileActive) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("sidebar_close_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Fechar menu",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = drawerBorder.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(10.dp))

                    // Items 2..7 scrollable list
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MiddleSidebarItems.forEach { item ->
                            val selected = currentRoute == item.route
                            SidebarNavRow(
                                label = item.label,
                                icon = if (selected) item.selectedIcon else item.unselectedIcon,
                                selected = selected,
                                isDark = isDark,
                                testTag = item.testTag,
                                onClick = {
                                    onClose()
                                    onNavigate(item.route)
                                },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = drawerBorder.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(10.dp))

                    // 8. Configurações (pinned at bottom of drawer)
                    val isSettingsSelected = currentRoute == Routes.SETTINGS
                    SidebarNavRow(
                        label = "Configurações",
                        icon = if (isSettingsSelected) Icons.Rounded.Settings else Icons.Outlined.Settings,
                        selected = isSettingsSelected,
                        isDark = isDark,
                        testTag = "sidebar_item_settings",
                        onClick = {
                            onClose()
                            onNavigate(Routes.SETTINGS)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarNavRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val activeBg = MaterialTheme.colorScheme.primary
    val activeContent = MaterialTheme.colorScheme.onPrimary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) activeBg else Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeContent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) activeContent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
