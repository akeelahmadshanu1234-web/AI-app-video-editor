package com.example.studio.cloud

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studio.model.EditorDocument
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

@Immutable
data class CloudActionFeedback(
    val isBusy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

class CloudProjectsViewModel(
    private val currentUserId: String,
    private val repository: StudioCloudRepository
) : ViewModel() {

    val profileState: StateFlow<CloudUiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, CloudUiState<UserProfile?>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(CloudUiState.Error(root.localizedMessage ?: "Failed to load creator profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudUiState.Loading
            )

    val projectsState: StateFlow<CloudUiState<List<CloudStudioProject>>> =
        repository.observeProjects(currentUserId)
            .map<List<CloudStudioProject>, CloudUiState<List<CloudStudioProject>>> {
                CloudUiState.Success(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(CloudUiState.Error(root.localizedMessage ?: "Failed to load saved designs"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudUiState.Loading
            )

    private val _feedback = MutableStateFlow(CloudActionFeedback())
    val feedback: StateFlow<CloudActionFeedback> = _feedback.asStateFlow()

    fun syncProfileOnSignIn(user: FirebaseUser) {
        if (user.uid != currentUserId) return
        viewModelScope.launch {
            repository.ensureCreatorProfileSynced(user)
        }
    }

    fun saveDesign(title: String, document: EditorDocument) {
        viewModelScope.launch {
            _feedback.update { CloudActionFeedback(isBusy = true) }
            val result = repository.saveProject(title, document)
            result.fold(
                onSuccess = { savedName ->
                    _feedback.update {
                        CloudActionFeedback(
                            isBusy = false,
                            message = "Saved \"$savedName\" to your Google Cloud workspace",
                            isError = false
                        )
                    }
                },
                onFailure = { error ->
                    _feedback.update {
                        CloudActionFeedback(
                            isBusy = false,
                            message = error.localizedMessage ?: "Failed to save design to cloud",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            _feedback.update { CloudActionFeedback(isBusy = true) }
            val result = repository.deleteProject(projectId)
            result.fold(
                onSuccess = {
                    _feedback.update {
                        CloudActionFeedback(
                            isBusy = false,
                            message = "Removed saved design from cloud",
                            isError = false
                        )
                    }
                },
                onFailure = { error ->
                    _feedback.update {
                        CloudActionFeedback(
                            isBusy = false,
                            message = error.localizedMessage ?: "Could not delete design",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun updateSocialLinks(instagramUrl: String, youtubeUrl: String) {
        viewModelScope.launch {
            _feedback.update { CloudActionFeedback(isBusy = true) }
            val result = repository.updateSocialLinks(instagramUrl, youtubeUrl)
            result.fold(
                onSuccess = {
                    _feedback.update {
                        CloudActionFeedback(
                            isBusy = false,
                            message = "Creator social links saved",
                            isError = false
                        )
                    }
                },
                onFailure = { error ->
                    _feedback.update {
                        CloudActionFeedback(
                            isBusy = false,
                            message = error.localizedMessage ?: "Could not update social links",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun clearFeedback() {
        _feedback.update { it.copy(message = null, isError = false) }
    }
}
