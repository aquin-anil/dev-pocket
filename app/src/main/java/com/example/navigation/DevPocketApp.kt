package com.example.navigation

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.security.SecureKeyStore
import com.example.data.remote.FirestoreSyncRepository
import com.example.domain.LearningCatalog
import com.example.features.ai.DevAiScreen
import com.example.features.editor.CodeEditorScreen
import com.example.features.github.GitHubScreen
import com.example.features.home.HomeScreen
import com.example.features.learning.CourseDetailScreen
import com.example.features.learning.LearningCenterScreen
import com.example.features.profile.ProfileSettingsScreen
import com.example.features.projects.ProjectsScreen
import com.example.features.snippets.SnippetsScreen
import com.example.features.tools.ToolDetailScreen
import com.example.features.tools.ToolsHubScreen
import com.example.features.tools.ToolsRegistry
import com.example.ui.components.AuthScreen
import com.example.ui.components.OfflineBanner
import com.example.ui.components.signOutUser
import com.example.viewmodel.CloudSyncViewModel
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val TOOLS = "tools"
    const val CODE = "code"
    const val LEARN = "learn"
    const val PROFILE = "profile"
    const val TOOL_DETAIL = "tool_detail/{toolId}"
    const val COURSE_DETAIL = "course_detail/{courseId}"
    const val GITHUB = "github"
    const val SNIPPETS = "snippets"
    const val PROJECTS = "projects"
    const val DEV_AI = "dev_ai"

    fun toolDetail(id: String) = "tool_detail/$id"
    fun courseDetail(id: String) = "course_detail/$id"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevPocketApp(mainViewModel: MainViewModel) {
    val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null && !prefs.offlineModeChosen) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onContinueOffline = { mainViewModel.setOfflineModeChosen(true) }
        )
        return
    }

    val userKey = currentUser?.uid ?: "offline"
    val appContext = LocalContext.current.applicationContext
    key(userKey) {
        val cloudVm: CloudSyncViewModel? = if (currentUser != null) {
            val uid = currentUser!!.uid
            viewModel(
                key = "cloud_$uid",
                factory = viewModelFactory {
                    initializer {
                        CloudSyncViewModel(
                            syncRepo = FirestoreSyncRepository(appContext),
                            db = mainViewModel.db,
                            currentUserId = uid
                        )
                    }
                }
            )
        } else {
            null
        }

        // Trigger initial cloud profile sync when signed in
        LaunchedEffect(currentUser?.uid) {
            val u = currentUser ?: return@LaunchedEffect
            cloudVm?.ensureProfileSynced(
                displayName = prefs.customDisplayName.ifBlank { u.displayName ?: "Developer" },
                username = prefs.customUsername.ifBlank { u.email?.substringBefore("@") ?: "devpocket" },
                email = u.email,
                photoUrl = u.photoUrl?.toString(),
                developerLevel = prefs.developerLevel,
                favoriteLanguages = prefs.favoriteLanguages.split(",").map { it.trim() }.filter { it.isNotBlank() },
                subscriptionTier = prefs.subscriptionTier.name
            )
        }

        DevPocketShell(
            mainViewModel = mainViewModel,
            cloudSyncViewModel = cloudVm,
            currentUser = currentUser
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DevPocketShell(
    mainViewModel: MainViewModel,
    cloudSyncViewModel: CloudSyncViewModel?,
    currentUser: FirebaseUser?
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
    val isOnline by mainViewModel.isOnline.collectAsStateWithLifecycle()
    val codeFiles by mainViewModel.codeFiles.collectAsStateWithLifecycle()
    val activeFileId by mainViewModel.activeFileId.collectAsStateWithLifecycle()
    val snippets by mainViewModel.snippets.collectAsStateWithLifecycle()
    val projects by mainViewModel.projects.collectAsStateWithLifecycle()
    val learningProgress by mainViewModel.learningProgress.collectAsStateWithLifecycle()
    val apiCollections by mainViewModel.apiCollections.collectAsStateWithLifecycle()
    val apiHistory by mainViewModel.apiHistory.collectAsStateWithLifecycle()
    val envVars by mainViewModel.envVars.collectAsStateWithLifecycle()
    val aiSessions by mainViewModel.aiSessions.collectAsStateWithLifecycle()
    val activeAiMessages by mainViewModel.activeAiMessages.collectAsStateWithLifecycle()
    val aiChatState by mainViewModel.aiChatState.collectAsStateWithLifecycle()
    val gitHubState by mainViewModel.gitHubState.collectAsStateWithLifecycle()
    val favoriteRepos by mainViewModel.favoriteRepos.collectAsStateWithLifecycle()
    val notifications by mainViewModel.notifications.collectAsStateWithLifecycle()
    val isRunningCode by mainViewModel.isRunningCode.collectAsStateWithLifecycle()
    val editorRunOutput by mainViewModel.editorRunOutput.collectAsStateWithLifecycle()
    val editorRunError by mainViewModel.editorRunError.collectAsStateWithLifecycle()

    val syncMsgState = cloudSyncViewModel?.syncMessage?.collectAsStateWithLifecycle()
    val syncMessage = syncMsgState?.value

    // Observe cloud states so snapshots merge into Room automatically
    if (cloudSyncViewModel != null) {
        cloudSyncViewModel.profileState.collectAsStateWithLifecycle()
        cloudSyncViewModel.cloudProjectsState.collectAsStateWithLifecycle()
        cloudSyncViewModel.cloudSnippetsState.collectAsStateWithLifecycle()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val displayName = prefs.customDisplayName.ifBlank { currentUser?.displayName ?: "Developer" }
    val username = prefs.customUsername.ifBlank { currentUser?.email?.substringBefore("@") ?: "local_dev" }
    val photoUrl = currentUser?.photoUrl?.toString()
    val unreadNotifs = notifications.count { !it.isRead }

    var showGlobalSearch by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    val tabs = remember {
        listOf(
            BottomTab(Routes.HOME, "Home", Icons.Default.Home),
            BottomTab(Routes.TOOLS, "Tools", Icons.Default.Build),
            BottomTab(Routes.CODE, "Code", Icons.Default.Code),
            BottomTab(Routes.LEARN, "Learn", Icons.Default.School),
            BottomTab(Routes.PROFILE, "Profile", Icons.Default.Person)
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openCodeSnippetInEditor(language: String, code: String, name: String) {
        mainViewModel.createNewFile(name = name, language = language, content = code)
        navigateToTab(Routes.CODE)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when {
                                currentRoute == Routes.TOOLS -> "Developer Tools"
                                currentRoute == Routes.CODE -> "Code Editor"
                                currentRoute == Routes.LEARN -> "Learning Center"
                                currentRoute == Routes.PROFILE -> "Profile & Settings"
                                else -> "DevPocket"
                            }
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { showGlobalSearch = true },
                            modifier = Modifier.testTag("top_search_button")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Global Search")
                        }
                        IconButton(
                            onClick = { showNotificationsDialog = true },
                            modifier = Modifier.testTag("top_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotifs > 0) {
                                        Badge { Text(unreadNotifs.toString()) }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    OfflineBanner(isOnline = isOnline)

                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                displayName = displayName,
                                photoUrl = photoUrl,
                                isSignedIn = currentUser != null,
                                prefs = prefs,
                                recentFiles = codeFiles,
                                projects = projects,
                                snippets = snippets,
                                learningProgress = learningProgress,
                                gitHubState = gitHubState,
                                onOpenSearch = { showGlobalSearch = true },
                                onOpenTool = { toolId -> navController.navigate(Routes.toolDetail(toolId)) },
                                onOpenFileInEditor = { f ->
                                    mainViewModel.selectFile(f.id)
                                    navigateToTab(Routes.CODE)
                                },
                                onOpenProjects = { navController.navigate(Routes.PROJECTS) },
                                onOpenSnippets = { navController.navigate(Routes.SNIPPETS) },
                                onOpenGitHub = { navController.navigate(Routes.GITHUB) },
                                onOpenDevAi = { navController.navigate(Routes.DEV_AI) },
                                onOpenLearning = { navigateToTab(Routes.LEARN) },
                                onOpenCourse = { courseId -> navController.navigate(Routes.courseDetail(courseId)) },
                                onOpenProfile = { navigateToTab(Routes.PROFILE) },
                                onToggleWidget = mainViewModel::toggleDashboardWidget,
                                onCompleteDailyChallenge = mainViewModel::markDailyChallengeDone
                            )
                        }

                        composable(Routes.TOOLS) {
                            ToolsHubScreen(
                                onOpenTool = { toolId -> navController.navigate(Routes.toolDetail(toolId)) }
                            )
                        }

                        composable(Routes.TOOL_DETAIL) { entry ->
                            val toolId = entry.arguments?.getString("toolId").orEmpty()
                            ToolDetailScreen(
                                toolId = toolId,
                                viewModel = mainViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenTool = { nextId -> navController.navigate(Routes.toolDetail(nextId)) }
                            )
                        }

                        composable(Routes.CODE) {
                            CodeEditorScreen(
                                files = codeFiles,
                                activeFileId = activeFileId,
                                snippets = snippets,
                                prefs = prefs,
                                isRunning = isRunningCode,
                                runOutput = editorRunOutput,
                                runError = editorRunError,
                                isRunnableLanguage = mainViewModel.codeExecutionService::isRunnableLanguage,
                                onSelectFile = mainViewModel::selectFile,
                                onCloseTab = mainViewModel::closeFileTab,
                                onCreateFile = { name, lang, content -> mainViewModel.createNewFile(name, lang, content) },
                                onUpdateContent = mainViewModel::updateFileContent,
                                onUpdateMeta = mainViewModel::updateFileMeta,
                                onDeleteFile = mainViewModel::deleteFile,
                                onRunCode = mainViewModel::runCodeInEditor,
                                onClearRunOutput = mainViewModel::clearRunOutput,
                                onChangeFontSize = mainViewModel::setEditorFontSize,
                                onChangeEditorTheme = mainViewModel::setEditorTheme
                            )
                        }

                        composable(Routes.LEARN) {
                            LearningCenterScreen(
                                prefs = prefs,
                                progressList = learningProgress,
                                onOpenCourse = { courseId -> navController.navigate(Routes.courseDetail(courseId)) }
                            )
                        }

                        composable(Routes.COURSE_DETAIL) { entry ->
                            val courseId = entry.arguments?.getString("courseId") ?: "kotlin"
                            val progress = learningProgress.firstOrNull { it.courseId == courseId }
                            CourseDetailScreen(
                                courseId = courseId,
                                progress = progress,
                                onMarkLessonComplete = { cId, lId ->
                                    mainViewModel.markLessonComplete(cId, lId) {
                                        cloudSyncViewModel?.syncLearningProgress(it)
                                    }
                                },
                                onToggleBookmark = { cId, lId ->
                                    mainViewModel.toggleLessonBookmark(cId, lId) {
                                        cloudSyncViewModel?.syncLearningProgress(it)
                                    }
                                },
                                onSaveQuizScore = { cId, pct ->
                                    mainViewModel.saveQuizScore(cId, pct) {
                                        cloudSyncViewModel?.syncLearningProgress(it)
                                    }
                                },
                                onOpenCodeInEditor = ::openCodeSnippetInEditor,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.PROFILE) {
                            ProfileSettingsScreen(
                                isSignedIn = currentUser != null,
                                displayName = displayName,
                                username = username,
                                email = currentUser?.email,
                                photoUrl = photoUrl,
                                prefs = prefs,
                                keyStore = mainViewModel.keyStore,
                                syncMessage = syncMessage,
                                onAuthSuccess = {},
                                onSignedOut = { mainViewModel.setOfflineModeChosen(true) },
                                onSyncNow = { cloudSyncViewModel?.syncAllLocalToCloud() },
                                onClearSyncMessage = { cloudSyncViewModel?.clearSyncMessage() },
                                onUpdateProfile = { name, uname, lvl, langs ->
                                    mainViewModel.updateLocalProfile(name, uname, lvl, langs)
                                    currentUser?.let { u ->
                                        cloudSyncViewModel?.ensureProfileSynced(
                                            displayName = name.ifBlank { u.displayName ?: "Developer" },
                                            username = uname.ifBlank { "devpocket" },
                                            email = u.email,
                                            photoUrl = u.photoUrl?.toString(),
                                            developerLevel = lvl,
                                            favoriteLanguages = langs.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                            subscriptionTier = prefs.subscriptionTier.name
                                        )
                                    }
                                },
                                onChangeThemeMode = mainViewModel::setThemeMode,
                                onChangeAccent = mainViewModel::setAccentColor,
                                onChangeFontSize = mainViewModel::setEditorFontSize,
                                onChangeEditorTheme = mainViewModel::setEditorTheme,
                                onToggleAutoSave = mainViewModel::setAutoSaveEditor,
                                onChangeSandboxEndpoint = mainViewModel::setSandboxEndpoint,
                                onChangeAiProvider = mainViewModel::setAiProvider,
                                onChangeOpenRouterModel = mainViewModel::setOpenRouterModel,
                                onUpdateNotificationPref = mainViewModel::updateNotificationPref,
                                onOpenGitHub = { navController.navigate(Routes.GITHUB) },
                                onOpenSnippets = { navController.navigate(Routes.SNIPPETS) },
                                onOpenProjects = { navController.navigate(Routes.PROJECTS) },
                                onOpenDevAi = { navController.navigate(Routes.DEV_AI) },
                                onExportAllDataJson = mainViewModel::exportAllDataJson,
                                onClearCache = mainViewModel::clearLocalCache,
                                onDeleteAccount = {
                                    cloudSyncViewModel?.deleteCloudAccountData {
                                        scope.launch {
                                            try {
                                                Firebase.auth.currentUser?.delete()
                                            } catch (_: Exception) {
                                            }
                                            signOutUser(credentialManager, scope) {
                                                Toast.makeText(context, "Cloud account data removed", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            )
                        }

                        composable(Routes.GITHUB) {
                            GitHubScreen(
                                state = gitHubState,
                                favoriteRepos = favoriteRepos,
                                initialClientId = mainViewModel.keyStore.getSecret(SecureKeyStore.KEY_GITHUB_CLIENT_ID).orEmpty(),
                                onConnectPat = mainViewModel::connectGitHubWithPat,
                                onStartDeviceFlow = mainViewModel::startGitHubDeviceFlow,
                                onBrowsePublicUser = mainViewModel::browsePublicGitHubUser,
                                onSearchRepos = mainViewModel::searchGitHubRepos,
                                onOpenRepo = mainViewModel::openGitHubRepo,
                                onCloseRepo = mainViewModel::closeSelectedRepo,
                                onNavigatePath = mainViewModel::navigateRepoPath,
                                onOpenFile = mainViewModel::openRepoFile,
                                onToggleFavorite = mainViewModel::toggleFavoriteRepo,
                                onDisconnect = mainViewModel::disconnectGitHub,
                                onOpenCodeInEditor = ::openCodeSnippetInEditor,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.SNIPPETS) {
                            SnippetsScreen(
                                snippets = snippets,
                                onSaveSnippet = { s ->
                                    mainViewModel.saveSnippet(s) { cloudSyncViewModel?.syncSnippet(it) }
                                },
                                onDeleteSnippet = { id ->
                                    mainViewModel.deleteSnippet(id) { cloudSyncViewModel?.deleteSnippet(it) }
                                },
                                onExportJson = mainViewModel::exportSnippetsJson,
                                onImportJson = { raw ->
                                    mainViewModel.importSnippetsJson(raw) { cloudSyncViewModel?.syncSnippet(it) }
                                },
                                onOpenInEditor = ::openCodeSnippetInEditor,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.PROJECTS) {
                            ProjectsScreen(
                                projects = projects,
                                codeFiles = codeFiles,
                                onSaveProject = { p ->
                                    mainViewModel.saveProject(p) { cloudSyncViewModel?.syncProject(it) }
                                },
                                onDeleteProject = { id ->
                                    mainViewModel.deleteProject(id) { cloudSyncViewModel?.deleteProject(it) }
                                },
                                onCreateProjectFile = { projectId, name, lang ->
                                    mainViewModel.createNewFile(name = name, language = lang, content = "", projectId = projectId)
                                    navigateToTab(Routes.CODE)
                                },
                                onOpenFileInEditor = { f ->
                                    mainViewModel.selectFile(f.id)
                                    navigateToTab(Routes.CODE)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.DEV_AI) {
                            DevAiScreen(
                                prefs = prefs,
                                sessions = aiSessions,
                                messages = activeAiMessages,
                                chatState = aiChatState,
                                onSendMessage = { prompt ->
                                    mainViewModel.sendAiMessage(prompt) { cloudSyncViewModel?.syncAiSession(it) }
                                },
                                onRegenerate = {
                                    mainViewModel.regenerateLastAiReply { cloudSyncViewModel?.syncAiSession(it) }
                                },
                                onNewChat = mainViewModel::startNewAiChat,
                                onSelectSession = mainViewModel::selectAiSession,
                                onDeleteSession = mainViewModel::deleteAiSession,
                                onSelectGeminiModel = mainViewModel::setGeminiModel,
                                onOpenCodeInEditor = ::openCodeSnippetInEditor,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    // Global Search Modal
    if (showGlobalSearch) {
        var query by remember { mutableStateOf("") }
        val matchedTools = remember(query) {
            ToolsRegistry.allTools.filter {
                query.isBlank() || it.name.contains(query, true) || it.description.contains(query, true)
            }.take(8)
        }
        val matchedFiles = remember(query, codeFiles) {
            if (query.isBlank()) emptyList() else codeFiles.filter { it.name.contains(query, true) }.take(4)
        }
        val matchedSnippets = remember(query, snippets) {
            if (query.isBlank()) emptyList() else snippets.filter { it.title.contains(query, true) }.take(4)
        }
        val matchedCourses = remember(query) {
            if (query.isBlank()) emptyList() else LearningCatalog.courses.filter { it.title.contains(query, true) }.take(4)
        }

        AlertDialog(
            onDismissRequest = { showGlobalSearch = false },
            title = { Text("Search DevPocket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Search tools, files, snippets, courses...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(matchedTools, key = { "t_${it.id}" }) { t ->
                            SearchRow(t.name, "Tool • ${t.category.label}") {
                                showGlobalSearch = false
                                navController.navigate(Routes.toolDetail(t.id))
                            }
                        }
                        items(matchedFiles, key = { "f_${it.id}" }) { f ->
                            SearchRow(f.name, "File • ${f.language}") {
                                showGlobalSearch = false
                                mainViewModel.selectFile(f.id)
                                navigateToTab(Routes.CODE)
                            }
                        }
                        items(matchedSnippets, key = { "s_${it.id}" }) { s ->
                            SearchRow(s.title, "Snippet • ${s.language}") {
                                showGlobalSearch = false
                                navController.navigate(Routes.SNIPPETS)
                            }
                        }
                        items(matchedCourses, key = { "c_${it.id}" }) { c ->
                            SearchRow(c.title, "Course • ${c.difficulty}") {
                                showGlobalSearch = false
                                navController.navigate(Routes.courseDetail(c.id))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGlobalSearch = false }) { Text("Close") }
            }
        )
    }

    // Notifications Center Dialog
    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = { Text("Notifications") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (notifications.isEmpty()) {
                        Text("No notifications right now.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(notifications, key = { it.id }) { n ->
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                                        Text(n.message, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    mainViewModel.markAllNotificationsRead()
                    showNotificationsDialog = false
                }) { Text("Mark Read") }
            },
            dismissButton = {
                TextButton(onClick = { mainViewModel.clearNotifications() }) { Text("Clear All") }
            }
        )
    }
}

@Composable
private fun SearchRow(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
