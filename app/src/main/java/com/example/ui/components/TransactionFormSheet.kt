package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.AccountEntity
import com.example.data.local.entities.CategoryEntity
import com.example.data.local.entities.TransactionEntity
import com.example.domain.model.TransactionType
import com.example.ui.theme.KwanzaTheme
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.IconCatalog
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionFormSheet(
    initialType: TransactionType,
    initialAccountId: Long? = null,
    editingTransaction: TransactionEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    isSaving: Boolean,
    onSave: (
        existingId: Long?,
        type: TransactionType,
        amountCents: Long,
        description: String,
        categoryId: Long?,
        accountId: Long,
        destinationAccountId: Long?,
        dateMillis: Long,
        notes: String,
        requestNonce: String,
    ) -> Unit,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = KwanzaTheme.semantic

    // Unique nonce per form open to guarantee double-tap idempotency in SQLite
    val requestNonce = remember(editingTransaction?.id) {
        editingTransaction?.clientRequestId ?: UUID.randomUUID().toString()
    }

    var selectedType by remember(editingTransaction, initialType) {
        mutableStateOf(editingTransaction?.let { TransactionType.fromRaw(it.type) } ?: initialType)
    }
    var amountText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.let { CurrencyFormatter.formatInputValue(it.amountCents) } ?: "")
    }
    var description by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.description ?: "")
    }
    var notes by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.notes ?: "")
    }
    var dateMillis by remember(editingTransaction) {
        mutableLongStateOf(editingTransaction?.dateMillis ?: DateUtils.normalizeToNoon(System.currentTimeMillis()))
    }
    var selectedAccountId by remember(editingTransaction, initialAccountId, accounts) {
        mutableStateOf(
            editingTransaction?.accountId
                ?: initialAccountId?.takeIf { targetId -> accounts.any { it.id == targetId } }
                ?: accounts.firstOrNull()?.id,
        )
    }
    var destinationAccountId by remember(editingTransaction, accounts, selectedAccountId) {
        mutableStateOf(
            editingTransaction?.destinationAccountId
                ?: accounts.firstOrNull { it.id != selectedAccountId }?.id,
        )
    }

    val availableCategories = remember(categories, selectedType) {
        val target = if (selectedType == TransactionType.INCOME) "INCOME" else "EXPENSE"
        categories.filter { it.type == target }
    }
    var selectedCategoryId by remember(editingTransaction, availableCategories, selectedType) {
        val initial = editingTransaction?.categoryId?.takeIf { id ->
            availableCategories.any { it.id == id }
        }
        mutableStateOf(initial ?: availableCategories.firstOrNull()?.id)
    }

    var errorText by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingTransaction == null) "Nova movimentação" else "Editar movimentação",
                    style = MaterialTheme.typography.titleLarge,
                )
                if (editingTransaction != null && onDelete != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_transaction_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Eliminar movimentação",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // Tipo: Entrada / Saída / Transferência
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = selectedType == type,
                        onClick = {
                            selectedType = type
                            errorText = null
                            if (type == TransactionType.TRANSFER && destinationAccountId == selectedAccountId) {
                                destinationAccountId = accounts.firstOrNull { it.id != selectedAccountId }?.id
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = TransactionType.entries.size),
                        modifier = Modifier.testTag("type_${type.name.lowercase()}"),
                    ) {
                        Text(type.label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (selectedType == TransactionType.TRANSFER) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semantic.transferContainer,
                ) {
                    Text(
                        text = "Transferências internas movem dinheiro entre as suas contas sem contar como entrada ou despesa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.transfer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Valor em Kz
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorText = null
                },
                label = { Text("Valor (Kz)") },
                placeholder = { Text("Ex: 25000,00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                suffix = {
                    Text(
                        "Kz",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input"),
            )

            // Descrição
            OutlinedTextField(
                value = description,
                onValueChange = {
                    description = it
                    errorText = null
                },
                label = { Text("Descrição") },
                placeholder = {
                    Text(
                        when (selectedType) {
                            TransactionType.INCOME -> "Ex: Salário mensal"
                            TransactionType.EXPENSE -> "Ex: Compras no supermercado"
                            TransactionType.TRANSFER -> "Ex: Reforço carteira digital"
                        },
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_description_input"),
            )

            // Data (DD/MM/AAAA)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .testTag("tx_date_picker_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Data",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = DateUtils.formatDate(dateMillis),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = "Escolher data",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // Conta de origem / utilizada
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when (selectedType) {
                        TransactionType.INCOME -> "Conta de destino"
                        TransactionType.EXPENSE -> "Conta utilizada"
                        TransactionType.TRANSFER -> "Conta de origem"
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = selectedAccountId == acc.id,
                            onClick = {
                                selectedAccountId = acc.id
                                errorText = null
                                if (selectedType == TransactionType.TRANSFER && destinationAccountId == acc.id) {
                                    destinationAccountId = accounts.firstOrNull { it.id != acc.id }?.id
                                }
                            },
                            label = { Text(acc.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = IconCatalog.iconFor(acc.iconKey),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                }
            }

            // Conta destino (apenas transferências)
            if (selectedType == TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Conta de destino",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    if (accounts.size < 2) {
                        Text(
                            text = "Crie pelo menos duas contas para realizar transferências.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            accounts.filter { it.id != selectedAccountId }.forEach { acc ->
                                FilterChip(
                                    selected = destinationAccountId == acc.id,
                                    onClick = {
                                        destinationAccountId = acc.id
                                        errorText = null
                                    },
                                    label = { Text(acc.name) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = IconCatalog.iconFor(acc.iconKey),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            } else {
                // Categorias (Entrada ou Saída)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Categoria",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        availableCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = {
                                    selectedCategoryId = cat.id
                                    errorText = null
                                },
                                label = { Text(cat.name) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = IconCatalog.iconFor(cat.iconKey),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                            )
                        }
                    }
                }
            }

            // Observações opcionais
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Observações (opcional)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            errorText?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        val parsedAmount = CurrencyFormatter.parseToCents(amountText)
                        val accId = selectedAccountId
                        when {
                            parsedAmount == null || parsedAmount <= 0L -> {
                                errorText = "Introduza um valor válido superior a zero."
                            }
                            description.trim().isEmpty() -> {
                                errorText = "Introduza uma descrição."
                            }
                            accId == null -> {
                                errorText = "Selecione uma conta válida."
                            }
                            selectedType == TransactionType.TRANSFER &&
                                (destinationAccountId == null || destinationAccountId == accId) -> {
                                errorText = "Escolha contas de origem e destino diferentes."
                            }
                            else -> {
                                onSave(
                                    editingTransaction?.id,
                                    selectedType,
                                    parsedAmount,
                                    description,
                                    if (selectedType == TransactionType.TRANSFER) null else selectedCategoryId,
                                    accId,
                                    if (selectedType == TransactionType.TRANSFER) destinationAccountId else null,
                                    dateMillis,
                                    notes,
                                    requestNonce,
                                )
                            }
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1.6f)
                        .testTag("save_transaction_button"),
                ) {
                    Text(if (isSaving) "A guardar..." else "Guardar")
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { chosen ->
                            dateMillis = DateUtils.normalizeToNoon(chosen)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm && editingTransaction != null && onDelete != null) {
        ConfirmDeleteDialog(
            onConfirm = {
                showDeleteConfirm = false
                onDelete(editingTransaction.id)
                onDismiss()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}
