package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AiSessionEntity
import com.example.data.local.ApiCollectionEntity
import com.example.data.local.DevPocketDatabase
import com.example.data.local.LearningProgressEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SnippetEntity
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.remote.ProjectDoc
import com.example.data.remote.SnippetDoc
import com.example.data.remote.UserProfileDoc
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

class CloudSyncViewModel(
    private val syncRepo: FirestoreSyncRepository,
    private val db: DevPocketDatabase,
    private val currentUserId: String
) : ViewModel() {

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    val profileState: StateFlow<CloudUiState<UserProfileDoc?>> = syncRepo.observeProfile(currentUserId)
        .map<UserProfileDoc?, CloudUiState<UserProfileDoc?>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing profile", root)
            emit(CloudUiState.Error(root.message ?: "Failed to load cloud profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudUiState.Loading
        )

    val cloudProjectsState: StateFlow<CloudUiState<List<ProjectDoc>>> = syncRepo.observeProjects(currentUserId)
        .map<List<ProjectDoc>, CloudUiState<List<ProjectDoc>>> { docs ->
            // Merge remote projects into Room cache
            viewModelScope.launch {
                docs.forEach { d ->
                    db.projectDao().upsert(
                        ProjectEntity(
                            id = d.id,
                            name = d.name,
                            description = d.description,
                            language = d.language,
                            category = d.category,
                            notes = d.notes,
                            status = d.status,
                            githubRepo = d.githubRepo,
                            favorite = d.favorite,
                            updatedAt = d.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    )
                }
            }
            CloudUiState.Success(docs)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing projects", root)
            emit(CloudUiState.Error(root.message ?: "Failed to sync projects"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudUiState.Loading
        )

    val cloudSnippetsState: StateFlow<CloudUiState<List<SnippetDoc>>> = syncRepo.observeSnippets(currentUserId)
        .map<List<SnippetDoc>, CloudUiState<List<SnippetDoc>>> { docs ->
            viewModelScope.launch {
                docs.forEach { d ->
                    db.snippetDao().upsert(
                        SnippetEntity(
                            id = d.id,
                            title = d.title,
                            description = d.description,
                            code = d.code,
                            language = d.language,
                            folder = d.folder,
                            tagsCsv = d.tags.joinToString(", "),
                            favorite = d.favorite,
                            updatedAt = d.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    )
                }
            }
            CloudUiState.Success(docs)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing snippets", root)
            emit(CloudUiState.Error(root.message ?: "Failed to sync snippets"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudUiState.Loading
        )

    fun ensureProfileSynced(
        displayName: String,
        username: String,
        email: String?,
        photoUrl: String?,
        developerLevel: String,
        favoriteLanguages: List<String>,
        subscriptionTier: String
    ) {
        viewModelScope.launch {
            syncRepo.upsertUserProfile(
                displayName = displayName,
                username = username,
                email = email,
                photoUrl = photoUrl,
                developerLevel = developerLevel,
                favoriteLanguages = favoriteLanguages,
                subscriptionTier = subscriptionTier
            ).onFailure { err ->
                _syncMessage.value = err.localizedMessage
            }
        }
    }

    fun syncSnippet(snippet: SnippetEntity) {
        viewModelScope.launch {
            syncRepo.syncSnippet(snippet).onFailure { _syncMessage.value = it.localizedMessage }
        }
    }

    fun deleteSnippet(id: String) {
        viewModelScope.launch {
            syncRepo.deleteSnippet(id).onFailure { _syncMessage.value = it.localizedMessage }
        }
    }

    fun syncProject(project: ProjectEntity) {
        viewModelScope.launch {
            syncRepo.syncProject(project).onFailure { _syncMessage.value = it.localizedMessage }
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            syncRepo.deleteProject(id).onFailure { _syncMessage.value = it.localizedMessage }
        }
    }

    fun syncLearningProgress(progress: LearningProgressEntity) {
        viewModelScope.launch {
            syncRepo.syncLearningProgress(progress).onFailure { _syncMessage.value = it.localizedMessage }
        }
    }

    fun syncAiSession(session: AiSessionEntity) {
        viewModelScope.launch {
            syncRepo.syncAiSession(session).onFailure { _syncMessage.value = it.localizedMessage }
        }
    }

    fun syncApiCollection(item: ApiCollectionEntity) {
        viewModelScope.launch {
            syncRepo.syncApiCollectionItem(item).onFailure { _syncMessage.value = it.localizedMessage }
        }
    }

    fun syncAllLocalToCloud() {
        viewModelScope.launch {
            val localSnippets = db.snippetDao().getAllOnce()
            val localProjects = db.projectDao().getAllOnce()
            var errors = 0
            localSnippets.forEach { if (syncRepo.syncSnippet(it).isFailure) errors++ }
            localProjects.forEach { if (syncRepo.syncProject(it).isFailure) errors++ }
            _syncMessage.value = if (errors == 0) {
                "Synced ${localSnippets.size} snippets and ${localProjects.size} projects to Cloud."
            } else {
                "Sync finished with $errors error(s)."
            }
        }
    }

    fun deleteCloudAccountData(onDone: () -> Unit) {
        viewModelScope.launch {
            syncRepo.deleteAllUserCloudData()
            onDone()
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    private companion object {
        const val TAG = "CloudSyncVM"
    }
}
