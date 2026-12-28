package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.DimensionUnit
import com.example.data.ExportRecord
import com.example.data.ExportRepository
import com.example.data.OutputFormat
import com.example.data.PortalPreset
import com.example.data.PortalPresetsCatalog
import com.example.data.PortalSizeDatabase
import com.example.data.PresetType
import com.example.engine.CompressedImageResult
import com.example.engine.ImageProcessor
import com.example.engine.InkTone
import com.example.engine.PdfBuildResult
import com.example.engine.PdfEngine
import com.example.engine.StorageHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PortalTab {
    PRESETS,
    SIGNATURE,
    PDF,
    CUSTOM,
}

enum class PresetFilter { ALL, PHOTO, SIGNATURE }

data class EditorTarget(
    val title: String,
    val widthPx: Int,
    val heightPx: Int,
    val minKb: Int,
    val maxKb: Int,
    val targetKb: Int,
    val format: OutputFormat,
    val isUnderOnly: Boolean = false,
    val presetId: String = "custom",
) {
    val aspectRatio: Float get() = widthPx.toFloat() / heightPx.toFloat()

    companion object {
        fun fromPreset(preset: PortalPreset, lang: AppLanguage) = EditorTarget(
            title = "${preset.displayName(lang)} (${if (preset.type == PresetType.PHOTO) "Photo" else "Sig"})",
            widthPx = preset.widthPx,
            heightPx = preset.heightPx,
            minKb = preset.minKb,
            maxKb = preset.maxKb,
            targetKb = preset.targetKb,
            format = preset.format,
            isUnderOnly = preset.isUnderOnly,
            presetId = preset.id,
        )
    }
}

data class CropSessionState(
    val target: EditorTarget,
    val sourceUri: Uri,
    val originalBitmap: Bitmap? = null,
    val workingBitmap: Bitmap? = null,
    val originalBytes: Long = 0L,
    val originalWidth: Int = 0,
    val originalHeight: Int = 0,
    val rotationDeg: Int = 0,
    val isLoading: Boolean = true,
    val isCompressing: Boolean = false,
    val compressedResult: CompressedImageResult? = null,
    val isSaved: Boolean = false,
    val savedFileName: String? = null,
)

data class SignatureUiState(
    val sourceUri: Uri? = null,
    val originalBitmap: Bitmap? = null,
    val workingBitmap: Bitmap? = null,
    val cleanedBitmap: Bitmap? = null,
    val originalBytes: Long = 0L,
    val threshold: Float = 0.56f,
    val whitenessBoost: Float = 0.45f,
    val inkTone: InkTone = InkTone.BLACK,
    val showOriginal: Boolean = false,
    val isProcessing: Boolean = false,
    val isExporting: Boolean = false,
    val lastExportResult: CompressedImageResult? = null,
    val lastExportTitle: String = "",
    val lastSavedFileName: String? = null,
    val isSaved: Boolean = false,
    val showCustomDimDialog: Boolean = false,
)

data class PdfPageItem(
    val id: Long,
    val uri: Uri,
    val thumbnail: Bitmap? = null,
)

data class PdfUiState(
    val pages: List<PdfPageItem> = emptyList(),
    val targetKb: Int = 200,
    val isBuilding: Boolean = false,
    val result: PdfBuildResult? = null,
    val isSaved: Boolean = false,
    val savedFileName: String? = null,
)

data class CustomResizeUiState(
    val sourceUri: Uri? = null,
    val originalBitmap: Bitmap? = null,
    val originalBytes: Long = 0L,
    val originalWidth: Int = 0,
    val originalHeight: Int = 0,
    val unit: DimensionUnit = DimensionUnit.PX,
    val widthInput: String = "300",
    val heightInput: String = "400",
    val maxKbInput: String = "50",
    val format: OutputFormat = OutputFormat.JPG,
    val lockAspect: Boolean = false,
    val errorMsg: String? = null,
)

class PortalSizeViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("portalsize_prefs", Context.MODE_PRIVATE)
    private val repository = ExportRepository(
        PortalSizeDatabase.getInstance(application).exportRecordDao(),
    )

    val recentExports: StateFlow<List<ExportRecord>> = repository.recentExports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(PortalTab.PRESETS)
    val selectedTab: StateFlow<PortalTab> = _selectedTab.asStateFlow()

    private val _language = MutableStateFlow(
        AppLanguage.entries.firstOrNull { it.code == prefs.getString("lang", "en") }
            ?: AppLanguage.ENGLISH,
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _isDarkMode = MutableStateFlow(
        if (prefs.contains("dark_mode")) prefs.getBoolean("dark_mode", false) else null,
    )
    val isDarkMode: StateFlow<Boolean?> = _isDarkMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _presetFilter = MutableStateFlow(PresetFilter.ALL)
    val presetFilter: StateFlow<PresetFilter> = _presetFilter.asStateFlow()

    private val _cropSession = MutableStateFlow<CropSessionState?>(null)
    val cropSession: StateFlow<CropSessionState?> = _cropSession.asStateFlow()

    private val _signatureState = MutableStateFlow(SignatureUiState())
    val signatureState: StateFlow<SignatureUiState> = _signatureState.asStateFlow()

    private val _pdfState = MutableStateFlow(PdfUiState())
    val pdfState: StateFlow<PdfUiState> = _pdfState.asStateFlow()

    private val _customState = MutableStateFlow(CustomResizeUiState())
    val customState: StateFlow<CustomResizeUiState> = _customState.asStateFlow()

    private val _toastEvent = MutableStateFlow<String?>(null)
    val toastEvent: StateFlow<String?> = _toastEvent.asStateFlow()

    private var signatureCleanJob: Job? = null
    private var nextPdfPageId = 1L

    fun selectTab(tab: PortalTab) {
        _selectedTab.value = tab
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        prefs.edit().putString("lang", lang.code).apply()
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        val next = !currentlyDark
        _isDarkMode.value = next
        prefs.edit().putBoolean("dark_mode", next).apply()
    }

    fun updateSearch(q: String) {
        _searchQuery.value = q
    }

    fun updatePresetFilter(filter: PresetFilter) {
        _presetFilter.value = filter
    }

    fun clearToast() {
        _toastEvent.value = null
    }

    fun showMessage(msg: String) {
        _toastEvent.value = msg
    }

    // ---- Preset / Cropper Editor Flow ----

    fun startCropSession(uri: Uri, target: EditorTarget) {
        val ctx = getApplication<Application>()
        _cropSession.value = CropSessionState(
            target = target,
            sourceUri = uri,
            isLoading = true,
        )
        viewModelScope.launch {
            val sizeBytes = ImageProcessor.queryFileSizeBytes(ctx, uri)
            val bmp = ImageProcessor.decodeSampledBitmap(ctx, uri, maxDimension = 1800)
            _cropSession.update { cur ->
                if (cur?.sourceUri != uri) cur
                else cur.copy(
                    originalBitmap = bmp,
                    workingBitmap = bmp,
                    originalBytes = sizeBytes,
                    originalWidth = bmp?.width ?: 0,
                    originalHeight = bmp?.height ?: 0,
                    isLoading = false,
                )
            }
        }
    }

    fun rotateCropImage(deltaDegrees: Int) {
        val cur = _cropSession.value ?: return
        val base = cur.originalBitmap ?: return
        val newDeg = ((cur.rotationDeg + deltaDegrees) % 360 + 360) % 360
        viewModelScope.launch {
            val rotated = ImageProcessor.rotateBitmap(base, newDeg.toFloat())
            _cropSession.update {
                it?.copy(
                    rotationDeg = newDeg,
                    workingBitmap = rotated,
                    compressedResult = null,
                    isSaved = false,
                )
            }
        }
    }

    fun compressCropSelection(zoom: Float, panX: Float, panY: Float) {
        val cur = _cropSession.value ?: return
        val working = cur.workingBitmap ?: return
        _cropSession.update { it?.copy(isCompressing = true, isSaved = false) }
        viewModelScope.launch {
            val exactBmp = ImageProcessor.cropAndScaleExact(
                source = working,
                targetWidth = cur.target.widthPx,
                targetHeight = cur.target.heightPx,
                zoom = zoom,
                panXFraction = panX,
                panYFraction = panY,
                fillWhiteBackground = true,
            )
            val result = ImageProcessor.compressToExactKb(
                bitmap = exactBmp,
                minKb = cur.target.minKb,
                maxKb = cur.target.maxKb,
                targetKb = cur.target.targetKb,
                format = cur.target.format,
                originalBytes = cur.originalBytes,
                originalWidth = cur.originalWidth,
                originalHeight = cur.originalHeight,
            )
            _cropSession.update {
                it?.copy(
                    isCompressing = false,
                    compressedResult = result,
                )
            }
        }
    }

    fun clearCropResultToAdjustAgain() {
        _cropSession.update { it?.copy(compressedResult = null, isSaved = false) }
    }

    fun dismissCropSession() {
        _cropSession.value = null
    }

    fun saveCropResult(successMsg: String, failMsg: String) {
        val cur = _cropSession.value ?: return
        val res = cur.compressedResult ?: return
        if (cur.isSaved) return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val fileName = StorageHelper.buildFileName(cur.target.presetId, res.format)
            val saved = StorageHelper.saveExport(ctx, res.bytes, fileName, res.format)
            if (saved != null) {
                repository.recordExport(
                    ExportRecord(
                        fileName = saved.fileName,
                        presetTitle = cur.target.title,
                        internalPath = saved.internalFile.absolutePath,
                        publicUriString = saved.publicUri?.toString().orEmpty(),
                        format = res.format.label,
                        widthPx = res.widthPx,
                        heightPx = res.heightPx,
                        sizeBytes = res.bytes.size.toLong(),
                    ),
                )
                _cropSession.update { it?.copy(isSaved = true, savedFileName = saved.fileName) }
                _toastEvent.value = successMsg
            } else {
                _toastEvent.value = failMsg
            }
        }
    }

    fun shareCropResult(chooserTitle: String) {
        val cur = _cropSession.value ?: return
        val res = cur.compressedResult ?: return
        val ctx = getApplication<Application>()
        val fileName = cur.savedFileName ?: StorageHelper.buildFileName(cur.target.presetId, res.format)
        StorageHelper.shareTempBytes(ctx, res.bytes, fileName, res.format.mimeType, chooserTitle)
    }

    fun copyCropResult(successMsg: String, failMsg: String) {
        val cur = _cropSession.value ?: return
        val res = cur.compressedResult ?: return
        val ctx = getApplication<Application>()
        val fileName = cur.savedFileName ?: StorageHelper.buildFileName(cur.target.presetId, res.format)
        val ok = StorageHelper.copyTempBytesToClipboard(ctx, res.bytes, fileName, cur.target.title)
        _toastEvent.value = if (ok) successMsg else failMsg
    }

    // ---- Smart Signature Cleaner ----

    fun loadSignatureImage(uri: Uri) {
        val ctx = getApplication<Application>()
        _signatureState.update {
            it.copy(
                sourceUri = uri,
                isProcessing = true,
                lastExportResult = null,
                isSaved = false,
                showOriginal = false,
            )
        }
        viewModelScope.launch {
            val sizeBytes = ImageProcessor.queryFileSizeBytes(ctx, uri)
            val bmp = ImageProcessor.decodeSampledBitmap(ctx, uri, maxDimension = 1400)
            _signatureState.update {
                it.copy(
                    originalBitmap = bmp,
                    workingBitmap = bmp,
                    originalBytes = sizeBytes,
                )
            }
            if (bmp != null) {
                runSignatureClean(immediate = true)
            } else {
                _signatureState.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun rotateSignatureImage() {
        val cur = _signatureState.value
        val working = cur.workingBitmap ?: return
        viewModelScope.launch {
            val rotated = ImageProcessor.rotateBitmap(working, 90f)
            _signatureState.update {
                it.copy(workingBitmap = rotated, lastExportResult = null, isSaved = false)
            }
            runSignatureClean(immediate = true)
        }
    }

    fun updateSignatureThreshold(value: Float) {
        _signatureState.update {
            it.copy(threshold = value, lastExportResult = null, isSaved = false, showOriginal = false)
        }
        runSignatureClean(immediate = false)
    }

    fun updateSignatureWhiteness(value: Float) {
        _signatureState.update {
            it.copy(whitenessBoost = value, lastExportResult = null, isSaved = false, showOriginal = false)
        }
        runSignatureClean(immediate = false)
    }

    fun updateSignatureInkTone(tone: InkTone) {
        _signatureState.update {
            it.copy(inkTone = tone, lastExportResult = null, isSaved = false, showOriginal = false)
        }
        runSignatureClean(immediate = true)
    }

    fun toggleSignatureCompare(showOriginal: Boolean) {
        _signatureState.update { it.copy(showOriginal = showOriginal) }
    }

    fun setShowSigCustomDialog(show: Boolean) {
        _signatureState.update { it.copy(showCustomDimDialog = show) }
    }

    private fun runSignatureClean(immediate: Boolean) {
        signatureCleanJob?.cancel()
        signatureCleanJob = viewModelScope.launch {
            if (!immediate) delay(90)
            val state = _signatureState.value
            val working = state.workingBitmap ?: return@launch
            _signatureState.update { it.copy(isProcessing = true) }
            val cleaned = ImageProcessor.cleanSignature(
                source = working,
                threshold = state.threshold,
                whitenessBoost = state.whitenessBoost,
                inkTone = state.inkTone,
            )
            _signatureState.update { it.copy(cleanedBitmap = cleaned, isProcessing = false) }
        }
    }

    fun exportCleanedSignature(
        title: String,
        widthPx: Int,
        heightPx: Int,
        minKb: Int,
        maxKb: Int,
        targetKb: Int,
        format: OutputFormat,
        successMsg: String,
        failMsg: String,
    ) {
        val state = _signatureState.value
        val cleaned = state.cleanedBitmap ?: return
        val ctx = getApplication<Application>()
        _signatureState.update { it.copy(isExporting = true, isSaved = false) }
        viewModelScope.launch {
            val canvasBmp = ImageProcessor.fitOnWhiteCanvas(cleaned, widthPx, heightPx, paddingFraction = 0.05f)
            val result = ImageProcessor.compressToExactKb(
                bitmap = canvasBmp,
                minKb = minKb,
                maxKb = maxKb,
                targetKb = targetKb,
                format = format,
                originalBytes = state.originalBytes,
                originalWidth = state.workingBitmap?.width ?: cleaned.width,
                originalHeight = state.workingBitmap?.height ?: cleaned.height,
            )
            val fileName = StorageHelper.buildFileName("sig_${title.take(12)}", format)
            val saved = StorageHelper.saveExport(ctx, result.bytes, fileName, format)
            if (saved != null) {
                repository.recordExport(
                    ExportRecord(
                        fileName = saved.fileName,
                        presetTitle = title,
                        internalPath = saved.internalFile.absolutePath,
                        publicUriString = saved.publicUri?.toString().orEmpty(),
                        format = format.label,
                        widthPx = widthPx,
                        heightPx = heightPx,
                        sizeBytes = result.bytes.size.toLong(),
                    ),
                )
                _signatureState.update {
                    it.copy(
                        isExporting = false,
                        lastExportResult = result,
                        lastExportTitle = title,
                        lastSavedFileName = saved.fileName,
                        isSaved = true,
                    )
                }
                _toastEvent.value = successMsg
            } else {
                _signatureState.update {
                    it.copy(
                        isExporting = false,
                        lastExportResult = result,
                        lastExportTitle = title,
                        isSaved = false,
                    )
                }
                _toastEvent.value = failMsg
            }
        }
    }

    fun shareCleanedSignature(chooserTitle: String) {
        val state = _signatureState.value
        val res = state.lastExportResult ?: return
        val ctx = getApplication<Application>()
        val name = state.lastSavedFileName ?: StorageHelper.buildFileName("signature", res.format)
        StorageHelper.shareTempBytes(ctx, res.bytes, name, res.format.mimeType, chooserTitle)
    }

    fun copyCleanedSignature(successMsg: String, failMsg: String) {
        val state = _signatureState.value
        val res = state.lastExportResult ?: return
        val ctx = getApplication<Application>()
        val name = state.lastSavedFileName ?: StorageHelper.buildFileName("signature", res.format)
        val ok = StorageHelper.copyTempBytesToClipboard(ctx, res.bytes, name, state.lastExportTitle.ifBlank { "Signature" })
        _toastEvent.value = if (ok) successMsg else failMsg
    }

    fun clearSignature() {
        _signatureState.value = SignatureUiState()
    }

    // ---- Document PDF Tool ----

    fun addPdfPages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val newItems = uris.map { uri ->
                val thumb = ImageProcessor.decodeSampledBitmap(ctx, uri, maxDimension = 320)
                PdfPageItem(id = nextPdfPageId++, uri = uri, thumbnail = thumb)
            }
            _pdfState.update {
                it.copy(
                    pages = it.pages + newItems,
                    result = null,
                    isSaved = false,
                )
            }
        }
    }

    fun movePdfPage(index: Int, delta: Int) {
        _pdfState.update { state ->
            val list = state.pages.toMutableList()
            val targetIdx = index + delta
            if (index !in list.indices || targetIdx !in list.indices) return@update state
            val item = list.removeAt(index)
            list.add(targetIdx, item)
            state.copy(pages = list, result = null, isSaved = false)
        }
    }

    fun removePdfPage(id: Long) {
        _pdfState.update { state ->
            state.copy(
                pages = state.pages.filterNot { it.id == id },
                result = null,
                isSaved = false,
            )
        }
    }

    fun setPdfTargetKb(kb: Int) {
        _pdfState.update { it.copy(targetKb = kb, result = null, isSaved = false) }
    }

    fun buildPdf() {
        val state = _pdfState.value
        if (state.pages.isEmpty()) return
        val ctx = getApplication<Application>()
        _pdfState.update { it.copy(isBuilding = true, isSaved = false) }
        viewModelScope.launch {
            val result = PdfEngine.buildCompressedPdf(
                context = ctx,
                imageUris = state.pages.map { it.uri },
                targetMaxKb = state.targetKb,
            )
            _pdfState.update { it.copy(isBuilding = false, result = result) }
        }
    }

    fun savePdfResult(successMsg: String, failMsg: String) {
        val state = _pdfState.value
        val res = state.result ?: return
        if (state.isSaved) return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val fileName = StorageHelper.buildFileName("doc_${res.pageCount}p_${res.targetKb}kb", OutputFormat.PDF)
            val saved = StorageHelper.saveExport(ctx, res.bytes, fileName, OutputFormat.PDF)
            if (saved != null) {
                repository.recordExport(
                    ExportRecord(
                        fileName = saved.fileName,
                        presetTitle = "PDF (${res.pageCount} pg, <${res.targetKb} KB)",
                        internalPath = saved.internalFile.absolutePath,
                        publicUriString = saved.publicUri?.toString().orEmpty(),
                        format = OutputFormat.PDF.label,
                        widthPx = 595,
                        heightPx = 842,
                        sizeBytes = res.bytes.size.toLong(),
                    ),
                )
                _pdfState.update { it.copy(isSaved = true, savedFileName = saved.fileName) }
                _toastEvent.value = successMsg
            } else {
                _toastEvent.value = failMsg
            }
        }
    }

    fun sharePdfResult(chooserTitle: String) {
        val state = _pdfState.value
        val res = state.result ?: return
        val ctx = getApplication<Application>()
        val name = state.savedFileName ?: StorageHelper.buildFileName("document", OutputFormat.PDF)
        StorageHelper.shareTempBytes(ctx, res.bytes, name, OutputFormat.PDF.mimeType, chooserTitle)
    }

    fun copyPdfResult(successMsg: String, failMsg: String) {
        val state = _pdfState.value
        val res = state.result ?: return
        val ctx = getApplication<Application>()
        val name = state.savedFileName ?: StorageHelper.buildFileName("document", OutputFormat.PDF)
        val ok = StorageHelper.copyTempBytesToClipboard(ctx, res.bytes, name, "SizeMitra PDF")
        _toastEvent.value = if (ok) successMsg else failMsg
    }

    // ---- Custom Resize ----

    fun loadCustomImage(uri: Uri) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val sizeBytes = ImageProcessor.queryFileSizeBytes(ctx, uri)
            val bmp = ImageProcessor.decodeSampledBitmap(ctx, uri, maxDimension = 1800)
            _customState.update { state ->
                val wPx = bmp?.width ?: 300
                val hPx = bmp?.height ?: 400
                state.copy(
                    sourceUri = uri,
                    originalBitmap = bmp,
                    originalBytes = sizeBytes,
                    originalWidth = wPx,
                    originalHeight = hPx,
                    errorMsg = null,
                )
            }
        }
    }

    fun updateCustomUnit(newUnit: DimensionUnit) {
        _customState.update { state ->
            val oldUnit = state.unit
            if (oldUnit == newUnit) return@update state
            val wVal = state.widthInput.toDoubleOrNull()
            val hVal = state.heightInput.toDoubleOrNull()
            val newW = if (wVal != null && wVal > 0) {
                val px = oldUnit.toPixels(wVal)
                formatUnitValue(newUnit.fromPixels(px), newUnit)
            } else state.widthInput
            val newH = if (hVal != null && hVal > 0) {
                val px = oldUnit.toPixels(hVal)
                formatUnitValue(newUnit.fromPixels(px), newUnit)
            } else state.heightInput
            state.copy(unit = newUnit, widthInput = newW, heightInput = newH, errorMsg = null)
        }
    }

    private fun formatUnitValue(v: Double, unit: DimensionUnit): String =
        if (unit == DimensionUnit.PX) v.toInt().toString()
        else String.format(java.util.Locale.US, "%.2f", v)

    fun updateCustomWidth(value: String) {
        _customState.update { state ->
            val filtered = value.filter { it.isDigit() || it == '.' }
            if (state.lockAspect && state.originalWidth > 0 && state.originalHeight > 0) {
                val wNum = filtered.toDoubleOrNull()
                if (wNum != null && wNum > 0) {
                    val hCalc = wNum * (state.originalHeight.toDouble() / state.originalWidth.toDouble())
                    return@update state.copy(
                        widthInput = filtered,
                        heightInput = formatUnitValue(hCalc, state.unit),
                        errorMsg = null,
                    )
                }
            }
            state.copy(widthInput = filtered, errorMsg = null)
        }
    }

    fun updateCustomHeight(value: String) {
        _customState.update { state ->
            val filtered = value.filter { it.isDigit() || it == '.' }
            if (state.lockAspect && state.originalWidth > 0 && state.originalHeight > 0) {
                val hNum = filtered.toDoubleOrNull()
                if (hNum != null && hNum > 0) {
                    val wCalc = hNum * (state.originalWidth.toDouble() / state.originalHeight.toDouble())
                    return@update state.copy(
                        heightInput = filtered,
                        widthInput = formatUnitValue(wCalc, state.unit),
                        errorMsg = null,
                    )
                }
            }
            state.copy(heightInput = filtered, errorMsg = null)
        }
    }

    fun updateCustomMaxKb(value: String) {
        _customState.update { it.copy(maxKbInput = value.filter { ch -> ch.isDigit() }, errorMsg = null) }
    }

    fun updateCustomFormat(format: OutputFormat) {
        _customState.update { it.copy(format = format) }
    }

    fun toggleCustomLockAspect() {
        _customState.update { it.copy(lockAspect = !it.lockAspect) }
    }

    fun launchCustomCropEditor(invalidMsg: String): Boolean {
        val state = _customState.value
        val uri = state.sourceUri ?: return false
        val wVal = state.widthInput.toDoubleOrNull()
        val hVal = state.heightInput.toDoubleOrNull()
        val maxKb = state.maxKbInput.toIntOrNull()
        if (wVal == null || wVal <= 0 || hVal == null || hVal <= 0 || maxKb == null || maxKb < 2) {
            _customState.update { it.copy(errorMsg = invalidMsg) }
            return false
        }
        val wPx = state.unit.toPixels(wVal).coerceIn(16, 4000)
        val hPx = state.unit.toPixels(hVal).coerceIn(16, 4000)
        val minKb = (maxKb * 0.2).toInt().coerceAtLeast(1)
        val targetKb = (maxKb * 0.78).toInt().coerceIn(minKb, maxKb)

        startCropSession(
            uri = uri,
            target = EditorTarget(
                title = "Custom ${wPx}×${hPx} px",
                widthPx = wPx,
                heightPx = hPx,
                minKb = minKb,
                maxKb = maxKb,
                targetKb = targetKb,
                format = state.format,
                isUnderOnly = true,
                presetId = "custom_${wPx}x$hPx",
            ),
        )
        return true
    }

    // ---- Recent Exports History ----

    fun reShareExport(record: ExportRecord, chooserTitle: String, missingMsg: String) {
        val ctx = getApplication<Application>()
        val file = java.io.File(record.internalPath)
        val mime = when (record.format.uppercase()) {
            "PNG" -> OutputFormat.PNG.mimeType
            "PDF" -> OutputFormat.PDF.mimeType
            else -> OutputFormat.JPG.mimeType
        }
        val ok = StorageHelper.shareFile(ctx, file, mime, chooserTitle)
        if (!ok) _toastEvent.value = missingMsg
    }

    fun copyExportRecord(record: ExportRecord, successImageMsg: String, successPdfMsg: String, missingMsg: String) {
        val ctx = getApplication<Application>()
        val file = java.io.File(record.internalPath)
        val ok = StorageHelper.copyFileToClipboard(ctx, file, record.presetTitle)
        _toastEvent.value = if (ok) {
            if (record.format.equals("PDF", ignoreCase = true)) successPdfMsg else successImageMsg
        } else {
            missingMsg
        }
    }

    fun deleteExportRecord(id: Long) {
        viewModelScope.launch { repository.deleteExport(id) }
    }

    fun clearAllExports() {
        viewModelScope.launch { repository.clearAllExports() }
    }

    fun filteredPresets(): List<PortalPreset> {
        val q = _searchQuery.value.trim().lowercase()
        val f = _presetFilter.value
        return PortalPresetsCatalog.all.filter { p ->
            val matchType = when (f) {
                PresetFilter.ALL -> true
                PresetFilter.PHOTO -> p.type == PresetType.PHOTO
                PresetFilter.SIGNATURE -> p.type == PresetType.SIGNATURE
            }
            val matchQuery = q.isEmpty() ||
                p.portalName.lowercase().contains(q) ||
                p.portalNameMr.lowercase().contains(q) ||
                p.portalNameHi.lowercase().contains(q) ||
                p.keywords.lowercase().contains(q) ||
                p.dimensionLabel().lowercase().contains(q)
            matchType && matchQuery
        }
    }
}
