package com.example.studio.video

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class VideoFilterPreset(val label: String) {
    ORIGINAL("Original"),
    CINEMA("Cinema"),
    VIVID("Vivid"),
    WARM("Warm"),
    COOL("Cool"),
    NOIR("Noir B&W")
}

enum class VideoOverlayPosition(val label: String, val yNdc: Float) {
    TOP("Top", 0.72f),
    CENTER("Center", 0f),
    BOTTOM("Bottom", -0.72f)
}

data class VideoEditConfig(
    val sourceUri: Uri,
    val startMs: Long,
    val endMs: Long,
    val muteAudio: Boolean,
    val rotationDegrees: Float,
    val filterPreset: VideoFilterPreset,
    val brightness: Float, // -0.4f..0.4f
    val contrast: Float,   // -0.4f..0.5f
    val overlayText: String,
    val overlayColor: androidx.compose.ui.graphics.Color,
    val overlayPosition: VideoOverlayPosition
)

data class ExportedVideoResult(
    val shareUri: Uri,
    val galleryUri: Uri,
    val fileName: String
)

@OptIn(UnstableApi::class)
object Media3VideoEngine {

    fun buildPreviewVideoEffects(
        filterPreset: VideoFilterPreset,
        brightness: Float,
        contrast: Float,
        rotationDegrees: Float
    ): List<Effect> {
        val effects = mutableListOf<Effect>()
        if (rotationDegrees % 360f != 0f) {
            effects.add(
                ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees(rotationDegrees)
                    .build()
            )
        }
        when (filterPreset) {
            VideoFilterPreset.ORIGINAL -> Unit
            VideoFilterPreset.CINEMA -> {
                effects.add(Contrast(0.18f))
                effects.add(HslAdjustment.Builder().adjustSaturation(-12f).build())
            }
            VideoFilterPreset.VIVID -> {
                effects.add(HslAdjustment.Builder().adjustSaturation(38f).build())
                effects.add(Contrast(0.12f))
            }
            VideoFilterPreset.WARM -> {
                effects.add(HslAdjustment.Builder().adjustHue(12f).adjustSaturation(18f).build())
            }
            VideoFilterPreset.COOL -> {
                effects.add(HslAdjustment.Builder().adjustHue(-16f).adjustSaturation(15f).build())
            }
            VideoFilterPreset.NOIR -> {
                effects.add(RgbFilter.createGrayscaleFilter())
                effects.add(Contrast(0.24f))
            }
        }
        if (brightness != 0f) {
            effects.add(Brightness(brightness.coerceIn(-0.6f, 0.6f)))
        }
        if (contrast != 0f) {
            effects.add(Contrast(contrast.coerceIn(-0.6f, 0.8f)))
        }
        return effects
    }

    fun buildExportEffects(config: VideoEditConfig): List<Effect> {
        val effects = buildPreviewVideoEffects(
            filterPreset = config.filterPreset,
            brightness = config.brightness,
            contrast = config.contrast,
            rotationDegrees = config.rotationDegrees
        ).toMutableList()

        if (config.overlayText.isNotBlank()) {
            val bmp = createTextOverlayBitmap(
                text = config.overlayText,
                textColorArgb = config.overlayColor.toArgb()
            )
            val settings = StaticOverlaySettings.Builder()
                .setOverlayFrameAnchor(0f, 0f)
                .setBackgroundFrameAnchor(0f, config.overlayPosition.yNdc)
                .build()
            val overlay = BitmapOverlay.createStaticBitmapOverlay(bmp, settings)
            effects.add(OverlayEffect(listOf(overlay)))
        }
        return effects
    }

    suspend fun exportEditedVideo(
        context: Context,
        config: VideoEditConfig,
        onProgress: (Int) -> Unit
    ): ExportedVideoResult {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "FrameStudio_Video_$timestamp.mp4"
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, fileName)
        if (outFile.exists()) outFile.delete()

        val clipping = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(config.startMs.coerceAtLeast(0L))
            .apply {
                if (config.endMs > config.startMs) {
                    setEndPositionMs(config.endMs)
                }
            }
            .build()

        val mediaItem = MediaItem.Builder()
            .setUri(config.sourceUri)
            .setClippingConfiguration(clipping)
            .build()

        val videoEffects = buildExportEffects(config)
        val editedItem = EditedMediaItem.Builder(mediaItem)
            .setRemoveAudio(config.muteAudio)
            .setEffects(Effects(emptyList(), videoEffects))
            .build()

