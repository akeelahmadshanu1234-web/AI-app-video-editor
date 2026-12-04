package com.example.studio.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.example.R
import com.example.studio.model.CanvasBackground
import com.example.studio.model.CanvasLayer
import com.example.studio.model.EditorDocument
import com.example.studio.model.ImageLayer
import com.example.studio.model.StickerLayer
import com.example.studio.model.TextLayer
import com.example.studio.render.StickerPainter
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVoid
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun InteractiveCanvasStage(
    document: EditorDocument,
    selectedLayerId: String?,
    decodedBitmaps: Map<String, Bitmap>,
    onSelectLayer: (String?) -> Unit,
    onBeginTransform: () -> Unit,
    onUpdateTransform: (layerId: String, xFraction: Float, yFraction: Float, scale: Float, rotation: Float) -> Unit,
    onEndTransform: () -> Unit,
    onDoubleTapText: (String) -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedLayer = document.layers.firstOrNull { it.id == selectedLayerId }
    val selectedIndex = document.layers.indexOfFirst { it.id == selectedLayerId }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioVoid),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Main Artboard Stage
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val maxW = with(density) { maxWidth.toPx() }
            val maxH = with(density) { maxHeight.toPx() }
            val targetAspect = document.aspectRatioFloat.coerceIn(0.35f, 3.0f)

            val (artW, artH) = remember(maxW, maxH, targetAspect) {
                if (maxW / maxH > targetAspect) {
                    val h = maxH
                    (h * targetAspect) to h
                } else {
                    val w = maxW
                    w to (w / targetAspect)
                }
            }

            val artWdp = with(density) { artW.toDp() }
            val artHdp = with(density) { artH.toDp() }

            ArtboardCanvas(
                document = document,
                selectedLayerId = selectedLayerId,
                decodedBitmaps = decodedBitmaps,
                canvasWidthPx = artW,
                canvasHeightPx = artH,
                onSelectLayer = onSelectLayer,
                onBeginTransform = onBeginTransform,
                onUpdateTransform = onUpdateTransform,
                onEndTransform = onEndTransform,
                onDoubleTapText = onDoubleTapText,
                modifier = Modifier
                    .size(width = artWdp, height = artHdp)
                    .shadow(16.dp, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                    .testTag("editor_canvas")
            )
        }

        // Contextual Quick Layer Toolbar (always steady height so canvas doesn't jump)
        QuickLayerActionBar(
            selectedLayer = selectedLayer,
            canMoveForward = selectedIndex in 0 until document.layers.lastIndex,
            canMoveBackward = selectedIndex > 0,
            onBringForward = onBringForward,
            onSendBackward = onSendBackward,
            onDuplicate = onDuplicate,
            onDelete = onDelete,
            onEditText = {
                if (selectedLayer is TextLayer) {
                    onDoubleTapText(selectedLayer.id)
                }
            }
        )
    }
}

