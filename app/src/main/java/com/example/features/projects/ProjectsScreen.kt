package com.example.features.projects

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CodeFileEntity
import com.example.data.local.ProjectEntity
import com.example.features.editor.SUPPORTED_EDITOR_LANGUAGES
import com.example.ui.components.StatusPill
import com.example.ui.theme.SuccessGreen

@Composable
fun ProjectsScreen(
    projects: List<ProjectEntity>,
    codeFiles: List<CodeFileEntity>,
    onSaveProject: (ProjectEntity) -> Unit,
    onDeleteProject: (String) -> Unit,
    onCreateProjectFile: (projectId: String, name: String, language: String) -> Unit,
    onOpenFileInEditor: (CodeFileEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var editingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }

    val filtered = remember(projects, searchQuery, statusFilter) {
        projects.filter { p ->
            val statusMatch = when (statusFilter) {
                "ALL" -> true
                "FAVORITE" -> p.favorite
                else -> p.status == statusFilter
            }
            val queryMatch = searchQuery.isBlank() ||
                p.name.contains(searchQuery, true) ||
                p.language.contains(searchQuery, true) ||
                p.category.contains(searchQuery, true)
            statusMatch && queryMatch
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProject = null
                    showEditDialog = true
                },
                modifier = Modifier.testTag("add_project_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add project")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Project Manager", style = MaterialTheme.typography.headlineSmall)
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search projects by name, language, or category") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "ACTIVE", "COMPLETED", "ARCHIVED", "FAVORITE")) { st ->
                    FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
                }
            }

            if (filtered.isEmpty()) {
                Text(
                    "No projects found. Tap + to create your first project workspace.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filtered, key = { it.id }) { project ->
                        val attachedFiles = remember(codeFiles, project.id) {
                            codeFiles.filter { it.projectId == project.id }
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(project.name, style = MaterialTheme.typography.titleMedium)
                                        Text("${project.language} • ${project.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row {
                                        IconButton(onClick = { onSaveProject(project.copy(favorite = !project.favorite)) }) {
                                            Icon(
                                                if (project.favorite) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = "Favorite project",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = {
                                            editingProject = project
                                            showEditDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit project")
                                        }
                                        IconButton(onClick = { onDeleteProject(project.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(
                                        text = project.status,
                                        color = if (project.status == "COMPLETED") SuccessGreen else MaterialTheme.colorScheme.primary
                                    )
                                    if (!project.githubRepo.isNullOrBlank()) {
                                        StatusPill(text = project.githubRepo, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }

                                if (project.description.isNotBlank()) {
                                    Text(project.description, style = MaterialTheme.typography.bodySmall)
                                }
                                if (project.notes.isNotBlank()) {
                                    Text("Notes: ${project.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${attachedFiles.size} file(s)", style = MaterialTheme.typography.labelMedium)
                                    OutlinedButton(onClick = {
                                        val ext = when (project.language) {
                                            "Python" -> "py"
                                            "Kotlin" -> "kt"
                                            "JavaScript" -> "js"
                                            else -> "txt"
                                        }
                                        onCreateProjectFile(project.id, "${project.name.take(10).replace(" ", "_")}.$ext", project.language)
                                    }) {
                                        Text("+ Add File")
                                    }
                                }

                                attachedFiles.forEach { f ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenFileInEditor(f) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("  ${f.name}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        val base = editingProject
        var name by remember(base?.id) { mutableStateOf(base?.name.orEmpty()) }
        var desc by remember(base?.id) { mutableStateOf(base?.description.orEmpty()) }
        var category by remember(base?.id) { mutableStateOf(base?.category ?: "Mobile App") }
        var lang by remember(base?.id) { mutableStateOf(base?.language ?: "Kotlin") }
        var status by remember(base?.id) { mutableStateOf(base?.status ?: "ACTIVE") }
        var notes by remember(base?.id) { mutableStateOf(base?.notes.orEmpty()) }
        var githubRepo by remember(base?.id) { mutableStateOf(base?.githubRepo.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(if (base == null) "New Project" else "Edit Project") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(400.dp)) {
                    item {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Text("Primary Language", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SUPPORTED_EDITOR_LANGUAGES) { l ->
                                FilterChip(selected = lang == l, onClick = { lang = l }, label = { Text(l) })
                            }
                        }
                    }
                    item {
                        Text("Status", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("ACTIVE", "COMPLETED", "ARCHIVED")) { s ->
                                FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s) })
                            }
                        }
                    }
                    item {
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Project Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = githubRepo, onValueChange = { githubRepo = it }, label = { Text("GitHub Repo (owner/name)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val updated = (base ?: ProjectEntity(name = name, description = desc, language = lang, category = category)).copy(
                            name = name.trim(),
                            description = desc.trim(),
                            category = category.trim().ifBlank { "General" },
                            language = lang,
                            status = status,
                            notes = notes.trim(),
                            githubRepo = githubRepo.trim().ifBlank { null }
                        )
                        onSaveProject(updated)
                        showEditDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}
