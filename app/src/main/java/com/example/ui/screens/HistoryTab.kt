package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.database.QRCodeEntity
import com.example.ui.GenTabType
import com.example.ui.HistorySortOrder
import com.example.ui.QRMasterViewModel
import com.example.ui.theme.BadgeBlue
import com.example.ui.theme.BadgeCyan
import com.example.ui.theme.BadgeOrange
import com.example.ui.theme.BadgeRose
import com.example.ui.theme.BadgeViolet
import com.example.ui.theme.KimQrDisplayFont
import com.example.util.BarcodeGenerator
import com.example.util.QRExportHelper
import com.example.util.QRGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryTab(
    viewModel: QRMasterViewModel,
    onNavigateToGenerate: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val historyList by viewModel.historyQRCodes.collectAsState()
    val stats by viewModel.historyStats.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filterType by viewModel.filterType.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val selectedIds by viewModel.selectedHistoryIds.collectAsState()

    var multiSelectMode by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showBackupMenu by remember { mutableStateOf(false) }
    var previewItem by remember { mutableStateOf<QRCodeEntity?>(null) }
    var editItem by remember { mutableStateOf<QRCodeEntity?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<QRCodeEntity?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val json = viewModel.buildJsonBackup()
                        context.contentResolver.openOutputStream(uri)?.use {
                            it.write(json.toByteArray(Charsets.UTF_8))
                        } != null
                    } catch (_: Exception) {
                        false
                    }
                }
                Toast.makeText(
                    context,
                    if (ok) R.string.toast_backup_exported else R.string.toast_backup_error,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) {
                    try {
                        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: return@withContext null
                        viewModel.importJsonBackup(raw)
                    } catch (_: Exception) {
                        null
                    }
                }
                if (imported != null) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.toast_backup_imported, imported.first, imported.second),
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(context, R.string.toast_backup_error, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val csv = viewModel.buildCsvExport(selectedOnly = multiSelectMode && selectedIds.isNotEmpty())
                        context.contentResolver.openOutputStream(uri)?.use {
                            it.write(csv.toByteArray(Charsets.UTF_8))
                        } != null
                    } catch (_: Exception) {
                        false
                    }
                }
                Toast.makeText(
                    context,
                    if (ok) R.string.toast_csv_exported else R.string.toast_backup_error,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Clean Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.history_header_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = KimQrDisplayFont,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        multiSelectMode = !multiSelectMode
                        if (!multiSelectMode) viewModel.clearHistorySelection()
                    },
                    modifier = Modifier.testTag("history_multiselect_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checklist,
                        contentDescription = stringResource(R.string.btn_select_all),
                        tint = if (multiSelectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.testTag("history_sort_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = stringResource(R.string.sort_newest)
                        )
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        listOf(
                            HistorySortOrder.NEWEST to R.string.sort_newest,
                            HistorySortOrder.OLDEST to R.string.sort_oldest,
                            HistorySortOrder.NAME to R.string.sort_name
                        ).forEach { (order, labelRes) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(labelRes),
                                        fontWeight = if (sortOrder == order) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    viewModel.setSortOrder(order)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { showBackupMenu = true },
                        modifier = Modifier.testTag("history_backup_menu_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.btn_backup_json)
                        )
                    }
                    DropdownMenu(expanded = showBackupMenu, onDismissRequest = { showBackupMenu = false }) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.FileUpload, contentDescription = null) },
                            text = { Text(stringResource(R.string.btn_backup_json)) },
                            onClick = {
                                showBackupMenu = false
                                exportJsonLauncher.launch("kimqr_backup_${System.currentTimeMillis()}.json")
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null) },
                            text = { Text(stringResource(R.string.btn_import_json)) },
                            onClick = {
                                showBackupMenu = false
                                importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            text = { Text(stringResource(R.string.btn_export_csv)) },
                            onClick = {
                                showBackupMenu = false
                                exportCsvLauncher.launch("kimqr_export_${System.currentTimeMillis()}.csv")
                            }
                        )
                        if (stats.total > 0) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                text = { Text(stringResource(R.string.desc_clear_all), color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showBackupMenu = false
                                    showClearAllConfirm = true
                                }
                            )
                        }
                    }
                }
            }
        }

        // Asymmetric Editorial Hero Stats Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stats.total.toString(),
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = KimQrDisplayFont),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = stringResource(R.string.stats_total),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroMiniStat(stats.scanned, stringResource(R.string.stats_scanned))
                        HeroMiniStat(stats.generated, stringResource(R.string.stats_generated))
                        HeroMiniStat(stats.favorites, stringResource(R.string.stats_favorites))
                    }
                }
            }
        }

        // Clean Pill Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.search(it) },
            placeholder = { Text(stringResource(R.string.search_history_placeholder)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.search("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_dismiss))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth().testTag("history_search_field")
        )

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to R.string.filter_all,
                "SCANNED" to R.string.filter_scanned,
                "GENERATED" to R.string.filter_generated,
                "FAVORITES" to R.string.filter_favorites
            ).forEach { (key, resId) ->
                FilterChip(
                    selected = filterType == key,
                    onClick = { viewModel.setFilter(key) },
                    shape = RoundedCornerShape(50),
                    label = { Text(stringResource(resId)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        if (multiSelectMode) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.multi_select_count, selectedIds.size),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        TextButton(onClick = { viewModel.selectAllVisibleHistory() }) {
                            Text(stringResource(R.string.btn_select_all))
                        }
                        if (selectedIds.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    viewModel.deleteSelectedHistory()
                                    multiSelectMode = false
                                }
                            ) {
                                Text(stringResource(R.string.btn_delete), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Empty State or Card Feed
        if (historyList.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(72.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.history_empty_state_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.history_empty_state_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(historyList, key = { it.id }) { item ->
                    val isSelected = item.id in selectedIds
                    HistoryItemCard(
                        item = item,
                        multiSelectMode = multiSelectMode,
                        isSelected = isSelected,
                        onClick = {
                            if (multiSelectMode) viewModel.toggleHistorySelection(item.id)
                            else previewItem = item
                        },
                        onTogglePin = { viewModel.updateQRCode(item.copy(isPinned = !item.isPinned)) },
                        onToggleFavorite = { viewModel.updateQRCode(item.copy(isFavorite = !item.isFavorite)) },
                        onEditInfo = { editItem = item },
                        onRequestDelete = { pendingDeleteItem = item }
                    )
                }
            }
        }
    }

    if (previewItem != null) {
        HistoryDetailDialog(
            item = previewItem!!,
            onCopy = {
                QRExportHelper.copyTextToClipboard(context, previewItem!!.title, previewItem!!.content)
                Toast.makeText(context, R.string.toast_code_copied_success, Toast.LENGTH_SHORT).show()
            },
            onShare = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, previewItem!!.content)
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, context.getString(R.string.share_text_chooser))
                )
            },
            onReuse = {
                val target = previewItem!!
                if (target.type == "BARCODE") {
                    val bType = try {
                        BarcodeGenerator.BarcodeType.valueOf(target.qrStyle)
                    } catch (_: Exception) {
                        BarcodeGenerator.BarcodeType.CODE_128
                    }
                    viewModel.setGenTabType(GenTabType.BARCODE)
                    viewModel.updateBarcodeType(bType)
                    viewModel.updateBarcodeContent(target.content)
                    viewModel.updateBarcodeDesign(
                        primaryHex = target.primaryColorHex,
                        bgHex = target.backgroundColorHex,
                        showText = target.eyeStyle != "HIDE_TEXT"
                    )
                } else {
                    viewModel.setGenTabType(GenTabType.QR_CODE)
                    viewModel.updateGenContent(target.content, target.type)
                    viewModel.updateDesign(
                        primaryHex = target.primaryColorHex,
                        secondaryHex = target.secondaryColorHex,
                        backgroundHex = target.backgroundColorHex,
                        gradient = target.isGradient,
                        style = try { QRGenerator.QrStyle.valueOf(target.qrStyle) } catch (_: Exception) { QRGenerator.QrStyle.SQUARE },
                        eye = try { QRGenerator.EyeStyle.valueOf(target.eyeStyle) } catch (_: Exception) { QRGenerator.EyeStyle.SQUARE },
                        logo = try { QRGenerator.LogoType.valueOf(target.logoType) } catch (_: Exception) { QRGenerator.LogoType.NONE },
                        logoScale = target.logoScale,
                        quietZone = target.quietZone,
                        frameText = target.frameText
                    )
                }
                previewItem = null
                Toast.makeText(context, R.string.toast_code_loaded_editor, Toast.LENGTH_SHORT).show()
                onNavigateToGenerate()
            },
            onDismiss = { previewItem = null }
        )
    }

    if (editItem != null) {
        val current = editItem!!
        var titleInput by remember(current.id) { mutableStateOf(current.title) }
        var noteInput by remember(current.id) { mutableStateOf(current.note) }
        var tagsInput by remember(current.id) { mutableStateOf(current.tags) }

        AlertDialog(
            onDismissRequest = { editItem = null },
            title = { Text(stringResource(R.string.edit_item_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text(stringResource(R.string.dialog_save_history_placeholder)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text(stringResource(R.string.dialog_save_note_placeholder)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text(stringResource(R.string.edit_tags_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateQRCode(
                        current.copy(
                            title = titleInput.ifBlank { current.title },
                            note = noteInput.trim(),
                            tags = tagsInput.trim()
                        )
                    )
                    editItem = null
                }) { Text(stringResource(R.string.btn_save_changes)) }
            },
            dismissButton = {
                TextButton(onClick = { editItem = null }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }

    if (pendingDeleteItem != null) {
        val target = pendingDeleteItem!!
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_desc, target.title)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.deleteQRCode(target)
                        pendingDeleteItem = null
                    }
                ) { Text(stringResource(R.string.btn_confirm_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text(stringResource(R.string.dialog_clear_all_confirm_title)) },
            text = { Text(stringResource(R.string.dialog_clear_all_confirm_desc)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.clearAllHistory()
                        showClearAllConfirm = false
                        Toast.makeText(context, R.string.toast_history_clear_success, Toast.LENGTH_SHORT).show()
                    }
                ) { Text(stringResource(R.string.dialog_clear_all_confirm_btn)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }
}

@Composable
private fun HeroMiniStat(count: Int, label: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

private fun categoryBadgeMeta(type: String): Pair<ImageVector, Color> = when (type.uppercase(Locale.US)) {
    "URL" -> Icons.Rounded.Link to BadgeBlue
    "WIFI" -> Icons.Rounded.Wifi to BadgeCyan
    "VCARD" -> Icons.Rounded.Person to BadgeViolet
    "CALENDAR" -> Icons.Rounded.CalendarMonth to BadgeOrange
    "PHONE" -> Icons.Rounded.Phone to Color(0xFF059669)
    "SMS" -> Icons.Rounded.Sms to Color(0xFF0D9488)
    "EMAIL" -> Icons.Rounded.Email to BadgeRose
    "LOCATION" -> Icons.Rounded.LocationOn to Color(0xFFD97706)
    "BARCODE" -> Icons.Rounded.ViewWeek to Color(0xFF475569)
    else -> Icons.Rounded.TextFields to Color(0xFF0A6B4F)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryItemCard(
    item: QRCodeEntity,
    multiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditInfo: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val dateLabel = remember(item.timestamp) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    }
    val (catIcon, catTint) = remember(item.type) { categoryBadgeMeta(item.type) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (multiSelectMode) {
                    Checkbox(checked = isSelected, onCheckedChange = { onClick() })
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(catTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = catIcon,
                            contentDescription = null,
                            tint = catTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.desc_favorite_item),
                        tint = if (item.isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            if (item.note.isNotBlank()) {
                Text(
                    text = item.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = stringResource(
                                if (item.isScanned) R.string.scanned_automatically_footer
                                else R.string.generated_locally_footer
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    item.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(2).forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = if (item.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = stringResource(R.string.desc_pin_item),
                            tint = if (item.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onEditInfo) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.edit_item_action),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onRequestDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.desc_delete_item),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryDetailDialog(
    item: QRCodeEntity,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onReuse: () -> Unit,
    onDismiss: () -> Unit
) {
    val renderedBitmap: Bitmap? = remember(item.id, item.content, item.qrStyle, item.primaryColorHex) {
        if (item.type == "BARCODE") {
            val bType = try {
                BarcodeGenerator.BarcodeType.valueOf(item.qrStyle)
            } catch (_: Exception) {
                BarcodeGenerator.BarcodeType.CODE_128
            }
            BarcodeGenerator.generate(
                content = item.content,
                type = bType,
                width = 600,
                height = 280,
                primaryHex = item.primaryColorHex,
                backgroundHex = item.backgroundColorHex,
                showText = item.eyeStyle != "HIDE_TEXT"
            )
        } else {
            QRGenerator.generate(
                content = item.content,
                size = 420,
                primaryColorHex = item.primaryColorHex,
                secondaryColorHex = item.secondaryColorHex,
                backgroundColorHex = item.backgroundColorHex,
                isGradient = item.isGradient,
                qrStyle = try { QRGenerator.QrStyle.valueOf(item.qrStyle) } catch (_: Exception) { QRGenerator.QrStyle.SQUARE },
                eyeStyle = try { QRGenerator.EyeStyle.valueOf(item.eyeStyle) } catch (_: Exception) { QRGenerator.EyeStyle.SQUARE },
                logoType = try { QRGenerator.LogoType.valueOf(item.logoType) } catch (_: Exception) { QRGenerator.LogoType.NONE },
                logoScale = item.logoScale,
                quietZoneModules = item.quietZone,
                frameText = item.frameText
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (renderedBitmap != null) {
                    Image(
                        bitmap = renderedBitmap.asImageBitmap(),
                        contentDescription = item.title,
                        modifier = Modifier.size(180.dp)
                    )
                }
                Text(
                    text = item.content,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalButton(onClick = onCopy, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.copy_text_action))
                    }
                    FilledTonalButton(onClick = onShare, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.share_action))
                    }
                }
                Button(onClick = onReuse, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.reuse_action))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.history_preview_close))
            }
        }
    )
}
