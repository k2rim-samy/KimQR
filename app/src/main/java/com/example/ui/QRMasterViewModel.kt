package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.QRApplication
import com.example.R
import com.example.data.database.AppDatabase
import com.example.data.database.QRCodeEntity
import com.example.data.database.QRCodeRepository
import com.example.data.database.QRTemplateEntity
import com.example.util.BackupManager
import com.example.util.BarcodeGenerator
import com.example.util.QRFormatUtils
import com.example.util.QRGenerator
import com.example.util.QRReadabilityChecker
import com.example.util.ReadabilityReport
import com.example.util.ScanResultData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HistoryStats(
    val total: Int = 0,
    val scanned: Int = 0,
    val generated: Int = 0,
    val favorites: Int = 0
)

enum class GenTabType {
    QR_CODE,
    BARCODE
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class HistorySortOrder {
    NEWEST,
    OLDEST,
    NAME
}

data class PendingDuplicateSave(
    val existing: QRCodeEntity,
    val candidate: QRCodeEntity
)

class QRMasterViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = QRCodeRepository(db.qrCodeDao(), db.qrTemplateDao())
    private val prefs = application.getSharedPreferences("qr_master_prefs", Context.MODE_PRIVATE)

    // --- Global App Settings (preserving all existing keys cleanly) ---
    private val _onboardingCompleted = MutableStateFlow(prefs.getBoolean("onboarding_completed", false))
    val onboardingCompleted = _onboardingCompleted.asStateFlow()

    private val initialThemeMode = run {
        val storedMode = prefs.getString("theme_mode", null)
        if (storedMode != null) {
            try { ThemeMode.valueOf(storedMode) } catch (_: Exception) { ThemeMode.SYSTEM }
        } else {
            if (prefs.contains("theme_dark")) {
                if (prefs.getBoolean("theme_dark", false)) ThemeMode.DARK else ThemeMode.LIGHT
            } else {
                ThemeMode.SYSTEM
            }
        }
    }
    private val _themeMode = MutableStateFlow(initialThemeMode)
    val themeMode = _themeMode.asStateFlow()

    private val _appLanguage = MutableStateFlow(prefs.getString("app_language", "SYSTEM") ?: "SYSTEM")
    val appLanguage = _appLanguage.asStateFlow()

    private val _beepEnabled = MutableStateFlow(prefs.getBoolean("beep_enabled", prefs.getBoolean("beep_vibrate", true)))
    val beepEnabled = _beepEnabled.asStateFlow()

    private val _vibrateEnabled = MutableStateFlow(prefs.getBoolean("vibrate_enabled", prefs.getBoolean("beep_vibrate", true)))
    val vibrateEnabled = _vibrateEnabled.asStateFlow()

    private val _autoSaveScanned = MutableStateFlow(prefs.getBoolean("auto_save_scanned", true))
    val autoSaveScanned = _autoSaveScanned.asStateFlow()

    private val _privacyMode = MutableStateFlow(prefs.getBoolean("privacy_mode", false))
    val privacyMode = _privacyMode.asStateFlow()

    private val _confirmBeforeLink = MutableStateFlow(prefs.getBoolean("confirm_before_link", true))
    val confirmBeforeLink = _confirmBeforeLink.asStateFlow()

    private val _batchScanEnabled = MutableStateFlow(prefs.getBoolean("batch_scan_default", false))
    val batchScanEnabled = _batchScanEnabled.asStateFlow()

    private val _qrExportQuality = MutableStateFlow(prefs.getInt("qr_export_size", 1024).let {
        if (it in listOf(512, 1024, 2048)) it else 1024
    })
    val qrExportQuality = _qrExportQuality.asStateFlow()

    private val _passcode = MutableStateFlow(prefs.getString("app_passcode", null))
    val passcode = _passcode.asStateFlow()

    private val _biometricLockEnabled = MutableStateFlow(prefs.getBoolean("biometric_lock_enabled", false))
    val biometricLockEnabled = _biometricLockEnabled.asStateFlow()

    // --- Navigation / Shortcut / Shared Image Routing ---
    private val _requestedTab = MutableStateFlow<Int?>(null)
    val requestedTab = _requestedTab.asStateFlow()

