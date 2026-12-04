package com.example.studio.data

import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.studio.model.AspectRatioPreset
import com.example.studio.model.CanvasBackground
import com.example.studio.model.EditorFontStyle
import com.example.studio.model.StarterTemplate
import com.example.studio.model.StickerKind
import com.example.studio.model.StickerLayer
import com.example.studio.model.TemplateCategory
import com.example.studio.model.TextLayer

object StudioCatalog {

    val solidColors: List<Pair<String, Color>> = listOf(
        "Obsidian" to Color(0xFF0B0D14),
        "Charcoal" to Color(0xFF1A1E2E),
        "Crimson" to Color(0xFFD91E48),
        "Electric Violet" to Color(0xFF6B38FB),
        "Cyber Cyan" to Color(0xFF00B8D4),
        "Cobalt" to Color(0xFF1E56FF),
        "Amber Gold" to Color(0xFFFFB300),
        "Emerald" to Color(0xFF00C875),
        "Sunset Coral" to Color(0xFFFF5470),
        "Studio White" to Color(0xFFF6F7FB)
    )

    val gradientPresets: List<CanvasBackground.Gradient> = listOf(
        CanvasBackground.Gradient(
            startColor = Color(0xFF1D1042),
            endColor = Color(0xFF09253D),
            angleDegrees = 135f,
            label = "Cyber Dusk"
        ),
        CanvasBackground.Gradient(
            startColor = Color(0xFF7C1FFF),
            endColor = Color(0xFFFF3D7F),
            angleDegrees = 120f,
            label = "Neon Pulse"
        ),
        CanvasBackground.Gradient(
            startColor = Color(0xFF0F2027),
            endColor = Color(0xFF2C5364),
            angleDegrees = 150f,
            label = "Cinema Teal"
        ),
        CanvasBackground.Gradient(
            startColor = Color(0xFFFF6B35),
            endColor = Color(0xFFD90452),
            angleDegrees = 135f,
            label = "Action Flame"
        ),
        CanvasBackground.Gradient(
            startColor = Color(0xFF00C6FF),
            endColor = Color(0xFF0072FF),
            angleDegrees = 135f,
            label = "Electric Blue"
        ),
        CanvasBackground.Gradient(
            startColor = Color(0xFF141E30),
            endColor = Color(0xFF3E1F47),
            angleDegrees = 45f,
            label = "Midnight Stage"
        )
    )

    val textPaletteColors: List<Color> = listOf(
        Color(0xFFFFFFFF),
        Color(0xFF00E5FF),
        Color(0xFFFFD600),
        Color(0xFFFF5484),
        Color(0xFF7C5CFF),
        Color(0xFF2EE59D),
        Color(0xFFFF7B39),
        Color(0xFF11141E)
    )

