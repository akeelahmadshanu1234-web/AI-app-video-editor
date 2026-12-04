package com.example.studio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.studio.data.StudioCatalog
import com.example.studio.model.CanvasBackground
import com.example.studio.model.CanvasLayer
import com.example.studio.model.EditorFontStyle
import com.example.studio.model.EditorToolTab
import com.example.studio.model.ImageLayer
import com.example.studio.model.StarterTemplate
import com.example.studio.model.StickerKind
import com.example.studio.model.StickerLayer
import com.example.studio.model.TemplateCategory
import com.example.studio.model.TextLayer
import com.example.studio.render.StickerPainter
import com.example.studio.viewmodel.StudioUiState
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighest
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVoid
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun StudioToolDock(
    state: StudioUiState,
    onSelectTab: (EditorToolTab) -> Unit,
    onSelectCategory: (TemplateCategory) -> Unit,
    onApplyTemplate: (StarterTemplate) -> Unit,
    onAddText: () -> Unit,
    onUpdateText: (Boolean, (TextLayer) -> TextLayer) -> Unit,
    onBeginTransform: () -> Unit,
    onEndTransform: () -> Unit,
    onUpdateTransform: (String, Float, Float, Float, Float) -> Unit,
    onUpdateOpacity: (Float) -> Unit,
    onPickBackgroundPhoto: () -> Unit,
    onPickImageLayer: () -> Unit,
    onSetBackground: (CanvasBackground) -> Unit,
    onSetOverlayDim: (Float, Boolean) -> Unit,
    onAddSticker: (StickerKind) -> Unit,
    onUpdateStickerColor: (Color) -> Unit,
    onToggleStickerStroke: () -> Unit,
    onToggleImageBorder: () -> Unit,
    onSelectLayer: (String?) -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDuplicateLayer: () -> Unit,
    onDeleteLayer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioSurface)
    ) {
        // Tab selector strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EditorToolTab.entries.forEach { tab ->
                val selected = state.activeTab == tab
                val icon = when (tab) {
                    EditorToolTab.TEMPLATES -> Icons.Rounded.AutoAwesome
                    EditorToolTab.TEXT -> Icons.Rounded.TextFields
                    EditorToolTab.MEDIA -> Icons.Rounded.Wallpaper
                    EditorToolTab.STICKERS -> Icons.Rounded.Add
                    EditorToolTab.LAYERS -> Icons.Rounded.Layers
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) StudioViolet else StudioSurfaceElevated,
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("tab_${tab.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else StudioTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else StudioTextSecondary
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(StudioBorder.copy(alpha = 0.5f))
        )

        // Active Panel Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (state.activeTab) {
                EditorToolTab.TEMPLATES -> TemplatesPanel(
                    selectedCategory = state.selectedTemplateCategory,
                    activeTemplateId = state.activeTemplateId,
                    onSelectCategory = onSelectCategory,
                    onApplyTemplate = onApplyTemplate
                )
                EditorToolTab.TEXT -> TextEditorPanel(
                    selectedLayer = state.selectedLayer,
                    onAddText = onAddText,
                    onUpdateText = onUpdateText,
                    onBeginTransform = onBeginTransform,
                    onEndTransform = onEndTransform,
                    onUpdateTransform = onUpdateTransform
                )
                EditorToolTab.MEDIA -> MediaAndBackgroundPanel(
                    document = state.document,
                    selectedLayer = state.selectedLayer,
                    onPickBackgroundPhoto = onPickBackgroundPhoto,
                    onPickImageLayer = onPickImageLayer,
                    onSetBackground = onSetBackground,
                    onSetOverlayDim = onSetOverlayDim,
                    onBeginTransform = onBeginTransform,
                    onEndTransform = onEndTransform,
                    onToggleImageBorder = onToggleImageBorder
                )
                EditorToolTab.STICKERS -> StickersPanel(
                    selectedLayer = state.selectedLayer,
                    onAddSticker = onAddSticker,
                    onUpdateStickerColor = onUpdateStickerColor,
                    onToggleStickerStroke = onToggleStickerStroke,
                    onBeginTransform = onBeginTransform,
                    onEndTransform = onEndTransform,
                    onUpdateTransform = onUpdateTransform
                )
                EditorToolTab.LAYERS -> LayersPanel(
                    layers = state.document.layers,
                    selectedLayerId = state.selectedLayerId,
                    onSelectLayer = onSelectLayer,
                    onBringForward = onBringForward,
                    onSendBackward = onSendBackward,
                    onDuplicate = onDuplicateLayer,
                    onDelete = onDeleteLayer,
                    onBeginTransform = onBeginTransform,
                    onEndTransform = onEndTransform,
                    onUpdateTransform = onUpdateTransform,
                    onUpdateOpacity = onUpdateOpacity
                )
            }
        }
    }
}

