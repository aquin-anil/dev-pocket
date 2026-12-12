package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.AiSessionEntity
import com.example.data.local.ApiCollectionEntity
import com.example.data.local.LearningProgressEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SnippetEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    fun observeProfile(userId: String): Flow<UserProfileDoc?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        displayName: String,
        username: String,
        email: String?,
        photoUrl: String?,
        developerLevel: String,
        favoriteLanguages: List<String>,
        subscriptionTier: String
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifBlank { "Developer" }.take(80)
            val safeUser = username.trim().ifBlank { "dev_${uid.take(6)}" }.take(40)
            val safeLevel = if (developerLevel in listOf("Beginner", "Intermediate", "Advanced", "Senior")) developerLevel else "Intermediate"
            val safeTier = if (subscriptionTier in listOf("FREE", "PRO")) subscriptionTier else "FREE"
            val docRef = db.collection("users").document(uid)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "username" to safeUser,
                    "email" to email?.take(120),
                    "photoUrl" to photoUrl?.take(500),
                    "developerLevel" to safeLevel,
                    "favoriteLanguages" to favoriteLanguages.take(16),
                    "subscriptionTier" to safeTier,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "username" to safeUser,
                    "email" to email?.take(120),
                    "photoUrl" to photoUrl?.take(500),
                    "developerLevel" to safeLevel,
                    "favoriteLanguages" to favoriteLanguages.take(16),
                    "subscriptionTier" to safeTier,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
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

    fun observeProjects(userId: String): Flow<List<ProjectDoc>> = flow {
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users").document(userId).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ProjectDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncProject(project: ProjectEntity): Result<Unit> {
        val docId = sanitizeDocId(project.id)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("projects").document(docId)
            val safeStatus = if (project.status in listOf("ACTIVE", "COMPLETED", "ARCHIVED")) project.status else "ACTIVE"
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "name" to project.name.trim().ifBlank { "Untitled Project" }.take(80),
                    "description" to project.description.take(500),
                    "language" to project.language.trim().ifBlank { "Kotlin" }.take(30),
                    "category" to project.category.trim().ifBlank { "General" }.take(40),
                    "notes" to project.notes.take(5000),
                    "status" to safeStatus,
                    "githubRepo" to project.githubRepo?.take(150),
                    "favorite" to project.favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "name" to project.name.trim().ifBlank { "Untitled Project" }.take(80),
                    "description" to project.description.take(500),
                    "language" to project.language.trim().ifBlank { "Kotlin" }.take(30),
                    "category" to project.category.trim().ifBlank { "General" }.take(40),
                    "notes" to project.notes.take(5000),
                    "status" to safeStatus,
                    "githubRepo" to project.githubRepo?.take(150),
                    "favorite" to project.favorite,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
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

    suspend fun deleteProject(projectId: String): Result<Unit> {
        val docId = sanitizeDocId(projectId)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$docId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("projects").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeSnippets(userId: String): Flow<List<SnippetDoc>> = flow {
        val path = "users/$userId/snippets"
        emitAll(
            db.collection("users").document(userId).collection("snippets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SnippetDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncSnippet(snippet: SnippetEntity): Result<Unit> {
        val docId = sanitizeDocId(snippet.id)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/snippets/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("snippets").document(docId)
            val tags = snippet.tagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(10)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = mapOf(
                    "title" to snippet.title.trim().ifBlank { "Snippet" }.take(100),
                    "description" to snippet.description.take(500),
                    "code" to snippet.code.ifBlank { "// empty" }.take(50000),
                    "language" to snippet.language.trim().ifBlank { "Kotlin" }.take(30),
                    "folder" to snippet.folder.trim().ifBlank { "General" }.take(50),
                    "tags" to tags,
                    "favorite" to snippet.favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to snippet.title.trim().ifBlank { "Snippet" }.take(100),
                    "description" to snippet.description.take(500),
                    "code" to snippet.code.ifBlank { "// empty" }.take(50000),
                    "language" to snippet.language.trim().ifBlank { "Kotlin" }.take(30),
                    "folder" to snippet.folder.trim().ifBlank { "General" }.take(50),
                    "tags" to tags,
                    "favorite" to snippet.favorite,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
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

    suspend fun deleteSnippet(snippetId: String): Result<Unit> {
        val docId = sanitizeDocId(snippetId)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/snippets/$docId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("snippets").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncLearningProgress(progress: LearningProgressEntity): Result<Unit> {
        val docId = sanitizeDocId(progress.courseId)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/learning_progress/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("learning_progress").document(docId)
            val completed = progress.completedLessonsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(30)
            val bookmarked = progress.bookmarkedLessonsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(30)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "courseId" to progress.courseId.take(50),
                        "completedLessons" to completed,
                        "bookmarkedLessons" to bookmarked,
                        "lastLessonId" to progress.lastLessonId.take(50),
                        "quizScore" to progress.quizScore.coerceIn(0, 100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "courseId" to progress.courseId.take(50),
                        "completedLessons" to completed,
                        "bookmarkedLessons" to bookmarked,
                        "lastLessonId" to progress.lastLessonId.take(50),
                        "quizScore" to progress.quizScore.coerceIn(0, 100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncAiSession(session: AiSessionEntity): Result<Unit> {
        val docId = sanitizeDocId(session.id)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/ai_sessions/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("ai_sessions").document(docId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to session.title.ifBlank { "DevAI Chat" }.take(120),
                        "modelName" to session.modelName.ifBlank { "gemini-4-hydrogen" }.take(60),
                        "preview" to session.preview.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to session.title.ifBlank { "DevAI Chat" }.take(120),
                        "modelName" to session.modelName.ifBlank { "gemini-4-hydrogen" }.take(60),
                        "preview" to session.preview.take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncApiCollectionItem(item: ApiCollectionEntity): Result<Unit> {
        val docId = sanitizeDocId(item.id)
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/api_collections/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("api_collections").document(docId)
            val safeMethod = if (item.method in listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) item.method else "GET"
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "collectionName" to item.collectionName.ifBlank { "Default" }.take(80),
                        "name" to item.name.ifBlank { "Request" }.take(100),
                        "method" to safeMethod,
                        "url" to item.url.ifBlank { "https://httpbin.org/get" }.take(1000),
                        "headersJson" to item.headersJson.take(5000),
                        "body" to item.body.take(20000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "collectionName" to item.collectionName.ifBlank { "Default" }.take(80),
                        "name" to item.name.ifBlank { "Request" }.take(100),
                        "method" to safeMethod,
                        "url" to item.url.ifBlank { "https://httpbin.org/get" }.take(1000),
                        "headersJson" to item.headersJson.take(5000),
                        "body" to item.body.take(20000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserCloudData(): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val subCollections = listOf("projects", "snippets", "learning_progress", "ai_sessions", "api_collections")
            for (sub in subCollections) {
                val docs = userDoc.collection(sub).get().await()
                for (doc in docs.documents) {
                    doc.reference.delete().await()
                }
            }
            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
