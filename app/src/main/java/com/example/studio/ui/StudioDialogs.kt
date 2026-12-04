package com.example.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.studio.model.AspectRatioPreset
import com.example.studio.model.EditorDocument
import com.example.studio.model.ExportFormat
import com.example.studio.viewmodel.ExportSuccessState
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet

@Composable
fun CustomAspectRatioDialog(
    currentWidth: Int,
    currentHeight: Int,
    onDismiss: () -> Unit,
    onSelectPreset: (AspectRatioPreset) -> Unit,
    onApplyCustom: (Int, Int) -> Unit
) {
    var widthInput by remember(currentWidth) { mutableStateOf(currentWidth.toString()) }
    var heightInput by remember(currentHeight) { mutableStateOf(currentHeight.toString()) }

    val parsedW = widthInput.toIntOrNull()
    val parsedH = heightInput.toIntOrNull()
    val isValid = parsedW != null && parsedH != null && parsedW in 320..3840 && parsedH in 320..3840

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        titleContentColor = StudioTextPrimary,
        textContentColor = StudioTextSecondary,
        title = {
            Text(
                text = stringResource(R.string.custom_size_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Quick Aspect Presets",
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioTextSecondary
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AspectRatioPreset.LANDSCAPE_16_9,
                        AspectRatioPreset.SQUARE_1_1,
                        AspectRatioPreset.PORTRAIT_9_16,
                        AspectRatioPreset.CLASSIC_4_3
                    ).chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { preset ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = StudioSurfaceElevated,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                                        .clickable {
                                            onSelectPreset(preset)
                                            onDismiss()
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = StudioTextPrimary
                                        )
                                        Text(
                                            text = "${preset.widthPx}×${preset.heightPx}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Custom Size (320 – 3840 px)",
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioTextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = widthInput,
                        onValueChange = { widthInput = it.filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.custom_width_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StudioCyan,
                            unfocusedBorderColor = StudioBorder,
                            focusedTextColor = StudioTextPrimary,
                            unfocusedTextColor = StudioTextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_width_input")
                    )
                    OutlinedTextField(
                        value = heightInput,
                        onValueChange = { heightInput = it.filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.custom_height_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StudioCyan,
                            unfocusedBorderColor = StudioBorder,
                            focusedTextColor = StudioTextPrimary,
                            unfocusedTextColor = StudioTextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_height_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedW != null && parsedH != null && parsedW in 320..3840 && parsedH in 320..3840) {
                        onApplyCustom(parsedW, parsedH)
                        onDismiss()
                    }
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                modifier = Modifier.testTag("apply_custom_size_button")
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = StudioTextSecondary)
            }
        }
    )
}

@Composable
fun ExportImageDialog(
    document: EditorDocument,
    isExporting: Boolean,
    exportSuccess: ExportSuccessState?,
    onDismiss: () -> Unit,
    onExport: (ExportFormat, Int) -> Unit,
    onShare: (ExportSuccessState) -> Unit
) {
    var selectedFormat by remember { mutableStateOf(ExportFormat.PNG) }
    var scaleMultiplier by remember { mutableIntStateOf(1) }

    val outW = (document.canvasWidthPx * scaleMultiplier).coerceAtMost(4096)
    val outH = (document.canvasHeightPx * scaleMultiplier).coerceAtMost(4096)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        titleContentColor = StudioTextPrimary,
        textContentColor = StudioTextSecondary,
        title = {
            Text(
                text = stringResource(R.string.export_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            if (exportSuccess != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StudioEmerald,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "Saved to Pictures/FrameStudio",
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "${exportSuccess.fileName}\n${exportSuccess.widthPx} × ${exportSuccess.heightPx} px (${exportSuccess.format.label})",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioCyan
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Output Format",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExportFormat.entries.forEach { fmt ->
                            val isSelected = selectedFormat == fmt
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) StudioViolet else StudioSurfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        1.dp,
                                        if (isSelected) StudioCyan else StudioBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedFormat = fmt }
                                    .testTag("export_format_${fmt.extension}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = fmt.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (fmt == ExportFormat.PNG) "Lossless" else "High Quality",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) Color.White.copy(alpha = 0.85f) else StudioTextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Resolution",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(1 to "1x Standard", 2 to "2x Ultra HD").forEach { (scale, label) ->
                            val isSelected = scaleMultiplier == scale
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) StudioViolet else StudioSurfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        1.dp,
                                        if (isSelected) StudioCyan else StudioBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { scaleMultiplier = scale }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Final Export Size",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioTextSecondary
                            )
                            Text(
                                text = "$outW × $outH px",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioCyan
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (exportSuccess != null) {
                Button(
                    onClick = { onShare(exportSuccess) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                    modifier = Modifier.testTag("share_export_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            } else {
                Button(
                    onClick = { onExport(selectedFormat, scaleMultiplier) },
                    enabled = !isExporting,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                    modifier = Modifier.testTag("confirm_export_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Rendering...")
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.export_save_gallery))
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (exportSuccess != null) "Done" else stringResource(R.string.cancel), color = StudioTextSecondary)
            }
        }
    )
}

@Composable
fun QuickTextEditDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var draft by remember(initialText) { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        titleContentColor = StudioTextPrimary,
        title = {
            Text("Edit Headline", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                maxLines = 4,
                label = { Text("Title / Caption") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioCyan,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = StudioTextPrimary,
                    unfocusedTextColor = StudioTextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(draft)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioViolet)
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = StudioTextSecondary)
            }
        }
    )
}
