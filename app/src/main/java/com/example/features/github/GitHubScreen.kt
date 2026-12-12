package com.example.features.github

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.FavoriteRepoEntity
import com.example.data.remote.GitHubRepo
import com.example.ui.components.MarkdownTextView
import com.example.ui.components.StatusPill
import com.example.ui.components.SyntaxHighlightedCodeCard
import com.example.ui.components.normalizeLanguageLabel
import com.example.viewmodel.GitHubUiState

@Composable
fun GitHubScreen(
    state: GitHubUiState,
    favoriteRepos: List<FavoriteRepoEntity>,
    initialClientId: String,
    onConnectPat: (String) -> Unit,
    onStartDeviceFlow: (String) -> Unit,
    onBrowsePublicUser: (String) -> Unit,
    onSearchRepos: (String) -> Unit,
    onOpenRepo: (GitHubRepo) -> Unit,
    onCloseRepo: () -> Unit,
    onNavigatePath: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    onToggleFavorite: (GitHubRepo) -> Unit,
    onDisconnect: () -> Unit,
    onOpenCodeInEditor: (language: String, code: String, name: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        if (state.selectedRepo != null) onCloseRepo() else onBack()
    }

    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    if (state.selectedRepo != null) {
        GitHubRepoDetailView(
            state = state,
            isFavorite = favoriteRepos.any { it.fullName == state.selectedRepo.fullName },
            onBack = onCloseRepo,
            onNavigatePath = onNavigatePath,
            onOpenFile = onOpenFile,
            onToggleFavorite = { onToggleFavorite(state.selectedRepo) },
            onOpenInBrowser = { uriHandler.openUri(state.selectedRepo.htmlUrl) },
            onOpenCodeInEditor = onOpenCodeInEditor
        )
        return
    }

    var patInput by remember { mutableStateOf("") }
    var clientIdInput by remember { mutableStateOf(initialClientId) }
    var publicUserInput by remember { mutableStateOf("") }
    var searchInput by remember { mutableStateOf("") }
    var listTab by remember { mutableIntStateOf(0) } // 0=My/User Repos, 1=Search, 2=Favorites

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text("GitHub Workspace", style = MaterialTheme.typography.headlineSmall)
                }
                if (state.isConnected || state.user != null) {
                    IconButton(onClick = onDisconnect) {
                        Icon(Icons.Default.Logout, contentDescription = "Disconnect GitHub")
                    }
                }
            }
        }

        if (state.error != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.14f))) {
                    Text(
                        text = state.error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // OAuth Device Flow verification prompt
        if (state.deviceFlowPrompt != null) {
            val df = state.deviceFlowPrompt
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("GitHub OAuth Device Authorization", style = MaterialTheme.typography.titleMedium)
                        Text("Enter this code on GitHub:", style = MaterialTheme.typography.bodySmall)
                        Text(df.userCode, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                clipboard.setText(AnnotatedString(df.userCode))
                                Toast.makeText(context, "Code copied", Toast.LENGTH_SHORT).show()
                                uriHandler.openUri(df.verificationUri)
                            }) { Text("Copy Code & Open GitHub") }
                        }
                    }
                }
            }
        }

        if (state.user != null) {
            val u = state.user
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = u.avatarUrl,
                            contentDescription = "GitHub avatar",
                            modifier = Modifier.size(56.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.name, style = MaterialTheme.typography.titleMedium)
                            Text("@${u.login} • ${u.publicRepos} repos • ${u.followers} followers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (u.bio.isNotBlank()) {
                                Text(u.bio, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            }
                        }
                        IconButton(onClick = { uriHandler.openUri(u.htmlUrl) }) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = "Open GitHub profile")
                        }
                    }
                }
            }
        } else {
            // Connect or Browse Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Connect GitHub Account", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = patInput,
                            onValueChange = { patInput = it },
                            label = { Text("Personal Access Token (classic or fine-grained)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("github_pat_input")
                        )
                        Button(
                            onClick = { onConnectPat(patInput) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Connect with Token") }

                        OutlinedTextField(
                            value = clientIdInput,
                            onValueChange = { clientIdInput = it },
                            label = { Text("GitHub OAuth App Client ID (Device Flow)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { onStartDeviceFlow(clientIdInput) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Start OAuth Device Sign-In") }

                        OutlinedTextField(
                            value = publicUserInput,
                            onValueChange = { publicUserInput = it },
                            label = { Text("Or browse any public GitHub username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { onBrowsePublicUser(publicUserInput) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Load Public Profile") }
                    }
                }
            }
        }

        // Tabs & Search
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = listTab == 0, onClick = { listTab = 0 }, label = { Text("Repositories (${state.repos.size})") })
                FilterChip(selected = listTab == 1, onClick = { listTab = 1 }, label = { Text("Search") })
                FilterChip(selected = listTab == 2, onClick = { listTab = 2 }, label = { Text("Saved (${favoriteRepos.size})") })
            }
        }

        if (listTab == 1) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = searchInput,
                        onValueChange = { searchInput = it },
                        label = { Text("Search GitHub repositories") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSearchRepos(searchInput) }) { Text("Go") }
                }
            }
        }

        if (state.isLoading) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Loading from GitHub API...", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        when (listTab) {
            0 -> items(state.repos, key = { it.id }) { repo ->
                RepoSummaryCard(repo = repo, onClick = { onOpenRepo(repo) })
            }
            1 -> items(state.searchResults, key = { it.id }) { repo ->
                RepoSummaryCard(repo = repo, onClick = { onOpenRepo(repo) })
            }
            2 -> items(favoriteRepos, key = { it.fullName }) { fav ->
                val repo = GitHubRepo(
                    id = fav.fullName.hashCode().toLong(),
                    name = fav.fullName.substringAfter('/'),
                    fullName = fav.fullName,
                    ownerLogin = fav.fullName.substringBefore('/'),
                    description = fav.description,
                    language = fav.language,
                    stars = fav.stars,
                    forks = 0,
                    openIssues = 0,
                    defaultBranch = "main",
                    isPrivate = false,
                    htmlUrl = fav.htmlUrl,
                    updatedAt = ""
                )
                RepoSummaryCard(repo = repo, onClick = { onOpenRepo(repo) })
            }
        }
    }
}

