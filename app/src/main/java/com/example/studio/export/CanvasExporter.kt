package com.example.studio.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.studio.model.CanvasBackground
import com.example.studio.model.EditorDocument
import com.example.studio.model.ExportFormat
import com.example.studio.model.ImageLayer
import com.example.studio.model.StickerLayer
import com.example.studio.model.TextLayer
import com.example.studio.render.StickerPainter
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

data class ExportResult(
    val uri: Uri?,
    val fileName: String,
    val widthPx: Int,
    val heightPx: Int
)

object CanvasExporter {

    fun exportToGallery(
        context: Context,
        document: EditorDocument,
        decodedBitmaps: Map<String, Bitmap>,
        format: ExportFormat,
        scaleMultiplier: Int = 1
    ): Result<ExportResult> = runCatching {
        val outWidth = (document.canvasWidthPx * scaleMultiplier).coerceIn(320, 4096)
        val outHeight = (document.canvasHeightPx * scaleMultiplier).coerceIn(320, 4096)

        val bitmap = renderDocumentToBitmap(
            context = context,
            document = document,
            decodedBitmaps = decodedBitmaps,
            targetWidth = outWidth,
            targetHeight = outHeight
        )

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "FrameStudio_${outWidth}x${outHeight}_$timestamp.${format.extension}"
        val compressFormat = when (format) {
            ExportFormat.PNG -> Bitmap.CompressFormat.PNG
            ExportFormat.JPG -> Bitmap.CompressFormat.JPEG
        }
        val quality = if (format == ExportFormat.JPG) 95 else 100

        // Always save a shareable copy in cache for FileProvider
        val shareDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val shareFile = File(shareDir, fileName)
        FileOutputStream(shareFile).use { out ->
            bitmap.compress(compressFormat, quality, out)
        }
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            shareFile
        )

