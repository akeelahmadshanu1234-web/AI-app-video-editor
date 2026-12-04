package com.example.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.studio.auth.CreatorChannelsCard
import com.example.studio.auth.openExternalUrl
import com.example.studio.cloud.CloudActionFeedback
import com.example.studio.cloud.CloudStudioProject
import com.example.studio.cloud.CloudUiState
import com.example.studio.cloud.CreatorSocialConstants
import com.example.studio.cloud.UserProfile
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet

@Composable
fun CreatorAccountDialog(
    displayName: String,
    email: String?,
    isCloudConnected: Boolean,
    profileState: CloudUiState<UserProfile?>,
    projectsState: CloudUiState<List<CloudStudioProject>>,
    feedback: CloudActionFeedback,
    defaultProjectTitle: String,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit,
    onSignInClick: (() -> Unit)? = null,
    onSaveDesignToCloud: (String) -> Unit,
    onLoadProject: (CloudStudioProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onUpdateSocialLinks: (String, String) -> Unit
) {
    val context = LocalContext.current
    val loadedProfile = (profileState as? CloudUiState.Success)?.data
    val activeIgUrl = loadedProfile?.instagramUrl?.ifBlank { null }
        ?: CreatorSocialConstants.DEFAULT_INSTAGRAM_URL
    val activeYtUrl = loadedProfile?.youtubeUrl?.ifBlank { null }
        ?: CreatorSocialConstants.DEFAULT_YOUTUBE_URL

    var projectTitleDraft by remember(defaultProjectTitle) {
        mutableStateOf(defaultProjectTitle.ifBlank { "My Studio Design" })
    }
    var showEditLinks by remember { mutableStateOf(false) }
    var igDraft by remember(activeIgUrl) { mutableStateOf(activeIgUrl) }
    var ytDraft by remember(activeYtUrl) { mutableStateOf(activeYtUrl) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = StudioSurface,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .border(1.dp, StudioBorder, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.creator_account_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioTextPrimary
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = StudioTextSecondary
                        )
                    }
                }

                // Signed-In Google User or Offline Mode Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(StudioViolet, StudioCyan))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = displayName.ifBlank { "FrameStudio Creator" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StudioTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isCloudConnected) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "Google Signed In",
                                        tint = StudioEmerald,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            if (!email.isNullOrBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (!isCloudConnected) {
                                Text(
                                    text = "Offline Studio Mode",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioCyan
                                )
                            }
                        }
                        if (isCloudConnected) {
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    tint = StudioCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.sign_out),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioCoral
                                )
                            }
                        } else if (onSignInClick != null) {
                            Button(
                                onClick = onSignInClick,
                                colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text(
                                    text = "Sign In",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                // Creator Social Links (Instagram & YouTube)
                CreatorChannelsCard(
                    instagramUrl = activeIgUrl,
                    youtubeUrl = activeYtUrl,
                    onOpenInstagram = { openExternalUrl(context, activeIgUrl) },
                    onOpenYouTube = { openExternalUrl(context, activeYtUrl) }
                )

                if (isCloudConnected) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showEditLinks = !showEditLinks }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = StudioCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (showEditLinks) "Hide Channel Editor" else "Edit Channel URLs",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioCyan
                            )
                        }
                    }
                }

                if (showEditLinks) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = igDraft,
                                onValueChange = { igDraft = it },
                                label = { Text("Instagram URL") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioCyan,
                                    unfocusedBorderColor = StudioBorder,
                                    focusedTextColor = StudioTextPrimary,
                                    unfocusedTextColor = StudioTextPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = ytDraft,
                                onValueChange = { ytDraft = it },
                                label = { Text("YouTube URL") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioCyan,
                                    unfocusedBorderColor = StudioBorder,
                                    focusedTextColor = StudioTextPrimary,
                                    unfocusedTextColor = StudioTextPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = {
                                        igDraft = CreatorSocialConstants.DEFAULT_INSTAGRAM_URL
                                        ytDraft = CreatorSocialConstants.DEFAULT_YOUTUBE_URL
                                        onUpdateSocialLinks(
                                            CreatorSocialConstants.DEFAULT_INSTAGRAM_URL,
                                            CreatorSocialConstants.DEFAULT_YOUTUBE_URL
                                        )
                                    }
                                ) {
                                    Text("Reset Default", color = StudioTextSecondary)
                                }
                                Button(
                                    onClick = {
                                        onUpdateSocialLinks(igDraft, ytDraft)
                                        showEditLinks = false
                                    },
                                    enabled = !feedback.isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioViolet)
                                ) {
                                    Text("Save Links")
                                }
                            }
                        }
                    }
                }

                if (!isCloudConnected) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.cloud_projects_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioTextPrimary
                            )
                            Text(
                                text = "All image/video canvas tools and PNG/JPG/MP4 gallery exports work offline. Sign in with Google to enable cloud design sync.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                        }
                    }
                } else {
                    // Cloud Design Sync Section
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                    ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.cloud_projects_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioTextPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = projectTitleDraft,
                                onValueChange = { projectTitleDraft = it.take(80) },
                                label = { Text("Design Name") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioCyan,
                                    unfocusedBorderColor = StudioBorder,
                                    focusedTextColor = StudioTextPrimary,
                                    unfocusedTextColor = StudioTextPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onSaveDesignToCloud(projectTitleDraft) },
                                enabled = !feedback.isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("save_to_cloud_button")
                            ) {
                                if (feedback.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudUpload,
                                        contentDescription = stringResource(R.string.save_to_cloud),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save")
                                }
                            }
                        }

                        when (projectsState) {
                            is CloudUiState.Loading -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = StudioCyan,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Syncing cloud designs...",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StudioTextSecondary
                                    )
                                }
                            }
                            is CloudUiState.Error -> {
                                Text(
                                    text = projectsState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioCoral
                                )
                            }
                            is CloudUiState.Success -> {
                                val list = projectsState.data
                                if (list.isEmpty()) {
                                    Text(
                                        text = "No cloud designs saved yet. Tap Save above to back up your current banner!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioTextSecondary
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        list.forEach { project ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = StudioSurface,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = project.title,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = StudioTextPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${project.canvasWidthPx}×${project.canvasHeightPx} • ${project.layerCount} layers",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = StudioCyan
                                                        )
                                                    }
                                                    Button(
                                                        onClick = { onLoadProject(project) },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = StudioCyan.copy(alpha = 0.2f),
                                                            contentColor = StudioCyan
                                                        ),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.height(36.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.FolderOpen,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                            text = stringResource(R.string.load_project),
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onDeleteProject(project.id) },
                                                        modifier = Modifier.size(40.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DeleteOutline,
                                                            contentDescription = "Delete cloud project",
                                                            tint = StudioCoral,
                                                            modifier = Modifier.size(18.dp)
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
                }
                }
            }
        }
    }
}
