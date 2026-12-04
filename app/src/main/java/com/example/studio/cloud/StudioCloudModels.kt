package com.example.studio.cloud

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.R
import com.example.studio.model.AspectRatioPreset
import com.example.studio.model.CanvasBackground
import com.example.studio.model.CanvasLayer
import com.example.studio.model.EditorDocument
import com.example.studio.model.EditorFontStyle
import com.example.studio.model.StickerKind
import com.example.studio.model.StickerLayer
import com.example.studio.model.TextLayer
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object CreatorSocialConstants {
    const val DEFAULT_INSTAGRAM_URL = "https://www.instagram.com/akeel___12_11?gwpx=aGdxeGVjemZhOTVr"
    const val DEFAULT_INSTAGRAM_HANDLE = "@akeel___12_11"
    const val DEFAULT_YOUTUBE_URL = "https://youtube.com/@hassan00091?si=4LIbsu7jqamcuNph"
    const val DEFAULT_YOUTUBE_HANDLE = "@hassan00091"
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val displayName: String = "Creator",
    val email: String? = null,
    val photoUrl: String? = null,
    val instagramUrl: String = CreatorSocialConstants.DEFAULT_INSTAGRAM_URL,
    val youtubeUrl: String = CreatorSocialConstants.DEFAULT_YOUTUBE_URL,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudStudioProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Design",
    val aspectPreset: String = AspectRatioPreset.LANDSCAPE_16_9.name,
    val canvasWidthPx: Long = 1920L,
    val canvasHeightPx: Long = 1080L,
    val background: Map<String, Any> = emptyMap(),
    val overlayDimAlpha: Double = 0.2,
    val layers: List<Map<String, Any>> = emptyList(),
    val headlinePreview: String = "",
    val layerCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object StudioDocumentCodec {

    fun encodeBackground(background: CanvasBackground): Map<String, Any> {
        return when (background) {
            is CanvasBackground.Solid -> mapOf(
                "type" to "SOLID",
                "label" to background.label.take(60),
                "startColor" to background.color.toArgb().toLong()
            )
            is CanvasBackground.Gradient -> mapOf(
                "type" to "GRADIENT",
                "label" to background.label.take(60),
                "startColor" to background.startColor.toArgb().toLong(),
                "endColor" to background.endColor.toArgb().toLong(),
                "angleDegrees" to background.angleDegrees.toDouble()
            )
            is CanvasBackground.DrawableAsset -> mapOf(
                "type" to "DRAWABLE",
                "label" to background.label.take(60),
                "drawableKey" to drawableKeyFromResId(background.resId)
            )
            is CanvasBackground.ImageUri -> mapOf(
                "type" to "GRADIENT",
                "label" to "Studio Fallback",
                "startColor" to Color(0xFF14182B).toArgb().toLong(),
                "endColor" to Color(0xFF28194E).toArgb().toLong(),
                "angleDegrees" to 135.0
            )
        }
    }

    fun decodeBackground(map: Map<String, Any>): CanvasBackground {
        val type = map["type"] as? String ?: "GRADIENT"
        val label = (map["label"] as? String).orEmpty().ifBlank { "Studio" }
        return when (type) {
            "SOLID" -> {
                val colorInt = (map["startColor"] as? Number)?.toInt() ?: 0xFF131622.toInt()
                CanvasBackground.Solid(Color(colorInt), label)
            }
            "DRAWABLE" -> {
                val resId = resIdFromDrawableKey(map["drawableKey"] as? String)
                CanvasBackground.DrawableAsset(resId, label)
            }
            else -> {
                val startInt = (map["startColor"] as? Number)?.toInt() ?: 0xFF1D1042.toInt()
                val endInt = (map["endColor"] as? Number)?.toInt() ?: 0xFF09253D.toInt()
                val angle = (map["angleDegrees"] as? Number)?.toFloat() ?: 135f
                CanvasBackground.Gradient(Color(startInt), Color(endInt), angle, label)
            }
        }
    }

    fun encodeLayers(layers: List<CanvasLayer>): List<Map<String, Any>> {
        return layers.take(30).mapNotNull { layer ->
            when (layer) {
                is TextLayer -> mapOf(
                    "type" to "TEXT",
                    "name" to layer.name.take(40),
                    "xFraction" to layer.xFraction.toDouble(),
                    "yFraction" to layer.yFraction.toDouble(),
                    "scale" to layer.scale.toDouble(),
                    "rotation" to layer.rotation.toDouble(),
                    "opacity" to layer.opacity.toDouble(),
                    "text" to layer.text.take(240),
                    "fontStyle" to layer.fontStyle.name,
                    "fontSizeSp" to layer.fontSizeSp.toDouble(),
                    "textColor" to layer.textColor.toArgb().toLong(),
                    "bold" to layer.isBold,
                    "uppercase" to layer.isUppercase,
                    "letterSpacing" to layer.letterSpacing.toDouble(),
                    "strokeEnabled" to layer.strokeEnabled,
                    "strokeColor" to layer.strokeColor.toArgb().toLong(),
                    "strokeWidth" to layer.strokeWidth.toDouble(),
                    "shadowEnabled" to layer.shadowEnabled,
                    "shadowColor" to layer.shadowColor.toArgb().toLong(),
                    "shadowBlur" to layer.shadowBlur.toDouble(),
                    "boxEnabled" to layer.boxEnabled,
                    "boxColor" to layer.boxColor.toArgb().toLong(),
                    "boxCornerRadius" to layer.boxCornerRadius.toDouble()
                )
                is StickerLayer -> mapOf(
                    "type" to "STICKER",
                    "name" to layer.name.take(40),
                    "xFraction" to layer.xFraction.toDouble(),
                    "yFraction" to layer.yFraction.toDouble(),
                    "scale" to layer.scale.toDouble(),
                    "rotation" to layer.rotation.toDouble(),
                    "opacity" to layer.opacity.toDouble(),
                    "kind" to layer.kind.name,
                    "primaryColor" to layer.primaryColor.toArgb().toLong(),
                    "secondaryColor" to layer.secondaryColor.toArgb().toLong(),
                    "strokeColor" to layer.strokeColor.toArgb().toLong(),
                    "hasStroke" to layer.hasStroke
                )
                else -> null
            }
        }
    }

    fun decodeProjectToDocument(project: CloudStudioProject): EditorDocument {
        val preset = enumValues<AspectRatioPreset>()
            .firstOrNull { it.name == project.aspectPreset }
            ?: AspectRatioPreset.LANDSCAPE_16_9

        val layers: List<CanvasLayer> = project.layers.mapNotNull { m ->
            val type = m["type"] as? String ?: return@mapNotNull null
            val name = (m["name"] as? String).orEmpty().ifBlank { "Layer" }
            val x = (m["xFraction"] as? Number)?.toFloat() ?: 0.5f
            val y = (m["yFraction"] as? Number)?.toFloat() ?: 0.5f
            val scale = (m["scale"] as? Number)?.toFloat() ?: 1.0f
            val rotation = (m["rotation"] as? Number)?.toFloat() ?: 0f
            val opacity = (m["opacity"] as? Number)?.toFloat() ?: 1.0f

            when (type) {
                "TEXT" -> {
                    val fontName = m["fontStyle"] as? String
                    val fontStyle = enumValues<EditorFontStyle>()
                        .firstOrNull { it.name == fontName }
                        ?: EditorFontStyle.ANTON
                    TextLayer(
                        name = name,
                        xFraction = x,
                        yFraction = y,
                        scale = scale,
                        rotation = rotation,
                        opacity = opacity,
                        text = (m["text"] as? String).orEmpty().ifBlank { "HEADLINE" },
                        fontStyle = fontStyle,
                        fontSizeSp = (m["fontSizeSp"] as? Number)?.toFloat() ?: 68f,
                        textColor = Color((m["textColor"] as? Number)?.toInt() ?: 0xFFFFFFFF.toInt()),
                        isBold = m["bold"] as? Boolean ?: true,
                        isUppercase = m["uppercase"] as? Boolean ?: true,
                        letterSpacing = (m["letterSpacing"] as? Number)?.toFloat() ?: 0.04f,
                        strokeEnabled = m["strokeEnabled"] as? Boolean ?: true,
                        strokeColor = Color((m["strokeColor"] as? Number)?.toInt() ?: 0xFF0A0C12.toInt()),
                        strokeWidth = (m["strokeWidth"] as? Number)?.toFloat() ?: 7f,
                        shadowEnabled = m["shadowEnabled"] as? Boolean ?: true,
                        shadowColor = Color((m["shadowColor"] as? Number)?.toInt() ?: 0xD9000000.toInt()),
                        shadowBlur = (m["shadowBlur"] as? Number)?.toFloat() ?: 14f,
                        boxEnabled = m["boxEnabled"] as? Boolean ?: false,
                        boxColor = Color((m["boxColor"] as? Number)?.toInt() ?: 0xFF7C5CFF.toInt()),
                        boxCornerRadius = (m["boxCornerRadius"] as? Number)?.toFloat() ?: 14f
                    )
                }
                "STICKER" -> {
                    val kindName = m["kind"] as? String
                    val kind = enumValues<StickerKind>()
                        .firstOrNull { it.name == kindName }
                        ?: StickerKind.SPARKLE_STAR
                    StickerLayer(
                        name = name,
                        xFraction = x,
                        yFraction = y,
                        scale = scale,
                        rotation = rotation,
                        opacity = opacity,
                        kind = kind,
                        primaryColor = Color((m["primaryColor"] as? Number)?.toInt() ?: 0xFF00E5FF.toInt()),
                        secondaryColor = Color((m["secondaryColor"] as? Number)?.toInt() ?: 0xFF7C5CFF.toInt()),
                        strokeColor = Color((m["strokeColor"] as? Number)?.toInt() ?: 0xFFFFFFFF.toInt()),
                        hasStroke = m["hasStroke"] as? Boolean ?: false
                    )
                }
                else -> null
            }
        }

        return EditorDocument(
            canvasWidthPx = project.canvasWidthPx.toInt().coerceIn(320, 3840),
            canvasHeightPx = project.canvasHeightPx.toInt().coerceIn(320, 3840),
            aspectPreset = preset,
            background = decodeBackground(project.background),
            overlayDimAlpha = project.overlayDimAlpha.toFloat().coerceIn(0f, 0.78f),
            layers = layers
        )
    }

    private fun drawableKeyFromResId(resId: Int): String = when (resId) {
        R.drawable.img_tpl_gaming_1796391411435 -> "gaming"
        R.drawable.img_tpl_cinematic_1796391412583 -> "cinematic"
        R.drawable.img_tpl_music_1796391412742 -> "music"
        R.drawable.img_tpl_vlog_1796391413707 -> "vlog"
        else -> "gaming"
    }

    private fun resIdFromDrawableKey(key: String?): Int = when (key) {
        "cinematic" -> R.drawable.img_tpl_cinematic_1796391412583
        "music" -> R.drawable.img_tpl_music_1796391412742
        "vlog" -> R.drawable.img_tpl_vlog_1796391413707
        else -> R.drawable.img_tpl_gaming_1796391411435
    }
}
