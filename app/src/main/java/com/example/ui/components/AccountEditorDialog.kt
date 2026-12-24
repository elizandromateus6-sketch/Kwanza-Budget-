package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entities.AccountEntity
import com.example.domain.model.AccountType
import com.example.domain.model.AngolanBankRegistry
import com.example.domain.model.ResolvedCardVisual
import com.example.ui.theme.KwanzaTheme
import com.example.util.CurrencyFormatter
import java.util.Locale

data class AccountEditorResult(
    val name: String,
    val type: AccountType,
    val initialBalanceCents: Long,
    val colorIndex: Int,
    val iconKey: String,
    val note: String,
    val bankName: String,
    val cardTitle: String,
    val cardStartHex: String,
    val cardEndHex: String,
    val cardAccentHex: String,
    val cardTextDark: Boolean,
    val isCustomVisual: Boolean,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountEditorDialog(
    editing: AccountEntity?,
    onSave: (AccountEditorResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val semantic = KwanzaTheme.semantic

    val initialIsCash = editing?.let { AccountType.fromRaw(it.type) == AccountType.CASH } ?: false
    var isCashCategory by remember(editing) { mutableStateOf(initialIsCash) }

    var accountName by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var bankName by remember(editing) {
        mutableStateOf(
            when {
                editing == null -> ""
                initialIsCash -> ""
                editing.bankName.isNotBlank() -> editing.bankName
                else -> editing.name
            },
        )
    }
    var initialText by remember(editing) {
        mutableStateOf(
            editing?.let {
                if (it.initialBalanceCents == 0L) "" else CurrencyFormatter.formatInputValue(it.initialBalanceCents)
            } ?: "",
        )
    }
    var note by remember(editing) { mutableStateOf(editing?.note ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    // Manual visual customization states
    var manualOverride by remember(editing) { mutableStateOf(editing?.isCustomVisual ?: false) }
    var manualStartHex by remember(editing) {
        mutableStateOf(
            editing?.cardStartHex?.takeIf { it.isNotBlank() }
                ?: AngolanBankRegistry.manualGradientPresets[1].startHex,
        )
    }
    var manualEndHex by remember(editing) {
        mutableStateOf(
            editing?.cardEndHex?.takeIf { it.isNotBlank() }
                ?: AngolanBankRegistry.manualGradientPresets[1].endHex,
        )
    }
    var manualAccentHex by remember(editing) {
        mutableStateOf(
            editing?.cardAccentHex?.takeIf { it.isNotBlank() }
                ?: AngolanBankRegistry.manualGradientPresets[1].accentHex,
        )
    }
    var manualTextDark by remember(editing) { mutableStateOf(editing?.cardTextDark ?: false) }
    var customCardTitle by remember(editing) {
        mutableStateOf(
            if (editing?.isCustomVisual == true) editing.cardTitle else "",
        )
    }
    var hueSliderValue by remember { mutableFloatStateOf(165f) }

    // Live auto-match against official Angolan bank themes
    val matchedBank = remember(bankName, isCashCategory) {
        if (isCashCategory) null else AngolanBankRegistry.matchBank(bankName)
    }
    val bankNotRecognized = !isCashCategory && bankName.trim().length >= 2 && matchedBank == null
    val showManualPanel = !isCashCategory && (manualOverride || bankNotRecognized)

    // Live balance parsed for card preview
    val previewBalanceCents = remember(initialText) {
        if (initialText.isBlank()) 0L else (CurrencyFormatter.parseToCents(initialText) ?: 0L)
    }

    // Live resolved card visual
    val previewVisual = remember(
        isCashCategory,
        matchedBank,
        bankName,
        manualOverride,
        manualStartHex,
        manualEndHex,
        manualAccentHex,
        manualTextDark,
        customCardTitle,
    ) {
        if (isCashCategory) {
            ResolvedCardVisual(
                badgeTitle = "CARTEIRA",
                startColor = AngolanBankRegistry.parseHexColor(AngolanBankRegistry.CASH_START_HEX, Color(0xFFA2F2B6)),
                endColor = AngolanBankRegistry.parseHexColor(AngolanBankRegistry.CASH_END_HEX, Color(0xFF3992D8)),
                accentColor = AngolanBankRegistry.parseHexColorOrNull(AngolanBankRegistry.CASH_ACCENT_HEX),
                contentColor = Color(0xFF101512),
                iconKey = AccountType.CASH.iconKey,
                isCash = true,
                matchedBank = null,
            )
        } else if (!manualOverride && matchedBank != null) {
            ResolvedCardVisual(
                badgeTitle = matchedBank.badgeTitle,
                startColor = AngolanBankRegistry.parseHexColor(matchedBank.startHex, Color(0xFF002855)),
                endColor = AngolanBankRegistry.parseHexColor(matchedBank.endHex, Color(0xFF0055A5)),
                accentColor = AngolanBankRegistry.parseHexColorOrNull(matchedBank.accentHex),
                contentColor = if (matchedBank.darkText) Color(0xFF14110A) else Color.White,
                iconKey = AccountType.BANK.iconKey,
                isCash = false,
                matchedBank = matchedBank,
            )
        } else {
            val resolvedTitle = customCardTitle.ifBlank {
                matchedBank?.badgeTitle ?: bankName.trim().ifBlank { "BANCO" }
            }.uppercase(Locale.ROOT).take(18)

            ResolvedCardVisual(
                badgeTitle = resolvedTitle,
                startColor = AngolanBankRegistry.parseHexColor(manualStartHex, Color(0xFF2C302B)),
                endColor = AngolanBankRegistry.parseHexColor(manualEndHex, Color(0xFF121412)),
                accentColor = AngolanBankRegistry.parseHexColorOrNull(manualAccentHex),
                contentColor = if (manualTextDark) Color(0xFF121412) else Color.White,
                iconKey = AccountType.BANK.iconKey,
                isCash = false,
                matchedBank = matchedBank,
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, semantic.borderSubtle),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editing == null) "Nova conta" else "Editar conta",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isCashCategory) "Carteira em dinheiro físico" else "Reconhecimento automático de bancos de Angola",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = semantic.borderSubtle)

                // Scrollable body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // 1. Live full-size card preview at top
                    BankCardPreview(
                        visual = previewVisual,
                        accountName = accountName,
                        balanceCents = previewBalanceCents,
                        hideBalances = false,
                        height = 172.dp,
                        cardTestTag = "account_preview_card",
                    )

                    // 2. Manual customization toggle (right below the preview card for Bank category)
                    AnimatedVisibility(visible = !isCashCategory) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (showManualPanel) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else semantic.borderSubtle,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = !manualOverride
                                        manualOverride = next
                                        if (next && matchedBank != null && customCardTitle.isBlank()) {
                                            manualStartHex = matchedBank.startHex
                                            manualEndHex = matchedBank.endHex
                                            manualAccentHex = matchedBank.accentHex
                                            manualTextDark = matchedBank.darkText
                                            customCardTitle = matchedBank.badgeTitle
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = null,
                                        tint = if (showManualPanel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column {
                                        Text(
                                            text = "Personalizar visual manualmente",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = when {
                                                manualOverride && matchedBank != null -> "Desative para voltar ao tema ${matchedBank.badgeTitle}"
                                                bankNotRecognized -> "Instituição não reconhecida — escolha o visual"
                                                matchedBank != null -> "Tema oficial ${matchedBank.badgeTitle} ativo"
                                                else -> "Escolha cor, gradiente, texto e sigla"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Switch(
                                    checked = manualOverride,
                                    onCheckedChange = { checked ->
                                        manualOverride = checked
                                        if (checked && matchedBank != null && customCardTitle.isBlank()) {
                                            manualStartHex = matchedBank.startHex
                                            manualEndHex = matchedBank.endHex
                                            manualAccentHex = matchedBank.accentHex
                                            manualTextDark = matchedBank.darkText
                                            customCardTitle = matchedBank.badgeTitle
                                        }
                                    },
                                    modifier = Modifier.testTag("account_manual_toggle"),
                                )
                            }
                        }
                    }

                    // 3. Manual customization panel
                    AnimatedVisibility(
                        visible = showManualPanel,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        ManualCardCustomizationPanel(
                            startHex = manualStartHex,
                            endHex = manualEndHex,
                            textDark = manualTextDark,
                            cardTitle = customCardTitle,
                            cardTitlePlaceholder = matchedBank?.badgeTitle ?: bankName.trim().ifBlank { "EX: MINHA CONTA" },
                            hueValue = hueSliderValue,
                            unrecognizedHint = bankNotRecognized && !manualOverride,
                            onPresetSelected = { preset ->
                                manualOverride = true
                                manualStartHex = preset.startHex
                                manualEndHex = preset.endHex
                                manualAccentHex = preset.accentHex
                                manualTextDark = preset.darkText
                            },
                            onHueChange = { hue ->
                                manualOverride = true
                                hueSliderValue = hue
                                val (s, e) = AngolanBankRegistry.hueToHexPair(hue)
                                manualStartHex = s
                                manualEndHex = e
                                manualAccentHex = ""
                            },
                            onTextDarkChange = { dark ->
                                manualOverride = true
                                manualTextDark = dark
                            },
                            onCardTitleChange = { title ->
                                manualOverride = true
                                customCardTitle = title
                            },
                        )
                    }

                    // 4. Category Selection: Dinheiro Físico vs Banco
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Categoria da conta",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CategoryChoiceCard(
                                label = "Dinheiro Físico",
                                selected = isCashCategory,
                                icon = Icons.Rounded.AccountBalanceWallet,
                                onClick = {
                                    isCashCategory = true
                                    manualOverride = false
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("account_category_cash"),
                            )
                            CategoryChoiceCard(
                                label = "Banco",
                                selected = !isCashCategory,
                                icon = Icons.Rounded.AccountBalance,
                                onClick = { isCashCategory = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("account_category_bank"),
                            )
                        }
                    }

                    // 5. Smart Bank Input + Auto-Match badge + Quick suggestion chips
                    AnimatedVisibility(visible = !isCashCategory) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = bankName,
                                onValueChange = { bankName = it },
                                label = { Text("Instituição bancária") },
                                placeholder = { Text("Ex: BFA, Atlântico, BAI, BIC, BPC...") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("account_bank_input"),
                            )

                            // Auto-match feedback pill
                            if (matchedBank != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AngolanBankRegistry.parseHexColor(matchedBank.startHex, MaterialTheme.colorScheme.primary)
                                        .copy(alpha = 0.16f),
                                    border = BorderStroke(
                                        1.dp,
                                        AngolanBankRegistry.parseHexColor(matchedBank.startHex, MaterialTheme.colorScheme.primary)
                                            .copy(alpha = 0.45f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (manualOverride) {
                                                "Reconhecido: ${matchedBank.displayName} (visual manual ativo)"
                                            } else {
                                                "Tema oficial detetado: ${matchedBank.displayName}"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            } else if (bankNotRecognized) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, semantic.borderSubtle),
                                ) {
                                    Text(
                                        text = "Banco não reconhecido — personalize o cartão acima.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }

                            Text(
                                text = "Sugestões rápidas (Angola)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                AngolanBankRegistry.quickChips.forEach { preset ->
                                    val selected = matchedBank?.id == preset.id
                                    val chipDotColor = AngolanBankRegistry.parseHexColor(
                                        preset.startHex,
                                        MaterialTheme.colorScheme.primary,
                                    )
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            bankName = preset.badgeTitle
                                            if (manualOverride) {
                                                manualOverride = false
                                                customCardTitle = ""
                                            }
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(chipDotColor),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = preset.badgeTitle,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = chipDotColor.copy(alpha = 0.22f),
                                            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                        ),
                                        modifier = Modifier.testTag("bank_chip_${preset.id}"),
                                    )
                                }
                            }
                        }
                    }

                    // 6. Standard Account Details
                    OutlinedTextField(
                        value = accountName,
                        onValueChange = {
                            accountName = it
                            errorText = null
                        },
                        label = { Text("Nome da conta") },
                        placeholder = {
                            Text(
                                if (isCashCategory) "Ex: Carteira Principal" else "Ex: Conta Ordenado, Poupança",
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_name_input"),
                    )

                    OutlinedTextField(
                        value = initialText,
                        onValueChange = { initialText = it },
                        label = { Text("Saldo inicial (Kz)") },
                        placeholder = { Text("0,00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Nota opcional") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    errorText?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                HorizontalDivider(color = semantic.borderSubtle)

                // Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val cleanName = accountName.trim()
                            if (cleanName.isEmpty()) {
                                errorText = "Indique o nome da conta."
                                return@Button
                            }
                            val initCents = if (initialText.isBlank()) 0L else (CurrencyFormatter.parseToCents(initialText) ?: 0L)
                            val cleanBank = bankName.trim()
                            val savedType = if (isCashCategory) {
                                AccountType.CASH
                            } else {
                                val existingType = editing?.let { AccountType.fromRaw(it.type) }
                                if (existingType != null && existingType != AccountType.CASH) existingType else AccountType.BANK
                            }

                            val result = if (isCashCategory) {
                                AccountEditorResult(
                                    name = cleanName,
                                    type = AccountType.CASH,
                                    initialBalanceCents = initCents,
                                    colorIndex = editing?.colorIndex ?: 0,
                                    iconKey = AccountType.CASH.iconKey,
                                    note = note.trim(),
                                    bankName = "",
                                    cardTitle = "CARTEIRA",
                                    cardStartHex = AngolanBankRegistry.CASH_START_HEX,
                                    cardEndHex = AngolanBankRegistry.CASH_END_HEX,
                                    cardAccentHex = AngolanBankRegistry.CASH_ACCENT_HEX,
                                    cardTextDark = true,
                                    isCustomVisual = false,
                                )
                            } else if (!manualOverride && matchedBank != null) {
                                AccountEditorResult(
                                    name = cleanName,
                                    type = savedType,
                                    initialBalanceCents = initCents,
                                    colorIndex = editing?.colorIndex ?: AngolanBankRegistry.banks.indexOf(matchedBank).coerceAtLeast(0),
                                    iconKey = savedType.iconKey,
                                    note = note.trim(),
                                    bankName = cleanBank.ifBlank { matchedBank.badgeTitle },
                                    cardTitle = matchedBank.badgeTitle,
                                    cardStartHex = matchedBank.startHex,
                                    cardEndHex = matchedBank.endHex,
                                    cardAccentHex = matchedBank.accentHex,
                                    cardTextDark = matchedBank.darkText,
                                    isCustomVisual = false,
                                )
                            } else {
                                AccountEditorResult(
                                    name = cleanName,
                                    type = savedType,
                                    initialBalanceCents = initCents,
                                    colorIndex = editing?.colorIndex ?: 1,
                                    iconKey = savedType.iconKey,
                                    note = note.trim(),
                                    bankName = cleanBank,
                                    cardTitle = customCardTitle.trim().ifBlank {
                                        matchedBank?.badgeTitle ?: cleanBank.ifBlank { "BANCO" }
                                    }.uppercase(Locale.ROOT).take(18),
                                    cardStartHex = manualStartHex,
                                    cardEndHex = manualEndHex,
                                    cardAccentHex = manualAccentHex,
                                    cardTextDark = manualTextDark,
                                    isCustomVisual = true,
                                )
                            }
                            onSave(result)
                        },
                        modifier = Modifier.testTag("save_account_button"),
                    ) {
                        Text("Guardar")
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChoiceCard(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else semantic.borderSubtle
    val bgColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ManualCardCustomizationPanel(
    startHex: String,
    endHex: String,
    textDark: Boolean,
    cardTitle: String,
    cardTitlePlaceholder: String,
    hueValue: Float,
    unrecognizedHint: Boolean,
    onPresetSelected: (com.example.domain.model.CardGradientPreset) -> Unit,
    onHueChange: (Float) -> Unit,
    onTextDarkChange: (Boolean) -> Unit,
    onCardTitleChange: (String) -> Unit,
) {
    val semantic = KwanzaTheme.semantic
    val rainbowColors = remember {
        listOf(
            Color(0xFFFF3B30),
            Color(0xFFFF9500),
            Color(0xFFFFCC00),
            Color(0xFF34C759),
            Color(0xFF00C7BE),
            Color(0xFF007AFF),
            Color(0xFF5856D6),
            Color(0xFFAF52DE),
            Color(0xFFFF2D55),
            Color(0xFFFF3B30),
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, semantic.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("manual_customization_panel"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (unrecognizedHint) {
                Text(
                    text = "Personalização ativa automaticamente porque a instituição não está na lista.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // 1. Gradient presets row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Cor / Gradiente do cartão",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AngolanBankRegistry.manualGradientPresets.forEach { preset ->
                        val isSelected = preset.startHex.equals(startHex, ignoreCase = true) &&
                            preset.endHex.equals(endHex, ignoreCase = true)
                        val sColor = AngolanBankRegistry.parseHexColor(preset.startHex, Color.Gray)
                        val eColor = AngolanBankRegistry.parseHexColor(preset.endHex, Color.DarkGray)
                        val checkTint = if (preset.darkText) Color(0xFF121412) else Color.White

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPresetSelected(preset) }
                                .padding(vertical = 2.dp)
                                .testTag("gradient_preset_${preset.id}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(sColor, eColor),
                                            start = Offset(0f, 0f),
                                            end = Offset(100f, 100f),
                                        ),
                                    )
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else semantic.borderSubtle,
                                        shape = RoundedCornerShape(14.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selecionado",
                                        tint = checkTint,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Free color hue slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Cor livre",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .padding(horizontal = 8.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(rainbowColors)),
                    )
                    Slider(
                        value = hueValue,
                        onValueChange = onHueChange,
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.onSurface,
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent,
                        ),
                        modifier = Modifier.testTag("card_hue_slider"),
                    )
                }
            }

            // 2. Text color selector (Branco / Preto)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Cor do texto",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !textDark,
                        onClick = { onTextDarkChange(false) },
                        label = { Text("Branco") },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(1.dp, Color.Gray.copy(alpha = 0.5f), CircleShape),
                            )
                        },
                        modifier = Modifier.testTag("card_text_white"),
                    )
                    FilterChip(
                        selected = textDark,
                        onClick = { onTextDarkChange(true) },
                        label = { Text("Preto") },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF121412))
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                            )
                        },
                        modifier = Modifier.testTag("card_text_dark"),
                    )
                }
            }

            // 3. Card badge / title input
            OutlinedTextField(
                value = cardTitle,
                onValueChange = { onCardTitleChange(it.take(18)) },
                label = { Text("Sigla / Título no cartão") },
                placeholder = { Text(cardTitlePlaceholder.uppercase(Locale.ROOT).take(18)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_title_input"),
            )
        }
    }
}