@Composable
private fun TemplatesPanel(
    selectedCategory: TemplateCategory,
    activeTemplateId: String,
    onSelectCategory: (TemplateCategory) -> Unit,
    onApplyTemplate: (StarterTemplate) -> Unit
) {
    val filtered = if (selectedCategory == TemplateCategory.ALL) {
        StudioCatalog.starterTemplates
    } else {
        StudioCatalog.starterTemplates.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 10.dp)
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(TemplateCategory.entries) { category ->
                val isSelected = category == selectedCategory
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(category) },
                    label = {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioViolet,
                        selectedLabelColor = Color.White,
                        containerColor = StudioSurfaceElevated,
                        labelColor = StudioTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = StudioBorder,
                        selectedBorderColor = StudioViolet
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { tpl ->
                val isActive = tpl.id == activeTemplateId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier
                        .width(176.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = if (isActive) 2.dp else 1.dp,
                            color = if (isActive) StudioCyan else StudioBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onApplyTemplate(tpl) }
                        .testTag("template_${tpl.id}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(98.dp)
                        ) {
                            when (val bg = tpl.background) {
                                is CanvasBackground.DrawableAsset -> {
                                    Image(
                                        painter = painterResource(id = bg.resId),
                                        contentDescription = tpl.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                is CanvasBackground.Gradient -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(bg.startColor, bg.endColor)
                                                )
                                            )
                                    )
                                }
                                is CanvasBackground.Solid -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(bg.color)
                                    )
                                }
                                is CanvasBackground.ImageUri -> Unit
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f))
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = StudioVoid.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = tpl.aspectPreset.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioCyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            val sampleTitle = tpl.layers
                                .filterIsInstance<TextLayer>()
                                .maxByOrNull { it.fontSizeSp }
                            if (sampleTitle != null) {
                                Text(
                                    text = sampleTitle.text.replace("\n", " "),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = sampleTitle.fontStyle.fontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 10.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = tpl.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tpl.category.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextEditorPanel(
    selectedLayer: CanvasLayer?,
    onAddText: () -> Unit,
    onUpdateText: (Boolean, (TextLayer) -> TextLayer) -> Unit,
    onBeginTransform: () -> Unit,
    onEndTransform: () -> Unit,
    onUpdateTransform: (String, Float, Float, Float, Float) -> Unit
) {
    val textLayer = selectedLayer as? TextLayer

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onAddText,
            colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_text_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_add_text), style = MaterialTheme.typography.titleSmall)
        }

        if (textLayer == null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StudioSurfaceElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Select any headline on the canvas (or tap Add Headline above) to customize font, outline, shadow, and highlight box.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTextSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            OutlinedTextField(
                value = textLayer.text,
                onValueChange = { newText ->
                    onUpdateText(false) { it.copy(text = newText) }
                },
                label = { Text("Headline Text") },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioCyan,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = StudioTextPrimary,
                    unfocusedTextColor = StudioTextPrimary,
                    focusedLabelColor = StudioCyan,
                    unfocusedLabelColor = StudioTextSecondary,
                    focusedContainerColor = StudioSurfaceElevated,
                    unfocusedContainerColor = StudioSurfaceElevated
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("headline_text_input")
            )

            // Font Style Selector
            Text(
                text = "Font Style",
                style = MaterialTheme.typography.labelMedium,
                color = StudioTextSecondary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EditorFontStyle.entries) { font ->
                    val isSelected = textLayer.fontStyle == font
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) StudioViolet else StudioSurfaceElevated,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                1.dp,
                                if (isSelected) StudioCyan else StudioBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                onUpdateText(true) { it.copy(fontStyle = font) }
                            }
                            .testTag("font_${font.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = font.displayName,
                                fontFamily = font.fontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Bold & Uppercase toggles + Font Size
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TogglePillButton(
                    label = "Bold",
                    icon = Icons.Rounded.FormatBold,
                    checked = textLayer.isBold,
                    onClick = { onUpdateText(true) { it.copy(isBold = !it.isBold) } },
                    modifier = Modifier.weight(1f)
                )
                TogglePillButton(
                    label = "ALL CAPS",
                    icon = Icons.Rounded.TextFields,
                    checked = textLayer.isUppercase,
                    onClick = { onUpdateText(true) { it.copy(isUppercase = !it.isUppercase) } },
                    modifier = Modifier.weight(1f)
                )
            }

            StudioSliderRow(
                label = "Font Size",
                valueLabel = "${textLayer.fontSizeSp.roundToInt()} pt",
                value = textLayer.fontSizeSp,
                valueRange = 20f..130f,
                onValueChange = { size ->
                    onBeginTransform()
                    onUpdateText(false) { it.copy(fontSizeSp = size) }
                },
                onValueChangeFinished = onEndTransform
            )

            // Text Color Swatches
            Text(
                text = "Text Color",
                style = MaterialTheme.typography.labelMedium,
                color = StudioTextSecondary
            )
            ColorSwatchRow(
                colors = StudioCatalog.textPaletteColors,
                selectedColor = textLayer.textColor,
                onSelect = { color ->
                    onUpdateText(true) { it.copy(textColor = color) }
                }
            )

            // Background Highlight Box
            SectionSwitchCard(
                title = "Background Highlight Box",
                checked = textLayer.boxEnabled,
                onCheckedChange = { enabled ->
                    onUpdateText(true) { it.copy(boxEnabled = enabled) }
                }
            ) {
                ColorSwatchRow(
                    colors = StudioCatalog.textPaletteColors,
                    selectedColor = textLayer.boxColor,
                    onSelect = { color ->
                        onUpdateText(true) { it.copy(boxColor = color) }
                    }
                )
                StudioSliderRow(
                    label = "Box Corner",
                    valueLabel = "${textLayer.boxCornerRadius.roundToInt()} px",
                    value = textLayer.boxCornerRadius,
                    valueRange = 0f..32f,
                    onValueChange = { r ->
                        onBeginTransform()
                        onUpdateText(false) { it.copy(boxCornerRadius = r) }
                    },
                    onValueChangeFinished = onEndTransform
                )
            }

            // Text Stroke / Outline
            SectionSwitchCard(
                title = "Text Stroke / Outline",
                checked = textLayer.strokeEnabled,
                onCheckedChange = { enabled ->
                    onUpdateText(true) { it.copy(strokeEnabled = enabled) }
                }
            ) {
                ColorSwatchRow(
                    colors = listOf(
                        Color(0xFF0A0C12),
                        Color.White,
                        StudioViolet,
                        StudioCyan,
                        Color(0xFFFF2E63),
                        Color(0xFFFFD600)
                    ),
                    selectedColor = textLayer.strokeColor,
                    onSelect = { color ->
                        onUpdateText(true) { it.copy(strokeColor = color) }
                    }
                )
                StudioSliderRow(
                    label = "Outline Width",
                    valueLabel = "${textLayer.strokeWidth.roundToInt()} px",
                    value = textLayer.strokeWidth,
                    valueRange = 2f..18f,
                    onValueChange = { w ->
                        onBeginTransform()
                        onUpdateText(false) { it.copy(strokeWidth = w) }
                    },
                    onValueChangeFinished = onEndTransform
                )
            }

            // Drop Shadow
            SectionSwitchCard(
                title = "Drop Shadow",
                checked = textLayer.shadowEnabled,
                onCheckedChange = { enabled ->
                    onUpdateText(true) { it.copy(shadowEnabled = enabled) }
                }
            ) {
                StudioSliderRow(
                    label = "Shadow Glow",
                    valueLabel = "${textLayer.shadowBlur.roundToInt()} px",
                    value = textLayer.shadowBlur,
                    valueRange = 2f..32f,
                    onValueChange = { blur ->
                        onBeginTransform()
                        onUpdateText(false) { it.copy(shadowBlur = blur) }
                    },
                    onValueChangeFinished = onEndTransform
                )
            }

            // Fine Rotation & Scale
            StudioSliderRow(
                label = "Rotate",
                valueLabel = "${textLayer.rotation.roundToInt()}°",
                value = textLayer.rotation,
                valueRange = -180f..180f,
                onValueChange = { rot ->
                    onBeginTransform()
                    onUpdateTransform(
                        textLayer.id,
                        textLayer.xFraction,
                        textLayer.yFraction,
                        textLayer.scale,
                        rot
                    )
                },
                onValueChangeFinished = onEndTransform
            )
        }
    }
}

