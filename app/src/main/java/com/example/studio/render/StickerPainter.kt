package com.example.studio.render

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import com.example.studio.model.StickerKind
import com.example.studio.model.StickerLayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object StickerPainter {

    fun drawSticker(
        canvas: Canvas,
        boxSizePx: Float,
        layer: StickerLayer,
        alphaMultiplier: Float = 1f
    ) {
        val primaryArgb = applyAlpha(layer.primaryColor.toArgb(), alphaMultiplier)
        val secondaryArgb = applyAlpha(layer.secondaryColor.toArgb(), alphaMultiplier)
        val strokeArgb = applyAlpha(layer.strokeColor.toArgb(), alphaMultiplier)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = primaryArgb
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (boxSizePx * 0.045f).coerceAtLeast(2f)
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = strokeArgb
        }

        when (layer.kind) {
            StickerKind.PLAY_BADGE -> {
                val rect = RectF(boxSizePx * 0.08f, boxSizePx * 0.2f, boxSizePx * 0.92f, boxSizePx * 0.8f)
                val radius = boxSizePx * 0.16f
                fillPaint.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    primaryArgb, secondaryArgb, Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
                if (layer.hasStroke) {
                    canvas.drawRoundRect(rect, radius, radius, strokePaint)
                }
                val tri = Path().apply {
                    moveTo(boxSizePx * 0.42f, boxSizePx * 0.34f)
                    lineTo(boxSizePx * 0.66f, boxSizePx * 0.50f)
                    lineTo(boxSizePx * 0.42f, boxSizePx * 0.66f)
                    close()
                }
                val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = secondaryArgb
                    if (secondaryArgb == primaryArgb) color = Color.WHITE
                }
                // Contrast play triangle
                if (layer.kind == StickerKind.PLAY_BADGE) {
                    innerPaint.color = applyAlpha(Color.WHITE, alphaMultiplier)
                }
                canvas.drawPath(tri, innerPaint)
            }

            StickerKind.LIVE_PILL -> {
                val rect = RectF(boxSizePx * 0.06f, boxSizePx * 0.28f, boxSizePx * 0.94f, boxSizePx * 0.72f)
                val radius = boxSizePx * 0.22f
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
                if (layer.hasStroke) {
                    canvas.drawRoundRect(rect, radius, radius, strokePaint)
                }
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondaryArgb
                }
                canvas.drawCircle(boxSizePx * 0.24f, boxSizePx * 0.50f, boxSizePx * 0.065f, dotPaint)
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondaryArgb
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = boxSizePx * 0.24f
                    textAlign = Paint.Align.CENTER
                }
                val textY = boxSizePx * 0.50f - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText("LIVE", boxSizePx * 0.60f, textY, textPaint)
            }

            StickerKind.RECORD_DOT -> {
                val rect = RectF(boxSizePx * 0.08f, boxSizePx * 0.29f, boxSizePx * 0.92f, boxSizePx * 0.71f)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = applyAlpha(0xCC11141E.toInt(), alphaMultiplier)
                }
                canvas.drawRoundRect(rect, boxSizePx * 0.14f, boxSizePx * 0.14f, bgPaint)
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (boxSizePx * 0.03f).coerceAtLeast(2f)
                    color = primaryArgb
                }
                canvas.drawRoundRect(rect, boxSizePx * 0.14f, boxSizePx * 0.14f, borderPaint)
                canvas.drawCircle(boxSizePx * 0.25f, boxSizePx * 0.50f, boxSizePx * 0.075f, fillPaint)
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = secondaryArgb
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textSize = boxSizePx * 0.22f
                    textAlign = Paint.Align.CENTER
                }
                val textY = boxSizePx * 0.50f - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText("REC", boxSizePx * 0.61f, textY, textPaint)
            }

            StickerKind.NEW_STAR -> {
                val path = createStarburstPath(
                    cx = boxSizePx * 0.5f,
                    cy = boxSizePx * 0.5f,
                    outerR = boxSizePx * 0.45f,
                    innerR = boxSizePx * 0.31f,
                    points = 12
                )
                canvas.drawPath(path, fillPaint)
                if (layer.hasStroke) canvas.drawPath(path, strokePaint)
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = applyAlpha(Color.WHITE, alphaMultiplier)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = boxSizePx * 0.21f
                    textAlign = Paint.Align.CENTER
                }
                val textY = boxSizePx * 0.50f - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText("NEW", boxSizePx * 0.5f, textY, textPaint)
            }

            StickerKind.ARROW_RIGHT -> {
                val path = Path().apply {
                    moveTo(boxSizePx * 0.08f, boxSizePx * 0.36f)
                    lineTo(boxSizePx * 0.55f, boxSizePx * 0.36f)
                    lineTo(boxSizePx * 0.55f, boxSizePx * 0.16f)
                    lineTo(boxSizePx * 0.93f, boxSizePx * 0.50f)
                    lineTo(boxSizePx * 0.55f, boxSizePx * 0.84f)
                    lineTo(boxSizePx * 0.55f, boxSizePx * 0.64f)
                    lineTo(boxSizePx * 0.08f, boxSizePx * 0.64f)
                    close()
                }
                fillPaint.shader = LinearGradient(
                    0f, 0f, boxSizePx, boxSizePx,
                    primaryArgb, secondaryArgb, Shader.TileMode.CLAMP
                )
                canvas.drawPath(path, fillPaint)
                if (layer.hasStroke) canvas.drawPath(path, strokePaint)
            }

            StickerKind.LIGHTNING -> {
                val path = Path().apply {
                    moveTo(boxSizePx * 0.58f, boxSizePx * 0.06f)
                    lineTo(boxSizePx * 0.22f, boxSizePx * 0.54f)
                    lineTo(boxSizePx * 0.48f, boxSizePx * 0.54f)
                    lineTo(boxSizePx * 0.38f, boxSizePx * 0.94f)
                    lineTo(boxSizePx * 0.78f, boxSizePx * 0.44f)
                    lineTo(boxSizePx * 0.52f, boxSizePx * 0.44f)
                    close()
                }
                fillPaint.shader = LinearGradient(
                    0f, 0f, boxSizePx, boxSizePx,
                    primaryArgb, secondaryArgb, Shader.TileMode.CLAMP
                )
                canvas.drawPath(path, fillPaint)
                if (layer.hasStroke) canvas.drawPath(path, strokePaint)
            }

            StickerKind.SPARKLE_STAR -> {
                val path = Path().apply {
                    val cx = boxSizePx * 0.5f
                    val cy = boxSizePx * 0.5f
                    val r = boxSizePx * 0.44f
                    val inner = boxSizePx * 0.12f
                    moveTo(cx, cy - r)
                    quadTo(cx + inner * 0.4f, cy - inner * 0.4f, cx + r, cy)
                    quadTo(cx + inner * 0.4f, cy + inner * 0.4f, cx, cy + r)
                    quadTo(cx - inner * 0.4f, cy + inner * 0.4f, cx - r, cy)
                    quadTo(cx - inner * 0.4f, cy - inner * 0.4f, cx, cy - r)
                    close()
                }
                canvas.drawPath(path, fillPaint)
                if (layer.hasStroke) canvas.drawPath(path, strokePaint)
            }

            StickerKind.ROUNDED_RECT_FRAME -> {
                val rect = RectF(boxSizePx * 0.06f, boxSizePx * 0.16f, boxSizePx * 0.94f, boxSizePx * 0.84f)
                val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (boxSizePx * 0.032f).coerceAtLeast(2.5f)
                    color = primaryArgb
                }
                canvas.drawRoundRect(rect, boxSizePx * 0.08f, boxSizePx * 0.08f, framePaint)
            }

            StickerKind.CIRCLE_GLOW -> {
                val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (boxSizePx * 0.09f).coerceAtLeast(4f)
                    shader = LinearGradient(
                        0f, 0f, boxSizePx, boxSizePx,
                        primaryArgb, secondaryArgb, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(boxSizePx * 0.5f, boxSizePx * 0.5f, boxSizePx * 0.36f, ringPaint)
            }

            StickerKind.CROWN -> {
                val path = Path().apply {
                    moveTo(boxSizePx * 0.12f, boxSizePx * 0.76f)
                    lineTo(boxSizePx * 0.16f, boxSizePx * 0.30f)
                    lineTo(boxSizePx * 0.34f, boxSizePx * 0.52f)
                    lineTo(boxSizePx * 0.50f, boxSizePx * 0.20f)
                    lineTo(boxSizePx * 0.66f, boxSizePx * 0.52f)
                    lineTo(boxSizePx * 0.84f, boxSizePx * 0.30f)
                    lineTo(boxSizePx * 0.88f, boxSizePx * 0.76f)
                    close()
                }
                fillPaint.shader = LinearGradient(
                    0f, boxSizePx * 0.2f, 0f, boxSizePx * 0.8f,
                    primaryArgb, secondaryArgb, Shader.TileMode.CLAMP
                )
                canvas.drawPath(path, fillPaint)
                if (layer.hasStroke) canvas.drawPath(path, strokePaint)
                val baseRect = RectF(boxSizePx * 0.12f, boxSizePx * 0.78f, boxSizePx * 0.88f, boxSizePx * 0.87f)
                canvas.drawRoundRect(baseRect, boxSizePx * 0.04f, boxSizePx * 0.04f, fillPaint)
            }

            StickerKind.FIRE_BADGE -> {
                val path = Path().apply {
                    moveTo(boxSizePx * 0.52f, boxSizePx * 0.08f)
                    cubicTo(
                        boxSizePx * 0.86f, boxSizePx * 0.30f,
                        boxSizePx * 0.90f, boxSizePx * 0.76f,
                        boxSizePx * 0.50f, boxSizePx * 0.92f
                    )
                    cubicTo(
                        boxSizePx * 0.12f, boxSizePx * 0.78f,
                        boxSizePx * 0.14f, boxSizePx * 0.40f,
                        boxSizePx * 0.38f, boxSizePx * 0.24f
                    )
                    cubicTo(
                        boxSizePx * 0.36f, boxSizePx * 0.42f,
                        boxSizePx * 0.48f, boxSizePx * 0.44f,
                        boxSizePx * 0.52f, boxSizePx * 0.08f
                    )
                    close()
                }
                fillPaint.shader = LinearGradient(
                    0f, 0f, 0f, boxSizePx,
                    secondaryArgb, primaryArgb, Shader.TileMode.CLAMP
                )
                canvas.drawPath(path, fillPaint)
                if (layer.hasStroke) canvas.drawPath(path, strokePaint)
            }

            StickerKind.MUSIC_NOTE -> {
                val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    shader = LinearGradient(
                        0f, 0f, boxSizePx, boxSizePx,
                        primaryArgb, secondaryArgb, Shader.TileMode.CLAMP
                    )
                }
                val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (boxSizePx * 0.085f).coerceAtLeast(3f)
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    color = primaryArgb
                }
                canvas.drawOval(
                    RectF(boxSizePx * 0.16f, boxSizePx * 0.64f, boxSizePx * 0.40f, boxSizePx * 0.84f),
                    notePaint
                )
                canvas.drawOval(
                    RectF(boxSizePx * 0.56f, boxSizePx * 0.56f, boxSizePx * 0.80f, boxSizePx * 0.76f),
                    notePaint
                )
                val beam = Path().apply {
                    moveTo(boxSizePx * 0.36f, boxSizePx * 0.72f)
                    lineTo(boxSizePx * 0.36f, boxSizePx * 0.24f)
                    lineTo(boxSizePx * 0.76f, boxSizePx * 0.16f)
                    lineTo(boxSizePx * 0.76f, boxSizePx * 0.64f)
                }
                canvas.drawPath(beam, stemPaint)
            }
        }
    }

    private fun createStarburstPath(
        cx: Float,
        cy: Float,
        outerR: Float,
        innerR: Float,
        points: Int
    ): Path {
        val path = Path()
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (i * PI / points) - PI / 2.0
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun applyAlpha(argb: Int, alphaMultiplier: Float): Int {
        val origAlpha = Color.alpha(argb)
        val newAlpha = (origAlpha * alphaMultiplier).toInt().coerceIn(0, 255)
        return Color.argb(newAlpha, Color.red(argb), Color.green(argb), Color.blue(argb))
    }
}
