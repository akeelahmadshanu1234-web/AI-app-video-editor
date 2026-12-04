package com.example.studio.video

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "VideoEditorVM"

enum class VideoToolTab(val label: String) {
    TRIM("Trim & Audio"),
    FILTERS("Filters"),
    TEXT("Text Overlay")
}

sealed interface VideoExportState {
    data object Idle : VideoExportState
    data class Exporting(val progressPercent: Int) : VideoExportState
    data class Success(val result: ExportedVideoResult) : VideoExportState
    data class Error(val message: String) : VideoExportState
}

@Immutable
data class VideoEditorUiState(
    val sourceUri: Uri? = null,
    val durationMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val muteAudio: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val filterPreset: VideoFilterPreset = VideoFilterPreset.ORIGINAL,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val overlayText: String = "",
    val overlayColor: Color = Color.White,
    val overlayPosition: VideoOverlayPosition = VideoOverlayPosition.BOTTOM,
    val activeToolTab: VideoToolTab = VideoToolTab.TRIM,
    val exportState: VideoExportState = VideoExportState.Idle
)

class VideoEditorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(VideoEditorUiState())
    val uiState: StateFlow<VideoEditorUiState> = _uiState.asStateFlow()

    fun loadVideoUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val duration = withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(context, uri)
                    val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    retriever.release()
                    durStr?.toLongOrNull() ?: 10_000L
                }.getOrDefault(10_000L)
            }.coerceAtLeast(1000L)

            _uiState.update {
                VideoEditorUiState(
                    sourceUri = uri,
                    durationMs = duration,
                    trimStartMs = 0L,
                    trimEndMs = duration
                )
            }
        }
    }

    fun selectToolTab(tab: VideoToolTab) {
        _uiState.update { it.copy(activeToolTab = tab) }
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        val dur = _uiState.value.durationMs.coerceAtLeast(1000L)
        val safeStart = startMs.coerceIn(0L, (dur - 500L).coerceAtLeast(0L))
        val safeEnd = endMs.coerceIn((safeStart + 500L).coerceAtMost(dur), dur)
        _uiState.update {
            it.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
        }
    }

    fun toggleMuteAudio() {
        _uiState.update { it.copy(muteAudio = !it.muteAudio) }
    }

    fun setPlaybackSpeed(speed: Float) {
        _uiState.update { it.copy(playbackSpeed = speed) }
    }

    fun rotate90() {
        _uiState.update {
            it.copy(rotationDegrees = (it.rotationDegrees + 90f) % 360f)
        }
    }

    fun selectFilter(preset: VideoFilterPreset) {
        _uiState.update { it.copy(filterPreset = preset) }
    }

    fun setBrightness(value: Float) {
        _uiState.update { it.copy(brightness = value.coerceIn(-0.4f, 0.4f)) }
    }

    fun setContrast(value: Float) {
        _uiState.update { it.copy(contrast = value.coerceIn(-0.4f, 0.5f)) }
    }

    fun updateOverlayText(text: String) {
        _uiState.update { it.copy(overlayText = text) }
    }

    fun updateOverlayColor(color: Color) {
        _uiState.update { it.copy(overlayColor = color) }
    }

    fun updateOverlayPosition(position: VideoOverlayPosition) {
        _uiState.update { it.copy(overlayPosition = position) }
    }

    fun exportVideo(context: Context) {
        val current = _uiState.value
        val uri = current.sourceUri ?: return
        if (current.exportState is VideoExportState.Exporting) return

        val config = VideoEditConfig(
            sourceUri = uri,
            startMs = current.trimStartMs,
            endMs = current.trimEndMs,
            muteAudio = current.muteAudio,
            rotationDegrees = current.rotationDegrees,
            filterPreset = current.filterPreset,
            brightness = current.brightness,
            contrast = current.contrast,
            overlayText = current.overlayText,
            overlayColor = current.overlayColor,
            overlayPosition = current.overlayPosition
        )

        viewModelScope.launch {
            _uiState.update { it.copy(exportState = VideoExportState.Exporting(0)) }
            try {
                val result = Media3VideoEngine.exportEditedVideo(
                    context = context,
                    config = config,
                    onProgress = { pct ->
                        _uiState.update { it.copy(exportState = VideoExportState.Exporting(pct)) }
                    }
                )
                _uiState.update { it.copy(exportState = VideoExportState.Success(result)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video export failed", e)
                _uiState.update {
                    it.copy(
                        exportState = VideoExportState.Error(
                            e.localizedMessage ?: "Video export failed."
                        )
                    )
                }
            }
        }
    }

    fun dismissExportDialog() {
        _uiState.update { it.copy(exportState = VideoExportState.Idle) }
    }
}
