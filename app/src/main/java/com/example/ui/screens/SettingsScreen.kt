package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ThemeMode
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.theme.KwanzaTheme
import com.example.ui.viewmodel.FinanceUiState

@Composable
fun SettingsScreen(
    state: FinanceUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onOpenCategories: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onStartPinSetup: () -> Unit,
    onDisablePin: () -> Unit,
    onSetLockOnResume: (Boolean) -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onClearAllTransactions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    val prefs = state.preferences
    var showClearConfirm by remember { mutableStateOf(false) }
    var showPinDisableConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Definições",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "Privacidade, categorias, cópias de segurança e aparência",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Privacidade offline badge
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "100% Local e Offline",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Os seus dados ficam apenas neste dispositivo. Sem servidores externos, sem anúncios e sem rastreadores.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        // Tema claro / escuro
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, semantic.borderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Aparência", style = MaterialTheme.typography.titleMedium)
                    val modes = listOf(
                        ThemeMode.SYSTEM to "Sistema",
                        ThemeMode.LIGHT to "Claro",
                        ThemeMode.DARK to "Escuro",
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { idx, (mode, label) ->
                            SegmentedButton(
                                selected = prefs.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
                            ) {
                                Text(label)
                            }
                        }
                    }
                }
            }
        }

        // Organização e IA futura
        item {
            SettingsGroupCard(title = "Gestão e Inteligência") {
                SettingsActionRow(
                    icon = Icons.Rounded.Category,
                    title = "Gerir categorias",
                    subtitle = "${state.categories.size} categorias de entrada e saída",
                    onClick = onOpenCategories,
                    testTag = "settings_categories_row",
                )
                HorizontalDivider(color = semantic.borderSubtle)
                SettingsActionRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Análise financeira & preparação IA",
                    subtitle = "Consultas offline reais e estrutura pronta para IA futura",
                    onClick = onOpenAiAssistant,
                    testTag = "settings_ai_row",
                )
            }
        }

        // Segurança por PIN
        item {
            SettingsGroupCard(title = "Segurança e acesso") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Proteção por PIN", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        Text(
                            text = if (prefs.isPinEnabled) "Ativo (bloqueio local de acesso)" else "Desativado",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = prefs.isPinEnabled,
                        onCheckedChange = { enable ->
                            if (enable) onStartPinSetup() else showPinDisableConfirm = true
                        },
                        modifier = Modifier.testTag("pin_toggle_switch"),
                    )
                }
                if (prefs.isPinEnabled) {
                    HorizontalDivider(color = semantic.borderSubtle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Bloquear ao sair da aplicação",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = prefs.lockOnResume,
                            onCheckedChange = onSetLockOnResume,
                        )
                    }
                }
                HorizontalDivider(color = semantic.borderSubtle)
                Text(
                    text = "Nota técnica: o PIN protege o acesso à interface local da aplicação, mas não aplica encriptação ao ficheiro SQLite. A camada de segurança está isolada para suportar SQLCipher futuramente.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }

        // Cópia de segurança e exportação
        item {
            SettingsGroupCard(title = "Cópias de segurança e exportação") {
                SettingsActionRow(
                    icon = Icons.Rounded.Code,
                    title = "Guardar cópia de segurança (JSON)",
                    subtitle = "Inclui contas, categorias e todas as movimentações",
                    onClick = onExportJson,
                )
                HorizontalDivider(color = semantic.borderSubtle)
                SettingsActionRow(
                    icon = Icons.Rounded.Restore,
                    title = "Restaurar cópia de segurança (JSON)",
                    subtitle = "Substitui os dados atuais a partir de um backup",
                    onClick = onImportJson,
                )
                HorizontalDivider(color = semantic.borderSubtle)
                SettingsActionRow(
                    icon = Icons.Rounded.TableChart,
                    title = "Exportar histórico (CSV)",
                    subtitle = "Formato compatível com Excel e LibreOffice",
                    onClick = onExportCsv,
                )
            }
        }

        // Limpeza de dados
        item {
            SettingsGroupCard(title = "Zona de cuidado") {
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Limpar todas as movimentações",
                    subtitle = "Mantém categorias e contas, repõe saldos a 0,00 Kz",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = { showClearConfirm = true },
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Kwanza Budget v1.0 • Moeda: Kwanza (AOA/Kz)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Desenvolvido por Elizandro Mateus",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showClearConfirm) {
        ConfirmDeleteDialog(
            title = "Limpar todas as movimentações?",
            message = "Todos os registos serão eliminados permanentemente e os saldos iniciais serão repostos a 0,00 Kz. Faça uma cópia de segurança antes.",
            onConfirm = {
                showClearConfirm = false
                onClearAllTransactions()
            },
            onDismiss = { showClearConfirm = false },
        )
    }

    if (showPinDisableConfirm) {
        AlertDialog(
            onDismissRequest = { showPinDisableConfirm = false },
            title = { Text("Desativar PIN?") },
            text = { Text("Qualquer pessoa com acesso a este dispositivo poderá abrir a aplicação sem introduzir o PIN.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPinDisableConfirm = false
                        onDisablePin()
                    },
                ) {
                    Text("Desativar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDisableConfirm = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, KwanzaTheme.semantic.borderSubtle),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
