package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.GenTabType
import com.example.ui.QRMasterViewModel
import com.example.ui.theme.KimQrDisplayFont
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.BarcodeGenerator
import com.example.util.BarcodeValidationError
import com.example.util.QRExportHelper
import com.example.util.QRFormatUtils
import com.example.util.ReadabilityIssue
import com.example.util.ReadabilityReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class QrCategoryOption(val key: String, val labelRes: Int)

private val QR_CATEGORIES = listOf(
    QrCategoryOption("URL", R.string.cat_url),
    QrCategoryOption("TEXT", R.string.cat_text),
    QrCategoryOption("WIFI", R.string.cat_wifi),
    QrCategoryOption("VCARD", R.string.cat_contact),
    QrCategoryOption("CALENDAR", R.string.cat_calendar),
    QrCategoryOption("PHONE", R.string.cat_phone),
    QrCategoryOption("SMS", R.string.cat_sms),
    QrCategoryOption("EMAIL", R.string.cat_email),
    QrCategoryOption("LOCATION", R.string.cat_location),
    QrCategoryOption("WHATSAPP", R.string.cat_whatsapp),
    QrCategoryOption("TELEGRAM", R.string.cat_telegram),
    QrCategoryOption("INSTAGRAM", R.string.cat_instagram),
    QrCategoryOption("FACEBOOK", R.string.cat_facebook),
    QrCategoryOption("YOUTUBE", R.string.cat_youtube),
    QrCategoryOption("TIKTOK", R.string.cat_tiktok),
    QrCategoryOption("X", R.string.cat_x),
    QrCategoryOption("LINKEDIN", R.string.cat_linkedin)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GenerateTab(viewModel: QRMasterViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val tabType by viewModel.genTabType.collectAsState()
    val genContent by viewModel.genContent.collectAsState()
    val genType by viewModel.genType.collectAsState()
    val previewBitmap by viewModel.previewBitmap.collectAsState()
    val readabilityReport by viewModel.readabilityReport.collectAsState()

    val primaryHex by viewModel.primaryColorHex.collectAsState()
    val secondaryHex by viewModel.secondaryColorHex.collectAsState()
    val bgHex by viewModel.backgroundColorHex.collectAsState()
    val isGradient by viewModel.isGradient.collectAsState()
    val qrStyle by viewModel.qrStyle.collectAsState()
    val quietZone by viewModel.quietZoneModules.collectAsState()
    val frameText by viewModel.frameText.collectAsState()
    val exportSize by viewModel.qrExportQuality.collectAsState()

    val barcodeContent by viewModel.barcodeContent.collectAsState()
    val barcodeType by viewModel.barcodeType.collectAsState()
    val barcodePrimaryHex by viewModel.barcodePrimaryColorHex.collectAsState()
    val barcodeBgHex by viewModel.barcodeBgColorHex.collectAsState()
    val barcodeShowText by viewModel.barcodeShowText.collectAsState()
    val barcodeBitmap by viewModel.barcodePreviewBitmap.collectAsState()
    val pendingDuplicate by viewModel.pendingDuplicateSave.collectAsState()

    var showSaveDialog by remember { mutableStateOf(false) }
    var saveTitle by remember { mutableStateOf("") }
    var saveNote by remember { mutableStateOf("") }

    val svgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/svg+xml")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    val svg = QRExportHelper.generateSvg(
                        content = genContent,
                        sizePx = exportSize,
                        primaryColorHex = primaryHex,
                        secondaryColorHex = secondaryHex,
                        backgroundColorHex = bgHex,
                        isGradient = isGradient,
                        qrStyle = qrStyle,
                        quietZoneModules = quietZone,
                        frameText = frameText
                    )
                    QRExportHelper.writeSvgToUri(context, uri, svg)
                }
                Toast.makeText(
                    context,
                    if (ok) R.string.toast_svg_saved else R.string.toast_pdf_doc_error,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    suspend fun getExportBitmap(): Bitmap? {
        return if (tabType == GenTabType.QR_CODE) {
            viewModel.renderHighResForExport()
        } else {
            withContext(Dispatchers.Default) {
                BarcodeGenerator.generate(
                    content = barcodeContent,
                    type = barcodeType,
                    width = 1200,
                    height = 560,
                    primaryHex = barcodePrimaryHex,
                    backgroundHex = barcodeBgHex,
                    showText = barcodeShowText
                )
            }
        }
    }

    val activeContent = if (tabType == GenTabType.QR_CODE) genContent else barcodeContent
    val activeBitmap = if (tabType == GenTabType.QR_CODE) previewBitmap else barcodeBitmap

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = maxWidth >= 720.dp

        val previewAndExports: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PreviewStageCard(
                    bitmap = activeBitmap,
                    isQr = tabType == GenTabType.QR_CODE,
                    readabilityReport = readabilityReport
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (activeContent.isBlank()) {
                                Toast.makeText(context, R.string.toast_input_required, Toast.LENGTH_SHORT).show()
                            } else {
                                saveTitle = if (tabType == GenTabType.QR_CODE) genType else barcodeType.displayName
                                saveNote = ""
                                showSaveDialog = true
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("btn_save_library")
                    ) {
                        Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_save_history), maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                val bmp = getExportBitmap()
                                if (bmp != null) {
                                    QRExportHelper.shareBitmap(
                                        context = context,
                                        bitmap = bmp,
                                        chooserTitle = context.getString(R.string.btn_share_image),
                                        captionText = activeContent
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("btn_share_image")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_share_image), maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val bmp = getExportBitmap()
                                if (bmp == null) {
                                    Toast.makeText(context, R.string.toast_input_required, Toast.LENGTH_SHORT).show()
                                } else {
                                    val ok = withContext(Dispatchers.IO) {
                                        QRExportHelper.savePngToGallery(context, bmp)
                                    }
                                    Toast.makeText(
                                        context,
                                        if (ok) R.string.toast_image_saved else R.string.toast_pdf_doc_error,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_save_png")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_save_png))
                    }

                    if (tabType == GenTabType.QR_CODE) {
                        OutlinedButton(
                            onClick = {
                                if (genContent.isBlank()) {
                                    Toast.makeText(context, R.string.toast_input_required, Toast.LENGTH_SHORT).show()
                                } else {
                                    svgLauncher.launch("KimQR_${System.currentTimeMillis()}.svg")
                                }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_export_svg")
                        ) {
                            Text(stringResource(R.string.btn_export_svg))
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val bmp = getExportBitmap()
                                if (bmp == null) {
                                    Toast.makeText(context, R.string.toast_input_required, Toast.LENGTH_SHORT).show()
                                } else {
                                    val ok = withContext(Dispatchers.IO) {
                                        QRExportHelper.saveFormattedPdfToDownloads(
                                            context = context,
                                            bitmap = bmp,
                                            title = if (tabType == GenTabType.QR_CODE) genType else barcodeType.displayName,
                                            subtitle = activeContent
                                        )
                                    }
                                    Toast.makeText(
                                        context,
                                        if (ok) R.string.toast_pdf_saved else R.string.toast_pdf_doc_error,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_export_pdf")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_export_pdf))
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val bmp = getExportBitmap()
                                if (bmp != null) {
                                    QRExportHelper.printBitmap(
                                        context = context,
                                        bitmap = bmp,
                                        jobName = "KimQR_${System.currentTimeMillis()}",
                                        title = frameText.ifBlank { activeContent.take(40) }
                                    )
                                } else {
                                    Toast.makeText(context, R.string.toast_input_required, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_print_code")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_print_code))
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val bmp = getExportBitmap()
                                if (bmp != null && QRExportHelper.copyBitmapToClipboard(context, bmp)) {
                                    Toast.makeText(context, R.string.toast_image_copied, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_copy_image")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_copy_image))
                    }
                }
            }
        }

        val formAndStudio: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (tabType == GenTabType.QR_CODE) {
                    QrCategoryFormCard(
                        selectedCategory = genType,
                        currentContent = genContent,
                        onUpdate = { content, category -> viewModel.updateGenContent(content, category) }
                    )
                    QrCustomizationSection(viewModel = viewModel)
                } else {
                    BarcodeCreatorCard(
                        content = barcodeContent,
                        selectedType = barcodeType,
                        primaryHex = barcodePrimaryHex,
                        bgHex = barcodeBgHex,
                        showText = barcodeShowText,
                        onContentChange = { viewModel.updateBarcodeContent(it) },
                        onTypeChange = { viewModel.updateBarcodeType(it) },
                        onDesignChange = { p, b, st -> viewModel.updateBarcodeDesign(p, b, st) }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (tabType == GenTabType.QR_CODE) R.string.gen_header_qr else R.string.gen_header_barcode
                    ),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = KimQrDisplayFont,
                        fontWeight = FontWeight.Bold
                    )
                )

                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = tabType == GenTabType.QR_CODE,
                        onClick = { viewModel.setGenTabType(GenTabType.QR_CODE) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("seg_qr_studio")
                    ) {
                        Text(stringResource(R.string.gen_tab_qr_custom))
                    }
                    SegmentedButton(
                        selected = tabType == GenTabType.BARCODE,
                        onClick = { viewModel.setGenTabType(GenTabType.BARCODE) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("seg_barcode_studio")
                    ) {
                        Text(stringResource(R.string.gen_tab_barcode))
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        formAndStudio()
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        previewAndExports()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    previewAndExports()
                    formAndStudio()
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.dialog_save_history_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.dialog_save_history_desc),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = saveTitle,
                        onValueChange = { saveTitle = it },
                        label = { Text(stringResource(R.string.dialog_save_history_placeholder)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = saveNote,
                        onValueChange = { saveNote = it },
                        label = { Text(stringResource(R.string.dialog_save_note_placeholder)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (tabType == GenTabType.QR_CODE) {
                        viewModel.requestSaveCurrentGeneratedCode(saveTitle, saveNote)
                    } else {
                        viewModel.requestSaveCurrentGeneratedBarcode(saveTitle, saveNote)
                    }
                    showSaveDialog = false
                    Toast.makeText(context, R.string.toast_saved_library, Toast.LENGTH_SHORT).show()
                }) {
                    Text(stringResource(R.string.btn_save_download))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    if (pendingDuplicate != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissDuplicateDialog() },
            title = { Text(stringResource(R.string.duplicate_title)) },
            text = {
                Text(stringResource(R.string.duplicate_desc, pendingDuplicate!!.existing.title))
            },
            confirmButton = {
                Button(onClick = { viewModel.resolveDuplicateUpdateExisting() }) {
                    Text(stringResource(R.string.duplicate_btn_update))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.resolveDuplicateSaveNewCopy() }) {
                    Text(stringResource(R.string.duplicate_btn_new))
                }
            }
        )
    }
}

@Composable
private fun PreviewStageCard(
    bitmap: Bitmap?,
    isQr: Boolean,
    readabilityReport: ReadabilityReport?
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (bitmap != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(4.dp)
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = stringResource(
                            if (isQr) R.string.gen_header_qr else R.string.gen_header_barcode
                        ),
                        modifier = Modifier
                            .padding(12.dp)
                            .size(if (isQr) 216.dp else 256.dp, if (isQr) 216.dp else 138.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.preview_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isQr && readabilityReport != null) {
                val color = if (readabilityReport.isScannable) SuccessGreen else WarningAmber
                val icon = if (readabilityReport.isScannable) Icons.Default.CheckCircle else Icons.Default.Warning
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = color.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (readabilityReport.isScannable) R.string.readability_ok else R.string.readability_warn,
                                    readabilityReport.contrastRatio
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = color,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        readabilityReport.issues.forEach { issue ->
                            val issueRes = when (issue) {
                                ReadabilityIssue.LOW_CONTRAST,
                                ReadabilityIssue.DARK_ON_DARK_OR_LIGHT_ON_LIGHT -> R.string.readability_issue_contrast
                                ReadabilityIssue.LOGO_TOO_LARGE -> R.string.readability_issue_logo
                                ReadabilityIssue.SMALL_QUIET_ZONE -> R.string.readability_issue_margin
                                ReadabilityIssue.DECODE_SELF_CHECK_FAILED -> R.string.readability_issue_decode
                            }
                            Text(
                                text = "• ${stringResource(issueRes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QrCategoryFormCard(
    selectedCategory: String,
    currentContent: String,
    onUpdate: (String, String) -> Unit
) {
    var activeCat by remember(selectedCategory) { mutableStateOf(selectedCategory) }
    var simpleField by remember { mutableStateOf(currentContent) }

    // Structured fields
    var wifiSsid by remember { mutableStateOf("") }
    var wifiPass by remember { mutableStateOf("") }
    var wifiSec by remember { mutableStateOf("WPA") }
    var wifiHidden by remember { mutableStateOf(false) }

    var vName by remember { mutableStateOf("") }
    var vPhone by remember { mutableStateOf("") }
    var vEmail by remember { mutableStateOf("") }
    var vOrg by remember { mutableStateOf("") }
    var vTitle by remember { mutableStateOf("") }
    var vUrl by remember { mutableStateOf("") }

    var smsPhone by remember { mutableStateOf("") }
    var smsBody by remember { mutableStateOf("") }

    var emailAddr by remember { mutableStateOf("") }
    var emailSubject by remember { mutableStateOf("") }
    var emailBody by remember { mutableStateOf("") }

    var lat by remember { mutableStateOf("") }
    var lon by remember { mutableStateOf("") }

    var evTitle by remember { mutableStateOf("") }
    var evStart by remember { mutableStateOf("2026-01-15 10:00") }
    var evEnd by remember { mutableStateOf("2026-01-15 11:00") }
    var evLoc by remember { mutableStateOf("") }
    var evDesc by remember { mutableStateOf("") }

    var waPhone by remember { mutableStateOf("") }
    var waMessage by remember { mutableStateOf("") }
    var socialHandle by remember { mutableStateOf("") }

    LaunchedEffect(currentContent, selectedCategory) {
        if (selectedCategory == "URL" || selectedCategory == "TEXT") {
            simpleField = currentContent
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QR_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = activeCat == cat.key,
                        onClick = { activeCat = cat.key },
                        label = { Text(stringResource(cat.labelRes)) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("cat_${cat.key.lowercase()}")
                    )
                }
            }

            when (activeCat) {
                "URL", "TEXT" -> {
                    OutlinedTextField(
                        value = simpleField,
                        onValueChange = {
                            simpleField = it
                            onUpdate(it, activeCat)
                        },
                        label = {
                            Text(
                                stringResource(
                                    if (activeCat == "URL") R.string.input_url else R.string.input_text
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("qr_input_simple")
                    )
                }

                "WIFI" -> {
                    fun pushWifi() {
                        if (wifiSsid.isNotBlank()) {
                            onUpdate(QRFormatUtils.formatWiFi(wifiSsid, wifiPass, wifiSec, wifiHidden), "WIFI")
                        }
                    }
                    OutlinedTextField(
                        value = wifiSsid,
                        onValueChange = { wifiSsid = it; pushWifi() },
                        label = { Text(stringResource(R.string.input_wifi_ssid)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("WPA", "WEP", "nopass").forEach { sec ->
                            FilterChip(
                                selected = wifiSec == sec,
                                onClick = { wifiSec = sec; pushWifi() },
                                label = { Text(if (sec == "nopass") "Open" else sec) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    if (wifiSec != "nopass") {
                        OutlinedTextField(
                            value = wifiPass,
                            onValueChange = { wifiPass = it; pushWifi() },
                            label = { Text(stringResource(R.string.input_wifi_pass)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.wifi_hidden_toggle), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = wifiHidden, onCheckedChange = { wifiHidden = it; pushWifi() })
                    }
                }

                "VCARD" -> {
                    fun pushVCard() {
                        if (vName.isNotBlank()) {
                            onUpdate(QRFormatUtils.formatvCard(vName, vPhone, vEmail, vOrg, vTitle, vUrl), "VCARD")
                        }
                    }
                    OutlinedTextField(value = vName, onValueChange = { vName = it; pushVCard() }, label = { Text(stringResource(R.string.input_vcard_name)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vPhone, onValueChange = { vPhone = it; pushVCard() }, label = { Text(stringResource(R.string.input_vcard_phone)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vEmail, onValueChange = { vEmail = it; pushVCard() }, label = { Text(stringResource(R.string.input_vcard_email)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vOrg, onValueChange = { vOrg = it; pushVCard() }, label = { Text(stringResource(R.string.input_vcard_org)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vTitle, onValueChange = { vTitle = it; pushVCard() }, label = { Text(stringResource(R.string.input_vcard_title)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vUrl, onValueChange = { vUrl = it; pushVCard() }, label = { Text(stringResource(R.string.input_vcard_url)) }, modifier = Modifier.fillMaxWidth())
                }

                "CALENDAR" -> {
                    fun pushEvent() {
                        if (evTitle.isNotBlank()) {
                            onUpdate(QRFormatUtils.formatCalendarEvent(evTitle, evStart, evEnd, evLoc, evDesc), "CALENDAR")
                        }
                    }
                    OutlinedTextField(value = evTitle, onValueChange = { evTitle = it; pushEvent() }, label = { Text(stringResource(R.string.input_event_title)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = evStart, onValueChange = { evStart = it; pushEvent() }, label = { Text(stringResource(R.string.input_event_start)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = evEnd, onValueChange = { evEnd = it; pushEvent() }, label = { Text(stringResource(R.string.input_event_end)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = evLoc, onValueChange = { evLoc = it; pushEvent() }, label = { Text(stringResource(R.string.input_event_location)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = evDesc, onValueChange = { evDesc = it; pushEvent() }, label = { Text(stringResource(R.string.input_event_desc)) }, modifier = Modifier.fillMaxWidth())
                }

                "PHONE" -> {
                    OutlinedTextField(
                        value = simpleField,
                        onValueChange = {
                            simpleField = it
                            if (it.isNotBlank()) onUpdate(QRFormatUtils.formatPhone(it), "PHONE")
                        },
                        label = { Text(stringResource(R.string.input_phone)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                "SMS" -> {
                    fun pushSms() {
                        if (smsPhone.isNotBlank()) onUpdate(QRFormatUtils.formatSMS(smsPhone, smsBody), "SMS")
                    }
                    OutlinedTextField(value = smsPhone, onValueChange = { smsPhone = it; pushSms() }, label = { Text(stringResource(R.string.input_sms_phone)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = smsBody, onValueChange = { smsBody = it; pushSms() }, label = { Text(stringResource(R.string.input_sms_body)) }, modifier = Modifier.fillMaxWidth())
                }

                "EMAIL" -> {
                    fun pushEmail() {
                        if (emailAddr.isNotBlank()) onUpdate(QRFormatUtils.formatEmail(emailAddr, emailSubject, emailBody), "EMAIL")
                    }
                    OutlinedTextField(value = emailAddr, onValueChange = { emailAddr = it; pushEmail() }, label = { Text(stringResource(R.string.input_email_addr)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = emailSubject, onValueChange = { emailSubject = it; pushEmail() }, label = { Text(stringResource(R.string.input_email_subject)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = emailBody, onValueChange = { emailBody = it; pushEmail() }, label = { Text(stringResource(R.string.input_email_body)) }, modifier = Modifier.fillMaxWidth())
                }

                "LOCATION" -> {
                    fun pushGeo() {
                        if (lat.isNotBlank() && lon.isNotBlank()) onUpdate(QRFormatUtils.formatLocation(lat, lon), "LOCATION")
                    }
                    OutlinedTextField(value = lat, onValueChange = { lat = it; pushGeo() }, label = { Text(stringResource(R.string.input_loc_lat)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = lon, onValueChange = { lon = it; pushGeo() }, label = { Text(stringResource(R.string.input_loc_lon)) }, modifier = Modifier.fillMaxWidth())
                }

                "WHATSAPP" -> {
                    fun pushWa() {
                        val url = QRFormatUtils.formatWhatsApp(waPhone, waMessage)
                        if (url.isNotBlank()) onUpdate(url, "URL")
                    }
                    OutlinedTextField(value = waPhone, onValueChange = { waPhone = it; pushWa() }, label = { Text(stringResource(R.string.input_wa_phone)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = waMessage, onValueChange = { waMessage = it; pushWa() }, label = { Text(stringResource(R.string.input_wa_message)) }, modifier = Modifier.fillMaxWidth())
                }

                else -> {
                    val isValid = socialHandle.isBlank() || QRFormatUtils.validateSocialInput(activeCat, socialHandle)
                    OutlinedTextField(
                        value = socialHandle,
                        onValueChange = {
                            socialHandle = it
                            if (QRFormatUtils.validateSocialInput(activeCat, it)) {
                                onUpdate(QRFormatUtils.formatSocialLink(activeCat, it), "URL")
                            }
                        },
                        isError = !isValid,
                        label = { Text(stringResource(R.string.input_social_handle)) },
                        supportingText = if (!isValid) {
                            { Text(stringResource(R.string.validation_invalid_fields)) }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun BarcodeCreatorCard(
    content: String,
    selectedType: BarcodeGenerator.BarcodeType,
    primaryHex: String,
    bgHex: String,
    showText: Boolean,
    onContentChange: (String) -> Unit,
    onTypeChange: (BarcodeGenerator.BarcodeType) -> Unit,
    onDesignChange: (String, String, Boolean) -> Unit
) {
    val validationErr = BarcodeGenerator.validateInputCode(content, selectedType)
    val errMsgRes = when (validationErr) {
        BarcodeValidationError.EMPTY -> R.string.err_barcode_empty
        BarcodeValidationError.NON_ASCII -> R.string.err_barcode_ascii
        BarcodeValidationError.INVALID_CODE_39 -> R.string.err_barcode_code39
        BarcodeValidationError.INVALID_EAN_13_LENGTH -> R.string.err_barcode_ean13
        BarcodeValidationError.INVALID_EAN_8_LENGTH -> R.string.err_barcode_ean8
        BarcodeValidationError.INVALID_UPC_A_LENGTH -> R.string.err_barcode_upca
        BarcodeValidationError.INVALID_UPC_E_LENGTH -> R.string.err_barcode_upce
        BarcodeValidationError.DIGITS_ONLY_REQUIRED -> R.string.err_barcode_digits
        BarcodeValidationError.ITF_EVEN_DIGITS -> R.string.err_barcode_itf
        BarcodeValidationError.INVALID_CODABAR -> R.string.err_barcode_codabar
        BarcodeValidationError.INVALID_ISBN -> R.string.err_barcode_isbn
        null -> null
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.barcode_format_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BarcodeGenerator.BarcodeType.entries.forEach { bType ->
                    FilterChip(
                        selected = selectedType == bType,
                        onClick = { onTypeChange(bType) },
                        label = { Text(bType.displayName) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = onContentChange,
                label = { Text(stringResource(R.string.barcode_content_label)) },
                placeholder = { Text(stringResource(R.string.input_barcode_content_hint)) },
                isError = errMsgRes != null,
                supportingText = {
                    if (errMsgRes != null) {
                        Text(stringResource(errMsgRes))
                    } else {
                        Text(stringResource(R.string.hint_barcode_ready), color = SuccessGreen)
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("barcode_input_field")
            )

            ColorSwatchStrip(
                label = stringResource(R.string.barcode_color_lines),
                swatches = listOf("#0F172A", "#1E3A8A", "#065F46", "#7C2D12", "#000000"),
                selectedHex = primaryHex,
                onSelect = { onDesignChange(it, bgHex, showText) }
            )

            ColorSwatchStrip(
                label = stringResource(R.string.barcode_color_bg),
                swatches = listOf("#FFFFFF", "#F8FAFC", "#FFFBEB", "#F0F9FF"),
                selectedHex = bgHex,
                onSelect = { onDesignChange(primaryHex, it, showText) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.barcode_show_readable_text), style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = showText,
                    onCheckedChange = { onDesignChange(primaryHex, bgHex, it) }
                )
            }
        }
    }
}
