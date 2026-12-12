package com.example.features.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.prefs.AppPreferencesState
import com.example.data.local.CodeFileEntity
import com.example.data.local.LearningProgressEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SnippetEntity
import com.example.domain.LearningCatalog
import com.example.ui.components.StatusPill
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.GitHubUiState
import java.time.LocalDate

@Composable
fun HomeScreen(
    displayName: String,
    photoUrl: String?,
    isSignedIn: Boolean,
    prefs: AppPreferencesState,
    recentFiles: List<CodeFileEntity>,
    projects: List<ProjectEntity>,
    snippets: List<SnippetEntity>,
    learningProgress: List<LearningProgressEntity>,
    gitHubState: GitHubUiState,
    onOpenSearch: () -> Unit,
    onOpenTool: (String) -> Unit,
    onOpenFileInEditor: (CodeFileEntity) -> Unit,
    onOpenProjects: () -> Unit,
    onOpenSnippets: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenDevAi: () -> Unit,
    onOpenLearning: () -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onToggleWidget: (String, Boolean) -> Unit,
    onCompleteDailyChallenge: (String) -> Unit
) {
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var showChallengeDialog by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val today = remember { LocalDate.now().toString() }
    val challenge = remember {
        val idx = LocalDate.now().dayOfYear % LearningCatalog.dailyChallenges.size
        LearningCatalog.dailyChallenges[idx]
    }
    val challengeSolvedToday = prefs.completedDailyChallengeDate == today

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Welcome Card + User Profile
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.35f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { onOpenProfile() }
                            ) {
                                if (!photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = photoUrl,
                                        contentDescription = "User profile picture",
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_default_avatar),
                                        contentDescription = "Developer avatar",
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Welcome back, $displayName",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(
                                            text = if (isSignedIn) "Cloud Synced" else "Local Offline",
                                            color = if (isSignedIn) SuccessGreen else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { showCustomizeDialog = true },
                                modifier = Modifier.testTag("customize_dashboard_button")
                            ) {
                                Icon(
                                    Icons.Default.Tune,
                                    contentDescription = "Customize dashboard",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        // Search Bar shortcut
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                                .clickable { onOpenSearch() }
                                .testTag("home_search_bar"),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Search tools, files, snippets, projects, courses...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // DevAI Shortcut Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable { onOpenDevAi() }
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), MaterialTheme.shapes.large)
                    .testTag("home_devai_shortcut"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = "DevAI Assistant",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ask DevAI Assistant", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Explain code, debug errors, write SQL & regex, convert languages",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Quick Tools
        if (prefs.showQuickToolsWidget) {
            item {
                SectionHeader("Quick Tools")
                Spacer(Modifier.height(8.dp))
                val quickTools = listOf(
                    Triple("json_formatter", "JSON Format", Icons.Default.DataObject),
                    Triple("api_tester", "API Tester", Icons.Default.Api),
                    Triple("regex_tester", "Regex", Icons.Default.Code),
                    Triple("jwt_decoder", "JWT Decode", Icons.Default.MenuBook),
                    Triple("qr_generator", "QR Code", Icons.Default.QrCode2)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(quickTools) { (id, label, icon) ->
                        QuickActionTile(label = label, icon = icon) { onOpenTool(id) }
                    }
                }
            }
        }

        // Daily Coding Challenge
        if (prefs.showDailyChallengeWidget) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Daily Coding Challenge", style = MaterialTheme.typography.titleMedium)
                            StatusPill(
                                text = if (challengeSolvedToday) "Completed" else challenge.language,
                                color = if (challengeSolvedToday) SuccessGreen else MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(challenge.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                        Text(challenge.prompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { showChallengeDialog = true }) {
                                Text(if (challengeSolvedToday) "Review Solution" else "Solve Challenge")
                            }
                        }
                    }
                }
            }
        }

        // Workspace Quick Links (Projects, Snippets, GitHub)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (prefs.showProjectsWidget) {
                    StatShortcutCard(
                        title = "Projects",
                        countText = "${projects.size} saved",
                        icon = Icons.Default.Folder,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenProjects
                    )
                }
                if (prefs.showSnippetsWidget) {
                    StatShortcutCard(
                        title = "Snippets",
                        countText = "${snippets.size} saved",
                        icon = Icons.Default.Bookmark,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSnippets
                    )
                }
                if (prefs.showGitHubWidget) {
                    StatShortcutCard(
                        title = "GitHub",
                        countText = gitHubState.user?.login ?: "Connect",
                        icon = Icons.Default.Hub,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenGitHub
                    )
                }
            }
        }

        // Recently Opened Files (real Room data)
        if (prefs.showRecentFilesWidget) {
            item {
                SectionHeader("Recently Opened Files")
                Spacer(Modifier.height(8.dp))
                if (recentFiles.isEmpty()) {
                    EmptyHintCard("No files opened yet. Create a file in the Code tab.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentFiles.take(3).forEach { file ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenFileInEditor(file) }
                                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(file.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${file.language} • ${file.content.lines().size} lines",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Learning Progress (real Room progress)
        if (prefs.showLearningWidget) {
            item {
                val totalLessons = LearningCatalog.courses.sumOf { it.lessons.size }
                val completedCount = learningProgress.sumOf { p ->
                    p.completedLessonsCsv.split(",").count { it.isNotBlank() }
                }
                val fraction = if (totalLessons == 0) 0f else (completedCount.toFloat() / totalLessons).coerceIn(0f, 1f)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenLearning() }
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("Learning Progress", style = MaterialTheme.typography.titleMedium)
                            }
                            Text("$completedCount / $totalLessons lessons", style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.height(10.dp))
                        TextButton(onClick = { onOpenCourse(prefs.lastCourseId) }) {
                            Text("Continue ${LearningCatalog.courses.firstOrNull { it.id == prefs.lastCourseId }?.title ?: "Kotlin"} Course")
                        }
                    }
                }
            }
        }

        // Useful Developer Resources
        if (prefs.showResourcesWidget) {
            item {
                SectionHeader("Developer Resources")
                Spacer(Modifier.height(8.dp))
                val resources = listOf(
                    "MDN Web Docs" to "https://developer.mozilla.org",
                    "Kotlin Documentation" to "https://kotlinlang.org/docs/home.html",
                    "GitHub REST API Docs" to "https://docs.github.com/rest",
                    "Python Standard Library" to "https://docs.python.org/3/library/"
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    resources.forEach { (title, url) ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { uriHandler.openUri(url) }
                                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.titleSmall)
                                    Text(url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomizeDialog) {
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text("Customize Home Dashboard") },
            text = {
                Column {
                    val items = listOf(
                        "quick_tools" to ("Quick Tools" to prefs.showQuickToolsWidget),
                        "challenge" to ("Daily Coding Challenge" to prefs.showDailyChallengeWidget),
                        "projects" to ("Projects Shortcut" to prefs.showProjectsWidget),
                        "snippets" to ("Snippets Shortcut" to prefs.showSnippetsWidget),
                        "github" to ("GitHub Overview" to prefs.showGitHubWidget),
                        "recent_files" to ("Recently Opened Files" to prefs.showRecentFilesWidget),
                        "learning" to ("Learning Progress" to prefs.showLearningWidget),
                        "resources" to ("Developer Resources" to prefs.showResourcesWidget)
                    )
                    items.forEach { (key, pair) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleWidget(key, !pair.second) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = pair.second, onCheckedChange = { onToggleWidget(key, it) })
                            Text(pair.first, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomizeDialog = false }) { Text("Done") }
            }
        )
    }

    if (showChallengeDialog) {
        var answer by remember { mutableStateOf(challenge.starterCode) }
        var feedback by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showChallengeDialog = false },
            title = { Text(challenge.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(challenge.prompt, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it },
                        label = { Text("${challenge.language} Solution") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Hint: ${challenge.hint}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (feedback != null) {
                        Text(feedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (answer.contains(challenge.expectedSubstring, ignoreCase = true) && answer.length > 20) {
                        onCompleteDailyChallenge(today)
                        feedback = "Great job! Daily challenge marked complete."
                    } else {
                        feedback = "Keep going! Check the hint and complete the function."
                    }
                }) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Verify")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChallengeDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(106.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() }
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StatShortcutCard(
    title: String,
    countText: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable { onClick() }
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(countText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun EmptyHintCard(text: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
        )
    }
}
