package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.QRMasterViewModel
import com.example.util.QRGenerator
import kotlin.math.roundToInt

private val FG_COLOR_SWATCHES = listOf(
    "#121416", "#0A6B4F", "#0D9488", "#1D4ED8",
    "#B45309", "#9A3412", "#6D28D9", "#BE123C", "#E2E8F0"
)

private val BG_COLOR_SWATCHES = listOf(
    "#FFFFFF", "#F6F4EE", "#F0FDF4", "#FFFBEB",
    "#F0F9FF", "#FAF5FF", "#121416", "#1E2326"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrCustomizationSection(viewModel: QRMasterViewModel) {
    val primaryHex by viewModel.primaryColorHex.collectAsState()
    val secondaryHex by viewModel.secondaryColorHex.collectAsState()
    val bgHex by viewModel.backgroundColorHex.collectAsState()
    val isGradient by viewModel.isGradient.collectAsState()
    val qrStyle by viewModel.qrStyle.collectAsState()
    val eyeStyle by viewModel.eyeStyle.collectAsState()
    val logoType by viewModel.logoType.collectAsState()
    val logoScale by viewModel.logoScale.collectAsState()
    val quietZone by viewModel.quietZoneModules.collectAsState()
    val frameText by viewModel.frameText.collectAsState()
    val exportQuality by viewModel.qrExportQuality.collectAsState()
    val savedTemplates by viewModel.savedTemplates.collectAsState()

    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var newTemplateName by remember { mutableStateOf("") }

    val customLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomLogoFromUri(uri)
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Ready Templates Gallery Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.custom_templates_label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = { showSaveTemplateDialog = true },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_save_custom_template")
                ) {
                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_save_template))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QRGenerator.BUILT_IN_TEMPLATES.forEach { tpl ->
                    val labelRes = when (tpl.id) {
                        "minimal" -> R.string.tpl_minimal
                        "dark" -> R.string.tpl_dark
                        "colorful" -> R.string.tpl_colorful
                        "business" -> R.string.tpl_business
                        "restaurant" -> R.string.tpl_restaurant
                        "wifi" -> R.string.tpl_wifi
                        else -> R.string.tpl_event
                    }
                    val isActive = primaryHex.equals(tpl.primaryColorHex, true) &&
                        bgHex.equals(tpl.backgroundColorHex, true) &&
                        qrStyle == tpl.qrStyle

                    TemplatePreviewTile(
                        label = stringResource(labelRes),
                        primaryHex = tpl.primaryColorHex,
                        secondaryHex = tpl.secondaryColorHex,
                        bgHex = tpl.backgroundColorHex,
                        hasBanner = tpl.defaultFrameText.isNotEmpty(),
                        isSelected = isActive,
                        onClick = { viewModel.applyBuiltInTemplate(tpl) },
                        testTag = "tpl_${tpl.id}"
                    )
                }
            }

            if (savedTemplates.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.custom_my_templates_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    savedTemplates.forEach { saved ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.applySavedTemplate(saved) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(parseSafeColor(saved.primaryColorHex)))
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(saved.name, style = MaterialTheme.typography.labelLarge)
                                IconButton(onClick = { viewModel.deleteSavedTemplate(saved) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.btn_delete),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Visual Module Shape Tiles
            Text(
                text = stringResource(R.string.custom_style_dots),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    QRGenerator.QrStyle.SQUARE to R.string.custom_style_sq,
                    QRGenerator.QrStyle.DOTS to R.string.custom_style_dt,
                    QRGenerator.QrStyle.ROUNDED to R.string.custom_style_rd,
                    QRGenerator.QrStyle.DIAMOND to R.string.custom_style_dm
                ).forEach { (style, labelRes) ->
                    ModuleStyleTile(
                        modifier = Modifier.weight(1f),
                        style = style,
                        label = stringResource(labelRes),
                        selected = qrStyle == style,
                        onClick = { viewModel.updateDesign(style = style) }
                    )
                }
            }

            // Visual Corner Eye Style Tiles
            Text(
                text = stringResource(R.string.custom_eye_style_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    QRGenerator.EyeStyle.SQUARE to R.string.custom_eye_sq,
                    QRGenerator.EyeStyle.CIRCLE to R.string.custom_eye_ci,
                    QRGenerator.EyeStyle.ROUNDED to R.string.custom_eye_rd,
                    QRGenerator.EyeStyle.LEAF to R.string.custom_eye_lf
                ).forEach { (eye, labelRes) ->
                    EyeStyleTile(
                        modifier = Modifier.weight(1f),
                        eyeStyle = eye,
                        label = stringResource(labelRes),
                        selected = eyeStyle == eye,
                        onClick = { viewModel.updateDesign(eye = eye) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Palette & Gradient
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.custom_gradient_toggle),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Switch(
                    checked = isGradient,
                    onCheckedChange = { viewModel.updateDesign(gradient = it) },
                    modifier = Modifier.testTag("switch_qr_gradient")
                )
            }

            ColorSwatchStrip(
                label = stringResource(R.string.custom_primary_color),
                swatches = FG_COLOR_SWATCHES,
                selectedHex = primaryHex,
                onSelect = { viewModel.updateDesign(primaryHex = it) }
            )

            if (isGradient) {
                ColorSwatchStrip(
                    label = stringResource(R.string.custom_secondary_color),
                    swatches = FG_COLOR_SWATCHES,
                    selectedHex = secondaryHex,
                    onSelect = { viewModel.updateDesign(secondaryHex = it) }
                )
            }

            ColorSwatchStrip(
                label = stringResource(R.string.custom_bg_color),
                swatches = BG_COLOR_SWATCHES,
                selectedHex = bgHex,
                onSelect = { viewModel.updateDesign(backgroundHex = it) }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Center Logo Picker
            Text(
                text = stringResource(R.string.custom_logo_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = logoType == QRGenerator.LogoType.CUSTOM,
                    onClick = {
                        customLogoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(stringResource(R.string.logo_pick_custom)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )

                listOf(
                    QRGenerator.LogoType.NONE to R.string.logo_none,
                    QRGenerator.LogoType.WIFI to R.string.cat_wifi,
                    QRGenerator.LogoType.WHATSAPP to R.string.cat_whatsapp,
                    QRGenerator.LogoType.TELEGRAM to R.string.cat_telegram,
                    QRGenerator.LogoType.INSTAGRAM to R.string.cat_instagram,
                    QRGenerator.LogoType.FACEBOOK to R.string.cat_facebook,
                    QRGenerator.LogoType.YOUTUBE to R.string.cat_youtube
                ).forEach { (lt, labelRes) ->
                    FilterChip(
                        selected = logoType == lt,
                        onClick = { viewModel.updateDesign(logo = lt) },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            if (logoType != QRGenerator.LogoType.NONE) {
                Column {
                    Text(
                        text = stringResource(R.string.custom_logo_size, (logoScale * 100).roundToInt()),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = logoScale,
                        onValueChange = { viewModel.updateDesign(logoScale = it) },
                        valueRange = 0.14f..0.28f
                    )
                }
            }

            // Frame Caption Below QR
            OutlinedTextField(
                value = frameText,
                onValueChange = { if (it.length <= 28) viewModel.updateDesign(frameText = it) },
                label = { Text(stringResource(R.string.custom_frame_text_label)) },
                placeholder = { Text(stringResource(R.string.custom_frame_text_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Quiet Zone Margin Slider
            Column {
                Text(
                    text = stringResource(R.string.custom_quiet_zone, quietZone),
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = quietZone.toFloat(),
                    onValueChange = { viewModel.updateDesign(quietZone = it.roundToInt()) },
                    valueRange = 1f..6f,
                    steps = 4
                )
            }

            // Export Size Resolution
            Text(
                text = stringResource(R.string.custom_export_size),
                style = MaterialTheme.typography.labelLarge
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(512, 1024, 2048).forEach { sizePx ->
                    FilterChip(
                        selected = exportQuality == sizePx,
                        onClick = { viewModel.setQrExportQuality(sizePx) },
                        label = { Text("${sizePx}px") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
    }

    if (showSaveTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = { Text(stringResource(R.string.dialog_save_template_title)) },
            text = {
                OutlinedTextField(
                    value = newTemplateName,
                    onValueChange = { newTemplateName = it },
                    label = { Text(stringResource(R.string.dialog_save_template_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTemplateName.isNotBlank()) {
                            viewModel.saveCurrentAsTemplate(newTemplateName)
                            newTemplateName = ""
                            showSaveTemplateDialog = false
                        }
                    }
                ) {
                    Text(stringResource(R.string.btn_save_download))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun TemplatePreviewTile(
    label: String,
    primaryHex: String,
    secondaryHex: String,
    bgHex: String,
    hasBanner: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val primColor = Color(parseSafeColor(primaryHex))
    val secColor = Color(parseSafeColor(secondaryHex))
    val bgColor = Color(parseSafeColor(bgHex))

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(36.dp)) {
                    val brush = Brush.linearGradient(listOf(primColor, secColor))
                    val s = size.width / 3f
                    drawRoundRect(brush, Offset(0f, 0f), Size(s * 0.85f, s * 0.85f), CornerRadius(3f))
                    drawRoundRect(brush, Offset(s * 2.15f, 0f), Size(s * 0.85f, s * 0.85f), CornerRadius(3f))
                    drawRoundRect(brush, Offset(0f, s * 1.3f), Size(s * 0.85f, s * 0.85f), CornerRadius(3f))
                    drawCircle(brush, radius = s * 0.3f, center = Offset(s * 1.5f, s * 0.55f))
                    drawCircle(brush, radius = s * 0.3f, center = Offset(s * 1.5f, s * 1.55f))
                    drawCircle(brush, radius = s * 0.3f, center = Offset(s * 2.55f, s * 1.65f))
                    if (hasBanner) {
                        drawRoundRect(
                            color = primColor,
                            topLeft = Offset(0f, size.height * 0.80f),
                            size = Size(size.width, size.height * 0.2f),
                            cornerRadius = CornerRadius(4f)
                        )
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ModuleStyleTile(
    modifier: Modifier,
    style: QRGenerator.QrStyle,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(modifier = Modifier.size(26.dp)) {
                val cell = size.width / 2f
                val gap = 2.dp.toPx()
                val dim = cell - gap
                listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1).forEach { (c, r) ->
                    val x = c * cell + gap / 2f
                    val y = r * cell + gap / 2f
                    when (style) {
                        QRGenerator.QrStyle.SQUARE -> drawRect(tint, Offset(x, y), Size(dim, dim))
                        QRGenerator.QrStyle.DOTS -> drawCircle(tint, radius = dim / 2f, center = Offset(x + dim / 2f, y + dim / 2f))
                        QRGenerator.QrStyle.ROUNDED -> drawRoundRect(tint, Offset(x, y), Size(dim, dim), CornerRadius(3.dp.toPx()))
                        QRGenerator.QrStyle.DIAMOND -> {
                            val cx = x + dim / 2f
                            val cy = y + dim / 2f
                            val rad = dim / 2f
                            drawPath(Path().apply {
                                moveTo(cx, cy - rad); lineTo(cx + rad, cy); lineTo(cx, cy + rad); lineTo(cx - rad, cy); close()
                            }, tint)
                        }
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EyeStyleTile(
    modifier: Modifier,
    eyeStyle: QRGenerator.EyeStyle,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(modifier = Modifier.size(26.dp)) {
                val stroke = 3.dp.toPx()
                val pad = stroke / 2f
                val inner = size.width * 0.36f
                val innerOffset = (size.width - inner) / 2f
                when (eyeStyle) {
                    QRGenerator.EyeStyle.SQUARE -> {
                        drawRect(tint, Offset(pad, pad), Size(size.width - stroke, size.height - stroke), style = Stroke(stroke))
                        drawRect(tint, Offset(innerOffset, innerOffset), Size(inner, inner))
                    }
                    QRGenerator.EyeStyle.CIRCLE -> {
                        drawCircle(tint, radius = (size.width - stroke) / 2f, style = Stroke(stroke))
                        drawCircle(tint, radius = inner / 2f)
                    }
                    QRGenerator.EyeStyle.ROUNDED -> {
                        drawRoundRect(tint, Offset(pad, pad), Size(size.width - stroke, size.height - stroke), CornerRadius(6.dp.toPx()), style = Stroke(stroke))
                        drawRoundRect(tint, Offset(innerOffset, innerOffset), Size(inner, inner), CornerRadius(3.dp.toPx()))
                    }
                    QRGenerator.EyeStyle.LEAF -> {
                        val r = 9.dp.toPx()
                        val path = Path().apply {
                            addRoundRect(
                                androidx.compose.ui.geometry.RoundRect(
                                    pad, pad, size.width - pad, size.height - pad,
                                    topLeftCornerRadius = CornerRadius(r),
                                    topRightCornerRadius = CornerRadius(1.dp.toPx()),
                                    bottomRightCornerRadius = CornerRadius(r),
                                    bottomLeftCornerRadius = CornerRadius(1.dp.toPx())
                                )
                            )
                        }
                        drawPath(path, tint, style = Stroke(stroke))
                        drawCircle(tint, radius = inner / 2f)
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ColorSwatchStrip(
    label: String,
    swatches: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            swatches.forEach { hex ->
                val colorInt = parseSafeColor(hex)
                val selected = hex.equals(selectedHex, ignoreCase = true)
                val isLight = hex.uppercase() in setOf("#FFFFFF", "#F6F4EE", "#F0FDF4", "#FFFBEB", "#F0F9FF", "#FAF5FF", "#E2E8F0")
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelect(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(colorInt))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (isLight) Color(0xFF121416) else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseSafeColor(hex: String): Int {
    return try {
        AndroidColor.parseColor(hex)
    } catch (_: Exception) {
        AndroidColor.BLACK
    }
}
