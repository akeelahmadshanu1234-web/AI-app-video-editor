package com.example.studio.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studio.video.ExportedVideoResult
import com.example.studio.video.Media3VideoEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiStudioVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class GeminiImageModelTier(val label: String, val modelId: String, val badge: String) {
    NANO_BANANA("Nano Banana 2.1", "gemini-nano-banana-2.1", "Fast"),
    GEMINI_PRO("Gemini 3 Pro Image", "gemini-3-pro-image", "Pro")
}

enum class AiAspectOption(
    val label: String,
    val sdkRatio: AspectRatio,
    val widthPx: Int,
    val heightPx: Int
) {
    RATIO_16_9("16:9", AspectRatio.LANDSCAPE_16x9, 1280, 720),
    RATIO_1_1("1:1", AspectRatio.SQUARE_1x1, 1080, 1080),
    RATIO_9_16("9:16", AspectRatio.PORTRAIT_9x16, 720, 1280)
}

enum class GeminiSubMode(val label: String) {
    AI_IMAGE("AI Image"),
    AI_VIDEO("AI Video")
}

sealed interface AiImageUiState {
    data object Idle : AiImageUiState
    data object Loading : AiImageUiState
    data class Success(val bitmap: Bitmap, val promptUsed: String) : AiImageUiState
    data class Error(val message: String) : AiImageUiState
}

sealed interface AiVideoUiState {
    data object Idle : AiVideoUiState
    data object GeneratingStoryboard : AiVideoUiState
    data class GeneratingSceneImage(val currentScene: Int, val totalScenes: Int, val sceneCaption: String) : AiVideoUiState
    data class RenderingMp4(val progressPercent: Int) : AiVideoUiState
    data class Success(
        val exported: ExportedVideoResult,
        val videoTitle: String,
        val scenes: List<Pair<Bitmap, String>>
    ) : AiVideoUiState
    data class Error(val message: String) : AiVideoUiState
}

@Immutable
data class GeminiStudioUiState(
    val subMode: GeminiSubMode = GeminiSubMode.AI_IMAGE,
    val selectedModelTier: GeminiImageModelTier = GeminiImageModelTier.GEMINI_PRO,
    val selectedAspect: AiAspectOption = AiAspectOption.RATIO_16_9,
    val imagePrompt: String = "",
    val referenceBitmap: Bitmap? = null,
    val imageState: AiImageUiState = AiImageUiState.Idle,
    val videoPrompt: String = "",
    val sceneCount: Int = 2,
    val videoState: AiVideoUiState = AiVideoUiState.Idle
)

class GeminiStudioViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GeminiStudioUiState())
    val uiState: StateFlow<GeminiStudioUiState> = _uiState.asStateFlow()

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "videoTitle" to Schema.string(description = "Catchy short title for the video"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "visualPrompt" to Schema.string(
                            description = "Rich detailed image generation prompt with lighting, style, and camera framing, no text"
                        ),
                        "captionText" to Schema.string(
                            description = "Short punchy 3 to 6 word on-screen title caption"
                        )
                    )
                ),
                description = "Sequential visual scenes for the short video"
            )
        )
    )

    private fun storyboardConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = storyboardSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStoryboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = storyboardConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStoryboardModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = storyboardConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun buildImageModel(
        tier: GeminiImageModelTier,
        aspect: AiAspectOption
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = tier.modelId,
        generationConfig = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspect.sdkRatio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
    )

    fun selectSubMode(mode: GeminiSubMode) {
        _uiState.update { it.copy(subMode = mode) }
    }

    fun selectModelTier(tier: GeminiImageModelTier) {
        _uiState.update { it.copy(selectedModelTier = tier) }
    }

    fun selectAspect(aspect: AiAspectOption) {
        _uiState.update { it.copy(selectedAspect = aspect) }
    }

    fun updateImagePrompt(prompt: String) {
        _uiState.update { it.copy(imagePrompt = prompt) }
    }

    fun updateVideoPrompt(prompt: String) {
        _uiState.update { it.copy(videoPrompt = prompt) }
    }

    fun updateSceneCount(count: Int) {
        _uiState.update { it.copy(sceneCount = count.coerceIn(2, 3)) }
    }

    fun setReferenceBitmap(bitmap: Bitmap?) {
        _uiState.update { it.copy(referenceBitmap = bitmap) }
    }

    fun generateAiImage() {
        val current = _uiState.value
        val prompt = current.imagePrompt.trim()
        if (prompt.isBlank()) {
            _uiState.update { it.copy(imageState = AiImageUiState.Error("Please enter an image prompt first.")) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(imageState = AiImageUiState.Loading) }
            try {
                val model = buildImageModel(current.selectedModelTier, current.selectedAspect)
                val refBmp = current.referenceBitmap
                val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                    val response = if (refBmp != null) {
                        model.generateContent(
                            content {
                                image(refBmp)
                                text(prompt)
                            }
                        )
                    } else {
                        model.generateContent(prompt)
                    }
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()?.image
                }

                if (bitmap != null) {
                    _uiState.update {
                        it.copy(imageState = AiImageUiState.Success(bitmap, prompt))
                    }
                } else {
                    _uiState.update {
                        it.copy(imageState = AiImageUiState.Error("No image was returned by Gemini."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _uiState.update {
                    it.copy(imageState = AiImageUiState.Error("Image generation timed out after 60 seconds."))
                }
            } catch (e: QuotaExceededException) {
                _uiState.update {
                    it.copy(imageState = AiImageUiState.Error("Gemini quota exceeded. Please try again shortly."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini AI image generation failed", e)
                _uiState.update {
                    it.copy(
                        imageState = AiImageUiState.Error(
                            e.localizedMessage ?: "Gemini image generation failed."
                        )
                    )
                }
            }
        }
    }

    fun generateAiVideo(context: Context) {
        val current = _uiState.value
        val prompt = current.videoPrompt.trim()
        if (prompt.isBlank()) {
            _uiState.update { it.copy(videoState = AiVideoUiState.Error("Please enter a video concept prompt first.")) }
            return
        }

        val count = current.sceneCount
        val aspect = current.selectedAspect
        val tier = current.selectedModelTier

        viewModelScope.launch {
            _uiState.update { it.copy(videoState = AiVideoUiState.GeneratingStoryboard) }
            try {
                // Step 1: Generate structured storyboard via Gemini 4 Hydrogen + fallback
                val storyboardJson = runWithFallback(primaryStoryboardModel, fallbackStoryboardModel) { model ->
                    val sb = StringBuilder()
                    val instruction =
                        "Create a $count-scene cinematic short video storyboard for: \"$prompt\". " +
                            "Each scene needs a vivid visualPrompt (no text inside image, photographic or cinematic art style) " +
                            "and a punchy 3-5 word captionText."
                    model.generateContentStream(instruction).collect { chunk ->
                        sb.append(chunk.text.orEmpty())
                    }
                    sb.toString()
                }

                if (storyboardJson.isBlank()) {
                    _uiState.update {
                        it.copy(videoState = AiVideoUiState.Error("Gemini returned an empty storyboard."))
                    }
                    return@launch
                }

                val root = JSONObject(storyboardJson)
                val videoTitle = root.optString("videoTitle", "Gemini AI Reel")
                val scenesArray = root.getJSONArray("scenes")
                val parsedScenes = (0 until scenesArray.length()).take(count).map { idx ->
                    val obj = scenesArray.getJSONObject(idx)
                    obj.getString("visualPrompt") to obj.optString("captionText", "")
                }

                if (parsedScenes.isEmpty()) {
                    _uiState.update {
                        it.copy(videoState = AiVideoUiState.Error("No video scenes were generated."))
                    }
                    return@launch
                }

                // Step 2: Generate each scene frame using Gemini Image model
                val imageModel = buildImageModel(tier, aspect)
                val renderedScenes = mutableListOf<Pair<Bitmap, String>>()

                parsedScenes.forEachIndexed { idx, (visualPrompt, caption) ->
                    _uiState.update {
                        it.copy(
                            videoState = AiVideoUiState.GeneratingSceneImage(
                                currentScene = idx + 1,
                                totalScenes = parsedScenes.size,
                                sceneCaption = caption
                            )
                        )
                    }
                    val bmp = withTimeout(IMAGE_TIMEOUT_MS) {
                        val response = imageModel.generateContent(visualPrompt)
                        response.candidates.firstOrNull()
                            ?.content?.parts?.filterIsInstance<ImagePart>()
                            ?.firstOrNull()?.image
                    } ?: throw IllegalStateException("Gemini returned no image for scene ${idx + 1}.")

                    renderedScenes.add(bmp to caption)
                }

                // Step 3: Compile real MP4 video with Media3 Transformer
                _uiState.update { it.copy(videoState = AiVideoUiState.RenderingMp4(0)) }
                val exported = Media3VideoEngine.compileAiSlideshowVideo(
                    context = context,
                    scenes = renderedScenes,
                    targetWidth = aspect.widthPx,
                    targetHeight = aspect.heightPx,
                    onProgress = { pct ->
                        _uiState.update { it.copy(videoState = AiVideoUiState.RenderingMp4(pct)) }
                    }
                )

                _uiState.update {
                    it.copy(
                        videoState = AiVideoUiState.Success(
                            exported = exported,
                            videoTitle = videoTitle,
                            scenes = renderedScenes
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI video generation timed out", e)
                _uiState.update {
                    it.copy(videoState = AiVideoUiState.Error("Gemini AI video generation timed out. Please try again."))
                }
            } catch (e: QuotaExceededException) {
                _uiState.update {
                    it.copy(videoState = AiVideoUiState.Error("Gemini quota exceeded. Please try again later."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI video generation failed", e)
                _uiState.update {
                    it.copy(
                        videoState = AiVideoUiState.Error(
                            e.localizedMessage ?: "AI video generation failed."
                        )
                    )
                }
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