@Composable
private fun MediaAndBackgroundPanel(
    document: com.example.studio.model.EditorDocument,
    selectedLayer: CanvasLayer?,
    onPickBackgroundPhoto: () -> Unit,
    onPickImageLayer: () -> Unit,
    onSetBackground: (CanvasBackground) -> Unit,
    onSetOverlayDim: (Float, Boolean) -> Unit,
    onBeginTransform: () -> Unit,
    onEndTransform: () -> Unit,
    onToggleImageBorder: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPickBackgroundPhoto,
                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .border(1.dp, StudioViolet, RoundedCornerShape(12.dp))
                    .testTag("pick_bg_photo_button")
            ) {
                Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_set_bg_photo), color = Color.White, maxLines = 1)
            }

            Button(
                onClick = onPickImageLayer,
                colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("add_photo_layer_button")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_add_image_layer), maxLines = 1)
            }
        }

        if (selectedLayer is ImageLayer) {
            SectionSwitchCard(
                title = "Selected Photo Frame Border",
                checked = selectedLayer.borderEnabled,
                onCheckedChange = { onToggleImageBorder() }
            ) {}
        }

        StudioSliderRow(
            label = "Backdrop Contrast Dim",
            valueLabel = "${(document.overlayDimAlpha * 100).roundToInt()}%",
            value = document.overlayDimAlpha,
            valueRange = 0f..0.75f,
            onValueChange = { alpha ->
                onBeginTransform()
                onSetOverlayDim(alpha, false)
            },
            onValueChangeFinished = onEndTransform
        )

        Text(
            text = "Studio Gradients",
            style = MaterialTheme.typography.labelMedium,
            color = StudioTextSecondary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(StudioCatalog.gradientPresets) { grad ->
                val isSelected = document.background == grad
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSetBackground(grad) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 72.dp, height = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(grad.startColor, grad.endColor)))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) StudioCyan else StudioBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = grad.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) StudioCyan else StudioTextSecondary
                    )
                }
            }
        }

        Text(
            text = "Solid Colors",
            style = MaterialTheme.typography.labelMedium,
            color = StudioTextSecondary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(StudioCatalog.solidColors) { (name, color) ->
                val bg = CanvasBackground.Solid(color, name)
                val isSelected = (document.background as? CanvasBackground.Solid)?.color == color
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) StudioCyan else StudioBorder,
                            shape = CircleShape
                        )
                        .clickable { onSetBackground(bg) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = name,
                            tint = if (color == Color(0xFFF6F7FB)) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StickersPanel(
    selectedLayer: CanvasLayer?,
    onAddSticker: (StickerKind) -> Unit,
    onUpdateStickerColor: (Color) -> Unit,
    onToggleStickerStroke: () -> Unit,
    onBeginTransform: () -> Unit,
    onEndTransform: () -> Unit,
    onUpdateTransform: (String, Float, Float, Float, Float) -> Unit
) {
    val stickerLayer = selectedLayer as? StickerLayer

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (stickerLayer != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StudioSurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Style: ${stickerLayer.kind.label}",
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioCyan
                        )
                        TogglePillButton(
                            label = "Outline",
                            icon = Icons.Rounded.AutoAwesome,
                            checked = stickerLayer.hasStroke,
                            onClick = onToggleStickerStroke
                        )
                    }
                    ColorSwatchRow(
                        colors = StudioCatalog.textPaletteColors,
                        selectedColor = stickerLayer.primaryColor,
                        onSelect = onUpdateStickerColor
                    )
                    StudioSliderRow(
                        label = "Size",
                        valueLabel = "${(stickerLayer.scale * 100).roundToInt()}%",
                        value = stickerLayer.scale,
                        valueRange = 0.3f..3.0f,
                        onValueChange = { s ->
                            onBeginTransform()
                            onUpdateTransform(
                                stickerLayer.id,
                                stickerLayer.xFraction,
                                stickerLayer.yFraction,
                                s,
                                stickerLayer.rotation
                            )
                        },
                        onValueChangeFinished = onEndTransform
                    )
                }
            }
        }

        Text(
            text = "Tap a badge or shape to add to canvas",
            style = MaterialTheme.typography.labelMedium,
            color = StudioTextSecondary
        )

        val rows = StickerKind.entries.chunked(4)
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { kind ->
                    val previewLayer = StickerLayer(
                        id = "preview_${kind.name}",
                        kind = kind,
                        primaryColor = StudioViolet,
                        secondaryColor = StudioCyan
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier
                            .weight(1f)
                            .height(78.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                            .clickable { onAddSticker(kind) }
                            .testTag("sticker_${kind.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Canvas(modifier = Modifier.size(36.dp)) {
                                drawIntoCanvas { c ->
                                    StickerPainter.drawSticker(c.nativeCanvas, size.minDimension, previewLayer)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = kind.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayersPanel(
    layers: List<CanvasLayer>,
    selectedLayerId: String?,
    onSelectLayer: (String?) -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: (String) -> Unit,
    onBeginTransform: () -> Unit,
    onEndTransform: () -> Unit,
    onUpdateTransform: (String, Float, Float, Float, Float) -> Unit,
    onUpdateOpacity: (Float) -> Unit
) {
    val selectedLayer = layers.firstOrNull { it.id == selectedLayerId }
    val displayLayers = layers.reversed() // Frontmost layer on top

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (selectedLayer != null) {
            item(key = "selected_controls") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StudioCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Transform: ${selectedLayer.name}",
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioCyan
                        )
                        StudioSliderRow(
                            label = "Opacity",
                            valueLabel = "${(selectedLayer.opacity * 100).roundToInt()}%",
                            value = selectedLayer.opacity,
                            valueRange = 0.1f..1.0f,
                            onValueChange = { op ->
                                onBeginTransform()
                                onUpdateOpacity(op)
                            },
                            onValueChangeFinished = onEndTransform
                        )
                        StudioSliderRow(
                            label = "Scale",
                            valueLabel = "${(selectedLayer.scale * 100).roundToInt()}%",
                            value = selectedLayer.scale,
                            valueRange = 0.25f..3.5f,
                            onValueChange = { s ->
                                onBeginTransform()
                                onUpdateTransform(
                                    selectedLayer.id,
                                    selectedLayer.xFraction,
                                    selectedLayer.yFraction,
                                    s,
                                    selectedLayer.rotation
                                )
                            },
                            onValueChangeFinished = onEndTransform
                        )
                        StudioSliderRow(
                            label = "Rotation",
                            valueLabel = "${selectedLayer.rotation.roundToInt()}°",
                            value = selectedLayer.rotation,
                            valueRange = -180f..180f,
                            onValueChange = { rot ->
                                onBeginTransform()
                                onUpdateTransform(
                                    selectedLayer.id,
                                    selectedLayer.xFraction,
                                    selectedLayer.yFraction,
                                    selectedLayer.scale,
                                    rot
                                )
                            },
                            onValueChangeFinished = onEndTransform
                        )
                    }
                }
            }
        }

        if (displayLayers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No foreground layers yet. Add a Headline, Sticker, or Photo Layer to build your composition.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioTextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(displayLayers, key = { it.id }) { layer ->
                val isSelected = layer.id == selectedLayerId
                val typeIcon = when (layer) {
                    is TextLayer -> Icons.Rounded.TextFields
                    is StickerLayer -> Icons.Rounded.AutoAwesome
                    is ImageLayer -> Icons.Rounded.Image
                }
                val typeTag = when (layer) {
                    is TextLayer -> "TEXT"
                    is StickerLayer -> "STICKER"
                    is ImageLayer -> "PHOTO"
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) StudioSurfaceHighest else StudioSurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            1.dp,
                            if (isSelected) StudioCyan else StudioBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectLayer(layer.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = typeIcon,
                            contentDescription = typeTag,
                            tint = if (isSelected) StudioCyan else StudioViolet,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = layer.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$typeTag • ${(layer.scale * 100).roundToInt()}% • ${layer.rotation.roundToInt()}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextSecondary
                            )
                        }

                        if (isSelected) {
                            IconButton(
                                onClick = onBringForward,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Bring forward", tint = StudioTextPrimary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = onSendBackward,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Send backward", tint = StudioTextPrimary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = onDuplicate,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = StudioTextPrimary, modifier = Modifier.size(17.dp))
                            }
                        }
                        IconButton(
                            onClick = { onDelete(layer.id) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete layer", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    colors: List<Color>,
    selectedColor: Color,
    onSelect: (Color) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(colors) { color ->
            val isSelected = color == selectedColor
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) StudioCyan else StudioBorder,
                        shape = CircleShape
                    )
                    .clickable { onSelect(color) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected color",
                        tint = if (color == Color.White || color == Color(0xFFFFD600)) Color.Black else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TogglePillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (checked) StudioViolet else StudioSurfaceElevated,
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, if (checked) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) Color.White else StudioTextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (checked) Color.White else StudioTextSecondary
            )
        }
    }
}

@Composable
private fun SectionSwitchCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = StudioSurfaceElevated,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = StudioTextPrimary
                )
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = StudioViolet,
                        uncheckedThumbColor = StudioTextSecondary,
                        uncheckedTrackColor = StudioVoid
                    )
                )
            }
            if (checked) {
                content()
            }
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = StudioTextSecondary
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall,
                color = StudioCyan
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = StudioCyan,
                activeTrackColor = StudioViolet,
                inactiveTrackColor = StudioBorder
            )
        )
    }
}