@Composable
private fun RepoSummaryCard(repo: GitHubRepo, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(repo.fullName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (repo.language.isNotBlank()) {
                    StatusPill(text = repo.language, color = MaterialTheme.colorScheme.primary)
                }
            }
            if (repo.description.isNotBlank()) {
                Text(repo.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
            Text(
                "Stars: ${repo.stars}  •  Forks: ${repo.forks}  •  Issues: ${repo.openIssues}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GitHubRepoDetailView(
    state: GitHubUiState,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onNavigatePath: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onOpenCodeInEditor: (String, String, String) -> Unit
) {
    val repo = state.selectedRepo ?: return
    var detailTab by remember { mutableIntStateOf(0) } // 0=Files, 1=README, 2=Commits, 3=Branches, 4=Issues & PRs

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to repos")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(repo.name, style = MaterialTheme.typography.titleLarge)
                Text("${repo.fullName} • ${repo.defaultBranch}", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "Save favorite repo",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onOpenInBrowser) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = "Open in browser")
            }
        }

        // Language Breakdown Strip
        if (state.languages.isNotEmpty()) {
            val total = state.languages.values.sum().coerceAtLeast(1L)
            LazyRow(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.languages.entries.toList()) { (lang, bytes) ->
                    val pct = (bytes * 100.0 / total)
                    StatusPill(text = "$lang ${"%.1f".format(pct)}%", color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        LazyRow(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val labels = listOf("Files", "README", "Commits", "Branches", "Issues & PRs")
            items(labels.indices.toList()) { idx ->
                FilterChip(selected = detailTab == idx, onClick = { detailTab = idx }, label = { Text(labels[idx]) })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (detailTab) {
                0 -> {
                    if (state.currentPath.isNotEmpty()) {
                        item {
                            val parent = state.currentPath.substringBeforeLast('/', "")
                            OutlinedButton(onClick = { onNavigatePath(parent) }) {
                                Text(".. (Up to /${parent})")
                            }
                        }
                    }
                    if (state.previewFileContent != null && state.previewFilePath != null) {
                        item {
                            val ext = state.previewFilePath.substringAfterLast('.', "")
                            val lang = normalizeLanguageLabel(ext)
                            SyntaxHighlightedCodeCard(
                                code = state.previewFileContent,
                                language = lang,
                                onOpenInEditor = {
                                    onOpenCodeInEditor(lang, state.previewFileContent, state.previewFilePath.substringAfterLast('/'))
                                }
                            )
                        }
                    }
                    items(state.repoContents, key = { it.path }) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (item.type == "dir") onNavigatePath(item.path) else onOpenFile(item.path)
                                }
                                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (item.type == "dir") Icons.Default.Folder else Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(item.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                if (item.type != "dir") {
                                    Text("${item.size} B", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        if (state.readmeContent.isNullOrBlank()) {
                            Text("No README available for this repository.", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            MarkdownTextView(
                                markdown = state.readmeContent,
                                onOpenCodeInEditor = { l, c -> onOpenCodeInEditor(l, c, "readme_snippet.txt") }
                            )
                        }
                    }
                }
                2 -> {
                    items(state.commits) { c ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(c.message, style = MaterialTheme.typography.titleSmall)
                                Text("${c.sha} • ${c.author} • ${c.date}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                3 -> {
                    items(state.branches) { b ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccountTree, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Text(b.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(b.sha, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                4 -> {
                    items(state.issuesAndPrs) { issue ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("#${issue.number} ${issue.title}", style = MaterialTheme.typography.titleSmall)
                                    Text("${if (issue.isPr) "PR" else "Issue"} • ${issue.state} • @${issue.author}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
