package com.example.features.snippets

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.SnippetEntity
import com.example.features.editor.SUPPORTED_EDITOR_LANGUAGES
import com.example.ui.components.SyntaxHighlightedCodeCard

@Composable
fun SnippetsScreen(
    snippets: List<SnippetEntity>,
    onSaveSnippet: (SnippetEntity) -> Unit,
    onDeleteSnippet: (String) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Result<Int>,
    onOpenInEditor: (language: String, code: String, name: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("All") }
    var editingSnippet by remember { mutableStateOf<SnippetEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val folders = remember(snippets) {
        listOf("All", "Favorites") + snippets.map { it.folder.ifBlank { "General" } }.distinct().sorted()
    }

    val filtered = remember(snippets, searchQuery, selectedFolder) {
        snippets.filter { s ->
            val folderMatch = when (selectedFolder) {
                "All" -> true
                "Favorites" -> s.favorite
                else -> s.folder.equals(selectedFolder, ignoreCase = true)
            }
            val queryMatch = searchQuery.isBlank() ||
                s.title.contains(searchQuery, true) ||
                s.language.contains(searchQuery, true) ||
                s.tagsCsv.contains(searchQuery, true) ||
                s.code.contains(searchQuery, true)
            folderMatch && queryMatch
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportJson().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Snippets exported", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                onImportJson(text).onSuccess { count ->
                    Toast.makeText(context, "Imported $count snippet(s)", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Import failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingSnippet = null
                    showCreateDialog = true
                },
                modifier = Modifier.testTag("add_snippet_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add snippet")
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text("Code Snippets", style = MaterialTheme.typography.headlineSmall)
                }
                Row {
                    IconButton(onClick = { exportLauncher.launch("devpocket_snippets.json") }) {
                        Icon(Icons.Default.FileUpload, contentDescription = "Export snippets JSON")
                    }
                    IconButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) }) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Import snippets JSON")
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search snippets by title, language, tag, or code") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(folders) { folder ->
                    FilterChip(
                        selected = selectedFolder == folder,
                        onClick = { selectedFolder = folder },
                        label = { Text(folder) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                Text(
                    "No snippets saved yet. Tap + to save reusable code.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filtered, key = { it.id }) { snippet ->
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
                                        Text(snippet.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${snippet.folder} • ${snippet.tagsCsv.ifBlank { snippet.language }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            onSaveSnippet(snippet.copy(favorite = !snippet.favorite))
                                        }) {
                                            Icon(
                                                if (snippet.favorite) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = "Favorite snippet",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = {
                                            editingSnippet = snippet
                                            showCreateDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit snippet")
                                        }
                                        IconButton(onClick = { onDeleteSnippet(snippet.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete snippet", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                if (snippet.description.isNotBlank()) {
                                    Text(snippet.description, style = MaterialTheme.typography.bodySmall)
                                }
                                SyntaxHighlightedCodeCard(
                                    code = snippet.code,
                                    language = snippet.language,
                                    onOpenInEditor = {
                                        onOpenInEditor(snippet.language, snippet.code, "${snippet.title.take(18)}.txt")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        val base = editingSnippet
        var title by remember(base?.id) { mutableStateOf(base?.title.orEmpty()) }
        var desc by remember(base?.id) { mutableStateOf(base?.description.orEmpty()) }
        var folder by remember(base?.id) { mutableStateOf(base?.folder ?: "General") }
        var tags by remember(base?.id) { mutableStateOf(base?.tagsCsv.orEmpty()) }
        var lang by remember(base?.id) { mutableStateOf(base?.language ?: "Kotlin") }
        var code by remember(base?.id) { mutableStateOf(base?.code.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(if (base == null) "New Snippet" else "Edit Snippet") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(380.dp)) {
                    item {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = folder, onValueChange = { folder = it }, label = { Text("Folder") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (csv)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SUPPORTED_EDITOR_LANGUAGES) { l ->
                                FilterChip(selected = lang == l, onClick = { lang = l }, label = { Text(l) })
                            }
                        }
                    }
                    item {
                        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code") }, minLines = 5, maxLines = 10, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && code.isNotBlank()) {
                        val updated = (base ?: SnippetEntity(title = title, description = desc, code = code, language = lang)).copy(
                            title = title.trim(),
                            description = desc.trim(),
                            folder = folder.trim().ifBlank { "General" },
                            tagsCsv = tags.trim(),
                            language = lang,
                            code = code
                        )
                        onSaveSnippet(updated)
                        showCreateDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