    val starterTemplates: List<StarterTemplate> = listOf(
        StarterTemplate(
            id = "tpl_gaming_clutch",
            title = "Cyber Arena",
            subtitle = "16:9 Gaming Banner",
            category = TemplateCategory.GAMING,
            aspectPreset = AspectRatioPreset.LANDSCAPE_16_9,
            background = CanvasBackground.DrawableAsset(
                resId = R.drawable.img_tpl_gaming_1796391411435,
                label = "Cyber Arena"
            ),
            overlayDimAlpha = 0.24f,
            layers = listOf(
                StickerLayer(
                    id = "g_badge_live",
                    name = "LIVE Badge",
                    xFraction = 0.16f,
                    yFraction = 0.19f,
                    scale = 0.95f,
                    rotation = -3f,
                    kind = StickerKind.LIVE_PILL,
                    primaryColor = Color(0xFFFF2E63),
                    secondaryColor = Color(0xFFFFFFFF)
                ),
                StickerLayer(
                    id = "g_bolt",
                    name = "Energy Bolt",
                    xFraction = 0.85f,
                    yFraction = 0.25f,
                    scale = 1.05f,
                    rotation = 12f,
                    kind = StickerKind.LIGHTNING,
                    primaryColor = Color(0xFF00E5FF),
                    secondaryColor = Color(0xFFFFD600),
                    hasStroke = true
                ),
                TextLayer(
                    id = "g_title",
                    name = "Main Headline",
                    xFraction = 0.50f,
                    yFraction = 0.52f,
                    scale = 1.08f,
                    rotation = -2f,
                    text = "FINAL CLUTCH",
                    fontStyle = EditorFontStyle.ANTON,
                    fontSizeSp = 84f,
                    textColor = Color(0xFFFFFFFF),
                    isUppercase = true,
                    strokeEnabled = true,
                    strokeColor = Color(0xFF080A10),
                    strokeWidth = 9f,
                    shadowEnabled = true,
                    shadowColor = Color(0xE600E5FF),
                    shadowBlur = 18f
                ),
                TextLayer(
                    id = "g_sub",
                    name = "Sub Tag",
                    xFraction = 0.50f,
                    yFraction = 0.76f,
                    scale = 0.95f,
                    text = "SEASON 04 FINALS • 4K",
                    fontStyle = EditorFontStyle.SPACE_GROTESK,
                    fontSizeSp = 30f,
                    textColor = Color(0xFF0B0D14),
                    isUppercase = true,
                    strokeEnabled = false,
                    shadowEnabled = false,
                    boxEnabled = true,
                    boxColor = Color(0xFF00E5FF),
                    boxCornerRadius = 10f
                )
            )
        ),
        StarterTemplate(
            id = "tpl_cinematic_noir",
            title = "Midnight Cut",
            subtitle = "16:9 Film Poster",
            category = TemplateCategory.CINEMATIC,
            aspectPreset = AspectRatioPreset.LANDSCAPE_16_9,
            background = CanvasBackground.DrawableAsset(
                resId = R.drawable.img_tpl_cinematic_1796391412583,
                label = "Rain Rooftop"
            ),
            overlayDimAlpha = 0.30f,
            layers = listOf(
                StickerLayer(
                    id = "c_frame",
                    name = "Cinema Frame",
                    xFraction = 0.50f,
                    yFraction = 0.50f,
                    scale = 2.6f,
                    opacity = 0.45f,
                    kind = StickerKind.ROUNDED_RECT_FRAME,
                    primaryColor = Color(0xFFFFC857),
                    secondaryColor = Color.Transparent
                ),
                TextLayer(
                    id = "c_kicker",
                    name = "Director Tag",
                    xFraction = 0.50f,
                    yFraction = 0.25f,
                    text = "AN ORIGINAL SHORT FILM",
                    fontStyle = EditorFontStyle.JETBRAINS_MONO,
                    fontSizeSp = 22f,
                    textColor = Color(0xFFFFC857),
                    isUppercase = true,
                    letterSpacing = 0.16f,
                    strokeEnabled = false,
                    shadowEnabled = true,
                    shadowColor = Color(0xCC000000),
                    shadowBlur = 10f
                ),
                TextLayer(
                    id = "c_title",
                    name = "Film Title",
                    xFraction = 0.50f,
                    yFraction = 0.50f,
                    scale = 1.0f,
                    text = "AFTER THE RAIN",
                    fontStyle = EditorFontStyle.PLAYFAIR,
                    fontSizeSp = 74f,
                    textColor = Color(0xFFF6F7FB),
                    isUppercase = true,
                    strokeEnabled = true,
                    strokeColor = Color(0xFF0B0D14),
                    strokeWidth = 5f,
                    shadowEnabled = true,
                    shadowColor = Color(0xEE000000),
                    shadowBlur = 22f
                ),
                StickerLayer(
                    id = "c_play",
                    name = "Trailer Play",
                    xFraction = 0.50f,
                    yFraction = 0.77f,
                    scale = 0.85f,
                    kind = StickerKind.PLAY_BADGE,
                    primaryColor = Color(0xFFFFC857),
                    secondaryColor = Color(0xFF0B0D14)
                )
            )
        ),
        StarterTemplate(
            id = "tpl_music_synth",
            title = "Neon Horizon",
            subtitle = "1:1 Album / Mix",
            category = TemplateCategory.MUSIC,
            aspectPreset = AspectRatioPreset.SQUARE_1_1,
            background = CanvasBackground.DrawableAsset(
                resId = R.drawable.img_tpl_music_1796391412742,
                label = "Synthwave Studio"
            ),
            overlayDimAlpha = 0.22f,
            layers = listOf(
                StickerLayer(
                    id = "m_note",
                    name = "Beat Icon",
                    xFraction = 0.18f,
                    yFraction = 0.20f,
                    scale = 0.95f,
                    rotation = -10f,
                    kind = StickerKind.MUSIC_NOTE,
                    primaryColor = Color(0xFFFF5484),
                    secondaryColor = Color(0xFF7C5CFF)
                ),
                StickerLayer(
                    id = "m_sparkle",
                    name = "Sparkle",
                    xFraction = 0.84f,
                    yFraction = 0.22f,
                    scale = 0.9f,
                    kind = StickerKind.SPARKLE_STAR,
                    primaryColor = Color(0xFF00E5FF),
                    secondaryColor = Color(0xFFFFFFFF)
                ),
                TextLayer(
                    id = "m_title",
                    name = "Track Title",
                    xFraction = 0.50f,
                    yFraction = 0.44f,
                    text = "MIDNIGHT\nSYNTH",
                    fontStyle = EditorFontStyle.BEBAS_NEUE,
                    fontSizeSp = 88f,
                    textColor = Color(0xFFFFFFFF),
                    isUppercase = true,
                    strokeEnabled = true,
                    strokeColor = Color(0xFF2B0F4C),
                    strokeWidth = 8f,
                    shadowEnabled = true,
                    shadowColor = Color(0xE6FF5484),
                    shadowBlur = 18f
                ),
                TextLayer(
                    id = "m_sub",
                    name = "Artist Tag",
                    xFraction = 0.50f,
                    yFraction = 0.78f,
                    text = "LO-FI • REMIX SESSION",
                    fontStyle = EditorFontStyle.MONTSERRAT,
                    fontSizeSp = 26f,
                    textColor = Color.White,
                    isUppercase = true,
                    strokeEnabled = false,
                    shadowEnabled = false,
                    boxEnabled = true,
                    boxColor = Color(0xFF7C5CFF),
                    boxCornerRadius = 18f
                )
            )
        ),
        StarterTemplate(
            id = "tpl_creator_vlog",
            title = "Studio Setup",
            subtitle = "16:9 Creator Vlog",
            category = TemplateCategory.VLOG,
            aspectPreset = AspectRatioPreset.LANDSCAPE_16_9,
            background = CanvasBackground.DrawableAsset(
                resId = R.drawable.img_tpl_vlog_1796391413707,
                label = "Creator Desk"
            ),
            overlayDimAlpha = 0.22f,
            layers = listOf(
                StickerLayer(
                    id = "v_rec",
                    name = "REC Indicator",
                    xFraction = 0.14f,
                    yFraction = 0.18f,
                    scale = 0.9f,
                    kind = StickerKind.RECORD_DOT,
                    primaryColor = Color(0xFFFF3B5C),
                    secondaryColor = Color.White
                ),
                TextLayer(
                    id = "v_headline",
                    name = "Vlog Title",
                    xFraction = 0.42f,
                    yFraction = 0.45f,
                    rotation = -1.5f,
                    text = "MY 2026\nDESK TOUR",
                    fontStyle = EditorFontStyle.OSWALD,
                    fontSizeSp = 74f,
                    textColor = Color(0xFFFFFFFF),
                    isUppercase = true,
                    strokeEnabled = true,
                    strokeColor = Color(0xFF0B0D14),
                    strokeWidth = 8f,
                    shadowEnabled = true,
                    shadowColor = Color(0xD9000000),
                    shadowBlur = 14f
                ),
                TextLayer(
                    id = "v_pill",
                    name = "Gear Callout",
                    xFraction = 0.36f,
                    yFraction = 0.78f,
                    text = "FULL GEAR BREAKDOWN",
                    fontStyle = EditorFontStyle.SPACE_GROTESK,
                    fontSizeSp = 26f,
                    textColor = Color(0xFF0B0D14),
                    isUppercase = true,
                    strokeEnabled = false,
                    shadowEnabled = false,
                    boxEnabled = true,
                    boxColor = Color(0xFFFFC857),
                    boxCornerRadius = 10f
                ),
                StickerLayer(
                    id = "v_arrow",
                    name = "Pointer Arrow",
                    xFraction = 0.80f,
                    yFraction = 0.56f,
                    scale = 1.15f,
                    rotation = -14f,
                    kind = StickerKind.ARROW_RIGHT,
                    primaryColor = Color(0xFFFF5484),
                    secondaryColor = Color(0xFFFFC857),
                    hasStroke = true
                )
            )
        ),
        StarterTemplate(
            id = "tpl_vertical_shorts",
            title = "Vertical Drop",
            subtitle = "9:16 Cover / Reel",
            category = TemplateCategory.GAMING,
            aspectPreset = AspectRatioPreset.PORTRAIT_9_16,
            background = CanvasBackground.Gradient(
                startColor = Color(0xFF240B36),
                endColor = Color(0xFFC31432),
                angleDegrees = 145f,
                label = "Crimson Pulse"
            ),
            overlayDimAlpha = 0.10f,
            layers = listOf(
                StickerLayer(
                    id = "s_crown",
                    name = "Pro Crown",
                    xFraction = 0.50f,
                    yFraction = 0.24f,
                    scale = 1.25f,
                    kind = StickerKind.CROWN,
                    primaryColor = Color(0xFFFFD600),
                    secondaryColor = Color(0xFFFF8A00),
                    hasStroke = true
                ),
                TextLayer(
                    id = "s_title",
                    name = "Cover Title",
                    xFraction = 0.50f,
                    yFraction = 0.48f,
                    text = "TOP 5\nPRO EDITS",
                    fontStyle = EditorFontStyle.ANTON,
                    fontSizeSp = 86f,
                    textColor = Color.White,
                    isUppercase = true,
                    strokeEnabled = true,
                    strokeColor = Color(0xFF14071F),
                    strokeWidth = 9f,
                    shadowEnabled = true,
                    shadowColor = Color(0xCC000000),
                    shadowBlur = 16f
                ),
                TextLayer(
                    id = "s_cta",
                    name = "CTA Pill",
                    xFraction = 0.50f,
                    yFraction = 0.72f,
                    text = "WATCH NOW",
                    fontStyle = EditorFontStyle.SPACE_GROTESK,
                    fontSizeSp = 32f,
                    textColor = Color.White,
                    isUppercase = true,
                    strokeEnabled = false,
                    shadowEnabled = false,
                    boxEnabled = true,
                    boxColor = Color(0xFF00B8D4),
                    boxCornerRadius = 20f
                )
            )
        ),
        StarterTemplate(
            id = "tpl_vlog_clean",
            title = "Bold Minimal",
            subtitle = "16:9 Gradient Promo",
            category = TemplateCategory.VLOG,
            aspectPreset = AspectRatioPreset.LANDSCAPE_16_9,
            background = CanvasBackground.Gradient(
                startColor = Color(0xFF12152B),
                endColor = Color(0xFF311B92),
                angleDegrees = 135f,
                label = "Studio Indigo"
            ),
            overlayDimAlpha = 0.08f,
            layers = listOf(
                StickerLayer(
                    id = "b_ring",
                    name = "Glow Ring",
                    xFraction = 0.78f,
                    yFraction = 0.50f,
                    scale = 1.6f,
                    opacity = 0.75f,
                    kind = StickerKind.CIRCLE_GLOW,
                    primaryColor = Color(0xFF00E5FF),
                    secondaryColor = Color(0xFF7C5CFF)
                ),
                TextLayer(
                    id = "b_tag",
                    name = "Episode Badge",
                    xFraction = 0.32f,
                    yFraction = 0.28f,
                    text = "NEW EPISODE",
                    fontStyle = EditorFontStyle.JETBRAINS_MONO,
                    fontSizeSp = 24f,
                    textColor = Color(0xFF0B0D14),
                    isUppercase = true,
                    strokeEnabled = false,
                    shadowEnabled = false,
                    boxEnabled = true,
                    boxColor = Color(0xFF2EE59D),
                    boxCornerRadius = 8f
                ),
                TextLayer(
                    id = "b_title",
                    name = "Hero Text",
                    xFraction = 0.39f,
                    yFraction = 0.54f,
                    text = "CREATOR\nMASTERCLASS",
                    fontStyle = EditorFontStyle.MONTSERRAT,
                    fontSizeSp = 68f,
                    textColor = Color.White,
                    isUppercase = true,
                    strokeEnabled = true,
                    strokeColor = Color(0xFF0B0D14),
                    strokeWidth = 6f,
                    shadowEnabled = true,
                    shadowColor = Color(0xAA000000),
                    shadowBlur = 16f
                )
            )
        )
    )
}
