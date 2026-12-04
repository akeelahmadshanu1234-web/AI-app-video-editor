package com.example.studio.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.studio.ai.GeminiStudioViewModel
import com.example.studio.auth.extractInstagramHandle
import com.example.studio.auth.extractYouTubeHandle
import com.example.studio.auth.openExternalUrl
import com.example.studio.cloud.CloudActionFeedback
import com.example.studio.cloud.CloudProjectsViewModel
import com.example.studio.cloud.CloudUiState
import com.example.studio.cloud.CreatorSocialConstants
import com.example.studio.cloud.StudioDocumentCodec
import com.example.studio.model.AspectRatioPreset
import com.example.studio.model.EditorToolTab
import com.example.studio.model.TextLayer
import com.example.studio.video.VideoEditorViewModel
import com.example.studio.viewmodel.EditorViewModel
import com.example.studio.viewmodel.StudioUiState
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVoid
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class StudioWorkspaceMode(val label: String) {
    IMAGE_STUDIO("Image Studio"),
    VIDEO_STUDIO("Video Studio"),
    GEMINI_AI("Gemini AI")
}

@Composable
fun StudioScreen(
    currentUserId: String,
    displayName: String,
    email: String?,
    cloudViewModel: CloudProjectsViewModel?,
    onSignOut: () -> Unit,
    onRequestSignIn: (() -> Unit)? = null,
    imageViewModel: EditorViewModel = viewModel(key = currentUserId),
    videoViewModel: VideoEditorViewModel = viewModel(key = currentUserId),
    geminiViewModel: GeminiStudioViewModel = viewModel(key = currentUserId)
) {
    val imageState by imageViewModel.uiState.collectAsStateWithLifecycle()
    val videoState by videoViewModel.uiState.collectAsStateWithLifecycle()
    val geminiState by geminiViewModel.uiState.collectAsStateWithLifecycle()
    val profileState = cloudViewModel?.profileState?.collectAsStateWithLifecycle()?.value
        ?: CloudUiState.Success(null)
    val projectsState = cloudViewModel?.projectsState?.collectAsStateWithLifecycle()?.value
        ?: CloudUiState.Success(emptyList())
    val cloudFeedback = cloudViewModel?.feedback?.collectAsStateWithLifecycle()?.value
        ?: CloudActionFeedback()

    var activeMode by remember { mutableStateOf(StudioWorkspaceMode.IMAGE_STUDIO) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showCustomRatioDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var editingTextLayerId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentUserId, cloudViewModel) {
        if (cloudViewModel != null) {
            runCatching { Firebase.auth.currentUser }.getOrNull()?.let { user ->
                cloudViewModel.syncProfileOnSignIn(user)
            }
        }
    }

    LaunchedEffect(cloudFeedback.message) {
        val msg = cloudFeedback.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            cloudViewModel?.clearFeedback()
        }
    }

    val loadedProfile = (profileState as? CloudUiState.Success)?.data
    val activeInstagramUrl = loadedProfile?.instagramUrl?.ifBlank { null }
        ?: CreatorSocialConstants.DEFAULT_INSTAGRAM_URL
    val activeYouTubeUrl = loadedProfile?.youtubeUrl?.ifBlank { null }
        ?: CreatorSocialConstants.DEFAULT_YOUTUBE_URL

    val bgPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageViewModel.setBackgroundFromUri(context, uri)
        }
    }

    val layerPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageViewModel.addImageLayerFromUri(context, uri)
        }
    }

    val topVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            videoViewModel.loadVideoUri(context, uri)
        }
    }

    LaunchedEffect(imageState.statusMessage) {
        val msg = imageState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            imageViewModel.clearStatusMessage()
        }
    }

    Scaffold(
        containerColor = StudioVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            )
        },
        topBar = {
            StudioHeaderAndControlsBar(
                activeMode = activeMode,
                imageState = imageState,
                hasVideoLoaded = videoState.sourceUri != null,
                displayName = displayName,
                instagramUrl = activeInstagramUrl,
                youtubeUrl = activeYouTubeUrl,
                onSelectMode = { activeMode = it },
                onSelectRatio = { preset ->
                    if (preset == AspectRatioPreset.CUSTOM) {
                        showCustomRatioDialog = true
                    } else {
                        imageViewModel.setAspectPreset(preset)
                    }
                },
                onOpenCustomSize = { showCustomRatioDialog = true },
                onUndo = imageViewModel::undo,
                onRedo = imageViewModel::redo,
                onOpenAccount = { showAccountDialog = true },
                onOpenInstagram = { openExternalUrl(context, activeInstagramUrl) },
                onOpenYouTube = { openExternalUrl(context, activeYouTubeUrl) },
                onPrimaryActionClick = {
                    when (activeMode) {
                        StudioWorkspaceMode.IMAGE_STUDIO -> showExportDialog = true
                        StudioWorkspaceMode.VIDEO_STUDIO -> {
                            if (videoState.sourceUri != null) {
                                videoViewModel.exportVideo(context)
                            } else {
                                topVideoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            }
                        }
                        StudioWorkspaceMode.GEMINI_AI -> showExportDialog = true
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            when (activeMode) {
                StudioWorkspaceMode.IMAGE_STUDIO -> {
                    ImageStudioWorkspace(
                        state = imageState,
                        viewModel = imageViewModel,
                        onEditTextDialog = { id ->
                            editingTextLayerId = id
                            imageViewModel.selectTab(EditorToolTab.TEXT)
                        },
                        onPickBackgroundPhoto = {
                            bgPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickImageLayer = {
                            layerPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }

                StudioWorkspaceMode.VIDEO_STUDIO -> {
                    VideoStudioWorkspace(
                        state = videoState,
                        viewModel = videoViewModel,
                        onExportClick = { videoViewModel.exportVideo(context) }
                    )
                }

                StudioWorkspaceMode.GEMINI_AI -> {
                    GeminiStudioWorkspace(
                        state = geminiState,
                        viewModel = geminiViewModel,
                        onApplyBitmapAsBg = { bmp ->
                            imageViewModel.setBackgroundFromBitmap(bmp)
                            activeMode = StudioWorkspaceMode.IMAGE_STUDIO
                        },
                        onAddBitmapAsLayer = { bmp ->
                            imageViewModel.addImageLayerFromBitmap(bmp)
                            activeMode = StudioWorkspaceMode.IMAGE_STUDIO
                        },
                        onSaveAiBitmapToGallery = { bmp ->
                            imageViewModel.saveAiBitmapToGallery(context, bmp)
                        },
                        onOpenVideoInEditor = { uri ->
                            videoViewModel.loadVideoUri(context, uri)
                            activeMode = StudioWorkspaceMode.VIDEO_STUDIO
                        }
                    )
                }
            }
        }
    }

    if (showCustomRatioDialog) {
        CustomAspectRatioDialog(
            currentWidth = imageState.document.canvasWidthPx,
            currentHeight = imageState.document.canvasHeightPx,
            onDismiss = { showCustomRatioDialog = false },
            onSelectPreset = imageViewModel::setAspectPreset,
            onApplyCustom = imageViewModel::setCustomDimensions
        )
    }

    if (showExportDialog) {
        ExportImageDialog(
            document = imageState.document,
            isExporting = imageState.isExporting,
            exportSuccess = imageState.exportSuccess,
            onDismiss = {
                showExportDialog = false
                imageViewModel.dismissExportSuccess()
            },
            onExport = { fmt, scale ->
                imageViewModel.exportDesign(context, fmt, scale)
            },
            onShare = { exported ->
                val uri = exported.uri ?: return@ExportImageDialog
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = exported.format.mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Design"))
            }
        )
    }

    val textTarget = editingTextLayerId?.let { id ->
        imageState.document.layers.firstOrNull { it.id == id } as? TextLayer
    }
    if (textTarget != null) {
        QuickTextEditDialog(
            initialText = textTarget.text,
            onDismiss = { editingTextLayerId = null },
            onConfirm = { newText ->
                imageViewModel.selectLayer(textTarget.id)
                imageViewModel.updateSelectedTextLayer(true) { it.copy(text = newText) }
            }
        )
    }

    if (showAccountDialog) {
        val defaultTitle = imageState.document.layers
            .filterIsInstance<TextLayer>()
            .firstOrNull()
            ?.text
            ?.replace("\n", " ")
            ?.trim()
            ?.take(40)
            ?.ifBlank { "Studio Banner" }
            ?: "Studio Banner"

        CreatorAccountDialog(
            displayName = displayName,
            email = email,
            isCloudConnected = cloudViewModel != null,
            profileState = profileState,
            projectsState = projectsState,
            feedback = cloudFeedback,
            defaultProjectTitle = defaultTitle,
            onDismiss = { showAccountDialog = false },
            onSignOut = {
                showAccountDialog = false
                onSignOut()
            },
            onSignInClick = if (cloudViewModel == null && onRequestSignIn != null) {
                {
                    showAccountDialog = false
                    onRequestSignIn()
                }
            } else {
                null
            },
            onSaveDesignToCloud = { title ->
                cloudViewModel?.saveDesign(title, imageState.document)
            },
            onLoadProject = { project ->
                val restored = StudioDocumentCodec.decodeProjectToDocument(project)
                imageViewModel.applyCloudDocument(restored, project.title)
                activeMode = StudioWorkspaceMode.IMAGE_STUDIO
                showAccountDialog = false
            },
            onDeleteProject = { id -> cloudViewModel?.deleteProject(id) },
            onUpdateSocialLinks = { ig, yt -> cloudViewModel?.updateSocialLinks(ig, yt) }
        )
    }
}

@Composable
private fun ImageStudioWorkspace(
    state: StudioUiState,
    viewModel: EditorViewModel,
    onEditTextDialog: (String) -> Unit,
    onPickBackgroundPhoto: () -> Unit,
    onPickImageLayer: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideWorkspace = maxWidth >= 700.dp

        if (isWideWorkspace) {
            Row(modifier = Modifier.fillMaxSize()) {
                InteractiveCanvasStage(
                    document = state.document,
                    selectedLayerId = state.selectedLayerId,
                    decodedBitmaps = state.decodedBitmaps,
                    onSelectLayer = viewModel::selectLayer,
                    onBeginTransform = viewModel::beginTransformSession,
                    onUpdateTransform = viewModel::updateLayerTransform,
                    onEndTransform = viewModel::endTransformSession,
                    onDoubleTapText = onEditTextDialog,
                    onBringForward = viewModel::bringSelectedForward,
                    onSendBackward = viewModel::sendSelectedBackward,
                    onDuplicate = viewModel::duplicateSelectedLayer,
                    onDelete = viewModel::deleteSelectedLayer,
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight()
                )

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(StudioBorder)
                )

                StudioToolDock(
                    state = state,
                    onSelectTab = viewModel::selectTab,
                    onSelectCategory = viewModel::selectTemplateCategory,
                    onApplyTemplate = viewModel::applyTemplate,
                    onAddText = { viewModel.addTextLayer() },
                    onUpdateText = viewModel::updateSelectedTextLayer,
                    onBeginTransform = viewModel::beginTransformSession,
                    onEndTransform = viewModel::endTransformSession,
                    onUpdateTransform = viewModel::updateLayerTransform,
                    onUpdateOpacity = viewModel::updateSelectedLayerOpacity,
                    onPickBackgroundPhoto = onPickBackgroundPhoto,
                    onPickImageLayer = onPickImageLayer,
                    onSetBackground = viewModel::setBackground,
                    onSetOverlayDim = viewModel::setOverlayDimAlpha,
                    onAddSticker = viewModel::addStickerLayer,
                    onUpdateStickerColor = viewModel::updateSelectedStickerColor,
                    onToggleStickerStroke = viewModel::toggleSelectedStickerStroke,
                    onToggleImageBorder = viewModel::toggleSelectedImageBorder,
                    onSelectLayer = viewModel::selectLayer,
                    onBringForward = viewModel::bringSelectedForward,
                    onSendBackward = viewModel::sendSelectedBackward,
                    onDuplicateLayer = viewModel::duplicateSelectedLayer,
                    onDeleteLayer = viewModel::deleteLayerById,
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight()
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                InteractiveCanvasStage(
                    document = state.document,
                    selectedLayerId = state.selectedLayerId,
                    decodedBitmaps = state.decodedBitmaps,
                    onSelectLayer = viewModel::selectLayer,
                    onBeginTransform = viewModel::beginTransformSession,
                    onUpdateTransform = viewModel::updateLayerTransform,
                    onEndTransform = viewModel::endTransformSession,
                    onDoubleTapText = onEditTextDialog,
                    onBringForward = viewModel::bringSelectedForward,
                    onSendBackward = viewModel::sendSelectedBackward,
                    onDuplicate = viewModel::duplicateSelectedLayer,
                    onDelete = viewModel::deleteSelectedLayer,
                    modifier = Modifier
                        .weight(0.49f)
                        .fillMaxWidth()
                )

                StudioToolDock(
                    state = state,
                    onSelectTab = viewModel::selectTab,
                    onSelectCategory = viewModel::selectTemplateCategory,
                    onApplyTemplate = viewModel::applyTemplate,
                    onAddText = { viewModel.addTextLayer() },
                    onUpdateText = viewModel::updateSelectedTextLayer,
                    onBeginTransform = viewModel::beginTransformSession,
                    onEndTransform = viewModel::endTransformSession,
                    onUpdateTransform = viewModel::updateLayerTransform,
                    onUpdateOpacity = viewModel::updateSelectedLayerOpacity,
                    onPickBackgroundPhoto = onPickBackgroundPhoto,
                    onPickImageLayer = onPickImageLayer,
                    onSetBackground = viewModel::setBackground,
                    onSetOverlayDim = viewModel::setOverlayDimAlpha,
                    onAddSticker = viewModel::addStickerLayer,
                    onUpdateStickerColor = viewModel::updateSelectedStickerColor,
                    onToggleStickerStroke = viewModel::toggleSelectedStickerStroke,
                    onToggleImageBorder = viewModel::toggleSelectedImageBorder,
                    onSelectLayer = viewModel::selectLayer,
                    onBringForward = viewModel::bringSelectedForward,
                    onSendBackward = viewModel::sendSelectedBackward,
                    onDuplicateLayer = viewModel::duplicateSelectedLayer,
                    onDeleteLayer = viewModel::deleteLayerById,
                    modifier = Modifier
                        .weight(0.51f)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun StudioHeaderAndControlsBar(
    activeMode: StudioWorkspaceMode,
    imageState: StudioUiState,
    hasVideoLoaded: Boolean,
    displayName: String,
    instagramUrl: String,
    youtubeUrl: String,
    onSelectMode: (StudioWorkspaceMode) -> Unit,
    onSelectRatio: (AspectRatioPreset) -> Unit,
    onOpenCustomSize: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenInstagram: () -> Unit,
    onOpenYouTube: () -> Unit,
    onPrimaryActionClick: () -> Unit
) {
    Surface(
        color = StudioSurface,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column {
            // Top Brand & Primary Export Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(StudioViolet, StudioCyan))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MovieFilter,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.studio_header_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("app_header_title")
                    )
                    Text(
                        text = when (activeMode) {
                            StudioWorkspaceMode.IMAGE_STUDIO ->
                                "${imageState.document.canvasWidthPx}×${imageState.document.canvasHeightPx} px • ${imageState.document.aspectPreset.shortLabel}"
                            StudioWorkspaceMode.VIDEO_STUDIO ->
                                if (hasVideoLoaded) "Media3 H.264 MP4 Editor" else "Import & Edit Video"
                            StudioWorkspaceMode.GEMINI_AI -> "Google Gemini Pro • Image & Video"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioCyan
                    )
                }

                IconButton(
                    onClick = onOpenAccount,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(StudioSurfaceElevated)
                        .border(1.dp, StudioBorder, CircleShape)
                        .testTag("creator_profile_button")
                ) {
                    val initial = displayName.trim().firstOrNull()?.uppercaseChar()
                    if (initial != null) {
                        Text(
                            text = initial.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioCyan
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = stringResource(R.string.creator_account_title),
                            tint = StudioCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                val ctaLabel = when (activeMode) {
                    StudioWorkspaceMode.VIDEO_STUDIO ->
                        if (hasVideoLoaded) stringResource(R.string.action_export_video) else stringResource(R.string.action_pick_video)
                    else -> stringResource(R.string.action_export_image)
                }
                Button(
                    onClick = onPrimaryActionClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioViolet,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("export_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }

            // 3-Mode Studio Switcher (Image Studio | Video Studio | Gemini AI)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioVoid.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioWorkspaceMode.entries.forEach { mode ->
                    val selected = activeMode == mode
                    val icon = when (mode) {
                        StudioWorkspaceMode.IMAGE_STUDIO -> Icons.Rounded.Image
                        StudioWorkspaceMode.VIDEO_STUDIO -> Icons.Rounded.MovieCreation
                        StudioWorkspaceMode.GEMINI_AI -> Icons.Rounded.AutoAwesome
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) StudioViolet else StudioSurfaceElevated,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                1.dp,
                                if (selected) StudioCyan else StudioBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectMode(mode) }
                            .testTag("workspace_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else StudioCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else StudioTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Slim Creator Links & Cloud Quick Strip (Instagram, YouTube, Cloud Save)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioVoid.copy(alpha = 0.45f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFFE1306C).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenInstagram)
                        .testTag("header_instagram_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = stringResource(R.string.instagram_label),
                            tint = Color(0xFFFF7EB3),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "IG ${extractInstagramHandle(instagramUrl)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextPrimary,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFFFF0033).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenYouTube)
                        .testTag("header_youtube_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleFilled,
                            contentDescription = stringResource(R.string.youtube_label),
                            tint = Color(0xFFFF556E),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "YT ${extractYouTubeHandle(youtubeUrl)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextPrimary,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, StudioEmerald.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenAccount)
                        .testTag("header_cloud_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = stringResource(R.string.cloud_projects_title),
                            tint = StudioEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Cloud & Account",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Secondary Bar for Image Studio (Aspect Ratio Presets + Undo / Redo)
            if (activeMode == StudioWorkspaceMode.IMAGE_STUDIO) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioVoid.copy(alpha = 0.35f))
                        .padding(horizontal = 12.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            AspectRatioPreset.LANDSCAPE_16_9,
                            AspectRatioPreset.SQUARE_1_1,
                            AspectRatioPreset.PORTRAIT_9_16,
                            AspectRatioPreset.CUSTOM
                        ).forEach { preset ->
                            val isSelected = imageState.document.aspectPreset == preset
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) StudioViolet.copy(alpha = 0.25f) else StudioSurfaceElevated,
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        1.dp,
                                        if (isSelected) StudioCyan else StudioBorder,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        if (preset == AspectRatioPreset.CUSTOM) {
                                            onOpenCustomSize()
                                        } else {
                                            onSelectRatio(preset)
                                        }
                                    }
                                    .testTag("ratio_${preset.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (preset == AspectRatioPreset.CUSTOM) {
                                        Icon(
                                            imageVector = Icons.Rounded.AspectRatio,
                                            contentDescription = null,
                                            tint = if (isSelected) StudioCyan else StudioTextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = preset.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) StudioCyan else StudioTextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onUndo,
                            enabled = imageState.canUndo,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = stringResource(R.string.action_undo),
                                tint = if (imageState.canUndo) StudioTextPrimary else StudioTextSecondary.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onRedo,
                            enabled = imageState.canRedo,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("redo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = stringResource(R.string.action_redo),
                                tint = if (imageState.canRedo) StudioTextPrimary else StudioTextSecondary.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(StudioBorder.copy(alpha = 0.6f))
            )
        }
    }
}
