package com.example.studio.model

import androidx.annotation.DrawableRes
import androidx.annotation.FontRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.example.R
import com.example.ui.theme.AntonFontFamily
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.OswaldFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import java.util.UUID

enum class AspectRatioPreset(
    val label: String,
    val shortLabel: String,
    val widthPx: Int,
    val heightPx: Int
) {
    LANDSCAPE_16_9("16:9 Banner", "16:9", 1920, 1080),
    SQUARE_1_1("1:1 Square", "1:1", 1080, 1080),
    PORTRAIT_9_16("9:16 Cover", "9:16", 1080, 1920),
    CLASSIC_4_3("4:3 Thumb", "4:3", 1440, 1080),
    CUSTOM("Custom", "Custom", 1920, 1080)
}

enum class EditorFontStyle(
    val displayName: String,
    val fontFamily: FontFamily,
    @FontRes val fontResId: Int
) {
    ANTON("Anton", AntonFontFamily, R.font.anton),
    BEBAS_NEUE("Bebas", BebasNeueFontFamily, R.font.bebas_neue),
    OSWALD("Oswald", OswaldFontFamily, R.font.oswald),
    SPACE_GROTESK("Space", SpaceGroteskFontFamily, R.font.space_grotesk),
    MONTSERRAT("Montserrat", MontserratFontFamily, R.font.montserrat),
    PLAYFAIR("Cinema", PlayfairDisplayFontFamily, R.font.playfair_display),
    JETBRAINS_MONO("Mono", JetBrainsMonoFontFamily, R.font.jetbrains_mono),
    PLUS_JAKARTA("Clean", PlusJakartaSansFontFamily, R.font.plus_jakarta_sans)
}

enum class StickerKind(val label: String) {
    PLAY_BADGE("Play"),
    LIVE_PILL("LIVE"),
    NEW_STAR("Burst"),
    ARROW_RIGHT("Arrow"),
    LIGHTNING("Bolt"),
    SPARKLE_STAR("Sparkle"),
    ROUNDED_RECT_FRAME("Frame"),
    CIRCLE_GLOW("Ring"),
    RECORD_DOT("REC"),
    CROWN("Crown"),
    FIRE_BADGE("Flame"),
    MUSIC_NOTE("Beat")
}

enum class TemplateCategory(val label: String) {
    ALL("All"),
    GAMING("Gaming / Action"),
    CINEMATIC("Cinematic / Drama"),
    MUSIC("Music / Vibe"),
    VLOG("Creator / Vlog")
}

enum class EditorToolTab(val label: String) {
    TEMPLATES("Templates"),
    TEXT("Text"),
    MEDIA("Media & BG"),
    STICKERS("Stickers"),
    LAYERS("Layers")
}

enum class ExportFormat(val extension: String, val mimeType: String, val label: String) {
    PNG("png", "image/png", "PNG"),
    JPG("jpg", "image/jpeg", "JPG")
}

sealed interface CanvasBackground {
    data class Solid(val color: Color, val label: String = "Solid") : CanvasBackground
    data class Gradient(
        val startColor: Color,
        val endColor: Color,
        val angleDegrees: Float = 135f,
        val label: String = "Gradient"
    ) : CanvasBackground
    data class DrawableAsset(
        @DrawableRes val resId: Int,
        val label: String
    ) : CanvasBackground
    data class ImageUri(val uriString: String, val label: String = "Custom Photo") : CanvasBackground
}

sealed interface CanvasLayer {
    val id: String
    val name: String
    val xFraction: Float
    val yFraction: Float
    val scale: Float
    val rotation: Float
    val opacity: Float

    fun withTransform(
        xFraction: Float = this.xFraction,
        yFraction: Float = this.yFraction,
        scale: Float = this.scale,
        rotation: Float = this.rotation
    ): CanvasLayer

    fun withOpacity(opacity: Float): CanvasLayer
    fun duplicateWithOffset(): CanvasLayer
}