    private val _pendingGalleryTrigger = MutableStateFlow(false)
    val pendingGalleryTrigger = _pendingGalleryTrigger.asStateFlow()

    private val _incomingSharedImageUri = MutableStateFlow<Uri?>(null)
    val incomingSharedImageUri = _incomingSharedImageUri.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked = _isUnlocked.asStateFlow()

    fun hasAnyAppLock(): Boolean = _passcode.value != null || _biometricLockEnabled.value

    fun markUnlocked() {
        _isUnlocked.value = true
    }

    fun requestTab(tabIndex: Int) {
        _requestedTab.value = tabIndex
    }

    fun consumeRequestedTab() {
        _requestedTab.value = null
    }

    fun triggerGalleryFromShortcut() {
        _requestedTab.value = 0
        _pendingGalleryTrigger.value = true
    }

    fun consumeGalleryTrigger() {
        _pendingGalleryTrigger.value = false
    }

    fun setIncomingSharedImage(uri: Uri?) {
        _incomingSharedImageUri.value = uri
        if (uri != null) {
            _requestedTab.value = 0
        }
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean("onboarding_completed", true).apply()
        _onboardingCompleted.value = true
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit()
            .putString("theme_mode", mode.name)
            .putBoolean("theme_dark", mode == ThemeMode.DARK)
            .apply()
        _themeMode.value = mode
    }

    fun setAppLanguage(langCode: String) {
        prefs.edit().putString("app_language", langCode).apply()
        _appLanguage.value = langCode
        QRApplication.applySavedLocale(getApplication())
    }

    fun toggleBeep(enabled: Boolean) {
        prefs.edit().putBoolean("beep_enabled", enabled).apply()
        _beepEnabled.value = enabled
    }

    fun toggleVibrate(enabled: Boolean) {
        prefs.edit().putBoolean("vibrate_enabled", enabled).apply()
        _vibrateEnabled.value = enabled
    }

    fun toggleAutoSave(enabled: Boolean) {
        prefs.edit().putBoolean("auto_save_scanned", enabled).apply()
        _autoSaveScanned.value = enabled
    }

    fun togglePrivacyMode(enabled: Boolean) {
        prefs.edit().putBoolean("privacy_mode", enabled).apply()
        _privacyMode.value = enabled
    }

    fun toggleConfirmBeforeLink(enabled: Boolean) {
        prefs.edit().putBoolean("confirm_before_link", enabled).apply()
        _confirmBeforeLink.value = enabled
    }

    fun toggleBatchScan(enabled: Boolean) {
        prefs.edit().putBoolean("batch_scan_default", enabled).apply()
        _batchScanEnabled.value = enabled
    }

    fun setQrExportQuality(quality: Int) {
        prefs.edit().putInt("qr_export_size", quality).apply()
        _qrExportQuality.value = quality
    }

    fun resetOnboarding() {
        prefs.edit().putBoolean("onboarding_completed", false).apply()
        _onboardingCompleted.value = false
    }

    fun setPasscode(pin: String?) {
        prefs.edit().putString("app_passcode", pin).apply()
        _passcode.value = pin
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("biometric_lock_enabled", enabled).apply()
        _biometricLockEnabled.value = enabled
    }

    // --- History, Search, Filter, Sort, Multi-Select, Undo ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _filterType = MutableStateFlow("ALL")
    val filterType = _filterType.asStateFlow()

    private val initialSort = try {
        HistorySortOrder.valueOf(prefs.getString("history_sort_order", "NEWEST") ?: "NEWEST")
    } catch (_: Exception) {
        HistorySortOrder.NEWEST
    }
    private val _sortOrder = MutableStateFlow(initialSort)
    val sortOrder = _sortOrder.asStateFlow()

    private val _selectedHistoryIds = MutableStateFlow<Set<Int>>(emptySet())
    val selectedHistoryIds = _selectedHistoryIds.asStateFlow()

    private val _lastDeletedItem = MutableStateFlow<QRCodeEntity?>(null)
    val lastDeletedItem = _lastDeletedItem.asStateFlow()