@Composable
private fun ArtboardCanvas(
    document: EditorDocument,
    selectedLayerId: String?,
    decodedBitmaps: Map<String, Bitmap>,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    onSelectLayer: (String?) -> Unit,
    onBeginTransform: () -> Unit,
    onUpdateTransform: (String, Float, Float, Float, Float) -> Unit,
    onEndTransform: () -> Unit,
    onDoubleTapText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentLayers by rememberUpdatedState(document.layers)
    val currentSelectedId by rememberUpdatedState(selectedLayerId)
    var showSnapCenterX by remember { mutableStateOf(false) }
    var showSnapCenterY by remember { mutableStateOf(false) }

    val docScale = (canvasWidthPx / document.canvasWidthPx.coerceAtLeast(1).toFloat()).coerceAtLeast(0.05f)
    val minStageDim = min(canvasWidthPx, canvasHeightPx)

    Box(
        modifier = modifier
            .clipToBounds()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onSelectLayer(null) }
                )
            }
            .pointerInput(canvasWidthPx, canvasHeightPx) {
                detectTransformGestures { _, pan, zoom, rotationChange ->
                    val selId = currentSelectedId ?: return@detectTransformGestures
                    val layer = currentLayers.firstOrNull { it.id == selId } ?: return@detectTransformGestures
                    onBeginTransform()
                    val newX = (layer.xFraction + pan.x / canvasWidthPx.coerceAtLeast(1f))
                    val newY = (layer.yFraction + pan.y / canvasHeightPx.coerceAtLeast(1f))
                    val newScale = (layer.scale * zoom).coerceIn(0.25f, 4.0f)
                    val newRot = layer.rotation + rotationChange
                    onUpdateTransform(selId, newX, newY, newScale, newRot)
                }
            }
    ) {
        // 1. Canvas Background
        CanvasBackgroundView(
            background = document.background,
            decodedBitmaps = decodedBitmaps,
            overlayDimAlpha = document.overlayDimAlpha
        )

        // 2. Layers
        document.layers.forEach { layer ->
            val isSelected = layer.id == selectedLayerId
            CanvasLayerNode(
                layer = layer,
                isSelected = isSelected,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                docScale = docScale,
                minStageDim = minStageDim,
                decodedBitmaps = decodedBitmaps,
                onSelect = { onSelectLayer(layer.id) },
                onDoubleTap = {
                    if (layer is TextLayer) onDoubleTapText(layer.id)
                },
                onDragStart = { onBeginTransform() },
                onDragDelta = { dx, dy ->
                    var nextX = (layer.xFraction + dx / canvasWidthPx.coerceAtLeast(1f)).coerceIn(0.03f, 0.97f)
                    var nextY = (layer.yFraction + dy / canvasHeightPx.coerceAtLeast(1f)).coerceIn(0.03f, 0.97f)
                    showSnapCenterX = abs(nextX - 0.5f) < 0.018f
                    showSnapCenterY = abs(nextY - 0.5f) < 0.018f
                    if (showSnapCenterX) nextX = 0.5f
                    if (showSnapCenterY) nextY = 0.5f
                    onUpdateTransform(layer.id, nextX, nextY, layer.scale, layer.rotation)
                },
                onDragEnd = {
                    showSnapCenterX = false
                    showSnapCenterY = false
                    onEndTransform()
                },
                onScaleDelta = { factor ->
                    onBeginTransform()
                    onUpdateTransform(
                        layer.id,
                        layer.xFraction,
                        layer.yFraction,
                        (layer.scale * factor).coerceIn(0.25f, 4.0f),
                        layer.rotation
                    )
                },
                onRotateDelta = { deg ->
                    onBeginTransform()
                    onUpdateTransform(
                        layer.id,
                        layer.xFraction,
                        layer.yFraction,
                        layer.scale,
                        layer.rotation + deg
                    )
                },
                onHandleGestureEnd = { onEndTransform() }
            )
        }

        // 3. Snap Alignment Guides
        if (showSnapCenterX || showSnapCenterY) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                if (showSnapCenterX) {
                    drawLine(
                        color = StudioCyan.copy(alpha = 0.85f),
                        start = Offset(size.width * 0.5f, 0f),
                        end = Offset(size.width * 0.5f, size.height),
                        strokeWidth = 2f,
                        pathEffect = dash
                    )
                }
                if (showSnapCenterY) {
                    drawLine(
                        color = StudioCyan.copy(alpha = 0.85f),
                        start = Offset(0f, size.height * 0.5f),
                        end = Offset(size.width, size.height * 0.5f),
                        strokeWidth = 2f,
                        pathEffect = dash
                    )
                }
            }
        }
    }
}

@Composable
private fun CanvasBackgroundView(
    background: CanvasBackground,
    decodedBitmaps: Map<String, Bitmap>,
    overlayDimAlpha: Float
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (background) {
            is CanvasBackground.Solid -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(background.color)
                )
            }
            is CanvasBackground.Gradient -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rad = Math.toRadians(background.angleDegrees.toDouble())
                    val dx = cos(rad).toFloat() * size.width * 0.5f
                    val dy = sin(rad).toFloat() * size.height * 0.5f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(background.startColor, background.endColor),
                            start = Offset(size.width * 0.5f - dx, size.height * 0.5f - dy),
                            end = Offset(size.width * 0.5f + dx, size.height * 0.5f + dy)
                        )
                    )
                }
            }
            is CanvasBackground.DrawableAsset -> {
                Image(
                    painter = painterResource(id = background.resId),
                    contentDescription = background.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            is CanvasBackground.ImageUri -> {
                val bmp = decodedBitmaps[background.uriString]
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = background.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(StudioSurfaceElevated)
                    )
                }
            }
        }

        if (overlayDimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF080A12).copy(alpha = overlayDimAlpha))
            )
        }
    }
}

