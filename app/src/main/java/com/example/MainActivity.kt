package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.studio.ai.configureAppCheck
import com.example.studio.auth.AuthScreen
import com.example.studio.auth.createCredentialManagerSafely
import com.example.studio.auth.signOutUser
import com.example.studio.cloud.CloudProjectsViewModel
import com.example.studio.cloud.StudioCloudRepository
import com.example.studio.ui.StudioScreen
import com.example.ui.theme.FrameStudioTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private const val TAG = "MainActivity"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)

        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            )
        }.onFailure { err ->
            Log.w(TAG, "enableEdgeToEdge skipped", err)
        }

        setContent {
            FrameStudioTheme {
                FrameStudioAppContent()
            }
        }
    }
}

@Composable
private fun FrameStudioAppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { createCredentialManagerSafely(context) }

    val authInstance: FirebaseAuth? = remember(context) {
        runCatching {
            val appCtx = context.applicationContext ?: context
            if (FirebaseApp.getApps(appCtx).isNotEmpty() || FirebaseApp.initializeApp(appCtx) != null) {
                Firebase.auth
            } else {
                null
            }
        }.onFailure { err ->
            Log.w(TAG, "FirebaseAuth unavailable; launching offline studio", err)
        }.getOrNull()
    }

    var currentUser by remember(authInstance) { mutableStateOf(authInstance?.currentUser) }
    var continueOffline by remember { mutableStateOf(false) }

    DisposableEffect(authInstance) {
        if (authInstance == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            authInstance.addAuthStateListener(listener)
            onDispose {
                authInstance.removeAuthStateListener(listener)
            }
        }
    }

    val user = currentUser
    when {
        authInstance == null || (user == null && continueOffline) -> {
            StudioScreen(
                currentUserId = "offline_creator",
                displayName = "FrameStudio",
                email = null,
                cloudViewModel = null,
                onSignOut = { continueOffline = false },
                onRequestSignIn = if (authInstance != null) {
                    { continueOffline = false }
                } else {
                    null
                }
            )
        }
        user == null -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = runCatching { authInstance.currentUser }.getOrNull()
                },
                onContinueOffline = {
                    continueOffline = true
                }
            )
        }
        else -> {
            val uid = user.uid
            val cloudRepo = remember(context, uid) {
                runCatching { StudioCloudRepository(context.applicationContext ?: context) }
                    .onFailure { err -> Log.w(TAG, "Firestore unavailable", err) }
                    .getOrNull()
            }
            key(uid) {
                val cloudViewModel: CloudProjectsViewModel? = if (cloudRepo != null) {
                    viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                CloudProjectsViewModel(
                                    currentUserId = uid,
                                    repository = cloudRepo
                                )
                            }
                        }
                    )
                } else {
                    null
                }
                StudioScreen(
                    currentUserId = uid,
                    displayName = user.displayName ?: "FrameStudio Creator",
                    email = user.email,
                    cloudViewModel = cloudViewModel,
                    onSignOut = {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope
                        )
                    }
                )
            }
        }
    }
}
