package com.example.studio.cloud

import android.content.Context
import com.example.studio.model.EditorDocument
import com.example.studio.model.TextLayer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StudioCloudRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(createFirestoreInstance(context))

    private val auth: FirebaseAuth?
        get() = runCatching { Firebase.auth }.getOrNull()

    private fun requireUserId(): String {
        return auth?.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    companion object {
        private fun createFirestoreInstance(context: Context): FirebaseFirestore {
            val appContext = context.applicationContext ?: context
            val resId = appContext.resources.getIdentifier(
                "firestore_database_id",
                "string",
                appContext.packageName
            )
            val dbId = if (resId != 0) appContext.getString(resId).trim() else ""
            return if (dbId.isNotEmpty()) {
                FirebaseFirestore.getInstance(dbId)
            } else {
                FirebaseFirestore.getInstance()
            }
        }
    }

    suspend fun ensureCreatorProfileSynced(user: FirebaseUser): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snapshot = docRef.get().await()
            val safeName = user.displayName?.trim()?.take(100)?.ifBlank { null } ?: "FrameStudio Creator"
            val safeEmail = user.email?.trim()?.take(200)?.ifBlank { null }
            val safePhoto = user.photoUrl?.toString()?.trim()?.take(500)?.ifBlank { null }

            if (!snapshot.exists()) {
                val payload = mapOf<String, Any?>(
                    "uid" to user.uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "instagramUrl" to CreatorSocialConstants.DEFAULT_INSTAGRAM_URL,
                    "youtubeUrl" to CreatorSocialConstants.DEFAULT_YOUTUBE_URL,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val existingIg = (snapshot.getString("instagramUrl") ?: "").trim()
                val existingYt = (snapshot.getString("youtubeUrl") ?: "").trim()
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEmail != null) updates["email"] = safeEmail
                if (safePhoto != null) updates["photoUrl"] = safePhoto
                if (existingIg.isBlank()) updates["instagramUrl"] = CreatorSocialConstants.DEFAULT_INSTAGRAM_URL
                if (existingYt.isBlank()) updates["youtubeUrl"] = CreatorSocialConstants.DEFAULT_YOUTUBE_URL
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val currentUid = requireUserId()
        require(currentUid == uid) { "Cannot observe another user's profile." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeProjects(uid: String): Flow<List<CloudStudioProject>> = flow {
        val currentUid = requireUserId()
        require(currentUid == uid) { "Cannot observe another user's projects." }
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudStudioProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProject(title: String, document: EditorDocument): Result<String> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(80).ifBlank { "Studio Design" }
            val projectId = UUID.randomUUID().toString()
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path

            val encodedLayers = StudioDocumentCodec.encodeLayers(document.layers)
            val headlinePreview = document.layers
                .filterIsInstance<TextLayer>()
                .firstOrNull()
                ?.text
                ?.replace("\n", " ")
                ?.trim()
                ?.take(120)
                ?: safeTitle

            val payload = mapOf<String, Any>(
                "userId" to uid,
                "title" to safeTitle,
                "aspectPreset" to document.aspectPreset.name,
                "canvasWidthPx" to document.canvasWidthPx.coerceIn(320, 3840),
                "canvasHeightPx" to document.canvasHeightPx.coerceIn(320, 3840),
                "background" to StudioDocumentCodec.encodeBackground(document.background),
                "overlayDimAlpha" to document.overlayDimAlpha.toDouble().coerceIn(0.0, 0.8),
                "layers" to encodedLayers,
                "headlinePreview" to headlinePreview,
                "layerCount" to encodedLayers.size,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(safeTitle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSocialLinks(instagramUrl: String, youtubeUrl: String): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeIg = instagramUrl.trim().take(300).ifBlank { CreatorSocialConstants.DEFAULT_INSTAGRAM_URL }
            val safeYt = youtubeUrl.trim().take(300).ifBlank { CreatorSocialConstants.DEFAULT_YOUTUBE_URL }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "instagramUrl" to safeIg,
                    "youtubeUrl" to safeYt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