        runTransformer(context, editedItem = editedItem, composition = null, outFile = outFile, onProgress = onProgress)
        return persistVideoToGallery(context, outFile, fileName)
    }

    suspend fun compileAiSlideshowVideo(
        context: Context,
        scenes: List<Pair<Bitmap, String>>,
        targetWidth: Int,
        targetHeight: Int,
        onProgress: (Int) -> Unit
    ): ExportedVideoResult {
        val sceneDir = File(context.cacheDir, "ai_scenes").apply { mkdirs() }
        val editedItems = withContext(Dispatchers.IO) {
            scenes.mapIndexed { index, (bmp, caption) ->
                val imgFile = File(sceneDir, "scene_${index}_${System.currentTimeMillis()}.png")
                FileOutputStream(imgFile).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                }

                val mediaItem = MediaItem.Builder()
                    .setUri(Uri.fromFile(imgFile))
                    .setImageDurationMs(3000L)
                    .build()

                val zoomDirection = if (index % 2 == 0) 1f else -1f
                val kenBurns = MatrixTransformation { presentationTimeUs ->
                    val progress = (presentationTimeUs / 3_000_000f).coerceIn(0f, 1f)
                    val zoom = if (zoomDirection > 0) {
                        1.0f + progress * 0.14f
                    } else {
                        1.14f - progress * 0.14f
                    }
                    Matrix().apply {
                        postScale(zoom, zoom)
                    }
                }

                val effectsList = mutableListOf<Effect>(
                    Presentation.createForWidthAndHeight(
                        targetWidth,
                        targetHeight,
                        Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                    ),
                    kenBurns
                )

                if (caption.isNotBlank()) {
                    val captionBmp = createTextOverlayBitmap(
                        text = caption,
                        textColorArgb = Color.WHITE
                    )
                    val settings = StaticOverlaySettings.Builder()
                        .setOverlayFrameAnchor(0f, 0f)
                        .setBackgroundFrameAnchor(0f, -0.68f)
                        .build()
                    effectsList.add(
                        OverlayEffect(
                            listOf(BitmapOverlay.createStaticBitmapOverlay(captionBmp, settings))
                        )
                    )
                }

                EditedMediaItem.Builder(mediaItem)
                    .setFrameRate(30)
                    .setEffects(Effects(emptyList(), effectsList))
                    .build()
            }
        }

        val sequence = EditedMediaItemSequence.withVideoFrom(editedItems)
        val composition = Composition.Builder(sequence).build()

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "FrameStudio_AI_$timestamp.mp4"
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, fileName)
        if (outFile.exists()) outFile.delete()

        runTransformer(context, editedItem = null, composition = composition, outFile = outFile, onProgress = onProgress)
        return persistVideoToGallery(context, outFile, fileName)
    }

    private suspend fun runTransformer(
        context: Context,
        editedItem: EditedMediaItem?,
        composition: Composition?,
        outFile: File,
        onProgress: (Int) -> Unit
    ) = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val mainHandler = Handler(Looper.getMainLooper())
            var finished = false
            lateinit var transformer: Transformer

            val listener = object : Transformer.Listener {
                override fun onCompleted(comp: Composition, result: ExportResult) {
                    if (!finished) {
                        finished = true
                        onProgress(100)
                        cont.resume(Unit)
                    }
                }

                override fun onError(
                    comp: Composition,
                    result: ExportResult,
                    exception: ExportException
                ) {
                    if (!finished) {
                        finished = true
                        cont.resumeWithException(exception)
                    }
                }
            }

            transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(listener)
                .build()

            if (composition != null) {
                transformer.start(composition, outFile.absolutePath)
            } else if (editedItem != null) {
                transformer.start(editedItem, outFile.absolutePath)
            }

            val holder = ProgressHolder()
            val poller = object : Runnable {
                override fun run() {
                    if (finished) return
                    val state = transformer.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress(holder.progress.coerceIn(0, 99))
                    }
                    if (!finished && state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                        mainHandler.postDelayed(this, 200L)
                    }
                }
            }
            mainHandler.postDelayed(poller, 200L)

            cont.invokeOnCancellation {
                finished = true
                mainHandler.removeCallbacks(poller)
                mainHandler.post { transformer.cancel() }
            }
        }
    }

    private suspend fun persistVideoToGallery(
        context: Context,
        outFile: File,
        fileName: String
    ): ExportedVideoResult = withContext(Dispatchers.IO) {
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )

        val galleryUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_MOVIES}/FrameStudio"
                )
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(outFile).use { input ->
                        input.copyTo(out)
                    }
                }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                shareUri
            }
        } else {
            shareUri
        }

        ExportedVideoResult(
            shareUri = shareUri,
            galleryUri = galleryUri,
            fileName = fileName
        )
    }

    private fun createTextOverlayBitmap(text: String, textColorArgb: Int): Bitmap {
        val cleanText = text.trim().take(60)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorArgb
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(8f, 0f, 3f, Color.argb(220, 0, 0, 0))
        }
        val textWidth = textPaint.measureText(cleanText).coerceAtLeast(160f)
        val bmpW = (textWidth + 72f).toInt().coerceIn(240, 1100)
        val bmpH = 112
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 11, 13, 20)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(180, 0, 229, 255)
        }
        val rect = RectF(4f, 8f, bmpW - 4f, bmpH - 8f)
        canvas.drawRoundRect(rect, 24f, 24f, bgPaint)
        canvas.drawRoundRect(rect, 24f, 24f, borderPaint)

        val textY = bmpH * 0.5f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(cleanText, bmpW * 0.5f, textY, textPaint)
        return bmp
    }
}
