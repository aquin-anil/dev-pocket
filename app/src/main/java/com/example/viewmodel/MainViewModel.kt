package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.prefs.AccentColorOption
import com.example.core.prefs.AiProviderOption
import com.example.core.prefs.AppPreferencesState
import com.example.core.prefs.EditorThemeOption
import com.example.core.prefs.ThemeMode
import com.example.core.prefs.UserPreferencesRepository
import com.example.core.security.ConnectivityObserver
import com.example.core.security.SecureKeyStore
import com.example.data.local.AiMessageEntity
import com.example.data.local.AiSessionEntity
import com.example.data.local.ApiCollectionEntity
import com.example.data.local.ApiHistoryEntity
import com.example.data.local.CodeFileEntity
import com.example.data.local.DevPocketDatabase
import com.example.data.local.EnvVarEntity
import com.example.data.local.FavoriteRepoEntity
import com.example.data.local.LearningProgressEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SnippetEntity
import com.example.data.remote.AiRepository
import com.example.data.remote.ChatTurn
import com.example.data.remote.CodeExecutionService
import com.example.data.remote.DeviceCodeResponse
import com.example.data.remote.ExecutionResult
import com.example.data.remote.GitHubApiClient
import com.example.data.remote.GitHubBranch
import com.example.data.remote.GitHubCommit
import com.example.data.remote.GitHubContentItem
import com.example.data.remote.GitHubIssueOrPr
import com.example.data.remote.GitHubRepo
import com.example.data.remote.GitHubUser
import com.example.data.remote.HttpExecutionResult
import com.example.data.remote.NetworkToolsService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed interface AiChatState {
    data object Idle : AiChatState
    data object Loading : AiChatState
    data class Streaming(val partialText: String) : AiChatState
    data class Error(val message: String) : AiChatState
}

data class GitHubUiState(
    val isConnected: Boolean = false,
    val isLoading: Boolean = false,
    val user: GitHubUser? = null,
    val repos: List<GitHubRepo> = emptyList(),
    val searchResults: List<GitHubRepo> = emptyList(),
    val selectedRepo: GitHubRepo? = null,
    val currentPath: String = "",
    val repoContents: List<GitHubContentItem> = emptyList(),
    val previewFilePath: String? = null,
    val previewFileContent: String? = null,
    val readmeContent: String? = null,
    val branches: List<GitHubBranch> = emptyList(),
    val commits: List<GitHubCommit> = emptyList(),
    val issuesAndPrs: List<GitHubIssueOrPr> = emptyList(),
    val languages: Map<String, Long> = emptyMap(),
    val deviceFlowPrompt: DeviceCodeResponse? = null,
    val error: String? = null
)

class MainViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    val db: DevPocketDatabase = DevPocketDatabase.getInstance(application)
    private val prefsRepo = UserPreferencesRepository(application)
    val keyStore = SecureKeyStore(application)
    private val connectivity = ConnectivityObserver(application)
    private val aiRepository = AiRepository()
    private val gitHubClient = GitHubApiClient()
    val networkTools = NetworkToolsService()
    val codeExecutionService = CodeExecutionService(application)

    val isOnline: StateFlow<Boolean> = connectivity.isOnline

    val preferences: StateFlow<AppPreferencesState> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppPreferencesState()
    )

    val codeFiles = db.codeFileDao().observeAllFiles().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )
    val snippets = db.snippetDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )
    val projects = db.projectDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )
    val learningProgress = db.learningProgressDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )
    val apiCollections = db.apiToolsDao().observeCollections().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )
    val apiHistory = db.apiToolsDao().observeHistory().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )
    val envVars = db.apiToolsDao().observeEnvVars().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )
    val aiSessions = db.aiChatDao().observeSessions().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )
    val notifications = db.notificationDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )
    val favoriteRepos = db.favoriteRepoDao().observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList()
    )

    private val _activeFileId = MutableStateFlow<String?>(null)
    val activeFileId: StateFlow<String?> = _activeFileId.asStateFlow()

    private val _activeAiSessionId = MutableStateFlow<String?>(null)
    val activeAiSessionId: StateFlow<String?> = _activeAiSessionId.asStateFlow()

    private val _activeAiMessages = MutableStateFlow<List<AiMessageEntity>>(emptyList())
    val activeAiMessages: StateFlow<List<AiMessageEntity>> = _activeAiMessages.asStateFlow()

    private val _aiChatState = MutableStateFlow<AiChatState>(AiChatState.Idle)
    val aiChatState: StateFlow<AiChatState> = _aiChatState.asStateFlow()

    private val _gitHubState = MutableStateFlow(GitHubUiState())
    val gitHubState: StateFlow<GitHubUiState> = _gitHubState.asStateFlow()

    private val _editorRunOutput = MutableStateFlow<ExecutionResult?>(null)
    val editorRunOutput: StateFlow<ExecutionResult?> = _editorRunOutput.asStateFlow()

    private val _editorRunError = MutableStateFlow<String?>(null)
    val editorRunError: StateFlow<String?> = _editorRunError.asStateFlow()

    private val _isRunningCode = MutableStateFlow(false)
    val isRunningCode: StateFlow<Boolean> = _isRunningCode.asStateFlow()

    private var messagesJob: Job? = null
    private var deviceFlowJob: Job? = null

    init {
        viewModelScope.launch {
            if (db.codeFileDao().count() == 0) {
                val starter = CodeFileEntity(
                    name = "Main.kt",
                    language = "Kotlin",
                    content = "fun main() {\n    val toolkit = \"DevPocket\"\n    println(\"Hello from \$toolkit!\")\n}"
                )
                db.codeFileDao().upsert(starter)
                _activeFileId.value = starter.id

                db.notificationDao().insert(
                    NotificationEntity(
                        title = "Welcome to DevPocket",
                        message = "Explore 46 developer tools, offline code editor, 14 programming courses, and DevAI.",
                        category = "LEARNING"
                    )
                )
            } else {
                val first = db.codeFileDao().observeAllFiles().first().firstOrNull()
                _activeFileId.value = first?.id
            }

            // Restore GitHub token if previously stored securely
            val savedToken = keyStore.getSecret(SecureKeyStore.KEY_GITHUB_TOKEN)
            if (!savedToken.isNullOrBlank()) {
                loadGitHubWithToken(savedToken)
            }
        }
    }

    // --- Preferences ---
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setAccentColor(accent: AccentColorOption) = viewModelScope.launch { prefsRepo.setAccentColor(accent) }
    fun setEditorFontSize(size: Int) = viewModelScope.launch { prefsRepo.setEditorFontSize(size) }
    fun setEditorTheme(theme: EditorThemeOption) = viewModelScope.launch { prefsRepo.setEditorTheme(theme) }
    fun setAutoSaveEditor(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoSaveEditor(enabled) }
    fun setAiProvider(provider: AiProviderOption) = viewModelScope.launch { prefsRepo.setAiProvider(provider) }
    fun setGeminiModel(model: String) = viewModelScope.launch { prefsRepo.setGeminiModel(model) }
    fun setOpenRouterModel(model: String) = viewModelScope.launch { prefsRepo.setOpenRouterModel(model) }
    fun setOfflineModeChosen(chosen: Boolean) = viewModelScope.launch { prefsRepo.setOfflineModeChosen(chosen) }
    fun setSandboxEndpoint(url: String) = viewModelScope.launch { prefsRepo.setSandboxEndpoint(url) }
    fun updateNotificationPref(key: String, enabled: Boolean) = viewModelScope.launch {
        prefsRepo.updateNotificationSetting(key, enabled)
    }
    fun toggleDashboardWidget(widgetKey: String, visible: Boolean) = viewModelScope.launch {
        prefsRepo.setDashboardWidgetVisibility(widgetKey, visible)
    }
    fun updateLocalProfile(displayName: String, username: String, level: String, languages: String) = viewModelScope.launch {
        prefsRepo.updateLocalProfile(displayName, username, level, languages)
    }
    fun markDailyChallengeDone(dateStr: String) = viewModelScope.launch {
        prefsRepo.markDailyChallengeCompleted(dateStr)
    }

    // --- Code Editor ---
    fun selectFile(fileId: String) {
        _activeFileId.value = fileId
        viewModelScope.launch {
            db.codeFileDao().getById(fileId)?.let { f ->
                db.codeFileDao().upsert(f.copy(isOpenInTab = true, lastOpenedAt = System.currentTimeMillis()))
            }
        }
    }

    fun createNewFile(name: String, language: String, content: String = "", projectId: String? = null) {
        viewModelScope.launch {
            val file = CodeFileEntity(
                name = name.trim().ifBlank { "Untitled.txt" },
                language = language,
                content = content,
                projectId = projectId,
                isOpenInTab = true
            )
            db.codeFileDao().upsert(file)
            _activeFileId.value = file.id
        }
    }

    fun updateFileContent(file: CodeFileEntity, newContent: String) {
        viewModelScope.launch {
            db.codeFileDao().upsert(file.copy(content = newContent, updatedAt = System.currentTimeMillis()))
        }
    }

    fun updateFileMeta(file: CodeFileEntity, newName: String, newLanguage: String) {
        viewModelScope.launch {
            db.codeFileDao().upsert(
                file.copy(
                    name = newName.trim().ifBlank { file.name },
                    language = newLanguage,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun closeFileTab(file: CodeFileEntity) {
        viewModelScope.launch {
            db.codeFileDao().upsert(file.copy(isOpenInTab = false))
            if (_activeFileId.value == file.id) {
                val next = db.codeFileDao().observeAllFiles().first().firstOrNull { it.id != file.id && it.isOpenInTab }
                _activeFileId.value = next?.id
            }
        }
    }

    fun deleteFile(fileId: String) {
        viewModelScope.launch {
            db.codeFileDao().deleteById(fileId)
            if (_activeFileId.value == fileId) {
                _activeFileId.value = db.codeFileDao().observeAllFiles().first().firstOrNull()?.id
            }
        }
    }

    fun runCodeInEditor(language: String, code: String) {
        viewModelScope.launch {
            _isRunningCode.value = true
            _editorRunError.value = null
            _editorRunOutput.value = null
            val res = codeExecutionService.runCode(language, code, preferences.value.sandboxEndpoint)
            res.onSuccess { _editorRunOutput.value = it }
                .onFailure { _editorRunError.value = it.localizedMessage ?: "Execution failed" }
            _isRunningCode.value = false
        }
    }

    fun clearRunOutput() {
        _editorRunOutput.value = null
        _editorRunError.value = null
    }

    // --- Snippets ---
    fun saveSnippet(snippet: SnippetEntity, onCloudSync: ((SnippetEntity) -> Unit)? = null) {
        viewModelScope.launch {
            val clean = snippet.copy(updatedAt = System.currentTimeMillis())
            db.snippetDao().upsert(clean)
            onCloudSync?.invoke(clean)
        }
    }

    fun deleteSnippet(snippetId: String, onCloudDelete: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            db.snippetDao().deleteById(snippetId)
            onCloudDelete?.invoke(snippetId)
        }
    }

    fun exportSnippetsJson(): String {
        val list = snippets.value
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("title", s.title)
                put("description", s.description)
                put("code", s.code)
                put("language", s.language)
                put("folder", s.folder)
                put("tagsCsv", s.tagsCsv)
                put("favorite", s.favorite)
            })
        }
        return arr.toString(2)
    }

    fun importSnippetsJson(jsonStr: String, onCloudSync: ((SnippetEntity) -> Unit)? = null): Result<Int> {
        return try {
            val arr = JSONArray(jsonStr.trim())
            val imported = mutableListOf<SnippetEntity>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val s = SnippetEntity(
                    id = o.optString("id").ifBlank { UUID.randomUUID().toString().replace("-", "") },
                    title = o.optString("title", "Imported Snippet"),
                    description = o.optString("description", ""),
                    code = o.optString("code", ""),
                    language = o.optString("language", "Kotlin"),
                    folder = o.optString("folder", "Imported"),
                    tagsCsv = o.optString("tagsCsv", ""),
                    favorite = o.optBoolean("favorite", false)
                )
                imported.add(s)
            }
            viewModelScope.launch {
                db.snippetDao().upsertAll(imported)
                imported.forEach { onCloudSync?.invoke(it) }
            }
            Result.success(imported.size)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid snippet JSON: ${e.localizedMessage}"))
        }
    }

    // --- Projects ---
    fun saveProject(project: ProjectEntity, onCloudSync: ((ProjectEntity) -> Unit)? = null) {
        viewModelScope.launch {
            val clean = project.copy(updatedAt = System.currentTimeMillis())
            db.projectDao().upsert(clean)
            onCloudSync?.invoke(clean)
        }
    }

    fun deleteProject(projectId: String, onCloudDelete: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            db.projectDao().deleteById(projectId)
            onCloudDelete?.invoke(projectId)
        }
    }

    // --- Learning Center ---
    fun markLessonComplete(
        courseId: String,
        lessonId: String,
        onCloudSync: ((LearningProgressEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            prefsRepo.setLastLearningPosition(courseId, lessonId)
            val existing = db.learningProgressDao().getForCourse(courseId)
            val completed = existing?.completedLessonsCsv
                ?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            completed.add(lessonId)
            val updated = (existing ?: LearningProgressEntity(courseId = courseId)).copy(
                completedLessonsCsv = completed.joinToString(","),
                lastLessonId = lessonId,
                updatedAt = System.currentTimeMillis()
            )
            db.learningProgressDao().upsert(updated)
            onCloudSync?.invoke(updated)
        }
    }

    fun toggleLessonBookmark(
        courseId: String,
        lessonId: String,
        onCloudSync: ((LearningProgressEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val existing = db.learningProgressDao().getForCourse(courseId)
            val bookmarks = existing?.bookmarkedLessonsCsv
                ?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            if (!bookmarks.add(lessonId)) bookmarks.remove(lessonId)
            val updated = (existing ?: LearningProgressEntity(courseId = courseId)).copy(
                bookmarkedLessonsCsv = bookmarks.joinToString(","),
                updatedAt = System.currentTimeMillis()
            )
            db.learningProgressDao().upsert(updated)
            onCloudSync?.invoke(updated)
        }
    }

    fun saveQuizScore(
        courseId: String,
        scorePercent: Int,
        onCloudSync: ((LearningProgressEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val existing = db.learningProgressDao().getForCourse(courseId)
            val updated = (existing ?: LearningProgressEntity(courseId = courseId)).copy(
                quizScore = maxOf(existing?.quizScore ?: 0, scorePercent.coerceIn(0, 100)),
                updatedAt = System.currentTimeMillis()
            )
            db.learningProgressDao().upsert(updated)
            onCloudSync?.invoke(updated)
        }
    }

    // --- API Tools ---
    suspend fun executeApiToolRequest(
        method: String,
        rawUrl: String,
        headers: Map<String, String>,
        body: String
    ): Result<HttpExecutionResult> {
        val enabledVars = db.apiToolsDao().getEnabledEnvVars()
        fun substitute(input: String): String {
            var out = input
            for (v in enabledVars) {
                out = out.replace("{{${v.keyName}}}", v.value)
            }
            return out
        }
        val resolvedUrl = substitute(rawUrl)
        val resolvedHeaders = headers.mapValues { (_, v) -> substitute(v) }
        val resolvedBody = substitute(body)

        val res = networkTools.executeHttpRequest(method, resolvedUrl, resolvedHeaders, resolvedBody)
        res.onSuccess { r ->
            db.apiToolsDao().insertHistory(
                ApiHistoryEntity(
                    method = method.uppercase(),
                    url = resolvedUrl,
                    statusCode = r.statusCode,
                    latencyMs = r.latencyMs,
                    requestHeadersJson = JSONObject(resolvedHeaders).toString(),
                    requestBody = resolvedBody,
                    responseHeadersJson = JSONObject(r.headers).toString(),
                    responseBody = r.body.take(30_000)
                )
            )
        }
        return res
    }

    fun saveToApiCollection(
        collectionName: String,
        name: String,
        method: String,
        url: String,
        headersJson: String,
        body: String,
        onCloudSync: ((ApiCollectionEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val item = ApiCollectionEntity(
                collectionName = collectionName.ifBlank { "Default" },
                name = name.ifBlank { "$method $url".take(40) },
                method = method.uppercase(),
                url = url,
                headersJson = headersJson,
                body = body
            )
            db.apiToolsDao().upsertCollectionItem(item)
            onCloudSync?.invoke(item)
        }
    }

    fun deleteApiCollectionItem(id: String) = viewModelScope.launch {
        db.apiToolsDao().deleteCollectionItem(id)
    }

    fun clearApiHistory() = viewModelScope.launch { db.apiToolsDao().clearHistory() }

    fun saveEnvVar(key: String, value: String, enabled: Boolean = true) = viewModelScope.launch {
        if (key.isNotBlank()) {
            db.apiToolsDao().upsertEnvVar(EnvVarEntity(key.trim(), value, enabled))
        }
    }

    fun deleteEnvVar(key: String) = viewModelScope.launch { db.apiToolsDao().deleteEnvVar(key) }

    // --- DevAI Assistant ---
    fun selectAiSession(sessionId: String) {
        _activeAiSessionId.value = sessionId
        _aiChatState.value = AiChatState.Idle
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            db.aiChatDao().observeMessages(sessionId).collect { list ->
                _activeAiMessages.value = list
            }
        }
    }

    fun startNewAiChat() {
        messagesJob?.cancel()
        _activeAiSessionId.value = null
        _activeAiMessages.value = emptyList()
        _aiChatState.value = AiChatState.Idle
    }

    fun deleteAiSession(sessionId: String) {
        viewModelScope.launch {
            db.aiChatDao().deleteMessagesForSession(sessionId)
            db.aiChatDao().deleteSessionById(sessionId)
            if (_activeAiSessionId.value == sessionId) {
                startNewAiChat()
            }
        }
    }

    fun sendAiMessage(
        prompt: String,
        onCloudSyncSession: ((AiSessionEntity) -> Unit)? = null
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        if (_aiChatState.value is AiChatState.Loading || _aiChatState.value is AiChatState.Streaming) return

        viewModelScope.launch {
            val pref = preferences.value
            val sessionId = _activeAiSessionId.value ?: UUID.randomUUID().toString().replace("-", "").also { newId ->
                val newSession = AiSessionEntity(
                    id = newId,
                    title = trimmed.take(48),
                    modelName = if (pref.aiProvider == AiProviderOption.GEMINI_AI_LOGIC) pref.geminiModel else pref.openRouterModel,
                    preview = trimmed.take(120)
                )
                db.aiChatDao().upsertSession(newSession)
                onCloudSyncSession?.invoke(newSession)
                selectAiSession(newId)
            }

            val existingHistory = db.aiChatDao().getMessagesOnce(sessionId).map {
                ChatTurn(role = it.role, text = it.content)
            }

            val userMsg = AiMessageEntity(sessionId = sessionId, role = "user", content = trimmed)
            db.aiChatDao().insertMessage(userMsg)
            _aiChatState.value = AiChatState.Loading

            try {
                val res = aiRepository.streamChatReply(
                    provider = pref.aiProvider,
                    geminiModelName = pref.geminiModel,
                    openRouterModelName = pref.openRouterModel,
                    openRouterApiKey = keyStore.getSecret(SecureKeyStore.KEY_OPENROUTER_API_KEY),
                    history = existingHistory,
                    userMessage = trimmed,
                    onChunk = { partial ->
                        _aiChatState.value = AiChatState.Streaming(partial)
                    }
                )
                res.onSuccess { fullReply ->
                    val modelMsg = AiMessageEntity(sessionId = sessionId, role = "model", content = fullReply)
                    db.aiChatDao().insertMessage(modelMsg)
                    val updatedSession = AiSessionEntity(
                        id = sessionId,
                        title = trimmed.take(48),
                        modelName = if (pref.aiProvider == AiProviderOption.GEMINI_AI_LOGIC) pref.geminiModel else pref.openRouterModel,
                        preview = fullReply.take(140)
                    )
                    db.aiChatDao().upsertSession(updatedSession)
                    onCloudSyncSession?.invoke(updatedSession)
                    _aiChatState.value = AiChatState.Idle
                }.onFailure { err ->
                    _aiChatState.value = AiChatState.Error(err.localizedMessage ?: "DevAI request failed.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "DevAI error", e)
                _aiChatState.value = AiChatState.Error(e.localizedMessage ?: "Unexpected AI error.")
            }
        }
    }

    fun regenerateLastAiReply(onCloudSyncSession: ((AiSessionEntity) -> Unit)? = null) {
        val msgs = _activeAiMessages.value
        val lastUser = msgs.lastOrNull { it.role == "user" } ?: return
        val lastModel = msgs.lastOrNull { it.role == "model" }
        viewModelScope.launch {
            if (lastModel != null && lastModel.timestamp >= lastUser.timestamp) {
                db.aiChatDao().deleteMessageById(lastModel.id)
            }
            db.aiChatDao().deleteMessageById(lastUser.id)
            sendAiMessage(lastUser.content, onCloudSyncSession)
        }
    }

    // --- GitHub Integration ---
    fun connectGitHubWithPat(token: String) {
        viewModelScope.launch {
            val clean = token.trim()
            if (clean.isEmpty()) {
                _gitHubState.value = _gitHubState.value.copy(error = "Enter a valid GitHub Personal Access Token.")
                return@launch
            }
            keyStore.putSecret(SecureKeyStore.KEY_GITHUB_TOKEN, clean)
            loadGitHubWithToken(clean)
        }
    }

    fun startGitHubDeviceFlow(clientId: String) {
        val cleanId = clientId.trim()
        if (cleanId.isEmpty()) {
            _gitHubState.value = _gitHubState.value.copy(error = "Enter your GitHub OAuth App Client ID first.")
            return
        }
        keyStore.putSecret(SecureKeyStore.KEY_GITHUB_CLIENT_ID, cleanId)
        deviceFlowJob?.cancel()
        deviceFlowJob = viewModelScope.launch {
            _gitHubState.value = _gitHubState.value.copy(isLoading = true, error = null)
            val startRes = gitHubClient.startDeviceFlow(cleanId)
            startRes.onFailure { err ->
                _gitHubState.value = _gitHubState.value.copy(isLoading = false, error = err.localizedMessage)
                return@launch
            }.onSuccess { codeResp ->
                _gitHubState.value = _gitHubState.value.copy(isLoading = false, deviceFlowPrompt = codeResp)
                repeat(24) {
                    delay((codeResp.intervalSeconds.coerceAtLeast(5)) * 1000L)
                    val poll = gitHubClient.pollDeviceAccessToken(cleanId, codeResp.deviceCode)
                    poll.onSuccess { token ->
                        if (!token.isNullOrBlank()) {
                            keyStore.putSecret(SecureKeyStore.KEY_GITHUB_TOKEN, token)
                            _gitHubState.value = _gitHubState.value.copy(deviceFlowPrompt = null)
                            loadGitHubWithToken(token)
                            return@launch
                        }
                    }.onFailure { err ->
                        _gitHubState.value = _gitHubState.value.copy(deviceFlowPrompt = null, error = err.localizedMessage)
                        return@launch
                    }
                }
                _gitHubState.value = _gitHubState.value.copy(deviceFlowPrompt = null, error = "OAuth Device Flow timed out. Try again.")
            }
        }
    }

    fun browsePublicGitHubUser(username: String) {
        val clean = username.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _gitHubState.value = _gitHubState.value.copy(isLoading = true, error = null)
            val userRes = gitHubClient.fetchPublicUser(clean)
            val reposRes = gitHubClient.fetchUserRepos(token = null, username = clean)
            userRes.onSuccess { u ->
                _gitHubState.value = _gitHubState.value.copy(
                    isConnected = false,
                    isLoading = false,
                    user = u,
                    repos = reposRes.getOrDefault(emptyList()),
                    error = reposRes.exceptionOrNull()?.localizedMessage
                )
            }.onFailure { err ->
                _gitHubState.value = _gitHubState.value.copy(isLoading = false, error = err.localizedMessage)
            }
        }
    }

    private suspend fun loadGitHubWithToken(token: String) {
        _gitHubState.value = _gitHubState.value.copy(isLoading = true, error = null)
        val userRes = gitHubClient.fetchAuthenticatedUser(token)
        val reposRes = gitHubClient.fetchUserRepos(token)
        userRes.onSuccess { u ->
            _gitHubState.value = _gitHubState.value.copy(
                isConnected = true,
                isLoading = false,
                user = u,
                repos = reposRes.getOrDefault(emptyList()),
                error = reposRes.exceptionOrNull()?.localizedMessage
            )
        }.onFailure { err ->
            _gitHubState.value = _gitHubState.value.copy(isConnected = false, isLoading = false, error = err.localizedMessage)
        }
    }

    fun searchGitHubRepos(query: String) {
        viewModelScope.launch {
            _gitHubState.value = _gitHubState.value.copy(isLoading = true, error = null)
            val token = keyStore.getSecret(SecureKeyStore.KEY_GITHUB_TOKEN)
            val res = gitHubClient.searchRepositories(query, token)
            res.onSuccess { list ->
                _gitHubState.value = _gitHubState.value.copy(isLoading = false, searchResults = list)
            }.onFailure { err ->
                _gitHubState.value = _gitHubState.value.copy(isLoading = false, error = err.localizedMessage)
            }
        }
    }

    fun openGitHubRepo(repo: GitHubRepo) {
        viewModelScope.launch {
            _gitHubState.value = _gitHubState.value.copy(
                isLoading = true,
                selectedRepo = repo,
                currentPath = "",
                previewFilePath = null,
                previewFileContent = null,
                error = null
            )
            val token = keyStore.getSecret(SecureKeyStore.KEY_GITHUB_TOKEN)
            val contents = gitHubClient.fetchRepoContents(repo.fullName, "", token)
            val readme = gitHubClient.fetchReadme(repo.fullName, token)
            val branches = gitHubClient.fetchBranches(repo.fullName, token)
            val commits = gitHubClient.fetchCommits(repo.fullName, token)
            val issues = gitHubClient.fetchIssues(repo.fullName, token)
            val langs = gitHubClient.fetchLanguages(repo.fullName, token)
            _gitHubState.value = _gitHubState.value.copy(
                isLoading = false,
                repoContents = contents.getOrDefault(emptyList()),
                readmeContent = readme.getOrNull(),
                branches = branches.getOrDefault(emptyList()),
                commits = commits.getOrDefault(emptyList()),
                issuesAndPrs = issues.getOrDefault(emptyList()),
                languages = langs.getOrDefault(emptyMap()),
                error = contents.exceptionOrNull()?.localizedMessage
            )
        }
    }

    fun closeSelectedRepo() {
        _gitHubState.value = _gitHubState.value.copy(
            selectedRepo = null,
            previewFilePath = null,
            previewFileContent = null
        )
    }

    fun navigateRepoPath(path: String) {
        val repo = _gitHubState.value.selectedRepo ?: return
        viewModelScope.launch {
            _gitHubState.value = _gitHubState.value.copy(isLoading = true, previewFilePath = null, previewFileContent = null)
            val token = keyStore.getSecret(SecureKeyStore.KEY_GITHUB_TOKEN)
            val res = gitHubClient.fetchRepoContents(repo.fullName, path, token)
            _gitHubState.value = _gitHubState.value.copy(
                isLoading = false,
                currentPath = path,
                repoContents = res.getOrDefault(emptyList()),
                error = res.exceptionOrNull()?.localizedMessage
            )
        }
    }

    fun openRepoFile(path: String) {
        val repo = _gitHubState.value.selectedRepo ?: return
        viewModelScope.launch {
            _gitHubState.value = _gitHubState.value.copy(isLoading = true)
            val token = keyStore.getSecret(SecureKeyStore.KEY_GITHUB_TOKEN)
            val res = gitHubClient.fetchFileText(repo.fullName, path, token)
            res.onSuccess { text ->
                _gitHubState.value = _gitHubState.value.copy(
                    isLoading = false,
                    previewFilePath = path,
                    previewFileContent = text
                )
            }.onFailure { err ->
                _gitHubState.value = _gitHubState.value.copy(isLoading = false, error = err.localizedMessage)
            }
        }
    }

    fun toggleFavoriteRepo(repo: GitHubRepo) {
        viewModelScope.launch {
            val isSaved = favoriteRepos.value.any { it.fullName == repo.fullName }
            if (isSaved) {
                db.favoriteRepoDao().deleteByName(repo.fullName)
            } else {
                db.favoriteRepoDao().upsert(
                    FavoriteRepoEntity(
                        fullName = repo.fullName,
                        description = repo.description,
                        language = repo.language,
                        stars = repo.stars,
                        htmlUrl = repo.htmlUrl
                    )
                )
            }
        }
    }

    fun disconnectGitHub() {
        deviceFlowJob?.cancel()
        keyStore.removeSecret(SecureKeyStore.KEY_GITHUB_TOKEN)
        _gitHubState.value = GitHubUiState()
    }

    // --- Notifications & Data Export / Clear ---
    fun markAllNotificationsRead() = viewModelScope.launch { db.notificationDao().markAllRead() }
    fun clearNotifications() = viewModelScope.launch { db.notificationDao().clearAll() }

    fun exportAllDataJson(): String {
        return JSONObject().apply {
            put("app", "DevPocket")
            put("snippetsCount", snippets.value.size)
            put("projectsCount", projects.value.size)
            put("filesCount", codeFiles.value.size)
            put("snippets", JSONArray(exportSnippetsJson()))
            put("projects", JSONArray().apply {
                projects.value.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("description", p.description)
                        put("language", p.language)
                        put("category", p.category)
                        put("status", p.status)
                    })
                }
            })
        }.toString(2)
    }

    fun clearLocalCache(context: Context) {
        viewModelScope.launch {
            try {
                context.cacheDir.deleteRecursively()
                db.apiToolsDao().clearHistory()
            } catch (_: Exception) {
            }
        }
    }
}
