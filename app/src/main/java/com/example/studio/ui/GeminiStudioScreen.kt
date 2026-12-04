package com.example.studio.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.studio.ai.AiAspectOption
import com.example.studio.ai.AiImageUiState
import com.example.studio.ai.AiVideoUiState
import com.example.studio.ai.GeminiImageModelTier
import com.example.studio.ai.GeminiStudioUiState
import com.example.studio.ai.GeminiStudioViewModel
import com.example.studio.ai.GeminiSubMode
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVoid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GeminiStudioWorkspace(
    state: GeminiStudioUiState,
    viewModel: GeminiStudioViewModel,
    onApplyBitmapAsBg: (Bitmap) -> Unit,
    onAddBitmapAsLayer: (Bitmap) -> Unit,
    onSaveAiBitmapToGallery: (Bitmap) -> Unit,
    onOpenVideoInEditor: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val refPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = decodeSmallBitmap(context, uri, 1024)
                viewModel.setReferenceBitmap(bmp)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioVoid)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Gemini Pro Studio Header Card + Sub-mode Switcher
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(StudioViolet, StudioCyan))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Google Gemini Studio", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                        Text("Powered by Gemini Pro Image & Gemini 4", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                    }
                }

                // AI Image vs AI Video sub-mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GeminiSubMode.entries.forEach { mode ->
                        val selected = state.subMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) StudioViolet else StudioSurfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, if (selected) StudioCyan else StudioBorder, RoundedCornerShape(12.dp))
                                .clickable { viewModel.selectSubMode(mode) }
                                .testTag("gemini_submode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (mode == GeminiSubMode.AI_IMAGE) Icons.Rounded.AutoAwesome else Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(mode.label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                }

                // Model Tier & Aspect Ratio
                Text("Gemini Engine & Ratio", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GeminiImageModelTier.entries.forEach { tier ->
                        val selected = state.selectedModelTier == tier
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) StudioViolet.copy(alpha = 0.28f) else StudioSurfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, if (selected) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
                                .clickable { viewModel.selectModelTier(tier) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(tier.label, style = MaterialTheme.typography.labelMedium, color = StudioTextPrimary, maxLines = 1)
                                Text(tier.badge, style = MaterialTheme.typography.labelSmall, color = if (selected) StudioCyan else StudioTextSecondary)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiAspectOption.entries.forEach { opt ->
                        val selected = state.selectedAspect == opt
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) StudioViolet else StudioSurfaceElevated,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, if (selected) StudioCyan else StudioBorder, RoundedCornerShape(8.dp))
                                .clickable { viewModel.selectAspect(opt) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(opt.label, style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        if (state.subMode == GeminiSubMode.AI_IMAGE) {
            GeminiAiImageSection(
                state = state,
                viewModel = viewModel,
                onPickRefPhoto = {
                    refPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onApplyBitmapAsBg = onApplyBitmapAsBg,
                onAddBitmapAsLayer = onAddBitmapAsLayer,
                onSaveAiBitmapToGallery = onSaveAiBitmapToGallery
            )
        } else {
            GeminiAiVideoSection(
                state = state,
                viewModel = viewModel,
                onGenerateVideo = { viewModel.generateAiVideo(context) },
                onOpenVideoInEditor = onOpenVideoInEditor
            )
        }
    }
}

@Composable
private fun GeminiAiImageSection(
    state: GeminiStudioUiState,
    viewModel: GeminiStudioViewModel,
    onPickRefPhoto: () -> Unit,
    onApplyBitmapAsBg: (Bitmap) -> Unit,
    onAddBitmapAsLayer: (Bitmap) -> Unit,
    onSaveAiBitmapToGallery: (Bitmap) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = state.imagePrompt,
                onValueChange = viewModel::updateImagePrompt,
                label = { Text("Describe the image to create or edit") },
                placeholder = { Text("e.g., Neon cyberpunk gaming banner, dramatic lighting") },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioCyan,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = StudioTextPrimary,
                    unfocusedTextColor = StudioTextPrimary,
                    focusedContainerColor = StudioSurfaceElevated,
                    unfocusedContainerColor = StudioSurfaceElevated
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_image_prompt_input")
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Cyberpunk esports arena neon lights",
                    "Luxury product photography dark studio",
                    "Retro synthwave sunset ocean horizon",
                    "Minimalist creator desk warm rim light"
                ).forEach { suggestion ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                            .clickable { viewModel.updateImagePrompt(suggestion) }
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPickRefPhoto,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.referenceBitmap != null) "Ref Attached" else "Remix Photo", color = StudioTextPrimary)
                }

                if (state.referenceBitmap != null) {
                    IconButton(onClick = { viewModel.setReferenceBitmap(null) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear reference photo", tint = MaterialTheme.colorScheme.error)
                    }
                }

                Button(
                    onClick = viewModel::generateAiImage,
                    enabled = state.imageState !is AiImageUiState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("generate_ai_image_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_generate_ai_image), maxLines = 1)
                }
            }

            when (val imgState = state.imageState) {
                AiImageUiState.Idle -> Unit
                AiImageUiState.Loading -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = StudioCyan)
                            Text(
                                text = "Generating with ${state.selectedModelTier.label} (30–60s)...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioTextSecondary
                            )
                        }
                    }
                }
                is AiImageUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = imgState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                is AiImageUiState.Success -> {
                    Image(
                        bitmap = imgState.bitmap.asImageBitmap(),
                        contentDescription = imgState.promptUsed,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(state.selectedAspect.widthPx.toFloat() / state.selectedAspect.heightPx.toFloat())
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, StudioCyan, RoundedCornerShape(12.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onApplyBitmapAsBg(imgState.bitmap) },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Set BG", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onAddBitmapAsLayer(imgState.bitmap) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Layer", color = StudioTextPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onSaveAiBitmapToGallery(imgState.bitmap) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = "Save PNG", tint = StudioCyan, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeminiAiVideoSection(
    state: GeminiStudioUiState,
    viewModel: GeminiStudioViewModel,
    onGenerateVideo: () -> Unit,
    onOpenVideoInEditor: (Uri) -> Unit
) {
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = state.videoPrompt,
                onValueChange = viewModel::updateVideoPrompt,
                label = { Text("Describe your AI Video Reel") },
                placeholder = { Text("e.g., Futuristic cyber city journey at midnight") },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioCyan,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = StudioTextPrimary,
                    unfocusedTextColor = StudioTextPrimary,
                    focusedContainerColor = StudioSurfaceElevated,
                    unfocusedContainerColor = StudioSurfaceElevated
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_video_prompt_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2 to "2 Scenes (6s MP4)", 3 to "3 Scenes (9s MP4)").forEach { (count, label) ->
                    val selected = state.sceneCount == count
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) StudioViolet else StudioSurfaceElevated,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, if (selected) StudioCyan else StudioBorder, RoundedCornerShape(10.dp))
                            .clickable { viewModel.updateSceneCount(count) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }

            val isBusy = state.videoState is AiVideoUiState.GeneratingStoryboard ||
                state.videoState is AiVideoUiState.GeneratingSceneImage ||
                state.videoState is AiVideoUiState.RenderingMp4

            Button(
                onClick = onGenerateVideo,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("generate_ai_video_button")
            ) {
                Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_generate_ai_video))
            }

            when (val vidState = state.videoState) {
                AiVideoUiState.Idle -> Unit
                AiVideoUiState.GeneratingStoryboard -> {
                    ProgressStatusCard("Step 1/3: Writing storyboard & captions with Gemini 4...", null)
                }
                is AiVideoUiState.GeneratingSceneImage -> {
                    ProgressStatusCard(
                        "Step 2/3: Rendering Scene ${vidState.currentScene}/${vidState.totalScenes} (${vidState.sceneCaption})...",
                        vidState.currentScene.toFloat() / vidState.totalScenes.toFloat()
                    )
                }
                is AiVideoUiState.RenderingMp4 -> {
                    ProgressStatusCard(
                        "Step 3/3: Compiling MP4 motion video (${vidState.progressPercent}%)...",
                        vidState.progressPercent / 100f
                    )
                }
                is AiVideoUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = vidState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                is AiVideoUiState.Success -> {
                    AiGeneratedVideoPlayerCard(
                        uri = vidState.exported.shareUri,
                        title = vidState.videoTitle,
                        fileName = vidState.exported.fileName,
                        aspectRatio = state.selectedAspect.widthPx.toFloat() / state.selectedAspect.heightPx.toFloat(),
                        onShare = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "video/mp4"
                                putExtra(Intent.EXTRA_STREAM, vidState.exported.shareUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share AI Video"))
                        },
                        onEditInVideoStudio = { onOpenVideoInEditor(vidState.exported.shareUri) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressStatusCard(label: String, progress: Float?) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = StudioSurfaceElevated,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = StudioCyan)
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = StudioCyan,
                    trackColor = StudioBorder,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LinearProgressIndicator(
                    color = StudioCyan,
                    trackColor = StudioBorder,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun AiGeneratedVideoPlayerCard(
    uri: Uri,
    title: String,
    fileName: String,
    aspectRatio: Float,
    onShare: () -> Unit,
    onEditInVideoStudio: () -> Unit
) {
    val context = LocalContext.current
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$title • Saved to Movies/FrameStudio", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = true
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    this.player = player
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio.coerceIn(0.5f, 2.0f))
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, StudioCyan, RoundedCornerShape(12.dp))
        )
        Text(fileName, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onEditInVideoStudio,
                colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.VideoSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Edit in Video Studio", maxLines = 1)
            }
            OutlinedButton(
                onClick = onShare,
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = "Share AI Video", tint = StudioCyan, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private suspend fun decodeSmallBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val largest = maxOf(info.size.width, info.size.height)
                    if (largest > maxDim) {
                        val ratio = maxDim.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * ratio).toInt().coerceAtLeast(1),
                            (info.size.height * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                }
            }
        }.getOrNull()
    }
