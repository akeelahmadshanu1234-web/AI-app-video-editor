package com.example.studio.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studio.data.StudioCatalog
import com.example.studio.export.CanvasExporter
import com.example.studio.model.AspectRatioPreset
import com.example.studio.model.CanvasBackground
import com.example.studio.model.CanvasLayer
import com.example.studio.model.EditorDocument
import com.example.studio.model.EditorFontStyle
import com.example.studio.model.EditorToolTab
import com.example.studio.model.ExportFormat
import com.example.studio.model.ImageLayer
import com.example.studio.model.StarterTemplate
import com.example.studio.model.StickerKind
import com.example.studio.model.StickerLayer
import com.example.studio.model.TemplateCategory
import com.example.studio.model.TextLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Immutable
data class ExportSuccessState(
    val uri: Uri?,
    val fileName: String,
    val widthPx: Int,
    val heightPx: Int,
    val format: ExportFormat
)

@Immutable
data class StudioUiState(
    val document: EditorDocument,
    val selectedLayerId: String? = null,
    val activeTab: EditorToolTab = EditorToolTab.TEMPLATES,
    val selectedTemplateCategory: TemplateCategory = TemplateCategory.ALL,
    val activeTemplateId: String = "tpl_gaming_clutch",
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val decodedBitmaps: Map<String, Bitmap> = emptyMap(),
    val isExporting: Boolean = false,
    val exportSuccess: ExportSuccessState? = null,
    val statusMessage: String? = null
) {
    val selectedLayer: CanvasLayer?
        get() = document.layers.firstOrNull { it.id == selectedLayerId }

    val selectedLayerIndex: Int
        get() = document.layers.indexOfFirst { it.id == selectedLayerId }
}

class EditorViewModel : ViewModel() {

    private val initialTemplate = StudioCatalog.starterTemplates.first()