    val historyQRCodes: StateFlow<List<QRCodeEntity>> = combine(
        repository.allQRCodes,
        _searchQuery,
        _filterType,
        _sortOrder
    ) { list, query, filter, sort ->
        var resultList = list
        if (query.isNotEmpty()) {
            resultList = resultList.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.content.contains(query, ignoreCase = true) ||
                    it.note.contains(query, ignoreCase = true) ||
                    it.tags.contains(query, ignoreCase = true)
            }
        }
        resultList = when (filter) {
            "SCANNED" -> resultList.filter { it.isScanned }
            "GENERATED" -> resultList.filter { !it.isScanned }
            "FAVORITES" -> resultList.filter { it.isFavorite }
            else -> resultList
        }
        val comparator = when (sort) {
            HistorySortOrder.NEWEST -> compareByDescending<QRCodeEntity> { it.isPinned }.thenByDescending { it.timestamp }
            HistorySortOrder.OLDEST -> compareByDescending<QRCodeEntity> { it.isPinned }.thenBy { it.timestamp }
            HistorySortOrder.NAME -> compareByDescending<QRCodeEntity> { it.isPinned }.thenBy { it.title.lowercase() }
        }
        resultList.sortedWith(comparator)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyStats: StateFlow<HistoryStats> = repository.allQRCodes
        .map { list ->
            HistoryStats(
                total = list.size,
                scanned = list.count { it.isScanned },
                generated = list.count { !it.isScanned },
                favorites = list.count { it.isFavorite }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryStats())

    val savedTemplates: StateFlow<List<QRTemplateEntity>> = (repository.allTemplates ?: kotlinx.coroutines.flow.flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun search(query: String) { _searchQuery.value = query }
    fun setFilter(filter: String) { _filterType.value = filter }

    fun setSortOrder(order: HistorySortOrder) {
        prefs.edit().putString("history_sort_order", order.name).apply()
        _sortOrder.value = order
    }

    fun toggleHistorySelection(id: Int) {
        val current = _selectedHistoryIds.value.toMutableSet()
        if (!current.add(id)) current.remove(id)
        _selectedHistoryIds.value = current
    }

    fun selectAllVisibleHistory() {
        _selectedHistoryIds.value = historyQRCodes.value.map { it.id }.toSet()
    }

    fun clearHistorySelection() {
        _selectedHistoryIds.value = emptySet()
    }

    fun deleteSelectedHistory() {
        val ids = _selectedHistoryIds.value.toList()
        _selectedHistoryIds.value = emptySet()
        viewModelScope.launch { repository.deleteByIds(ids) }
    }

    fun saveQRCode(qrCode: QRCodeEntity) {
        viewModelScope.launch { repository.insert(qrCode) }
    }

    fun updateQRCode(qrCode: QRCodeEntity) {
        viewModelScope.launch { repository.update(qrCode.copy(updatedAt = System.currentTimeMillis())) }
    }

    fun deleteQRCode(qrCode: QRCodeEntity) {
        _lastDeletedItem.value = qrCode
        viewModelScope.launch { repository.delete(qrCode) }
    }

    fun undoLastDelete() {
        val item = _lastDeletedItem.value ?: return
        _lastDeletedItem.value = null
        viewModelScope.launch { repository.insert(item) }
    }

    fun clearUndoBuffer() {
        _lastDeletedItem.value = null
    }

    fun clearAllHistory() {
        _selectedHistoryIds.value = emptySet()
        viewModelScope.launch { repository.clearAll() }
    }

    // --- Scanner & Batch State with Debounce ---
    private val _scanResult = MutableStateFlow<ScanResultData?>(null)
    val scanResult = _scanResult.asStateFlow()

    private val _activeScanHistoryItem = MutableStateFlow<QRCodeEntity?>(null)
    val activeScanHistoryItem = _activeScanHistoryItem.asStateFlow()

    private val _multiImageResults = MutableStateFlow<List<ScanResultData>>(emptyList())
    val multiImageResults = _multiImageResults.asStateFlow()

    private val _batchScannedItems = MutableStateFlow<List<ScanResultData>>(emptyList())
    val batchScannedItems = _batchScannedItems.asStateFlow()

    private var lastDetectedContent: String? = null
    private var lastDetectedAtMs: Long = 0L

    fun onCameraCodeDetected(result: ScanResultData) {
        val now = SystemClock.elapsedRealtime()
        if (result.content == lastDetectedContent && (now - lastDetectedAtMs) < 2400L) {
            return
        }
        lastDetectedContent = result.content
        lastDetectedAtMs = now

        if (_batchScanEnabled.value) {
            playScanFeedback()
            val current = _batchScannedItems.value
            if (current.none { it.content == result.content && it.format == result.format }) {
                _batchScannedItems.value = listOf(result) + current
                autoPersistScanIfAllowed(result)
            }
        } else {
            setScanResult(result)
        }
    }

    fun setScanResult(result: ScanResultData?) {
        _scanResult.value = result
        _activeScanHistoryItem.value = null
        if (result != null) {
            playScanFeedback()
            autoPersistScanIfAllowed(result)
        }
    }

    fun setMultiImageResults(results: List<ScanResultData>) {
        _multiImageResults.value = results
    }

    fun selectFromMultiImage(result: ScanResultData) {
        _multiImageResults.value = emptyList()
        setScanResult(result)
    }

    fun clearBatchItems() {
        _batchScannedItems.value = emptyList()
    }

    fun toggleFavoriteForCurrentScan() {
        val currentEntity = _activeScanHistoryItem.value
        val currentScan = _scanResult.value ?: return
        viewModelScope.launch {
            if (currentEntity != null) {
                val updated = currentEntity.copy(isFavorite = !currentEntity.isFavorite, updatedAt = System.currentTimeMillis())
                repository.update(updated)
                _activeScanHistoryItem.value = updated
            } else {
                val entity = buildScannedEntity(currentScan).copy(isFavorite = true)
                val insertedId = repository.insert(entity).toInt()
                _activeScanHistoryItem.value = entity.copy(id = insertedId)
            }
        }
    }

    fun deleteCurrentScanFromHistory() {
        val currentEntity = _activeScanHistoryItem.value ?: return
        viewModelScope.launch {
            repository.delete(currentEntity)
            _activeScanHistoryItem.value = null
            _scanResult.value = null
        }
    }

    private fun autoPersistScanIfAllowed(result: ScanResultData) {
        if (!_autoSaveScanned.value || _privacyMode.value) return
        viewModelScope.launch {
            val existing = repository.findLatestByContent(result.content, isScanned = true)
            if (existing != null) {
                val updated = existing.copy(timestamp = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
                repository.update(updated)
                if (_scanResult.value?.content == result.content) {
                    _activeScanHistoryItem.value = updated
                }
            } else {
                val entity = buildScannedEntity(result)
                val newId = repository.insert(entity).toInt()
                if (_scanResult.value?.content == result.content) {
                    _activeScanHistoryItem.value = entity.copy(id = newId)
                }
            }
        }
    }

    private fun buildScannedEntity(result: ScanResultData): QRCodeEntity {
        val context = getApplication<Application>()
        val isQr = result.format == "QR_CODE"
        val info = QRFormatUtils.parseTypeAndDescription(context, result.content)
        val mainType = if (isQr) info.first else "BARCODE"
        val titleText = if (isQr) info.second else context.getString(R.string.type_barcode, result.format)
        return QRCodeEntity(
            content = result.content,
            type = mainType,
            title = titleText,
            isScanned = true,
            qrStyle = result.format,
            eyeStyle = if (isQr) "SQUARE" else "SHOW_TEXT"
        )
    }

    fun clearScanResult() {
        _scanResult.value = null
        _activeScanHistoryItem.value = null
    }

    private fun playScanFeedback() {
        if (_vibrateEnabled.value) {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getApplication<Application>().getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.let {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    it.vibrate(VibrationEffect.createOneShot(85, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    it.vibrate(85)
                }
            }
        }

        if (_beepEnabled.value) {
            viewModelScope.launch(Dispatchers.Default) {
                var toneGen: ToneGenerator? = null
                try {
                    toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 90)
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 130)
                    delay(200L)
                } catch (_: Exception) {
                } finally {
                    try { toneGen?.release() } catch (_: Exception) {}
                }
            }
        }
    }

    // --- Generator Studio State ---
    private val _genTabType = MutableStateFlow(GenTabType.QR_CODE)
    val genTabType = _genTabType.asStateFlow()

    private val _genContent = MutableStateFlow("https://kimqr.app")
    val genContent = _genContent.asStateFlow()

    private val _genType = MutableStateFlow("URL")
    val genType = _genType.asStateFlow()

    private val _primaryColorHex = MutableStateFlow("#0F172A")
    val primaryColorHex = _primaryColorHex.asStateFlow()

    private val _secondaryColorHex = MutableStateFlow("#2563EB")
    val secondaryColorHex = _secondaryColorHex.asStateFlow()

    private val _backgroundColorHex = MutableStateFlow("#FFFFFF")
    val backgroundColorHex = _backgroundColorHex.asStateFlow()

    private val _isGradient = MutableStateFlow(false)
    val isGradient = _isGradient.asStateFlow()

    private val _qrStyle = MutableStateFlow(QRGenerator.QrStyle.SQUARE)
    val qrStyle = _qrStyle.asStateFlow()

    private val _eyeStyle = MutableStateFlow(QRGenerator.EyeStyle.SQUARE)
    val eyeStyle = _eyeStyle.asStateFlow()

    private val _logoType = MutableStateFlow(QRGenerator.LogoType.NONE)
    val logoType = _logoType.asStateFlow()

    private val _customLogoBitmap = MutableStateFlow<Bitmap?>(null)
    val customLogoBitmap = _customLogoBitmap.asStateFlow()

    private val _logoScale = MutableStateFlow(0.22f)
    val logoScale = _logoScale.asStateFlow()

    private val _quietZoneModules = MutableStateFlow(4)
    val quietZoneModules = _quietZoneModules.asStateFlow()

    private val _frameText = MutableStateFlow("")
    val frameText = _frameText.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap = _previewBitmap.asStateFlow()

    private val _readabilityReport = MutableStateFlow<ReadabilityReport?>(null)
    val readabilityReport = _readabilityReport.asStateFlow()

    // Barcode generator state
    private val _barcodeContent = MutableStateFlow("123456789012")
    val barcodeContent = _barcodeContent.asStateFlow()

    private val _barcodeType = MutableStateFlow(BarcodeGenerator.BarcodeType.CODE_128)
    val barcodeType = _barcodeType.asStateFlow()

    private val _barcodePrimaryColorHex = MutableStateFlow("#0F172A")
    val barcodePrimaryColorHex = _barcodePrimaryColorHex.asStateFlow()

    private val _barcodeBgColorHex = MutableStateFlow("#FFFFFF")
    val barcodeBgColorHex = _barcodeBgColorHex.asStateFlow()

    private val _barcodeShowText = MutableStateFlow(true)
    val barcodeShowText = _barcodeShowText.asStateFlow()

    private val _barcodePreviewBitmap = MutableStateFlow<Bitmap?>(null)
    val barcodePreviewBitmap = _barcodePreviewBitmap.asStateFlow()

    private val _pendingDuplicateSave = MutableStateFlow<PendingDuplicateSave?>(null)
    val pendingDuplicateSave = _pendingDuplicateSave.asStateFlow()

    private data class QRGenParams(
        val content: String,
        val primaryHex: String,
        val secondaryHex: String,
        val bgHex: String,
        val isGradient: Boolean,
        val qrStyle: QRGenerator.QrStyle,
        val eyeStyle: QRGenerator.EyeStyle,
        val logoType: QRGenerator.LogoType,
        val customLogo: Bitmap?,
        val logoScale: Float,
        val quietZone: Int,
        val frameText: String,
        val exportSize: Int
    )

    private data class BarcodeGenParams(
        val content: String,
        val type: BarcodeGenerator.BarcodeType,
        val primaryHex: String,
        val bgHex: String,
        val showText: Boolean
    )

    init {
        viewModelScope.launch {
            val baseFlow = combine(
                _genContent,
                _primaryColorHex,
                _secondaryColorHex,
                _backgroundColorHex,
                _isGradient
            ) { c, p, s, b, g -> arrayOf<Any?>(c, p, s, b, g) }

            val styleFlow = combine(
                _qrStyle,
                _eyeStyle,
                _logoType,
                _customLogoBitmap,
                _logoScale
            ) { st, eye, lt, cb, ls -> arrayOf<Any?>(st, eye, lt, cb, ls) }

            val layoutFlow = combine(
                _quietZoneModules,
                _frameText,
                _qrExportQuality
            ) { qz, ft, sz -> arrayOf<Any?>(qz, ft, sz) }

            combine(baseFlow, styleFlow, layoutFlow) { base, style, layout ->
                QRGenParams(
                    content = base[0] as String,
                    primaryHex = base[1] as String,
                    secondaryHex = base[2] as String,
                    bgHex = base[3] as String,
                    isGradient = base[4] as Boolean,
                    qrStyle = style[0] as QRGenerator.QrStyle,
                    eyeStyle = style[1] as QRGenerator.EyeStyle,
                    logoType = style[2] as QRGenerator.LogoType,
                    customLogo = style[3] as Bitmap?,
                    logoScale = style[4] as Float,
                    quietZone = layout[0] as Int,
                    frameText = layout[1] as String,
                    exportSize = (layout[2] as Int).coerceAtLeast(512)
                )
            }.collect { params ->
                regeneratePreview(params)
            }
        }

        viewModelScope.launch {
            combine(
                _barcodeContent,
                _barcodeType,
                _barcodePrimaryColorHex,
                _barcodeBgColorHex,
                _barcodeShowText
            ) { content, type, prim, bg, show ->
                BarcodeGenParams(content, type, prim, bg, show)
            }.collect { params ->
                regenerateBarcodePreview(params)
            }
        }
    }

    private suspend fun regeneratePreview(params: QRGenParams) {
        if (params.content.isBlank()) {
            _previewBitmap.value = null
            _readabilityReport.value = null
            return
        }
        withContext(Dispatchers.Default) {
            val previewSize = minOf(params.exportSize, 768)
            val bmp = QRGenerator.generate(
                content = params.content,
                size = previewSize,
                primaryColorHex = params.primaryHex,
                secondaryColorHex = params.secondaryHex,
                backgroundColorHex = params.bgHex,
                isGradient = params.isGradient,
                qrStyle = params.qrStyle,
                eyeStyle = params.eyeStyle,
                logoType = params.logoType,
                customLogoBitmap = params.customLogo,
                logoScale = params.logoScale,
                quietZoneModules = params.quietZone,
                frameText = params.frameText
            )
            val report = QRReadabilityChecker.auditQrDesign(
                content = params.content,
                previewBitmap = bmp,
                primaryHex = params.primaryHex,
                secondaryHex = params.secondaryHex,
                isGradient = params.isGradient,
                bgHex = params.bgHex,
                hasLogo = params.logoType != QRGenerator.LogoType.NONE || params.customLogo != null,
                logoScale = params.logoScale,
                quietZone = params.quietZone
            )
            _previewBitmap.value = bmp
            _readabilityReport.value = report
        }
    }

    suspend fun renderHighResForExport(): Bitmap? = withContext(Dispatchers.Default) {
        val content = _genContent.value
        if (content.isBlank()) return@withContext null
        QRGenerator.generate(
            content = content,
            size = _qrExportQuality.value.coerceAtLeast(512),
            primaryColorHex = _primaryColorHex.value,
            secondaryColorHex = _secondaryColorHex.value,
            backgroundColorHex = _backgroundColorHex.value,
            isGradient = _isGradient.value,
            qrStyle = _qrStyle.value,
            eyeStyle = _eyeStyle.value,
            logoType = _logoType.value,
            customLogoBitmap = _customLogoBitmap.value,
            logoScale = _logoScale.value,
            quietZoneModules = _quietZoneModules.value,
            frameText = _frameText.value
        )
    }

    private suspend fun regenerateBarcodePreview(params: BarcodeGenParams) {
        if (params.content.isBlank()) {
            _barcodePreviewBitmap.value = null
            return
        }
        withContext(Dispatchers.Default) {
            _barcodePreviewBitmap.value = BarcodeGenerator.generate(
                content = params.content,
                type = params.type,
                width = 900,
                height = 440,
                primaryHex = params.primaryHex,
                backgroundHex = params.bgHex,
                showText = params.showText
            )
        }
    }

    fun setGenTabType(type: GenTabType) { _genTabType.value = type }

    fun updateGenContent(content: String, type: String = _genType.value) {
        _genContent.value = content
        _genType.value = type
    }

    fun updateBarcodeContent(content: String) { _barcodeContent.value = content }
    fun updateBarcodeType(type: BarcodeGenerator.BarcodeType) { _barcodeType.value = type }

    fun updateBarcodeDesign(
        primaryHex: String = _barcodePrimaryColorHex.value,
        bgHex: String = _barcodeBgColorHex.value,
        showText: Boolean = _barcodeShowText.value
    ) {
        _barcodePrimaryColorHex.value = primaryHex
        _barcodeBgColorHex.value = bgHex
        _barcodeShowText.value = showText
    }

    fun updateDesign(
        primaryHex: String = _primaryColorHex.value,
        secondaryHex: String = _secondaryColorHex.value,
        backgroundHex: String = _backgroundColorHex.value,
        gradient: Boolean = _isGradient.value,
        style: QRGenerator.QrStyle = _qrStyle.value,
        eye: QRGenerator.EyeStyle = _eyeStyle.value,
        logo: QRGenerator.LogoType = _logoType.value,
        logoScale: Float = _logoScale.value,
        quietZone: Int = _quietZoneModules.value,
        frameText: String = _frameText.value
    ) {
        _primaryColorHex.value = primaryHex
        _secondaryColorHex.value = secondaryHex
        _backgroundColorHex.value = backgroundHex
        _isGradient.value = gradient
        _qrStyle.value = style
        _eyeStyle.value = eye
        _logoType.value = logo
        if (logo != QRGenerator.LogoType.CUSTOM) {
            _customLogoBitmap.value = null
        }
        _logoScale.value = logoScale
        _quietZoneModules.value = quietZone
        _frameText.value = frameText
    }

    fun setCustomLogoFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                var sample = 1
                while (maxOf(opts.outWidth, opts.outHeight) / sample > 256) sample *= 2
                val bmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                }
                if (bmp != null) {
                    _customLogoBitmap.value = bmp
                    _logoType.value = QRGenerator.LogoType.CUSTOM
                }
            } catch (_: Exception) {
            }
        }
    }

    fun applyBuiltInTemplate(template: QRGenerator.BuiltInTemplate) {
        updateDesign(
            primaryHex = template.primaryColorHex,
            secondaryHex = template.secondaryColorHex,
            backgroundHex = template.backgroundColorHex,
            gradient = template.isGradient,
            style = template.qrStyle,
            eye = template.eyeStyle,
            logo = template.logoType,
            frameText = template.defaultFrameText
        )
    }

    fun applySavedTemplate(template: QRTemplateEntity) {
        val qrStyleEnum = try { QRGenerator.QrStyle.valueOf(template.qrStyle) } catch (_: Exception) { QRGenerator.QrStyle.SQUARE }
        val eyeEnum = try { QRGenerator.EyeStyle.valueOf(template.eyeStyle) } catch (_: Exception) { QRGenerator.EyeStyle.SQUARE }
        val logoEnum = try { QRGenerator.LogoType.valueOf(template.logoType) } catch (_: Exception) { QRGenerator.LogoType.NONE }
        updateDesign(
            primaryHex = template.primaryColorHex,
            secondaryHex = template.secondaryColorHex,
            backgroundHex = template.backgroundColorHex,
            gradient = template.isGradient,
            style = qrStyleEnum,
            eye = eyeEnum,
            logo = logoEnum,
            logoScale = template.logoScale,
            quietZone = template.quietZone,
            frameText = template.frameText
        )
    }

    fun saveCurrentAsTemplate(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertTemplate(
                QRTemplateEntity(
                    name = name.trim(),
                    primaryColorHex = _primaryColorHex.value,
                    secondaryColorHex = _secondaryColorHex.value,
                    backgroundColorHex = _backgroundColorHex.value,
                    isGradient = _isGradient.value,
                    qrStyle = _qrStyle.value.name,
                    eyeStyle = _eyeStyle.value.name,
                    logoType = if (_logoType.value == QRGenerator.LogoType.CUSTOM) "NONE" else _logoType.value.name,
                    frameText = _frameText.value,
                    quietZone = _quietZoneModules.value,
                    logoScale = _logoScale.value
                )
            )
        }
    }

    fun deleteSavedTemplate(template: QRTemplateEntity) {
        viewModelScope.launch { repository.deleteTemplate(template) }
    }

    fun requestSaveCurrentGeneratedCode(title: String, note: String = "") {
        val candidate = QRCodeEntity(
            content = _genContent.value,
            type = _genType.value,
            title = title.ifBlank { _genType.value },
            note = note.trim(),
            isScanned = false,
            primaryColorHex = _primaryColorHex.value,
            secondaryColorHex = _secondaryColorHex.value,
            backgroundColorHex = _backgroundColorHex.value,
            isGradient = _isGradient.value,
            qrStyle = _qrStyle.value.name,
            eyeStyle = _eyeStyle.value.name,
            logoType = _logoType.value.name,
            frameText = _frameText.value,
            quietZone = _quietZoneModules.value,
            logoScale = _logoScale.value
        )
        checkDuplicateAndSave(candidate)
    }

    fun requestSaveCurrentGeneratedBarcode(title: String, note: String = "") {
        val candidate = QRCodeEntity(
            content = _barcodeContent.value,
            type = "BARCODE",
            title = title.ifBlank { _barcodeType.value.displayName },
            note = note.trim(),
            isScanned = false,
            primaryColorHex = _barcodePrimaryColorHex.value,
            secondaryColorHex = _barcodeBgColorHex.value,
            backgroundColorHex = _barcodeBgColorHex.value,
            isGradient = false,
            qrStyle = _barcodeType.value.name,
            eyeStyle = if (_barcodeShowText.value) "SHOW_TEXT" else "HIDE_TEXT",
            logoType = "NONE"
        )
        checkDuplicateAndSave(candidate)
    }

    private fun checkDuplicateAndSave(candidate: QRCodeEntity) {
        viewModelScope.launch {
            val existing = repository.findAnyByContent(candidate.content)
            if (existing != null) {
                _pendingDuplicateSave.value = PendingDuplicateSave(existing, candidate)
            } else {
                repository.insert(candidate)
            }
        }
    }

    fun resolveDuplicateUpdateExisting() {
        val pending = _pendingDuplicateSave.value ?: return
        _pendingDuplicateSave.value = null
        viewModelScope.launch {
            repository.update(
                pending.existing.copy(
                    title = pending.candidate.title,
                    note = pending.candidate.note.ifBlank { pending.existing.note },
                    timestamp = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                    primaryColorHex = pending.candidate.primaryColorHex,
                    secondaryColorHex = pending.candidate.secondaryColorHex,
                    backgroundColorHex = pending.candidate.backgroundColorHex,
                    isGradient = pending.candidate.isGradient,
                    qrStyle = pending.candidate.qrStyle,
                    eyeStyle = pending.candidate.eyeStyle,
                    logoType = pending.candidate.logoType,
                    frameText = pending.candidate.frameText,
                    quietZone = pending.candidate.quietZone,
                    logoScale = pending.candidate.logoScale
                )
            )
        }
    }

    fun resolveDuplicateSaveNewCopy() {
        val pending = _pendingDuplicateSave.value ?: return
        _pendingDuplicateSave.value = null
        viewModelScope.launch { repository.insert(pending.candidate) }
    }

    fun dismissDuplicateDialog() {
        _pendingDuplicateSave.value = null
    }

    // --- Backup / Import / Export ---
    suspend fun buildJsonBackup(): String {
        val codes = repository.getAllCodesOnce()
        val templates = repository.getAllTemplatesOnce()
        return BackupManager.exportToJson(codes, templates)
    }

    suspend fun importJsonBackup(rawJson: String): Pair<Int, Int>? {
        val payload = BackupManager.importFromJson(rawJson) ?: return null
        val existingContents = repository.getAllCodesOnce().map { it.content }.toHashSet()
        val newCodes = payload.codes.filter { it.content !in existingContents }
        if (newCodes.isNotEmpty()) repository.insertAll(newCodes)
        if (payload.templates.isNotEmpty()) repository.insertAllTemplates(payload.templates)
        return newCodes.size to payload.templates.size
    }

    suspend fun buildCsvExport(selectedOnly: Boolean = false): String {
        val codes = if (selectedOnly && _selectedHistoryIds.value.isNotEmpty()) {
            val selected = _selectedHistoryIds.value
            repository.getAllCodesOnce().filter { it.id in selected }
        } else {
            repository.getAllCodesOnce()
        }
        return BackupManager.exportToCsv(codes)
    }
}