        // Also insert into MediaStore Pictures/FrameStudio on Android Q+ (no storage permission needed)
        val savedUri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/FrameStudio"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(compressFormat, quality, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } else {
                shareUri
            }
        } else {
            shareUri
        }

        bitmap.recycle()

        ExportResult(
            uri = savedUri,
            fileName = fileName,
            widthPx = outWidth,
            heightPx = outHeight
        )
    }

    fun renderDocumentToBitmap(
        context: Context,
        document: EditorDocument,
        decodedBitmaps: Map<String, Bitmap>,
        targetWidth: Int,
        targetHeight: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = targetWidth.toFloat()
        val h = targetHeight.toFloat()

        // 1. Background
        when (val bg = document.background) {
            is CanvasBackground.Solid -> {
                canvas.drawColor(bg.color.toArgb())
            }
            is CanvasBackground.Gradient -> {
                val rad = Math.toRadians(bg.angleDegrees.toDouble())
                val dx = cos(rad).toFloat() * w * 0.5f
                val dy = sin(rad).toFloat() * h * 0.5f
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        w * 0.5f - dx, h * 0.5f - dy,
                        w * 0.5f + dx, h * 0.5f + dy,
                        bg.startColor.toArgb(),
                        bg.endColor.toArgb(),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            is CanvasBackground.DrawableAsset -> {
                val bgBmp = BitmapFactory.decodeResource(context.resources, bg.resId)
                if (bgBmp != null) {
                    drawCenterCroppedBitmap(canvas, bgBmp, w, h)
                    bgBmp.recycle()
                } else {
                    canvas.drawColor(Color.BLACK)
                }
            }
            is CanvasBackground.ImageUri -> {
                val bgBmp = decodedBitmaps[bg.uriString]
                if (bgBmp != null) {
                    drawCenterCroppedBitmap(canvas, bgBmp, w, h)
                } else {
                    canvas.drawColor(Color.BLACK)
                }
            }
        }

        // 2. Overlay dim scrim
        if (document.overlayDimAlpha > 0.005f) {
            val dimAlpha = (document.overlayDimAlpha * 255f).toInt().coerceIn(0, 255)
            canvas.drawColor(Color.argb(dimAlpha, 8, 10, 18))
        }

        // Reference scale: normalized to document width so typography and stickers scale cleanly
        val docScale = w / document.canvasWidthPx.coerceAtLeast(1).toFloat()
        val minDocDim = minOf(document.canvasWidthPx, document.canvasHeightPx).toFloat() * docScale

        // 3. Layers back-to-front
        document.layers.forEach { layer ->
            val cx = layer.xFraction * w
            val cy = layer.yFraction * h
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(layer.rotation)
            canvas.scale(layer.scale, layer.scale)

            when (layer) {
                is TextLayer -> drawTextLayer(context, canvas, layer, docScale)
                is StickerLayer -> {
                    val baseStickerPx = minDocDim * 0.24f
                    canvas.save()
                    canvas.translate(-baseStickerPx * 0.5f, -baseStickerPx * 0.5f)
                    StickerPainter.drawSticker(canvas, baseStickerPx, layer, layer.opacity)
                    canvas.restore()
                }
                is ImageLayer -> {
                    val bmp = decodedBitmaps[layer.uriString]
                    if (bmp != null) {
                        val baseBox = minDocDim * 0.42f
                        val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                        val boxW = if (aspect >= 1f) baseBox else baseBox * aspect
                        val boxH = if (aspect >= 1f) baseBox / aspect else baseBox
                        val rect = RectF(-boxW * 0.5f, -boxH * 0.5f, boxW * 0.5f, boxH * 0.5f)
                        val radius = minOf(boxW, boxH) * layer.cornerRadiusFraction

                        canvas.save()
                        val clipPath = Path().apply {
                            addRoundRect(rect, radius, radius, Path.Direction.CW)
                        }
                        canvas.clipPath(clipPath)
                        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                            alpha = (layer.opacity * 255f).toInt().coerceIn(0, 255)
                        }
                        canvas.drawBitmap(
                            bmp,
                            Rect(0, 0, bmp.width, bmp.height),
                            rect,
                            imgPaint
                        )
                        canvas.restore()

                        if (layer.borderEnabled) {
                            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                strokeWidth = (minDocDim * 0.01f).coerceAtLeast(3f)
                                color = applyOpacity(layer.borderColor.toArgb(), layer.opacity)
                            }
                            canvas.drawRoundRect(rect, radius, radius, borderPaint)
                        }
                    }
                }
            }

            canvas.restore()
        }

        return bitmap
    }

    private fun drawTextLayer(
        context: Context,
        canvas: Canvas,
        layer: TextLayer,
        docScale: Float
    ) {
        val displayText = if (layer.isUppercase) layer.text.uppercase() else layer.text
        val lines = displayText.split("\n").ifEmpty { listOf("") }
        val fontPx = layer.fontSizeSp * 1.48f * docScale
        val customTypeface = runCatching {
            ResourcesCompat.getFont(context, layer.fontStyle.fontResId)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        val effectiveTypeface = if (layer.isBold) {
            Typeface.create(customTypeface, Typeface.BOLD)
        } else {
            customTypeface
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = applyOpacity(layer.textColor.toArgb(), layer.opacity)
            textSize = fontPx
            typeface = effectiveTypeface
            letterSpacing = layer.letterSpacing
            textAlign = Paint.Align.CENTER
            if (layer.shadowEnabled) {
                setShadowLayer(
                    layer.shadowBlur * docScale * 1.2f,
                    0f,
                    4f * docScale,
                    applyOpacity(layer.shadowColor.toArgb(), layer.opacity)
                )
            }
        }

        val strokePaint = if (layer.strokeEnabled) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                strokeWidth = layer.strokeWidth * 2.2f * docScale
                color = applyOpacity(layer.strokeColor.toArgb(), layer.opacity)
                textSize = fontPx
                typeface = effectiveTypeface
                letterSpacing = layer.letterSpacing
                textAlign = Paint.Align.CENTER
            }
        } else {
            null
        }

        val lineHeight = fontPx * 1.14f
        val maxLineWidth = lines.maxOfOrNull { line -> fillPaint.measureText(line) } ?: 0f
        val totalHeight = lineHeight * lines.size

        if (layer.boxEnabled) {
            val padH = fontPx * 0.45f
            val padV = fontPx * 0.24f
            val boxRect = RectF(
                -maxLineWidth * 0.5f - padH,
                -totalHeight * 0.5f - padV,
                maxLineWidth * 0.5f + padH,
                totalHeight * 0.5f + padV
            )
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = applyOpacity(layer.boxColor.toArgb(), layer.opacity)
            }
            val radius = layer.boxCornerRadius * docScale * 1.4f
            canvas.drawRoundRect(boxRect, radius, radius, boxPaint)
        }

        val fm = fillPaint.fontMetrics
        val firstBaselineOffset = -totalHeight * 0.5f - fm.ascent + (lineHeight - (fm.descent - fm.ascent)) * 0.5f

        lines.forEachIndexed { idx, line ->
            val y = firstBaselineOffset + idx * lineHeight
            if (strokePaint != null) {
                canvas.drawText(line, 0f, y, strokePaint)
            }
            canvas.drawText(line, 0f, y, fillPaint)
        }
    }

    private fun drawCenterCroppedBitmap(canvas: Canvas, src: Bitmap, dstW: Float, dstH: Float) {
        val scale = max(dstW / src.width.toFloat(), dstH / src.height.toFloat())
        val scaledW = src.width * scale
        val scaledH = src.height * scale
        val left = (dstW - scaledW) * 0.5f
        val top = (dstH - scaledH) * 0.5f
        val dstRect = RectF(left, top, left + scaledW, top + scaledH)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(src, null, dstRect, paint)
    }

    private fun applyOpacity(argb: Int, opacity: Float): Int {
        val a = (Color.alpha(argb) * opacity).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(argb), Color.green(argb), Color.blue(argb))
    }
}