    private val _uiState = MutableStateFlow(
        StudioUiState(
            document = EditorDocument(
                canvasWidthPx = initialTemplate.aspectPreset.widthPx,
                canvasHeightPx = initialTemplate.aspectPreset.heightPx,
                aspectPreset = initialTemplate.aspectPreset,
                background = initialTemplate.background,
                overlayDimAlpha = initialTemplate.overlayDimAlpha,
                layers = initialTemplate.layers
            ),
            selectedLayerId = initialTemplate.layers.firstOrNull { it is TextLayer }?.id,
            activeTemplateId = initialTemplate.id
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<EditorDocument>()
    private val redoStack = ArrayDeque<EditorDocument>()
    private var transformSessionSnapshot: EditorDocument? = null
    private val maxHistory = 35

    private fun pushUndoSnapshot(snapshot: EditorDocument) {
        if (undoStack.lastOrNull() == snapshot) return
        if (undoStack.size >= maxHistory) {
            undoStack.removeFirst()
        }
        undoStack.addLast(snapshot)
        redoStack.clear()
    }

    private fun commitDocumentChange(
        recordUndo: Boolean = true,
        newSelectedId: String? = _uiState.value.selectedLayerId,
        transform: (EditorDocument) -> EditorDocument
    ) {
        val current = _uiState.value
        val updatedDoc = transform(current.document)
        if (updatedDoc == current.document && newSelectedId == current.selectedLayerId) return
        if (recordUndo && updatedDoc != current.document) {
            pushUndoSnapshot(current.document)
        }
        val validSelection = newSelectedId?.takeIf { id -> updatedDoc.layers.any { it.id == id } }
        _uiState.update {
            it.copy(
                document = updatedDoc,
                selectedLayerId = validSelection,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun beginTransformSession() {
        if (transformSessionSnapshot == null) {
            transformSessionSnapshot = _uiState.value.document
        }
    }

    fun endTransformSession() {
        val snap = transformSessionSnapshot ?: return
        transformSessionSnapshot = null
        val currentDoc = _uiState.value.document
        if (snap != currentDoc) {
            pushUndoSnapshot(snap)
            _uiState.update {
                it.copy(
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val previous = undoStack.removeLast()
        redoStack.addLast(_uiState.value.document)
        val validSelection = _uiState.value.selectedLayerId?.takeIf { id ->
            previous.layers.any { it.id == id }
        }
        _uiState.update {
            it.copy(
                document = previous,
                selectedLayerId = validSelection,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(_uiState.value.document)
        val validSelection = _uiState.value.selectedLayerId?.takeIf { id ->
            next.layers.any { it.id == id }
        }
        _uiState.update {
            it.copy(
                document = next,
                selectedLayerId = validSelection,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun selectTab(tab: EditorToolTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectTemplateCategory(category: TemplateCategory) {
        _uiState.update { it.copy(selectedTemplateCategory = category) }
    }

    fun applyTemplate(template: StarterTemplate) {
        val clonedLayers = template.layers.map { layer ->
            when (layer) {
                is TextLayer -> layer.copy(id = UUID.randomUUID().toString())
                is StickerLayer -> layer.copy(id = UUID.randomUUID().toString())
                is ImageLayer -> layer.copy(id = UUID.randomUUID().toString())
            }
        }
        val primaryTextId = clonedLayers.firstOrNull { it is TextLayer }?.id
            ?: clonedLayers.lastOrNull()?.id
        commitDocumentChange(recordUndo = true, newSelectedId = primaryTextId) {
            EditorDocument(
                canvasWidthPx = template.aspectPreset.widthPx,
                canvasHeightPx = template.aspectPreset.heightPx,
                aspectPreset = template.aspectPreset,
                background = template.background,
                overlayDimAlpha = template.overlayDimAlpha,
                layers = clonedLayers
            )
        }
        _uiState.update { it.copy(activeTemplateId = template.id) }
    }

    fun applyCloudDocument(cloudDoc: EditorDocument, title: String) {
        val clonedLayers = cloudDoc.layers.map { layer ->
            when (layer) {
                is TextLayer -> layer.copy(id = UUID.randomUUID().toString())
                is StickerLayer -> layer.copy(id = UUID.randomUUID().toString())
                is ImageLayer -> layer.copy(id = UUID.randomUUID().toString())
            }
        }
        val primaryId = clonedLayers.firstOrNull { it is TextLayer }?.id
            ?: clonedLayers.lastOrNull()?.id
        commitDocumentChange(recordUndo = true, newSelectedId = primaryId) {
            cloudDoc.copy(layers = clonedLayers)
        }
        showMessage("Loaded \"$title\" from Cloud")
    }

    fun setAspectPreset(preset: AspectRatioPreset) {
        if (preset == AspectRatioPreset.CUSTOM) return
        commitDocumentChange(recordUndo = true) { doc ->
            doc.copy(
                canvasWidthPx = preset.widthPx,
                canvasHeightPx = preset.heightPx,
                aspectPreset = preset
            )
        }
    }

    fun setCustomDimensions(widthPx: Int, heightPx: Int) {
        val safeW = widthPx.coerceIn(320, 3840)
        val safeH = heightPx.coerceIn(320, 3840)
        commitDocumentChange(recordUndo = true) { doc ->
            doc.copy(
                canvasWidthPx = safeW,
                canvasHeightPx = safeH,
                aspectPreset = AspectRatioPreset.CUSTOM
            )
        }
    }

    fun selectLayer(layerId: String?) {
        _uiState.update { it.copy(selectedLayerId = layerId) }
    }

    fun updateLayerTransform(
        layerId: String,
        xFraction: Float,
        yFraction: Float,
        scale: Float,
        rotation: Float
    ) {
        commitDocumentChange(recordUndo = false, newSelectedId = layerId) { doc ->
            doc.copy(
                layers = doc.layers.map { layer ->
                    if (layer.id == layerId) {
                        layer.withTransform(
                            xFraction = xFraction,
                            yFraction = yFraction,
                            scale = scale,
                            rotation = rotation
                        )
                    } else {
                        layer
                    }
                }
            )
        }
    }

    fun updateSelectedLayerOpacity(opacity: Float) {
        val targetId = _uiState.value.selectedLayerId ?: return
        commitDocumentChange(recordUndo = false) { doc ->
            doc.copy(
                layers = doc.layers.map {
                    if (it.id == targetId) it.withOpacity(opacity) else it
                }
            )
        }
    }

    fun bringSelectedForward() {
        val targetId = _uiState.value.selectedLayerId ?: return
        commitDocumentChange(recordUndo = true) { doc ->
            val index = doc.layers.indexOfFirst { it.id == targetId }
            if (index == -1 || index >= doc.layers.lastIndex) return@commitDocumentChange doc
            val mutable = doc.layers.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(index + 1, item)
            doc.copy(layers = mutable)
        }
    }

    fun sendSelectedBackward() {
        val targetId = _uiState.value.selectedLayerId ?: return
        commitDocumentChange(recordUndo = true) { doc ->
            val index = doc.layers.indexOfFirst { it.id == targetId }
            if (index <= 0) return@commitDocumentChange doc
            val mutable = doc.layers.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(index - 1, item)
            doc.copy(layers = mutable)
        }
    }

    fun duplicateSelectedLayer() {
        val selected = _uiState.value.selectedLayer ?: return
        val copy = selected.duplicateWithOffset()
        commitDocumentChange(recordUndo = true, newSelectedId = copy.id) { doc ->
            val index = doc.layers.indexOfFirst { it.id == selected.id }
            val mutable = doc.layers.toMutableList()
            if (index >= 0) {
                mutable.add(index + 1, copy)
            } else {
                mutable.add(copy)
            }
            doc.copy(layers = mutable)
        }
    }

    fun deleteSelectedLayer() {
        val targetId = _uiState.value.selectedLayerId ?: return
        commitDocumentChange(recordUndo = true, newSelectedId = null) { doc ->
            doc.copy(layers = doc.layers.filterNot { it.id == targetId })
        }
    }

    fun deleteLayerById(layerId: String) {
        val nextSel = if (_uiState.value.selectedLayerId == layerId) null else _uiState.value.selectedLayerId
        commitDocumentChange(recordUndo = true, newSelectedId = nextSel) { doc ->
            doc.copy(layers = doc.layers.filterNot { it.id == layerId })
        }
    }

    fun addTextLayer(initialText: String = "NEW HEADLINE") {
        val newLayer = TextLayer(
            name = initialText.take(16).ifBlank { "Headline" },
            text = initialText,
            xFraction = 0.5f,
            yFraction = 0.5f,
            fontStyle = EditorFontStyle.ANTON,
            fontSizeSp = 70f,
            textColor = Color.White,
            strokeEnabled = true,
            strokeColor = Color(0xFF0A0C12),
            strokeWidth = 7f,
            shadowEnabled = true
        )
        commitDocumentChange(recordUndo = true, newSelectedId = newLayer.id) { doc ->
            doc.copy(layers = doc.layers + newLayer)
        }
        _uiState.update { it.copy(activeTab = EditorToolTab.TEXT) }
    }

    fun updateSelectedTextLayer(recordUndo: Boolean = true, transform: (TextLayer) -> TextLayer) {
        val targetId = _uiState.value.selectedLayerId ?: return
        commitDocumentChange(recordUndo = recordUndo) { doc ->
            doc.copy(
                layers = doc.layers.map { layer ->
                    if (layer.id == targetId && layer is TextLayer) {
                        val updated = transform(layer)
                        updated.copy(
                            name = updated.text.lineSequence().firstOrNull()
                                ?.trim()
                                ?.take(18)
                                ?.ifBlank { "Headline" } ?: "Headline"
                        )
                    } else {
                        layer
                    }
                }
            )
        }
    }

    fun addStickerLayer(kind: StickerKind) {
        val (primary, secondary) = when (kind) {
            StickerKind.LIVE_PILL -> Color(0xFFFF2E63) to Color.White
            StickerKind.PLAY_BADGE -> Color(0xFF7C5CFF) to Color.White
            StickerKind.LIGHTNING -> Color(0xFF00E5FF) to Color(0xFFFFD600)
            StickerKind.CROWN -> Color(0xFFFFD600) to Color(0xFFFF8A00)
            StickerKind.FIRE_BADGE -> Color(0xFFFF5484) to Color(0xFFFFC857)
            StickerKind.RECORD_DOT -> Color(0xFFFF3B5C) to Color.White
            StickerKind.ARROW_RIGHT -> Color(0xFF00E5FF) to Color(0xFF7C5CFF)
            else -> Color(0xFF7C5CFF) to Color(0xFF00E5FF)
        }
        val sticker = StickerLayer(
            name = kind.label,
            kind = kind,
            primaryColor = primary,
            secondaryColor = secondary,
            xFraction = 0.5f,
            yFraction = 0.5f,
            scale = 1.0f
        )
        commitDocumentChange(recordUndo = true, newSelectedId = sticker.id) { doc ->
            doc.copy(layers = doc.layers + sticker)
        }
    }

    fun updateSelectedStickerColor(primaryColor: Color) {
        val targetId = _uiState.value.selectedLayerId ?: return
        commitDocumentChange(recordUndo = true) { doc ->
            doc.copy(
                layers = doc.layers.map { layer ->
                    if (layer.id == targetId && layer is StickerLayer) {
                        layer.copy(primaryColor = primaryColor)
                    } else {
                        layer
                    }
                }
            )
        }
    }

    fun toggleSelectedStickerStroke() {
        val targetId = _uiState.value.selectedLayerId ?: return
        commitDocumentChange(recordUndo = true) { doc ->
            doc.copy(
                layers = doc.layers.map { layer ->
                    if (layer.id == targetId && layer is StickerLayer) {
                        layer.copy(hasStroke = !layer.hasStroke)
                    } else {
                        layer
                    }
                }
            )
        }
    }

    fun setBackground(background: CanvasBackground) {
        commitDocumentChange(recordUndo = true) { doc ->
            doc.copy(background = background)
        }
    }

    fun setOverlayDimAlpha(alpha: Float, recordUndo: Boolean = false) {
        commitDocumentChange(recordUndo = recordUndo) { doc ->
            doc.copy(overlayDimAlpha = alpha.coerceIn(0f, 0.78f))
        }
    }

    fun setBackgroundFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bitmap = decodeUriBitmap(context, uri, maxDim = 2048)
            if (bitmap != null) {
                val key = uri.toString()
                _uiState.update { state ->
                    state.copy(decodedBitmaps = state.decodedBitmaps + (key to bitmap))
                }
                setBackground(CanvasBackground.ImageUri(key))
            } else {
                showMessage("Could not load selected photo.")
            }
        }
    }

    fun addImageLayerFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bitmap = decodeUriBitmap(context, uri, maxDim = 1600)
            if (bitmap != null) {
                val key = uri.toString()
                _uiState.update { state ->
                    state.copy(decodedBitmaps = state.decodedBitmaps + (key to bitmap))
                }
                val layer = ImageLayer(
                    name = "Photo Layer",
                    uriString = key,
                    xFraction = 0.5f,
                    yFraction = 0.5f,
                    scale = 1.0f
                )
                commitDocumentChange(recordUndo = true, newSelectedId = layer.id) { doc ->
                    doc.copy(layers = doc.layers + layer)
                }
            } else {
                showMessage("Could not load selected photo.")
            }
        }
    }

    fun setBackgroundFromBitmap(bitmap: Bitmap) {
        val key = "ai_bg_${UUID.randomUUID()}"
        _uiState.update { state ->
            state.copy(decodedBitmaps = state.decodedBitmaps + (key to bitmap))
        }
        setBackground(CanvasBackground.ImageUri(key, "Gemini AI Art"))
    }

    fun addImageLayerFromBitmap(bitmap: Bitmap) {
        val key = "ai_layer_${UUID.randomUUID()}"
        _uiState.update { state ->
            state.copy(decodedBitmaps = state.decodedBitmaps + (key to bitmap))
        }
        val layer = ImageLayer(
            name = "Gemini AI Layer",
            uriString = key,
            xFraction = 0.5f,
            yFraction = 0.5f,
            scale = 1.0f
        )
        commitDocumentChange(recordUndo = true, newSelectedId = layer.id) { doc ->
            doc.copy(layers = doc.layers + layer)
        }
    }

    fun saveAiBitmapToGallery(context: Context, bitmap: Bitmap) {
        viewModelScope.launch {
            val tempDoc = EditorDocument(
                canvasWidthPx = bitmap.width.coerceAtLeast(320),
                canvasHeightPx = bitmap.height.coerceAtLeast(320),
                background = CanvasBackground.ImageUri("ai_save_tmp"),
                overlayDimAlpha = 0f,
                layers = emptyList()
            )
            val result = withContext(Dispatchers.Default) {
                CanvasExporter.exportToGallery(
                    context = context,
                    document = tempDoc,
                    decodedBitmaps = mapOf("ai_save_tmp" to bitmap),
                    format = ExportFormat.PNG,
                    scaleMultiplier = 1
                )
            }
            result.fold(
                onSuccess = { exported ->
                    showMessage("Saved ${exported.fileName} to Pictures/FrameStudio")
                },
                onFailure = { error ->
                    showMessage(error.message ?: "Could not save AI image")
                }
            )
        }
    }

    fun toggleSelectedImageBorder() {
        val targetId = _uiState.value.selectedLayerId ?: return
        commitDocumentChange(recordUndo = true) { doc ->
            doc.copy(
                layers = doc.layers.map { layer ->
                    if (layer.id == targetId && layer is ImageLayer) {
                        layer.copy(borderEnabled = !layer.borderEnabled)
                    } else {
                        layer
                    }
                }
            )
        }
    }

    fun exportDesign(context: Context, format: ExportFormat, scaleMultiplier: Int = 1) {
        if (_uiState.value.isExporting) return
        val doc = _uiState.value.document
        val bitmaps = _uiState.value.decodedBitmaps
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportSuccess = null) }
            val result = withContext(Dispatchers.Default) {
                CanvasExporter.exportToGallery(
                    context = context,
                    document = doc,
                    decodedBitmaps = bitmaps,
                    format = format,
                    scaleMultiplier = scaleMultiplier
                )
            }
            result.fold(
                onSuccess = { exported ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            exportSuccess = ExportSuccessState(
                                uri = exported.uri,
                                fileName = exported.fileName,
                                widthPx = exported.widthPx,
                                heightPx = exported.heightPx,
                                format = format
                            )
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            statusMessage = error.message ?: "Export failed"
                        )
                    }
                }
            )
        }
    }

    fun dismissExportSuccess() {
        _uiState.update { it.copy(exportSuccess = null) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun showMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    private suspend fun decodeUriBitmap(
        context: Context,
        uri: Uri,
        maxDim: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val largest = maxOf(w, h)
                    if (largest > maxDim) {
                        val ratio = maxDim.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (w * ratio).toInt().coerceAtLeast(1),
                            (h * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                var sampleSize = 1
                val largest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                while (largest / sampleSize > maxDim * 2) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            }
        }.getOrNull()
    }
}
