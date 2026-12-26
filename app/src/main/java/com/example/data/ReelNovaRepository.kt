package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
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

class ReelNovaRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?,
        photoUrl: String?,
        defaultLanguage: String,
        defaultQuality: String
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val existing = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Creator" }.take(80)
            val safeLang = if (defaultLanguage in listOf("en", "bn", "hi")) defaultLanguage else "en"
            val safeQuality = if (defaultQuality == "1080p" || defaultQuality == "4K") defaultQuality else "4K"

            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "preferredLanguage" to safeLang,
                    "defaultExportQuality" to safeQuality,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                email?.trim()?.take(120)?.takeIf { it.isNotEmpty() }?.let { payload["email"] = it }
                photoUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() }?.let { payload["photoUrl"] = it }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        preferredLanguage: String,
        defaultExportQuality: String
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val safeLang = if (preferredLanguage in listOf("en", "bn", "hi")) preferredLanguage else "en"
            val safeQuality = if (defaultExportQuality == "1080p" || defaultExportQuality == "4K") defaultExportQuality else "4K"
            docRef.update(
                mapOf(
                    "preferredLanguage" to safeLang,
                    "defaultExportQuality" to safeQuality,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeProjects(userId: String): Flow<List<CreativeProject>> = flow {
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users").document(userId).collection("projects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CreativeProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProject(project: CreativeProject): Result<String> {
        var path = "users/unauthenticated/projects"
        return try {
            val uid = requireUserId()
            val isNew = project.id.isBlank()
            val docId = if (isNew) "proj_${UUID.randomUUID().toString().replace("-", "").take(16)}" else project.id
            val docRef = db.collection("users").document(uid).collection("projects").document(docId)
            path = docRef.path

            val safeTitle = project.title.trim().ifBlank { "ReelNova Edit" }.take(120)
            val safeMediaType = if (project.mediaType == "VIDEO") "VIDEO" else "PHOTO"
            val safeEffect = project.effectPreset.trim().ifBlank { "ORIGINAL" }.take(40)
            val safeBrightness = project.brightness.coerceIn(-100.0, 100.0)
            val safeContrast = project.contrast.coerceIn(0.0, 3.0)
            val safeSaturation = project.saturation.coerceIn(0.0, 3.0)
            val safeVignette = project.vignette.coerceIn(0.0, 1.0)
            val safeCaption = project.caption.take(1000)
            val safeHashtags = project.hashtags.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
            val safeTrack = project.musicTrackName.take(100)
            val safeVibe = project.musicVibe.take(60)
            val safeScript = project.voiceoverScript.take(1200)
            val safeQuality = if (project.exportQuality == "1080p") "1080p" else "4K"
            val safeLang = if (project.language in listOf("en", "bn", "hi")) project.language else "en"
            val safeStatus = if (project.status in listOf("DRAFT", "EXPORTED", "SHARED")) project.status else "DRAFT"
            val safeSummary = project.aiSummary.take(600)

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "mediaType" to safeMediaType,
                    "effectPreset" to safeEffect,
                    "brightness" to safeBrightness,
                    "contrast" to safeContrast,
                    "saturation" to safeSaturation,
                    "vignette" to safeVignette,
                    "caption" to safeCaption,
                    "hashtags" to safeHashtags,
                    "musicTrackName" to safeTrack,
                    "musicVibe" to safeVibe,
                    "voiceoverScript" to safeScript,
                    "hasVoiceover" to project.hasVoiceover,
                    "exportQuality" to safeQuality,
                    "language" to safeLang,
                    "sharedPlatforms" to project.sharedPlatforms.take(10),
                    "viewsCount" to project.viewsCount.coerceIn(0L, 1_000_000_000L),
                    "likesCount" to project.likesCount.coerceIn(0L, 1_000_000_000L),
                    "sharesCount" to project.sharesCount.coerceIn(0L, 1_000_000_000L),
                    "status" to safeStatus,
                    "aiSummary" to safeSummary,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                // Action 1 partial update — preserves immutable userId and createdAt
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "effectPreset" to safeEffect,
                        "brightness" to safeBrightness,
                        "contrast" to safeContrast,
                        "saturation" to safeSaturation,
                        "vignette" to safeVignette,
                        "caption" to safeCaption,
                        "hashtags" to safeHashtags,
                        "musicTrackName" to safeTrack,
                        "musicVibe" to safeVibe,
                        "voiceoverScript" to safeScript,
                        "hasVoiceover" to project.hasVoiceover,
                        "exportQuality" to safeQuality,
                        "language" to safeLang,
                        "status" to safeStatus,
                        "aiSummary" to safeSummary,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (project.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordProjectShare(
        projectId: String,
        platformName: String,
        currentPlatforms: List<String>,
        currentSharesCount: Long
    ): Result<Unit> {
        var path = "users/unauthenticated/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            path = docRef.path
            val updatedPlatforms = (currentPlatforms + platformName).distinct().take(10)
            // Action 2 partial update
            docRef.update(
                mapOf(
                    "sharedPlatforms" to updatedPlatforms,
                    "sharesCount" to (currentSharesCount + 1L).coerceIn(0L, 1_000_000_000L),
                    "status" to "SHARED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProjectMetrics(
        projectId: String,
        viewsCount: Long,
        likesCount: Long,
        sharesCount: Long
    ): Result<Unit> {
        var path = "users/unauthenticated/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            path = docRef.path
            // Action 3 partial update
            docRef.update(
                mapOf(
                    "viewsCount" to viewsCount.coerceIn(0L, 1_000_000_000L),
                    "likesCount" to likesCount.coerceIn(0L, 1_000_000_000L),
                    "sharesCount" to sharesCount.coerceIn(0L, 1_000_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var path = "users/unauthenticated/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("projects").document(projectId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAssistantMessages(userId: String): Flow<List<AssistantMessage>> = flow {
        val path = "users/$userId/assistantMessages"
        emitAll(
            db.collection("users").document(userId).collection("assistantMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AssistantMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addAssistantMessage(role: String, text: String, language: String): Result<Unit> {
        var path = "users/unauthenticated/assistantMessages"
        return try {
            val uid = requireUserId()
            val docId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("users").document(uid).collection("assistantMessages").document(docId)
            path = docRef.path
            val safeRole = if (role == "model") "model" else "user"
            val safeText = text.trim().ifBlank { return Result.success(Unit) }.take(4000)
            val safeLang = if (language in listOf("en", "bn", "hi")) language else "en"
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to safeRole,
                    "text" to safeText,
                    "language" to safeLang,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAssistantMessages(messageIds: List<String>): Result<Unit> {
        var path = "users/unauthenticated/assistantMessages"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("assistantMessages")
            path = col.path
            messageIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    if (id.isNotBlank()) batch.delete(col.document(id))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val dbId = context.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(dbId)
            // Enable persistent offline cache seamlessly across sessions
            runCatching {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                firestore.firestoreSettings = settings
            }
            return firestore
        }
    }
}
