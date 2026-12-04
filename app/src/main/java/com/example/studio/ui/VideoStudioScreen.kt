package com.example.studio.ui

import android.content.Intent
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.studio.data.StudioCatalog
import com.example.studio.video.Media3VideoEngine
import com.example.studio.video.VideoEditorUiState
import com.example.studio.video.VideoEditorViewModel
import com.example.studio.video.VideoExportState
import com.example.studio.video.VideoFilterPreset
import com.example.studio.video.VideoOverlayPosition
import com.example.studio.video.VideoToolTab
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVoid
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun VideoStudioWorkspace(
    state: VideoEditorUiState,
    viewModel: VideoEditorViewModel,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.loadVideoUri(context, uri)
        }
    }

    if (state.sourceUri == null) {
        VideoEmptyStage(
            onPickVideo = {
                videoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            },
            modifier = modifier
        )
    } else {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val isWide = maxWidth >= 700.dp
            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    VideoPlayerStage(
                        state = state,
                        onPickAnother = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onExportClick = onExportClick,
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(StudioBorder)
                    )
                    VideoToolDock(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    VideoPlayerStage(
                        state = state,
                        onPickAnother = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onExportClick = onExportClick,
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxWidth()
                    )
                    VideoToolDock(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }

    if (state.exportState !is VideoExportState.Idle) {
        VideoExportProgressDialog(
            exportState = state.exportState,
            onDismiss = viewModel::dismissExportDialog,
            onShare = { uri ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Edited Video"))
            }
        )
    }
}

@Composable
private fun VideoEmptyStage(
    onPickVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioVoid)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = StudioSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, StudioBorder, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(StudioViolet.copy(alpha = 0.2f))
                        .border(1.5.dp, StudioCyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MovieCreation,
                        contentDescription = null,
                        tint = StudioCyan,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = "Video Studio Editor",
                    style = MaterialTheme.typography.titleLarge,
                    color = StudioTextPrimary
                )
                Text(
                    text = "Import any video clip to trim start & end, apply Cinema/Vivid/Noir filters, rotate, mute audio, burn custom title overlays, and export crisp MP4 video.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTextSecondary,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onPickVideo,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pick_video_button")
                ) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_pick_video), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayerStage(
    state: VideoEditorUiState,
    onPickAnother: () -> Unit,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sourceUri = state.sourceUri ?: return

    val exoPlayer = remember(sourceUri) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            setMediaItem(MediaItem.fromUri(sourceUri))
            prepare()
            playWhenReady = true
        }
    }

    var isPlaying by remember { mutableStateOf(true) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Apply live Media3 video effects, mute, and speed to ExoPlayer preview
    LaunchedEffect(
        state.filterPreset,
        state.brightness,
        state.contrast,
        state.rotationDegrees
    ) {
        val effects = Media3VideoEngine.buildPreviewVideoEffects(
            filterPreset = state.filterPreset,
            brightness = state.brightness,
            contrast = state.contrast,
            rotationDegrees = state.rotationDegrees
        )
        exoPlayer.setVideoEffects(effects)
    }

    LaunchedEffect(state.muteAudio) {
        exoPlayer.volume = if (state.muteAudio) 0f else 1f
    }

    LaunchedEffect(state.playbackSpeed) {
        exoPlayer.playbackParameters = PlaybackParameters(state.playbackSpeed)
    }

    LaunchedEffect(exoPlayer, state.trimStartMs, state.trimEndMs) {
        while (true) {
            val pos = exoPlayer.currentPosition
            currentPositionMs = pos
            if (state.trimEndMs > state.trimStartMs && (pos < state.trimStartMs || pos > state.trimEndMs)) {
                exoPlayer.seekTo(state.trimStartMs)
            }
            delay(150L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioVoid)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Video Preview Frame with Live Overlay Text Preview
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black)
                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = exoPlayer
                    }
                },
                update = { view ->
                    if (view.player != exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (state.overlayText.isNotBlank()) {
                val align = when (state.overlayPosition) {
                    VideoOverlayPosition.TOP -> Alignment.TopCenter
                    VideoOverlayPosition.CENTER -> Alignment.Center
                    VideoOverlayPosition.BOTTOM -> Alignment.BottomCenter
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudioVoid.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(align)
                        .padding(14.dp)
                        .border(1.dp, StudioCyan.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = state.overlayText,
                        color = state.overlayColor,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Change Video / Export MP4 quick pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = StudioVoid.copy(alpha = 0.8f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                        .clickable(onClick = onPickAnother)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = "Change video", tint = StudioCyan, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Replace", style = MaterialTheme.typography.labelSmall, color = StudioTextPrimary)
                    }
                }
            }
        }

        // Playback Controls + Export MP4 Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(StudioSurfaceElevated)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = StudioCyan
                )
            }

            Text(
                text = "${formatMs(currentPositionMs)} / ${formatMs(state.durationMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextSecondary,
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = onExportClick,
                colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("export_video_button")
            ) {
                Text(
                    text = stringResource(R.string.action_export_video),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun VideoToolDock(
    state: VideoEditorUiState,
    viewModel: VideoEditorViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VideoToolTab.entries.forEach { tab ->
                val selected = state.activeToolTab == tab
                val icon = when (tab) {
                    VideoToolTab.TRIM -> Icons.Rounded.ContentCut
                    VideoToolTab.FILTERS -> Icons.Rounded.Tune
                    VideoToolTab.TEXT -> Icons.Rounded.TextFields
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) StudioViolet else StudioSurfaceElevated,
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.selectToolTab(tab) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = if (selected) Color.White else StudioTextSecondary, modifier = Modifier.size(16.dp))
                        Text(tab.label, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else StudioTextSecondary)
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

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state.activeToolTab) {
                VideoToolTab.TRIM -> {
                    val durF = state.durationMs.coerceAtLeast(1000L).toFloat()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Trim Range", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                        Text(
                            text = "${formatMs(state.trimStartMs)} – ${formatMs(state.trimEndMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioCyan
                        )
                    }
                    RangeSlider(
                        value = state.trimStartMs.toFloat()..state.trimEndMs.toFloat(),
                        onValueChange = { range ->
                            viewModel.updateTrimRange(range.start.toLong(), range.endInclusive.toLong())
                        },
                        valueRange = 0f..durF,
                        colors = SliderDefaults.colors(
                            thumbColor = StudioCyan,
                            activeTrackColor = StudioViolet,
                            inactiveTrackColor = StudioBorder
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (state.muteAudio) StudioViolet else StudioSurfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, if (state.muteAudio) StudioCyan else StudioBorder, RoundedCornerShape(12.dp))
                                .clickable { viewModel.toggleMuteAudio() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (state.muteAudio) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.muteAudio) "Audio Muted" else "Audio On",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioSurfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                                .clickable { viewModel.rotate90() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Rotate ${state.rotationDegrees.roundToInt()}°", style = MaterialTheme.typography.labelMedium, color = StudioTextPrimary)
                            }
                        }
                    }

                    Text("Preview Speed", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { spd ->
                            val selected = state.playbackSpeed == spd
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) StudioViolet else StudioSurfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, if (selected) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
                                    .clickable { viewModel.setPlaybackSpeed(spd) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("${spd}x", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                    }
                }

                VideoToolTab.FILTERS -> {
                    Text("Color Filter Preset", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VideoFilterPreset.entries.forEach { preset ->
                            val selected = state.filterPreset == preset
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) StudioViolet else StudioSurfaceElevated,
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, if (selected) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
                                    .clickable { viewModel.selectFilter(preset) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(preset.label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                    }

                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Brightness", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                            Text("${(state.brightness * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                        }
                        Slider(
                            value = state.brightness,
                            onValueChange = viewModel::setBrightness,
                            valueRange = -0.4f..0.4f,
                            colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioViolet)
                        )
                    }

                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Contrast", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                            Text("${(state.contrast * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                        }
                        Slider(
                            value = state.contrast,
                            onValueChange = viewModel::setContrast,
                            valueRange = -0.4f..0.5f,
                            colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioViolet)
                        )
                    }
                }

                VideoToolTab.TEXT -> {
                    OutlinedTextField(
                        value = state.overlayText,
                        onValueChange = viewModel::updateOverlayText,
                        label = { Text("Video Title / Watermark") },
                        placeholder = { Text("Type caption burned into exported MP4") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StudioCyan,
                            unfocusedBorderColor = StudioBorder,
                            focusedTextColor = StudioTextPrimary,
                            unfocusedTextColor = StudioTextPrimary,
                            focusedContainerColor = StudioSurfaceElevated,
                            unfocusedContainerColor = StudioSurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Overlay Position", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoOverlayPosition.entries.forEach { pos ->
                            val selected = state.overlayPosition == pos
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) StudioViolet else StudioSurfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, if (selected) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
                                    .clickable { viewModel.updateOverlayPosition(pos) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(pos.label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                    }

                    Text("Overlay Color", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioCatalog.textPaletteColors.forEach { color ->
                            val selected = state.overlayColor == color
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(if (selected) 2.5.dp else 1.dp, if (selected) StudioCyan else StudioBorder, CircleShape)
                                    .clickable { viewModel.updateOverlayColor(color) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = if (color == Color.White || color == Color(0xFFFFD600)) Color.Black else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoExportProgressDialog(
    exportState: VideoExportState,
    onDismiss: () -> Unit,
    onShare: (android.net.Uri) -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (exportState !is VideoExportState.Exporting) onDismiss()
        },
        containerColor = StudioSurface,
        titleContentColor = StudioTextPrimary,
        title = {
            Text(
                text = when (exportState) {
                    is VideoExportState.Exporting -> "Exporting Edited MP4"
                    is VideoExportState.Success -> "Video Exported!"
                    is VideoExportState.Error -> "Export Failed"
                    VideoExportState.Idle -> ""
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            when (exportState) {
                is VideoExportState.Exporting -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(
                            progress = { exportState.progressPercent / 100f },
                            color = StudioCyan,
                            trackColor = StudioBorder,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Encoding H.264 MP4 (${exportState.progressPercent}%)...",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioCyan
                        )
                    }
                }
                is VideoExportState.Success -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(44.dp))
                        Text("Saved to Movies/FrameStudio", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                        Text(exportState.result.fileName, style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                    }
                }
                is VideoExportState.Error -> {
                    Text(exportState.message, color = MaterialTheme.colorScheme.error)
                }
                VideoExportState.Idle -> Unit
            }
        },
        confirmButton = {
            when (exportState) {
                is VideoExportState.Success -> {
                    Button(
                        onClick = { onShare(exportState.result.shareUri) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioViolet)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share MP4")
                    }
                }
                is VideoExportState.Error -> {
                    Button(onClick = onDismiss) { Text("OK") }
                }
                else -> Unit
            }
        },
        dismissButton = {
            if (exportState is VideoExportState.Success) {
                TextButton(onClick = onDismiss) {
                    Text("Done", color = StudioTextSecondary)
                }
            }
        }
    )
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