@Composable
private fun CanvasLayerNode(
    layer: CanvasLayer,
    isSelected: Boolean,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    docScale: Float,
    minStageDim: Float,
    decodedBitmaps: Map<String, Bitmap>,
    onSelect: () -> Unit,
    onDoubleTap: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onScaleDelta: (Float) -> Unit,
    onRotateDelta: (Float) -> Unit,
    onHandleGestureEnd: () -> Unit
) {
    val currentLayer by rememberUpdatedState(layer)
    var nodeSize by remember { mutableStateOf(IntSize.Zero) }

    val centerX = layer.xFraction * canvasWidthPx
    val centerY = layer.yFraction * canvasHeightPx
    val offsetX = (centerX - nodeSize.width * 0.5f).roundToInt()
    val offsetY = (centerY - nodeSize.height * 0.5f).roundToInt()

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX, offsetY) }
            .onSizeChanged { nodeSize = it }
            .graphicsLayer {
                scaleX = layer.scale
                scaleY = layer.scale
                rotationZ = layer.rotation
                alpha = layer.opacity
            }
            .pointerInput(layer.id) {
                detectTapGestures(
                    onTap = { onSelect() },
                    onDoubleTap = {
                        onSelect()
                        onDoubleTap()
                    }
                )
            }
            .pointerInput(layer.id, canvasWidthPx, canvasHeightPx) {
                detectDragGestures(
                    onDragStart = {
                        onSelect()
                        onDragStart()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val rad = Math.toRadians(currentLayer.rotation.toDouble())
                        val cosA = cos(rad).toFloat()
                        val sinA = sin(rad).toFloat()
                        val s = currentLayer.scale
                        val sx = dragAmount.x * s
                        val sy = dragAmount.y * s
                        val worldDx = sx * cosA - sy * sinA
                        val worldDy = sx * sinA + sy * cosA
                        onDragDelta(worldDx, worldDy)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (isSelected) {
                        Modifier
                            .border(1.5.dp, StudioCyan, RoundedCornerShape(6.dp))
                            .padding(6.dp)
                    } else {
                        Modifier.padding(6.dp)
                    }
                )
        ) {
            when (layer) {
                is TextLayer -> CanvasTextContent(layer = layer, docScale = docScale)
                is StickerLayer -> CanvasStickerContent(layer = layer, minStageDim = minStageDim)
                is ImageLayer -> CanvasImageContent(
                    layer = layer,
                    minStageDim = minStageDim,
                    bitmap = decodedBitmaps[layer.uriString]
                )
            }
        }

        if (isSelected) {
            // Top-center Rotate handle
            Surface(
                shape = CircleShape,
                color = StudioViolet,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-20).dp)
                    .size(28.dp)
                    .border(1.5.dp, Color.White, CircleShape)
                    .pointerInput(layer.id) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onRotateDelta(dragAmount.x * 0.45f)
                            },
                            onDragEnd = { onHandleGestureEnd() },
                            onDragCancel = { onHandleGestureEnd() }
                        )
                    }
                    .testTag("rotate_handle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Rotate layer",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Bottom-right Resize handle
            Surface(
                shape = CircleShape,
                color = StudioCyan,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 10.dp)
                    .size(26.dp)
                    .border(1.5.dp, StudioVoid, CircleShape)
                    .pointerInput(layer.id) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val delta = (dragAmount.x + dragAmount.y) * 0.0045f
                                onScaleDelta(1f + delta)
                            },
                            onDragEnd = { onHandleGestureEnd() },
                            onDragCancel = { onHandleGestureEnd() }
                        )
                    }
                    .testTag("resize_handle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Resize layer",
                        tint = StudioVoid,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CanvasTextContent(
    layer: TextLayer,
    docScale: Float
) {
    val density = LocalDensity.current
    val displayText = if (layer.isUppercase) layer.text.uppercase() else layer.text
    val fontSizePx = layer.fontSizeSp * 1.48f * docScale
    val fontUnit = with(density) { (fontSizePx / density.fontScale).toSp() }
    val lineHeightUnit = with(density) { ((fontSizePx * 1.14f) / density.fontScale).toSp() }
    val strokeWidthPx = (layer.strokeWidth * 2.2f * docScale).coerceAtLeast(1f)
    val fontWeight = if (layer.isBold) FontWeight.Bold else FontWeight.Normal

    val boxPaddingH = with(density) { (fontSizePx * 0.40f).toDp() }
    val boxPaddingV = with(density) { (fontSizePx * 0.16f).toDp() }
    val boxCorner = with(density) { (layer.boxCornerRadius * docScale * 1.4f).toDp() }

    Box(
        modifier = Modifier
            .wrapContentSize()
            .then(
                if (layer.boxEnabled) {
                    Modifier
                        .background(layer.boxColor, RoundedCornerShape(boxCorner))
                        .padding(horizontal = boxPaddingH, vertical = boxPaddingV)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (layer.strokeEnabled) {
            Text(
                text = displayText,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontFamily = layer.fontStyle.fontFamily,
                    fontWeight = fontWeight,
                    fontSize = fontUnit,
                    lineHeight = lineHeightUnit,
                    letterSpacing = layer.letterSpacing.em,
                    color = layer.strokeColor,
                    drawStyle = Stroke(
                        width = strokeWidthPx,
                        join = StrokeJoin.Round
                    )
                )
            )
        }
        Text(
            text = displayText,
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = layer.fontStyle.fontFamily,
                fontWeight = fontWeight,
                fontSize = fontUnit,
                lineHeight = lineHeightUnit,
                letterSpacing = layer.letterSpacing.em,
                color = layer.textColor,
                shadow = if (layer.shadowEnabled) {
                    Shadow(
                        color = layer.shadowColor,
                        offset = Offset(0f, 4f * docScale),
                        blurRadius = layer.shadowBlur * docScale * 1.2f
                    )
                } else {
                    null
                }
            )
        )
    }
}

@Composable
private fun CanvasStickerContent(
    layer: StickerLayer,
    minStageDim: Float
) {
    val density = LocalDensity.current
    val boxDp = with(density) { (minStageDim * 0.24f).toDp() }
    Canvas(modifier = Modifier.size(boxDp)) {
        drawIntoCanvas { canvas ->
            StickerPainter.drawSticker(
                canvas = canvas.nativeCanvas,
                boxSizePx = size.minDimension,
                layer = layer,
                alphaMultiplier = 1f
            )
        }
    }
}

@Composable
private fun CanvasImageContent(
    layer: ImageLayer,
    minStageDim: Float,
    bitmap: Bitmap?
) {
    val density = LocalDensity.current
    val basePx = minStageDim * 0.42f
    val aspect = if (bitmap != null) {
        bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
    } else {
        1f
    }
    val wPx = if (aspect >= 1f) basePx else basePx * aspect
    val hPx = if (aspect >= 1f) basePx / aspect else basePx
    val wDp = with(density) { wPx.toDp() }
    val hDp = with(density) { hPx.toDp() }
    val cornerDp = with(density) { (min(wPx, hPx) * layer.cornerRadiusFraction).toDp() }
    val borderDp = with(density) { (minStageDim * 0.01f).coerceAtLeast(2f).toDp() }

    Box(
        modifier = Modifier
            .size(width = wDp, height = hDp)
            .clip(RoundedCornerShape(cornerDp))
            .then(
                if (layer.borderEnabled) {
                    Modifier.border(borderDp, layer.borderColor, RoundedCornerShape(cornerDp))
                } else {
                    Modifier
                }
            )
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = layer.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StudioSurfaceElevated)
            )
        }
    }
}

@Composable
private fun QuickLayerActionBar(
    selectedLayer: CanvasLayer?,
    canMoveForward: Boolean,
    canMoveBackward: Boolean,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onEditText: () -> Unit
) {
    Surface(
        color = StudioSurface,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .border(width = 1.dp, color = StudioBorder.copy(alpha = 0.5f))
    ) {
        if (selectedLayer == null) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Tap any element to move, pinch-resize, rotate, or style",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTextSecondary
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(StudioCyan)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = selectedLayer.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    if (selectedLayer is TextLayer) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StudioViolet.copy(alpha = 0.22f),
                            modifier = Modifier
                                .clickable(onClick = onEditText)
                                .testTag("quick_edit_text")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit text",
                                    tint = StudioCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioCyan
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBringForward,
                        enabled = canMoveForward,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bring_forward_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = stringResource(R.string.action_bring_forward),
                            tint = if (canMoveForward) MaterialTheme.colorScheme.onSurface else StudioTextSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onSendBackward,
                        enabled = canMoveBackward,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("send_backward_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = stringResource(R.string.action_send_backward),
                            tint = if (canMoveBackward) MaterialTheme.colorScheme.onSurface else StudioTextSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDuplicate,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("duplicate_layer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.action_duplicate),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_layer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
