package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entities.CategoryEntity
import com.example.domain.model.TransactionType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.theme.KwanzaTheme
import com.example.util.IconCatalog

@Composable
fun CategoriesScreen(
    categories: List<CategoryEntity>,
    onBack: () -> Unit,
    onSaveCategory: (
        existingId: Long?,
        name: String,
        type: TransactionType,
        colorIndex: Int,
        iconKey: String,
    ) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = KwanzaTheme.semantic
    var selectedTab by remember { mutableStateOf(TransactionType.EXPENSE) }
    var showEditor by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<CategoryEntity?>(null) }

    val visibleCategories = remember(categories, selectedTab) {
        val target = if (selectedTab == TransactionType.INCOME) "INCOME" else "EXPENSE"
        categories.filter { it.type == target }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                }
                Text(
                    text = "Categorias",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
            IconButton(
                onClick = {
                    editingCategory = null
                    showEditor = true
                },
                modifier = Modifier.testTag("add_category_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nova categoria", tint = MaterialTheme.colorScheme.primary)
            }
        }

        val tabs = listOf(TransactionType.EXPENSE, TransactionType.INCOME)
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            tabs.forEachIndexed { idx, tab ->
                SegmentedButton(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                ) {
                    Text(if (tab == TransactionType.INCOME) "Entradas" else "Saídas")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(visibleCategories, key = { it.id }) { cat ->
                val color = semantic.chartPalette.getOrElse(cat.colorIndex % semantic.chartPalette.size) {
                    MaterialTheme.colorScheme.primary
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            editingCategory = cat
                            showEditor = true
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(color.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = IconCatalog.iconFor(cat.iconKey),
                                contentDescription = cat.name,
                                tint = color,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                text = if (cat.type == "INCOME") "Categoria de entrada" else "Categoria de saída",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                editingCategory = cat
                                showEditor = true
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Editar categoria",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { deleteCandidate = cat },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Eliminar categoria",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        CategoryEditorDialog(
            editing = editingCategory,
            defaultType = selectedTab,
            onSave = { name, type, colorIndex, iconKey ->
                onSaveCategory(editingCategory?.id, name, type, colorIndex, iconKey)
                showEditor = false
            },
            onDismiss = { showEditor = false },
        )
    }

    deleteCandidate?.let { cat ->
        ConfirmDeleteDialog(
            title = "Eliminar \"${cat.name}\"?",
            message = "As movimentações anteriores serão mantidas como \"Sem categoria\".",
            onConfirm = {
                deleteCandidate = null
                onDeleteCategory(cat)
            },
            onDismiss = { deleteCandidate = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorDialog(
    editing: CategoryEntity?,
    defaultType: TransactionType,
    onSave: (String, TransactionType, Int, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KwanzaTheme.semantic.chartPalette
    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var type by remember(editing) {
        mutableStateOf(
            when (editing?.type) {
                "INCOME" -> TransactionType.INCOME
                "EXPENSE" -> TransactionType.EXPENSE
                else -> defaultType
            },
        )
    }
    var iconKey by remember(editing) { mutableStateOf(editing?.iconKey ?: "category") }
    var colorIndex by remember(editing) { mutableIntStateOf(editing?.colorIndex ?: 0) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Nova categoria" else "Editar categoria") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("Nome da categoria") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("category_name_input"),
                )
                Text("Ícone", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconCatalog.categoryIconOptions.take(10).forEach { (key, _) ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = {
                                Icon(
                                    imageVector = IconCatalog.iconFor(key),
                                    contentDescription = key,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                }
                Text("Cor", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    palette.forEachIndexed { idx, color ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { colorIndex = idx },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (colorIndex == idx) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface),
                                )
                            }
                        }
                    }
                }
                errorText?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        errorText = "Indique o nome da categoria."
                    } else {
                        onSave(clean, type, colorIndex, iconKey)
                    }
                },
                modifier = Modifier.testTag("save_category_button"),
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