data class TextLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Headline",
    override val xFraction: Float = 0.5f,
    override val yFraction: Float = 0.5f,
    override val scale: Float = 1.0f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1.0f,
    val text: String = "EPIC TITLE",
    val fontStyle: EditorFontStyle = EditorFontStyle.ANTON,
    val fontSizeSp: Float = 68f,
    val textColor: Color = Color.White,
    val isBold: Boolean = true,
    val isUppercase: Boolean = true,
    val letterSpacing: Float = 0.04f,
    val strokeEnabled: Boolean = true,
    val strokeColor: Color = Color(0xFF0A0C12),
    val strokeWidth: Float = 7f,
    val shadowEnabled: Boolean = true,
    val shadowColor: Color = Color(0xD9000000),
    val shadowBlur: Float = 14f,
    val boxEnabled: Boolean = false,
    val boxColor: Color = Color(0xFF7C5CFF),
    val boxCornerRadius: Float = 14f
) : CanvasLayer {
    override fun withTransform(
        xFraction: Float,
        yFraction: Float,
        scale: Float,
        rotation: Float
    ): CanvasLayer = copy(
        xFraction = xFraction.coerceIn(0.03f, 0.97f),
        yFraction = yFraction.coerceIn(0.03f, 0.97f),
        scale = scale.coerceIn(0.25f, 4.0f),
        rotation = normalizeAngle(rotation)
    )

    override fun withOpacity(opacity: Float): CanvasLayer =
        copy(opacity = opacity.coerceIn(0.1f, 1.0f))

    override fun duplicateWithOffset(): CanvasLayer = copy(
        id = UUID.randomUUID().toString(),
        name = "$name Copy",
        xFraction = (xFraction + 0.04f).coerceAtMost(0.92f),
        yFraction = (yFraction + 0.05f).coerceAtMost(0.92f)
    )
}

data class StickerLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Sticker",
    override val xFraction: Float = 0.5f,
    override val yFraction: Float = 0.5f,
    override val scale: Float = 1.0f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1.0f,
    val kind: StickerKind,
    val primaryColor: Color = Color(0xFF00E5FF),
    val secondaryColor: Color = Color(0xFF7C5CFF),
    val strokeColor: Color = Color.White,
    val hasStroke: Boolean = false
) : CanvasLayer {
    override fun withTransform(
        xFraction: Float,
        yFraction: Float,
        scale: Float,
        rotation: Float
    ): CanvasLayer = copy(
        xFraction = xFraction.coerceIn(0.03f, 0.97f),
        yFraction = yFraction.coerceIn(0.03f, 0.97f),
        scale = scale.coerceIn(0.25f, 4.0f),
        rotation = normalizeAngle(rotation)
    )

    override fun withOpacity(opacity: Float): CanvasLayer =
        copy(opacity = opacity.coerceIn(0.1f, 1.0f))

    override fun duplicateWithOffset(): CanvasLayer = copy(
        id = UUID.randomUUID().toString(),
        name = "$name Copy",
        xFraction = (xFraction + 0.04f).coerceAtMost(0.92f),
        yFraction = (yFraction + 0.05f).coerceAtMost(0.92f)
    )
}

data class ImageLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Photo Layer",
    override val xFraction: Float = 0.5f,
    override val yFraction: Float = 0.5f,
    override val scale: Float = 1.0f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1.0f,
    val uriString: String,
    val cornerRadiusFraction: Float = 0.08f,
    val borderEnabled: Boolean = true,
    val borderColor: Color = Color.White
) : CanvasLayer {
    override fun withTransform(
        xFraction: Float,
        yFraction: Float,
        scale: Float,
        rotation: Float
    ): CanvasLayer = copy(
        xFraction = xFraction.coerceIn(0.03f, 0.97f),
        yFraction = yFraction.coerceIn(0.03f, 0.97f),
        scale = scale.coerceIn(0.2f, 4.0f),
        rotation = normalizeAngle(rotation)
    )

    override fun withOpacity(opacity: Float): CanvasLayer =
        copy(opacity = opacity.coerceIn(0.1f, 1.0f))

    override fun duplicateWithOffset(): CanvasLayer = copy(
        id = UUID.randomUUID().toString(),
        name = "$name Copy",
        xFraction = (xFraction + 0.04f).coerceAtMost(0.92f),
        yFraction = (yFraction + 0.05f).coerceAtMost(0.92f)
    )
}

data class EditorDocument(
    val canvasWidthPx: Int = 1920,
    val canvasHeightPx: Int = 1080,
    val aspectPreset: AspectRatioPreset = AspectRatioPreset.LANDSCAPE_16_9,
    val background: CanvasBackground,
    val overlayDimAlpha: Float = 0.2f,
    val layers: List<CanvasLayer> = emptyList()
) {
    val aspectRatioFloat: Float
        get() = canvasWidthPx.toFloat() / canvasHeightPx.coerceAtLeast(1).toFloat()
}

data class StarterTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: TemplateCategory,
    val aspectPreset: AspectRatioPreset,
    val background: CanvasBackground,
    val overlayDimAlpha: Float,
    val layers: List<CanvasLayer>
)

private fun normalizeAngle(angle: Float): Float {
    var a = angle % 360f
    if (a > 180f) a -= 360f
    if (a < -180f) a += 360f
    return a
}
