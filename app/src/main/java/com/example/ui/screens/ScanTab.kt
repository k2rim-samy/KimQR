package com.example.ui.screens

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.QRMasterViewModel
import com.example.util.ImageDecodeOutcome
import com.example.util.QRReader
import com.example.util.ScanResultData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

@Composable
fun ScanTab(viewModel: QRMasterViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val scanResult by viewModel.scanResult.collectAsState()
    val batchEnabled by viewModel.batchScanEnabled.collectAsState()
    val batchItems by viewModel.batchScannedItems.collectAsState()
    val privacyMode by viewModel.privacyMode.collectAsState()
    val multiImageResults by viewModel.multiImageResults.collectAsState()
    val pendingGalleryTrigger by viewModel.pendingGalleryTrigger.collectAsState()
    val incomingSharedImageUri by viewModel.incomingSharedImageUri.collectAsState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var useFrontCamera by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var linearZoom by remember { mutableFloatStateOf(0f) }
    var cameraControlRef by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var tapFocusPoint by remember { mutableStateOf<Offset?>(null) }
    var isScanningImage by remember { mutableStateOf(false) }
    var imageErrorResId by remember { mutableStateOf<Int?>(null) }
    var showBatchDialog by remember { mutableStateOf(false) }

    val frameCounter = remember { AtomicLong(0L) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    fun analyzeImageUri(uri: Uri) {
        isScanningImage = true
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                QRReader.decodeMultipleFromUri(context, uri)
            }
            isScanningImage = false
            when (outcome) {
                is ImageDecodeOutcome.Success -> {
                    if (outcome.results.size == 1) {
                        viewModel.setScanResult(outcome.results.first())
                    } else {
                        viewModel.setMultiImageResults(outcome.results)
                    }
                }
                is ImageDecodeOutcome.NoCodeFound -> {
                    imageErrorResId = R.string.image_no_code_reason
                }
                is ImageDecodeOutcome.UnreadableFile -> {
                    imageErrorResId = R.string.image_unreadable_reason
                }
            }
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            analyzeImageUri(uri)
        }
    }

    LaunchedEffect(pendingGalleryTrigger) {
        if (pendingGalleryTrigger) {
            viewModel.consumeGalleryTrigger()
            galleryPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    LaunchedEffect(incomingSharedImageUri) {
        val uri = incomingSharedImageUri
        if (uri != null) {
            viewModel.setIncomingSharedImage(null)
            analyzeImageUri(uri)
        }
    }

    LaunchedEffect(tapFocusPoint) {
        if (tapFocusPoint != null) {
            delay(850L)
            tapFocusPoint = null
        }
    }

    LaunchedEffect(linearZoom, cameraControlRef) {
        cameraControlRef?.cameraControl?.setLinearZoom(linearZoom.coerceIn(0f, 1f))
    }

    LaunchedEffect(flashEnabled, cameraControlRef, hasFlashUnit) {
        if (hasFlashUnit) {
            cameraControlRef?.cameraControl?.enableTorch(flashEnabled)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPermission) {
            val cameraSelector = if (useFrontCamera) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }

            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        previewViewRef = this
                    }
                },
                update = { previewView ->
                    previewViewRef = previewView
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val imageAnalysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { analysis ->
                                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                        try {
                                            val shouldDecode = scanResult == null &&
                                                multiImageResults.isEmpty() &&
                                                !showBatchDialog
                                            if (shouldDecode) {
                                                val count = frameCounter.incrementAndGet()
                                                val decoded = QRReader.decodeImageProxy(imageProxy, count)
                                                if (decoded != null) {
                                                    previewView.post {
                                                        viewModel.onCameraCodeDetected(decoded)
                                                    }
                                                }
                                            }
                                        } finally {
                                            imageProxy.close()
                                        }
                                    }
                                }

                            cameraProvider.unbindAll()
                            val cam = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                cameraSelector,
                                preview,
                                imageAnalysis
                            )
                            cameraControlRef = cam
                            hasFlashUnit = cam.cameraInfo.hasFlashUnit()
                            if (!hasFlashUnit) flashEnabled = false
                            cam.cameraControl.setLinearZoom(linearZoom.coerceIn(0f, 1f))
                            if (hasFlashUnit) cam.cameraControl.enableTorch(flashEnabled)
                        } catch (_: Exception) {
                        }
                    }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(cameraControlRef, previewViewRef) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom != 1f) {
                                val next = (linearZoom + (zoom - 1f) * 0.6f).coerceIn(0f, 1f)
                                linearZoom = next
                            }
                        }
                    }
                    .pointerInput(cameraControlRef, previewViewRef) {
                        detectTapGestures { offset ->
                            tapFocusPoint = offset
                            val pv = previewViewRef ?: return@detectTapGestures
                            val cam = cameraControlRef ?: return@detectTapGestures
                            try {
                                val factory = pv.meteringPointFactory
                                val point = factory.createPoint(offset.x, offset.y)
                                val action = FocusMeteringAction.Builder(point).build()
                                cam.cameraControl.startFocusAndMetering(action)
                            } catch (_: Exception) {
                            }
                        }
                    }
            )

            OpticalScannerOverlay(
                scanResult = scanResult,
                tapFocusPoint = tapFocusPoint
            )
        } else {
            CameraPermissionPrompt(
                onGrantClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
            )
        }

        // Top HUD Controls: Batch Mode, Batch Counter, Privacy Badge
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (batchEnabled) MaterialTheme.colorScheme.primary
                    else Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { viewModel.toggleBatchScan(!batchEnabled) }
                        .testTag("scan_batch_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DynamicFeed,
                            contentDescription = stringResource(R.string.scan_batch_mode),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.scan_batch_mode),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (batchEnabled && batchItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { showBatchDialog = true }
                            .testTag("scan_batch_finish_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.scan_batch_finish, batchItems.size),
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (privacyMode) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = stringResource(R.string.scan_privacy_badge),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.scan_privacy_badge),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        // Bottom Instructions + Camera / Gallery / Clipboard Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (hasCameraPermission && scanResult == null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "${stringResource(R.string.scan_instruction)} • ${stringResource(R.string.scan_hint_gestures)}",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color(0xFF0B0D0E).copy(alpha = 0.84f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Color.White.copy(alpha = 0.14f)
                ),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasCameraPermission && hasFlashUnit) {
                        IconButton(
                            onClick = { flashEnabled = !flashEnabled },
                            modifier = Modifier.testTag("scan_flash_btn")
                        ) {
                            Icon(
                                imageVector = if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = stringResource(R.string.desc_flash_toggle),
                                tint = if (flashEnabled) Color(0xFFFBBF24) else Color.White
                            )
                        }
                    }

                    if (hasCameraPermission) {
                        IconButton(
                            onClick = {
                                flashEnabled = false
                                useFrontCamera = !useFrontCamera
                            },
                            modifier = Modifier.testTag("scan_switch_camera_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cameraswitch,
                                contentDescription = stringResource(R.string.desc_switch_camera),
                                tint = Color.White
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (linearZoom >= 0.35f) MaterialTheme.colorScheme.primary
                            else Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    linearZoom = if (linearZoom < 0.35f) 0.55f else 0f
                                }
                                .testTag("scan_zoom_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(
                                        if (linearZoom >= 0.35f) R.string.zoom_2x else R.string.zoom_1x
                                    ),
                                    color = if (linearZoom >= 0.35f) MaterialTheme.colorScheme.onPrimary else Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                galleryPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("scan_gallery_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = stringResource(R.string.desc_gallery_sec),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clipText = cb?.primaryClip?.takeIf { it.itemCount > 0 }
                                ?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                            if (clipText.isBlank()) {
                                Toast.makeText(context, R.string.clipboard_empty_toast, Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.setScanResult(
                                    ScanResultData(content = clipText, format = "QR_CODE")
                                )
                            }
                        },
                        modifier = Modifier.testTag("scan_clipboard_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = stringResource(R.string.desc_paste_clipboard),
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Loading indicator when analyzing gallery / shared images
        AnimatedVisibility(
            visible = isScanningImage,
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.gallery_loading_msg),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Image Decode Error Tips Dialog
        if (imageErrorResId != null) {
            AlertDialog(
                onDismissRequest = { imageErrorResId = null },
                icon = {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                title = { Text(stringResource(R.string.image_error_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(imageErrorResId!!),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = stringResource(R.string.image_error_tips),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        imageErrorResId = null
                        galleryPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }) {
                        Text(stringResource(R.string.btn_try_another_image))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { imageErrorResId = null }) {
                        Text(stringResource(R.string.btn_dismiss))
                    }
                }
            )
        }

        // Multi-code Picker Dialog
        if (multiImageResults.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { viewModel.setMultiImageResults(emptyList()) },
                title = { Text(stringResource(R.string.multi_code_picker_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.multi_code_picker_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyColumn(modifier = Modifier.height(220.dp)) {
                            items(multiImageResults) { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.selectFromMultiImage(item) }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = item.format,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = item.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.setMultiImageResults(emptyList()) }) {
                        Text(stringResource(R.string.btn_dismiss))
                    }
                }
            )
        }

        // Batch Results Summary Dialog
        if (showBatchDialog) {
            BatchResultsDialog(
                items = batchItems,
                onSelect = { selected ->
                    showBatchDialog = false
                    viewModel.setScanResult(selected)
                },
                onClear = {
                    viewModel.clearBatchItems()
                    showBatchDialog = false
                },
                onDismiss = { showBatchDialog = false }
            )
        }

        // Smart Scan Result Bottom Sheet
        val currentResult = scanResult
        if (currentResult != null) {
            ScanResultSheet(
                result = currentResult,
                viewModel = viewModel,
                onDismiss = { viewModel.clearScanResult() }
            )
        }
    }
}

@Composable
private fun OpticalScannerOverlay(
    scanResult: ScanResultData?,
    tapFocusPoint: Offset?
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )

    val cornerColor = Color(0xFF34D399)
    val accentTeal = Color(0xFF5EEAD4)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val boxSide = minOf(size.width, size.height) * 0.66f
        val left = (size.width - boxSide) / 2f
        val top = (size.height - boxSide) / 2f - size.height * 0.04f
        val right = left + boxSide
        val bottom = top + boxSide

        // Soft optical vignette around viewfinder
        drawRect(color = Color.Black.copy(alpha = 0.50f), size = Size(size.width, top.coerceAtLeast(0f)))
        drawRect(
            color = Color.Black.copy(alpha = 0.50f),
            topLeft = Offset(0f, bottom),
            size = Size(size.width, (size.height - bottom).coerceAtLeast(0f))
        )
        drawRect(
            color = Color.Black.copy(alpha = 0.50f),
            topLeft = Offset(0f, top),
            size = Size(left.coerceAtLeast(0f), boxSide)
        )
        drawRect(
            color = Color.Black.copy(alpha = 0.50f),
            topLeft = Offset(right, top),
            size = Size((size.width - right).coerceAtLeast(0f), boxSide)
        )

        // Delicate full frame guide
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(left, top),
            size = Size(boxSide, boxSide),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )

        val cornerLen = boxSide * 0.15f
        val stroke = 4.5.dp.toPx()

        fun corner(path: Path) {
            drawPath(
                path = path,
                color = cornerColor.copy(alpha = 0.35f),
                style = Stroke(width = stroke + 4.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = path,
                color = cornerColor,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        corner(Path().apply {
            moveTo(left, top + cornerLen)
            lineTo(left, top)
            lineTo(left + cornerLen, top)
        })
        corner(Path().apply {
            moveTo(right - cornerLen, top)
            lineTo(right, top)
            lineTo(right, top + cornerLen)
        })
        corner(Path().apply {
            moveTo(left, bottom - cornerLen)
            lineTo(left, bottom)
            lineTo(left + cornerLen, bottom)
        })
        corner(Path().apply {
            moveTo(right - cornerLen, bottom)
            lineTo(right, bottom)
            lineTo(right, bottom - cornerLen)
        })

        // Subtle optical center crosshair
        val cx = size.width / 2f
        val cy = top + boxSide / 2f
        drawLine(Color.White.copy(alpha = 0.25f), Offset(cx - 10.dp.toPx(), cy), Offset(cx + 10.dp.toPx(), cy), 1.2.dp.toPx())
        drawLine(Color.White.copy(alpha = 0.25f), Offset(cx, cy - 10.dp.toPx()), Offset(cx, cy + 10.dp.toPx()), 1.2.dp.toPx())

        // Animated emerald laser beam with soft vertical tail
        if (scanResult == null) {
            val yPos = top + boxSide * laserProgress
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, cornerColor.copy(alpha = 0.22f)),
                    startY = (yPos - 36.dp.toPx()).coerceAtLeast(top),
                    endY = yPos
                ),
                topLeft = Offset(left + 10.dp.toPx(), (yPos - 36.dp.toPx()).coerceAtLeast(top)),
                size = Size(boxSide - 20.dp.toPx(), (yPos - (yPos - 36.dp.toPx()).coerceAtLeast(top)))
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, accentTeal, cornerColor, accentTeal, Color.Transparent),
                    startX = left,
                    endX = right
                ),
                start = Offset(left + 12f, yPos),
                end = Offset(right - 12f, yPos),
                strokeWidth = 2.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Detected bounding highlight points scaled to canvas
        val pts = scanResult?.boundingPoints.orEmpty()
        val fw = scanResult?.frameWidth ?: 0
        val fh = scanResult?.frameHeight ?: 0
        if (pts.size >= 2 && fw > 0 && fh > 0) {
            val sx = size.width / fw.toFloat()
            val sy = size.height / fh.toFloat()
            val highlightPath = Path().apply {
                moveTo(pts.first().x * sx, pts.first().y * sy)
                pts.drop(1).forEach { lineTo(it.x * sx, it.y * sy) }
                if (pts.size >= 3) close()
            }
            drawPath(
                path = highlightPath,
                color = accentTeal,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Tap-to-focus indicator ring
        if (tapFocusPoint != null) {
            drawCircle(
                color = Color.White,
                radius = 28.dp.toPx(),
                center = tapFocusPoint,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun CameraPermissionPrompt(onGrantClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(80.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.camera_permission_required_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.camera_permission_required_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onGrantClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("grant_camera_permission_btn")
            ) {
                Text(stringResource(R.string.camera_permission_grant_btn))
            }
        }
    }
}
