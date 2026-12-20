package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entities.AttachmentEntity
import com.example.data.local.entities.TransactionEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.KwanzaTheme
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import com.example.util.LocalImageStorage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentsScreen(
    attachments: List<AttachmentEntity>,
    transactions: List<TransactionEntity>,
    onAddAttachment: (title: String, filePath: String, transactionId: Long?, note: String) -> Unit,
    onUpdateLink: (AttachmentEntity, Long?, String?) -> Unit,
    onDeleteAttachment: (AttachmentEntity) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val txMap = remember(transactions) { transactions.associateBy { it.id } }

    var filterMode by remember { mutableIntStateOf(0) } // 0 = Todas, 1 = Vinculadas, 2 = Sem vínculo
    var pendingFilePath by remember { mutableStateOf<String?>(null) }
    var previewing by remember { mutableStateOf<AttachmentEntity?>(null) }
    var deleting by remember { mutableStateOf<AttachmentEntity?>(null) }

    val displayed = remember(attachments, filterMode) {
        when (filterMode) {
            1 -> attachments.filter { it.transactionId != null }
            2 -> attachments.filter { it.transactionId == null }
            else -> attachments
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = LocalImageStorage.savePickedImage(context, uri)
                if (path != null) pendingFilePath = path
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Imagens Anexadas", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("attachments_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    pickImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("attachments_add_fab"),
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Carregar fatura ou comprovativo")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = filterMode == 0, onClick = { filterMode = 0 }, label = { Text("Todas (${attachments.size})") })
                FilterChip(selected = filterMode == 1, onClick = { filterMode = 1 }, label = { Text("Vinculadas") })
                FilterChip(selected = filterMode == 2, onClick = { filterMode = 2 }, label = { Text("Sem vínculo") })
            }

            if (displayed.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Image,
                        title = "Sem faturas ou comprovativos",
                        message = "Carregue fotos de recibos e associe cada imagem diretamente a uma movimentação registada.",
                        actionLabel = "Carregar imagem",
                        onAction = {
                            pickImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(displayed, key = { it.id }) { att ->
                        AttachmentGridCard(
                            attachment = att,
                            linkedTransaction = att.transactionId?.let { txMap[it] },
                            onClick = { previewing = att },
                        )
                    }
                }
            }
        }
    }

    pendingFilePath?.let { path ->
        LinkAttachmentDialog(
            titleLabel = "Nova fatura / comprovativo",
            initialTitle = "",
            initialTransactionId = null,
            transactions = transactions,
            onConfirm = { title, txId, note ->
                onAddAttachment(title, path, txId, note)
                pendingFilePath = null
            },
            onDismiss = {
                LocalImageStorage.deleteFileQuietly(path)
                pendingFilePath = null
            },
        )
    }

    previewing?.let { att ->
        AttachmentPreviewDialog(
            attachment = att,
            linkedTransaction = att.transactionId?.let { txMap[it] },
            transactions = transactions,
            onUpdateLink = { newTxId ->
                onUpdateLink(att, newTxId, null)
                previewing = att.copy(transactionId = newTxId)
            },
            onDelete = {
                previewing = null
                deleting = att
            },
            onDismiss = { previewing = null },
        )
    }

    deleting?.let { att ->
        ConfirmDeleteDialog(
            title = "Eliminar imagem?",
            message = "O comprovativo \"${att.title}\" será removido da galeria local.",
            onConfirm = {
                onDeleteAttachment(att)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun AttachmentGridCard(
    attachment: AttachmentEntity,
    linkedTransaction: TransactionEntity?,
    onClick: () -> Unit,
) {
    val semantic = KwanzaTheme.semantic
    var thumb by remember(attachment.filePath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(attachment.filePath) {
        thumb = LocalImageStorage.decodeBitmap(attachment.filePath, maxDimensionPx = 480)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("attachment_card_${attachment.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.borderSubtle),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = thumb
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = attachment.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        Icons.Rounded.Image,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp),
                    )
                }
                if (linkedTransaction != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.AttachFile,
                            contentDescription = "Vinculado",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(14.dp),
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = attachment.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = linkedTransaction?.let { "${it.description} • ${CurrencyFormatter.format(it.amountCents)}" }
                        ?: "Sem movimentação vinculada",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (linkedTransaction != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LinkAttachmentDialog(
    titleLabel: String,
    initialTitle: String,
    initialTransactionId: Long?,
    transactions: List<TransactionEntity>,
    onConfirm: (title: String, transactionId: Long?, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var note by remember { mutableStateOf("") }
    var selectedTxId by remember { mutableStateOf(initialTransactionId) }
    var expanded by remember { mutableStateOf(false) }

    val selectedTx = transactions.firstOrNull { it.id == selectedTxId }
    val selectedLabel = selectedTx?.let {
        "${it.description} (${CurrencyFormatter.format(it.amountCents)})"
    } ?: "Nenhuma (guardar só na galeria)"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleLabel) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título (ex.: Fatura Água)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("attachment_title_input"),
                )
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = selectedLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Associar a movimentação") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Nenhuma (sem vínculo)") },
                            onClick = {
                                selectedTxId = null
                                expanded = false
                            },
                        )
                        transactions.take(40).forEach { tx ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(tx.description, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${CurrencyFormatter.format(tx.amountCents)} • ${DateUtils.formatDate(tx.dateMillis)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                                onClick = {
                                    selectedTxId = tx.id
                                    expanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Observação (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, selectedTxId, note) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun AttachmentPreviewDialog(
    attachment: AttachmentEntity,
    linkedTransaction: TransactionEntity?,
    transactions: List<TransactionEntity>,
    onUpdateLink: (Long?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var fullBmp by remember(attachment.filePath) { mutableStateOf<Bitmap?>(null) }
    var showRelink by remember { mutableStateOf(false) }

    LaunchedEffect(attachment.filePath) {
        fullBmp = LocalImageStorage.decodeBitmap(attachment.filePath, maxDimensionPx = 1280)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = attachment.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                    Row {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fechar")
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = fullBmp
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = attachment.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = linkedTransaction?.let {
                            "Vinculada a: ${it.description} (${CurrencyFormatter.format(it.amountCents)})"
                        } ?: "Sem movimentação vinculada",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (linkedTransaction != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { showRelink = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (linkedTransaction == null) "Associar a movimentação" else "Alterar vínculo")
                    }
                }
            }
        }
    }

    if (showRelink) {
        LinkAttachmentDialog(
            titleLabel = "Associar comprovativo",
            initialTitle = attachment.title,
            initialTransactionId = attachment.transactionId,
            transactions = transactions,
            onConfirm = { _, newTxId, _ ->
                onUpdateLink(newTxId)
                showRelink = false
            },
            onDismiss = { showRelink = false },
        )
    }
}
